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

    public static final RegistryObject<Item> ANCIENT_PAGE = ITEMS.register("pagina_antigua",
            () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON)));

    /** Reliquia del Archivista: mientras la llevas en el inventario, el maná se regenera un 25% más rápido. */
    public static final RegistryObject<Item> BOOKMARK = ITEMS.register("marcapaginas",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)) {
                @Override
                public boolean isFoil(net.minecraft.world.item.ItemStack stack) {
                    return true;
                }
            });

    /** Dedo del Rey Maldito: se come (Wither 5 s + mareo). 20 comidos desbloquean la Forma Heian. */
    public static final RegistryObject<Item> RULER_FINGER = ITEMS.register("dedo_rey_maldito",
            () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).food(
                    new net.minecraft.world.food.FoodProperties.Builder().nutrition(0).saturationMod(0f).alwaysEat()
                            .effect(() -> new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER, 100, 0), 1.0f)
                            .effect(() -> new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.CONFUSION, 200, 0), 1.0f)
                            .build())) {
                @Override
                public boolean isFoil(net.minecraft.world.item.ItemStack stack) {
                    return true;
                }
            });

    public static final RegistryObject<Item> ROOT_ESSENCE = ITEMS.register("esencia_raiz",
            () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final RegistryObject<Item> MIDNIGHT_FEATHER = ITEMS.register("pluma_medianoche",
            () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));

    public static final RegistryObject<Item> LIGHTNING_ESSENCE = ITEMS.register("esencia_relampago",
            () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));

    /** Reliquia de Kairós: velocidad constante mientras la llevas en el inventario. */
    public static final RegistryObject<Item> KAIROS_SPARK = ITEMS.register("chispa_kairos",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)) {
                @Override
                public boolean isFoil(net.minecraft.world.item.ItemStack stack) {
                    return true;
                }
            });

    /** Reliquia de Yggra: regeneración constante mientras la llevas en el inventario. */
    public static final RegistryObject<Item> YGGRA_SEED = ITEMS.register("semilla_yggra",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)) {
                @Override
                public boolean isFoil(net.minecraft.world.item.ItemStack stack) {
                    return true;
                }
            });

    /** Reliquia de Morvath: pasos ligeros y caída suave mientras la llevas en el inventario. */
    public static final RegistryObject<Item> MORVATH_PLUME = ITEMS.register("pluma_morvath",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)) {
                @Override
                public boolean isFoil(net.minecraft.world.item.ItemStack stack) {
                    return true;
                }
            });

    public static final RegistryObject<Item> RUIN_COMPASS = ITEMS.register("brujula_ruinas",
            () -> new com.jetvalley.magiaclover.item.RuinCompassItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));

    public static final RegistryObject<Item> DUNGEON_PORTAL_ITEM = ITEMS.register("portal_mazmorra",
            () -> new BlockItem(ModBlocks.DUNGEON_PORTAL.get(), new Item.Properties()));

    private ModItems() {
    }
}
