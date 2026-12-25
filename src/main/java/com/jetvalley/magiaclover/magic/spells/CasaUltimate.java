package com.jetvalley.magiaclover.magic.spells;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.entity.CardSoldierEntity;
import com.jetvalley.magiaclover.entity.MagiaBoss;
import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.MagicUtil;
import com.jetvalley.magiaclover.magic.Party;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.jetvalley.magiaclover.magic.gambit.Gambit;
import com.jetvalley.magiaclover.magic.gambit.GiantDie;
import com.jetvalley.magiaclover.network.GambitFxPacket;
import com.jetvalley.magiaclover.registry.ModEntities;
import com.jetvalley.magiaclover.registry.ModSounds;
import com.jetvalley.magiaclover.world.CasinoArena;
import com.jetvalley.magiaclover.world.DungeonManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * Ultimate "La Casa Siempre Gana": un círculo crece en el suelo y, a los 3.5 s, todos los que sigan dentro de 60 bloques
 * son llevados a la carpa del casino (dimensión propia, sin romper nada). Dos guantes gigantes lanzan dados enormes
 * que rebotan por la pista; cada dado decide un evento caótico. Tras cinco rondas sale el 777 que arrasa todo.
 * En mazmorras no hay teletransporte: la ultimate ocurre en el sitio, sin tocar el terreno.
 */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID)
public final class CasaUltimate {
    private static final Random RNG = new Random();

    static final int GROW_TICKS = 70;
    static final int ROUNDS = 5;
    static final double TP_RANGE = 60;
    static final double IN_PLACE_R = 40;
    static final String RET = "magia_house_ret";

    // ---- eventos
    static final int E_COINS = 0, E_CARDS = 1, E_CANNONS = 2, E_SLOT = 3, E_WHEEL = 4, E_DICE_RAIN = 5, E_CHIPS = 6,
            E_SPOT = 7, E_TILES = 8, E_SOLDIERS = 9, E_STREAK = 10, E_DOUBLE = 11, E_TOWERS = 12, E_BOMB = 13, E_FINAL = 14;

    private static final int[][] POOLS = {
            {E_COINS, E_STREAK, E_TOWERS, E_SOLDIERS},
            {E_CARDS, E_CANNONS, E_BOMB, E_CARDS},
            {E_CANNONS, E_SPOT, E_CHIPS, E_TOWERS},
            {E_SLOT, E_TILES, E_SOLDIERS, E_SPOT},
            {E_WHEEL, E_DICE_RAIN, E_CHIPS, E_BOMB},
            {E_DOUBLE, E_DICE_RAIN, E_WHEEL, E_SLOT}};

    private static final class Ret {
        ResourceKey<Level> dim;
        double x, y, z;
        float yaw, pitch;

        CompoundTag tag() {
            CompoundTag t = new CompoundTag();
            t.putString("dim", dim.location().toString());
            t.putDouble("x", x);
            t.putDouble("y", y);
            t.putDouble("z", z);
            t.putFloat("yaw", yaw);
            t.putFloat("pitch", pitch);
            return t;
        }

        static Ret of(CompoundTag t) {
            Ret r = new Ret();
            r.dim = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(t.getString("dim")));
            r.x = t.getDouble("x");
            r.y = t.getDouble("y");
            r.z = t.getDouble("z");
            r.yaw = t.getFloat("yaw");
            r.pitch = t.getFloat("pitch");
            return r;
        }

