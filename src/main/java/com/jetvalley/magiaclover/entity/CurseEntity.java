package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Maldiciones: monstruos del Rey Maldito. Tres especies y tres rangos (común, temida, élite).
 * Común ≈ zombi de Minecraft; las élite sueltan un Dedo del Rey Maldito con un 15 % de probabilidad.
 */
public class CurseEntity extends Monster {
    public enum Species {ENCORVADO, PELUDO, PULPO}

    public enum Tier {
        COMUN(1.0f), TEMIDA(1.3f), ELITE(1.9f);
        public final float scale;

        Tier(float scale) {
            this.scale = scale;
        }
    }

    public static final float FINGER_CHANCE = 0.15f;

    public final Species species;
    public final Tier tier;
    private int abilityCd = 60;

    public CurseEntity(EntityType<? extends CurseEntity> type, Level level, Species species, Tier tier) {
        super(type, level);
        this.species = species;
        this.tier = tier;
        this.xpReward = tier == Tier.COMUN ? 5 : tier == Tier.TEMIDA ? 15 : 40;
        if (species == Species.PULPO) {
            this.moveControl = new FlyingMoveControl(this, 20, true);
            this.setNoGravity(true);
        }
    }

    public static float[] size(Species s, Tier t) {
        float w = s == Species.PELUDO ? 1.3f : s == Species.ENCORVADO ? 1.0f : 0.9f;
        float h = s == Species.PELUDO ? 1.3f : s == Species.ENCORVADO ? 1.3f : 1.7f;
        return new float[]{w * t.scale, h * t.scale};
    }

