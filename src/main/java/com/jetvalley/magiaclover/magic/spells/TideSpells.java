package com.jetvalley.magiaclover.magic.spells;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.MagicUtil;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.jetvalley.magiaclover.magic.SpellKind;
import com.jetvalley.magiaclover.network.GambitFxPacket;
import com.jetvalley.magiaclover.registry.ModEffects;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Libro 7: Marea. Evolución permanente del Agua con moveset propio de dragón y océano: rayos enormes, esferas colosales,
 * olas de área gigante, armadura de cristal, alas de agua (vuelo propio) y la ultimate del Diluvio Celeste.
 */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID)
public final class TideSpells {
    private static final ParticleOptions CYAN = MagicUtil.dust(0.25f, 0.92f, 1.0f, 1.0f);
    private static final ParticleOptions FOAM = MagicUtil.dust(0.92f, 1.0f, 1.0f, 0.9f);
    private static final ParticleOptions DEEP = MagicUtil.dust(0.05f, 0.35f, 0.9f, 1.1f);
    private static final ParticleOptions GOLD = MagicUtil.dust(1.0f, 0.88f, 0.45f, 0.8f);
    private static final Set<UUID> FLYING = new HashSet<>();
    private static final float WING_DRAIN = 0.12f;

    public static void register(Consumer<SpellDef> reg) {
        BookType b = BookType.MAREA;
        SpellKind n = SpellKind.NORMAL;
        reg.accept(new SpellDef("marea_aliento", b, n, 45, 260, 0, 0, 0).caster(TideSpells::aliento));
        reg.accept(new SpellDef("marea_esfera", b, n, 50, 400, 1, -1, 1, "marea_aliento").caster(TideSpells::esfera));
        reg.accept(new SpellDef("marea_corona", b, n, 40, 500, 1, 1, 1, "marea_aliento").caster(TideSpells::corona));
        reg.accept(new SpellDef("marea_maremoto", b, n, 60, 600, 2, -1, 2, "marea_esfera").caster(TideSpells::maremoto));
        reg.accept(new SpellDef("marea_escamas", b, n, 45, 700, 2, 1, 2, "marea_corona").caster(TideSpells::escamas));
        reg.accept(new SpellDef("marea_alas", b, n, 30, 40, 3, 0, 3, "marea_maremoto", "marea_escamas").caster(TideSpells::alas));
        reg.accept(new SpellDef("marea_dragon", b, SpellKind.ULTIMATE, 0, 200, 4, 0, 4, "marea_alas")
                .leaves(4).caster(TideSpells::diluvio));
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

    private static double segDist(Vec3 a, Vec3 b, Vec3 q) {
        Vec3 ab = b.subtract(a);
        double l2 = ab.lengthSqr();
        double t = l2 < 1e-6 ? 0 : Math.max(0, Math.min(1, q.subtract(a).dot(ab) / l2));
        return a.add(ab.scale(t)).distanceTo(q);
    }

    private static void sound(ServerLevel lv, Vec3 at, net.minecraft.sounds.SoundEvent ev, float vol, float pitch) {
        lv.playSound(null, at.x, at.y, at.z, ev, SoundSource.PLAYERS, vol, pitch);
    }

    // ------------------------------------------------------------------ 1. Aliento del Dragón
    private static int aliento(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel lv = lv(p);
        sound(lv, p.position(), SoundEvents.ELDER_GUARDIAN_CURSE, 1.4f, 1.4f);
        sound(lv, p.position(), SoundEvents.GENERIC_SPLASH, 1.6f, 0.5f);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 34, 4, true, false, false));
        final int total = 34;
        final Map<UUID, Integer> last = new HashMap<>();
        GambitSpells.fx(lv, p.position(), GambitFxPacket.TIDE_BREATH, p.getEyePosition(), Vec3.ZERO, 1f, 0, total, p.getId());
        for (int k = 0; k < total; k++) {
            final int t = k;
            GambitSpells.later(k, () -> {
                if (!p.isAlive()) {
                    return;
                }
                Vec3 dir = p.getLookAngle();
                Vec3 from = p.getEyePosition().add(dir.scale(0.7)).add(0, -0.3, 0);
                double grow = Math.min(1.0, t / 5.0);
                double fade = t > total - 6 ? (total - t) / 6.0 : 1.0;
                double range = 44 * grow;
                Vec3 to = MagicUtil.trace(p, dir, range).end();
                double len = to.subtract(from).length();
                double rad = (0.5 + 1.0 * Math.min(1.0, len / 20.0)) * fade;
                if (t % 4 == 0) {
                    sound(lv, to, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.0f, 0.7f);
                    for (LivingEntity e : GambitSpells.enemies(lv, p, from.add(dir.scale(len / 2)), len / 2 + 3)) {
                        if (segDist(from, to, e.position().add(0, e.getBbHeight() / 2, 0)) <= Math.max(2.0, rad * 1.4 + e.getBbWidth() * 0.5)) {
                            Integer l = last.get(e.getUUID());
                            if (l == null || t - l >= 4) {
                                last.put(e.getUUID(), t);
                                GambitSpells.hurt(p, e, 7f);
                                WaterSpells.soak(p, e, WaterSpells.SOAK_TICKS);
                                e.push(dir.x * 0.5, 0.12, dir.z * 0.5);
                                e.hurtMarked = true;
                            }
                        }
                    }
                }
            });
        }
        return def.cooldown;
    }

    // ------------------------------------------------------------------ 2. Esfera Colosal
    private static int esfera(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel lv = lv(p);
        Vec3 look = p.getLookAngle();
        Vec3 dir = new Vec3(look.x, look.y * 0.3, look.z).normalize();
        final Vec3[] c = {p.getEyePosition().add(dir.scale(6))};
        final double radius = 3.6;
        final int orbId = (int) (System.nanoTime() & 0x3fffffff);
        sound(lv, p.position(), SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, 1.6f, 0.5f);
        final int total = 70;
        for (int k = 0; k < total; k++) {
            final int t = k;
            GambitSpells.later(k, () -> {
                double sp = t < 10 ? 0.12 : 0.5;
                Vec3 next = c[0].add(dir.scale(sp));
                Vec3 g = GambitSpells.ground(lv, next);
                if (next.y - radius < g.y) {
                    next = new Vec3(next.x, g.y + radius, next.z);
                }
                c[0] = next;
                double rr = radius * Math.min(1.0, (t + 2) / 8.0);
                GambitSpells.fx(lv, c[0], GambitFxPacket.TIDE_ORB, c[0], Vec3.ZERO, (float) rr, 0, 1, orbId);
                if (t % 6 == 0) {
                    sound(lv, c[0], SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, 1.2f, 0.6f);
                }
                for (LivingEntity e : GambitSpells.enemies(lv, p, c[0], rr + 1.5)) {
                    Vec3 to = c[0].subtract(e.position().add(0, e.getBbHeight() / 2, 0));
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.4).add(to.scale(0.09)).add(dir.scale(0.05)));
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                    if (t % 10 == 5) {
                        GambitSpells.hurt(p, e, 3.5f);
                        e.setAirSupply(Math.max(-20, e.getAirSupply() - 80));
                    }
                    WaterSpells.soak(p, e, 100);
                }
            });
        }
        GambitSpells.later(total, () -> {
            Vec3 b = c[0];
            sound(lv, b, SoundEvents.GENERIC_EXPLODE, 1.6f, 0.7f);
            sound(lv, b, SoundEvents.GENERIC_SPLASH, 2.0f, 0.5f);
            GambitSpells.fx(lv, b, GambitFxPacket.TIDE_ORB, b, Vec3.ZERO, (float) radius, 0, -1, orbId);
            lv.sendParticles(ParticleTypes.SPLASH, b.x, b.y, b.z, 120, 3, 3, 3, 0.6);
            for (LivingEntity e : GambitSpells.enemies(lv, p, b, 8)) {
                GambitSpells.hurt(p, e, 16f);
                Vec3 kb = e.position().subtract(b).normalize();
                e.push(kb.x * 1.6, 0.8, kb.z * 1.6);
                e.hurtMarked = true;
            }
        });
        return def.cooldown;
    }

    // ------------------------------------------------------------------ 3. Corona de Gotas
    private static int corona(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel lv = lv(p);
        sound(lv, p.position(), SoundEvents.BEACON_ACTIVATE, 1.2f, 1.9f);
        final int total = 200;
        GambitSpells.fx(lv, p.position(), GambitFxPacket.TIDE_CROWN, p.position(), Vec3.ZERO, 0, 0, total, p.getId());
        for (int k = 0; k < total; k++) {
            final int t = k;
            GambitSpells.later(k, () -> {
                if (!p.isAlive() || p.level() != lv) {
                    return;
                }
                Vec3 c = p.position().add(0, 2.35, 0);
                double spin = t * 0.17;
                if (t % 9 == 4) {
                    LivingEntity best = null;
                    double bd = 20 * 20;
                    for (LivingEntity e : GambitSpells.enemies(lv, p, p.position(), 20)) {
                        double d = e.distanceToSqr(p);
                        if (d < bd && p.hasLineOfSight(e)) {
                            bd = d;
                            best = e;
                        }
                    }
                    if (best != null) {
                        double a = spin + (t / 9 % 8) * Math.PI / 4;
                        Vec3 from = new Vec3(c.x + Math.cos(a) * 1.5, c.y, c.z + Math.sin(a) * 1.5);
                        Vec3 to = best.position().add(0, best.getBbHeight() * 0.55, 0);
                        Vec3 bolt = to.subtract(from);
                        GambitSpells.fx(lv, from, GambitFxPacket.WATER_LANCE, from, bolt, 0.42f, 0, (int) Math.ceil(bolt.length() / 2.6) + 1, 0);
                        final LivingEntity hit = best;
                        GambitSpells.later((int) Math.ceil(bolt.length() / 2.6), () -> {
                            if (hit.isAlive()) {
                                GambitSpells.hurt(p, hit, 5.5f);
                                WaterSpells.soak(p, hit, WaterSpells.SOAK_TICKS);
                                lv.sendParticles(ParticleTypes.SPLASH, hit.getX(), hit.getY() + hit.getBbHeight() * 0.55, hit.getZ(), 14, 0.3, 0.3, 0.3, 0.15);
                                sound(lv, hit.position(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1.0f, 1.4f);
                            }
                        });
                    }
                }
                if (t % 40 == 20) {
                    for (ServerPlayer a : GambitSpells.allies(lv, p, p.position(), 8)) {
                        a.heal(1.5f);
                    }
                }
            });
        }
        return def.cooldown;
    }

    // ------------------------------------------------------------------ 4. Maremoto
    private static int maremoto(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel lv = lv(p);
        Vec3 dir = new Vec3(p.getLookAngle().x, 0, p.getLookAngle().z).normalize();
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        Vec3 start = p.position().add(dir.scale(2));
        sound(lv, p.position(), SoundEvents.ELDER_GUARDIAN_CURSE, 1.4f, 0.5f);
        sound(lv, p.position(), SoundEvents.GENERIC_SPLASH, 2.0f, 0.4f);
        final Set<UUID> done = new HashSet<>();
        GambitSpells.fx(lv, start, GambitFxPacket.WATER_WAVE, GambitSpells.ground(lv, start), dir, 9.6f, 1.3f, 34, 50);
        for (int i = 0; i < 34; i++) {
            final int k = i;
            GambitSpells.later(i, () -> {
                Vec3 c = start.add(dir.scale(k * 1.3));
                Vec3 g = GambitSpells.ground(lv, c);
                for (LivingEntity e : GambitSpells.enemies(lv, p, g.add(0, 1, 0), 11)) {
                    Vec3 rel = e.position().subtract(g);
                    if (Math.abs(rel.dot(side)) <= 9.6 && Math.abs(rel.dot(dir)) <= 2.2 && done.add(e.getUUID())) {
                        GambitSpells.hurt(p, e, 18f);
                        WaterSpells.soak(p, e, WaterSpells.SOAK_TICKS * 2);
                        e.push(dir.x * 2.0, 0.9, dir.z * 2.0);
                        e.hurtMarked = true;
                    }
                }
                if (k % 3 == 0) {
                    sound(lv, g, SoundEvents.WATER_AMBIENT, 1.0f, 0.5f);
                }
            });
        }
        return def.cooldown;
    }

    // ------------------------------------------------------------------ 5. Escamas de Cristal
    private static int escamas(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel lv = lv(p);
        p.addEffect(new MobEffectInstance(ModEffects.ESCAMAS.get(), 400, 0, true, false, true));
        WaterSpells.soak(p, p, 400);
        sound(lv, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f, 1.2f);
        sound(lv, p.position(), SoundEvents.GLASS_PLACE, 1.6f, 0.6f);
        GambitSpells.fx(lv, p.position(), GambitFxPacket.TIDE_SCALES, p.position(), Vec3.ZERO, 0, 0, 400, p.getId());
        lv.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 30, 0.6, 0.9, 0.6, 0.1);
        return def.cooldown;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !p.hasEffect(ModEffects.ESCAMAS.get())) {
            return;
        }
        float original = event.getAmount();
        event.setAmount(original * 0.5f);
        ServerLevel lv = p.serverLevel();
        lv.sendParticles(FOAM, p.getX(), p.getY() + 1.1, p.getZ(), 12, 0.4, 0.6, 0.4, 0);
        lv.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.1, p.getZ(), 3, 0.3, 0.5, 0.3, 0.05);
        if (event.getSource().getDirectEntity() instanceof LivingEntity attacker && attacker != p
                && event.getSource().getEntity() == attacker) {
            GambitSpells.hurt(p, attacker, Math.max(1f, original * 0.3f));
        }
    }

    @SubscribeEvent
    public static void onProjectile(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof ServerPlayer p)
                || !p.hasEffect(ModEffects.ESCAMAS.get())) {
            return;
        }
        Projectile pr = event.getProjectile();
        if (pr.getOwner() == p) {
            return;
        }
        event.setCanceled(true);
        pr.setOwner(p);
        pr.setDeltaMovement(pr.getDeltaMovement().scale(-1.1));
        pr.hurtMarked = true;
        p.serverLevel().sendParticles(ParticleTypes.END_ROD, pr.getX(), pr.getY(), pr.getZ(), 8, 0.2, 0.2, 0.2, 0.1);
        sound(p.serverLevel(), p.position(), SoundEvents.GLASS_BREAK, 0.8f, 1.6f);
    }

    // ------------------------------------------------------------------ 6. Alas de Marea (vuelo propio)
    private static int alas(ServerPlayer p, PlayerMagic m, SpellDef def) {
        if (FLYING.contains(p.getUUID())) {
            stopWings(p, "\u00A7bLas alas se disuelven en gotas");
            return -1;
        }
        FLYING.add(p.getUUID());
        p.getAbilities().mayfly = true;
        p.getAbilities().flying = true;
        p.getAbilities().setFlyingSpeed(0.085f);
        p.onUpdateAbilities();
        p.addEffect(new MobEffectInstance(ModEffects.ALAS.get(), 60, 0, true, false, true));
        ServerLevel lv = lv(p);
        sound(lv, p.position(), SoundEvents.ELYTRA_FLYING, 1.0f, 0.6f);
        sound(lv, p.position(), SoundEvents.GENERIC_SPLASH, 1.6f, 0.7f);
        lv.sendParticles(ParticleTypes.SPLASH, p.getX(), p.getY() + 1, p.getZ(), 80, 0.6, 0.9, 0.6, 0.4);
        lv.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.4, p.getZ(), 40, 0.8, 0.6, 0.8, 0.15);
        p.setDeltaMovement(p.getDeltaMovement().add(0, 0.6, 0));
        p.hurtMarked = true;
        MagicUtil.msg(p, "\u00A7b\u00A1Alas de Marea! Mant\u00E9n Espacio para subir y Shift para bajar");
        return def.cooldown;
    }

    private static void stopWings(ServerPlayer p, String msg) {
        FLYING.remove(p.getUUID());
        p.removeEffect(ModEffects.ALAS.get());
        if (!p.isCreative() && !p.isSpectator()) {
            p.getAbilities().mayfly = false;
            p.getAbilities().flying = false;
        }
        p.getAbilities().setFlyingSpeed(0.05f);
        p.onUpdateAbilities();
        if (msg != null) {
            MagicUtil.msg(p, msg);
        }
    }

    public static boolean isFlying(ServerPlayer p) {
        return FLYING.contains(p.getUUID());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) {
            return;
        }
        if (!FLYING.contains(p.getUUID())) {
            return;
        }
        PlayerMagic m = com.jetvalley.magiaclover.magic.MagicCapability.of(p);
        if (!p.isAlive() || p.isSpectator() || m.bookType() != BookType.MAREA) {
            stopWings(p, null);
            return;
        }
        m.mana -= WING_DRAIN;
        if (m.mana <= 0) {
            m.mana = 0;
            MagicManager.sync(p);
            stopWings(p, "\u00A7bSin man\u00E1: las alas se deshacen");
            return;
        }
        if (p.tickCount % 10 == 0) {
            MagicManager.sync(p);
        }
        if (p.tickCount % 20 == 0) {
            p.addEffect(new MobEffectInstance(ModEffects.ALAS.get(), 60, 0, true, false, true));
        }
        p.getAbilities().mayfly = true;
        p.fallDistance = 0;
        ServerLevel lv = p.serverLevel();
        double speed = p.getDeltaMovement().horizontalDistance();
        if (p.getAbilities().flying && p.tickCount % 2 == 0) {
            lv.sendParticles(ParticleTypes.SPLASH, p.getX(), p.getY() + 1.0, p.getZ(), 2 + (int) (speed * 6), 0.5, 0.4, 0.5, 0.05);
            lv.sendParticles(FOAM, p.getX(), p.getY() + 1.0, p.getZ(), 1, 0.6, 0.5, 0.6, 0);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && FLYING.contains(p.getUUID())) {
            stopWings(p, null);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            if (FLYING.remove(p.getUUID())) {
                stopWings(p, null);
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && !FLYING.contains(p.getUUID()) && !p.isCreative() && !p.isSpectator()) {
            // por si se guardó con alas activas (caída de servidor)
            if (p.getAbilities().mayfly && p.getAbilities().getFlyingSpeed() > 0.06f) {
                p.getAbilities().mayfly = false;
                p.getAbilities().flying = false;
                p.getAbilities().setFlyingSpeed(0.05f);
                p.onUpdateAbilities();
            }
        }
    }

    // ------------------------------------------------------------------ Ultimate: Hidra del Diluvio Primordial
    private static int diluvio(ServerPlayer p, PlayerMagic m, SpellDef def) {
        HydraUltimate.start(p);
        return def.cooldown;
    }

    private TideSpells() {
    }
}
