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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Kairós, el Corredor Eterno: jefe de la mazmorra Godspeed. Embestidas relámpago, ráfagas de golpes, lluvia de rayos,
 * un circuito a toda velocidad alrededor de la arena, aplastón y ondas de sobrecarga que se esquivan saltando.
 */
public class KairosEntity extends ColossusEntity {
    private Vec3 dashFrom = Vec3.ZERO;
    private Vec3 dashTo = Vec3.ZERO;
    private double circleAngle;
    private int circleDir = 1;
    private Vec3 slamTo = Vec3.ZERO;

    public KairosEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.deathTicks = 100;
    }

    public static AttributeSupplier.Builder attributes() {
        return baseAttributes(1500, 0.34, 20);
    }

    @Override
    protected String modelId() {
        return "kairos";
    }

    @Override
    protected String[] triggerAnims() {
        return new String[]{"dash", "flurry", "bolts", "circuit", "slam", "summon", "peck", "awaken"};
    }

    @Override
    protected double hpBase() {
        return 1500;
    }

    @Override
    protected double hpPerExtra() {
        return 550;
    }

    @Override
    protected int phaseFor(float r) {
        return r > 0.66f ? 1 : r > 0.33f ? 2 : 3;
    }

    @Override
    protected double chaseSpeed() {
        return phase() == 3 ? 1.7 : phase() == 2 ? 1.45 : 1.2;
    }

    @Override
    protected double meleeRange() {
        return 6;
    }

    @Override
    public String bossTitle() {
        return "KAIRÓS, EL CORREDOR ETERNO";
    }

    @Override
    public int bossTheme() {
        return 3;
    }

    @Override
    public String bossSubtitle() {
        return switch (phase()) {
            case 1 -> "Antes de que parpadees";
            case 2 -> "El tiempo se queda atrás";
            default -> "Más rápido que la luz";
        };
    }

    @Override
    protected String awakenMessage() {
        return "Kairós despierta: «¿Ya llegaste? Yo ya estuve aquí mil veces.»";
    }

    @Override
    protected String defeatedMessage() {
        return "⚡ Kairós se detiene por primera vez. El circuito se apaga.";
    }

    @Override
    protected void giveRelics(ServerPlayer p) {
        giveItem(p, new ItemStack(ModItems.LIGHTNING_ESSENCE.get(), 3 + random.nextInt(3)));
        if (!p.getInventory().contains(new ItemStack(ModItems.KAIROS_SPARK.get()))) {
            giveItem(p, new ItemStack(ModItems.KAIROS_SPARK.get()));
        }
    }

    @Override
    protected ParticleOptions waveParticle() {
        return ParticleTypes.ELECTRIC_SPARK;
    }

    @Override
    protected ParticleOptions deathParticle() {
        return ParticleTypes.ELECTRIC_SPARK;
    }

    @Override
    protected void clientTick() {
        if (!isDormant()) {
            for (int i = 0; i < 2; i++) {
                level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX() + (random.nextDouble() - 0.5) * 3, getY() + random.nextDouble() * 6.5,
                        getZ() + (random.nextDouble() - 0.5) * 3, 0, 0.02, 0);
            }
            if (tickCount % 3 == 0) {
                level().addParticle(ParticleTypes.END_ROD, getX() + (random.nextDouble() - 0.5) * 2, getY() + random.nextDouble() * 6, getZ() + (random.nextDouble() - 0.5) * 2, 0, 0.01, 0);
            }
        }
    }

    @Override
    protected void awakenEffects(ServerLevel sl, int remaining) {
        super.awakenEffects(sl, remaining);
        if (remaining == 40) {
            playAt(sl, position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 10.0f, 0.8f);
            playAt(sl, position(), SoundEvents.ENDER_DRAGON_GROWL, 4.0f, 1.6f);
            shockwave(position(), 20, 4, 1.4f);
        }
        if (remaining % 3 == 0) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 3, getZ(), 24, 2.5, 3, 2.5, 0.4);
        }
    }

    @Override
    protected void chooseAttack(ServerLevel sl, LivingEntity t) {
        double d = distanceTo(t);
        int ph = phase();
        int roll = random.nextInt(100);
        int minions = sl.getEntitiesOfClass(DungeonMobEntity.class, getBoundingBox().inflate(70, 30, 70), DungeonMobEntity::isMinion).size();
        if (ph >= 3 && roll < 16) {
            start("overdrive", "summon");
        } else if (minions < 4 && ph >= 2 && roll < 24) {
            start("summon", "summon");
        } else if (ph >= 2 && roll < 40) {
            startCircuit();
        } else if (d < 8 && roll < 70) {
            start("flurry", "flurry");
        } else if (d > 10 && roll < 62) {
            startDash(t);
        } else if (roll < 80) {
            start("bolts", "bolts");
        } else {
            startSlam(t);
        }
    }

    private void startDash(LivingEntity t) {
        start("dash", "dash");
        dashFrom = position();
        Vec3 dir = new Vec3(t.getX() - getX(), 0, t.getZ() - getZ());
        double len = Math.max(1, dir.length());
        dir = dir.scale(1.0 / len);
        double run = Math.min(len + 6, 34);
        dashTo = dashFrom.add(dir.scale(run));
        clampToArena();
        for (double s = 1; s < run; s += 3) {
            queueBlast(dashFrom.x + dir.x * s, dashFrom.y, dashFrom.z + dir.z * s, 22, 1.4, 8, Style.BOLT, false);
        }
    }

    private void clampToArena() {
        if (arenaCenter != null) {
            Vec3 off = dashTo.subtract(arenaCenter.getX() + 0.5, 0, arenaCenter.getZ() + 0.5);
            double dist = Math.hypot(off.x, off.z);
            if (dist > arenaR - 6) {
                Vec3 n = off.scale((arenaR - 6) / dist);
                dashTo = new Vec3(arenaCenter.getX() + 0.5 + n.x, dashTo.y, arenaCenter.getZ() + 0.5 + n.z);
            }
        }
    }

    private void startCircuit() {
        start("circuit", "circuit");
        if (arenaCenter != null) {
            circleAngle = Math.atan2(getZ() - (arenaCenter.getZ() + 0.5), getX() - (arenaCenter.getX() + 0.5));
        }
        circleDir = random.nextBoolean() ? 1 : -1;
    }

    private void startSlam(LivingEntity t) {
        start("slam", "slam");
        slamTo = new Vec3(t.getX(), t.getY(), t.getZ());
        queueBlast(slamTo.x, slamTo.y, slamTo.z, 32, 7.5, 16, Style.BOLT, false);
    }

    @Override
    protected void progressAttack(ServerLevel sl, LivingEntity t) {
        switch (attack) {
            case "dash" -> {
                if (attackTick < 14) {
                    faceTarget(t, 12f);
                    if (attackTick % 2 == 0) {
                        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1, getZ(), 8, 0.6, 1.2, 0.6, 0.1);
                    }
                } else if (attackTick <= 20) {
                    double k = (attackTick - 14) / 6.0;
                    Vec3 p = dashFrom.lerp(dashTo, k);
                    setDeltaMovement(Vec3.ZERO);
                    moveTo(p.x, p.y, p.z, getYRot(), 0);
                    double fx = dashTo.x - dashFrom.x, fz = dashTo.z - dashFrom.z;
                    setYRot((float) (Math.atan2(fz, fx) * 180 / Math.PI) - 90);
                    for (int i = 0; i < 4; i++) {
                        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y + 0.5 + i * 1.6, p.z, 10, 0.5, 0.3, 0.5, 0.3);
                    }
                    sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 2, p.z, 6, 0.3, 2, 0.3, 0.02);
                    if (attackTick == 14) {
                        playAt(sl, position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 6.0f, 1.8f);
                    }
                    for (Player pl : players(sl, 40)) {
                        if (pl.position().distanceTo(p) < 3.4) {
                            pl.hurt(damageSources().mobAttack(this), dmg(14));
                            pl.setDeltaMovement(pl.getDeltaMovement().add(0, 0.5, 0).add(new Vec3(fx, 0, fz).normalize().scale(1.2)));
                            pl.hurtMarked = true;
                        }
                    }
                }
                if (attackTick >= 40) {
                    end(phaseCooldown(40));
                }
            }
            case "flurry" -> {
                if (attackTick < 6) {
                    faceTarget(t, 20f);
                }
                if (attackTick == 6 && distanceTo(t) > 3) {
                    Vec3 to = t.position().subtract(position()).normalize().scale(distanceTo(t) - 3);
                    moveTo(getX() + to.x, getY(), getZ() + to.z, getYRot(), 0);
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 2, getZ(), 40, 1, 2, 1, 0.4);
                }
                if (attackTick >= 8 && attackTick <= 24 && attackTick % 3 == 0) {
                    faceTarget(t, 25f);
                    Vec3 c = position().add(Vec3.directionFromRotation(0, getYRot()).scale(3.6)).add(0, 1.5, 0);
                    playAt(sl, c, SoundEvents.PLAYER_ATTACK_STRONG, 3.0f, 1.6f);
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 12, 0.5, 0.5, 0.5, 0.3);
                    sl.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 8, 0.4, 0.4, 0.4, 0.3);
                    for (Player pl : players(sl, 12)) {
                        if (pl.position().add(0, 1, 0).distanceTo(c) < 3.4) {
                            pl.hurt(damageSources().mobAttack(this), dmg(5));
                            pl.invulnerableTime = 0;
                            pl.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
                        }
                    }
                }
                if (attackTick >= 40) {
                    end(phaseCooldown(34));
                }
            }
            case "bolts" -> {
                if (attackTick < 20) {
                    faceTarget(t, 8f);
                }
                if (attackTick >= 18 && attackTick <= 52 && attackTick % 6 == 0) {
                    for (Player p : players(sl, 60)) {
                        Vec3 v = p.getDeltaMovement();
                        queueBlast(p.getX() + v.x * 14, p.getY(), p.getZ() + v.z * 14, 20, 2.6, 11, Style.BOLT, false);
                        queueBlast(p.getX() + (random.nextDouble() - 0.5) * 12, p.getY(), p.getZ() + (random.nextDouble() - 0.5) * 12, 24, 2.2, 9, Style.BOLT, false);
                    }
                }
                if (attackTick >= 64) {
                    end(phaseCooldown(50));
                }
            }
            case "circuit" -> {
                // 0-14 se agacha; 14-74 corre en círculo y deja rayos a su paso
                if (attackTick < 14) {
                    if (attackTick % 3 == 0) {
                        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1, getZ(), 10, 0.8, 0.8, 0.8, 0.2);
                    }
                } else if (attackTick < 76 && arenaCenter != null) {
                    double rad = Math.min(arenaR - 8, 26);
                    circleAngle += circleDir * 0.2;
                    double x = arenaCenter.getX() + 0.5 + Math.cos(circleAngle) * rad;
                    double z = arenaCenter.getZ() + 0.5 + Math.sin(circleAngle) * rad;
                    setDeltaMovement(Vec3.ZERO);
                    moveTo(x, getY(), z, (float) (Math.toDegrees(circleAngle + circleDir * Math.PI / 2) - 90), 0);
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, getY() + 1, z, 14, 0.6, 2, 0.6, 0.3);
                    sl.sendParticles(ParticleTypes.END_ROD, x, getY() + 2, z, 4, 0.3, 2, 0.3, 0.02);
                    if (attackTick % 5 == 0) {
                        playAt(sl, position(), SoundEvents.LIGHTNING_BOLT_IMPACT, 3.0f, 1.9f);
                        for (Player p : players(sl, 80)) {
                            if (random.nextInt(2) == 0) {
                                queueBlast(p.getX(), p.getY(), p.getZ(), 24, 2.4, 10, Style.BOLT, false);
                            }
                        }
                    }
                    for (Player pl : players(sl, 80)) {
                        if (pl.distanceToSqr(x, getY() + 1, z) < 3.8 * 3.8) {
                            pl.hurt(damageSources().mobAttack(this), dmg(9));
                            pl.setDeltaMovement(pl.getDeltaMovement().add(0, 0.5, 0).add(pl.position().subtract(position()).multiply(1, 0, 1).normalize().scale(1.0)));
                            pl.hurtMarked = true;
                        }
                    }
                }
                if (attackTick >= 90) {
                    end(phaseCooldown(60));
                }
            }
            case "slam" -> {
                if (attackTick < 14) {
                    faceTarget(t, 10f);
                } else if (attackTick < 30) {
                    double k = (attackTick - 14) / 16.0;
                    double x = getX() + (slamTo.x - getX()) * 0.35;
                    double z = getZ() + (slamTo.z - getZ()) * 0.35;
                    setDeltaMovement(Vec3.ZERO);
                    moveTo(x, slamTo.y + Math.sin(k * Math.PI) * 9, z, getYRot(), 0);
                    setNoGravity(true);
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 3, getZ(), 10, 1, 2, 1, 0.3);
                }
                if (attackTick == 31) {
                    setNoGravity(false);
                    moveTo(slamTo.x, slamTo.y, slamTo.z, getYRot(), 0);
                    playAt(sl, position(), SoundEvents.GENERIC_EXPLODE, 6.0f, 0.7f);
                    playAt(sl, position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 8.0f, 1.0f);
                    sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1, getZ(), 1, 0, 0, 0, 0);
                    shockwave(new Vec3(getX(), getY(), getZ()), 22, 12, 1.8f);
                }
                if (attackTick >= 52) {
                    setNoGravity(false);
                    end(phaseCooldown(54));
                }
            }
            case "summon" -> {
                if (attackTick == 22) {
                    playAt(sl, position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 8.0f, 1.3f);
                    int n = 3 + playerCount(sl);
                    for (int i = 0; i < n; i++) {
                        double a = i * Math.PI * 2 / n;
                        spawn(sl, ModEntities.CHISPA.get(), getX() + Math.cos(a) * 6, getY() + 0.3, getZ() + Math.sin(a) * 6, t);
                    }
                    if (phase() >= 3) {
                        for (int i = 0; i < 2; i++) {
                            spawn(sl, ModEntities.CORREDOR.get(), getX() + (random.nextDouble() - 0.5) * 16, getY() + 0.3, getZ() + (random.nextDouble() - 0.5) * 16, t);
                        }
                    }
                }
                if (attackTick >= 50) {
                    end(phaseCooldown(66));
                }
            }
            case "overdrive" -> {
                // tres ondas expansivas: solo dañan a quien esté pisando el suelo (salta para esquivarlas)
                if (attackTick == 14) {
                    playAt(sl, position(), SoundEvents.WARDEN_SONIC_BOOM, 6.0f, 1.5f);
                }
                for (int w = 0; w < 3; w++) {
                    int st = 22 + w * 26;
                    if (attackTick >= st && attackTick < st + 20) {
                        double r = (attackTick - st) * 1.9;
                        for (int i = 0; i < 48; i++) {
                            double a = i * Math.PI * 2 / 48;
                            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX() + Math.cos(a) * r, getY() + 0.3, getZ() + Math.sin(a) * r, 1, 0.1, 0.1, 0.1, 0.02);
                            if (i % 3 == 0) {
                                sl.sendParticles(ParticleTypes.END_ROD, getX() + Math.cos(a) * r, getY() + 0.6, getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
                            }
                        }
                        for (Player p : players(sl, 60)) {
                            double pd = Math.hypot(p.getX() - getX(), p.getZ() - getZ());
                            if (Math.abs(pd - r) < 2.0 && p.getY() < getY() + 0.9 && !p.isCreative() && !p.isSpectator()) {
                                p.hurt(damageSources().mobAttack(this), dmg(13));
                                p.setDeltaMovement(p.getDeltaMovement().add(0, 0.5, 0));
                                p.hurtMarked = true;
                                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                            }
                        }
                        if (attackTick == st) {
                            playAt(sl, position(), SoundEvents.LIGHTNING_BOLT_IMPACT, 6.0f, 1.0f);
                        }
                    }
                }
                if (attackTick >= 110) {
                    end(phaseCooldown(60));
                }
            }
            default -> end(40);
        }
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
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y + 0.5, z, 24, 0.5, 0.7, 0.5, 0.2);
    }
}
