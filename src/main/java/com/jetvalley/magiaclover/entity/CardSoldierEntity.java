package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.magic.MagicUtil;
import com.jetvalley.magiaclover.magic.Party;
import com.jetvalley.magiaclover.network.GambitFxPacket;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Soldado de naipe de la Mano de Póker: una carta con ojos, piernas y guantes blancos que camina sola y ataca.
 * Palo 0 pica (perfora), 1 corazón (cura aliados), 2 diamante (da fichas), 3 trébol (ralentiza), 4 comodín/señuelo.
 * Dorada = Escalera Real: los cuatro efectos a la vez y explota al final.
 */
public class CardSoldierEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> SUIT = SynchedEntityData.defineId(CardSoldierEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GOLD = SynchedEntityData.defineId(CardSoldierEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(CardSoldierEntity.class, EntityDataSerializers.INT);

    private UUID owner;
    private float dmg = 4f;
    private boolean explodes;
    private boolean decoy;
    private float boom = 18f;
    private int hitCd;
    private LivingEntity target;

    public CardSoldierEntity(EntityType<? extends CardSoldierEntity> type, Level level) {
        super(type, level);
        setInvulnerable(true);
        noCulling = true;
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 10.0).add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SUIT, 0);
        entityData.define(GOLD, false);
        entityData.define(LIFE, 80);
    }

    public void setup(ServerPlayer owner, int suit, boolean gold, int life, float dmg, boolean decoy, boolean explodes, float boom) {
        this.owner = owner.getUUID();
        entityData.set(SUIT, suit);
        entityData.set(GOLD, gold);
        entityData.set(LIFE, life);
        this.dmg = dmg;
        this.decoy = decoy;
        this.explodes = explodes;
        this.boom = boom;
    }

    public UUID ownerId() {
        return owner;
    }

    public int suit() {
        return entityData.get(SUIT);
    }

    public boolean gold() {
        return entityData.get(GOLD);
    }

    public int totalLife() {
        return entityData.get(LIFE);
    }

    public boolean isDecoy() {
        return decoy || suit() == 4;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    protected void registerGoals() {
    }

    private ServerPlayer ownerPlayer() {
        return owner != null && level() instanceof ServerLevel sl ? sl.getServer().getPlayerList().getPlayer(owner) : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        ServerPlayer o = ownerPlayer();
        if (o == null || !o.isAlive() || tickCount >= totalLife()) {
            finish(sl, o);
            return;
        }
        if (hitCd > 0) {
            hitCd--;
        }
        if (isDecoy()) {
            getNavigation().stop();
            if (tickCount % 5 == 0) {
                sl.sendParticles(new DustParticleOptions(new Vector3f(1f, 0.3f, 0.4f), 1.1f), getX(), getY() + 0.9, getZ(), 2, 0.3, 0.5, 0.3, 0);
            }
            return;
        }
        if (tickCount % 10 == 1 || target == null || !target.isAlive()) {
            target = pickTarget(sl, o);
        }
        if (target != null) {
            if (tickCount % 5 == 0) {
                getNavigation().moveTo(target, 1.4);
            }
            getLookControl().setLookAt(target, 40f, 40f);
            if (hitCd == 0 && distanceToSqr(target) < 2.6 + target.getBbWidth() * 1.2) {
                strike(sl, o, target);
            }
        } else if (distanceToSqr(o) > 25 && tickCount % 10 == 0) {
            getNavigation().moveTo(o, 1.2);
        } else if (tickCount % 20 == 0) {
            getNavigation().stop();
        }
        healAllies(sl, o);
        if (tickCount % 4 == 0) {
            sl.sendParticles(suitDust(), getX(), getY() + 0.2, getZ(), 1, 0.2, 0.05, 0.2, 0);
        }
    }

    private DustParticleOptions suitDust() {
        if (gold()) {
            return new DustParticleOptions(new Vector3f(1f, 0.82f, 0.2f), 1.0f);
        }
        return switch (suit()) {
            case 1, 2 -> new DustParticleOptions(new Vector3f(1f, 0.2f, 0.3f), 0.9f);
            case 3 -> new DustParticleOptions(new Vector3f(0.4f, 1f, 0.5f), 0.9f);
            default -> new DustParticleOptions(new Vector3f(0.7f, 0.7f, 0.9f), 0.9f);
        };
    }

    private LivingEntity pickTarget(ServerLevel sl, ServerPlayer o) {
        AABB box = getBoundingBox().inflate(22, 8, 22);
        List<LivingEntity> list = sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != this && !(e instanceof CardSoldierEntity)
                && MagicUtil.canHurt(e, o) && e.distanceToSqr(o) < 45 * 45);
        return list.stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    private void strike(ServerLevel sl, ServerPlayer o, LivingEntity t) {
        hitCd = 12;
        float d = dmg * (gold() ? 1.5f : suit() == 0 ? 1.4f : 1f);
        t.invulnerableTime = 0;
        t.hurt(sl.damageSources().indirectMagic(o, o), d);
        sl.sendParticles(ParticleTypes.CRIT, t.getX(), t.getY() + t.getBbHeight() * 0.5, t.getZ(), 4, 0.25, 0.3, 0.25, 0.2);
        sl.playSound(null, t.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.5f, 1.6f + random.nextFloat() * 0.3f);
        if (gold() || suit() == 3) {
            t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
        }
        if ((gold() || suit() == 2) && random.nextFloat() < 0.18f) {
            var m = MagicCapability.of(o);
            m.chips = Math.min(30, m.chips + 1);
            com.jetvalley.magiaclover.magic.MagicManager.sync(o);
            sl.sendParticles(new DustParticleOptions(new Vector3f(1f, 0.82f, 0.2f), 1.3f), getX(), getY() + 1.4, getZ(), 6, 0.2, 0.3, 0.2, 0.05);
        }
        Vec3 push = t.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.25);
        t.setDeltaMovement(t.getDeltaMovement().add(push.x, 0.12, push.z));
        t.hurtMarked = true;
    }

    private void healAllies(ServerLevel sl, ServerPlayer o) {
        if (!(gold() || suit() == 1) || tickCount % 40 != 20) {
            return;
        }
        for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(6, 3, 6))) {
            if (Party.friendly(p, o) && p.getHealth() < p.getMaxHealth()) {
                p.heal(2.0f);
                sl.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 1.9, p.getZ(), 2, 0.25, 0.2, 0.25, 0);
            }
        }
    }

    private void finish(ServerLevel sl, ServerPlayer o) {
        if (explodes && o != null) {
            Vec3 c = position().add(0, 0.8, 0);
            GambitFxPacket.send(sl, c, new GambitFxPacket(GambitFxPacket.POOF, c, Vec3.ZERO, 1.6f, 0, 1, 1));
            sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.1f, 1.5f);
            sl.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 1, 0, 0, 0, 0);
            float r = gold() ? 4.5f : 3.5f;
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r))) {
                if (e != this && MagicUtil.canHurt(e, o) && e.distanceToSqr(c) <= r * r) {
                    e.invulnerableTime = 0;
                    e.hurt(sl.damageSources().indirectMagic(o, o), boom);
                    Vec3 k = e.position().subtract(c).multiply(1, 0, 1).normalize().scale(0.6);
                    e.setDeltaMovement(e.getDeltaMovement().add(k.x, 0.35, k.z));
                    e.hurtMarked = true;
                }
            }
        } else {
            sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.8, getZ(), 6, 0.2, 0.4, 0.2, 0.02);
        }
        discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