    /**
     * Vida y daño iguales para las tres especies: común = zombi de Minecraft (20 de vida, 3 de daño);
     * temida y élite suben ambos.
     */
    public static AttributeSupplier.Builder attributes(Species s, Tier t) {
        int i = t.ordinal();
        double hp = new double[]{20, 45, 90}[i];
        double dmg = new double[]{3, 6, 10}[i];
        double spd = switch (s) {
            case ENCORVADO -> new double[]{0.28, 0.30, 0.32}[i];
            case PELUDO -> new double[]{0.22, 0.23, 0.24}[i];
            case PULPO -> new double[]{0.20, 0.22, 0.24}[i];
        };
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, hp)
                .add(Attributes.ATTACK_DAMAGE, dmg)
                .add(Attributes.MOVEMENT_SPEED, spd)
                .add(Attributes.FLYING_SPEED, spd * 2.0)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, t == Tier.ELITE ? 0.6 : t == Tier.TEMIDA ? 0.3 : 0.0)
                .add(Attributes.ARMOR, t == Tier.ELITE ? 6 : t == Tier.TEMIDA ? 2 : 0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        if (species == Species.PULPO) {
            FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
            nav.setCanOpenDoors(false);
            nav.setCanFloat(true);
            return nav;
        }
        return super.createNavigation(level);
    }

    @Override
    protected void registerGoals() {
        if (species == Species.PULPO) {
            this.goalSelector.addGoal(2, new HoverGoal(this));
        } else {
            this.goalSelector.addGoal(2, new MeleeAttackGoal(this, species == Species.ENCORVADO ? 1.25 : 1.0, false));
        }
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0f));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            if (random.nextInt(tier == Tier.ELITE ? 2 : 6) == 0) {
                level().addParticle(tier == Tier.COMUN ? ParticleTypes.SMOKE : tier == Tier.TEMIDA ? ParticleTypes.SOUL : ParticleTypes.SOUL_FIRE_FLAME,
                        getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.02, 0);
            }
            return;
        }
        LivingEntity t = getTarget();
        if (abilityCd > 0) {
            abilityCd--;
        }
        if (t == null || !t.isAlive() || abilityCd > 0) {
            return;
        }
        double d = distanceTo(t);
        switch (species) {
            case PELUDO -> {
                if (tier != Tier.COMUN && d < 4.0) {
                    slam();
                    abilityCd = tier == Tier.ELITE ? 100 : 160;
                }
            }
            case ENCORVADO -> {
                if (tier != Tier.COMUN && d > 3.5 && d < 11 && onGround()) {
                    Vec3 dir = t.position().subtract(position()).normalize();
                    setDeltaMovement(dir.x * 1.1, 0.5, dir.z * 1.1);
                    playSound(SoundEvents.RAVAGER_ROAR, 0.6f, 1.3f);
                    abilityCd = tier == Tier.ELITE ? 70 : 120;
                }
            }
            case PULPO -> {
                if (d < 22 && hasLineOfSight(t)) {
                    curseBolt(t);
                    abilityCd = tier == Tier.ELITE ? 40 : tier == Tier.TEMIDA ? 55 : 80;
                }
            }
        }
    }

    private void slam() {
        ServerLevel lv = (ServerLevel) level();
        double r = tier == Tier.ELITE ? 5.0 : 3.5;
        float dmg = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.3f;
        lv.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.8f, 0.8f);
        lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.1, getZ(), 40, r * 0.4, 0.1, r * 0.4, 0.05);
        lv.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.2, getZ(), 20, r * 0.4, 0.1, r * 0.4, 0.02);
        for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r, 1.5, r),
                e -> e != this && !(e instanceof CurseEntity))) {
            e.hurt(damageSources().mobAttack(this), dmg);
            Vec3 k = e.position().subtract(position()).normalize();
            e.push(k.x * 0.9, 0.45, k.z * 0.9);
            e.hurtMarked = true;
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
        }
    }

    private void curseBolt(LivingEntity t) {
        ServerLevel lv = (ServerLevel) level();
        Vec3 from = getEyePosition();
        Vec3 to = t.getEyePosition();
        Vec3 dir = to.subtract(from);
        int steps = (int) (dir.length() * 3);
        for (int i = 0; i < steps; i++) {
            Vec3 p = from.add(dir.scale(i / (double) steps));
            lv.sendParticles(tier == Tier.ELITE ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.WITCH, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
        }
        float dmg = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        t.hurt(damageSources().indirectMagic(this, this), dmg);
        if (tier == Tier.ELITE) {
            t.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
        }
        lv.playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.0f, 0.7f);
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        boolean ok = super.doHurtTarget(target);
        if (ok && target instanceof LivingEntity le) {
            if (tier == Tier.TEMIDA) {
                le.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
            } else if (tier == Tier.ELITE) {
                le.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
                le.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
            }
        }
        return ok;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (tier != Tier.COMUN && random.nextFloat() < (tier == Tier.ELITE ? 0.14f : 0.05f)) {
            spawnAtLocation(new ItemStack(ModItems.CURSE_SHARD.get()));
        }
        if (tier == Tier.ELITE && random.nextFloat() < FINGER_CHANCE) {
            spawnAtLocation(new ItemStack(ModItems.RULER_FINGER.get()));
        }
    }

    @Override
    public boolean causeFallDamage(float dist, float mult, DamageSource src) {
        return species == Species.PULPO ? false : super.causeFallDamage(dist, mult, src);
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos pos) {
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return species == Species.PULPO ? SoundEvents.VEX_AMBIENT : species == Species.PELUDO ? SoundEvents.RAVAGER_AMBIENT : SoundEvents.ZOMBIE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return species == Species.PULPO ? SoundEvents.VEX_HURT : SoundEvents.ZOMBIE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return species == Species.PULPO ? SoundEvents.VEX_DEATH : SoundEvents.ZOMBIE_DEATH;
    }

    @Override
    public boolean isSensitiveToWater() {
        return false;
    }

    /** El espectro flota a unos 6–8 bloques de su objetivo, a la altura de su cabeza. */
    private static final class HoverGoal extends Goal {
        private final CurseEntity mob;

        HoverGoal(CurseEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.getTarget() != null && mob.getTarget().isAlive();
        }

        @Override
        public void tick() {
            LivingEntity t = mob.getTarget();
            if (t == null) {
                return;
            }
            Vec3 away = mob.position().subtract(t.position()).multiply(1, 0, 1);
            if (away.lengthSqr() < 0.01) {
                away = new Vec3(1, 0, 0);
            }
            Vec3 want = t.position().add(away.normalize().scale(7.0)).add(0, 2.5, 0);
            mob.getMoveControl().setWantedPosition(want.x, want.y, want.z, 1.0);
            mob.getLookControl().setLookAt(t, 30, 30);
        }
    }
}
