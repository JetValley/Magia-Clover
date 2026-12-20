package com.jetvalley.magiaclover.magic;

import com.jetvalley.magiaclover.network.ModNetwork;
import com.jetvalley.magiaclover.network.PublicBookPacket;
import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Qué grimorio se ve junto a cada jugador: en su funda, desenfundado y flotando, o ninguno. */
public final class BookVisuals {
    public static final int NONE = 0;
    public static final int SHEATHED = 1;
    public static final int DRAWN = 2;

    /** Ticks que el libro sigue flotando tras lanzar un hechizo. */
    private static final int DRAWN_AFTER_CAST = 120;

    private static final Map<UUID, Integer> LAST = new HashMap<>();
    private static final Map<UUID, Long> LAST_CAST = new HashMap<>();

    public static void markCast(ServerPlayer player) {
        LAST_CAST.put(player.getUUID(), player.serverLevel().getGameTime());
    }

    private static int stateOf(ServerPlayer player, PlayerMagic magic) {
        if (!magic.hasBook() || !MagicManager.hasGrimoire(player)) {
            return NONE;
        }
        if (player.getItemInHand(InteractionHand.MAIN_HAND).is(ModItems.GRIMOIRE.get())
                || player.getItemInHand(InteractionHand.OFF_HAND).is(ModItems.GRIMOIRE.get())) {
            return DRAWN;
        }
        Long cast = LAST_CAST.get(player.getUUID());
        if (cast != null && player.serverLevel().getGameTime() - cast < DRAWN_AFTER_CAST) {
            return DRAWN;
        }
        return SHEATHED;
    }

    private static int key(PlayerMagic magic, int state) {
        return state | (magic.book << 4) | (magic.leaves << 8);
    }

    /** Se llama cada pocos ticks: si algo cambió, avisa al jugador y a quienes lo ven. */
    public static void tick(ServerPlayer player) {
        PlayerMagic magic = MagicCapability.of(player);
        int state = stateOf(player, magic);
        int key = key(magic, state);
        Integer last = LAST.get(player.getUUID());
        if (last != null && last == key) {
            return;
        }
        LAST.put(player.getUUID(), key);
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new PublicBookPacket(player.getUUID(), magic.book, magic.leaves, state));
    }

    /** Cuando otro jugador empieza a verte, le mandamos tu libro actual. */
    public static void sendCurrent(ServerPlayer target, ServerPlayer viewer) {
        PlayerMagic magic = MagicCapability.of(target);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer),
                new PublicBookPacket(target.getUUID(), magic.book, magic.leaves, stateOf(target, magic)));
    }

    public static void forget(ServerPlayer player) {
        LAST.remove(player.getUUID());
        LAST_CAST.remove(player.getUUID());
    }

    public static void clear() {
        LAST.clear();
        LAST_CAST.clear();
    }

    private BookVisuals() {
    }
}
