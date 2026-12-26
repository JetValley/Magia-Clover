package com.jetvalley.magiaclover.world;

import com.jetvalley.magiaclover.entity.CroupierEntity;
import com.jetvalley.magiaclover.casino.Blackjack;
import com.jetvalley.magiaclover.casino.Roulette;
import com.jetvalley.magiaclover.casino.Slots;
import com.jetvalley.magiaclover.network.CasinoActionPacket;
import com.jetvalley.magiaclover.network.CasinoHudPacket;
import com.jetvalley.magiaclover.network.CasinoStatePacket;
import com.jetvalley.magiaclover.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Cerebro del Casino Carmesí (mazmorra tema 4). in.stage: 0 vestíbulo cerrado · 1..3 zonas (la cinta de la zona se abre al llegar a su meta de fichas)
 * · 4 salón del trono abierto · 5 reunión y apuesta con Mammón · 6 combate · 7 terminado.
 * Las fichas son del grupo (in.chips); si se acaban sin tener ninguna mano en juego, la casa los expulsa a todos.
 */
public final class CasinoManager {
    public static final int MIN_BET = 5;
    private static final int BJ = 0, ROU = 1, SLO = 2, VIP = 3;

    private CasinoManager() {
    }

    // ------------------------------------------------------------------ estado en memoria
    static final class Station {
        int idx, game, zone;
        UUID user, dealer;
        long lastAct;
        final Blackjack bj;
        // ruleta
        int[] bets = new int[0];
        int rouResult = -1, rouPay;
        // tragamonedas
        int[] reels = {0, 0, 0};
        int slotBet, slotMult;
        // común
        int phase;        // ruleta/slots: 0 lista, 1 girando, 2 terminado
        long endAt;
        int delta;
        int result;
        String msg = "";

        Station(int idx, int game, int zone, RandomSource r) {
            this.idx = idx;
            this.game = game;
            this.zone = zone;
            this.bj = new Blackjack(r);
        }

        boolean inFlight() {
            return switch (game) {
                case BJ, VIP -> bj.phase == Blackjack.PLAYING;
                default -> phase == 1;
            };
        }
    }

    static final class Run {
        long seen;
        boolean started;
        final Set<UUID> counted = new HashSet<>();
        final Map<Integer, Station> st = new HashMap<>();
        int lastChips = -1, lastStage = -1;
    }

    static final Map<Integer, Run> RUNS = new HashMap<>();
    private static final Set<Integer> BUSY_BUILD = new HashSet<>();

    public static void globalTick(MinecraftServer server, long t) {
        CasinoBoss.globalTick(server, t);
    }

    // ------------------------------------------------------------------ utilidades
    static int cxOf(DungeonData.Instance in) {
        return in.origin.getX() + DungeonBuilder.SLOT / 2;
    }

    static AABB range(DungeonData.Instance in) {
        double x0 = in.id * DungeonBuilder.SLOT;
        return new AABB(x0, -64, -20, x0 + DungeonBuilder.SLOT, 320, 400);
    }

    static int goal(DungeonData.Instance in) {
        if (in.stage < 1 || in.stage > 3) {
            return 0;
        }
        return (int) (in.chipBase * GOAL_MULT[in.stage - 1]);
    }

    /** Meta de fichas de cada zona, en múltiplos de las fichas iniciales (300 → 900, 1500 y 2400). */
    private static final double[] GOAL_MULT = {3.0, 5.0, 8.0};

    static int zoneOf(double z) {
        if (z < CasinoBuilder.RIB[0]) {
            return 0;
        }
        if (z < CasinoBuilder.RIB[1]) {
            return 1;
        }
        if (z < CasinoBuilder.RIB[2]) {
            return 2;
        }
        if (z < CasinoBuilder.RIB[3]) {
            return 3;
        }
        return 4;
    }

    static void say(List<ServerPlayer> ps, String msg) {
        for (ServerPlayer p : ps) {
            p.displayClientMessage(Component.literal(msg), true);
        }
    }

    static void chat(List<ServerPlayer> ps, String msg) {
        for (ServerPlayer p : ps) {
            p.displayClientMessage(Component.literal(msg), false);
        }
    }

