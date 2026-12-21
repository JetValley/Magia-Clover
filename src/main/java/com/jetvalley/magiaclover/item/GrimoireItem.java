package com.jetvalley.magiaclover.item;

import com.jetvalley.magiaclover.client.ClientHooks;
import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import java.util.List;

public class GrimoireItem extends Item {
    public GrimoireItem(Properties properties) {
        super(properties);
    }

    public static ItemStack make(BookType type, int leaves) {
        ItemStack stack = new ItemStack(ModItems.GRIMOIRE.get());
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt("book", type.id);
        tag.putInt("leaves", leaves);
        return stack;
    }

    private static int leavesOf(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 3 : tag.getInt("leaves");
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!com.jetvalley.magiaclover.magic.GrimoireSlot.isEquipped(player)) {
            if (!level.isClientSide) {
                ItemStack copy = held.copy();
                copy.setCount(1);
                if (com.jetvalley.magiaclover.magic.GrimoireSlot.equip(player, copy)) {
                    held.shrink(1);
                    player.displayClientMessage(Component.literal("☘ Grimorio equipado."), true);
                    level.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN,
                            net.minecraft.sounds.SoundSource.PLAYERS, 1f, 1f);
                }
            }
            return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
        }
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientHooks::openGrimoire);
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            BookType type = BookType.byId(tag.getInt("book"));
            if (type != null) {
                tooltip.add(type.displayName());
            }
            tooltip.add(Component.literal("Hojas: " + leavesOf(stack)));
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return leavesOf(stack) >= 4;
    }

    @Override
    public Rarity getRarity(ItemStack stack) {
        return leavesOf(stack) >= 4 ? Rarity.EPIC : Rarity.RARE;
    }
}
