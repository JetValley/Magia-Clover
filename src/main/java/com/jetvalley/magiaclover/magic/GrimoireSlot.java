package com.jetvalley.magiaclover.magic;

import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

/** El grimorio se equipa en una ranura propia de Curios, como un casco o un escudo. */
public final class GrimoireSlot {
    public static final String SLOT = "grimoire";

    public static boolean isEquipped(Player player) {
        return CuriosApi.getCuriosInventory(player).resolve()
                .map(h -> h.findFirstCurio(ModItems.GRIMOIRE.get()).isPresent()).orElse(false);
    }

    /** Intenta dejar el libro directamente en la ranura; devuelve false si está ocupada. */
    public static boolean equip(Player player, ItemStack stack) {
        return equipIn(player, SLOT, stack);
    }

    public static boolean equipIn(Player player, String slot, ItemStack stack) {
        return CuriosApi.getCuriosInventory(player).resolve().flatMap(h -> h.getStacksHandler(slot)).map(sh -> {
            var stacks = sh.getStacks();
            for (int i = 0; i < stacks.getSlots(); i++) {
                if (stacks.getStackInSlot(i).isEmpty()) {
                    stacks.setStackInSlot(i, stack);
                    return true;
                }
            }
            return false;
        }).orElse(false);
    }

    /** Pone las hojas indicadas en todos los grimorios del jugador (ranura e inventario). */
    public static void setLeaves(Player player, int leaves) {
        CuriosApi.getCuriosInventory(player).resolve()
                .ifPresent(h -> h.findFirstCurio(ModItems.GRIMOIRE.get())
                        .ifPresent(r -> r.stack().getOrCreateTag().putInt("leaves", leaves)));
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(ModItems.GRIMOIRE.get())) {
                stack.getOrCreateTag().putInt("leaves", leaves);
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.is(ModItems.GRIMOIRE.get())) {
                stack.getOrCreateTag().putInt("leaves", leaves);
            }
        }
    }

    private GrimoireSlot() {
    }
}
