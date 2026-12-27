package com.jetvalley.magiaclover.item;

import com.jetvalley.magiaclover.magic.BroomCosmetics;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Pergamino de cosmético de escoba (estilo o estela). Al usarlo se desbloquea para siempre; solo lo vende la Escobera. */
public class BroomCosmeticItem extends Item {
    private final int kind;
    private final int cosId;

    public BroomCosmeticItem(int kind, int cosId) {
        super(new Item.Properties().stacksTo(16).rarity(kind == BroomCosmetics.STYLE ? Rarity.RARE : Rarity.UNCOMMON));
        this.kind = kind;
        this.cosId = cosId;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            BroomCosmetics.Entry e = BroomCosmetics.list(kind)[cosId];
            if (BroomCosmetics.unlock(sp, kind, cosId)) {
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                level.playSound(null, sp.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.6f);
                sp.displayClientMessage(Component.literal((kind == BroomCosmetics.STYLE ? "Escoba desbloqueada: " : "Estela desbloqueada: ") + e.name()
                        + "  (cámbiala con N)").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            } else {
                sp.displayClientMessage(Component.literal("Ya tienes " + e.name() + ". Guarda el pergamino o regálalo a un amigo.").withStyle(ChatFormatting.GRAY), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, net.minecraft.world.item.TooltipFlag flag) {
        BroomCosmetics.Entry e = BroomCosmetics.list(kind)[cosId];
        tip.add(Component.literal(kind == BroomCosmetics.STYLE ? "Estilo de escoba" : "Estela de escoba").withStyle(ChatFormatting.LIGHT_PURPLE));
        tip.add(Component.literal(e.desc()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Clic derecho: desbloquear para siempre.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
