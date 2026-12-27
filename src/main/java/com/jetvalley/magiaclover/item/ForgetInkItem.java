package com.jetvalley.magiaclover.item;

import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

/** Tinta del Olvido: en el altar duerme tu libro actual y despierta otro (nuevo al azar o uno dormido). */
public class ForgetInkItem extends Item {
    public ForgetInkItem() {
        super(new Item.Properties().rarity(Rarity.EPIC).stacksTo(16));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    /** Con Shift el bloque no recibe el clic, así que el cambio de selección llega por aquí. */
    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (!level.getBlockState(ctx.getClickedPos()).is(ModBlocks.ALTAR.get()) || ctx.getPlayer() == null
                || !ctx.getPlayer().isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && ctx.getPlayer() instanceof ServerPlayer sp) {
            MagicManager.inkCycle(sp);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("item.magiaclover.tinta_olvido.d1").withStyle(ChatFormatting.LIGHT_PURPLE));
        tips.add(Component.translatable("item.magiaclover.tinta_olvido.d2").withStyle(ChatFormatting.GRAY));
        tips.add(Component.translatable("item.magiaclover.tinta_olvido.d3").withStyle(ChatFormatting.GRAY));
    }
}
