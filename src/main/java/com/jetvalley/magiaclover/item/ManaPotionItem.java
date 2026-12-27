package com.jetvalley.magiaclover.item;

import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/** Poción de Maná: se bebe con un grimorio y devuelve el 45 % del maná máximo. Devuelve el frasco vacío. */
public class ManaPotionItem extends Item {
    public static final float RESTORE = 0.45f;

    public ManaPotionItem() {
        super(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public SoundEvent getDrinkingSound() {
        return SoundEvents.GENERIC_DRINK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        // el grimorio se comprueba en el servidor al terminar de beber (el cliente no tiene la capacidad sincronizada)
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer sp) {
            PlayerMagic magic = MagicCapability.of(sp);
            if (!magic.hasBook()) {
                sp.displayClientMessage(Component.literal("Necesitas un grimorio para aprovechar el maná.").withStyle(ChatFormatting.GRAY), true);
                return stack;
            }
            magic.mana = Math.min(magic.maxMana(), magic.mana + magic.maxMana() * RESTORE);
            MagicManager.sync(sp);
            sp.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
            net.minecraft.advancements.CriteriaTriggers.CONSUME_ITEM.trigger(sp, stack);
        }
        if (entity instanceof Player p && p.getAbilities().instabuild) {
            return stack;
        }
        stack.shrink(1);
        if (stack.isEmpty()) {
            return new ItemStack(Items.GLASS_BOTTLE);
        }
        if (entity instanceof Player p) {
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (!p.getInventory().add(bottle)) {
                p.drop(bottle, false);
            }
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.magiaclover.pocion_mana.d1").withStyle(ChatFormatting.AQUA));
        tip.add(Component.translatable("item.magiaclover.pocion_mana.d2").withStyle(ChatFormatting.GRAY));
    }
}
