package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.registry.ModEntities;
import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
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
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

/** Enemigos de las mazmorras: 3 de Plantas y 3 de Cuervos (uno de cada tema es minijefe). */
public class DungeonMobEntity extends Monster implements GeoEntity, MagiaBoss {
    public enum Kind {
        BROTE("brote", 1, false, false, 26, 0.3, 5, "Brote Espinoso"),
        ESPORA("espora", 1, false, true, 20, 0.2, 3, "Espora Flotante"),
        ENT_MENOR("ent_menor", 1, true, false, 260, 0.23, 12, "GUARDIÁN DE SAVIA"),
        CUERVO("cuervo", 2, false, true, 14, 0.2, 4, "Cuervo Sombrío"),
        CULTISTA("cultista", 2, false, false, 30, 0.27, 4, "Cultista Corvino"),
        CABALLERO("caballero", 2, true, false, 300, 0.28, 13, "CABALLERO CUERVO"),
        CHISPA("chispa", 3, false, false, 22, 0.36, 4, "Chispa Veloz"),
        CORREDOR("corredor", 3, false, false, 30, 0.3, 4, "Corredor Eléctrico"),
        CENTINELA("centinela", 3, true, false, 320, 0.3, 13, "CENTINELA DEL TRUENO"),
        CANGREJO("cangrejo", 5, false, false, 34, 0.28, 5, "Cangrejo Coralino"),
        MEDUSA("medusa", 5, false, true, 20, 0.2, 3, "Medusa Brillante"),
        TRITON("triton", 5, true, false, 340, 0.3, 13, "TRITÓN CENTINELA");

        public final String model;
        public final int theme;
        public final boolean mini;
        public final boolean flying;
        public final double hp, speed, dmg;
        public final String title;

        Kind(String model, int theme, boolean mini, boolean flying, double hp, double speed, double dmg, String title) {
            this.model = model;
            this.theme = theme;
            this.mini = mini;
            this.flying = flying;
            this.hp = hp;
            this.speed = speed;
            this.dmg = dmg;
            this.title = title;
        }
    }

    public final Kind kind;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private boolean minion;
    private int abilityCd = 100;
    private int shootCd = 40;
    private int abilityTick;
    private String ability = "";
    private Vec3 chargeDir = Vec3.ZERO;
    private boolean summoned1, summoned2;
    private int hitCd;

    public DungeonMobEntity(EntityType<? extends Monster> type, Level level, Kind kind) {
        super(type, level);
        this.kind = kind;
        this.xpReward = kind.mini ? 60 : 6;
        if (kind.flying) {
            this.moveControl = new FlyingMoveControl(this, 20, true);
            setNoGravity(true);
        }
    }

