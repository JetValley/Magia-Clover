package com.jetvalley.magiaclover.registry;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.item.GrimoireItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MagiaClover.MODID);

    public static final RegistryObject<Item> GRIMOIRE = ITEMS.register("grimorio",
            () -> new GrimoireItem(new Item.Properties().stacksTo(1)));

    /** Funda de cuero (solo se dibuja en el costado del jugador; no está en el creativo). */
    public static final RegistryObject<Item> HOLSTER = ITEMS.register("funda",
            () -> new Item(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> BROOM = ITEMS.register("escoba",
            () -> new com.jetvalley.magiaclover.item.BroomItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> ALTAR_ITEM = ITEMS.register("altar_grimorios",
            () -> new BlockItem(ModBlocks.ALTAR.get(), new Item.Properties()));

    public static final RegistryObject<Item> MAGIC_SHELF_ITEM = ITEMS.register("estanteria_magica",
            () -> new BlockItem(ModBlocks.MAGIC_SHELF.get(), new Item.Properties()));

    private ModItems() {
    }
}
