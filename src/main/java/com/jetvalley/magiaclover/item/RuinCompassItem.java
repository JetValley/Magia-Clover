package com.jetvalley.magiaclover.item;

import com.jetvalley.magiaclover.world.DungeonManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import java.util.List;

/**
 * Brújula de Ruinas. Clic derecho: abre un menú para elegir qué ruina de mazmorra buscar.
 * Shift + clic derecho: vuelve a buscar la última elegida.
 */
public class RuinCompassItem extends Item {
    public RuinCompassItem(Properties props) {
        super(props);
    }

    /** Tema buscado guardado en la brújula: -1 cualquiera, 0..4 una mazmorra concreta. */
    public static int target(ItemStack st) {
        CompoundTag t = st.getTag();
        return t != null && t.contains("target") ? t.getInt("target") : -1;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        if (level.isClientSide) {
            if (!player.isShiftKeyDown()) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.jetvalley.magiaclover.client.ClientHooks.openCompass(target(st)));
            }
        } else if (player.isShiftKeyDown() && player instanceof ServerPlayer sp) {
            search(sp, st, target(st));
        }
        return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
    }

    /** Guarda el tema elegido en la brújula y muestra hacia dónde queda la ruina más cercana de ese tema. */
    public static void search(ServerPlayer player, ItemStack st, int theme) {
        if (!(player.level() instanceof ServerLevel sl)) {
            return;
        }
        st.getOrCreateTag().putInt("target", theme);
        if (sl.dimension() != Level.OVERWORLD) {
            player.displayClientMessage(Component.literal("§7La brújula solo funciona en el mundo exterior."), true);
            return;
        }
        if (player.getCooldowns().isOnCooldown(st.getItem())) {
            return;
        }
        DungeonManager.Candidate c = DungeonManager.nearestRuin(sl, player.blockPosition(), theme);
        String wanted = theme < 0 ? "cualquier ruina" : DungeonManager.THEME_NAMES[theme];
        if (c == null) {
            player.displayClientMessage(Component.literal("§7La brújula gira sin rumbo... (" + wanted + "§7)"), true);
        } else {
            int dx = c.pos().getX() - player.getBlockX();
            int dz = c.pos().getZ() - player.getBlockZ();
            int dist = (int) Math.sqrt((double) dx * dx + (double) dz * dz);
            String[] names = {"E", "SE", "S", "SO", "O", "NO", "N", "NE"};
            double ang = Math.atan2(dz, dx);
            int idx = (int) Math.round(ang / (Math.PI / 4));
            String dir = names[((idx % 8) + 8) % 8];
            player.displayClientMessage(Component.literal("Ruina " + DungeonManager.THEME_NAMES[c.theme()] + " §7a §f" + dist + " §7bloques al §f" + dir), true);
        }
        player.getCooldowns().addCooldown(st.getItem(), 20);
    }

    @Override
    public void appendHoverText(ItemStack st, Level level, List<Component> tips, TooltipFlag flag) {
        int t = target(st);
        tips.add(Component.literal("Busca: " + (t < 0 ? "§fcualquier ruina" : DungeonManager.THEME_NAMES[Math.min(t, 4)])).withStyle(ChatFormatting.GRAY));
        tips.add(Component.literal("Clic derecho: elegir ruina · Shift + clic: buscar").withStyle(ChatFormatting.DARK_GRAY));
    }
}