    public static AttributeSupplier.Builder attributes(Kind k) {
        AttributeSupplier.Builder b = Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, k.hp)
                .add(Attributes.MOVEMENT_SPEED, k.speed)
                .add(Attributes.ATTACK_DAMAGE, k.dmg)
                .add(Attributes.FOLLOW_RANGE, 36)
                .add(Attributes.ARMOR, k.mini ? 6 : 1);
        if (k.mini) {
            b.add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
        }
        if (k.flying) {
            b.add(Attributes.FLYING_SPEED, k == Kind.CUERVO ? 0.55 : 0.35);
        }
        return b;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        var t = getType();
        if (t == ModEntities.CUERVO.get() || t == ModEntities.ESPORA.get() || t == ModEntities.MEDUSA.get()) {
            FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
            nav.setCanOpenDoors(false);
            nav.setCanFloat(true);
            nav.setCanPassDoors(false);
            return nav;
        }
        return super.createNavigation(level);
    }

    @Override
    protected void registerGoals() {
        // se llama desde el constructor de Mob, antes de asignar "kind": se deduce del tipo
        var t = getType();
        Kind k = t == ModEntities.ESPORA.get() ? Kind.ESPORA : t == ModEntities.CULTISTA.get() ? Kind.CULTISTA
                : t == ModEntities.CUERVO.get() ? Kind.CUERVO : t == ModEntities.ENT_MENOR.get() ? Kind.ENT_MENOR
                : t == ModEntities.CABALLERO.get() ? Kind.CABALLERO : t == ModEntities.CHISPA.get() ? Kind.CHISPA
                : t == ModEntities.CORREDOR.get() ? Kind.CORREDOR : t == ModEntities.CENTINELA.get() ? Kind.CENTINELA
                : t == ModEntities.CANGREJO.get() ? Kind.CANGREJO : t == ModEntities.MEDUSA.get() ? Kind.MEDUSA : t == ModEntities.TRITON.get() ? Kind.TRITON : Kind.BROTE;
        if (k == Kind.ESPORA || k == Kind.CULTISTA || k == Kind.CORREDOR || k == Kind.MEDUSA) {
            goalSelector.addGoal(2, new KeepDistanceShootGoal(this, k == Kind.ESPORA || k == Kind.MEDUSA ? 7.5 : k == Kind.CORREDOR ? 11.5 : 10.5));
        } else {
            goalSelector.addGoal(2, new MeleeAttackGoal(this, k == Kind.CUERVO ? 1.5 : k == Kind.CHISPA || k == Kind.CANGREJO ? 1.6 : k.mini ? 1.15 : 1.2, true));
        }
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // ------------------------------------------------------------ minions de jefe
    public boolean isMinion() {
        return minion;
    }

    public void setMinion(boolean m) {
        minion = m;
        if (m) {
            xpReward = 0;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("minion", minion);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        minion = tag.getBoolean("minion");
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    // ------------------------------------------------------------ lógica
    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            if (kind == Kind.CUERVO && tickCount % 4 == 0) {
                level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.5, getZ(), 0, 0, 0);
            } else if (kind == Kind.ESPORA && tickCount % 3 == 0) {
                level().addParticle(ParticleTypes.SPORE_BLOSSOM_AIR, getX() + (random.nextDouble() - 0.5), getY() + 0.8, getZ() + (random.nextDouble() - 0.5), 0, -0.02, 0);
            } else if (kind.theme == 5 && tickCount % (kind.mini ? 3 : 5) == 0) {
                level().addParticle(kind == Kind.MEDUSA ? ParticleTypes.GLOW : ParticleTypes.BUBBLE, getX() + (random.nextDouble() - 0.5) * (kind.mini ? 1.4 : 0.8), getY() + random.nextDouble() * (kind.mini ? 3.4 : 1.4), getZ() + (random.nextDouble() - 0.5) * (kind.mini ? 1.4 : 0.8), 0, 0.03, 0);
            } else if (kind.theme == 3 && tickCount % (kind.mini ? 2 : 4) == 0) {
                level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX() + (random.nextDouble() - 0.5) * (kind.mini ? 1.6 : 0.8), getY() + random.nextDouble() * (kind.mini ? 3.5 : 1.6), getZ() + (random.nextDouble() - 0.5) * (kind.mini ? 1.6 : 0.8), 0, 0.02, 0);
            } else if (kind.mini && tickCount % 5 == 0) {
                level().addParticle(kind.theme == 1 ? ParticleTypes.COMPOSTER : ParticleTypes.SOUL_FIRE_FLAME, getX() + (random.nextDouble() - 0.5) * 1.5, getY() + 1 + random.nextDouble() * 2, getZ() + (random.nextDouble() - 0.5) * 1.5, 0, 0.03, 0);
            }
            return;
        }
        if (hitCd > 0) {
            hitCd--;
        }
        ServerLevel sl = (ServerLevel) level();
        LivingEntity t = getTarget();
        if (t == null || !t.isAlive()) {
            return;
        }
        if (kind.flying && kind == Kind.CUERVO) {
            // picadas: sube y se lanza
            if (tickCount % 60 == 0 && distanceTo(t) > 6) {
                getMoveControl().setWantedPosition(t.getX(), t.getY() + 3.5, t.getZ(), 1.2);
            }
        }
        switch (kind) {
            case ENT_MENOR -> entLogic(sl, t);
            case CABALLERO, CENTINELA, TRITON -> knightLogic(sl, t);
            case CULTISTA -> {
                if (--abilityCd <= 0 && distanceTo(t) < 5) {
                    abilityCd = 120;
                    blink(sl);
                }
            }
            case CORREDOR -> {
                if (--abilityCd <= 0 && distanceTo(t) < 6) {
                    abilityCd = 70;
                    blink(sl);
                }
            }
            case CHISPA, CANGREJO -> {
                // embestida: se lanza en línea recta hacia el objetivo
                if (--abilityCd <= 0 && distanceTo(t) > 3.5 && distanceTo(t) < 13 && onGround()) {
                    abilityCd = 45 + random.nextInt(25);
                    Vec3 dir = new Vec3(t.getX() - getX(), 0, t.getZ() - getZ()).normalize();
                    setDeltaMovement(dir.x * 1.35, 0.18, dir.z * 1.35);
                    hasImpulse = true;
                    playSound(kind == Kind.CANGREJO ? SoundEvents.SLIME_SQUISH : SoundEvents.LIGHTNING_BOLT_IMPACT, 0.35f, 2.0f);
                    sl.sendParticles(kind == Kind.CANGREJO ? ParticleTypes.SPLASH : ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.6, getZ(), 14, 0.3, 0.4, 0.3, 0.2);
                }
                if (abilityCd > 38 && tickCount % 2 == 0) {
                    sl.sendParticles(kind == Kind.CANGREJO ? ParticleTypes.BUBBLE : ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.5, getZ(), 3, 0.25, 0.3, 0.25, 0.05);
                }
            }
            default -> {
            }
        }
    }

    private void blink(ServerLevel sl) {
        for (int i = 0; i < 12; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            double x = getX() + Math.cos(a) * 9;
            double z = getZ() + Math.sin(a) * 9;
            for (int dy = 2; dy >= -2; dy--) {
                var p = new net.minecraft.core.BlockPos(Mth_floor(x), Mth_floor(getY()) + dy, Mth_floor(z));
                if (sl.getBlockState(p).isAir() && sl.getBlockState(p.above()).isAir() && sl.getBlockState(p.below()).isSolid()) {
                    var pt = kind.theme == 3 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.PORTAL;
                    sl.sendParticles(pt, getX(), getY() + 1, getZ(), 30, 0.3, 0.8, 0.3, 0.5);
                    teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                    sl.sendParticles(pt, getX(), getY() + 1, getZ(), 30, 0.3, 0.8, 0.3, 0.5);
                    playSound(kind.theme == 3 ? SoundEvents.LIGHTNING_BOLT_IMPACT : SoundEvents.ENDERMAN_TELEPORT, kind.theme == 3 ? 0.4f : 1.0f, 1.2f);
                    return;
                }
            }
        }
    }

    private static int Mth_floor(double d) {
        return (int) Math.floor(d);
    }

    private void entLogic(ServerLevel sl, LivingEntity t) {
        float r = getHealth() / getMaxHealth();
        if (!summoned1 && r < 0.66f) {
            summoned1 = true;
            summonBrotes(sl, t, 2);
        }
        if (!summoned2 && r < 0.33f) {
            summoned2 = true;
            summonBrotes(sl, t, 3);
        }
        if (ability.isEmpty()) {
            if (--abilityCd <= 0 && distanceTo(t) < 8) {
                ability = "slam";
                abilityTick = 0;
                getNavigation().stop();
                triggerAnim("action", "attack");
            }
        } else {
            abilityTick++;
            if (abilityTick == 11) {
                sl.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.6f, 0.5f);
                for (int i = 0; i < 36; i++) {
                    double a = i * Math.PI / 18;
                    sl.sendParticles(ParticleTypes.COMPOSTER, getX() + Math.cos(a) * 4.5, getY() + 0.2, getZ() + Math.sin(a) * 4.5, 2, 0.1, 0.1, 0.1, 0.02);
                }
                for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(5.5, 2, 5.5))) {
                    if (!p.isCreative() && !p.isSpectator() && p.getY() < getY() + 1.6) {
                        p.hurt(damageSources().mobAttack(this), 10);
                        p.setDeltaMovement(p.getDeltaMovement().add(p.position().subtract(position()).normalize().scale(1.0).add(0, 0.6, 0)));
                        p.hurtMarked = true;
                        p.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
                    }
                }
            }
            if (abilityTick >= 26) {
                ability = "";
                abilityCd = 90 + random.nextInt(40);
            }
        }
    }

    private void summonBrotes(ServerLevel sl, LivingEntity t, int n) {
        triggerAnim("action", "summon");
        sl.playSound(null, blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1.5f, 0.6f);
        for (int i = 0; i < n; i++) {
            spawnHelper(sl, ModEntities.BROTE.get(), t);
        }
    }

    private void spawnHelper(ServerLevel sl, EntityType<? extends DungeonMobEntity> type, LivingEntity t) {
        DungeonMobEntity m = type.create(sl);
        if (m == null) {
            return;
        }
        double a = random.nextDouble() * Math.PI * 2;
        m.moveTo(getX() + Math.cos(a) * 3, getY() + (type == ModEntities.CUERVO.get() ? 2 : 0.3), getZ() + Math.sin(a) * 3, random.nextFloat() * 360, 0);
        m.setMinion(true);
        m.finalizeSpawn(sl, sl.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
        m.setTarget(t);
        for (String tag : getTags()) {
            m.addTag(tag);
        }
        sl.addFreshEntity(m);
        sl.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 0.5, m.getZ(), 10, 0.3, 0.4, 0.3, 0.04);
    }

    private EntityType<? extends DungeonMobEntity> helperType() {
        return kind == Kind.TRITON ? (random.nextBoolean() ? ModEntities.CANGREJO.get() : ModEntities.MEDUSA.get()) : kind == Kind.CENTINELA ? ModEntities.CHISPA.get() : ModEntities.CUERVO.get();
    }

    private void summonSound(ServerLevel sl, float pitch) {
        if (kind == Kind.TRITON) {
            sl.playSound(null, blockPosition(), SoundEvents.CONDUIT_ATTACK_TARGET, SoundSource.HOSTILE, 2.0f, 0.6f);
            sl.playSound(null, blockPosition(), SoundEvents.DROWNED_AMBIENT_WATER, SoundSource.HOSTILE, 2.0f, 0.5f);
        } else if (kind == Kind.CENTINELA) {
            sl.playSound(null, blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.4f, 1.2f);
        } else {
            sl.playSound(null, blockPosition(), com.jetvalley.magiaclover.registry.ModSounds.CROW_CAW.get(), SoundSource.HOSTILE, 2.0f, pitch);
        }
    }

    private void knightLogic(ServerLevel sl, LivingEntity t) {
        float r = getHealth() / getMaxHealth();
        if (!summoned1 && r < 0.66f) {
            summoned1 = true;
            triggerAnim("action", "summon");
            summonSound(sl, 0.7f);
            for (int i = 0; i < (kind == Kind.CENTINELA || kind == Kind.TRITON ? 4 : 3); i++) {
                spawnHelper(sl, helperType(), t);
            }
        }
        if (!summoned2 && r < 0.33f) {
            summoned2 = true;
            triggerAnim("action", "summon");
            summonSound(sl, 0.6f);
            for (int i = 0; i < (kind == Kind.CENTINELA || kind == Kind.TRITON ? 6 : 4); i++) {
                spawnHelper(sl, helperType(), t);
            }
        }
        if (ability.isEmpty()) {
            if (--abilityCd <= 0 && distanceTo(t) > 5 && distanceTo(t) < 20) {
                ability = "charge";
                abilityTick = 0;
                getNavigation().stop();
                chargeDir = new Vec3(t.getX() - getX(), 0, t.getZ() - getZ()).normalize();
                triggerAnim("action", "charge");
            }
        } else {
            abilityTick++;
            boolean fast = kind == Kind.CENTINELA || kind == Kind.TRITON;
            int wind = fast ? 10 : 16;
            if (abilityTick < wind) {
                setDeltaMovement(0, getDeltaMovement().y, 0);
                if (abilityTick % 3 == 0) {
                    sl.sendParticles(kind == Kind.TRITON ? ParticleTypes.BUBBLE_POP : fast ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.2, getZ(), 3, 0.5, 0.1, 0.5, 0.01);
                }
            } else if (abilityTick < (fast ? 26 : 34)) {
                double sp = fast ? 1.7 : 1.1;
                setDeltaMovement(chargeDir.x * sp, getDeltaMovement().y, chargeDir.z * sp);
                hasImpulse = true;
                if (abilityTick % 2 == 0) {
                    sl.sendParticles(kind == Kind.TRITON ? ParticleTypes.SPLASH : fast ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.SMOKE, getX(), getY() + 1, getZ(), fast ? 12 : 6, 0.4, 0.6, 0.4, 0.02);
                }
                for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.8))) {
                    if (!p.isCreative() && !p.isSpectator() && hitCd == 0) {
                        hitCd = 20;
                        p.hurt(damageSources().mobAttack(this), 12);
                        p.setDeltaMovement(p.getDeltaMovement().add(chargeDir.scale(1.6).add(0, 0.5, 0)));
                        p.hurtMarked = true;
                    }
                }
            } else {
                ability = "";
                abilityCd = 100 + random.nextInt(60);
            }
        }
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        boolean ok = super.doHurtTarget(target);
        if (ok && !level().isClientSide) {
            triggerAnim("action", "attack");
            if (target instanceof LivingEntity le) {
                switch (kind) {
                    case BROTE -> le.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
                    case CUERVO -> {
                        if (random.nextInt(3) == 0) {
                            le.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0));
                        }
                    }
                    case ENT_MENOR -> le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                    case CABALLERO -> le.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
                    case CHISPA -> le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 0));
                    case CENTINELA -> le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
                    case CANGREJO -> le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0));
                    case TRITON -> le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                    default -> {
                    }
                }
            }
        }
        return ok;
    }

    // ------------------------------------------------------------ disparo
    private static final class KeepDistanceShootGoal extends Goal {
        private final DungeonMobEntity mob;
        private final double dist;
        private int strafeDir = 1;

        KeepDistanceShootGoal(DungeonMobEntity mob, double dist) {
            this.mob = mob;
            this.dist = dist;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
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
            double d = mob.distanceTo(t);
            mob.getLookControl().setLookAt(t, 30, 30);
            if (mob.tickCount % 40 == 0) {
                strafeDir = -strafeDir;
            }
            Vec3 away = new Vec3(mob.getX() - t.getX(), 0, mob.getZ() - t.getZ()).normalize();
            Vec3 side = new Vec3(-away.z, 0, away.x).scale(strafeDir);
            Vec3 dest;
            if (d < dist - 2) {
                dest = mob.position().add(away.scale(4)).add(side.scale(2));
            } else if (d > dist + 3) {
                dest = new Vec3(t.getX(), mob.kind.flying ? t.getY() + 2.5 : t.getY(), t.getZ());
            } else {
                dest = mob.position().add(side.scale(3));
            }
            double y = mob.kind.flying ? Math.max(dest.y, t.getY() + 2.0) : dest.y;
            mob.getMoveControl().setWantedPosition(dest.x, y, dest.z, 1.0);
            if (--mob.shootCd <= 0 && mob.hasLineOfSight(t) && d < dist + 8) {
                mob.shootCd = mob.kind == Kind.ESPORA || mob.kind == Kind.MEDUSA ? 55 : 45;
                mob.shoot(t);
            }
        }
    }

    private void shoot(LivingEntity t) {
        triggerAnim("action", "attack");
        ServerLevel sl = (ServerLevel) level();
        Arrow a = new Arrow(sl, this);
        double dx = t.getX() - getX(), dz = t.getZ() - getZ();
        double dy = t.getEyeY() - 0.3 - a.getY();
        double h = Math.sqrt(dx * dx + dz * dz);
        a.shoot(dx, dy + h * 0.06, dz, kind == Kind.ESPORA || kind == Kind.MEDUSA ? 1.3f : kind == Kind.CORREDOR ? 2.6f : 1.7f, kind == Kind.CORREDOR ? 1.2f : 2.0f);
        a.setBaseDamage(kind == Kind.ESPORA || kind == Kind.MEDUSA ? 2.0 : kind == Kind.CORREDOR ? 3.4 : 3.0);
        a.pickup = AbstractArrow.Pickup.DISALLOWED;
        if (kind == Kind.ESPORA) {
            a.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
            sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 0.8, getZ(), 12, 0.3, 0.3, 0.3, 0.05);
            playSound(SoundEvents.SLIME_SQUISH, 1.0f, 0.8f);
        } else if (kind == Kind.MEDUSA) {
            a.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            sl.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 0.6, getZ(), 12, 0.3, 0.3, 0.3, 0.05);
            playSound(SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 1.0f, 1.4f);
        } else if (kind == Kind.CORREDOR) {
            a.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            a.setCritArrow(true);
            a.setNoGravity(true);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.4, getZ(), 12, 0.2, 0.2, 0.2, 0.15);
            playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5f, 2.0f);
        } else {
            a.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
            a.setCritArrow(true);
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 1.4, getZ(), 8, 0.2, 0.2, 0.2, 0.03);
            playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0f, 1.3f);
        }
        sl.addFreshEntity(a);
    }

    // ------------------------------------------------------------ muerte y botín
    @Override
    public void die(DamageSource src) {
        super.die(src);
        if (level().isClientSide) {
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        if (kind == Kind.BROTE || kind == Kind.ESPORA) {
            AreaEffectCloud c = new AreaEffectCloud(sl, getX(), getY() + 0.2, getZ());
            c.setRadius(kind == Kind.BROTE ? 1.8f : 2.2f);
            c.setDuration(50);
            c.setParticle(ParticleTypes.SPORE_BLOSSOM_AIR);
            c.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
            sl.addFreshEntity(c);
        } else if (kind == Kind.CUERVO || kind == Kind.CULTISTA) {
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.8, getZ(), 18, 0.4, 0.5, 0.4, 0.06);
        } else if (kind.theme == 5) {
            sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.8, getZ(), kind.mini ? 80 : 24, 0.5, 0.8, 0.5, 0.3);
            sl.sendParticles(ParticleTypes.BUBBLE_POP, getX(), getY() + 0.8, getZ(), 12, 0.4, 0.6, 0.4, 0.05);
            sl.playSound(null, blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.HOSTILE, 1.0f, 0.8f);
        } else if (kind.theme == 3) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.8, getZ(), kind.mini ? 80 : 24, 0.5, 0.8, 0.5, 0.3);
            sl.playSound(null, blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 0.8f, 1.6f);
        }
        if (!minion) {
            if (kind.mini) {
                spawnAtLocation(new ItemStack(ModItems.ANCIENT_PAGE.get(), 2 + random.nextInt(3)));
                spawnAtLocation(new ItemStack(kind.theme == 5 ? ModItems.SEA_SCALE.get() : kind.theme == 1 ? ModItems.ROOT_ESSENCE.get() : kind.theme == 3 ? ModItems.LIGHTNING_ESSENCE.get() : ModItems.MIDNIGHT_FEATHER.get(), 1 + random.nextInt(2)));
            } else if (random.nextInt(14) == 0) {
                spawnAtLocation(new ItemStack(ModItems.ANCIENT_PAGE.get()));
            }
            if (kind.theme == 5 && !kind.mini && random.nextInt(100) < 35) {
                spawnAtLocation(new ItemStack(ModItems.SEA_SCALE.get(), 1 + random.nextInt(2)));
            }
            net.minecraft.world.item.Item rare = switch (kind.theme) {
                case 1 -> ModItems.SAP_CORE.get();
                case 2 -> ModItems.CULT_EYE.get();
                case 5 -> ModItems.BLACK_PEARL.get();
                default -> ModItems.THUNDER_CRYSTAL.get();
            };
            int chance = kind.mini ? 40 : (kind == Kind.ESPORA || kind == Kind.CULTISTA || kind == Kind.CORREDOR) ? 8 : 3;
            if (random.nextInt(100) < chance) {
                spawnAtLocation(new ItemStack(rare));
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return switch (kind) {
            case CUERVO -> com.jetvalley.magiaclover.registry.ModSounds.CROW_CAW.get();
            case ENT_MENOR -> SoundEvents.RAVAGER_AMBIENT;
            case CABALLERO -> SoundEvents.WITHER_SKELETON_AMBIENT;
            case CENTINELA -> SoundEvents.IRON_GOLEM_STEP;
            case CORREDOR -> SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
            case ESPORA -> SoundEvents.SLIME_JUMP;
            case TRITON -> SoundEvents.DROWNED_AMBIENT;
            case MEDUSA -> SoundEvents.BUBBLE_COLUMN_BUBBLE_POP;
            case CANGREJO -> SoundEvents.TURTLE_AMBIENT_LAND;
            default -> null;
        };
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return switch (kind) {
            case CUERVO -> SoundEvents.PARROT_HURT;
            case ENT_MENOR -> SoundEvents.AZALEA_LEAVES_BREAK;
            case BROTE, ESPORA -> SoundEvents.GRASS_BREAK;
            case CHISPA, CORREDOR -> SoundEvents.ALLAY_HURT;
            case CENTINELA -> SoundEvents.IRON_GOLEM_HURT;
            case CANGREJO, MEDUSA, TRITON -> SoundEvents.DROWNED_HURT;
            default -> SoundEvents.WITHER_SKELETON_HURT;
        };
    }

    @Override
    protected SoundEvent getDeathSound() {
        return switch (kind) {
            case CUERVO -> SoundEvents.PARROT_DEATH;
            case ENT_MENOR -> SoundEvents.RAVAGER_DEATH;
            case BROTE, ESPORA -> SoundEvents.AZALEA_LEAVES_BREAK;
            case CHISPA, CORREDOR -> SoundEvents.ALLAY_DEATH;
            case CENTINELA -> SoundEvents.IRON_GOLEM_DEATH;
            case CANGREJO, MEDUSA, TRITON -> SoundEvents.DROWNED_DEATH;
            default -> SoundEvents.WITHER_SKELETON_DEATH;
        };
    }

    @Override
    protected float getSoundVolume() {
        return kind.mini ? 1.4f : 0.8f;
    }

    // ------------------------------------------------------------ MagiaBoss (solo minijefes)
    @Override
    public boolean bossActive() {
        return kind.mini && isAlive() && getTarget() != null;
    }

    @Override
    public String bossTitle() {
        return kind.title;
    }

    @Override
    public int bossTheme() {
        return kind.theme == 5 ? 9 : kind.theme;
    }

    @Override
    public int bossPhase() {
        float r = getHealth() / getMaxHealth();
        return r > 0.66f ? 1 : r > 0.33f ? 2 : 3;
    }

    @Override
    public float[] bossMarks() {
        return new float[]{0.66f, 0.33f};
    }

    @Override
    public String bossSubtitle() {
        return kind.theme == 5 ? "Centinela del Templo Sumergido" : kind.theme == 1 ? "Custodio del Jardín Corrupto" : kind.theme == 3 ? "Guardián del Circuito" : "Vasallo de Medianoche";
    }

    // ------------------------------------------------------------ GeckoLib
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        final String id = kind.model;
        controllers.add(new AnimationController<>(this, "move", 5, state -> {
            if (isDeadOrDying()) {
                return state.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + id + ".death"));
            }
            if (state.isMoving() || kind.flying) {
                return state.setAndContinue(RawAnimation.begin().thenLoop("animation." + id + (state.isMoving() ? ".walk" : ".idle")));
            }
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation." + id + ".idle"));
        }));
        AnimationController<DungeonMobEntity> action = new AnimationController<>(this, "action", 2, state -> PlayState.STOP);
        action.triggerableAnim("attack", RawAnimation.begin().then("animation." + id + ".attack", Animation.LoopType.PLAY_ONCE));
        if (kind == Kind.ENT_MENOR || kind == Kind.CABALLERO || kind == Kind.CENTINELA || kind == Kind.TRITON) {
            action.triggerableAnim("summon", RawAnimation.begin().then("animation." + id + ".summon", Animation.LoopType.PLAY_ONCE));
        }
        if (kind == Kind.CABALLERO || kind == Kind.CENTINELA || kind == Kind.TRITON) {
            action.triggerableAnim("charge", RawAnimation.begin().then("animation." + id + ".charge", Animation.LoopType.PLAY_ONCE));
        }
        controllers.add(action);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
