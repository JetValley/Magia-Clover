package com.jetvalley.magiaclover.magic.spells;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.magic.MagicUtil;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.jetvalley.magiaclover.magic.king.BlockDestroyer;
import com.jetvalley.magiaclover.magic.king.KingForm;
import com.jetvalley.magiaclover.magic.king.KingMath;
import com.jetvalley.magiaclover.network.KingFormPacket;
import com.jetvalley.magiaclover.network.KingFxPacket;
import com.jetvalley.magiaclover.network.SpellAnimPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Libro 4: Rey Maldito, forma Shrine. Los cortes, la pared, la flecha de fuego y la telaraña son simulaciones del
 * servidor (sin entidades) y la destrucción de bloques pasa por {@link BlockDestroyer}. La Forma Heian se maneja aquí.
 */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID)
public final class KingSpells {
    private static long tick;
    private static final Random RNG = new Random();
    private static final UUID HEART_MOD = UUID.fromString("5b0f5a3e-7a1c-4a52-9d0e-1f2c3d4e5a60");
    private static final float[] ROLLS = {0f, (float) (Math.PI / 2), (float) (Math.PI / 4), (float) (-Math.PI / 4)};

    // ------------------------------------------------------------------ simulaciones
    private static final class Sim {
        int type; // 0 corte, 1 pared, 2 flecha de fuego
        ServerLevel level;
        ServerPlayer owner;
        Vec3 pos;
        Vec3 vel;
        float roll;
        float half;
        int life;
        float dmg;
        boolean wide;
        boolean repeat;
        int hitEvery = 2;
        boolean cal;
        BlockDestroyer.Mode mode;
        final Set<UUID> hit = new HashSet<>();
        final Set<Long> done = new HashSet<>();
    }

    private static final class Task {
        long at;
        Runnable run;
    }

    private static final class Channel {
        boolean cal;
        int type; // 0 tajo, 1 inversa
        ServerPlayer p;
        long until;
        final Map<UUID, Integer> slow = new HashMap<>();
    }

    private static final List<Sim> SIMS = new ArrayList<>();
    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Channel> CHANNELS = new ArrayList<>();
    /** Primer corte de Desmantelar: jugador a {tick, giro usado}. */
    private static final Map<UUID, long[]> FIRST_CUT = new HashMap<>();
    private static final Map<UUID, Float> CHARGE = new HashMap<>();
    /** Fin de la forma Heian y su recarga. */
    private static final Map<UUID, Long> FORM_END = new HashMap<>();
    private static final Map<UUID, Long> FORM_CD = new HashMap<>();

    private static void later(int ticks, Runnable r) {
        Task t = new Task();
        t.at = tick + ticks;
        t.run = r;
        TASKS.add(t);
    }

    // ------------------------------------------------------------------ registro
    public static void register(java.util.function.Consumer<SpellDef> reg) {
        BookType r = BookType.REY_MALDITO;
        var n = com.jetvalley.magiaclover.magic.SpellKind.NORMAL;
        reg.accept(new SpellDef("rey_desmantelar", r, n, 15, 40, 0, 0, 0).caster(KingSpells::desmantelar)
                .dynamicCost(KingSpells::desmantelarCost));
        reg.accept(new SpellDef("rey_tajo", r, n, 40, 500, 1, -1, 1, "rey_desmantelar").caster(KingSpells::tajo)
                .dynamicCost((p, m) -> cal(p) ? 55 : 40));
        reg.accept(new SpellDef("rey_telarana", r, n, 40, 700, 1, 1, 1, "rey_desmantelar").caster(KingSpells::telarana)
                .dynamicCost(KingSpells::webCost));
        reg.accept(new SpellDef("rey_fuga", r, n, 70, 1000, 2, -1, 2, "rey_tajo").caster(KingSpells::fuga)
                .dynamicCost((p, m) -> cal(p) ? 90 : 70));
        reg.accept(new SpellDef("rey_inversa", r, n, 50, 1200, 2, 1, 2, "rey_telarana").caster(KingSpells::inversa)
                .dynamicCost((p, m) -> cal(p) ? 60 : 50));
        reg.accept(new SpellDef("rey_rejilla", r, n, 45, 600, 3, -1, 3, "rey_fuga", "rey_inversa").caster(KingSpells::rejilla)
                .dynamicCost((p, m) -> cal(p) ? 100 : 45));
    }

    public static boolean cal(ServerPlayer p) {
        return KingForm.has(p.getUUID());
    }

    public static boolean holdable(String id) {
        return "rey_desmantelar".equals(id) || "rey_fuga".equals(id);
    }

    /** Lo llama MagicManager antes de calcular el coste: guarda la carga (0 a 1) con la que se soltó R. */
    public static void noteCharge(ServerPlayer p, float charge) {
        CHARGE.put(p.getUUID(), charge);
    }

    private static boolean bursting(ServerPlayer p) {
        return CHARGE.getOrDefault(p.getUUID(), 0f) >= 0.75f;
    }

    // ------------------------------------------------------------------ utilidades
    private static Vec3 hand(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : right.normalize();
        return p.getEyePosition().add(look.scale(0.8)).add(right.scale(0.35)).add(0, -0.35, 0);
    }

    private static boolean hurt(ServerPlayer owner, LivingEntity e, float dmg) {
        e.invulnerableTime = 0;
        return e.hurt(((ServerLevel) e.level()).damageSources().indirectMagic(owner, owner), dmg);
    }

