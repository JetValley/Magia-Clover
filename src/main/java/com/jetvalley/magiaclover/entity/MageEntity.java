package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.item.GrimoireItem;
import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.magic.spells.MageSpells;
import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Mago errante: un mago como los jugadores que camina (o vuela en escoba) por cualquier bioma con un grimorio al azar.
 * Cuatro niveles: cuanto más fuerte, más raro. Solo detecta a quien lleva el grimorio sacado o está muy cerca.
 */
public class MageEntity extends Monster {
    public enum Tier {
        APRENDIZ("Aprendiz", 26, 0.6f, 70, 1, 12, 0x9AD0FF),
        MAGO("Mago", 52, 0.9f, 55, 2, 30, 0x6FE39A),
        AVANZADO("Mago Avanzado", 110, 1.25f, 42, 3, 70, 0xFFC857),
        ARCHIMAGO("Archimago", 300, 1.6f, 30, 3, 250, 0xFF5E7E);

        public final String label;
        public final int health, interval, spells, xp, color;
        public final float dmg;

        Tier(String label, int health, float dmg, int interval, int spells, int xp, int color) {
            this.label = label;
            this.health = health;
            this.dmg = dmg;
            this.interval = interval;
            this.spells = spells;
            this.xp = xp;
            this.color = color;
        }

        public static Tier byId(int id) {
            return values()[Math.max(0, Math.min(values().length - 1, id))];
        }
    }

