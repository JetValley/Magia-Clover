package com.jetvalley.magiaclover.world;

import com.jetvalley.magiaclover.entity.CurseEntity;
import com.jetvalley.magiaclover.entity.ShinBossEntity;
import com.jetvalley.magiaclover.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Máquina de etapas de la mazmorra Shinjuku (in.stage):
 * 0 calle · 1 oleada de maldiciones · 2 camino al metro · 3 Soren en el andén · 4 salida del metro · 5 Magmor en la plaza ·
 * 6 torre y azoteas · 7 Aurelio · 8 camino a la calle final · 9 Noxael (escena de invocación y combate) · 10 terminado.
 */
public final class ShinjukuManager {
    private static final Map<Integer, Integer> DONE = new HashMap<>();
    private static final Map<Integer, Long> SEEN = new HashMap<>();
    private static final Map<Integer, Long> STAGE_T = new HashMap<>();
    private static final Map<Integer, Integer> WAVE_LEFT = new HashMap<>();
    private static final Map<Integer, Long> WAVE_T = new HashMap<>();

    private ShinjukuManager() {
    }

    public static void globalTick(MinecraftServer server, long t) {
    }

    /** Lo llaman los jefes al morir: which 0 = Soren, 1 = Magmor, 3 = Aurelio. */
    public static void bossDone(ServerLevel lv, int inst, int which) {
        if (inst >= 0) {
            DONE.merge(inst, 1 << which, (a, b) -> a | b);
        }
    }

    private static final java.util.Set<Long> BOSS_SEEN = new java.util.HashSet<>();

    /** Respaldo: true cuando un jefe visto vivo ya no existe (muerto o descartado) aunque no haya llegado el aviso de muerte. */
    private static boolean bossGone(ServerLevel dl, DungeonData.Instance in, ShinBossEntity.Kind k) {
        long key = in.id * 16L + k.ordinal();
        boolean alive = !dl.getEntities((Entity) null, range(in), e -> e instanceof ShinBossEntity b && b.kind == k && b.isAlive()).isEmpty();
        if (alive) {
            BOSS_SEEN.add(key);
            return false;
        }
        return BOSS_SEEN.remove(key);
    }

    // ------------------------------------------------------------------ utilidades
    private static AABB range(DungeonData.Instance in) {
        double x0 = in.id * DungeonBuilder.SLOT;
        return new AABB(x0, -64, -20, x0 + DungeonBuilder.SLOT, 320, 1100);
    }

    private static void gates(ServerLevel dl, DungeonData.Instance in, int room, boolean closed) {
        if (room < in.rooms.size()) {
            DungeonManager.setGates(dl, in.rooms.get(room), closed);
        }
    }

    private static void stage(DungeonData d, DungeonData.Instance in, int s, long t) {
        in.stage = s;
        STAGE_T.put(in.id, t);
        d.setDirty();
    }

    private static void say(List<ServerPlayer> ps, String msg) {
        for (ServerPlayer p : ps) {
            p.displayClientMessage(Component.literal(msg), true);
        }
    }

    private static float hpScale(int n) {
        return 1f + 0.55f * Math.max(0, n - 1);
    }

    private static ShinBossEntity boss(ServerLevel dl, ShinBossEntity.Kind k, double x, double y, double z, int inst) {
        ShinBossEntity e = ModEntities.SHIN.get(k).get().create(dl);
        e.moveTo(x, y, z, 0f, 0f);
        e.inst = inst;
        dl.addFreshEntity(e);
        return e;
    }