    private static void fx(ServerLevel level, Vec3 near, int kind, Vec3 pos, Vec3 dir, float a, float b, int life, int extra) {
        KingFxPacket.send(level, near, new KingFxPacket(kind, pos, dir, a, b, life, extra));
    }

    private static void sound(ServerLevel level, Vec3 at, net.minecraft.sounds.SoundEvent ev, float vol, float pitch) {
        level.playSound(null, at.x, at.y, at.z, ev, SoundSource.PLAYERS, vol, pitch);
    }

    private static void anim(ServerPlayer p, String name) {
        SpellAnimPacket.send(p, name);
    }

    // ------------------------------------------------------------------ Desmantelar
    private static int desmantelarCost(ServerPlayer p, PlayerMagic m) {
        if (bursting(p)) {
            return cal(p) ? 60 : 35;
        }
        long[] f = FIRST_CUT.get(p.getUUID());
        if (f != null && tick - f[0] <= 240) {
            return 0;
        }
        return cal(p) ? 22 : 15;
    }

    private static int desmantelar(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel level = p.serverLevel();
        boolean cal = cal(p);
        if (bursting(p) && cal) {
            FIRST_CUT.remove(p.getUUID());
            bigCut(p);
            return 900;
        }
        if (bursting(p)) {
            FIRST_CUT.remove(p.getUUID());
            for (int i = 0; i < 7; i++) {
                final int k = i;
                later(i * 3, () -> {
                    if (p.isAlive()) {
                        cut(p, ROLLS[RNG.nextInt(4)], 4f);
                    }
                });
            }
            return 240;
        }
        long[] f = FIRST_CUT.get(p.getUUID());
        if (f != null && tick - f[0] <= 240) {
            // segundo corte: otra orientación
            int prev = (int) f[1];
            int idx = (prev + 1 + RNG.nextInt(3)) % 4;
            cut(p, ROLLS[idx], cal ? 12f : 6f);
            FIRST_CUT.remove(p.getUUID());
            return cal ? 200 : 160;
        }
        int idx = RNG.nextInt(4);
        cut(p, ROLLS[idx], cal ? 12f : 6f);
        FIRST_CUT.put(p.getUUID(), new long[]{tick + 40, idx});
        return 40;
    }

    private static void cut(ServerPlayer p, float roll, float dmg) {
        ServerLevel level = p.serverLevel();
        Vec3 dir = p.getLookAngle().normalize();
        Vec3 origin = hand(p);
        Sim s = new Sim();
        s.type = 0;
        s.level = level;
        s.owner = p;
        s.pos = origin;
        s.vel = dir.scale(2.4);
        s.roll = roll;
        boolean cal = cal(p);
        s.half = cal ? 7f : 5.5f;
        s.life = 13;
        s.dmg = dmg;
        s.cal = cal;
        s.mode = cal ? BlockDestroyer.Mode.ALL_BUT_OBSIDIAN : BlockDestroyer.Mode.SOFT;
        SIMS.add(s);
        fx(level, origin, KingFxPacket.SLASH, origin, s.vel, roll, s.half, s.life, cal ? 1 : 0);
        sound(level, origin, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, 1.7f);
        sound(level, origin, SoundEvents.TRIDENT_RIPTIDE_1, 0.5f, 1.8f);
        String a = roll == 0 ? "rey_cut_h" : roll > 1.2f ? "rey_cut_v" : roll > 0 ? "rey_cut_d" : "rey_cut_e";
        anim(p, a);
    }

    /** Corte cargado de Calamity: un solo corte enorme que dura 6 s, arrastra a los enemigos, daña sin parar y cava un túnel. */
    private static void bigCut(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 origin = hand(p).add(p.getLookAngle().scale(2));
        Sim s = new Sim();
        s.type = 0;
        s.level = level;
        s.owner = p;
        s.pos = origin;
        s.vel = p.getLookAngle().normalize().scale(0.3);
        s.roll = ROLLS[RNG.nextInt(4)];
        s.half = 4.5f;
        s.life = 120;
        s.dmg = 2.5f;
        s.repeat = true;
        s.hitEvery = 5;
        s.cal = true;
        s.mode = BlockDestroyer.Mode.ALL_BUT_OBSIDIAN;
        SIMS.add(s);
        fx(level, origin, KingFxPacket.SLASH, origin, s.vel, s.roll, s.half, s.life, 1);
        anim(p, "rey_cut_v");
        sound(level, origin, SoundEvents.WARDEN_SONIC_BOOM, 1.5f, 0.8f);
    }

    // ------------------------------------------------------------------ Tajo (canal de 7 s)
    private static int tajo(ServerPlayer p, PlayerMagic m, SpellDef def) {
        Channel c = new Channel();
        c.type = 0;
        c.p = p;
        c.until = tick + (cal(p) ? 120 : 140);
        c.cal = cal(p);
        CHANNELS.add(c);
        anim(p, "rey_tajo");
        sound(p.serverLevel(), p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.0f, 0.6f);
        return c.cal ? 700 : def.cooldown;
    }

