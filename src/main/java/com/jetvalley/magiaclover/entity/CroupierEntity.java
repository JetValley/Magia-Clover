package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.world.CasinoManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Crupier del Casino Carmesí: PNJ que no ataca. Con clic derecho abre la mesa (blackjack, ruleta, tragamonedas) o,
 * si es el cajero, entrega las fichas y abre el vestíbulo. Siempre mira al jugador que está jugando o al más cercano.
 */
public class CroupierEntity extends Mob {
    public enum Kind {
        NAIPE("croupier_naipe", "Monsieur Naipe", 1.15f),
        DADO("croupier_dado", "Señor Dado", 1.15f),
        CALAVERA("croupier_calavera", "Lord Calavera", 1.15f),
        FICHA("croupier_ficha", "Madame Ficha", 1.15f),
        CAJERO("croupier_cajero", "El Cajero", 1.3f),
        MAQUINA("tragamonedas", "La Tragaperras", 1.6f);

        public final String model, label;
        public final float scale;

        Kind(String model, String label, float scale) {
            this.model = model;
            this.label = label;
            this.scale = scale;
        }
    }

    public static final int A_IDLE = 0, A_DEAL = 1, A_WIN = 2, A_LOSE = 3;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(CroupierEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATION = SynchedEntityData.defineId(CroupierEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANIM = SynchedEntityData.defineId(CroupierEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> BUSY = SynchedEntityData.defineId(CroupierEntity.class, EntityDataSerializers.BOOLEAN);

    public int animT;
    private int lastAnim;
    public UUID user;
    private int reactLeft;

    public CroupierEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        setNoAi(true);
        setInvulnerable(true);
        setPersistenceRequired();
        setNoGravity(false);
        addTag("casino_npc");
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(KIND, 0);
        entityData.define(STATION, -1);
        entityData.define(ANIM, 0);
        entityData.define(BUSY, false);
    }

    public Kind kind() {
        Kind[] k = Kind.values();
        return k[Mth.clamp(entityData.get(KIND), 0, k.length - 1)];
    }

    public int station() {
        return entityData.get(STATION);
    }

    public int anim() {
        return entityData.get(ANIM);
    }

    public boolean busy() {
        return entityData.get(BUSY);
    }

    public void setup(Kind k, int station) {
        entityData.set(KIND, k.ordinal());
        entityData.set(STATION, station);
        setCustomName(net.minecraft.network.chat.Component.literal(k.label));
    }

    public void setBusy(boolean b, UUID who) {
        entityData.set(BUSY, b);
        this.user = b ? who : null;
    }

    /** Reacción breve: celebra una victoria de la casa, se lamenta, reparte. */
    public void react(int a, int ticks) {
        entityData.set(ANIM, a);
        reactLeft = ticks;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ANIM.equals(key)) {
            animT = 0;
        }
    }

    @Override
    public void tick() {
        super.tick();
        animT++;
        if (level().isClientSide) {
            return;
        }
        if (reactLeft > 0 && --reactLeft == 0) {
            entityData.set(ANIM, busy() ? A_DEAL : A_IDLE);
        } else if (reactLeft == 0 && anim() == A_IDLE && busy()) {
            entityData.set(ANIM, A_DEAL);
        } else if (reactLeft == 0 && anim() == A_DEAL && !busy()) {
            entityData.set(ANIM, A_IDLE);
        }
        Player look = null;
        if (user != null) {
            look = level().getPlayerByUUID(user);
        }
        if (look == null && tickCount % 4 == 0) {
            look = level().getNearestPlayer(this, 9);
        } else if (look == null) {
            return;
        }
        if (look != null) {
            Vec3 d = look.getEyePosition().subtract(getEyePosition());
            float yaw = (float) (Mth.atan2(d.z, d.x) * 180 / Math.PI) - 90f;
            float cur = Mth.approachDegrees(getYRot(), yaw, 12f);
            setYRot(cur);
            setYHeadRot(cur);
            setYBodyRot(cur);
            yRotO = cur;
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide && player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND) {
            CasinoManager.interact(sp, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        return src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(src, amount);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", entityData.get(KIND));
        tag.putInt("Station", entityData.get(STATION));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(KIND, tag.getInt("Kind"));
        entityData.set(STATION, tag.getInt("Station"));
        setCustomName(net.minecraft.network.chat.Component.literal(kind().label));
    }
}
