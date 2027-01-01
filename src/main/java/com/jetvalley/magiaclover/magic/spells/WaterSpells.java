package com.jetvalley.magiaclover.magic.spells;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.MagicUtil;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.jetvalley.magiaclover.magic.SpellKind;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Libro 6: Agua. Mecánica propia "Empapado": lo que tocan tus hechizos queda mojado unos segundos.
 * Un objetivo empapado recibe más daño de rayos, se apaga si arde, y los aliados empapados se curan poco a poco.
 */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID)
public final class WaterSpells {
    public static final int SOAK_TICKS = 200;
    public static final int SECRET_SOAKED = 60;
    private static final Map<UUID, Long> WET = new HashMap<>();
    private static final ParticleOptions BLUE = MagicUtil.dust(0.18f, 0.55f, 1.0f, 0.8f);
    private static final ParticleOptions FOAM = MagicUtil.dust(0.85f, 0.97f, 1.0f, 0.7f);
    private static final ParticleOptions DEEP = MagicUtil.dust(0.05f, 0.2f, 0.7f, 1.0f);

    // ------------------------------------------------------------------ registro
    public static void register(Consumer<SpellDef> reg) {
        BookType b = BookType.AGUA;
        SpellKind n = SpellKind.NORMAL;
        reg.accept(new SpellDef("agua_lanza", b, n, 12, 30, 0, 0, 0).caster(WaterSpells::lanza));
        reg.accept(new SpellDef("agua_esfera", b, n, 30, 180, 1, -1, 1, "agua_lanza").caster(WaterSpells::esfera));
        reg.accept(new SpellDef("agua_ola", b, n, 35, 220, 1, 1, 1, "agua_lanza").caster(WaterSpells::ola));
        reg.accept(new SpellDef("agua_escudo", b, n, 40, 400, 2, -1, 2, "agua_esfera").caster(WaterSpells::escudo));
        reg.accept(new SpellDef("agua_remolino", b, n, 40, 300, 2, 1, 2, "agua_ola").caster(WaterSpells::remolino));
        reg.accept(new SpellDef("agua_espejismo", b, n, 30, 200, 3, 0, 3, "agua_escudo", "agua_remolino").caster(WaterSpells::espejismo));
        reg.accept(new SpellDef("dragon_tormenta", b, SpellKind.ULTIMATE, 0, 200, 4, 0, 4, "agua_espejismo", "agua_remolino")
                .leaves(4).caster(WaterSpells::dragon));
        reg.accept(new SpellDef("respiracion_abismo", b, SpellKind.SECRET, 0, 2400, 3, 1, 0).caster(WaterSpells::abismo));
    }

    // ------------------------------------------------------------------ Empapado
    public static boolean isWet(LivingEntity e) {
        Long until = WET.get(e.getUUID());
        return until != null && until > e.level().getGameTime();
    }