    private static void tickTajo(Channel c) {
        ServerPlayer p = c.p;
        ServerLevel level = p.serverLevel();
        double range = c.cal ? 24 : 12;
        if (tick % 4 == 0) {
            List<LivingEntity> list = level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range),
                    e -> e != p && MagicUtil.canHurt(e, p) && e.distanceTo(p) <= range);
            int shown = 0;
            for (LivingEntity e : list) {
                int sl = c.slow.getOrDefault(e.getUUID(), 0);
                if (sl < 100) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, 3, false, false));
                    c.slow.put(e.getUUID(), sl + 4);
                }
                if (tick % 5 == 0 || true) {
                    hurt(p, e, c.cal ? 1.2f : 0.8f);
                }
                if (c.cal && tick >= c.until - 4) {
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 400, 0));
                }
                if (shown < 24) {
                    fx(level, e.position(), KingFxPacket.CUTS, e.position(), Vec3.ZERO, 0, 0, 6, e.getId() | (c.cal ? 0x40000000 : 0));
                    shown++;
                }
            }
        }
    }

    // ------------------------------------------------------------------ Telaraña
    /** Corte del Mundo: {pulsaciones, última, inicio}. */
    private static final Map<UUID, long[]> WSLASH = new HashMap<>();
    private static final Map<UUID, Long> WFAIL = new HashMap<>();

    private static int webCost(ServerPlayer p, PlayerMagic m) {
        if (!cal(p)) {
            return 40;
        }
        long[] w = WSLASH.get(p.getUUID());
        return w != null && tick - w[2] <= 1200 ? 0 : 80;
    }

    private static int worldSlash(ServerPlayer p, SpellDef def) {
        UUID id = p.getUUID();
        long failUntil = WFAIL.getOrDefault(id, 0L);
        if (tick < failUntil) {
            p.displayClientMessage(Component.literal("El Corte del Mundo falló. Recarga: " + ((failUntil - tick + 19) / 20) + " s"), true);
            return -1;
        }
        long[] w = WSLASH.get(id);
        if (w != null && tick - w[2] > 1200) {
            WSLASH.remove(id);
            WFAIL.put(id, tick + 200);
            p.displayClientMessage(Component.literal("Pasó más de 1 minuto: el Corte del Mundo falló."), true);
            return -1;
        }
        if (w == null) {
            WSLASH.put(id, new long[]{1, tick, tick});
            p.displayClientMessage(Component.literal("Corte del Mundo 1/3"), true);
            anim(p, "rey_cut_v");
            return 40;
        }
        w[0]++;
        w[1] = tick;
        if (w[0] < 3) {
            p.displayClientMessage(Component.literal("Corte del Mundo 2/3"), true);
            anim(p, "rey_cut_h");
            return 40;
        }
        WSLASH.remove(id);
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 dir = new Vec3(look.x, 0, look.z);
        dir = dir.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : dir.normalize();
        final Vec3 d = dir;
        final Vec3 perp = new Vec3(-d.z, 0, d.x);
        final Vec3 o = p.position();
        anim(p, "rey_cut_v");
        fx(level, o, KingFxPacket.SLASH, o.add(d.scale(2)).add(0, 1, 0), d.scale(5.0), (float) (Math.PI / 2), 48f, 17, 1);
        sound(level, o, SoundEvents.WARDEN_SONIC_BOOM, 2f, 0.5f);
        sound(level, o, SoundEvents.LIGHTNING_BOLT_THUNDER, 2f, 0.6f);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(o, o).inflate(82, 50, 82),
                e -> e != p && MagicUtil.canHurt(e, p))) {
            Vec3 rel = e.position().subtract(o);
            double along = rel.dot(d);
            double side = rel.dot(perp);
            if (along >= 0 && along <= 80 && Math.abs(side) <= 2.5 + e.getBbWidth() * 0.5 && Math.abs(rel.y) <= 48) {
                hurt(p, e, 100f);
            }
        }
        if (BlockDestroyer.allowed(level)) {
            final int y0 = Math.max(level.getMinBuildHeight(), (int) o.y - 48);
            final int y1 = Math.min(level.getMaxBuildHeight() - 1, (int) o.y + 48);
            for (int step = 0; step < 16; step++) {
                final int s0 = step * 5;
                later(step, () -> {
                    for (int l = s0; l < s0 + 5; l++) {
                        for (int ww = -2; ww <= 2; ww++) {
                            Vec3 base = o.add(d.scale(l + 1)).add(perp.scale(ww));
                            int bx = (int) Math.floor(base.x);
                            int bz = (int) Math.floor(base.z);
                            if (!level.isLoaded(new BlockPos(bx, y0, bz))) {
                                continue;
                            }
                            for (int y = y0; y <= y1; y++) {
                                BlockPos bp = new BlockPos(bx, y, bz);
                                if (!level.getBlockState(bp).isAir()) {
                                    BlockDestroyer.queue(level, bp, BlockDestroyer.Mode.ALL_BUT_OBSIDIAN);
                                }
                            }
                        }
                    }
                });
            }
        }
        return 2400;
    }

    private static int telarana(ServerPlayer p, PlayerMagic m, SpellDef def) {
        if (cal(p)) {
            return worldSlash(p, def);
        }
        if (!p.getTags().contains("magia_dm_bypass") && (!p.isShiftKeyDown() || !p.onGround())) {
            p.displayClientMessage(Component.literal("Agáchate en el suelo para lanzar la Telaraña."), true);
            return -1;
        }
        ServerLevel level = p.serverLevel();
        Vec3 c = new Vec3(p.getX(), Math.floor(p.getY()), p.getZ());
        anim(p, "rey_web");
        fx(level, c, KingFxPacket.WEB, c.add(0, 0.06, 0), Vec3.ZERO, 8.5f, 0, 26, 0);
        sound(level, c, SoundEvents.ENDER_DRAGON_FLAP, 1.0f, 1.8f);
        later(8, () -> {
            if (!p.isAlive()) {
                return;
            }
            AABB box = new AABB(c.x - 8.5, c.y - 3, c.z - 8.5, c.x + 8.5, c.y + 5, c.z + 8.5);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != p && MagicUtil.canHurt(e, p))) {
                hurt(p, e, 25f);
            }
            level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.5, c.z, 6, 4, 0.5, 4, 0.0);
            level.sendParticles(ParticleTypes.SMOKE, c.x, c.y + 0.5, c.z, 60, 4, 0.4, 4, 0.05);
            sound(level, c, SoundEvents.GENERIC_EXPLODE, 1.4f, 1.3f);
            if (BlockDestroyer.allowed(level)) {
                int by = (int) c.y;
                for (int dx = -8; dx <= 8; dx++) {
                    for (int dz = -8; dz <= 8; dz++) {
                        for (int dy = 1; dy <= 2; dy++) {
                            BlockDestroyer.queue(level, new BlockPos((int) Math.floor(c.x) + dx, by - dy, (int) Math.floor(c.z) + dz),
                                    BlockDestroyer.Mode.ALL_BUT_OBSIDIAN);
                        }
                    }
                }
            }
        });
        return def.cooldown;
    }

    // ------------------------------------------------------------------ Técnica inversa (canal de 6 s)
    private static int inversa(ServerPlayer p, PlayerMagic m, SpellDef def) {
        Channel c = new Channel();
        c.type = 1;
        c.p = p;
        c.cal = cal(p);
        c.until = tick + (c.cal ? 140 : 120);
        CHANNELS.add(c);
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 0));
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));
        p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 200, 0));
        anim(p, "rey_inversa");
        sound(p.serverLevel(), p.position(), SoundEvents.BEACON_ACTIVATE, 0.8f, 1.5f);
        return def.cooldown;
    }

    private static void tickInversa(Channel c) {
        ServerPlayer p = c.p;
        ServerLevel level = p.serverLevel();
        p.heal(c.cal ? 0.6f : 0.4f);
        Vec3 ch = p.position().add(0, 1.2, 0);
        level.sendParticles(ParticleTypes.END_ROD, ch.x, ch.y, ch.z, 2, 0.35, 0.6, 0.35, 0.02);
        if (tick % 3 == 0) {
            double ang = tick * 0.5;
            level.sendParticles(ParticleTypes.CLOUD, ch.x + Math.cos(ang) * 0.5, ch.y + (tick % 20) * 0.06 - 0.5, ch.z + Math.sin(ang) * 0.5,
                    1, 0, 0, 0, 0.0);
        }
    }

    // ------------------------------------------------------------------ Fuga (flecha de fuego)
    private static int fuga(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel level = p.serverLevel();
        Vec3 origin = hand(p);
        Sim s = new Sim();
        s.type = 2;
        s.level = level;
        s.owner = p;
        s.pos = origin;
        s.vel = p.getLookAngle().normalize().scale(3.0);
        s.life = 28;
        s.cal = cal(p);
        SIMS.add(s);
        fx(level, origin, KingFxPacket.ARROW, origin, s.vel, s.cal ? 2.2f : 1f, 0, s.life, 0);
        anim(p, "rey_fuga_fire");
        sound(level, origin, SoundEvents.BLAZE_SHOOT, 1.4f, 0.7f);
        sound(level, origin, SoundEvents.FIRECHARGE_USE, 1.2f, 0.6f);
        return def.cooldown;
    }

    public static void explodeFuga(ServerLevel level, ServerPlayer owner, Vec3 c, boolean cal) {
        final double R = cal ? 20.0 : 13.0;       // radio de destrucción del terreno
        final double RD = cal ? 14.0 : 9.0;       // radio de daño: el mismo que antes
        final int craterDepth = cal ? 9 : 5;
        if (cal) {
            pillar(level, owner, c);
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(RD + 1),
                e -> e != owner && MagicUtil.canHurt(e, owner))) {
            double d = e.position().add(0, e.getBbHeight() * 0.5, 0).distanceTo(c);
            if (d > RD) {
                continue;
            }
            float dmg = (float) ((cal ? 90.0 : 45.0) - (cal ? 60.0 : 30.0) * (d / RD));
            hurt(owner, e, dmg);
            e.setSecondsOnFire(6);
        }
        fx(level, c, KingFxPacket.SPHERE, c, Vec3.ZERO, (float) RD, 0, 16, 0);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 6, 5, 1, 5, 0);
        level.sendParticles(ParticleTypes.FLAME, c.x, c.y + 1, c.z, 400, 7, 3.0, 7, 0.3);
        level.sendParticles(ParticleTypes.LAVA, c.x, c.y + 1, c.z, 60, 4, 1, 4, 0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + 2, c.z, 80, 4.5, 2.5, 4.5, 0.06);
        sound(level, c, SoundEvents.GENERIC_EXPLODE, 3f, 0.6f);
        sound(level, c, SoundEvents.DRAGON_FIREBALL_EXPLODE, 2f, 0.7f);
        if (!BlockDestroyer.allowed(level)) {
            return;
        }
        int cx = (int) Math.floor(c.x);
        int cy = (int) Math.floor(c.y);
        int cz = (int) Math.floor(c.z);
        int Ri = (int) R + 4;
        for (int dx = -Ri; dx <= Ri; dx++) {
            for (int dz = -Ri; dz <= Ri; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                float noise = hash(cx + dx, cz + dz);
                double rim = R * (0.82 + 0.18 * noise);
                if (dist > rim) {
                    if (dist < rim + 3 && hash(dx * 31 + 7, dz * 17 + 3) < 0.22f) {
                        BlockDestroyer.queueFire(level, new BlockPos(cx + dx, cy + 1, cz + dz));
                    }
                    continue;
                }
                double t = dist / rim;
                int depth = (int) Math.round(craterDepth * (1 - t * t));
                int up = (int) Math.round((cal ? 15.0 : 9.0) * (1 - t));
                for (int dy = -depth; dy <= Math.max(up, 1); dy++) {
                    BlockDestroyer.queue(level, new BlockPos(cx + dx, cy + dy, cz + dz), BlockDestroyer.Mode.ALL);
                }
                if (hash(dx + 91, dz + 53) < 0.2f) {
                    BlockDestroyer.queue(level, new BlockPos(cx + dx, cy - depth - 1, cz + dz), BlockDestroyer.Mode.ALL, true);
                }
            }
        }
    }

    /** Pilar de fuego de Calamity: 8 de daño por segundo durante 6 s en radio 14 y 60 de alto. */
    private static void pillar(ServerLevel level, ServerPlayer owner, Vec3 c) {
        fx(level, c, KingFxPacket.PILLAR, c, Vec3.ZERO, 8f, 90f, 128, 0);
        sound(level, c, SoundEvents.BEACON_ACTIVATE, 3f, 0.5f);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x + Math.cos(a) * 6, c.y + 1, c.z + Math.sin(a) * 6, 0, Math.cos(a), 0.05, Math.sin(a), 1.2);
            level.sendParticles(ParticleTypes.FLAME, c.x + Math.cos(a) * 4, c.y + 1, c.z + Math.sin(a) * 4, 0, Math.cos(a), 0.1, Math.sin(a), 1.6);
        }
        for (int i = 1; i <= 24; i++) {
            later(i * 5, () -> {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(c.x - 14, c.y - 4, c.z - 14, c.x + 14, c.y + 60, c.z + 14),
                        e -> e != owner && MagicUtil.canHurt(e, owner) && Math.hypot(e.getX() - c.x, e.getZ() - c.z) <= 14)) {
                    hurt(owner, e, 2f);
                    e.setSecondsOnFire(4);
                }
                for (int k = 0; k < 6; k++) {
                    double y = c.y + RNG.nextDouble() * 60;
                    double a = RNG.nextDouble() * Math.PI * 2;
                    double r = RNG.nextDouble() * 10;
                    level.sendParticles(ParticleTypes.FLAME, c.x + Math.cos(a) * r, y, c.z + Math.sin(a) * r, 8, 1.2, 2.0, 1.2, 0.05);
                    level.sendParticles(ParticleTypes.LAVA, c.x + Math.cos(a) * r, y, c.z + Math.sin(a) * r, 1, 0.5, 0.5, 0.5, 0);
                }
                level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + 30, c.z, 20, 4, 25, 4, 0.02);
            });
        }
    }

    private static float hash(int x, int z) {
        int h = x * 73856093 ^ z * 19349663;
        h ^= h >>> 13;
        h *= 1274126177;
        return (h & 1023) / 1023f;
    }

    // ------------------------------------------------------------------ Rejilla de Desmantelar
    private static int rejilla(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel level = p.serverLevel();
        Vec3 dir = p.getLookAngle().normalize();
        Vec3 origin = p.getEyePosition().add(dir.scale(2.5));
        Sim s = new Sim();
        s.type = 1;
        s.level = level;
        s.owner = p;
        s.pos = origin;
        boolean cal = cal(p);
        s.vel = dir.scale(cal ? 0.45 : 1.9);
        s.half = cal ? 32f : 8f;
        s.life = cal ? 100 : 26;
        s.dmg = cal ? 45f : 14f;
        s.cal = cal;
        s.mode = BlockDestroyer.Mode.GRID;
        SIMS.add(s);
        fx(level, origin, KingFxPacket.GRID, origin, s.vel, s.half, 0, s.life, cal ? 1 : 0);
        anim(p, "rey_rejilla");
        sound(level, origin, SoundEvents.WARDEN_SONIC_BOOM, 1.2f, cal ? 0.7f : 1.6f);
        return cal ? 1500 : def.cooldown;
    }

    // ------------------------------------------------------------------ simulación por tick
    private static void tickSim(Sim s) {
        ServerLevel level = s.level;
        Vec3 next = s.pos.add(s.vel);
        double speed = s.vel.length();
        Vec3 dirN = s.vel.normalize();
        if (s.type == 2) {
            BlockHitResult hr = level.clip(new ClipContext(s.pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, s.owner));
            if (hr.getType() == HitResult.Type.BLOCK) {
                explodeFuga(level, s.owner, hr.getLocation().subtract(dirN.scale(0.3)), s.cal);
                s.life = 0;
                return;
            }
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(s.pos, next).inflate(1.2),
                    e -> e != s.owner && MagicUtil.canHurt(e, s.owner))) {
                explodeFuga(level, s.owner, e.position().add(0, e.getBbHeight() * 0.5, 0), s.cal);
                s.life = 0;
                return;
            }
            s.pos = next;
            level.sendParticles(ParticleTypes.FLAME, next.x, next.y, next.z, 4, 0.2, 0.2, 0.2, 0.02);
            if (--s.life <= 0) {
                explodeFuga(level, s.owner, s.pos, s.cal);
            }
            return;
        }
        s.pos = next;
        if (s.type == 1 && s.cal && s.life % 6 == 0) {
            var bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                Vec3 o = s.owner.position().add((RNG.nextDouble() - 0.5) * 16, 0, (RNG.nextDouble() - 0.5) * 16);
                bolt.moveTo(o.x, o.y, o.z);
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
        }
        Vec3[] fr = KingMath.frame(s.vel, s.type == 0 ? s.roll : 0f);
        Vec3 u = fr[0];
        Vec3 v = fr[1];
        double hu = s.half;
        double hv = s.type == 0 ? 0.9 : s.half;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(s.pos, s.pos).inflate(s.half + 2),
                e -> e != s.owner && MagicUtil.canHurt(e, s.owner))) {
            if (s.hit.contains(e.getUUID()) && !s.repeat) {
                continue;
            }
            Vec3 rel = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(s.pos);
            double along = rel.dot(dirN);
            if (Math.abs(along) > speed + e.getBbWidth() * 0.5 + 0.4) {
                continue;
            }
            double pu = rel.dot(u);
            double pv = rel.dot(v);
            if (Math.abs(pu) <= hu + e.getBbWidth() * 0.5 && Math.abs(pv) <= hv + e.getBbHeight() * 0.5) {
                if (s.repeat) {
                    if (s.life % s.hitEvery == 0) {
                        hurt(s.owner, e, s.dmg);
                    }
                    Vec3 pull = s.pos.subtract(e.position()).scale(0.08);
                    e.setDeltaMovement(e.getDeltaMovement().add(pull.x, pull.y * 0.5, pull.z));
                    e.hurtMarked = true;
                    continue;
                }
                s.hit.add(e.getUUID());
                hurt(s.owner, e, s.dmg);
                level.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(), 10, 0.3, 0.4, 0.3, 0.3);
            }
        }
        if (BlockDestroyer.allowed(level) && s.mode != null) {
            if (s.type == 0) {
                double thick = s.cal ? 1.2 : 0.4;
                for (double t = -s.half; t <= s.half; t += 0.7) {
                    for (double w = -thick; w <= thick; w += 0.8) {
                        BlockPos bp = BlockPos.containing(s.pos.add(u.scale(t)).add(v.scale(w)));
                        if (s.done.add(bp.asLong())) {
                            BlockDestroyer.queue(level, bp, s.mode);
                        }
                    }
                }
            } else {
                int a = (int) s.half;
                for (int iu = -a; iu <= a; iu++) {
                    for (int iv = -a; iv <= a; iv++) {
                        for (double k = 0; k < speed; k += 0.9) {
                            BlockPos bp = BlockPos.containing(s.pos.add(fr[2].scale(iu)).add(fr[3].scale(iv)).subtract(dirN.scale(k)));
                            if (!level.getBlockState(bp).isAir()) {
                                BlockDestroyer.queue(level, bp, s.mode);
                            }
                        }
                    }
                }
            }
        }
        s.life--;
    }

    // ------------------------------------------------------------------ tick del servidor
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        tick++;
        for (Iterator<Sim> it = SIMS.iterator(); it.hasNext(); ) {
            Sim s = it.next();
            if (s.life <= 0 || !s.owner.isAlive() || s.owner.hasDisconnected()) {
                it.remove();
                continue;
            }
            tickSim(s);
            if (s.life <= 0) {
                it.remove();
            }
        }
        for (Iterator<Channel> it = CHANNELS.iterator(); it.hasNext(); ) {
            Channel c = it.next();
            if (tick >= c.until || !c.p.isAlive() || c.p.hasDisconnected()) {
                it.remove();
                continue;
            }
            if (c.type == 0) {
                tickTajo(c);
            } else {
                tickInversa(c);
            }
        }
        if (!TASKS.isEmpty()) {
            List<Task> due = new ArrayList<>();
            for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
                Task t = it.next();
                if (tick >= t.at) {
                    due.add(t);
                    it.remove();
                }
            }
            for (Task t : due) {
                t.run.run();
            }
        }
        if (!FORM_END.isEmpty() && tick % 5 == 0) {
            for (Iterator<Map.Entry<UUID, Long>> it = FORM_END.entrySet().iterator(); it.hasNext(); ) {
                var e = it.next();
                if (tick >= e.getValue()) {
                    it.remove();
                    var srv = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
                    ServerPlayer pl = srv == null ? null : srv.getPlayerList().getPlayer(e.getKey());
                    endForm(e.getKey(), pl);
                }
            }
        }
    }

    // ------------------------------------------------------------------ Ultimate: Santuario Malevolente
    public static int ultimate(ServerPlayer p, PlayerMagic m, SpellDef def) {
        final boolean cal = cal(p);
        final ServerLevel level = p.serverLevel();
        final double R = cal ? 55 : 45;
        // daño total por enemigo comparable al de la ultimate de Godspeed (~477): Shrine ~430 (deja a un Warden con poca vida),
        // Calamity ~525 (un poco más). 75 % en cortes constantes durante 20 s y 25 % en el tajo final del santuario.
        final float totalDmg = cal ? 525f : 430f;
        final float tickDmg = totalDmg * 0.75f / 40f;
        final float finalDmg = totalDmg * 0.25f;
        final Vec3 c = p.position();
        Vec3 look = p.getLookAngle();
        Vec3 back = new Vec3(-look.x, 0, -look.z);
        back = back.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, -1) : back.normalize();
        Vec3 tpos = c.add(back.scale(24));
        fx(level, c, KingFxPacket.TEMPLE, tpos, back.scale(-1), (float) R, cal ? 1f : 0f, 400, 0);
        anim(p, cal ? "rey_ult_c" : "rey_ult_s");
        sound(level, c, SoundEvents.WITHER_SPAWN, 3f, 0.5f);
        sound(level, c, SoundEvents.ENDER_DRAGON_GROWL, 3f, 0.6f);
        // columnas del disco ordenadas por distancia para destruir de dentro hacia fuera
        final boolean destroy = BlockDestroyer.allowed(level);
        final int cx = (int) Math.floor(c.x);
        final int cy = (int) Math.floor(c.y);
        final int cz = (int) Math.floor(c.z);
        final List<int[]> cols = new ArrayList<>();
        if (destroy) {
            int Ri = (int) R;
            for (int dx = -Ri; dx <= Ri; dx++) {
                for (int dz = -Ri; dz <= Ri; dz++) {
                    if (dx * dx + dz * dz <= R * R) {
                        cols.add(new int[]{dx, dz});
                    }
                }
            }
            cols.sort((a, b) -> Integer.compare(a[0] * a[0] + a[1] * a[1], b[0] * b[0] + b[1] * b[1]));
        }
        final int total = cols.size();
        final int[] idx = {0};
        for (int t = 1; t <= 400; t++) {
            final int tt = t;
            later(t, () -> {
                if (!p.isAlive() || p.hasDisconnected()) {
                    return;
                }
                // cortes constantes grandes y pequeños en toda el área
                if (tt % 2 == 0) {
                    for (int k = 0; k < 7; k++) {
                        double a = RNG.nextDouble() * Math.PI * 2;
                        double r = Math.sqrt(RNG.nextDouble()) * R;
                        Vec3 pos = c.add(Math.cos(a) * r, 0.3 + RNG.nextDouble() * 14, Math.sin(a) * r);   // media esfera: nada bajo el suelo
                        boolean big = RNG.nextInt(4) == 0;
                        fx(level, c, KingFxPacket.SLASH, pos, Vec3.ZERO, (float) (RNG.nextDouble() * Math.PI),
                                big ? 6f + RNG.nextFloat() * 6f : 1.5f + RNG.nextFloat() * 2f, 6, cal ? 1 : 0);
                    }
                }
                // surcos largos en el suelo (3 a 10 bloques, 2 de profundidad) al azar
                if (destroy && tt % 8 == 3 && tt <= 380) {
                    double a = RNG.nextDouble() * Math.PI * 2;
                    double r = Math.sqrt(RNG.nextDouble()) * (R - 3);
                    double sx = c.x + Math.cos(a) * r;
                    double sz = c.z + Math.sin(a) * r;
                    double da = RNG.nextDouble() * Math.PI * 2;
                    int len = 3 + RNG.nextInt(8);
                    double dx = Math.cos(da);
                    double dz = Math.sin(da);
                    for (int i = 0; i < len; i++) {
                        int gx = (int) Math.floor(sx + dx * i);
                        int gz = (int) Math.floor(sz + dz * i);
                        if (!level.isLoaded(new BlockPos(gx, cy, gz))) {
                            continue;
                        }
                        for (int y = cy + 2; y >= cy - 6; y--) {
                            BlockPos gp = new BlockPos(gx, y, gz);
                            var st = level.getBlockState(gp);
                            if (!st.isAir() && st.getFluidState().isEmpty() && !st.canBeReplaced()) {
                                BlockDestroyer.queue(level, gp, BlockDestroyer.Mode.ALL_BUT_OBSIDIAN);
                                BlockDestroyer.queue(level, gp.below(), BlockDestroyer.Mode.ALL_BUT_OBSIDIAN);
                                break;
                            }
                        }
                    }
                    fx(level, c, KingFxPacket.SLASH, new Vec3(sx + dx * len * 0.5, cy + 0.4, sz + dz * len * 0.5), Vec3.ZERO,
                            (float) da, (float) len, 6, cal ? 1 : 0);
                }
                if (tt % 10 == 0) {
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(R),
                            e -> e != p && MagicUtil.canHurt(e, p) && e.position().distanceTo(c) <= R)) {
                        hurt(p, e, tickDmg);
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2, false, false));
                    }
                }
                if (tt == 400) {
                    sound(level, c, SoundEvents.LIGHTNING_BOLT_THUNDER, 4f, 0.5f);
                    fx(level, c, KingFxPacket.SLASH, c.add(0, 4, 0), Vec3.ZERO, 0f, 16f, 8, cal ? 1 : 0);
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(R),
                            e -> e != p && MagicUtil.canHurt(e, p) && e.position().distanceTo(c) <= R)) {
                        hurt(p, e, finalDmg);
                    }
                }
                if (destroy && tt <= 360 && idx[0] < total) {
                    int upTo = (int) ((long) total * tt / 360);
                    while (idx[0] < upTo) {
                        int[] col = cols.get(idx[0]++);
                        double d2 = col[0] * col[0] + col[1] * col[1];
                        int h = (int) Math.sqrt(R * R - d2);
                        int x = cx + col[0];
                        int z = cz + col[1];
                        if (!level.isLoaded(new BlockPos(x, cy, z))) {
                            continue;
                        }
                        for (int y = cy; y <= Math.min(level.getMaxBuildHeight() - 1, cy + h); y++) {   // media esfera: el suelo (cy-1) no se toca
                            BlockPos bp = new BlockPos(x, y, z);
                            if (!level.getBlockState(bp).isAir()) {
                                BlockDestroyer.queue(level, bp, BlockDestroyer.Mode.ALL_BUT_OBSIDIAN);
                            }
                        }
                    }
                }
            });
        }
        return def.cooldown;
    }

    // ------------------------------------------------------------------ mantener R (Fuga: la flecha de fuego visible)
    public static void hold(ServerPlayer p, String id, boolean on) {
        if (!on || !"rey_fuga".equals(id)) {
            return;
        }
        Vec3 o = hand(p);
        fx(p.serverLevel(), o, KingFxPacket.AIM, o, p.getLookAngle(), 0, 0, 14, p.getId());
        anim(p, "rey_fuga_aim");
    }

    // ------------------------------------------------------------------ Forma Heian
    public static int heian(ServerPlayer p, PlayerMagic m, SpellDef def) {
        UUID id = p.getUUID();
        long now = tick;
        if (KingForm.any(id)) {
            return -1;
        }
        long cd = FORM_CD.getOrDefault(id, 0L);
        if (now < cd) {
            p.displayClientMessage(Component.literal("El Rey de la Era Heian se recarga: " + ((cd - now + 19) / 20) + " s"), true);
            return -1;
        }
        ServerLevel level = p.serverLevel();
        KingForm.CHANGING.put(id, (int) now);
        KingFormPacket.send(p, 1);
        anim(p, "rey_heian");
        sound(level, p.position(), SoundEvents.WITHER_SPAWN, 1.2f, 0.6f);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + 1, p.getZ(), 80, 0.6, 1.0, 0.6, 0.06);
        later(30, () -> {
            if (p.isAlive() && KingForm.CHANGING.containsKey(id)) {
                var bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(p.getX(), p.getY(), p.getZ());
                    bolt.setVisualOnly(true);
                    level.addFreshEntity(bolt);
                }
            }
        });
        later(60, () -> {
            KingForm.CHANGING.remove(id);
            if (!p.isAlive() || p.hasDisconnected()) {
                return;
            }
            KingForm.ACTIVE.add(id);
            AttributeInstance hp = p.getAttribute(Attributes.MAX_HEALTH);
            if (hp != null && hp.getModifier(HEART_MOD) == null) {
                hp.addTransientModifier(new AttributeModifier(HEART_MOD, "forma_heian", 40.0, AttributeModifier.Operation.ADDITION));
            }
            p.setHealth(p.getMaxHealth());
            p.refreshDimensions();
            KingFormPacket.send(p, 2);
            FORM_END.put(id, tick + 1200);
            level.sendParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY() + 1.5, p.getZ(), 4, 1.5, 1.5, 1.5, 0);
            sound(level, p.position(), SoundEvents.ENDER_DRAGON_GROWL, 1.2f, 0.7f);
            p.displayClientMessage(Component.literal("Rey de la Era Heian: 1 minuto."), true);
        });
        return 1;
    }

    private static void endForm(UUID id, ServerPlayer p) {
        KingForm.ACTIVE.remove(id);
        KingForm.CHANGING.remove(id);
        FORM_END.remove(id);
        FORM_CD.put(id, tick + 1800);
        if (p != null) {
            AttributeInstance hp = p.getAttribute(Attributes.MAX_HEALTH);
            if (hp != null) {
                hp.removeModifier(HEART_MOD);
            }
            if (p.getHealth() > p.getMaxHealth()) {
                p.setHealth(p.getMaxHealth());
            }
            p.refreshDimensions();
            KingFormPacket.send(p, 0);
            p.displayClientMessage(Component.literal("El Rey de la Era Heian terminó. Recarga: 1:30"), true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            UUID id = p.getUUID();
            if (KingForm.any(id)) {
                endForm(id, p);
            }
            FIRST_CUT.remove(id);
            CHARGE.remove(id);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && KingForm.any(p.getUUID())) {
            endForm(p.getUUID(), p);
        }
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player p && KingForm.CHANGING.containsKey(p.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTrack(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer t && event.getEntity() instanceof ServerPlayer viewer && KingForm.any(t.getUUID())) {
            com.jetvalley.magiaclover.network.ModNetwork.CHANNEL.send(
                    net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> viewer),
                    new KingFormPacket(t.getUUID(), KingForm.has(t.getUUID()) ? 2 : 1));
        }
    }

    /** El tamaño de la hitbox de quien está en Forma Heian: 1 de ancho por 4 de alto (en cliente y servidor). */
    @SubscribeEvent
    public static void onSize(EntityEvent.Size event) {
        if (event.getEntity() instanceof Player p && KingForm.has(p.getUUID())) {
            net.minecraft.world.entity.Pose pose = event.getPose();
            if (pose == net.minecraft.world.entity.Pose.STANDING || pose == net.minecraft.world.entity.Pose.CROUCHING) {
                float h = pose == net.minecraft.world.entity.Pose.CROUCHING ? 3.5f : KingForm.HEIGHT;
                event.setNewSize(net.minecraft.world.entity.EntityDimensions.scalable(KingForm.WIDTH, h), false);
                event.setNewEyeHeight(h * 0.9f);   // la cámara sube con el cuerpo (los jugadores fijan 1.62 por defecto)
            }
        }
    }

    private KingSpells() {
    }
}
