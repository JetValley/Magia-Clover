package com.jetvalley.magiaclover.magic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Grupos de aliados. Los miembros de un mismo grupo no se dañan con hechizos ni golpes, y los hechizos de apoyo
 * (curación, escudos, remedio) solo los benefician a ellos. Quien sale del grupo vuelve a ser enemigo de todos.
 * La pertenencia se guarda en los datos del jugador, así que sobrevive a reinicios.
 */
public final class Party {
    private static final String KEY = "magiaclover_party";
    private static final String LEADER = "magiaclover_party_leader";
    private static final long INVITE_TICKS = 20 * 60;

    private record Invite(String partyId, UUID from, String fromName, long expires) {
    }

    private static final Map<UUID, Invite> INVITES = new HashMap<>();

    public static String idOf(Player p) {
        CompoundTag tag = p.getPersistentData();
        return tag.contains(KEY) ? tag.getString(KEY) : null;
    }

    public static boolean isLeader(Player p) {
        return idOf(p) != null && p.getPersistentData().getBoolean(LEADER);
    }

    /** Uno mismo o un miembro del mismo grupo. */
    public static boolean friendly(Player a, Player b) {
        if (a == b) {
            return true;
        }
        String ida = idOf(a);
        return ida != null && ida.equals(idOf(b));
    }

    public static List<ServerPlayer> onlineMembers(ServerPlayer p) {
        List<ServerPlayer> list = new ArrayList<>();
        String id = idOf(p);
        if (id == null) {
            list.add(p);
            return list;
        }
        for (ServerPlayer other : p.getServer().getPlayerList().getPlayers()) {
            if (id.equals(idOf(other))) {
                list.add(other);
            }
        }
        return list;
    }

    /** Avisa a cada miembro conectado de su lista de aliados (o la vacía si ya no tiene grupo). */
    public static void sync(ServerPlayer p) {
        List<java.util.UUID> ids = new ArrayList<>();
        for (ServerPlayer m : onlineMembers(p)) {
            ids.add(m.getUUID());
        }
        if (idOf(p) == null) {
            ids.clear();
        }
        for (ServerPlayer m : onlineMembers(p)) {
            com.jetvalley.magiaclover.network.ModNetwork.CHANNEL.send(
                    net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> m),
                    new com.jetvalley.magiaclover.network.PartySyncPacket(ids));
        }
    }

    private static void clearFor(ServerPlayer p) {
        com.jetvalley.magiaclover.network.ModNetwork.CHANNEL.send(
                net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> p),
                new com.jetvalley.magiaclover.network.PartySyncPacket(new ArrayList<>()));
    }

    private static void tell(ServerPlayer p, String text) {
        p.sendSystemMessage(Component.literal("\u00a7a[Grupo] \u00a7f" + text));
    }

    private static void tellAll(ServerPlayer anyMember, String text) {
        for (ServerPlayer m : onlineMembers(anyMember)) {
            tell(m, text);
        }
    }

    public static void create(ServerPlayer p) {
        if (idOf(p) != null) {
            tell(p, "Ya est\u00e1s en un grupo. Usa /grupo salir primero.");
            return;
        }
        p.getPersistentData().putString(KEY, UUID.randomUUID().toString());
        p.getPersistentData().putBoolean(LEADER, true);
        tell(p, "Grupo creado. Invita con /grupo invitar <jugador>.");
        sync(p);
    }

    public static void invite(ServerPlayer from, ServerPlayer to) {
        if (from == to) {
            tell(from, "No puedes invitarte a ti mismo.");
            return;
        }
        if (idOf(from) == null) {
            create(from);
        }
        if (friendly(from, to)) {
            tell(from, to.getGameProfile().getName() + " ya est\u00e1 en tu grupo.");
            return;
        }
        if (idOf(to) != null) {
            tell(from, to.getGameProfile().getName() + " ya est\u00e1 en otro grupo.");
            return;
        }
        INVITES.put(to.getUUID(), new Invite(idOf(from), from.getUUID(), from.getGameProfile().getName(),
                from.level().getGameTime() + INVITE_TICKS));
        tell(from, "Invitaci\u00f3n enviada a " + to.getGameProfile().getName() + " (dura 60 s).");
        tell(to, from.getGameProfile().getName() + " te invita a su grupo. Escribe /grupo aceptar o /grupo rechazar.");
    }

    public static void accept(ServerPlayer p) {
        Invite inv = INVITES.remove(p.getUUID());
        if (inv == null || inv.expires < p.level().getGameTime()) {
            tell(p, "No tienes invitaciones pendientes.");
            return;
        }
        if (idOf(p) != null) {
            tell(p, "Ya est\u00e1s en un grupo. Usa /grupo salir primero.");
            return;
        }
        p.getPersistentData().putString(KEY, inv.partyId);
        p.getPersistentData().putBoolean(LEADER, false);
        tellAll(p, p.getGameProfile().getName() + " se uni\u00f3 al grupo.");
        sync(p);
    }

    public static void reject(ServerPlayer p) {
        Invite inv = INVITES.remove(p.getUUID());
        if (inv == null) {
            tell(p, "No tienes invitaciones pendientes.");
            return;
        }
        tell(p, "Invitaci\u00f3n rechazada.");
        ServerPlayer from = p.getServer().getPlayerList().getPlayer(inv.from);
        if (from != null) {
            tell(from, p.getGameProfile().getName() + " rechaz\u00f3 tu invitaci\u00f3n.");
        }
    }

    public static void leave(ServerPlayer p) {
        String id = idOf(p);
        if (id == null) {
            tell(p, "No est\u00e1s en ning\u00fan grupo.");
            return;
        }
        boolean wasLeader = isLeader(p);
        List<ServerPlayer> rest = new ArrayList<>(onlineMembers(p));
        rest.remove(p);
        p.getPersistentData().remove(KEY);
        p.getPersistentData().remove(LEADER);
        tell(p, "Saliste del grupo. Ahora eres enemigo de todos.");
        clearFor(p);
        if (!rest.isEmpty()) {
            sync(rest.get(0));
        }
        for (ServerPlayer m : rest) {
            tell(m, p.getGameProfile().getName() + " sali\u00f3 del grupo.");
        }
        if (wasLeader && !rest.isEmpty()) {
            rest.get(0).getPersistentData().putBoolean(LEADER, true);
            tell(rest.get(0), "Ahora eres el l\u00edder del grupo.");
        }
    }

    public static void kick(ServerPlayer leader, ServerPlayer target) {
        if (!isLeader(leader)) {
            tell(leader, "Solo el l\u00edder puede expulsar.");
            return;
        }
        if (leader == target || !friendly(leader, target)) {
            tell(leader, "Ese jugador no est\u00e1 en tu grupo.");
            return;
        }
        target.getPersistentData().remove(KEY);
        target.getPersistentData().remove(LEADER);
        tell(target, "Fuiste expulsado del grupo.");
        clearFor(target);
        sync(leader);
        tellAll(leader, target.getGameProfile().getName() + " fue expulsado del grupo.");
    }

    public static void list(ServerPlayer p) {
        if (idOf(p) == null) {
            tell(p, "No est\u00e1s en ning\u00fan grupo. Crea uno con /grupo crear.");
            return;
        }
        StringBuilder sb = new StringBuilder("Miembros conectados: ");
        for (ServerPlayer m : onlineMembers(p)) {
            sb.append(isLeader(m) ? "\u2605" : "").append(m.getGameProfile().getName()).append("  ");
        }
        tell(p, sb.toString().trim());
    }

    private Party() {
    }
}
