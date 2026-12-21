package com.jetvalley.magiaclover.item;

import com.jetvalley.magiaclover.world.DungeonManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Brújula de Ruinas: indica la dirección y distancia de la ruina de portal más cercana. */
public class RuinCompassItem extends Item {
    public RuinCompassItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel sl) {
            if (sl.dimension() != Level.OVERWORLD) {
                player.displayClientMessage(Component.literal("§7La brújula solo funciona en el mundo exterior."), true);
                return InteractionResultHolder.fail(st);
            }
            DungeonManager.Candidate c = DungeonManager.nearestRuin(sl, player.blockPosition());
            if (c == null) {
                player.displayClientMessage(Component.literal("§7La brújula gira sin rumbo..."), true);
            } else {
                int dx = c.pos().getX() - player.getBlockX();
                int dz = c.pos().getZ() - player.getBlockZ();
                int dist = (int) Math.sqrt((double) dx * dx + (double) dz * dz);
                String[] names = {"E", "SE", "S", "SO", "O", "NO", "N", "NE"};
                double ang = Math.atan2(dz, dx);
                int idx = (int) Math.round(ang / (Math.PI / 4));
                String dir = names[((idx % 8) + 8) % 8];
                String tema = c.theme() == 0 ? "§aRuina del Bosque Dormido" : "§5Ruina de la Noche Larga";
                player.displayClientMessage(Component.literal(tema + " §7a §f" + dist + " §7bloques al §f" + dir), true);
            }
            player.getCooldowns().addCooldown(this, 20);
        }
        return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
    }
}