        static Ret here(Entity e) {
            Ret r = new Ret();
            r.dim = e.level().dimension();
            r.x = e.getX();
            r.y = e.getY();
            r.z = e.getZ();
            r.yaw = e.getYRot();
            r.pitch = e.getXRot();
            return r;
        }
    }

    private static final class Ev {
        int type;
        int end;
    }

    /** Ticks del show de luces antes de revelar el evento y espera total desde que el dado se detiene. */
    private static final int LEAD = 56;
    private static final int REVEAL_DELAY = 40;

    private static final class AD {
        GiantDie d;
        int face;
        boolean launched;
        boolean revealed;
        boolean noDouble;
        int launchAge;
        int est;
        Vec3 rest = Vec3.ZERO;
        boolean spot;
    }

    /** Ficha gigante que rueda (modo 0) o reflector que recorre la pista (modo 1). */
    private static final class Roller {
        int mode;
        int born;
        int life;
        double x, z, vx, vz, r;
        double ox, oz, ax, az, wx, wz, px, pz;
        int lastHit;
    }

    private static final class S {
        int drumUntil;
        final ServerPlayer o;
        final ServerLevel home;
        ServerLevel lv;
        Vec3 homeC;
        Vec3 c;
        boolean arena, inPlace, over, gathered, built;
        int slot = -1;
        double floorY, zoneR, wallR, ang;
        int age, t0, phase, round, roundStart, pending, finAt = -1, side, buildNext = -CasinoArena.HALF_EXTENT;
        final List<AD> dice = new ArrayList<>();
        final List<Ev> evs = new ArrayList<>();
        final List<Roller> rollers = new ArrayList<>();
        final Deque<Integer> recent = new ArrayDeque<>();
        final Map<UUID, Ret> rets = new LinkedHashMap<>();
        final Map<UUID, Ret> mobRets = new LinkedHashMap<>();
        final Set<BlockPos> temp = new HashSet<>();
        final Set<UUID> waveHit = new HashSet<>();

        S(ServerPlayer o) {
            this.o = o;
            this.home = o.serverLevel();
        }
    }

    private static final List<S> SESSIONS = new ArrayList<>();

    // ------------------------------------------------------------------ lanzamiento
    static int cast(ServerPlayer p, PlayerMagic m, SpellDef def) {
        for (S old : SESSIONS) {
            if (old.o == p && !old.over) {
                return def.cooldown;
            }
        }
        S s = new S(p);
        s.homeC = GambitSpells.ground(s.home, p.position());
        s.inPlace = DungeonManager.isDungeonDim(s.home.dimension());
        s.ang = RNG.nextDouble() * Math.PI * 2;
        ServerLevel cas = p.getServer().getLevel(DungeonManager.DIM_CASINO);
        if (!s.inPlace && cas != null) {
            s.slot = CasinoArena.allocate();
        }
        if (s.slot >= 0) {
            s.arena = true;
            s.lv = cas;
            s.c = CasinoArena.center(s.slot);
            s.floorY = CasinoArena.FLOOR_Y;
            s.zoneR = CasinoArena.PLAY_R;
            s.wallR = CasinoArena.PLAY_R;
            s.built = CasinoArena.isBuilt(cas, s.slot);
            if (s.built) {
                s.buildNext = CasinoArena.HALF_EXTENT + 1;
            }
            CasinoArena.clearEntities(cas, s.slot);
            GambitSpells.fx(s.home, s.homeC, GambitFxPacket.GROW, s.homeC, Vec3.ZERO, (float) TP_RANGE, 0, GROW_TICKS, 0);
            GambitSpells.sound(s.home, s.homeC, ModSounds.CASA_WHOOSH.get(), 5f, 0.5f);
            GambitSpells.sound(s.home, s.homeC, ModSounds.CASA_BELL.get(), 5f, 0.6f);
            GambitSpells.sound(s.home, s.homeC, SoundEvents.BEACON_ACTIVATE, 5f, 0.6f);
            MagicUtil.msg(p, "\u00A76\u00A7l\u00A1Corran fuera del c\u00EDrculo!");
        } else {
            s.lv = s.home;
            s.c = s.homeC;
            s.floorY = s.homeC.y;
            s.zoneR = IN_PLACE_R;
            s.wallR = 9999;
            s.phase = 1;
            s.t0 = 0;
            begin(s);
        }
        SESSIONS.add(s);
        return def.cooldown;
    }

    // ------------------------------------------------------------------ utilidades
    private static void snd(S s, Vec3 at, RegistryObject<SoundEvent> ev, float vol, float pitch) {
        GambitSpells.sound(s.lv, at, ev.get(), vol, pitch);
    }

    private static void fx(S s, int kind, Vec3 pos, Vec3 dir, float a, float b, int life, int extra) {
        GambitSpells.fx(s.lv, s.c, kind, pos, dir, a, b, life, extra);
    }

    private static void soon(S s, int delay, Runnable r) {
        GambitSpells.later(Math.max(0, delay), () -> {
            if (!s.over) {
                r.run();
            }
        });
    }

    private static double floorAt(S s, double x, double z) {
        return s.arena ? s.floorY : GambitSpells.ground(s.lv, new Vec3(x, s.floorY + 2, z)).y;
    }

    private static Vec3 pt(S s, double x, double z) {
        return new Vec3(x, floorAt(s, x, z), z);
    }

    private static Vec3 clampZone(S s, double x, double z) {
        double dx = x - s.c.x, dz = z - s.c.z;
        double d = Math.sqrt(dx * dx + dz * dz);
        double lim = s.zoneR * 0.95;
        if (d > lim) {
            x = s.c.x + dx / d * lim;
            z = s.c.z + dz / d * lim;
        }
        return pt(s, x, z);
    }

    private static List<LivingEntity> foes(S s, Vec3 at, double rad) {
        List<LivingEntity> out = new ArrayList<>();
        AABB box = new AABB(at.x - rad, at.y - 5, at.z - rad, at.x + rad, at.y + 9, at.z + rad);
        for (LivingEntity e : s.lv.getEntitiesOfClass(LivingEntity.class, box)) {
            if (e instanceof CardSoldierEntity || !MagicUtil.canHurt(e, s.o)) {
                continue;
            }
            double dx = e.getX() - at.x, dz = e.getZ() - at.z;
            if (dx * dx + dz * dz <= rad * rad) {
                out.add(e);
            }
        }
        return out;
    }

    private static List<ServerPlayer> friends(S s) {
        return GambitSpells.allies(s.lv, s.o, s.c, s.zoneR + 8);
    }

    private static void hurtFoe(S s, LivingEntity e, float dmg) {
        float d = dmg * Gambit.formMul(s.o);
        GambitSpells.hurt(s.o, e, e instanceof MagiaBoss ? d * 0.5f : d);
    }

    private static int blast(S s, Vec3 at, double rad, float dmg, int slow, double lift) {
        int n = 0;
        for (LivingEntity e : foes(s, at, rad)) {
            hurtFoe(s, e, dmg);
            if (slow > 0) {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slow, 2));
            }
            if (lift > 0 && !(e instanceof MagiaBoss)) {
                e.setDeltaMovement(e.getDeltaMovement().add(0, lift, 0));
                e.hurtMarked = true;
            }
            n++;
        }
        return n;
    }

    /** Punto objetivo: casi siempre sobre un enemigo, a veces al azar para que nadie esté seguro ni en los bordes. */
    private static Vec3 target(S s) {
        List<LivingEntity> fs = foes(s, s.c, s.zoneR + 6);
        if (!fs.isEmpty() && RNG.nextFloat() < 0.72f) {
            LivingEntity e = fs.get(RNG.nextInt(fs.size()));
            double a = RNG.nextDouble() * Math.PI * 2;
            double r = RNG.nextDouble() * 2.5;
            return clampZone(s, e.getX() + Math.cos(a) * r, e.getZ() + Math.sin(a) * r);
        }
        return randomPoint(s, 1.0);
    }

    private static Vec3 randomPoint(S s, double frac) {
        double a = RNG.nextDouble() * Math.PI * 2;
        double r = Math.sqrt(RNG.nextDouble()) * s.zoneR * 0.95 * frac;
        return pt(s, s.c.x + Math.cos(a) * r, s.c.z + Math.sin(a) * r);
    }

    private static void chips(S s, int n) {
        PlayerMagic mm = MagicCapability.of(s.o);
        mm.chips = Math.min(30, mm.chips + n);
        MagicManager.sync(s.o);
    }

    // ------------------------------------------------------------------ teletransporte
    private static final class Tp implements ITeleporter {
        final Vec3 pos;

        Tp(Vec3 pos) {
            this.pos = pos;
        }

        @Override
        public PortalInfo getPortalInfo(Entity entity, ServerLevel dest, Function<ServerLevel, PortalInfo> defaultPortalInfo) {
            return new PortalInfo(pos, Vec3.ZERO, entity.getYRot(), entity.getXRot());
        }

        @Override
        public boolean playTeleportSound(ServerPlayer player, ServerLevel sourceWorld, ServerLevel destWorld) {
            return false;
        }
    }

    private static boolean canTakeMob(Mob m, S s) {
        if (m instanceof MagiaBoss || m instanceof CardSoldierEntity || !m.isAlive() || m.isPassenger() || m.isVehicle() || m.isLeashed()
                || !m.canChangeDimensions() || m.isNoAi() && !(m instanceof Enemy)) {
            return false;
        }
        if (m instanceof net.minecraft.world.entity.TamableAnimal t && t.isTame()) {
            return false;
        }
        return (m instanceof Enemy || m.getTarget() instanceof Player) && MagicUtil.canHurt(m, s.o);
    }

    private static void gather(S s) {
        MinecraftServer srv = s.home.getServer();
        List<ServerPlayer> ps = new ArrayList<>();
        for (ServerPlayer q : new ArrayList<>(s.home.players())) {
            double dx = q.getX() - s.homeC.x, dz = q.getZ() - s.homeC.z;
            if (q.isAlive() && !q.isSpectator() && dx * dx + dz * dz <= TP_RANGE * TP_RANGE && Math.abs(q.getY() - s.homeC.y) < 100) {
                ps.add(q);
            }
        }
        if (!ps.contains(s.o)) {
            ps.add(0, s.o);
        }
        List<Mob> ms = new ArrayList<>();
        for (Mob m : s.home.getEntitiesOfClass(Mob.class, new AABB(s.homeC, s.homeC).inflate(TP_RANGE, 100, TP_RANGE))) {
            double dx = m.getX() - s.homeC.x, dz = m.getZ() - s.homeC.z;
            if (dx * dx + dz * dz <= TP_RANGE * TP_RANGE && canTakeMob(m, s)) {
                ms.add(m);
            }
        }
        ms.sort((a, b) -> Double.compare(a.distanceToSqr(s.homeC), b.distanceToSqr(s.homeC)));
        if (ms.size() > 20) {
            ms = ms.subList(0, 20);
        }
        int n = ps.size();
        int i = 0;
        for (ServerPlayer q : ps) {
            Ret ret = Ret.here(q);
            q.getPersistentData().put(RET, ret.tag());
            s.rets.put(q.getUUID(), ret);
            boolean ally = Party.friendly(q, s.o);
            double a = s.ang + i * (Math.PI * 2 / n);
            double r = ally ? 4 + RNG.nextDouble() * 6 : 10 + RNG.nextDouble() * 5;
            double x = s.c.x + Math.cos(a) * r, z = s.c.z + Math.sin(a) * r;
            float yaw = (float) Math.toDegrees(Math.atan2(-(x - s.c.x), z - s.c.z)) + 0f;
            q.stopRiding();
            q.ejectPassengers();
            q.fallDistance = 0;
            q.teleportTo(s.lv, x, s.floorY, z, yaw, 8f);
            q.setDeltaMovement(Vec3.ZERO);
            MagicUtil.msg(q, "\u00A76\u00A7l\u00A1Bienvenido a la Casa! \u00A7eNadie sale hasta que acabe la partida.");
            i++;
        }
        for (Mob m : ms) {
            Ret ret = Ret.here(m);
            double a = RNG.nextDouble() * Math.PI * 2;
            double r = 18 + RNG.nextDouble() * 18;
            Vec3 at = new Vec3(s.c.x + Math.cos(a) * r, s.floorY, s.c.z + Math.sin(a) * r);
            Entity ne = m.changeDimension(s.lv, new Tp(at));
            if (ne != null) {
                s.mobRets.put(ne.getUUID(), ret);
                if (ne instanceof Mob nm) {
                    nm.setPersistenceRequired();
                }
            }
        }
        s.gathered = true;
        GambitSpells.sound(s.lv, s.c, ModSounds.CASA_JACKPOT.get(), 4f, 0.9f);
    }

    private static void returnPlayer(ServerPlayer q, Ret ret) {
        MinecraftServer srv = q.getServer();
        ServerLevel dest = srv.getLevel(ret.dim);
        q.getPersistentData().remove(RET);
        if (dest == null) {
            dest = srv.overworld();
            var sp = dest.getSharedSpawnPos();
            ret.x = sp.getX() + 0.5;
            ret.y = sp.getY() + 1;
            ret.z = sp.getZ() + 0.5;
        }
        q.stopRiding();
        q.fallDistance = 0;
        q.teleportTo(dest, ret.x, ret.y, ret.z, ret.yaw, ret.pitch);
        q.setDeltaMovement(Vec3.ZERO);
        q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 4, false, false));
    }

    private static void returnAll(S s) {
        if (!s.gathered) {
            return;
        }
        MinecraftServer srv = s.home.getServer();
        for (Map.Entry<UUID, Ret> en : s.rets.entrySet()) {
            ServerPlayer q = srv.getPlayerList().getPlayer(en.getKey());
            if (q != null && q.isAlive() && q.level().dimension() == DungeonManager.DIM_CASINO) {
                returnPlayer(q, en.getValue());
                MagicUtil.msg(q, "\u00A76La Casa cierra... \u00A7egracias por jugar.");
            }
        }
        for (Map.Entry<UUID, Ret> en : s.mobRets.entrySet()) {
            Entity e = s.lv.getEntity(en.getKey());
            ServerLevel dest = srv.getLevel(en.getValue().dim);
            if (e instanceof LivingEntity le && le.isAlive() && dest != null) {
                e.changeDimension(dest, new Tp(new Vec3(en.getValue().x, en.getValue().y, en.getValue().z)));
            }
        }
    }

    /** Se acaba la partida: devuelve a todos, quita lo temporal y libera la pista. */
    private static void end(S s) {
        if (s.over) {
            return;
        }
        s.over = true;
        GambitSpells.fx(s.lv, s.c, GambitFxPacket.ROUND, s.c, Vec3.ZERO, 0, 0, 1, 0);
        for (BlockPos bp : s.temp) {
            if (s.lv.isLoaded(bp)) {
                s.lv.setBlock(bp, Blocks.AIR.defaultBlockState(), 2 | 16);
            }
        }
        s.temp.clear();
        returnAll(s);
        if (s.arena) {
            CasinoArena.clearEntities(s.lv, s.slot);
            CasinoArena.release(s.slot);
        }
    }

    // ------------------------------------------------------------------ tick
    public static void tick() {
        if (SESSIONS.isEmpty()) {
            return;
        }
        for (Iterator<S> it = SESSIONS.iterator(); it.hasNext(); ) {
            S s = it.next();
            try {
                tickSession(s);
            } catch (RuntimeException ex) {
                com.mojang.logging.LogUtils.getLogger().warn("La Casa Siempre Gana: error en la partida", ex);
                end(s);
            }
            if (s.over) {
                it.remove();
            }
        }
    }

    private static void tickSession(S s) {
        if (s.over) {
            return;
        }
        s.age++;
        ServerPlayer o = s.o;
        if (!o.isAlive() || o.hasDisconnected()) {
            end(s);
            return;
        }
        if (s.phase == 0) {
            tickPrepare(s);
            return;
        }
        int t = s.age - s.t0;
        if (s.arena && s.age % 10 == 0) {
            contain(s);
        }
        stepRollers(s);
        stepDice(s);
        if (s.phase == 1) {
            if (t == 4) {
                snd(s, s.c, ModSounds.CASA_BELL, 5f, 0.8f);
            }
            if (t >= 70) {
                s.phase = 2;
                startRound(s);
            }
        } else if (s.phase == 2) {
            boolean quiet = s.pending <= 0 && s.age - s.roundStart > 90 && s.age >= lastEnd(s) - 30;
            if (quiet || s.age - s.roundStart > 360) {
                if (s.round < ROUNDS) {
                    startRound(s);
                } else {
                    startFinale(s);
                }
            }
        } else if (s.phase == 3) {
            tickFinale(s);
        }
    }

    private static int lastEnd(S s) {
        int e = 0;
        for (Iterator<Ev> it = s.evs.iterator(); it.hasNext(); ) {
            Ev ev = it.next();
            if (ev.end < s.age - 40) {
                it.remove();
            } else {
                e = Math.max(e, ev.end);
            }
        }
        return e;
    }

    /** Fase previa: construye la pista por tiras (sin trabarse) mientras el círculo crece. */
    private static void tickPrepare(S s) {
        if (!s.arena) {
            return;
        }
        if (s.buildNext <= CasinoArena.HALF_EXTENT) {
            int to = Math.min(CasinoArena.HALF_EXTENT, s.buildNext + 1);
            CasinoArena.buildStrip(s.lv, s.slot, s.buildNext, to);
            s.buildNext = to + 1;
            if (s.buildNext > CasinoArena.HALF_EXTENT) {
                CasinoArena.finishBuild(s.lv, s.slot);
                s.built = true;
            }
        }
        if (s.age >= GROW_TICKS) {
            if (!s.built) {
                CasinoArena.buildStrip(s.lv, s.slot, s.buildNext, CasinoArena.HALF_EXTENT);
                CasinoArena.finishBuild(s.lv, s.slot);
                s.built = true;
            }
            gather(s);
            s.phase = 1;
            s.t0 = s.age;
            begin(s);
        }
    }

    private static void begin(S s) {
        fx(s, GambitFxPacket.ULT, s.c, new Vec3(s.ang, s.inPlace ? 1 : 0, 0), (float) s.wallR, (float) s.floorY, 2800, s.arena ? 1 : 0);
        fx(s, GambitFxPacket.ROUND, s.c, Vec3.ZERO, 0, 0, 40, 100);
        snd(s, s.c, ModSounds.CASA_JACKPOT, 6f, 0.8f);
        snd(s, s.c, ModSounds.CASA_WHOOSH, 6f, 0.6f);
        MagicUtil.msg(s.o, "\u00A76\u00A7lLA CASA SIEMPRE GANA");
    }

    /** Pared invisible de seguridad: nadie se queda fuera de la pista ni cae al vacío. */
    private static void contain(S s) {
        AABB box = CasinoArena.bounds(s.slot);
        for (LivingEntity e : s.lv.getEntitiesOfClass(LivingEntity.class, box)) {
            if (e instanceof CardSoldierEntity) {
                continue;
            }
            double dx = e.getX() - s.c.x, dz = e.getZ() - s.c.z;
            double d = Math.sqrt(dx * dx + dz * dz);
            boolean outside = d > CasinoArena.PLAY_R + 0.8 && e.getY() < s.floorY + 14;
            if (outside || e.getY() < s.floorY - 6) {
                double k = d > 1 ? Math.min(1.0, (CasinoArena.PLAY_R - 3) / d) : 1;
                double x = s.c.x + dx * k, z = s.c.z + dz * k;
                if (e instanceof ServerPlayer q) {
                    q.teleportTo(s.lv, x, s.floorY + 0.2, z, q.getYRot(), q.getXRot());
                } else {
                    e.teleportTo(x, s.floorY + 0.2, z);
                }
                e.fallDistance = 0;
            }
        }
    }

    // ------------------------------------------------------------------ rondas y dados
    private static void startRound(S s) {
        s.round++;
        s.roundStart = s.age;
        fx(s, GambitFxPacket.ROUND, s.c, Vec3.ZERO, 0, 0, 40, s.round);
        snd(s, s.c, ModSounds.CASA_BELL, 5f, 1.0f + s.round * 0.08f);
        int nd = s.round == 1 ? 2 : s.round < ROUNDS ? 3 : 4;
        for (int i = 0; i < nd; i++) {
            throwDie(s, i * 15, false);
        }
    }

    private static void throwDie(S s, int delay, boolean noDouble) {
        s.pending++;
        soon(s, delay, () -> {
            int side = s.side++ & 1;
            double[] g = GiantDie.glove(s.c.x, s.c.z, s.floorY, s.ang, side);
            Vec3 tg = target(s);
            double fy = floorAt(s, tg.x, tg.z);
            double y0 = g[1] - 3.5;
            double vy0 = 0.35;
            double h = Math.max(4, y0 - GiantDie.HALF - fy);
            double tt = (vy0 + Math.sqrt(vy0 * vy0 + 2 * GiantDie.G * h)) / GiantDie.G;
            double vx = (tg.x - g[0]) / tt, vz = (tg.z - g[2]) / tt;
            int face = 1 + RNG.nextInt(6);
            int maxB = s.arena ? 3 : 0;
            int seed = RNG.nextInt(1 << 24);
            GiantDie gd = new GiantDie(g[0], y0, g[2], vx, vy0, vz, GiantDie.HALF, fy, s.c.x, s.c.z, s.arena ? s.wallR : 9999, maxB, seed);
            int hold = 14;
            int flight = gd.flightTicks();
            int extra = face | (maxB << 3) | (side << 6) | (seed << 8);
            fx(s, GambitFxPacket.GDIE, new Vec3(g[0], y0, g[2]), new Vec3(vx, vy0, vz), (float) fy, hold, hold + flight + 16 + 70, extra);
            snd(s, new Vec3(g[0], y0, g[2]), ModSounds.CASA_WHOOSH, 5f, 0.8f + RNG.nextFloat() * 0.3f);
            AD ad = new AD();
            double[] rp = gd.restPoint();
            ad.est = (int) rp[0];
            ad.rest = new Vec3(rp[1], rp[2], rp[3]);
            ad.d = gd;
            ad.face = face;
            ad.noDouble = noDouble;
            s.dice.add(ad);
            soon(s, hold, () -> {
                ad.launched = true;
                ad.launchAge = s.age;
                snd(s, new Vec3(g[0], y0, g[2]), ModSounds.CASA_RATTLE, 4f, 0.7f);
            });
        });
    }

    private static void stepDice(S s) {
        for (Iterator<AD> it = s.dice.iterator(); it.hasNext(); ) {
            AD ad = it.next();
            if (!ad.launched) {
                continue;
            }
            double imp = ad.d.step();
            if (imp > 0) {
                Vec3 at = new Vec3(ad.d.x, ad.d.floorY, ad.d.z);
                float dmg = (float) (6.5 + imp * 3.2);
                int n = blast(s, at, 5.8, dmg, 30, 0.25);
                snd(s, at, ModSounds.CASA_THUD, 4.5f, 0.85f + RNG.nextFloat() * 0.25f);
                if (n > 0) {
                    snd(s, at, ModSounds.CASA_BOOM, 2f, 1.4f);
                }
            }
            int since = s.age - ad.launchAge;
            if (!ad.spot && since >= ad.est + REVEAL_DELAY - LEAD) {
                ad.spot = true;
                int lead = Math.max(20, Math.min(LEAD, ad.est + REVEAL_DELAY - since));
                fx(s, GambitFxPacket.SPOT, ad.rest, Vec3.ZERO, lead, 0, lead + 40, ad.face);
                if (s.age >= s.drumUntil - 8) {
                    snd(s, s.c, ModSounds.CASA_DRUMROLL, 7f, 1f);
                    s.drumUntil = s.age + lead;
                }
            }
            boolean ready = ad.d.settled && since >= ad.d.settledAt + REVEAL_DELAY;
            if (ready || since > 340) {
                it.remove();
                s.pending--;
                reveal(s, ad);
            }
        }
    }

    private static int pickEvent(S s, int face, boolean noDouble) {
        int[] pool = POOLS[face - 1];
        List<Integer> cand = new ArrayList<>();
        for (int e : pool) {
            if (s.inPlace && (e == E_TILES || e == E_TOWERS)) {
                continue;
            }
            if (noDouble && e == E_DOUBLE) {
                continue;
            }
            if (!s.recent.contains(e) && !cand.contains(e)) {
                cand.add(e);
            }
        }
        if (cand.isEmpty()) {
            cand.add(s.inPlace ? E_DICE_RAIN : (noDouble ? E_CARDS : E_DICE_RAIN));
        }
        int e = cand.get(RNG.nextInt(cand.size()));
        s.recent.addLast(e);
        while (s.recent.size() > 3) {
            s.recent.removeFirst();
        }
        return e;
    }

    /** Solo para pruebas (comando de desarrollo): lanza el evento indicado en la sesión activa del jugador. */
    public static boolean debugEvent(ServerPlayer p, int type) {
        for (S s : SESSIONS) {
            if (s.o == p && !s.over && type >= 0 && type <= E_FINAL) {
                Vec3 at = new Vec3(s.c.x, s.c.y + 2, s.c.z);
                fx(s, GambitFxPacket.EVENT, at, Vec3.ZERO, 1 + RNG.nextInt(6), 0, 90, type);
                int dur = startEvent(s, type, 1, at);
                Ev ev = new Ev();
                ev.type = type;
                ev.end = s.age + dur;
                s.evs.add(ev);
                return true;
            }
        }
        return false;
    }

    private static void reveal(S s, AD ad) {
        Vec3 at = new Vec3(ad.d.x, ad.d.floorY + GiantDie.HALF, ad.d.z);
        int type = pickEvent(s, ad.face, ad.noDouble);
        fx(s, GambitFxPacket.EVENT, at, Vec3.ZERO, ad.face, 0, 90, type);
        snd(s, at, ModSounds.CASA_STING, 7f, 1f);
        snd(s, at, ModSounds.CASA_BELL, 5f, 1.2f);
        int dur = startEvent(s, type, ad.face, at);
        Ev ev = new Ev();
        ev.type = type;
        ev.end = s.age + dur;
        s.evs.add(ev);
        chips(s, 1);
    }

    // ------------------------------------------------------------------ eventos
    private static int startEvent(S s, int type, int face, Vec3 at) {
        switch (type) {
            case E_COINS:
                return evCoins(s);
            case E_CARDS:
                return evCards(s);
            case E_CANNONS:
                return evCannons(s);
            case E_SLOT:
                return evSlot(s);
            case E_WHEEL:
                return evWheel(s);
            case E_DICE_RAIN:
                return evDiceRain(s);
            case E_CHIPS:
                return evChips(s);
            case E_SPOT:
                return evSpot(s);
            case E_TILES:
                return evTiles(s);
            case E_SOLDIERS:
                return evSoldiers(s);
            case E_STREAK:
                return evStreak(s);
            case E_DOUBLE:
                throwDie(s, 4, true);
                throwDie(s, 20, true);
                return 30;
            case E_TOWERS:
                return evTowers(s);
            case E_BOMB:
                return evBomb(s);
            default:
                return 20;
        }
    }

    private static int evCoins(S s) {
        fx(s, GambitFxPacket.COINS, s.c, Vec3.ZERO, (float) s.zoneR, 0, 110, 0);
        snd(s, s.c, ModSounds.CASA_COIN_RAIN, 5f, 1f);
        for (int k = 0; k < 11; k++) {
            soon(s, 8 + k * 9, () -> {
                for (ServerPlayer q : friends(s)) {
                    q.heal(2.5f);
                    q.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 1));
                    s.lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, q.getX(), q.getY() + 1, q.getZ(), 5, 0.4, 0.6, 0.4, 0.1);
                    snd(s, q.position(), ModSounds.CASA_COIN, 1.4f, 0.9f + RNG.nextFloat() * 0.5f);
                }
            });
        }
        return 110;
    }

    private static int evCards(S s) {
        for (int i = 0; i < 42; i++) {
            final int k = i;
            soon(s, 4 + i * 2 + RNG.nextInt(2), () -> {
                Vec3 t = target(s);
                fx(s, GambitFxPacket.CARD_DROP, t, Vec3.ZERO, 24f, 0, 22 + 34, k % 4);
                if (k % 3 == 0) {
                    snd(s, t, ModSounds.CASA_CARD, 2.4f, 0.8f + RNG.nextFloat() * 0.5f);
                }
                soon(s, 22, () -> blast(s, t, 2.5, 9f, 14, 0));
            });
        }
        return 4 + 42 * 2 + 24;
    }

    private static int evCannons(S s) {
        double R = s.zoneR - 2;
        for (int k = 0; k < 18; k++) {
            final int n = k;
            soon(s, 6 + k * 6, () -> {
                int idx = n % 6;
                double a = s.ang + idx * Math.PI / 3 + 0.3;
                Vec3 base = pt(s, s.c.x + Math.cos(a) * R, s.c.z + Math.sin(a) * R);
                Vec3 mz = base.add(0, 1.7, 0);
                Vec3 t = target(s);
                fx(s, GambitFxPacket.SHELL, mz, t.subtract(mz), 15f + RNG.nextFloat() * 6f, 0, 34, idx);
                snd(s, mz, ModSounds.CASA_CANNON, 3.5f, 0.9f + RNG.nextFloat() * 0.3f);
                soon(s, 34, () -> {
                    blast(s, t, 5.5, 11f, 25, 0.35);
                    GambitSpells.poof(s.lv, t.add(0, 1, 0), 1.6f, true);
                    snd(s, t, ModSounds.CASA_BOOM, 3.5f, 1.1f);
                });
            });
        }
        return 6 + 18 * 6 + 34;
    }

    private static int evSlot(S s) {
        int a = RNG.nextInt(6);
        int b = (a + 1 + RNG.nextInt(5)) % 6;
        int[] sy = new int[3];
        float u = RNG.nextFloat();
        if (u < 0.14f) {
            sy[0] = sy[1] = sy[2] = a;
        } else if (u < 0.55f) {
            sy[0] = sy[1] = sy[2] = a;
            sy[RNG.nextInt(3)] = b;
        } else {
            int c = RNG.nextInt(6);
            while (c == a || c == b) {
                c = RNG.nextInt(6);
            }
            sy[0] = a;
            sy[1] = b;
            sy[2] = c;
        }
        boolean all = sy[0] == sy[1] && sy[1] == sy[2];
        boolean two = !all && (sy[0] == sy[1] || sy[1] == sy[2] || sy[0] == sy[2]);
        double sa = RNG.nextDouble() * Math.PI * 2;
        double rr = s.arena ? s.zoneR - 6 : 26;
        Vec3 base = pt(s, s.c.x + Math.cos(sa) * rr, s.c.z + Math.sin(sa) * rr);
        Vec3 mouth = base.add(0, 7, 0);
        Vec3 face = new Vec3(s.c.x - base.x, 0, s.c.z - base.z).normalize();
        int code = sy[0] | (sy[1] << 3) | (sy[2] << 6);
        fx(s, GambitFxPacket.SLOT_BIG, mouth, face, 7f, 50, 190, code);
        snd(s, mouth, ModSounds.CASA_SLOT_SPIN, 6f, 0.7f);
        soon(s, 76, () -> snd(s, mouth, all || two ? ModSounds.CASA_SLOT_WIN : ModSounds.CASA_TICK, 6f, 0.9f));
        int n = all ? 13 : two ? 8 : 4;
        float dmg = all ? 21f : two ? 18f : 15f;
        for (int i = 0; i < n; i++) {
            soon(s, 92 + i * 5, () -> {
                Vec3 t = target(s);
                fx(s, GambitFxPacket.PILLAR, t, Vec3.ZERO, 3.2f, 0, 36, 0);
                snd(s, t, ModSounds.CASA_ALARM, 1.6f, 1.4f);
                soon(s, 22, () -> {
                    fx(s, GambitFxPacket.BEAM, mouth, t.add(0, 0.5, 0).subtract(mouth), 0.4f, 2, 8, 0);
                    blast(s, t, 3.2, dmg, 30, 0.5);
                    snd(s, t, ModSounds.CASA_BOOM, 3f, 1.3f);
                });
            });
        }
        return 92 + n * 5 + 24;
    }

    private static int evWheel(S s) {
        float u = RNG.nextFloat();
        int col = u < 0.45f ? 0 : u < 0.9f ? 1 : 2;
        int pocket = Gambit.randomPocket(col);
        double R = Math.min(21, s.zoneR * 0.5);
        fx(s, GambitFxPacket.BOARD, s.c, Vec3.ZERO, (float) R, 0, 100, pocket);
        snd(s, s.c, ModSounds.CASA_BALL, 6f, 0.9f);
        soon(s, 30, () -> snd(s, s.c, ModSounds.CASA_TICK, 5f, 1.0f));
        soon(s, 50, () -> {
            Vec3 c = pt(s, s.c.x, s.c.z);
            snd(s, c, col == 2 ? ModSounds.CASA_JACKPOT : ModSounds.CASA_BOOM, 6f, col == 2 ? 1.1f : 0.8f);
            for (LivingEntity e : foes(s, c, R)) {
                if (col == 0) {
                    hurtFoe(s, e, 20f);
                    if (!(e instanceof MagiaBoss)) {
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 0.9, 0));
                        e.hurtMarked = true;
                    }
                } else if (col == 1) {
                    hurtFoe(s, e, 12f);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 90, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 1));
                } else {
                    hurtFoe(s, e, 44f);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 6));
                }
            }
            if (col == 2) {
                for (ServerPlayer q : friends(s)) {
                    q.heal(q.getMaxHealth());
                    q.setAbsorptionAmount(Math.max(q.getAbsorptionAmount(), 6f));
                }
            }
            GambitSpells.poof(s.lv, c.add(0, 2, 0), 2.4f, true);
        });
        return 100;
    }

    private static int evDiceRain(S s) {
        float fall = s.arena ? 26f : 46f;
        for (int i = 0; i < 9; i++) {
            soon(s, i * 7, () -> {
                Vec3 t = target(s);
                int face = 1 + RNG.nextInt(6);
                fx(s, GambitFxPacket.WARN, t, Vec3.ZERO, 6f, 0, 22, 0);
                fx(s, GambitFxPacket.DROP_DIE, t, Vec3.ZERO, 3.4f, fall, 34, face);
                soon(s, 20, () -> {
                    blast(s, t, 6, 17f, 40, 0.4);
                    snd(s, t, ModSounds.CASA_THUD, 5f, 0.8f);
                });
            });
        }
        return 9 * 7 + 30;
    }

    private static int evChips(S s) {
        for (int i = 0; i < 4; i++) {
            Roller r = new Roller();
            r.mode = 0;
            r.born = s.age;
            r.life = 150;
            r.r = 2.6;
            double a = RNG.nextDouble() * Math.PI * 2;
            double rr = s.zoneR - 4;
            r.x = s.c.x + Math.cos(a) * rr;
            r.z = s.c.z + Math.sin(a) * rr;
            double dir = a + Math.PI + (RNG.nextDouble() - 0.5) * 1.1;
            double sp = 0.5;
            r.vx = Math.cos(dir) * sp;
            r.vz = Math.sin(dir) * sp;
            s.rollers.add(r);
            fx(s, GambitFxPacket.ROLL, new Vec3(r.x, floorAt(s, r.x, r.z), r.z), new Vec3(r.vx, 0, r.vz), (float) r.r, 0, 150, 0);
        }
        snd(s, s.c, ModSounds.CASA_RATTLE, 6f, 0.5f);
        return 150;
    }

    private static int evSpot(S s) {
        for (int i = 0; i < 3; i++) {
            Roller r = new Roller();
            r.mode = 1;
            r.born = s.age;
            r.life = 180;
            r.r = 4.6;
            r.ox = s.c.x;
            r.oz = s.c.z;
            r.ax = s.zoneR * 0.82;
            r.az = s.zoneR * 0.82;
            r.wx = 0.032 + RNG.nextDouble() * 0.03;
            r.wz = 0.028 + RNG.nextDouble() * 0.03;
            r.px = RNG.nextDouble() * Math.PI * 2;
            r.pz = RNG.nextDouble() * Math.PI * 2;
            s.rollers.add(r);
            fx(s, GambitFxPacket.ROLL, s.c, new Vec3(r.wx, r.wz, r.px), (float) r.r, (float) r.pz, 180, 1 | ((int) r.ax << 8));
        }
        snd(s, s.c, ModSounds.CASA_WHOOSH, 5f, 1.3f);
        return 180;
    }

    private static void stepRollers(S s) {
        if (s.rollers.isEmpty()) {
            return;
        }
        for (Iterator<Roller> it = s.rollers.iterator(); it.hasNext(); ) {
            Roller r = it.next();
            int age = s.age - r.born;
            if (age > r.life) {
                it.remove();
                continue;
            }
            if (r.mode == 0) {
                r.x += r.vx;
                r.z += r.vz;
                double dx = r.x - s.c.x, dz = r.z - s.c.z;
                double d = Math.sqrt(dx * dx + dz * dz);
                double lim = Math.min(s.wallR, s.zoneR) - r.r;
                if (d > lim && d > 1.0E-6) {
                    double nx = dx / d, nz = dz / d;
                    r.x = s.c.x + nx * lim;
                    r.z = s.c.z + nz * lim;
                    double vn = r.vx * nx + r.vz * nz;
                    if (vn > 0) {
                        r.vx -= 2 * vn * nx;
                        r.vz -= 2 * vn * nz;
                        snd(s, new Vec3(r.x, s.floorY, r.z), ModSounds.CASA_THUD, 2.5f, 1.3f);
                    }
                }
                if (s.age - r.lastHit >= 4) {
                    r.lastHit = s.age;
                    Vec3 at = pt(s, r.x, r.z);
                    for (LivingEntity e : foes(s, at, r.r)) {
                        hurtFoe(s, e, 9f);
                        Vec3 push = new Vec3(e.getX() - r.x, 0, e.getZ() - r.z).normalize().scale(0.7);
                        if (!(e instanceof MagiaBoss)) {
                            e.setDeltaMovement(push.x, 0.3, push.z);
                            e.hurtMarked = true;
                        }
                    }
                }
            } else {
                r.x = r.ox + r.ax * Math.cos(r.wx * age + r.px);
                r.z = r.oz + r.az * Math.sin(r.wz * age + r.pz);
                if (s.age - r.lastHit >= 5) {
                    r.lastHit = s.age;
                    Vec3 at = pt(s, r.x, r.z);
                    for (LivingEntity e : foes(s, at, r.r)) {
                        hurtFoe(s, e, 7f);
                        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
                    }
                }
            }
        }
    }

    private static int evTiles(S s) {
        int first = RNG.nextInt(2);
        for (int call = 0; call < 2; call++) {
            final int col = call == 0 ? first : 1 - first;
            final int base = call * 66;
            soon(s, base, () -> {
                fx(s, GambitFxPacket.TILES, s.c, Vec3.ZERO, (float) s.zoneR, 0, 62, col);
                fx(s, GambitFxPacket.EVENT, s.c, Vec3.ZERO, 0, col + 1, 70, E_TILES);
                snd(s, s.c, ModSounds.CASA_ALARM, 6f, 0.9f);
                snd(s, s.c, ModSounds.CASA_TICK, 6f, 0.8f);
            });
            soon(s, base + 44, () -> {
                snd(s, s.c, ModSounds.CASA_BOOM, 6f, 0.9f);
                snd(s, s.c, ModSounds.CASA_THUD, 6f, 1.0f);
                for (LivingEntity e : foes(s, s.c, s.zoneR + 3)) {
                    if (CasinoArena.tileColor(s.slot, e.getX(), e.getZ()) == col && e.onGround()) {
                        hurtFoe(s, e, 26f);
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 5));
                        if (!(e instanceof MagiaBoss)) {
                            e.setDeltaMovement(e.getDeltaMovement().add(0, 0.65, 0));
                            e.hurtMarked = true;
                        }
                    }
                }
                for (ServerPlayer q : friends(s)) {
                    if (CasinoArena.tileColor(s.slot, q.getX(), q.getZ()) != col) {
                        q.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1));
                    }
                }
            });
        }
        return 140;
    }

    private static int evSoldiers(S s) {
        float mul = Gambit.formMul(s.o);
        for (int i = 0; i < 8; i++) {
            CardSoldierEntity c = ModEntities.CARD_SOLDIER.get().create(s.lv);
            if (c == null) {
                continue;
            }
            double a = i * Math.PI / 4;
            Vec3 at = s.o.position().add(Math.cos(a) * 3, 0.2, Math.sin(a) * 3);
            c.moveTo(at.x, at.y, at.z, (float) Math.toDegrees(a), 0);
            c.setup(s.o, i % 4, true, 320, 6f * mul, false, i % 2 == 0, 22f * mul);
            s.lv.addFreshEntity(c);
            GambitSpells.poof(s.lv, at.add(0, 1, 0), 0.9f, false);
        }
        snd(s, s.o.position(), ModSounds.CASA_BELL, 5f, 0.8f);
        snd(s, s.o.position(), ModSounds.CASA_CARD, 4f, 0.7f);
        return 200;
    }

    private static int evStreak(S s) {
        for (ServerPlayer q : friends(s)) {
            q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 220, 1));
            q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 220, 1));
            q.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
            q.heal(6f);
            GambitSpells.fx(s.lv, q.position(), GambitFxPacket.JACKPOT, q.position(), Vec3.ZERO, 0, 0, 60, q.getId());
        }
        for (LivingEntity e : foes(s, s.c, s.zoneR + 4)) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 220, 0, false, false));
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 0));
        }
        chips(s, 3);
        snd(s, s.c, ModSounds.CASA_SLOT_WIN, 6f, 1f);
        snd(s, s.c, ModSounds.CASA_COIN, 6f, 1.2f);
        fx(s, GambitFxPacket.COINS, s.c, Vec3.ZERO, (float) s.zoneR, 0, 60, 0);
        return 90;
    }

    private static final Block[] LAYERS = {Blocks.RED_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.GOLD_BLOCK, Blocks.BLACK_CONCRETE};

    private static int evTowers(S s) {
        List<Vec3> sites = new ArrayList<>();
        for (int tries = 0; tries < 60 && sites.size() < 6; tries++) {
            double a = RNG.nextDouble() * Math.PI * 2;
            double r = 7 + RNG.nextDouble() * (s.zoneR - 14);
            Vec3 p = new Vec3(Math.floor(s.c.x + Math.cos(a) * r) + 0.5, s.floorY, Math.floor(s.c.z + Math.sin(a) * r) + 0.5);
            boolean ok = true;
            for (Vec3 o : sites) {
                if (o.distanceToSqr(p) < 100) {
                    ok = false;
                    break;
                }
            }
            if (ok && !s.lv.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(4.5, 4, 4.5), e -> !(e instanceof CardSoldierEntity)).isEmpty()) {
                ok = false;
            }
            if (ok) {
                sites.add(p);
            }
        }
        snd(s, s.c, ModSounds.CASA_THUD, 6f, 0.6f);
        for (int ti = 0; ti < sites.size(); ti++) {
            final Vec3 p = sites.get(ti);
            final int h = 7 + RNG.nextInt(5);
            final int bx = (int) Math.floor(p.x), bz = (int) Math.floor(p.z);
            for (int y = 0; y < h; y++) {
                final int yy = y;
                soon(s, 2 + ti * 3 + y * 2, () -> {
                    BlockState st = LAYERS[(yy / 2) % LAYERS.length].defaultBlockState();
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            BlockPos bp = new BlockPos(bx + dx, (int) s.floorY + yy, bz + dz);
                            if (s.lv.getBlockState(bp).isAir() && s.lv.isUnobstructed(st, bp, net.minecraft.world.phys.shapes.CollisionContext.empty())) {
                                s.lv.setBlock(bp, st, 2 | 16);
                                s.temp.add(bp);
                            }
                        }
                    }
                    if (yy % 3 == 0) {
                        snd(s, p, ModSounds.CASA_COIN, 2f, 0.6f + yy * 0.05f);
                    }
                });
            }
            soon(s, 118 + ti * 3, () -> {
                blast(s, new Vec3(p.x, s.floorY, p.z), 5, 15f, 35, 0.55);
                GambitSpells.poof(s.lv, new Vec3(p.x, s.floorY + 2, p.z), 2f, true);
                snd(s, p, ModSounds.CASA_BOOM, 4f, 0.8f);
                for (int y = h - 1; y >= 0; y--) {
                    final int yy = y;
                    soon(s, (h - 1 - y), () -> {
                        for (int dx = -1; dx <= 1; dx++) {
                            for (int dz = -1; dz <= 1; dz++) {
                                BlockPos bp = new BlockPos(bx + dx, (int) s.floorY + yy, bz + dz);
                                if (s.temp.remove(bp)) {
                                    s.lv.setBlock(bp, Blocks.AIR.defaultBlockState(), 2 | 16);
                                }
                            }
                        }
                        if (yy % 2 == 0) {
                            s.lv.sendParticles(ParticleTypes.POOF, p.x, s.floorY + yy + 0.5, p.z, 4, 1, 0.3, 1, 0.02);
                        }
                    });
                }
            });
        }
        return 150;
    }

    private static int evBomb(S s) {
        List<LivingEntity> fs = foes(s, s.c, s.zoneR + 4);
        Vec3 at = null;
        int best = -1;
        for (LivingEntity e : fs) {
            int n = 0;
            for (LivingEntity o : fs) {
                if (o.distanceToSqr(e) < 64) {
                    n++;
                }
            }
            if (n > best) {
                best = n;
                at = clampZone(s, e.getX(), e.getZ());
            }
        }
        final Vec3 t = at != null ? at : randomPoint(s, 0.8);
        fx(s, GambitFxPacket.BOMB, t, Vec3.ZERO, 12f, 0, 100, 0);
        for (int i = 0; i < 5; i++) {
            final int k = i;
            soon(s, 20 + i * 16, () -> snd(s, t, ModSounds.CASA_ALARM, 4f, 0.9f + k * 0.15f));
        }
        soon(s, 100, () -> {
            blast(s, t, 12, 34f, 40, 0.8);
            GambitSpells.poof(s.lv, t.add(0, 2, 0), 3f, true);
            GambitSpells.poof(s.lv, t.add(3, 1, 2), 2f, true);
            GambitSpells.poof(s.lv, t.add(-3, 1, -2), 2f, true);
            snd(s, t, ModSounds.CASA_BOOM, 7f, 0.7f);
            snd(s, t, ModSounds.CASA_THUD, 7f, 0.6f);
        });
        return 112;
    }

    // ------------------------------------------------------------------ final: 777
    private static void startFinale(S s) {
        s.phase = 3;
        s.finAt = s.age;
        fx(s, GambitFxPacket.ROUND, s.c, Vec3.ZERO, 0, 0, 60, 6);
        fx(s, GambitFxPacket.EVENT, s.c, Vec3.ZERO, 7, 0, 110, E_FINAL);
        double sa = s.ang + Math.PI / 2;
        double rr = s.arena ? s.zoneR - 6 : 28;
        Vec3 base = pt(s, s.c.x + Math.cos(sa) * rr, s.c.z + Math.sin(sa) * rr);
        Vec3 mouth = base.add(0, 8, 0);
        Vec3 face = new Vec3(s.c.x - base.x, 0, s.c.z - base.z).normalize();
        fx(s, GambitFxPacket.SLOT_BIG, mouth, face, 8f, 50, 150, 1 | (1 << 3) | (1 << 6));
        snd(s, mouth, ModSounds.CASA_SLOT_SPIN, 8f, 0.6f);
        snd(s, s.c, ModSounds.CASA_BELL, 8f, 0.5f);
    }

    private static void tickFinale(S s) {
        int f = s.age - s.finAt;
        if (f == 78) {
            snd(s, s.c, ModSounds.CASA_JACKPOT, 8f, 1.0f);
            snd(s, s.c, ModSounds.CASA_SLOT_WIN, 8f, 0.9f);
            fx(s, GambitFxPacket.COINS, s.c, Vec3.ZERO, (float) s.zoneR, 0, 120, 0);
            snd(s, s.c, ModSounds.CASA_COIN_RAIN, 8f, 0.9f);
            for (ServerPlayer q : friends(s)) {
                GambitSpells.fx(s.lv, q.position(), GambitFxPacket.JACKPOT, q.position(), Vec3.ZERO, 0, 0, 60, q.getId());
            }
        }
        // tres dados gigantes "777" aplastan el centro
        if (f == 100) {
            float fall = s.arena ? 26f : 46f;
            for (int i = 0; i < 3; i++) {
                double a = s.ang + i * Math.PI * 2 / 3;
                Vec3 t = pt(s, s.c.x + Math.cos(a) * 8, s.c.z + Math.sin(a) * 8);
                final int k = i;
                soon(s, i * 4, () -> {
                    fx(s, GambitFxPacket.WARN, t, Vec3.ZERO, 12f, 0, 22, 1);
                    fx(s, GambitFxPacket.DROP_DIE, t, Vec3.ZERO, 6.5f, fall, 34, 6);
                    soon(s, 20, () -> {
                        blast(s, t, 12, 22f, 50, 0.7);
                        snd(s, t, ModSounds.CASA_THUD, 8f, 0.55f + k * 0.05f);
                        snd(s, t, ModSounds.CASA_BOOM, 6f, 0.7f);
                    });
                });
            }
        }
        // onda del 777: arrasa toda la pista de centro a bordes
        if (f == 135) {
            fx(s, GambitFxPacket.SHOCK, s.c, Vec3.ZERO, (float) (s.zoneR + 6), 0, 46, 0);
            snd(s, s.c, ModSounds.CASA_BOOM, 9f, 0.5f);
            snd(s, s.c, ModSounds.CASA_JACKPOT, 8f, 0.7f);
            for (ServerPlayer q : friends(s)) {
                q.heal(q.getMaxHealth());
                q.setAbsorptionAmount(Math.max(q.getAbsorptionAmount(), 8f));
                q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 2));
                q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1));
            }
            chips(s, 5);
        }
        if (f > 135 && f <= 181) {
            double rad = (f - 135) / 46.0 * (s.zoneR + 6);
            for (LivingEntity e : foes(s, s.c, s.zoneR + 8)) {
                double d = Math.hypot(e.getX() - s.c.x, e.getZ() - s.c.z);
                if (d <= rad && s.waveHit.add(e.getUUID())) {
                    hurtFoe(s, e, 58f);
                    if (!(e instanceof MagiaBoss)) {
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 0.8, 0));
                        e.hurtMarked = true;
                    }
                    s.lv.sendParticles(ParticleTypes.FIREWORK, e.getX(), e.getY() + 1, e.getZ(), 10, 0.4, 0.6, 0.4, 0.15);
                }
            }
        }
        if (f == 190) {
            GambitSpells.poof(s.lv, s.c.add(0, 3, 0), 2.6f, true);
            GambitSpells.sound(s.lv, s.c, SoundEvents.PLAYER_LEVELUP, 5f, 0.6f);
            MagicUtil.msg(s.o, "\u00A76\u00A7lLa Casa cierra... \u00A7egracias por jugar.");
        }
        if (f >= 215) {
            end(s);
        }
    }

    // ------------------------------------------------------------------ eventos del servidor
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.level().dimension() != DungeonManager.DIM_CASINO) {
            return;
        }
        for (S s : SESSIONS) {
            if (!s.over && s.rets.containsKey(p.getUUID())) {
                return;
            }
        }
        // quedó dentro de la carpa (cierre o desconexión en plena partida): lo devolvemos de donde vino
        CompoundTag t = p.getPersistentData().contains(RET) ? p.getPersistentData().getCompound(RET) : null;
        Ret ret;
        if (t != null && !t.getString("dim").isEmpty()) {
            ret = Ret.of(t);
        } else {
            ret = new Ret();
            ret.dim = Level.OVERWORLD;
            var sp = p.server.overworld().getSharedSpawnPos();
            ret.x = sp.getX() + 0.5;
            ret.y = sp.getY() + 1;
            ret.z = sp.getZ() + 0.5;
        }
        returnPlayer(p, ret);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            p.getPersistentData().remove(RET);
        }
    }

    /** Si alguien muere en la carpa, sus objetos aparecen donde estaba antes de ser llevado (no se pierden en la arena). */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.level().dimension() != DungeonManager.DIM_CASINO
                || !p.getPersistentData().contains(RET)) {
            return;
        }
        Ret ret = Ret.of(p.getPersistentData().getCompound(RET));
        ServerLevel dest = p.getServer().getLevel(ret.dim);
        if (dest == null) {
            return;
        }
        for (ItemEntity ie : event.getDrops()) {
            ItemEntity ne = new ItemEntity(dest, ret.x, ret.y + 0.5, ret.z, ie.getItem().copy());
            ne.setDefaultPickUpDelay();
            dest.addFreshEntity(ne);
        }
        event.getDrops().clear();
        event.setCanceled(true);
    }

    /** Cierra todas las partidas al apagar el servidor o al desconectar al lanzador. */
    public static void abortAll() {
        for (S s : new ArrayList<>(SESSIONS)) {
            end(s);
        }
        SESSIONS.clear();
    }

    private CasaUltimate() {
    }
}
