package com.jetvalley.magiaclover.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Collections;
import java.util.UUID;

/**
 * Clon de agua del Espejismo Líquido: una figura con tu forma hecha de corriente. Si te golpean mientras está en pie te
 * disuelves y reapareces en él (lo gestiona WaterSpells). Los monstruos que te persiguen lo toman como señuelo; si lo
 * golpean, se deshace sin más.
 */
public class WaterCloneEntity extends LivingEntity {
    private static final EntityDataAccessor<Integer> MELT = SynchedEntityData.defineId(WaterCloneEntity.class, EntityDataSerializers.INT);
    /** Ticks que dura la figura de pie. */
    public static final int LIFE = 500;
    /** Ticks que tarda en deshacerse. */
    public static final int MELT_TICKS = 14;

    private UUID owner;
    private int lifeTicks = LIFE;

    public WaterCloneEntity(EntityType<? extends WaterCloneEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return LivingEntity.createLivingAttributes().add(Attributes.MAX_HEALTH, 10.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MELT, -1);
    }

    public void setOwner(UUID id) {
        this.owner = id;
    }

    public UUID getOwnerId() {
        return owner;
    }

    /** -1 mientras está entera; después, ticks desde que empezó a deshacerse. */
    public int melt() {
        return entityData.get(MELT);
    }

    public void startMelt() {
        if (melt() < 0) {
            entityData.set(MELT, 0);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        int m = melt();
        if (m >= 0) {
            entityData.set(MELT, m + 1);
            if (m + 1 > MELT_TICKS) {
                discard();
            }
            return;
        }
        if (owner == null) {
            discard();
            return;
        }
        if (--lifeTicks <= 0) {
            startMelt();
            return;
        }
        if (tickCount % 10 == 0) {
            ServerLevel sl = (ServerLevel) level();
            ServerPlayer o = sl.getServer().getPlayerList().getPlayer(owner);
            if (o == null || !o.isAlive() || o.level() != level()) {
                startMelt();
                return;
            }
            // señuelo: quien te perseguía pasa a perseguir al clon
            for (Mob mob : sl.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(16), mm -> mm.getTarget() == o)) {
                if (!(mob instanceof Warden)) {
                    mob.setTarget(this);
                }
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) {
            return false;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (source.getEntity() != null && source.getEntity().getUUID().equals(owner)) {
            return false;
        }
        startMelt();
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public boolean isPickable() {
        return melt() < 0;
    }

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return Collections.emptyList();
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        discard();
    }
}