    private static void chest(ServerLevel dl, BlockPos pos, int tier) {
        dl.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST), 3);
        DungeonManager.fillLoot(dl, pos, 3, tier, dl.random);
        dl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 40, 0.5, 0.8, 0.5, 0.05);
    }

    private static int maxZ(List<ServerPlayer> ps) {
        int z = Integer.MIN_VALUE;
        for (ServerPlayer p : ps) {
            if (p.isAlive() && !p.isSpectator()) {
                z = Math.max(z, p.getBlockZ());
            }
        }
        return z;
    }

    private static void clean(ServerLevel dl, DungeonData.Instance in) {
        for (Entity e : dl.getEntities((Entity) null, range(in), e -> e instanceof ShinBossEntity || (e instanceof Mob && e.getTags().contains("shin_wave")))) {
            e.discard();
        }
    }

    // ------------------------------------------------------------------ palancas de las compuertas
    // Al completar cada fase la salida sigue cerrada y aparece una palanca; al activarla se abre la siguiente zona.
    private static final int[] LV_Z = {144, 377, 502, 783};
    private static final int[] LV_DX = {0, -3, -2, 3};
    private static final int[] LV_Y0 = {66, 47, 66, 108};
    private static final String[] LV_NEXT = {"el camino al metro", "la salida a la superficie", "la torre", "la calle final"};
    private static final Map<Integer, Long> LV_HINT = new HashMap<>();
    /** Fase de la palanca que está esperando según la etapa (2 -> 0, 4 -> 1, 6 -> 2, 8 -> 3), o -1. */
    private static int leverPhase(int stage) {
        return stage == 2 ? 0 : stage == 4 ? 1 : stage == 6 ? 2 : stage == 8 ? 3 : -1;
    }

    private static BlockPos leverPos(ServerLevel dl, int cx, int phase) {
        int x = cx + LV_DX[phase], z = LV_Z[phase];
        for (int y = LV_Y0[phase]; y > LV_Y0[phase] - 20; y--) {
            BlockPos bp = new BlockPos(x, y, z);
            BlockState st = dl.getBlockState(bp);
            if (st.is(Blocks.LEVER)) {
                return bp;
            }
            if (!st.isAir()) {
                return bp.above();
            }
        }
        return new BlockPos(x, LV_Y0[phase] - 20, z);
    }

    private static boolean exitClosed(ServerLevel dl, DungeonData.Room r) {
        if (r.gates.size() < 2) {
            return false;
        }
        int[] g = r.gates.get(1);
        return !dl.getBlockState(new BlockPos((g[0] + g[3]) / 2, g[1] + 1, g[2])).isAir();
    }

    private static void placeLever(ServerLevel dl, int cx, int phase) {
        BlockPos lp = leverPos(dl, cx, phase);
        if (!dl.getBlockState(lp).is(Blocks.LEVER)) {
            dl.setBlock(lp.below(), Blocks.SEA_LANTERN.defaultBlockState(), 3);
            dl.setBlock(lp, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR)
                    .setValue(LeverBlock.FACING, Direction.SOUTH).setValue(LeverBlock.POWERED, false), 3);
        }
        AABB box = new AABB(lp).inflate(3, 4, 3);
        for (Entity e : dl.getEntities((Entity) null, box, e -> e.getTags().contains("shin_lever"))) {
            e.discard();
        }
        Entity label = CasinoManager.sign(dl, lp.getX() + 0.5, lp.getY() + 1.7, lp.getZ() + 0.5, "§e§l⚡ PALANCA\n§7Abre " + LV_NEXT[phase], 1.1f);
        if (label != null) {
            label.addTag("shin_lever");
        }
        dl.playSound(null, lp, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.4f, 1.1f);
        dl.sendParticles(ParticleTypes.END_ROD, lp.getX() + 0.5, lp.getY() + 0.9, lp.getZ() + 0.5, 40, 0.4, 0.7, 0.4, 0.05);
    }

    private static void removeLabel(ServerLevel dl, BlockPos lp) {
        for (Entity e : dl.getEntities((Entity) null, new AABB(lp).inflate(3, 4, 3), e -> e.getTags().contains("shin_lever"))) {
            e.discard();
        }
    }

    /** Fase terminada: la entrada se abre, la salida espera y aparece la palanca. */
    private static void phaseDone(ServerLevel dl, DungeonData d, DungeonData.Instance in, int phase, int cx, long t, List<ServerPlayer> ps, String msg) {
        if (phase < in.rooms.size()) {
            DungeonManager.setGate(dl, in.rooms.get(phase), 0, false);
        }
        placeLever(dl, cx, phase);
        BlockPos lp = leverPos(dl, cx, phase);
        setSpawn(d, in, lp.getX(), lp.getY(), lp.getZ() - 3);
        LV_HINT.put(in.id, t);
        say(ps, msg);
    }

    /** Vigila la palanca de la fase en espera: al activarla se abre la compuerta de salida. */
    private static void leverCheck(ServerLevel dl, DungeonData d, DungeonData.Instance in, List<ServerPlayer> ps, int cx, int phase, long t) {
        if (phase < 0 || phase >= in.rooms.size() || t % 3 != 0) {
            return;
        }
        BlockPos lp = leverPos(dl, cx, phase);
        if (!dl.isLoaded(lp)) {
            return;
        }
        DungeonData.Room r = in.rooms.get(phase);
        BlockState ls = dl.getBlockState(lp);
        if (!ls.is(Blocks.LEVER)) {
            // partida guardada antes de las palancas, o la palanca se perdió: si la salida sigue cerrada, vuelve a aparecer
            if (exitClosed(dl, r)) {
                placeLever(dl, cx, phase);
            }
            return;
        }
        if (ls.getValue(LeverBlock.POWERED)) {
            if (exitClosed(dl, r)) {
                DungeonManager.setGate(dl, r, 1, false);
                removeLabel(dl, lp);
                dl.sendParticles(ParticleTypes.ELECTRIC_SPARK, lp.getX() + 0.5, lp.getY() + 1, lp.getZ() + 0.5, 50, 0.5, 0.8, 0.5, 0.2);
                switch (phase) {
                    case 0 -> setSpawn(d, in, cx, 64, ShinjukuBuilder.Z_PAV0 - 6);
                    case 1 -> setSpawn(d, in, cx, 64, ShinjukuBuilder.Z_KIOSK1 + 2);
                    case 2 -> setSpawn(d, in, cx, 64, ShinjukuBuilder.Z_TOWER0 - 4);
                    default -> setSpawn(d, in, cx, ShinjukuBuilder.GOJO_Y + 1, ShinjukuBuilder.Z_GOJO1 - 4);
                }
                say(ps, "§b⚡ La compuerta se abre: sigue hacia " + LV_NEXT[phase] + ".");
            }
        } else if (t - LV_HINT.getOrDefault(in.id, 0L) >= 120 && exitClosed(dl, r)) {
            LV_HINT.put(in.id, t);
            for (ServerPlayer p : ps) {
                if (p.isAlive() && !p.isSpectator() && Math.abs(p.getZ() - lp.getZ()) < 45) {
                    p.displayClientMessage(Component.literal("§e⚡ Activa la palanca para abrir " + LV_NEXT[phase] + "."), true);
                }
            }
        }
    }

    // ------------------------------------------------------------------ tick
    public static void tick(ServerLevel dl, DungeonData d, DungeonData.Instance in, List<ServerPlayer> ps, long t) {
        if (!in.built || ps.isEmpty()) {
            return;
        }
        int cx = in.origin.getX() + DungeonBuilder.SLOT / 2;
        Long seen = SEEN.get(in.id);
        SEEN.put(in.id, t);
        if (seen == null || t - seen > 80) {
            fresh(dl, d, in, ps, t);
        }
        if (t % 400 == 0) {
            weather(ps);
        }
        int z = maxZ(ps);
        int done = DONE.getOrDefault(in.id, 0);
        switch (in.stage) {
            case 0 -> {
                if (z >= ShinjukuBuilder.Z_W1 + 4) {
                    gates(dl, in, 0, true);
                    spawnWave(dl, in, cx, ps.size());
                    say(ps, "§d✦ Una oleada de maldiciones cae sobre la calle...");
                    stage(d, in, 1, t);
                }
            }
            case 1 -> {
                if (t % 10 == 0 && t - STAGE_T.getOrDefault(in.id, t) > 60) {
                    List<Entity> wave = dl.getEntities((Entity) null, range(in), e -> e instanceof CurseEntity && e.getTags().contains("shin_wave") && e.isAlive());
                    long left = wave.size();
                    // respaldo: si quedan pocas maldiciones atascadas (sin morir durante 45 s), se disipan
                    Integer prev = WAVE_LEFT.get(in.id);
                    if (prev == null || prev != left) {
                        WAVE_LEFT.put(in.id, (int) left);
                        WAVE_T.put(in.id, t);
                    } else if (left > 0 && left <= 3 && t - WAVE_T.getOrDefault(in.id, t) > 900) {
                        for (Entity e : wave) {
                            dl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, e.getX(), e.getY() + 1, e.getZ(), 20, 0.4, 0.6, 0.4, 0.05);
                            e.discard();
                        }
                        left = 0;
                    }
                    if (left == 0) {
                        WAVE_LEFT.remove(in.id);
                        phaseDone(dl, d, in, 0, cx, t, ps, "§a✔ Calle despejada. §eActiva la palanca §apara abrir el camino al metro.");
                        stage(d, in, 2, t);
                    }
                }
            }
            case 2 -> {
                leverCheck(dl, d, in, ps, cx, 0, t);
                if (z >= ShinjukuBuilder.Z_HALL0 + 8) {
                    gates(dl, in, 1, true);
                    ShinBossEntity s = boss(dl, ShinBossEntity.Kind.SOREN, cx + 0.5, 44, 272, in.id);
                    s.setBossHealth(560 * hpScale(ps.size()));
                    s.hallX = cx + 0.5;
                    s.hallY = 44;
                    s.hallZ0 = ShinjukuBuilder.Z_HALL0 + 6;
                    s.hallZ1 = ShinjukuBuilder.Z_HALL1 - 6;
                    ShinBossEntity u = boss(dl, ShinBossEntity.Kind.UMBRA, cx + 0.5, 44.7, 270, in.id);
                    u.setOwner(s);
                    DONE.remove(in.id);
                    say(ps, "§2✦ Soren, Filo del Andén, y su espíritu Umbra te cierran el paso.");
                    stage(d, in, 3, t);
                }
            }
            case 3 -> {
                if ((done & 1) != 0 || bossGone(dl, in, ShinBossEntity.Kind.SOREN)) {
                    DONE.remove(in.id);
                    chest(dl, new BlockPos(cx + 10, 44, ShinjukuBuilder.Z_HALL1 - 12), 2);
                    phaseDone(dl, d, in, 1, cx, t, ps, "§a✔ Soren ha caído. §eActiva la palanca §apara abrir la salida a la superficie.");
                    stage(d, in, 4, t);
                }
            }
            case 4 -> {
                leverCheck(dl, d, in, ps, cx, 1, t);
                if (z >= ShinjukuBuilder.Z_PLAZA0 + 8) {
                    gates(dl, in, 2, true);
                    ShinBossEntity m = boss(dl, ShinBossEntity.Kind.MAGMOR, cx + 0.5, 64, ShinjukuBuilder.PLAZA_CZ + 16, in.id);
                    m.setBossHealth(680 * hpScale(ps.size()));
                    m.ax = cx + 0.5;
                    m.az = ShinjukuBuilder.PLAZA_CZ + 0.5;
                    m.fy = 64;
                    DONE.remove(in.id);
                    say(ps, "§6✦ Magmor, Herrero de Ceniza, golpea el yunque de la calle.");
                    stage(d, in, 5, t);
                }
            }
            case 5 -> {
                if ((done & 2) != 0 || bossGone(dl, in, ShinBossEntity.Kind.MAGMOR)) {
                    DONE.remove(in.id);
                    chest(dl, new BlockPos(cx + 4, 64, ShinjukuBuilder.Z_PLAZA1 - 5), 2);
                    phaseDone(dl, d, in, 2, cx, t, ps, "§a✔ Magmor se apaga. §eActiva la palanca §apara abrir el paso a la torre.");
                    stage(d, in, 6, t);
                }
            }
            case 6 -> {
                leverCheck(dl, d, in, ps, cx, 2, t);
                parkour(dl, in, ps, cx);
                if (z >= ShinjukuBuilder.Z_GOJO0 + 6) {
                    gates(dl, in, 3, true);
                    ShinBossEntity a = boss(dl, ShinBossEntity.Kind.AURELIO, cx + 0.5, ShinjukuBuilder.GOJO_Y + 1, (ShinjukuBuilder.Z_GOJO0 + ShinjukuBuilder.Z_GOJO1) / 2 + 0.5, in.id);
                    a.setBossHealth(700 * hpScale(ps.size()));
                    a.ax = cx + 0.5;
                    a.az = a.getZ();
                    a.fy = ShinjukuBuilder.GOJO_Y + 1;
                    DONE.remove(in.id);
                    say(ps, "§e✦ Aurelio, Vigía del Alba, te espera en la azotea.");
                    stage(d, in, 7, t);
                }
            }
            case 7 -> {
                if ((done & 8) != 0 || bossGone(dl, in, ShinBossEntity.Kind.AURELIO)) {
                    DONE.remove(in.id);
                    chest(dl, new BlockPos(cx - 4, ShinjukuBuilder.GOJO_Y + 1, ShinjukuBuilder.Z_GOJO1 - 8), 3);
                    phaseDone(dl, d, in, 3, cx, t, ps, "§a✔ El alba se disipa. §eActiva la palanca §apara abrir el camino a la calle final.");
                    stage(d, in, 8, t);
                }
            }
            case 8 -> {
                leverCheck(dl, d, in, ps, cx, 3, t);
                if (z >= ShinjukuBuilder.FINAL_CZ - 52) {
                    // el jefe solo despierta cuando todos los jugadores están cerca del Invocador
                    double sx = cx + 0.5, sz = ShinjukuBuilder.FINAL_CZ - 18 + 0.5;
                    int far = 0;
                    for (ServerPlayer p : ps) {
                        if (!p.isSpectator() && Math.hypot(p.getX() - sx, p.getZ() - sz) > 32) {
                            far++;
                        }
                    }
                    if (far > 0) {
                        if (t % 40 == 0) {
                            say(ps, "§8Algo espera en la calle... §7(faltan " + far + " jugador(es) por acercarse)");
                        }
                        return;
                    }
                    spawnFinal(dl, in, cx, ps.size());
                    say(ps, "§8Algo se agita en el centro de la calle...");
                    stage(d, in, 9, t);
                }
            }
            case 9 -> {
                if ((done & 16) != 0) {
                    DONE.remove(in.id);
                    chest(dl, new BlockPos(cx + 4, 64, ShinjukuBuilder.FINAL_CZ + 4), 3);
                    ExitPortals.spawn(dl, in.arenaCenter, 63, 3);
                    say(ps, "§6✔ Noxael ha caído. Shinjuku descansa...");
                    for (ServerPlayer rp : ps) {
                        if (!rp.getInventory().contains(new net.minecraft.world.item.ItemStack(com.jetvalley.magiaclover.registry.ModItems.NOXAEL_EYE.get()))) {
                            if (!rp.getInventory().add(new net.minecraft.world.item.ItemStack(com.jetvalley.magiaclover.registry.ModItems.NOXAEL_EYE.get()))) {
                                rp.drop(new net.minecraft.world.item.ItemStack(com.jetvalley.magiaclover.registry.ModItems.NOXAEL_EYE.get()), false);
                            }
                            rp.sendSystemMessage(net.minecraft.network.chat.Component.literal("§5✦ Obtienes el Ojo de Noxael: ofrécelo en el altar para evolucionar tu grimorio."));
                        }
                    }
                    in.bossDead = true;
                    in.finished = t;
                    stage(d, in, 10, t);
                }
            }
            default -> {
            }
        }
    }

    /** Jefe final: el Invocador hace los sellos, aparece Noxael vendado detrás de él y la escena se desarrolla dentro del propio jefe. */
    private static void spawnFinal(ServerLevel dl, DungeonData.Instance in, int cx, int n) {
        double sx = cx + 0.5, sz = ShinjukuBuilder.FINAL_CZ - 18 + 0.5;
        ShinBossEntity sm = boss(dl, ShinBossEntity.Kind.SUMMONER, sx, 64, sz, in.id);
        sm.setYRot(180f);
        ShinBossEntity nx = ModEntities.SHIN.get(ShinBossEntity.Kind.NOXAEL).get().create(dl);
        nx.moveTo(sx, 64, sz + 5.5, 180f, 0f);
        nx.inst = in.id;
        nx.setBossHealth(2000 * hpScale(n));
        nx.ax = cx + 0.5;
        nx.az = ShinjukuBuilder.FINAL_CZ + 0.5;
        nx.fy = 64;
        nx.beginIntro(sm);
        sm.setOwner(nx);
        DONE.remove(in.id);
        dl.addFreshEntity(nx);
    }

    /** Comando de desarrollo: salta a una etapa de Shinjuku (limpia jefes, abre puertas y te lleva al punto de entrada). */
    public static boolean debugStage(ServerPlayer pl, int n) {
        DungeonData d = DungeonData.get(pl.getServer());
        DungeonData.Instance in = d.byId(Math.floorDiv(pl.getBlockX(), DungeonBuilder.SLOT));
        if (in == null || in.theme != 3) {
            return false;
        }
        ServerLevel dl = pl.serverLevel();
        int cx = in.origin.getX() + DungeonBuilder.SLOT / 2;
        clean(dl, in);
        DONE.remove(in.id);
        for (int i = 0; i < 4; i++) {
            gates(dl, in, i, false);
        }
        int[][] at = {{64, ShinjukuBuilder.Z_SPAWN}, {64, ShinjukuBuilder.Z_W1 - 6}, {64, ShinjukuBuilder.Z_PAV0 - 6}, {44, ShinjukuBuilder.Z_HALL0 + 2},
                {64, ShinjukuBuilder.Z_KIOSK1 + 2}, {64, ShinjukuBuilder.Z_PLAZA0 + 2}, {64, ShinjukuBuilder.Z_TOWER0 - 4},
                {ShinjukuBuilder.GOJO_Y + 1, ShinjukuBuilder.Z_GOJO0 - 3}, {ShinjukuBuilder.GOJO_Y + 1, ShinjukuBuilder.Z_GOJO1 - 4}, {64, ShinjukuBuilder.FINAL_CZ - 60}};
        int[] s = at[n];
        in.stage = n == 1 ? 0 : n == 3 ? 2 : n == 5 ? 4 : n == 7 ? 6 : n == 9 ? 8 : n;
        setSpawn(d, in, cx, s[0], s[1]);
        STAGE_T.put(in.id, pl.level().getGameTime());
        pl.getPersistentData().putBoolean("magia_dm_bypass", true);
        pl.teleportTo(dl, cx + 0.5, s[0], s[1] + 0.5, 0, 0);
        return true;
    }

    // ------------------------------------------------------------------ llegada / reinicio
    private static void fresh(ServerLevel dl, DungeonData d, DungeonData.Instance in, List<ServerPlayer> ps, long t) {
        weather(ps);
        int cx = in.origin.getX() + DungeonBuilder.SLOT / 2;
        if (in.stage == 1 || in.stage == 3 || in.stage == 5 || in.stage == 7 || in.stage == 9) {
            clean(dl, in);
            DONE.remove(in.id);
            BOSS_SEEN.removeIf(k -> k / 16 == in.id);
            int prev = in.stage - 1;
            int room = in.stage == 1 ? 0 : in.stage == 3 ? 1 : in.stage == 5 ? 2 : in.stage == 9 ? 4 : 3;
            gates(dl, in, room, false);
            in.stage = prev;
            switch (prev) {
                case 0 -> setSpawn(d, in, cx, 64, ShinjukuBuilder.Z_SPAWN);
                case 2 -> setSpawn(d, in, cx, 64, ShinjukuBuilder.Z_PAV0 - 6);
                case 4 -> setSpawn(d, in, cx, 64, ShinjukuBuilder.Z_KIOSK1 + 2);
                case 8 -> setSpawn(d, in, cx, 64, ShinjukuBuilder.Z_FINAL0 + 2);
                default -> setSpawn(d, in, cx, ShinjukuBuilder.ROOF0 + 1, ShinjukuBuilder.Z_TOWER1 - 6);
            }
            STAGE_T.put(in.id, t);
            d.setDirty();
            say(ps, "§7El combate se reinicia...");
        }
    }

    private static void weather(List<ServerPlayer> ps) {
        for (ServerPlayer p : ps) {
            p.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, 0f));
            p.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE, 0f));
        }
    }

    private static void setSpawn(DungeonData d, DungeonData.Instance in, int x, int y, int z) {
        in.spawn = new BlockPos(x, y, z);
        d.setDirty();
    }

    // ------------------------------------------------------------------ oleada
    private static void spawnWave(ServerLevel dl, DungeonData.Instance in, int cx, int n) {
        var rnd = dl.random;
        int commons = 4 * n, temidas = 2 * n, elites = Math.max(1, n / 2);
        for (int i = 0; i < commons + temidas + elites; i++) {
            CurseEntity.Tier tier = i < commons ? CurseEntity.Tier.COMUN : i < commons + temidas ? CurseEntity.Tier.TEMIDA : CurseEntity.Tier.ELITE;
            CurseEntity.Species sp = CurseEntity.Species.values()[rnd.nextInt(3)];
            EntityType<CurseEntity> type = ModEntities.CURSES.get(ModEntities.curseName(sp, tier)).get();
            CurseEntity e = type.create(dl);
            double x = cx + 0.5 + (rnd.nextDouble() - 0.5) * 24;
            double z = ShinjukuBuilder.Z_W1 + 10 + rnd.nextDouble() * (ShinjukuBuilder.Z_W2 - ShinjukuBuilder.Z_W1 - 20);
            e.moveTo(x, sp == CurseEntity.Species.PULPO ? 67 : 64, z, rnd.nextFloat() * 360, 0);
            e.addTag("shin_wave");
            e.setPersistenceRequired();
            dl.addFreshEntity(e);
            dl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, 65, z, 14, 0.4, 0.8, 0.4, 0.04);
        }
        dl.playSound(null, cx, 66, ShinjukuBuilder.Z_W1 + 30, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.5f, 1.2f);
    }

    // ------------------------------------------------------------------ parkour de azoteas
    private static void parkour(ServerLevel dl, DungeonData.Instance in, List<ServerPlayer> ps, int cx) {
        int[][] roofs = ShinjukuBuilder.ROOFS;
        for (ServerPlayer p : ps) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
                continue;
            }
            int cp = p.getPersistentData().getInt("shin_cp");   // 0 = azotea de la torre, i+1 = azotea i
            int zz = p.getBlockZ();
            for (int i = 0; i < roofs.length; i++) {
                if (zz >= roofs[i][0] && zz <= roofs[i][1] && p.getY() >= roofs[i][4] + 0.9 && p.onGround()) {
                    if (i + 1 > cp) {
                        p.getPersistentData().putInt("shin_cp", i + 1);
                    }
                }
            }
            if (p.getY() < 94 && zz > ShinjukuBuilder.Z_TOWER1 - 2 && zz < ShinjukuBuilder.Z_GOJO0) {
                // cualquier caída del parkour: de vuelta al inicio, sin daño
                p.teleportTo(dl, cx + 0.5, ShinjukuBuilder.ROOF0 + 1, ShinjukuBuilder.Z_TOWER1 - 6, p.getYRot(), 0);
                p.fallDistance = 0;
                p.setDeltaMovement(0, 0, 0);
                p.hurtMarked = true;
                p.getPersistentData().putInt("shin_cp", 0);
                p.displayClientMessage(Component.literal("§7Caes al vacío... y vuelves al inicio del parkour."), true);
            }
        }
    }
}