    static void title(List<ServerPlayer> ps, String main, String sub) {
        for (ServerPlayer p : ps) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 50, 20));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub)));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(main)));
        }
    }

    static void sound(ServerLevel dl, double x, double y, double z, net.minecraft.sounds.SoundEvent e, float vol, float pitch) {
        dl.playSound(null, x, y, z, e, SoundSource.AMBIENT, vol, pitch);
    }

    // ------------------------------------------------------------------ construcción y PNJ
    /** Crea los PNJ y letreros al terminar de construir la instancia. */
    static void populate(ServerLevel lv, DungeonData.Instance in, int cx) {
        for (Entity e : lv.getEntities((Entity) null, range(in), e -> e.getTags().contains("casino_npc") || e.getTags().contains("casino_sign"))) {
            e.discard();
        }
        // cajero
        CroupierEntity c = ModEntities.CROUPIER.get().create(lv);
        c.setup(CroupierEntity.Kind.CAJERO, -1);
        c.moveTo(cx + 0.5, CasinoBuilder.BY + 1, CasinoBuilder.CASHIER_Z + 0.5, 180f, 0f);
        lv.addFreshEntity(c);
        sign(lv, cx + 0.5, CasinoBuilder.BY + 5.3, CasinoBuilder.CASHIER_Z + 0.5, "§6§l✦ CAJA ✦\n§7Clic derecho al Cajero\n§7para recibir tus fichas", 1.2f);
        // mesas
        CroupierEntity.Kind[] bjk = {CroupierEntity.Kind.NAIPE, CroupierEntity.Kind.DADO, CroupierEntity.Kind.CALAVERA, CroupierEntity.Kind.FICHA};
        int n = 0;
        for (int i = 0; i < CasinoBuilder.STATIONS.length; i++) {
            int[] s = CasinoBuilder.STATIONS[i];
            int game = s[1];
            CroupierEntity.Kind kind = game == 2 ? CroupierEntity.Kind.MAQUINA : bjk[(game == 1 ? i + 1 : n++) % bjk.length];
            if (game == 3) {
                kind = bjk[(i + 2) % bjk.length];
            }
            CroupierEntity e = ModEntities.CROUPIER.get().create(lv);
            e.setup(kind, i);
            double sx = cx + s[2] + 0.5, sz = s[3];
            double z = game == 2 ? sz + 0.9 : sz + 3.6;
            e.moveTo(sx, CasinoBuilder.BY, z, 180f, 0f);
            lv.addFreshEntity(e);
            String name = game == 0 ? "§c♠ BLACKJACK ♥" : game == 3 ? "§d♦ BLACKJACK VIP ♣" : game == 1 ? "§a◉ RULETA ◉" : "§e★ TRAGAMONEDAS ★";
            String sub = game == 0 ? "§7Apuesta " + MIN_BET + "-500 · paga 3:2" : game == 3 ? "§7Apuesta 50-2000 · paga 3:2" : game == 1 ? "§7Rojo/negro, pares, plenos..." : "§7Tres iguales = premio gordo";
            sign(lv, sx, CasinoBuilder.BY + (game == 2 ? 3.9 : 4.4), game == 2 ? sz + 0.9 : sz + 1.2, name + "\n" + sub + "\n§8Clic derecho para jugar", 1.0f);
        }
    }

    static Entity sign(ServerLevel lv, double x, double y, double z, String text, float scale) {
        var e = net.minecraft.world.entity.EntityType.TEXT_DISPLAY.create(lv);
        if (e == null) {
            return null;
        }
        var tag = new net.minecraft.nbt.CompoundTag();
        e.saveWithoutId(tag);
        tag.putString("text", Component.Serializer.toJson(Component.literal(text)));
        tag.putString("billboard", "center");
        tag.putInt("background", 0x55000000);
        tag.putInt("line_width", 200);
        tag.putByte("see_through", (byte) 0);
        var sc = new net.minecraft.nbt.ListTag();
        sc.add(net.minecraft.nbt.FloatTag.valueOf(scale));
        sc.add(net.minecraft.nbt.FloatTag.valueOf(scale));
        sc.add(net.minecraft.nbt.FloatTag.valueOf(scale));
        var tr = new net.minecraft.nbt.CompoundTag();
        var lr = new net.minecraft.nbt.ListTag();
        var rr = new net.minecraft.nbt.ListTag();
        var tl = new net.minecraft.nbt.ListTag();
        for (float v : new float[]{0f, 0f, 0f, 1f}) {
            lr.add(net.minecraft.nbt.FloatTag.valueOf(v));
            rr.add(net.minecraft.nbt.FloatTag.valueOf(v));
        }
        for (int i = 0; i < 3; i++) {
            tl.add(net.minecraft.nbt.FloatTag.valueOf(0f));
        }
        tr.put("left_rotation", lr);
        tr.put("right_rotation", rr);
        tr.put("translation", tl);
        tr.put("scale", sc);
        tag.put("transformation", tr);
        e.load(tag);
        e.moveTo(x, y, z, 0f, 0f);
        e.addTag("casino_sign");
        lv.addFreshEntity(e);
        return e;
    }

    // ------------------------------------------------------------------ reinicio de la partida
    private static void fresh(ServerLevel dl, DungeonData d, DungeonData.Instance in, Run run, List<ServerPlayer> ps, long t) {
        int cx = cxOf(in);
        for (int k = 0; k < 4; k++) {
            CasinoBuilder.setGate(dl, cx, k, true);
        }
        if (in.stage >= 5) {
            CasinoBuilder.restoreThroneRoom(dl, cx);
        }
        in.stage = 0;
        in.chips = 0;
        in.chipBase = 300;
        in.bossDead = false;
        run.started = false;
        run.counted.clear();
        run.st.clear();
        run.lastChips = -1;
        CasinoBoss.reset(dl, in);
        in.spawn = new BlockPos(cx, CasinoBuilder.BY, CasinoBuilder.Z_SPAWN);
        populate(dl, in, cx);
        d.setDirty();
    }

    private static Station station(Run run, int idx, RandomSource r) {
        return run.st.computeIfAbsent(idx, k -> {
            int[] s = CasinoBuilder.STATIONS[k];
            return new Station(k, s[1], s[0], r);
        });
    }

    // ------------------------------------------------------------------ bucle
    public static void tick(ServerLevel dl, DungeonData d, DungeonData.Instance in, List<ServerPlayer> ps, long t) {
        if (!in.built) {
            return;
        }
        Run run = RUNS.computeIfAbsent(in.id, k -> new Run());
        if (run.seen == 0 || t - run.seen > 80) {
            fresh(dl, d, in, run, ps, t);
        }
        run.seen = t;
        // jugadores que llegan tarde reciben su parte de fichas
        for (ServerPlayer p : ps) {
            if (run.counted.add(p.getUUID()) && run.started && in.stage <= 4) {
                in.chips += 100;
                in.chipBase += 100;
                d.setDirty();
                chat(List.of(p), "§6✦ El Cajero te sirve a la mesa: §e+100 fichas §6para el grupo.");
            }
        }
        // mesas en curso
        for (Station s : run.st.values()) {
            tickStation(dl, in, run, s, ps, t);
        }
        if (in.stage >= 5) {
            CasinoBoss.tick(dl, d, in, ps, t);
            hud(in, ps, t);
            return;
        }
        // límites de zona: la cinta cerrada no se puede cruzar
        if (in.stage <= 3) {
            double zmax = CasinoBuilder.RIB[in.stage] - 0.35;
            for (ServerPlayer p : ps) {
                if (p.isCreative() || p.isSpectator() || DungeonManager.isExpelling(p)) {
                    continue;
                }
                if (p.getZ() > zmax + 0.3) {
                    p.teleportTo(dl, p.getX(), p.getY(), CasinoBuilder.RIB[in.stage] - 1.6, p.getYRot(), p.getXRot());
                    p.displayClientMessage(Component.literal(in.stage == 0 ? "§cLa cinta sigue cerrada: habla con el Cajero." : "§cLa cinta sigue cerrada: faltan §e" + Math.max(0, goal(in) - in.chips) + " §cfichas."), true);
                    sound(dl, p.getX(), p.getY(), p.getZ(), SoundEvents.CHAIN_PLACE, 1f, 0.7f);
                }
            }
        }
        // avance por fichas
        if (in.stage >= 1 && in.stage <= 3 && in.chips >= goal(in)) {
            openRibbon(dl, d, in, ps);
        }
        // bancarrota: sin fichas y sin manos en juego
        if (run.started && in.stage >= 1 && in.stage <= 4 && in.chips < MIN_BET && t % 10 == 0) {
            boolean flight = false;
            for (Station s : run.st.values()) {
                flight |= s.inFlight();
            }
            if (!flight) {
                bankrupt(dl, d, in, run, ps);
                return;
            }
        }
        // reunión con el jefe: todos en el salón del trono
        if (in.stage == 4 && t % 10 == 0) {
            boolean all = !ps.isEmpty();
            int count = 0;
            for (ServerPlayer p : ps) {
                if (p.isSpectator() || DungeonManager.isExpelling(p)) {
                    continue;
                }
                count++;
                all &= p.getZ() > CasinoBuilder.RIB[3] + 12;
            }
            if (all && count > 0) {
                CasinoBoss.begin(dl, d, in, ps, t);
                d.setDirty();
            } else if (t % 100 == 0) {
                say(ps, "§6Mammón espera en su trono... que lleguen todos.");
            }
        }
        // ambiente
        if (t % 12 == 0) {
            RandomSource rn = dl.random;
            for (ServerPlayer p : ps) {
                double x = p.getX() + (rn.nextDouble() - 0.5) * 24, y = p.getY() + 3 + rn.nextDouble() * 6, z = p.getZ() + (rn.nextDouble() - 0.5) * 24;
                dl.sendParticles(rn.nextInt(3) == 0 ? ParticleTypes.WAX_ON : ParticleTypes.GLOW, x, y, z, 1, 0.1, 0.1, 0.1, 0.0);
            }
        }
        hud(in, ps, t);
    }

    private static void hud(DungeonData.Instance in, List<ServerPlayer> ps, long t) {
        if (t % 10 != 0) {
            return;
        }
        for (ServerPlayer p : ps) {
            new CasinoHudPacket(in.chips, goal(in), zoneOf(p.getZ()), in.chipBase).sendTo(p);
        }
    }

    private static void openRibbon(ServerLevel dl, DungeonData d, DungeonData.Instance in, List<ServerPlayer> ps) {
        int k = in.stage;
        int cx = cxOf(in);
        CasinoBuilder.setGate(dl, cx, k, false);
        int bonus = in.chipBase / 4;
        in.chips += bonus;
        in.stage = k + 1;
        d.setDirty();
        double z = CasinoBuilder.RIB[k];
        sound(dl, cx, CasinoBuilder.BY + 1, z, SoundEvents.PLAYER_LEVELUP, 2f, 1.2f);
        sound(dl, cx, CasinoBuilder.BY + 1, z, SoundEvents.BELL_RESONATE, 2.5f, 1.0f);
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI * 2 / 40;
            dl.sendParticles(ParticleTypes.END_ROD, cx + 0.5 + Math.cos(a) * 3.5, CasinoBuilder.BY + 1.2, z + 0.5 + Math.sin(a) * 1.0, 1, 0, 0.1, 0, 0.02);
            dl.sendParticles(ParticleTypes.FIREWORK, cx + 0.5 + (i - 20) * 0.17, CasinoBuilder.BY + 1.0, z + 0.5, 1, 0, 0.2, 0, 0.05);
        }
        if (k < 3) {
            title(ps, "§6✦ ZONA " + (k + 1) + " ✦", "§7La cinta se abre... §e+" + bonus + " fichas §7de cortesía");
            chat(ps, "§6✦ §eMeta alcanzada. §7La casa te invita a la siguiente zona. Próxima meta: §e" + goal(in) + " fichas§7.");
        } else {
            title(ps, "§c§l✦ SALÓN DEL TRONO ✦", "§7Mammón os espera... §e+" + bonus + " fichas");
            chat(ps, "§c✦ La última cinta cae. §7Cuando todos crucen, el Serafín de la Casa os hará una proposición.");
        }
    }

    private static void bankrupt(ServerLevel dl, DungeonData d, DungeonData.Instance in, Run run, List<ServerPlayer> ps) {
        title(ps, "§4§l✦ BANCARROTA ✦", "§7La casa se queda con todo lo que traíais...");
        chat(ps, "§4La casa gana siempre. §7Os quedasteis sin fichas.");
        for (ServerPlayer p : ps) {
            if (!DungeonManager.isExpelling(p)) {
                DungeonManager.beginExpel(p);
            }
        }
        for (Station s : run.st.values()) {
            if (s.user != null) {
                release(dl, s);
            }
        }
        // la mazmorra se reinicia al volver a entrar
        run.seen = 0;
        in.stage = 0;
        in.chips = 0;
        run.started = false;
        d.setDirty();
    }

    // ------------------------------------------------------------------ interacción
    private static DungeonData.Instance instOf(ServerPlayer sp) {
        DungeonData d = DungeonData.get(sp.getServer());
        return d.byId(Math.floorDiv(sp.getBlockX(), DungeonBuilder.SLOT));
    }

    private static ServerPlayer[] inInstance(ServerLevel dl, DungeonData.Instance in) {
        return dl.players().stream().filter(p -> Math.floorDiv(p.getBlockX(), DungeonBuilder.SLOT) == in.id).toArray(ServerPlayer[]::new);
    }

    /** Clic derecho a un crupier. */
    public static void interact(ServerPlayer sp, CroupierEntity e) {
        if (!(sp.level() instanceof ServerLevel dl) || sp.level().dimension() != DungeonManager.DIM_CARMESI) {
            return;
        }
        DungeonData.Instance in = instOf(sp);
        if (in == null || in.theme != 4) {
            return;
        }
        Run run = RUNS.computeIfAbsent(in.id, k -> new Run());
        if (e.kind() == CroupierEntity.Kind.CAJERO) {
            cashier(dl, in, run, sp, e);
            return;
        }
        openStation(sp, in, run, e.station());
    }

    /** Índice de la mesa cuyo tapete contiene ese bloque (o -1). */
    public static int stationAt(int cx, BlockPos pos) {
        if (pos.getY() < CasinoBuilder.BY - 1 || pos.getY() > CasinoBuilder.BY + 2) {
            return -1;
        }
        for (int i = 0; i < CasinoBuilder.STATIONS.length; i++) {
            int[] s = CasinoBuilder.STATIONS[i];
            double dx = pos.getX() + 0.5 - (cx + s[2] + 0.5), dz = pos.getZ() + 0.5 - s[3];
            boolean hit;
            if (s[1] == 1) {
                hit = Math.abs(dx) <= 6.6 && dz >= -3.6 && dz <= 2.6;
            } else if (s[1] == 2) {
                hit = Math.abs(dx) <= 3.2 && dz >= -1.6 && dz <= 2.6;
            } else {
                hit = Math.hypot(dx, dz) <= 5.7 && dz <= 2.6;
            }
            if (hit) {
                return i;
            }
        }
        return -1;
    }

    /** Clic derecho en una mesa (bloque): cualquier jugador cerca del tapete abre la mesa. */
    public static boolean interactBlock(ServerPlayer sp, BlockPos pos) {
        if (sp.level().dimension() != DungeonManager.DIM_CARMESI) {
            return false;
        }
        DungeonData.Instance in = instOf(sp);
        if (in == null || in.theme != 4) {
            return false;
        }
        int cx = cxOf(in);
        if (Math.abs(pos.getX() - cx) <= 9 && pos.getZ() >= CasinoBuilder.CASHIER_Z - 2 && pos.getZ() <= CasinoBuilder.CASHIER_Z + 3
                && pos.getY() >= CasinoBuilder.BY && pos.getY() <= CasinoBuilder.BY + 2 && sp.level() instanceof ServerLevel dl) {
            for (Entity e : dl.getEntities((Entity) null, range(in), x -> x instanceof CroupierEntity c && c.kind() == CroupierEntity.Kind.CAJERO)) {
                cashier(dl, in, RUNS.computeIfAbsent(in.id, k -> new Run()), sp, (CroupierEntity) e);
                return true;
            }
        }
        int i = stationAt(cx, pos);
        if (i < 0) {
            return false;
        }
        Run run = RUNS.computeIfAbsent(in.id, k -> new Run());
        openStation(sp, in, run, i);
        return true;
    }

    private static void cashier(ServerLevel dl, DungeonData.Instance in, Run run, ServerPlayer sp, CroupierEntity e) {
        DungeonData d = DungeonData.get(sp.getServer());
        ServerPlayer[] all = inInstance(dl, in);
        if (!run.started) {
            int n = Math.max(1, all.length);
            in.chipBase = 300 + 100 * (n - 1);
            in.chips = in.chipBase;
            in.stage = 1;
            run.started = true;
            for (ServerPlayer p : all) {
                run.counted.add(p.getUUID());
            }
            CasinoBuilder.setGate(dl, cxOf(in), 0, false);
            d.setDirty();
            e.react(CroupierEntity.A_WIN, 60);
            sound(dl, e.getX(), e.getY(), e.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, 2f, 1.3f);
            sound(dl, e.getX(), e.getY(), e.getZ(), SoundEvents.PLAYER_LEVELUP, 1.5f, 0.9f);
            List<ServerPlayer> l = java.util.Arrays.asList(all);
            title(l, "§6§l✦ BIENVENIDOS ✦", "§7Fichas del grupo: §e" + in.chipBase + " §7· meta de la zona 1: §e" + goal(in));
            chat(l, "§6El Cajero §7desliza una montaña de fichas: §e" + in.chipBase + " fichas §7compartidas. «Ganad hasta §e" + goal(in) + "§7 para que la casa os deje pasar... si sois dignos.»");
            chat(l, "§7Jugad en las mesas con §eclic derecho§7. Si las fichas se acaban, la casa os echa a todos.");
        } else {
            chat(List.of(sp), "§6El Cajero: §7«Tenéis §e" + in.chips + " fichas§7" + (goal(in) > 0 ? " y os faltan §e" + Math.max(0, goal(in) - in.chips) + " §7para la siguiente zona" : "") + ". La casa os observa.»");
            e.react(CroupierEntity.A_DEAL, 40);
        }
    }

    private static CroupierEntity dealerOf(ServerLevel dl, Station s, DungeonData.Instance in) {
        if (s.dealer != null && dl.getEntity(s.dealer) instanceof CroupierEntity c && c.isAlive()) {
            return c;
        }
        for (Entity e : dl.getEntities((Entity) null, range(in), x -> x instanceof CroupierEntity)) {
            CroupierEntity c = (CroupierEntity) e;
            if (c.station() == s.idx) {
                s.dealer = c.getUUID();
                return c;
            }
        }
        return null;
    }

    static int minBet(Station s) {
        return s.game == VIP ? 50 : MIN_BET;
    }

    static int maxBet(Station s) {
        return s.game == VIP ? 2000 : s.game == ROU ? 1500 : s.game == SLO ? 100 : 500;
    }

    private static void openStation(ServerPlayer sp, DungeonData.Instance in, Run run, int idx) {
        if (idx < 0 || idx >= CasinoBuilder.STATIONS.length || !(sp.level() instanceof ServerLevel dl)) {
            return;
        }
        if (!run.started) {
            sp.displayClientMessage(Component.literal("§cHabla primero con el Cajero para recibir fichas."), true);
            return;
        }
        Station s = station(run, idx, dl.random);
        if (in.stage < s.zone) {
            sp.displayClientMessage(Component.literal("§cEsa mesa todavía está tras la cinta."), true);
            return;
        }
        if (in.stage >= 5) {
            sp.displayClientMessage(Component.literal("§cLa casa ya no admite apuestas... salvo las de Mammón."), true);
            return;
        }
        if (DungeonManager.isExpelling(sp)) {
            return;
        }
        if (s.user != null && !s.user.equals(sp.getUUID())) {
            ServerPlayer other = dl.getServer().getPlayerList().getPlayer(s.user);
            if (other != null && other.isAlive() && other.distanceToSqr(sp) < 20 * 20 && dl.getGameTime() - s.lastAct < 1200) {
                sp.displayClientMessage(Component.literal("§cMesa ocupada por §e" + other.getName().getString() + "§c."), true);
                return;
            }
            release(dl, s);
        }
        CroupierEntity dealer = dealerOf(dl, s, in);
        if (dealer == null) {
            return;
        }
        s.user = sp.getUUID();
        s.lastAct = dl.getGameTime();
        dealer.setBusy(true, sp.getUUID());
        if (s.msg.isEmpty() || (s.phase == 0 && s.bj.phase == Blackjack.BETTING)) {
            s.msg = opening(dealer.kind(), s.game);
        }
        push(sp, in, s, dealer, true);
    }

    private static String opening(CroupierEntity.Kind k, int game) {
        String[] bj = {"Siéntate. La casa siempre tiene tiempo.", "Pon tus fichas. Pon tu suerte.", "Veintiuna cartas... veintiuna formas de perder."};
        String[] ru = {"Rojo, negro... o el hueco verde que se lo traga todo.", "La bolita no tiene piedad. Yo tampoco."};
        String[] sl = {"*ding ding ding* ¡Tira de mi palanca!", "Tres iguales y te escupo oro. Tres distintas y te escupo burlas."};
        String[] a = game == ROU ? ru : game == SLO ? sl : bj;
        return a[(int) (Math.abs(System.nanoTime()) % a.length)];
    }

    private static void release(ServerLevel dl, Station s) {
        UUID u = s.user;
        s.user = null;
        if (s.dealer != null && dl.getEntity(s.dealer) instanceof CroupierEntity c) {
            c.setBusy(false, null);
        }
    }

    // ------------------------------------------------------------------ acciones del cliente
    public static void onAction(ServerPlayer sp, CasinoActionPacket a) {
        if (!(sp.level() instanceof ServerLevel dl) || dl.dimension() != DungeonManager.DIM_CARMESI) {
            return;
        }
        DungeonData.Instance in = instOf(sp);
        if (in == null || in.theme != 4) {
            return;
        }
        Run run = RUNS.get(in.id);
        if (run == null || !(dl.getEntity(a.dealer) instanceof CroupierEntity dealer)) {
            return;
        }
        Station s = run.st.get(dealer.station());
        if (s == null || !sp.getUUID().equals(s.user)) {
            return;
        }
        s.lastAct = dl.getGameTime();
        DungeonData d = DungeonData.get(sp.getServer());
        if (a.action == CasinoActionPacket.CLOSE) {
            if (s.inFlight() && (s.game == BJ || s.game == VIP)) {
                s.bj.stand();
                settleBj(dl, in, s, dealer, d);
            }
            if (!s.inFlight()) {
                release(dl, s);
            } else {
                s.user = null;
                dealer.setBusy(false, null);
            }
            return;
        }
        switch (s.game) {
            case BJ, VIP -> actBj(dl, d, in, run, s, dealer, sp, a);
            case ROU -> actRou(dl, d, in, s, dealer, sp, a);
            case SLO -> actSlots(dl, d, in, s, dealer, sp, a);
            default -> {
            }
        }
    }

    private static String[] LINES_WIN = {"La casa te lo concede... esta vez.", "Suerte de principiante. Deliciosa.", "Disfruta tus fichas. Son prestadas.", "Mmm... qué dulce se ve tu sonrisa. Durará poco."};
    private static String[] LINES_LOSE = {"La casa siempre cobra.", "Tus fichas lucen mejor en mi bolsillo.", "¿Duele? Debería.", "Gracias por la donación, mortal."};
    private static String[] LINES_BUST = {"Te pasaste. Qué... humano de tu parte.", "Veintiuno era el límite. Y la codicia no tiene techo.", "Reventaste. Delicioso."};
    private static String[] LINES_BJ = {"¡Veintiuno! ...¿Quién te enseñó eso?", "Un blackjack. Qué molesto."};
    private static String[] LINES_PUSH = {"Empate. Nadie gana. Nadie pierde. Aún.", "Tablas. La casa vuelve a sonreír."};
    private static String[] LINES_CH = {"¿Cinco cartas y vivo? Imposible...", "Un Charlie. Las reglas no deberían permitirlo."};

    private static String pick(String[] a, RandomSource r) {
        return a[r.nextInt(a.length)];
    }

    private static void actBj(ServerLevel dl, DungeonData d, DungeonData.Instance in, Run run, Station s, CroupierEntity dealer, ServerPlayer sp, CasinoActionPacket a) {
        Blackjack bj = s.bj;
        switch (a.action) {
            case CasinoActionPacket.BET -> {
                if (bj.phase == Blackjack.PLAYING) {
                    return;
                }
                int amount = a.arg;
                if (amount < minBet(s) || amount > maxBet(s) || amount > in.chips) {
                    s.msg = amount > in.chips ? "No tenéis tantas fichas, mortal." : "Esa apuesta no es válida.";
                    push(sp, in, s, dealer, false);
                    return;
                }
                bj.reset();
                in.chips -= amount;
                bj.deal(amount);
                s.msg = "";
                dealer.react(CroupierEntity.A_DEAL, 30);
                sound(dl, dealer.getX(), dealer.getY() + 1, dealer.getZ(), SoundEvents.UI_BUTTON_CLICK.value(), 0.8f, 1.6f);
                if (bj.phase == Blackjack.DONE) {
                    settleBj(dl, in, s, dealer, d);
                } else {
                    s.msg = "Tu turno. ¿Pides o te plantas?";
                    push(sp, in, s, dealer, false);
                }
            }
            case CasinoActionPacket.HIT -> {
                if (bj.phase != Blackjack.PLAYING) {
                    return;
                }
                bj.hit();
                sound(dl, dealer.getX(), dealer.getY() + 1, dealer.getZ(), SoundEvents.UI_BUTTON_CLICK.value(), 0.8f, 1.9f);
                if (bj.phase == Blackjack.DONE) {
                    settleBj(dl, in, s, dealer, d);
                } else {
                    push(sp, in, s, dealer, false);
                }
            }
            case CasinoActionPacket.STAND -> {
                if (bj.phase != Blackjack.PLAYING) {
                    return;
                }
                bj.stand();
                settleBj(dl, in, s, dealer, d);
            }
            case CasinoActionPacket.DOUBLE -> {
                if (!bj.canDouble() || bj.bet > in.chips) {
                    s.msg = "No puedes doblar ahora.";
                    push(sp, in, s, dealer, false);
                    return;
                }
                in.chips -= bj.bet;
                bj.doubleDown();
                settleBj(dl, in, s, dealer, d);
            }
            case CasinoActionPacket.NEXT -> {
                if (bj.phase == Blackjack.DONE) {
                    bj.reset();
                    s.msg = "La siguiente mano. Apuesta.";
                    dealer.react(CroupierEntity.A_DEAL, 5);
                    push(sp, in, s, dealer, false);
                }
            }
            default -> {
            }
        }
    }

    private static void settleBj(ServerLevel dl, DungeonData.Instance in, Station s, CroupierEntity dealer, DungeonData d) {
        Blackjack bj = s.bj;
        in.chips += bj.payout;
        d.setDirty();
        s.delta = bj.net();
        s.result = bj.result;
        RandomSource r = dl.random;
        switch (bj.result) {
            case Blackjack.R_WIN -> {
                s.msg = pick(LINES_WIN, r);
                dealer.react(CroupierEntity.A_LOSE, 50);
            }
            case Blackjack.R_BLACKJACK -> {
                s.msg = pick(LINES_BJ, r);
                dealer.react(CroupierEntity.A_LOSE, 60);
            }
            case Blackjack.R_CHARLIE -> {
                s.msg = pick(LINES_CH, r);
                dealer.react(CroupierEntity.A_LOSE, 60);
            }
            case Blackjack.R_PUSH -> {
                s.msg = pick(LINES_PUSH, r);
                dealer.react(CroupierEntity.A_IDLE, 20);
            }
            case Blackjack.R_BUST -> {
                s.msg = pick(LINES_BUST, r);
                dealer.react(CroupierEntity.A_WIN, 55);
            }
            default -> {
                s.msg = pick(LINES_LOSE, r);
                dealer.react(CroupierEntity.A_WIN, 55);
            }
        }
        boolean good = bj.net() > 0;
        sound(dl, dealer.getX(), dealer.getY() + 1, dealer.getZ(), good ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.NOTE_BLOCK_BASS.value(), 1.2f, good ? 1.4f : 0.6f);
        if (good) {
            dl.sendParticles(ParticleTypes.WAX_ON, dealer.getX(), dealer.getY() + 3.0, dealer.getZ() - 2, 12, 0.6, 0.4, 0.6, 0.1);
        }
        ServerPlayer p = s.user == null ? null : dl.getServer().getPlayerList().getPlayer(s.user);
        if (p != null) {
            push(p, in, s, dealer, false);
        }
    }

    private static void actRou(ServerLevel dl, DungeonData d, DungeonData.Instance in, Station s, CroupierEntity dealer, ServerPlayer sp, CasinoActionPacket a) {
        if (a.action == CasinoActionPacket.NEXT) {
            if (s.phase == 2) {
                s.phase = 0;
                s.bets = new int[0];
                s.rouResult = -1;
                s.msg = "Hagan sus apuestas.";
                push(sp, in, s, dealer, false);
            }
            return;
        }
        if (a.action != CasinoActionPacket.SPIN || s.phase == 1) {
            return;
        }
        int[] l = a.list;
        int n = l.length / 3;
        int total = 0;
        for (int i = 0; i < n; i++) {
            int type = l[i * 3], val = l[i * 3 + 1], amt = l[i * 3 + 2];
            boolean ok = amt >= MIN_BET && amt <= maxBet(s) && type >= 0 && type <= 8 && (type != 0 || (val >= 0 && val <= 36)) && ((type != 7 && type != 8) || (val >= 0 && val <= 2));
            if (!ok) {
                return;
            }
            total += amt;
        }
        if (n == 0 || total > in.chips || total > maxBet(s)) {
            s.msg = total > in.chips ? "No tenéis tantas fichas." : "Apuesta inválida.";
            push(sp, in, s, dealer, false);
            return;
        }
        in.chips -= total;
        s.bets = l.clone();
        s.rouResult = Roulette.spin(dl.random);
        s.phase = 1;
        s.endAt = dl.getGameTime() + 120;
        s.delta = -total;
        s.msg = "No va más...";
        dealer.react(CroupierEntity.A_DEAL, 120);
        sound(dl, dealer.getX(), dealer.getY() + 1, dealer.getZ(), SoundEvents.BELL_BLOCK, 1.5f, 1.8f);
        d.setDirty();
        push(sp, in, s, dealer, false);
    }

    private static void actSlots(ServerLevel dl, DungeonData d, DungeonData.Instance in, Station s, CroupierEntity dealer, ServerPlayer sp, CasinoActionPacket a) {
        if (a.action == CasinoActionPacket.NEXT) {
            if (s.phase == 2) {
                s.phase = 0;
                s.msg = "¿Otra? Tira de mi palanca.";
                push(sp, in, s, dealer, false);
            }
            return;
        }
        if (a.action != CasinoActionPacket.SPIN || s.phase == 1) {
            return;
        }
        int amt = a.arg;
        if (amt < MIN_BET || amt > maxBet(s) || amt > in.chips) {
            s.msg = amt > in.chips ? "No tenéis tantas fichas." : "Apuesta inválida.";
            push(sp, in, s, dealer, false);
            return;
        }
        in.chips -= amt;
        s.slotBet = amt;
        s.reels = new int[]{Slots.symbol(dl.random), Slots.symbol(dl.random), Slots.symbol(dl.random)};
        s.slotMult = Slots.multiplier(s.reels[0], s.reels[1], s.reels[2]);
        s.phase = 1;
        s.endAt = dl.getGameTime() + 56;
        s.delta = -amt;
        s.msg = "*ka-chunk* ...";
        dealer.react(CroupierEntity.A_DEAL, 56);
        sound(dl, dealer.getX(), dealer.getY() + 1, dealer.getZ(), SoundEvents.PISTON_EXTEND, 1.0f, 1.4f);
        d.setDirty();
        push(sp, in, s, dealer, false);
    }

    // ------------------------------------------------------------------ mesas en curso
    private static void tickStation(ServerLevel dl, DungeonData.Instance in, Run run, Station s, List<ServerPlayer> ps, long t) {
        ServerPlayer p = s.user == null ? null : dl.getServer().getPlayerList().getPlayer(s.user);
        CroupierEntity dealer = (s.user != null || s.inFlight()) ? dealerOf(dl, s, in) : null;
        DungeonData d = DungeonData.get(dl.getServer());
        // ruleta y tragamonedas: terminan solas aunque el jugador se haya ido
        if (s.phase == 1 && t >= s.endAt && dealer != null) {
            if (s.game == ROU) {
                int pay = 0;
                for (int i = 0; i + 2 < s.bets.length; i += 3) {
                    pay += Roulette.pay(s.bets[i], s.bets[i + 1], s.bets[i + 2], s.rouResult);
                }
                int stake = 0;
                for (int i = 2; i < s.bets.length; i += 3) {
                    stake += s.bets[i];
                }
                in.chips += pay;
                s.delta = pay - stake;
                s.rouPay = pay;
                s.phase = 2;
                int n = s.rouResult;
                String col = n == 0 ? "VERDE" : Roulette.isRed(n) ? "ROJO" : "NEGRO";
                s.msg = (pay > stake ? "Sale el " + n + " " + col + ". " + pick(LINES_WIN, dl.random) : pay == stake ? "Sale el " + n + " " + col + ". Recuperas tu apuesta." : "Sale el " + n + " " + col + ". " + pick(LINES_LOSE, dl.random));
                dealer.react(pay > stake ? CroupierEntity.A_LOSE : CroupierEntity.A_WIN, 50);
                sound(dl, dealer.getX(), dealer.getY() + 1, dealer.getZ(), pay > stake ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.NOTE_BLOCK_BASS.value(), 1.2f, pay > stake ? 1.4f : 0.6f);
                d.setDirty();
            } else if (s.game == SLO) {
                int pay = s.slotBet * s.slotMult;
                in.chips += pay;
                s.delta = pay - s.slotBet;
                s.phase = 2;
                s.msg = s.slotMult >= 6 ? "¡¡JACKPOT!! La casa llora oro." : s.slotMult >= 1 ? (s.slotMult == 1 ? "Dos iguales: recuperas tu apuesta." : "¡Tres iguales!") : pick(LINES_LOSE, dl.random);
                dealer.react(s.slotMult > 1 ? CroupierEntity.A_WIN : s.slotMult == 0 ? CroupierEntity.A_LOSE : CroupierEntity.A_IDLE, 50);
                sound(dl, dealer.getX(), dealer.getY() + 1, dealer.getZ(), s.slotMult > 1 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.NOTE_BLOCK_BASS.value(), 1.3f, s.slotMult > 1 ? 1.2f : 0.6f);
                if (s.slotMult >= 6) {
                    dl.sendParticles(ParticleTypes.FIREWORK, dealer.getX(), dealer.getY() + 2.5, dealer.getZ(), 60, 1.2, 1.2, 1.2, 0.2);
                }
                d.setDirty();
            }
            if (p != null) {
                push(p, in, s, dealer, false);
            }
            if (s.user == null) {
                s.phase = 0;
            }
        }
        if (s.user == null) {
            return;
        }
        boolean gone = p == null || !p.isAlive() || p.distanceToSqr(dealer != null ? dealer : p) > 18 * 18 || DungeonManager.isExpelling(p) || p.level() != dl;
        if (gone || t - s.lastAct > 2400) {
            if (s.inFlight() && (s.game == BJ || s.game == VIP) && dealer != null) {
                s.bj.stand();
                settleBj(dl, in, s, dealer, d);
            }
            if (!s.inFlight()) {
                release(dl, s);
            }
        }
    }

    // ------------------------------------------------------------------ estado hacia el cliente
    private static void push(ServerPlayer sp, DungeonData.Instance in, Station s, CroupierEntity dealer, boolean open) {
        int[] a = new int[0], b = new int[0];
        int phase = 0, bet = 0, flags = 0;
        switch (s.game) {
            case BJ, VIP -> {
                Blackjack bj = s.bj;
                a = bj.player.stream().mapToInt(Integer::intValue).toArray();
                int[] dh = bj.dealer.stream().mapToInt(Integer::intValue).toArray();
                if (bj.phase == Blackjack.PLAYING && dh.length > 1) {
                    dh[1] = -1;
                }
                b = dh;
                phase = bj.phase;
                bet = bj.bet;
                if (bj.canDouble() && bj.bet <= in.chips) {
                    flags |= 1;
                }
                if (bj.streak >= 2) {
                    flags |= 2;
                }
            }
            case ROU -> {
                a = s.bets;
                b = new int[]{s.phase == 2 || s.phase == 1 ? s.rouResult : -1, Math.max(0, (int) (s.endAt - sp.level().getGameTime()))};
                phase = s.phase;
            }
            default -> {
                a = s.reels;
                b = new int[]{s.slotMult, Math.max(0, (int) (s.endAt - sp.level().getGameTime()))};
                phase = s.phase;
                bet = s.slotBet;
            }
        }
        new CasinoStatePacket(open, s.game, dealer.getId(), phase, in.chips, goal(in), s.zone, bet, minBet(s), Math.min(maxBet(s), Math.max(0, in.chips)), flags, a, b, s.msg, s.delta, s.result).sendTo(sp);
    }

    // ------------------------------------------------------------------ comandos de desarrollo
    /** Comando de desarrollo: abre o cierra las cintas hasta la zona n. */
    public static void debugOpen(ServerLevel dl, DungeonData.Instance in, int upTo) {
        int cx = cxOf(in);
        for (int k = 0; k < 4; k++) {
            CasinoBuilder.setGate(dl, cx, k, k >= upTo);
        }
    }

    /** Comando de desarrollo: fija las fichas del grupo. */
    public static void debugChips(DungeonData.Instance in, int chips) {
        in.chips = chips;
    }

    public static void debugStage(ServerLevel dl, DungeonData d, DungeonData.Instance in, int stage) {
        Run run = RUNS.computeIfAbsent(in.id, k -> new Run());
        run.started = true;
        run.seen = dl.getGameTime();
        if (in.chipBase <= 0) {
            in.chipBase = 300;
        }
        if (in.chips <= 0) {
            in.chips = in.chipBase;
        }
        in.stage = stage;
        int cx = cxOf(in);
        for (int k = 0; k < 4; k++) {
            CasinoBuilder.setGate(dl, cx, k, k >= stage);
        }
        d.setDirty();
    }
}