    private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(MageEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BOOK = SynchedEntityData.defineId(MageEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> BROOM = SynchedEntityData.defineId(MageEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> CAST = SynchedEntityData.defineId(MageEntity.class, EntityDataSerializers.INT);

    private boolean init;
    private boolean ultUsed;
    private int castCd = 40;
    private double orbit = 0;
    private int strafeDir = 1;
    private final Set<UUID> warned = new HashSet<>();

    public MageEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 26)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FLYING_SPEED, 0.55)
                .add(Attributes.FOLLOW_RANGE, 34)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.2);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(TIER, 0);
        entityData.define(BOOK, 1);
        entityData.define(BROOM, false);
        entityData.define(CAST, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MageCombatGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7) {
            @Override
            public boolean canUse() {
                return !isBroom() && super.canUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> {
            if (!(e instanceof Player p) || p.isCreative() || p.isSpectator()) {
                return false;
            }
            // los magos sienten el maná: te ven si llevas el grimorio sacado o si estás muy cerca
            boolean drawn = MagicCapability.of(p).drawn;
            return drawn || p.distanceToSqr(this) < 10 * 10;
        }));
    }

    // ------------------------------------------------------------------ datos
    public Tier tier() {
        return Tier.byId(entityData.get(TIER));
    }

    public BookType bookType() {
        BookType b = BookType.byId(entityData.get(BOOK));
        return b == null ? BookType.PLANTAS : b;
    }

    public boolean isBroom() {
        return entityData.get(BROOM);
    }

    /** Ticks que quedan de la animación de lanzar un hechizo (para los brazos y el brillo). */
    public int castTicks() {
        return entityData.get(CAST);
    }

    public void setup(Tier tier, BookType book, boolean broom) {
        init = true;
        entityData.set(TIER, tier.ordinal());
        entityData.set(BOOK, book.id);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(tier.health);
        setHealth(tier.health);
        getAttribute(Attributes.ARMOR).setBaseValue(tier.ordinal() * 2);
        this.xpReward = tier.xp;
        setBroom(broom);
        setItemSlot(EquipmentSlot.MAINHAND, GrimoireItem.make(book, tier == Tier.ARCHIMAGO || tier == Tier.AVANZADO ? 4 : 3));
        setDropChance(EquipmentSlot.MAINHAND, 0f);
        setCustomName(Component.literal(tier.label + " · ").append(book.displayName()).withStyle(style -> style.withColor(tier.color)));
        if (tier == Tier.ARCHIMAGO) {
            setPersistenceRequired();
        }
    }

    private void setBroom(boolean broom) {
        entityData.set(BROOM, broom);
        if (broom) {
            this.moveControl = new FlyingMoveControl(this, 20, true);
            this.navigation = new FlyingPathNavigation(this, level());
            setNoGravity(true);
        }
    }

    /** Elige nivel (cuanto más fuerte más raro), libro y escoba al azar. */
    public void randomize() {
        int roll = random.nextInt(100);
        Tier tier = roll < 64 ? Tier.APRENDIZ : roll < 90 ? Tier.MAGO : roll < 98 ? Tier.AVANZADO : Tier.ARCHIMAGO;
        BookType[] books = java.util.Arrays.stream(BookType.values()).filter(BookType::atAltar).toArray(BookType[]::new);
        BookType book = books[random.nextInt(books.length)];
        float broomChance = switch (tier) {
            case APRENDIZ -> 0.05f;
            case MAGO -> 0.2f;
            case AVANZADO -> 0.4f;
            default -> 0.5f;
        };
        setup(tier, book, random.nextFloat() < broomChance);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance diff, MobSpawnType reason, SpawnGroupData data, CompoundTag tag) {
        SpawnGroupData d = super.finalizeSpawn(level, diff, reason, data, tag);
        if (!init) {
            randomize();
        }
        return d;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Tier", entityData.get(TIER));
        tag.putInt("Book", entityData.get(BOOK));
        tag.putBoolean("Broom", isBroom());
        tag.putBoolean("UltUsed", ultUsed);
        tag.putBoolean("Init", init);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Tier") || tag.contains("Book")) {
            BookType book = BookType.byId(tag.contains("Book") ? tag.getInt("Book") : 1);
            setup(Tier.byId(tag.getInt("Tier")), book == null ? BookType.PLANTAS : book, tag.getBoolean("Broom"));
            if (tag.contains("Init") && tag.getBoolean("Init")) {
                // al recargar no se pierde la vida guardada
                setHealth(Math.min(getHealth(), getMaxHealth()));
            }
        }
        ultUsed = tag.getBoolean("UltUsed");
    }

    // ------------------------------------------------------------------ vida
    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            return;
        }
        if (!init) {
            randomize();
        }
        int c = entityData.get(CAST);
        if (c > 0) {
            entityData.set(CAST, c - 1);
        }
        if (tier() == Tier.ARCHIMAGO && tickCount % 3 == 0 && level() instanceof ServerLevel sl) {
            MageSpells.aura(sl, this);
        }
    }

    @Override
    public void setTarget(LivingEntity target) {
        LivingEntity old = getTarget();
        super.setTarget(target);
        if (target instanceof ServerPlayer sp && old != target && warned.add(sp.getUUID())) {
            Tier t = tier();
            sp.displayClientMessage(Component.literal("✦ " + t.label + " (").append(bookType().displayName()).append(Component.literal(") te ha detectado"))
                    .withStyle(style -> style.withColor(t.color)), true);
            if (t == Tier.ARCHIMAGO) {
                sp.connection.send(new ClientboundSetTitlesAnimationPacket(8, 50, 14));
                sp.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Un archimago de ").append(bookType().displayName()).append(Component.literal(" te ha encontrado"))
                        .withStyle(ChatFormatting.GRAY)));
                sp.connection.send(new ClientboundSetTitleTextPacket(Component.literal("✦ ARCHIMAGO ✦").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)));
                level().playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, net.minecraft.sounds.SoundSource.HOSTILE, 1.2f, 1.4f);
            }
        }
    }

    @Override
    public void die(DamageSource source) {
        setNoGravity(false);
        super.die(source);
    }

    @Override
    public boolean causeFallDamage(float dist, float mult, DamageSource src) {
        return !isBroom() && super.causeFallDamage(dist, mult, src);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource src, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(src, looting, recentlyHit);
        if (!recentlyHit) {
            return;
        }
        Tier t = tier();
        int pages = switch (t) {
            case APRENDIZ -> 1 + random.nextInt(2);
            case MAGO -> 2 + random.nextInt(3);
            case AVANZADO -> 3 + random.nextInt(4);
            default -> 6 + random.nextInt(5);
        };
        spawnAtLocation(new ItemStack(ModItems.ANCIENT_PAGE.get(), pages));
        float inkChance = switch (t) {
            case APRENDIZ -> 0f;
            case MAGO -> 0.02f;
            case AVANZADO -> 0.08f;
            default -> 0.35f;
        };
        if (random.nextFloat() < inkChance) {
            spawnAtLocation(new ItemStack(ModItems.FORGET_INK.get()));
        }
        if (t.ordinal() >= 1 && random.nextFloat() < 0.25f) {
            spawnAtLocation(new ItemStack(Items.AMETHYST_SHARD, 1 + random.nextInt(2 + t.ordinal())));
        }
        if (t == Tier.ARCHIMAGO) {
            spawnAtLocation(new ItemStack(Items.EXPERIENCE_BOTTLE, 6 + random.nextInt(8)));
        }
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return tier() != Tier.ARCHIMAGO || dist > 160 * 160;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.EVOKER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) {
        return SoundEvents.EVOKER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.EVOKER_DEATH;
    }

    // ------------------------------------------------------------------ combate
    private final class MageCombatGoal extends Goal {
        MageCombatGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return t != null && t.isAlive();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) {
                return;
            }
            getLookControl().setLookAt(t, 40f, 40f);
            double dist = distanceTo(t);
            if (isBroom()) {
                orbit += 0.035 * strafeDir;
                double r = dist > 20 ? 12 : 9;
                Vec3 want = t.position().add(Math.cos(orbit) * r, 4.5 + Math.sin(tickCount * 0.05) * 1.2, Math.sin(orbit) * r);
                getMoveControl().setWantedPosition(want.x, want.y, want.z, 1.0);
            } else {
                if (dist > 17) {
                    getNavigation().moveTo(t, 1.0);
                } else if (dist < 7) {
                    Vec3 away = position().subtract(t.position()).normalize().scale(8).add(position());
                    getNavigation().moveTo(away.x, away.y, away.z, 1.15);
                } else {
                    getNavigation().stop();
                    if (tickCount % 40 == 0) {
                        strafeDir = random.nextBoolean() ? 1 : -1;
                    }
                    getMoveControl().strafe(0f, 0.45f * strafeDir);
                }
            }
            if (castCd > 0) {
                castCd--;
                return;
            }
            if (dist > 28 || !hasLineOfSight(t)) {
                return;
            }
            Tier tier = tier();
            boolean ult = tier == Tier.ARCHIMAGO && !ultUsed && getHealth() <= getMaxHealth() * 0.5f;
            level().playSound(null, blockPosition(), SoundEvents.EVOKER_CAST_SPELL, net.minecraft.sounds.SoundSource.HOSTILE, 1.0f, 0.9f + random.nextFloat() * 0.3f);
            swing(InteractionHand.MAIN_HAND);
            entityData.set(CAST, ult ? 50 : 12);
            if (ult) {
                ultUsed = true;
                addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 3, false, false));
                MageSpells.ultimate(MageEntity.this, t);
                castCd = 140;
            } else {
                MageSpells.cast(MageEntity.this, t, random.nextInt(tier.spells));
                castCd = tier.interval + random.nextInt(20);
            }
        }
    }
}
