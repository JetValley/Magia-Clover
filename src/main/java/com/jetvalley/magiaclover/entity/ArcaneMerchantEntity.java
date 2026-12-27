package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.registry.ModBlocks;
import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.InteractGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

/**
 * Mercader Arcano: vive en la torre de la Aldea Arcana y vende cosas mágicas a cambio de páginas antiguas (las que sueltan los magos errantes).
 * Solo vende ingredientes y decoración: nunca catalizadores, reliquias ni grimorios. Repone sus existencias cada día.
 */
public class ArcaneMerchantEntity extends AbstractVillager {
    private BlockPos home;
    private long lastDay = -1;

    public ArcaneMerchantEntity(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.5)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.45));
        goalSelector.addGoal(9, new InteractGoal(this, Player.class, 3.0f, 1.0f));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0f));
    }

    /** Fija su puesto: se queda tras su mostrador. */
    public void setHome(BlockPos pos) {
        this.home = pos;
        restrictTo(pos, 2);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.VILLAGER_SPAWN_EGG) && isAlive() && !isTrading() && !isBaby()) {
            if (hand == InteractionHand.MAIN_HAND) {
                player.awardStat(Stats.TALKED_TO_VILLAGER);
            }
            if (getOffers().isEmpty()) {
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            if (!level().isClientSide) {
                setTradingPlayer(player);
                openTradingScreen(player, getDisplayName(), 1);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    protected static MerchantOffer offer(ItemLike pay, int payN, ItemLike give, int giveN, int uses, int xp) {
        return new MerchantOffer(new ItemStack(pay, payN), new ItemStack(give, giveN), uses, xp, 0.05f);
    }

    @Override
    protected void updateTrades() {
        MerchantOffers offers = getOffers();
        Item page = ModItems.ANCIENT_PAGE.get();
        offers.add(offer(page, 3, ModItems.MANA_POTION.get(), 1, 12, 4));
        offers.add(offer(page, 2, ModItems.ARCANE_SAPLING_ITEM.get(), 4, 8, 3));
        offers.add(offer(page, 1, ModItems.ARCANE_PLANKS_ITEM.get(), 8, 16, 1));
        offers.add(offer(page, 1, ModItems.ARCANE_LEAVES_ITEM.get(), 6, 16, 1));
        offers.add(offer(page, 1, ModItems.ARCANE_LOG_ITEM.get(), 6, 16, 1));
        offers.add(offer(page, 2, ModItems.GLOW_MUSHROOM_ITEM.get(), 6, 8, 2));
        offers.add(offer(page, 2, ModItems.MANA_FLOWER_ITEM.get(), 4, 8, 2));
        offers.add(offer(page, 3, ModItems.MANA_CRYSTAL_ITEM.get(), 3, 6, 3));
        offers.add(offer(page, 16, ModItems.FORGET_INK.get(), 1, 2, 20));
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        if (offer.shouldRewardExp()) {
            int xp = 3 + random.nextInt(4);
            level().addFreshEntity(new ExperienceOrb(level(), getX(), getY() + 0.5, getZ(), xp));
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && tickCount % 200 == 0) {
            long day = level().getDayTime() / 24000L;
            if (lastDay >= 0 && day != lastDay) {
                getOffers().forEach(MerchantOffer::resetUses);
            }
            lastDay = day;
        }
    }

    /** Los monstruos no lo tocan: es el comerciante de la aldea. */
    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (src.getEntity() instanceof net.minecraft.world.entity.monster.Monster) {
            return false;
        }
        return super.hurt(src, amount);
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("LastDay", lastDay);
        if (home != null) {
            tag.putInt("HomeX", home.getX());
            tag.putInt("HomeY", home.getY());
            tag.putInt("HomeZ", home.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        lastDay = tag.contains("LastDay") ? tag.getLong("LastDay") : -1;
        if (tag.contains("HomeX")) {
            setHome(new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ")));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isTrading() ? SoundEvents.VILLAGER_TRADE : SoundEvents.VILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    @Override
    protected SoundEvent getTradeUpdatedSound(boolean good) {
        return good ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_NO;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }
}
