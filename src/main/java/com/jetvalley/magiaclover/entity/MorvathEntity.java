package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.registry.ModEntities;
import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Morvath, el Cuervo de la Medianoche: cuervo colosal. Ráfagas de alas, lluvia de plumas, picadas y noche eterna. */
public class MorvathEntity extends ColossusEntity {
    private Vec3 diveFrom = Vec3.ZERO;
    private Vec3 diveTo = Vec3.ZERO;
    private int volleys;

    public MorvathEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.deathTicks = 120;
    }

    public static AttributeSupplier.Builder attributes() {
        return baseAttributes(1600, 0.26, 22);
    }

    @Override
    protected String modelId() {
        return "morvath";
    }

    @Override
    protected String[] triggerAnims() {
        return new String[]{"peck", "gust", "feathers", "dive", "summon", "awaken"};
    }

    @Override
    protected double hpBase() {
        return 1600;
    }

    @Override
    protected double hpPerExtra() {
        return 600;
    }

    @Override
    protected int phaseFor(float r) {
        return r > 0.66f ? 1 : r > 0.33f ? 2 : 3;
    }

    @Override
    protected double chaseSpeed() {
        return phase() == 3 ? 1.35 : 1.05;
    }

    @Override
    protected double meleeRange() {
        return 11;
    }

    @Override
    public String bossTitle() {
        return "MORVATH, EL CUERVO DE MEDIANOCHE";
    }

    @Override
    public int bossTheme() {
        return 2;
    }

    @Override
    public String bossSubtitle() {
        return switch (phase()) {
            case 1 -> "Heraldo de la Noche Larga";
            case 2 -> "La bandada responde";
            default -> "Noche Eterna";
        };
    }

    @Override
    protected String awakenMessage() {
        return "Morvath despierta: «Mil alas cubrirán el sol. Esta noche no termina.»";
    }

    @Override
    protected String defeatedMessage() {
        return "☾ Morvath cae y su bandada se dispersa.";
    }

    @Override
    protected void giveRelics(ServerPlayer p) {
        giveItem(p, new ItemStack(ModItems.MIDNIGHT_FEATHER.get(), 3 + random.nextInt(3)));
        if (!p.getInventory().contains(new ItemStack(ModItems.MORVATH_PLUME.get()))) {
            giveItem(p, new ItemStack(ModItems.MORVATH_PLUME.get()));
        }
    }

    @Override
    protected ParticleOptions waveParticle() {
        return ParticleTypes.SMOKE;
    }

    @Override
    protected ParticleOptions deathParticle() {
        return ParticleTypes.SOUL_FIRE_FLAME;
    }

    @Override
    protected void clientTick() {
        if (!isDormant() && tickCount % 2 == 0) {
            level().addParticle(ParticleTypes.SMOKE, getX() + (random.nextDouble() - 0.5) * 12, getY() + 3 + random.nextDouble() * 9,
                    getZ() + (random.nextDouble() - 0.5) * 12, 0, -0.03, 0);
            if (tickCount % 6 == 0) {
                level().addParticle(ParticleTypes.PORTAL, getX() + (random.nextDouble() - 0.5) * 10, getY() + 4 + random.nextDouble() * 8, getZ() + (random.nextDouble() - 0.5) * 10, 0, 0.1, 0);
            }
        }
    }

    @Override
    protected void awakenEffects(ServerLevel sl, int remaining) {
        super.awakenEffects(sl, remaining);
        if (remaining == 40) {
            playAt(sl, position(), com.jetvalley.magiaclover.registry.ModSounds.CROW_CAW.get(), 14.0f, 0.3f);
            playAt(sl, position(), SoundEvents.ENDER_DRAGON_GROWL, 6.0f, 0.5f);
            shockwave(position(), 22, 6, 1.6f);
            for (Player p : players(sl, 40)) {
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
            }
        }
        if (remaining % 4 == 0) {
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 5, getZ(), 12, 5, 4, 5, 0.04);
        }
    }

    @Override
    protected void chooseAttack(ServerLevel sl, LivingEntity t) {
        double d = distanceTo(t);
        int ph = phase();
        int roll = random.nextInt(100);
        int minions = sl.getEntitiesOfClass(DungeonMobEntity.class, getBoundingBox().inflate(70, 30, 70), DungeonMobEntity::isMinion).size();
        if (ph >= 3 && roll < 20) {
            start("nightfall", "summon");
        } else if (minions < 4 && ph >= 2 && roll < 26) {
            start("summon", "summon");
        } else if (d < 11 && roll < 60) {
            start("peck", "peck");
        } else if (d < 16 && roll < 78) {
            start("gust", "gust");
        } else if (roll < 56) {
            start("feathers", "feathers");
        } else {
            startDive(t);
        }
    }

    private void startDive(LivingEntity t) {
        start("dive", "dive");
        diveFrom = position();
        diveTo = new Vec3(t.getX(), t.getY(), t.getZ());
        if (arenaCenter != null) {
            Vec3 off = diveTo.subtract(arenaCenter.getX() + 0.5, 0, arenaCenter.getZ() + 0.5);
            double dist = Math.hypot(off.x, off.z);
            if (dist > arenaR - 10) {
                Vec3 n = off.scale((arenaR - 10) / dist);
                diveTo = new Vec3(arenaCenter.getX() + 0.5 + n.x, diveTo.y, arenaCenter.getZ() + 0.5 + n.z);
            }
        }
        queueBlast(diveTo.x, diveTo.y, diveTo.z, 36, 8.5, 20, Style.FEATHER, false);
    }

    private boolean clearLine(ServerLevel sl, Vec3 from, Vec3 to) {
        return sl.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    @Override
    protected void progressAttack(ServerLevel sl, LivingEntity t) {
        switch (attack) {
            case "peck" -> {
                if (attackTick < 16) {
                    faceTarget(t, 9f);
                }
                if (attackTick == 17) {
                    Vec3 dir = Vec3.directionFromRotation(0, getYRot());
                    Vec3 c = position().add(dir.scale(9)).add(0, 0, 0);
                    playAt(sl, c, SoundEvents.ANVIL_LAND, 5.0f, 0.5f);
                    playAt(sl, c, com.jetvalley.magiaclover.registry.ModSounds.CROW_CAW.get(), 6.0f, 0.4f);
                    sl.sendParticles(ParticleTypes.EXPLOSION, c.x, getY() + 0.5, c.z, 3, 1.5, 0.2, 1.5, 0);
                    smash(sl, c, 6, 0.4);
                    shockwave(new Vec3(c.x, getY(), c.z), 11, 8, 1.2f);
                    for (Player p : players(sl, 20)) {
                        if (p.distanceToSqr(c.x, c.y, c.z) < 6 * 6) {
                            p.hurt(damageSources().mobAttack(this), dmg(16));
                        }
                    }
                }
                if (attackTick >= 38) {
                    end(phaseCooldown(52));
                }
            }
            case "gust" -> {
                if (attackTick < 16) {
                    faceTarget(t, 9f);
                }
                if (attackTick == 14 || attackTick == 26 || attackTick == 34) {
                    Vec3 dir = Vec3.directionFromRotation(0, getYRot());
                    playAt(sl, position(), SoundEvents.ELYTRA_FLYING, 8.0f, 0.4f);
                    playAt(sl, position(), SoundEvents.PHANTOM_FLAP, 8.0f, 0.4f);
                    for (int i = -10; i <= 10; i++) {
                        Vec3 d2 = dir.yRot((float) -Math.toRadians(i * 7));
                        for (double s = 4; s < 34; s += 2.0) {
                            sl.sendParticles(ParticleTypes.CLOUD, getX() + d2.x * s, getY() + 2 + (s * 0.05), getZ() + d2.z * s, 1, 0.3, 0.4, 0.3, 0.06);
                            if (((int) s) % 4 == 0) {
                                sl.sendParticles(ParticleTypes.SOUL, getX() + d2.x * s, getY() + 2.5, getZ() + d2.z * s, 1, 0.3, 0.3, 0.3, 0.02);
                            }
                        }
                    }
                    Vec3 eye = position().add(0, 6, 0);
                    for (Player p : players(sl, 40)) {
                        Vec3 rel = p.position().subtract(position());
                        double dist = Math.hypot(rel.x, rel.z);
                        if (dist < 36 && dist > 1) {
                            double ang = Math.acos(Math.max(-1, Math.min(1, (rel.x * dir.x + rel.z * dir.z) / dist)));
                            if (ang < Math.toRadians(80) && clearLine(sl, eye, p.getEyePosition())) {
                                p.hurt(damageSources().mobAttack(this), dmg(7));
                                Vec3 kn = new Vec3(rel.x, 0, rel.z).normalize().scale(1.9 * (1.0 - dist / 50)).add(0, 0.35, 0);
                                p.setDeltaMovement(p.getDeltaMovement().add(kn));
                                p.hurtMarked = true;
                            }
                        }
                    }
                    if (attackTick == 34) {
                        smash(sl, position().add(dir.scale(16)), 9, 0.12);
                    }
                }
                if (attackTick >= 52) {
                    end(phaseCooldown(55));
                }
            }
            case "feathers" -> {
                if (attackTick < 40) {
                    faceTarget(t, 8f);
                }
                if (attackTick >= 18 && attackTick <= 44 && attackTick % 9 == 0) {
                    playAt(sl, position(), SoundEvents.ARROW_SHOOT, 6.0f, 0.5f);
                    Vec3 from = position().add(0, 7.5, 0).add(Vec3.directionFromRotation(0, getYRot()).scale(3));
                    int n = 8 + 2 * phase();
                    for (int i = 0; i < n; i++) {
                        Vec3 to = t.getEyePosition().add((random.nextDouble() - 0.5) * 14, (random.nextDouble() - 0.5) * 3, (random.nextDouble() - 0.5) * 14);
                        Arrow a = new Arrow(sl, this);
                        a.setPos(from.x + (random.nextDouble() - 0.5) * 8, from.y + (random.nextDouble() - 0.5) * 2, from.z + (random.nextDouble() - 0.5) * 8);
                        Vec3 v = to.subtract(a.position());
                        a.shoot(v.x, v.y, v.z, 2.2f, 0.4f);
                        a.setBaseDamage(3.2);
                        a.setCritArrow(true);
                        a.pickup = AbstractArrow.Pickup.DISALLOWED;
                        a.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
                        a.setNoGravity(false);
                        sl.addFreshEntity(a);
                    }
                }
                if (attackTick >= 56) {
                    end(phaseCooldown(60));
                }
            }
            case "dive" -> {
                // 0-14 agachado, 14-36 vuelo en arco, 36 impacto
                if (attackTick < 14) {
                    faceTarget(t, 10f);
                    diveTo = new Vec3(diveTo.x, diveTo.y, diveTo.z);
                } else if (attackTick <= 36) {
                    double k = (attackTick - 14) / 22.0;
                    double ease = k * k * (3 - 2 * k);
                    double x = Mth_lerp(ease, diveFrom.x, diveTo.x);
                    double z = Mth_lerp(ease, diveFrom.z, diveTo.z);
                    double y = Mth_lerp(ease, diveFrom.y, diveTo.y) + Math.sin(k * Math.PI) * 20;
                    setDeltaMovement(Vec3.ZERO);
                    moveTo(x, y, z, getYRot(), 0);
                    setNoGravity(true);
                    if (attackTick == 15) {
                        playAt(sl, position(), com.jetvalley.magiaclover.registry.ModSounds.CROW_CAW.get(), 12.0f, 0.3f);
                        sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), 40, 4, 0.5, 4, 0.1);
                    }
                    if (attackTick % 2 == 0) {
                        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 4, getZ(), 6, 3, 3, 3, 0.02);
                    }
                    double fx = diveTo.x - getX(), fz = diveTo.z - getZ();
                    setYRot((float) (Math.atan2(fz, fx) * 180 / Math.PI) - 90);
                }
                if (attackTick == 37) {
                    setNoGravity(false);
                    moveTo(diveTo.x, diveTo.y, diveTo.z, getYRot(), 0);
                    playAt(sl, position(), SoundEvents.GENERIC_EXPLODE, 8.0f, 0.4f);
                    playAt(sl, position(), SoundEvents.WITHER_BREAK_BLOCK, 8.0f, 0.5f);
                    sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1, getZ(), 2, 3, 0.3, 3, 0);
                    smash(sl, position(), 11, 0.55);
                    shockwave(new Vec3(getX(), getY(), getZ()), 24, 12, 2.0f);
                }
                if (attackTick >= 58) {
                    setNoGravity(false);
                    end(phaseCooldown(66));
                }
            }
            case "summon" -> {
                if (attackTick == 24) {
                    playAt(sl, position(), com.jetvalley.magiaclover.registry.ModSounds.CROW_CAW.get(), 14.0f, 0.4f);
                    playAt(sl, position(), SoundEvents.EVOKER_PREPARE_SUMMON, 5.0f, 0.5f);
                    int n = 4 + playerCount(sl);
                    for (int i = 0; i < n; i++) {
                        double a = i * Math.PI * 2 / n;
                        spawn(sl, ModEntities.CUERVO.get(), getX() + Math.cos(a) * 7, getY() + 6 + random.nextInt(4), getZ() + Math.sin(a) * 7, t);
                    }
                    if (phase() >= 3) {
                        for (int i = 0; i < 2; i++) {
                            spawn(sl, ModEntities.CULTISTA.get(), getX() + (random.nextDouble() - 0.5) * 18, getY() + 1, getZ() + (random.nextDouble() - 0.5) * 18, t);
                        }
                    }
                }
                if (attackTick >= 52) {
                    end(phaseCooldown(70));
                }
            }
            case "nightfall" -> {
                if (attackTick == 18) {
                    playAt(sl, position(), SoundEvents.WARDEN_SONIC_BOOM, 8.0f, 0.3f);
                    playAt(sl, position(), com.jetvalley.magiaclover.registry.ModSounds.CROW_OMEN.get(), 10.0f, 0.4f);
                    for (Player p : players(sl, 70)) {
                        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 220, 0));
                    }
                    addZone(getX(), getY(), getZ(), 9, 160, false);
                }
                if (attackTick >= 26 && attackTick < 130 && attackTick % 4 == 0) {
                    for (Player p : players(sl, 60)) {
                        if (random.nextInt(3) == 0) {
                            queueBlast(p.getX() + (random.nextDouble() - 0.5) * 6, p.getY(), p.getZ() + (random.nextDouble() - 0.5) * 6, 26, 2.8, 11, Style.FEATHER, false);
                        }
                    }
                    if (arenaCenter != null) {
                        queueBlast(arenaCenter.getX() + (random.nextDouble() - 0.5) * arenaR * 1.2, floorY + 1, arenaCenter.getZ() + (random.nextDouble() - 0.5) * arenaR * 1.2, 28, 3.5, 11, Style.DARK, false);
                    }
                }
                if (attackTick >= 150) {
                    end(phaseCooldown(70));
                }
            }
            default -> end(40);
        }
    }

    private static double Mth_lerp(double k, double a, double b) {
        return a + (b - a) * k;
    }

    private void spawn(ServerLevel sl, EntityType<? extends DungeonMobEntity> type, double x, double y, double z, LivingEntity target) {
        DungeonMobEntity m = type.create(sl);
        if (m == null) {
            return;
        }
        m.moveTo(x, y, z, random.nextFloat() * 360, 0);
        m.setMinion(true);
        m.finalizeSpawn(sl, sl.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
        m.setTarget(target);
        sl.addFreshEntity(m);
        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.5, z, 18, 0.5, 0.7, 0.5, 0.05);
    }
}
