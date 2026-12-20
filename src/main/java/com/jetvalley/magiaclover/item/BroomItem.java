package com.jetvalley.magiaclover.item;

import com.jetvalley.magiaclover.entity.BroomEntity;
import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.CuriosApi;

/** Escoba de vuelo. Se equipa en su ranura de Curios; clic derecho o tecla V para montarla. */
public class BroomItem extends Item {
    public BroomItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            toggle(sp);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    public static boolean has(Player player) {
        if (CuriosApi.getCuriosInventory(player).resolve().map(h -> h.findFirstCurio(ModItems.BROOM.get()).isPresent()).orElse(false)) {
            return true;
        }
        for (ItemStack s : player.getInventory().items) {
            if (s.is(ModItems.BROOM.get())) {
                return true;
            }
        }
        return player.getOffhandItem().is(ModItems.BROOM.get());
    }

    /** Monta o baja de la escoba. */
    public static void toggle(ServerPlayer player) {
        if (player.getVehicle() instanceof BroomEntity) {
            player.stopRiding();
            return;
        }
        var magic = MagicCapability.of(player);
        if (!magic.hasBook() || !magic.broomLearned) {
            player.displayClientMessage(Component.literal("Aún no sabes volar en escoba. Pídele al altar al llegar al nivel 5."), true);
            return;
        }
        if (!has(player)) {
            player.displayClientMessage(Component.literal("No tienes tu escoba. El altar te puede dar otra."), true);
            return;
        }
        if (player.isPassenger() || player.isInWaterOrBubble()) {
            return;
        }
        BroomEntity.summon(player);
        com.jetvalley.magiaclover.network.SpellAnimPacket.send(player, "subir_escoba");
    }
}