    /** Moja a la entidad. Cuenta para el secreto y la misión del libro cuando es un enemigo nuevo. */
    public static void soak(ServerPlayer owner, LivingEntity e, int ticks) {
        boolean fresh = !isWet(e);
        WET.put(e.getUUID(), e.level().getGameTime() + ticks);
        e.clearFire();
        if (fresh && owner != null && e != owner && MagicUtil.canHurt(e, owner)) {
            MagicManager.addSecretProgress(owner, BookType.AGUA, 1);
            MagicManager.questProgress(owner, 0);
        }
        if (e.level() instanceof ServerLevel lv) {
            lv.sendParticles(ParticleTypes.SPLASH, e.getX(), e.getY() + e.getBbHeight() * 0.6, e.getZ(), 14, 0.3, 0.4, 0.3, 0.1);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity v = event.getEntity();
        if (v.level().isClientSide || !isWet(v)) {
            return;
        }
        if (event.getSource().is(DamageTypes.LIGHTNING_BOLT)) {
            event.setAmount(event.getAmount() * 1.6f);
        }
    }

    /** Daño de un hechizo de rayo contra un objetivo empapado: +35 %. Lo usan los rayos de Godspeed. */
    public static float conduct(LivingEntity target, float dmg) {
        return isWet(target) ? dmg * 1.35f : dmg;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || WET.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Long>> it = WET.entrySet().iterator();
        long now = event.getServer().overworld().getGameTime();
        while (it.hasNext()) {
            if (it.next().getValue() < now - 40) {
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) {
            return;
        }
        if (p.tickCount % 5 == 0 && isWet(p)) {
            ((ServerLevel) p.level()).sendParticles(ParticleTypes.FALLING_WATER, p.getX(), p.getY() + 1.9, p.getZ(), 2, 0.25, 0.1, 0.25, 0);
            if (p.tickCount % 40 == 0 && p.getHealth() < p.getMaxHealth()) {
                p.heal(1.0f);
            }
        }
    }

    // ------------------------------------------------------------------ utilidades
    private static ServerLevel lv(ServerPlayer p) {
        return p.serverLevel();
    }

    private static void ring(ServerLevel lv, Vec3 c, double r, int n, ParticleOptions part, double y) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            lv.sendParticles(part, c.x + Math.cos(a) * r, c.y + y, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    // ------------------------------------------------------------------ 1. Lanza de Agua
    private static int lanza(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel lv = lv(p);
        Vec3 dir = p.getLookAngle();
        Vec3 from = p.getEyePosition().add(dir.scale(0.6)).add(0, -0.25, 0);
        var hit = MagicUtil.trace(p, dir, 34);
        Vec3 to = hit.end();
        double len = to.subtract(from).length();
        for (double t = 0; t < len; t += 0.3) {
            Vec3 q = from.add(dir.scale(t));
            double w = 0.18 * Math.sin(t * 2.2);
            lv.sendParticles(BLUE, q.x + w, q.y, q.z + w, 1, 0.04, 0.04, 0.04, 0);
            if (((int) (t * 3.3)) % 3 == 0) {
                lv.sendParticles(FOAM, q.x, q.y, q.z, 1, 0.08, 0.08, 0.08, 0);
            }
            if (((int) (t * 3.3)) % 5 == 0) {
                lv.sendParticles(ParticleTypes.BUBBLE, q.x, q.y, q.z, 1, 0.1, 0.1, 0.1, 0.02);
            }
        }
        lv.sendParticles(ParticleTypes.SPLASH, to.x, to.y, to.z, 30, 0.4, 0.4, 0.4, 0.2);
        lv.playSound(null, p.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.5f);
        for (LivingEntity e : GambitSpells.enemies(lv, p, from.add(dir.scale(len / 2)), len / 2 + 1.5)) {
            if (segDist(from, to, e.position().add(0, e.getBbHeight() / 2, 0)) <= 1.4) {
                GambitSpells.hurt(p, e, 9f);
                soak(p, e, SOAK_TICKS);
                e.push(dir.x * 0.4, 0.15, dir.z * 0.4);
            }
        }
        return def.cooldown;
    }

    private static double segDist(Vec3 a, Vec3 b, Vec3 q) {
        Vec3 ab = b.subtract(a);
        double l2 = ab.lengthSqr();
        double t = l2 < 1e-6 ? 0 : Math.max(0, Math.min(1, q.subtract(a).dot(ab) / l2));
        return a.add(ab.scale(t)).distanceTo(q);
    }

    // ------------------------------------------------------------------ 2. Esfera Acuática
    private static int esfera(ServerPlayer p, PlayerMagic m, SpellDef def) {
        LivingEntity target = MagicUtil.targetEntity(p, 26);
        if (target == null) {
            MagicUtil.msg(p, "\u00A7bNecesitas un objetivo a la vista");
            return -1;
        }
        ServerLevel lv = lv(p);
        soak(p, target, SOAK_TICKS + 60);
        lv.playSound(null, target.blockPosition(), SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, net.minecraft.sounds.SoundSource.PLAYERS, 1.4f, 0.8f);
        for (int i = 0; i < 60; i++) {
            final int k = i;
            GambitSpells.later(i, () -> {
                if (!target.isAlive()) {
                    return;
                }
                Vec3 c = target.position().add(0, target.getBbHeight() / 2, 0);
                double r = Math.max(1.2, target.getBbWidth());
                for (int j = 0; j < 14; j++) {
                    double th = Math.acos(1 - 2 * Math.random());
                    double ph = Math.random() * Math.PI * 2;
                    lv.sendParticles(BLUE, c.x + r * Math.sin(th) * Math.cos(ph), c.y + r * Math.cos(th), c.z + r * Math.sin(th) * Math.sin(ph), 1, 0, 0, 0, 0);
                }
                if (k % 3 == 0) {
                    lv.sendParticles(ParticleTypes.BUBBLE, c.x, c.y, c.z, 3, 0.4, 0.5, 0.4, 0.02);
                }
                target.setDeltaMovement(target.getDeltaMovement().multiply(0.4, 0.0, 0.4).add(0, 0.04, 0));
                target.hurtMarked = true;
                target.fallDistance = 0;
                if (k % 10 == 9) {
                    GambitSpells.hurt(p, target, 2.5f);
                    target.setAirSupply(Math.max(-20, target.getAirSupply() - 60));
                }
            });
        }
        return def.cooldown;
    }

    // ------------------------------------------------------------------ 3. Ola Rompiente
    private static int ola(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel lv = lv(p);
        Vec3 dir = new Vec3(p.getLookAngle().x, 0, p.getLookAngle().z).normalize();
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        Vec3 start = p.position().add(dir.scale(1.5));
        lv.playSound(null, p.blockPosition(), SoundEvents.GENERIC_SPLASH, net.minecraft.sounds.SoundSource.PLAYERS, 1.6f, 0.6f);
        final java.util.Set<UUID> done = new java.util.HashSet<>();
        for (int i = 0; i < 20; i++) {
            final int k = i;
            GambitSpells.later(i, () -> {
                Vec3 c = start.add(dir.scale(k * 0.9));
                Vec3 g = GambitSpells.ground(lv, c);
                for (double w = -5; w <= 5; w += 0.5) {
                    Vec3 q = g.add(side.scale(w));
                    double crest = 2.2 * Math.cos(w / 5 * Math.PI / 2);
                    for (double h = 0; h <= crest; h += 0.45) {
                        lv.sendParticles(h > crest - 0.5 ? FOAM : (h > crest * 0.5 ? BLUE : DEEP), q.x, q.y + h, q.z, 1, 0.05, 0.05, 0.05, 0);
                    }
                    if (Math.random() < 0.3) {
                        lv.sendParticles(ParticleTypes.SPLASH, q.x, q.y + crest, q.z, 3, 0.2, 0.1, 0.2, 0.1);
                    }
                }
                for (LivingEntity e : GambitSpells.enemies(lv, p, g.add(0, 1, 0), 6.0)) {
                    Vec3 rel = e.position().subtract(g);
                    if (Math.abs(rel.dot(side)) <= 5.6 && Math.abs(rel.dot(dir)) <= 1.6 && done.add(e.getUUID())) {
                        GambitSpells.hurt(p, e, 7f);
                        soak(p, e, SOAK_TICKS);
                        e.push(dir.x * 1.6, 0.6, dir.z * 1.6);
                        e.hurtMarked = true;
                    }
                }
                if (k % 3 == 0) {
                    lv.playSound(null, g.x, g.y, g.z, SoundEvents.WATER_AMBIENT, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 0.7f);
                }
            });
        }
        return def.cooldown;
    }

    // ------------------------------------------------------------------ 4. Escudo de Rocío
    private static int escudo(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel lv = lv(p);
        Vec3 c = p.position();
        lv.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.6f);
        for (int i = 0; i < 100; i++) {
            final int k = i;
            GambitSpells.later(i, () -> {
                for (int j = 0; j < 22; j++) {
                    double th = Math.acos(1 - Math.random());
                    double ph = Math.random() * Math.PI * 2;
                    lv.sendParticles(BLUE, c.x + 5 * Math.sin(th) * Math.cos(ph), c.y + 5 * Math.cos(th), c.z + 5 * Math.sin(th) * Math.sin(ph), 1, 0, 0, 0, 0);
                }
                ring(lv, c, 5, 40, FOAM, 0.1);
                if (k % 20 == 0) {
                    for (ServerPlayer a : GambitSpells.allies(lv, p, c, 5.5)) {
                        a.heal(3.0f);
                        a.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 1, true, false, true));
                        a.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 60, 1, true, false, true));
                        soak(p, a, 60);
                        lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, a.getX(), a.getY() + 1, a.getZ(), 6, 0.4, 0.5, 0.4, 0);
                    }
                }
            });
        }
        return def.cooldown;
    }

    // ------------------------------------------------------------------ 5. Remolino
    private static int remolino(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel lv = lv(p);
        Vec3 c = GambitSpells.ground(lv, MagicUtil.trace(p, p.getLookAngle(), 24).end());
        lv.playSound(null, c.x, c.y, c.z, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, net.minecraft.sounds.SoundSource.PLAYERS, 1.6f, 0.7f);
        for (int i = 0; i < 90; i++) {
            final int k = i;
            GambitSpells.later(i, () -> {
                for (int j = 0; j < 36; j++) {
                    double h = Math.random() * 6;
                    double r = 1.0 + h * 0.75;
                    double a = k * 0.55 + h * 1.4 + j * 0.3;
                    lv.sendParticles(h > 4.5 ? FOAM : BLUE, c.x + Math.cos(a) * r, c.y + h, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
                for (LivingEntity e : GambitSpells.enemies(lv, p, c, 7.5)) {
                    Vec3 to = c.subtract(e.position());
                    Vec3 tang = new Vec3(-to.z, 0, to.x).normalize().scale(0.18);
                    Vec3 pull = to.multiply(1, 0, 1).normalize().scale(0.16);
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.7).add(pull).add(tang).add(0, 0.03, 0));
                    e.hurtMarked = true;
                    if (k % 10 == 0) {
                        GambitSpells.hurt(p, e, 3f);
                        soak(p, e, SOAK_TICKS);
                    }
                }
            });
        }
        GambitSpells.later(90, () -> {
            lv.sendParticles(ParticleTypes.SPLASH, c.x, c.y + 1, c.z, 120, 2.5, 1.5, 2.5, 0.3);
            for (LivingEntity e : GambitSpells.enemies(lv, p, c, 6)) {
                GambitSpells.hurt(p, e, 8f);
                e.push(0, 0.9, 0);
                e.hurtMarked = true;
            }
        });
        return def.cooldown;
    }

    // ------------------------------------------------------------------ 6. Espejismo Líquido
    private static int espejismo(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel lv = lv(p);
        Vec3 dir = p.getLookAngle();
        Vec3 from = p.position();
        var hit = MagicUtil.trace(p, new Vec3(dir.x, Math.max(-0.2, Math.min(0.3, dir.y)), dir.z).normalize(), 10);
        Vec3 to = hit.end().subtract(dir.scale(0.8));
        GodspeedSpells.protect(p, 12);
        lv.sendParticles(ParticleTypes.SPLASH, from.x, from.y + 1, from.z, 60, 0.4, 0.8, 0.4, 0.3);
        MagicUtil.line(lv, from.add(0, 1, 0), to.add(0, 1, 0), BLUE, 0.25);
        p.teleportTo(to.x, to.y, to.z);
        lv.sendParticles(ParticleTypes.SPLASH, to.x, to.y + 1, to.z, 60, 0.4, 0.8, 0.4, 0.3);
        lv.playSound(null, p.blockPosition(), SoundEvents.PLAYER_SPLASH, net.minecraft.sounds.SoundSource.PLAYERS, 1.2f, 1.3f);
        p.clearFire();
        p.heal(2.0f);
        soak(p, p, 100);
        return def.cooldown;
    }

    // ------------------------------------------------------------------ Secreto: Respiración del Abismo
    private static int abismo(ServerPlayer p, PlayerMagic m, SpellDef def) {
        p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 1200, 0, true, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 1200, 1, true, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 1200, 0, true, false, true));
        soak(p, p, 1200);
        ServerLevel lv = lv(p);
        lv.sendParticles(ParticleTypes.BUBBLE, p.getX(), p.getY() + 1, p.getZ(), 60, 0.6, 0.9, 0.6, 0.2);
        lv.playSound(null, p.blockPosition(), SoundEvents.CONDUIT_ACTIVATE, net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.0f);
        return def.cooldown;
    }

    // ------------------------------------------------------------------ Ultimate: Dragón de Tormenta Marina
    private static int dragon(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel lv = lv(p);
        Vec3 lk = p.getLookAngle();
        final Vec3 c = p.position().add(new Vec3(lk.x, 0, lk.z).normalize().scale(17));
        final double baseY = GambitSpells.ground(lv, c).y;
        final java.util.ArrayList<Vec3> trail = new java.util.ArrayList<>();
        final Map<UUID, Integer> lastHit = new HashMap<>();
        MagicUtil.msg(p, "\u00A79\u00A7l\u00A1DRAG\u00D3N DE TORMENTA MARINA!");
        lv.playSound(null, p.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, net.minecraft.sounds.SoundSource.PLAYERS, 1.6f, 0.6f);
        final int total = 120;
        GambitSpells.fx(lv, c, com.jetvalley.magiaclover.network.GambitFxPacket.DRAGON, new Vec3(c.x, baseY, c.z), Vec3.ZERO, 0, 0, total, 0);
        for (int t = 0; t < total; t++) {
            final int k = t;
            GambitSpells.later(t, () -> {
                double prog = k / (double) total;
                double th = k * 0.085;
                double r = 5 + 8 * Math.sin(prog * Math.PI);
                Vec3 head = new Vec3(c.x + Math.cos(th) * r, baseY + 6.5 + 3.0 * Math.sin(k * 0.19), c.z + Math.sin(th) * r);
                trail.add(head);
                int n = trail.size();
                // lluvia de tormenta
                for (int j = 0; j < 40; j++) {
                    double a = Math.random() * Math.PI * 2;
                    double rr = Math.random() * 20;
                    lv.sendParticles(ParticleTypes.FALLING_WATER, c.x + Math.cos(a) * rr, baseY + 14, c.z + Math.sin(a) * rr, 1, 0, 0, 0, 0);
                }
                if (k % 4 == 0) {
                    lv.sendParticles(ParticleTypes.SPLASH, c.x, baseY + 0.2, c.z, 60, 9, 0.1, 9, 0.2);
                }
                if (k % 3 == 0) {
                    lv.sendParticles(ParticleTypes.SPLASH, head.x, head.y, head.z, 10, 2.5, 2.0, 2.5, 0.05);
                }
                if (k % 6 == 0) {
                    lv.playSound(null, head.x, head.y, head.z, SoundEvents.GENERIC_SPLASH, net.minecraft.sounds.SoundSource.PLAYERS, 1.6f, 0.5f + (float) Math.random() * 0.3f);
                }
                // golpes
                for (int i = Math.max(0, n - 5); i < n; i += 2) {
                    Vec3 q = trail.get(i);
                    for (LivingEntity e : GambitSpells.enemies(lv, p, q, 5.0)) {
                        Integer last = lastHit.get(e.getUUID());
                        if (last == null || k - last >= 20) {
                            lastHit.put(e.getUUID(), k);
                            GambitSpells.hurt(p, e, 40f);
                            soak(p, e, SOAK_TICKS * 2);
                            Vec3 kb = e.position().subtract(q).normalize();
                            e.push(kb.x * 1.2, 0.7, kb.z * 1.2);
                            e.hurtMarked = true;
                        }
                    }
                }
                if (k % 20 == 0) {
                    for (ServerPlayer a : GambitSpells.allies(lv, p, c, 22)) {
                        a.heal(2.0f);
                        soak(p, a, 120);
                    }
                }
            });
        }
        GambitSpells.later(total, () -> {
            lv.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, net.minecraft.sounds.SoundSource.PLAYERS, 2.0f, 0.6f);
            lv.playSound(null, c.x, c.y, c.z, SoundEvents.ELDER_GUARDIAN_DEATH, net.minecraft.sounds.SoundSource.PLAYERS, 1.6f, 0.7f);
            for (int rr = 2; rr <= 16; rr += 2) {
                final int rad = rr;
                GambitSpells.later(rr / 2, () -> {
                    ring(lv, new Vec3(c.x, baseY, c.z), rad, 16 + rad * 5, FOAM, 0.4);
                    ring(lv, new Vec3(c.x, baseY, c.z), rad, 16 + rad * 5, BLUE, 1.2);
                    ring(lv, new Vec3(c.x, baseY, c.z), rad, 12 + rad * 3, DEEP, 2.2);
                });
            }
            lv.sendParticles(ParticleTypes.SPLASH, c.x, baseY + 1, c.z, 400, 8, 2, 8, 0.6);
            for (LivingEntity e : GambitSpells.enemies(lv, p, c, 16)) {
                GambitSpells.hurt(p, e, 55f);
                Vec3 kb = e.position().subtract(c).normalize();
                e.push(kb.x * 2.0, 0.9, kb.z * 2.0);
                e.hurtMarked = true;
            }
            for (ServerPlayer a : GambitSpells.allies(lv, p, c, 16)) {
                a.heal(10f);
                a.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
            }
        });
        return def.cooldown;
    }

    private WaterSpells() {
    }
}
