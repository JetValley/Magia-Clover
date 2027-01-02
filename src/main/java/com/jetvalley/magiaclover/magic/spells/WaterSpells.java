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
    private static final double LANCE_SPEED = 2.6;

    private static int lanza(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel lv = lv(p);
        Vec3 dir = p.getLookAngle();
        Vec3 eye = p.getEyePosition();
        Vec3 from = eye.add(dir.scale(0.6)).add(0, -0.25, 0);
        Vec3 far = eye.add(dir.scale(40));
        var blk = lv.clip(new net.minecraft.world.level.ClipContext(eye, far, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        Vec3 to = blk.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? far : blk.getLocation();
        Vec3 d = to.subtract(from);
        if (d.lengthSqr() < 0.25) {
            to = from.add(dir.scale(0.5));
            d = to.subtract(from);
        }
        double len = d.length();
        final Vec3 fFrom = from;
        final Vec3 fTo = to;
        GambitSpells.fx(lv, from, com.jetvalley.magiaclover.network.GambitFxPacket.WATER_LANCE, from, d, 0, 0, (int) Math.ceil(len / LANCE_SPEED) + 1, 0);
        lv.playSound(null, p.blockPosition(), SoundEvents.TRIDENT_THROW, net.minecraft.sounds.SoundSource.PLAYERS, 1.2f, 0.7f);
        lv.playSound(null, p.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.5f);
        // colisión contra el hitbox completo (un Warden se golpea igual en la cabeza que en los pies, de cerca o de lejos)
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(from, to).inflate(4.0);
        for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, box)) {
            if (e instanceof com.jetvalley.magiaclover.entity.CardSoldierEntity || !MagicUtil.canHurt(e, p)) {
                continue;
            }
            net.minecraft.world.phys.AABB bb = e.getBoundingBox().inflate(0.55);
            var c = bb.clip(fFrom, fTo);
            if (c.isEmpty() && !bb.contains(fFrom)) {
                continue;
            }
            double dist = c.map(v -> v.distanceTo(fFrom)).orElse(0.0);
            final Vec3 dd = dir;
            GambitSpells.later((int) (dist / LANCE_SPEED), () -> {
                if (!e.isAlive()) {
                    return;
                }
                GambitSpells.hurt(p, e, 9f);
                soak(p, e, SOAK_TICKS);
                e.push(dd.x * 0.4, 0.15, dd.z * 0.4);
                e.hurtMarked = true;
                lv.sendParticles(ParticleTypes.SPLASH, e.getX(), e.getY() + e.getBbHeight() * 0.6, e.getZ(), 20, 0.3, 0.4, 0.3, 0.2);
            });
        }
        return def.cooldown;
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
        float r = (float) Math.min(4.5, Math.max(1.3, target.getBbHeight() * 0.55 + 0.25));
        GambitSpells.fx(lv, target.position(), com.jetvalley.magiaclover.network.GambitFxPacket.WATER_SPHERE,
                target.position().add(0, target.getBbHeight() / 2, 0), Vec3.ZERO, r, 0, 64, target.getId());
        for (int i = 0; i < 60; i++) {
            final int k = i;
            GambitSpells.later(i, () -> {
                if (!target.isAlive()) {
                    return;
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
        GambitSpells.fx(lv, start, com.jetvalley.magiaclover.network.GambitFxPacket.WATER_WAVE, GambitSpells.ground(lv, start), dir, 5.5f, 0.9f, 20, 0);
        final java.util.Set<UUID> done = new java.util.HashSet<>();
        for (int i = 0; i < 20; i++) {
            final int k = i;
            GambitSpells.later(i, () -> {
                Vec3 c = start.add(dir.scale(k * 0.9));
                Vec3 g = GambitSpells.ground(lv, c);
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
        lv.playSound(null, p.blockPosition(), SoundEvents.GENERIC_SPLASH, net.minecraft.sounds.SoundSource.PLAYERS, 1.2f, 0.7f);
        GambitSpells.fx(lv, c, com.jetvalley.magiaclover.network.GambitFxPacket.WATER_DOME, c, Vec3.ZERO, 5f, 0, 100, 0);
        for (int i = 0; i < 100; i += 20) {
            GambitSpells.later(i + 10, () -> {
                for (ServerPlayer a : GambitSpells.allies(lv, p, c, 5.5)) {
                    a.heal(3.0f);
                    a.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 1, true, false, true));
                    a.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 60, 1, true, false, true));
                    soak(p, a, 60);
                    lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, a.getX(), a.getY() + 1, a.getZ(), 6, 0.4, 0.5, 0.4, 0);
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
        lv.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_SPLASH, net.minecraft.sounds.SoundSource.PLAYERS, 1.6f, 0.5f);
        GambitSpells.fx(lv, c, com.jetvalley.magiaclover.network.GambitFxPacket.WATER_WHIRL, c, Vec3.ZERO, 1.0f, 6f, 90, 0);
        for (int i = 0; i < 90; i++) {
            final int k = i;
            GambitSpells.later(i, () -> {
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
            GambitSpells.fx(lv, c, com.jetvalley.magiaclover.network.GambitFxPacket.WATER_SPLASH, c, Vec3.ZERO, 3.2f, 0, 16, 0);
            lv.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_SPLASH, net.minecraft.sounds.SoundSource.PLAYERS, 2.0f, 0.6f);
            for (LivingEntity e : GambitSpells.enemies(lv, p, c, 6)) {
                GambitSpells.hurt(p, e, 8f);
                e.push(0, 0.9, 0);
                e.hurtMarked = true;
            }
        });
        return def.cooldown;
    }

    // ------------------------------------------------------------------ 6. Espejismo Líquido (clon de agua)
    private static final Map<UUID, com.jetvalley.magiaclover.entity.WaterCloneEntity> CLONES = new HashMap<>();

    private static int espejismo(ServerPlayer p, PlayerMagic m, SpellDef def) {
        ServerLevel lv = lv(p);
        var old = CLONES.remove(p.getUUID());
        if (old != null) {
            old.startMelt();
        }
        var cl = com.jetvalley.magiaclover.registry.ModEntities.WATER_CLONE.get().create(lv);
        if (cl == null) {
            return -1;
        }
        cl.setOwner(p.getUUID());
        cl.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
        cl.yBodyRot = p.yBodyRot;
        cl.yBodyRotO = p.yBodyRot;
        cl.yHeadRot = p.getYHeadRot();
        cl.yHeadRotO = p.getYHeadRot();
        lv.addFreshEntity(cl);
        CLONES.put(p.getUUID(), cl);
        Vec3 at = p.position();
        GambitSpells.fx(lv, at, com.jetvalley.magiaclover.network.GambitFxPacket.WATER_SPLASH, at, Vec3.ZERO, 1.2f, 0, 16, 1);
        lv.playSound(null, p.blockPosition(), SoundEvents.PLAYER_SPLASH, net.minecraft.sounds.SoundSource.PLAYERS, 1.2f, 1.3f);
        // un impulso de corriente para que te alejes del clon
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 2, true, false, true));
        p.clearFire();
        soak(p, p, 100);
        MagicUtil.msg(p, "\u00A7bClon de agua: si te golpean, te disuelves y apareces en \u00E9l");
        return def.cooldown;
    }

    /** Si te golpean teniendo un clon en pie: no recibes el golpe, te disuelves en agua y apareces donde lo dejaste. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.level().isClientSide) {
            return;
        }
        var cl = CLONES.get(p.getUUID());
        if (cl == null) {
            return;
        }
        var src = event.getSource();
        if (src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || (src.getEntity() == null && src.getDirectEntity() == null)) {
            return;
        }
        if (!cl.isAlive() || cl.melt() >= 0 || cl.level() != p.level()) {
            CLONES.remove(p.getUUID());
            return;
        }
        event.setCanceled(true);
        swap(p, cl);
    }

    private static void swap(ServerPlayer p, com.jetvalley.magiaclover.entity.WaterCloneEntity cl) {
        ServerLevel lv = p.serverLevel();
        CLONES.remove(p.getUUID());
        Vec3 old = p.position();
        Vec3 dest = cl.position();
        // tu figura se deshace en agua donde estabas
        var ghost = com.jetvalley.magiaclover.registry.ModEntities.WATER_CLONE.get().create(lv);
        if (ghost != null) {
            ghost.setOwner(p.getUUID());
            ghost.moveTo(old.x, old.y, old.z, p.getYRot(), 0);
            ghost.yBodyRot = p.yBodyRot;
            ghost.yBodyRotO = p.yBodyRot;
            ghost.yHeadRot = p.getYHeadRot();
            ghost.yHeadRotO = p.getYHeadRot();
            ghost.startMelt();
            lv.addFreshEntity(ghost);
        }
        GambitSpells.fx(lv, old, com.jetvalley.magiaclover.network.GambitFxPacket.WATER_SPLASH, old, Vec3.ZERO, 1.5f, 0, 14, 0);
        // el clon se deshace y tú te vuelves a formar ahí
        cl.startMelt();
        GambitSpells.fx(lv, dest, com.jetvalley.magiaclover.network.GambitFxPacket.WATER_SPLASH, dest, Vec3.ZERO, 1.3f, 0, 16, 1);
        p.teleportTo(lv, dest.x, dest.y, dest.z, p.getYRot(), p.getXRot());
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
        p.fallDistance = 0;
        p.invulnerableTime = 20;
        GodspeedSpells.protect(p, 14);
        p.clearFire();
        p.heal(2.0f);
        soak(p, p, 100);
        lv.playSound(null, old.x, old.y, old.z, SoundEvents.GENERIC_SPLASH, net.minecraft.sounds.SoundSource.PLAYERS, 1.4f, 1.1f);
        lv.playSound(null, dest.x, dest.y, dest.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, net.minecraft.sounds.SoundSource.PLAYERS, 1.4f, 1.0f);
        MagicUtil.msg(p, "\u00A7b\u00A1Te disuelves en agua!");
    }

    @SubscribeEvent
    public static void onCloneCleanup(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || CLONES.isEmpty() || event.getServer().getTickCount() % 20 != 0) {
            return;
        }
        CLONES.values().removeIf(c -> !c.isAlive() || c.melt() >= 0);
    }

    // ------------------------------------------------------------------ Secreto: Respiración del Abismo
    private static int abismo(ServerPlayer p, PlayerMagic m, SpellDef def) {
        p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 1200, 0, true, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 1200, 1, true, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 1200, 0, true, false, true));
        soak(p, p, 1200);
        ServerLevel lv = lv(p);
        lv.sendParticles(ParticleTypes.BUBBLE, p.getX(), p.getY() + 1, p.getZ(), 60, 0.6, 0.9, 0.6, 0.2);
        GambitSpells.fx(lv, p.position(), com.jetvalley.magiaclover.network.GambitFxPacket.WATER_AURA, p.position(), Vec3.ZERO, 0, 0, 60, p.getId());
        lv.playSound(null, p.blockPosition(), SoundEvents.CONDUIT_ACTIVATE, net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.0f);
        return def.cooldown;
    }

    // ------------------------------------------------------------------ Ultimate: Dragón de Tormenta Marina
    private static int dragon(ServerPlayer p, PlayerMagic m, SpellDef def) {
        StormDragon.start(p);
        return def.cooldown;
    }

    private WaterSpells() {
    }
}
