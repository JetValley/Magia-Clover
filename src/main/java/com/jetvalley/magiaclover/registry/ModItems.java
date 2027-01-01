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

    // ---- Equipo mágico (v0.23): netherita + páginas en la mesa de herrería ----
    private static net.minecraftforge.registries.RegistryObject<Item> gear(String id, java.util.function.Supplier<Item> s) {
        return ITEMS.register(id, s);
    }

    private static Item.Properties gearProps() {
        return new Item.Properties().fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC);
    }

    public static final RegistryObject<Item> MAGIC_HELMET = gear("magico_helmet",
            () -> new net.minecraft.world.item.ArmorItem(com.jetvalley.magiaclover.item.MagicGear.ARMOR, net.minecraft.world.item.ArmorItem.Type.HELMET, gearProps()));
    public static final RegistryObject<Item> MAGIC_CHESTPLATE = gear("magico_chestplate",
            () -> new net.minecraft.world.item.ArmorItem(com.jetvalley.magiaclover.item.MagicGear.ARMOR, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, gearProps()));
    public static final RegistryObject<Item> MAGIC_LEGGINGS = gear("magico_leggings",
            () -> new net.minecraft.world.item.ArmorItem(com.jetvalley.magiaclover.item.MagicGear.ARMOR, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, gearProps()));
    public static final RegistryObject<Item> MAGIC_BOOTS = gear("magico_boots",
            () -> new net.minecraft.world.item.ArmorItem(com.jetvalley.magiaclover.item.MagicGear.ARMOR, net.minecraft.world.item.ArmorItem.Type.BOOTS, gearProps()));
    public static final RegistryObject<Item> MAGIC_SWORD = gear("magico_sword",
            () -> new net.minecraft.world.item.SwordItem(com.jetvalley.magiaclover.item.MagicGear.TIER, 3, -2.4f, gearProps()));
    public static final RegistryObject<Item> MAGIC_PICKAXE = gear("magico_pickaxe",
            () -> new net.minecraft.world.item.PickaxeItem(com.jetvalley.magiaclover.item.MagicGear.TIER, 1, -2.8f, gearProps()));
    public static final RegistryObject<Item> MAGIC_AXE = gear("magico_axe",
            () -> new net.minecraft.world.item.AxeItem(com.jetvalley.magiaclover.item.MagicGear.TIER, 5.0f, -3.0f, gearProps()));
    public static final RegistryObject<Item> MAGIC_SHOVEL = gear("magico_shovel",
            () -> new net.minecraft.world.item.ShovelItem(com.jetvalley.magiaclover.item.MagicGear.TIER, 1.5f, -3.0f, gearProps()));
    public static final RegistryObject<Item> MAGIC_HOE = gear("magico_hoe",
            () -> new net.minecraft.world.item.HoeItem(com.jetvalley.magiaclover.item.MagicGear.TIER, -5, 0.0f, gearProps()));

    // ---- v0.25: cambio de libro ----
    public static final RegistryObject<Item> ARCANE_LOG_ITEM = ITEMS.register("tronco_arcano",
            () -> new BlockItem(ModBlocks.ARCANE_LOG.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARCANE_LOG_STRIPPED_ITEM = ITEMS.register("tronco_arcano_desbastado",
            () -> new BlockItem(ModBlocks.ARCANE_LOG_STRIPPED.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARCANE_PLANKS_ITEM = ITEMS.register("tablones_arcanos",
            () -> new BlockItem(ModBlocks.ARCANE_PLANKS.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARCANE_STAIRS_ITEM = ITEMS.register("escalera_arcana",
            () -> new BlockItem(ModBlocks.ARCANE_STAIRS.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARCANE_SLAB_ITEM = ITEMS.register("losa_arcana",
            () -> new BlockItem(ModBlocks.ARCANE_SLAB.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARCANE_LEAVES_ITEM = ITEMS.register("hojas_arcanas",
            () -> new BlockItem(ModBlocks.ARCANE_LEAVES.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARCANE_SAPLING_ITEM = ITEMS.register("retono_arcano",
            () -> new BlockItem(ModBlocks.ARCANE_SAPLING.get(), new Item.Properties()));
    public static final RegistryObject<Item> MANA_FLOWER_ITEM = ITEMS.register("flor_de_mana",
            () -> new BlockItem(ModBlocks.MANA_FLOWER.get(), new Item.Properties()));
    public static final RegistryObject<Item> GLOW_MUSHROOM_ITEM = ITEMS.register("hongo_luminico",
            () -> new BlockItem(ModBlocks.GLOW_MUSHROOM.get(), new Item.Properties()));
    public static final RegistryObject<Item> MANA_CRYSTAL_ITEM = ITEMS.register("cristal_de_mana",
            () -> new BlockItem(ModBlocks.MANA_CRYSTAL.get(), new Item.Properties()));
    public static final RegistryObject<Item> MANA_POTION = ITEMS.register("pocion_mana", com.jetvalley.magiaclover.item.ManaPotionItem::new);
    public static final RegistryObject<Item> MERCHANT_EGG = ITEMS.register("mercader_huevo",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.jetvalley.magiaclover.registry.ModEntities.MERCHANT, 0x1F6E78, 0xFFC83C, new Item.Properties()));
    public static final RegistryObject<Item> MAGE_EGG = ITEMS.register("mago_huevo",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.jetvalley.magiaclover.registry.ModEntities.MAGE, 0x6B3FA0, 0xFFC857, new Item.Properties()));
    public static final RegistryObject<Item> FORGET_INK = ITEMS.register("tinta_olvido", com.jetvalley.magiaclover.item.ForgetInkItem::new);

    // ---- v0.30: cosméticos de escoba (pergaminos que solo vende la Escobera) ----
    public static final java.util.Map<String, RegistryObject<Item>> BROOM_COSMETICS = new java.util.LinkedHashMap<>();

    static {
        for (int kind = 0; kind <= 1; kind++) {
            com.jetvalley.magiaclover.magic.BroomCosmetics.Entry[] list = com.jetvalley.magiaclover.magic.BroomCosmetics.list(kind);
            for (int id = 1; id < list.length; id++) {
                final int k = kind;
                final int i = id;
                String key = (kind == com.jetvalley.magiaclover.magic.BroomCosmetics.STYLE ? "escoba_estilo_" : "escoba_estela_") + list[id].key();
                BROOM_COSMETICS.put(key, ITEMS.register(key, () -> new com.jetvalley.magiaclover.item.BroomCosmeticItem(k, i)));
            }
        }
    }

    public static final RegistryObject<Item> BROOMWRIGHT_EGG = ITEMS.register("escobera_huevo",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.jetvalley.magiaclover.registry.ModEntities.BROOMWRIGHT, 0xE86BA8, 0xFFE9A0, new Item.Properties()));

    // ---- v0.24: drops raros, catalizadores y armaduras de mazmorra ----
    private static RegistryObject<Item> simple(String id, net.minecraft.world.item.Rarity r, boolean foil) {
        return ITEMS.register(id, () -> new Item(new Item.Properties().rarity(r)) {
            @Override
            public boolean isFoil(net.minecraft.world.item.ItemStack stack) {
                return foil;
            }
        });
    }

    public static final RegistryObject<Item> SAP_CORE = simple("nucleo_savia", net.minecraft.world.item.Rarity.RARE, false);
    public static final RegistryObject<Item> CULT_EYE = simple("ojo_cultista", net.minecraft.world.item.Rarity.RARE, false);
    public static final RegistryObject<Item> THUNDER_CRYSTAL = simple("cristal_trueno", net.minecraft.world.item.Rarity.RARE, false);
    public static final RegistryObject<Item> CURSE_SHARD = simple("fragmento_maldito", net.minecraft.world.item.Rarity.RARE, false);
    public static final RegistryObject<Item> MARKED_CHIP = simple("ficha_marcada", net.minecraft.world.item.Rarity.RARE, false);

    public static final RegistryObject<Item> SEA_SCALE = simple("escama_marina", net.minecraft.world.item.Rarity.UNCOMMON, false);
    public static final RegistryObject<Item> BLACK_PEARL = simple("perla_negra", net.minecraft.world.item.Rarity.RARE, true);

    public static final java.util.Map<String, RegistryObject<Item>> CATALYSTS = new java.util.LinkedHashMap<>();
    public static final java.util.Map<String, RegistryObject<Item>> DUNGEON_ARMOR = new java.util.LinkedHashMap<>();

    static {
        for (com.jetvalley.magiaclover.item.DungeonSet set : com.jetvalley.magiaclover.item.DungeonSet.values()) {
            CATALYSTS.put(set.id, simple("catalizador_" + set.id, net.minecraft.world.item.Rarity.EPIC, true));
            net.minecraft.world.item.ArmorItem.Type[] types = {net.minecraft.world.item.ArmorItem.Type.HELMET, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE,
                    net.minecraft.world.item.ArmorItem.Type.LEGGINGS, net.minecraft.world.item.ArmorItem.Type.BOOTS};
            for (int i = 0; i < 4; i++) {
                final net.minecraft.world.item.ArmorItem.Type t = types[i];
                DUNGEON_ARMOR.put(set.id + "_" + com.jetvalley.magiaclover.item.DungeonSet.PIECES[i],
                        ITEMS.register(set.id + "_" + com.jetvalley.magiaclover.item.DungeonSet.PIECES[i], () -> new com.jetvalley.magiaclover.item.DungeonArmorItem(set, t)));
            }
        }
    }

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

    /** Reliquia de Noxael (jefe final de Shinjuku): visión nocturna y resistencia leve mientras la llevas. Se ofrece en el altar para evolucionar el libro del Rey Maldito. */
    public static final RegistryObject<Item> NOXAEL_EYE = ITEMS.register("ojo_noxael",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)) {
                @Override
                public boolean isFoil(net.minecraft.world.item.ItemStack stack) {
                    return true;
                }
            });

    /** Reliquia de Mammón (jefe del Casino Carmesí): suerte mientras la llevas. Se ofrece en el altar para evolucionar la Baraja del Bufón. */
    public static final RegistryObject<Item> MAMMON_CHIP = ITEMS.register("ficha_mammon",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)) {
                @Override
                public boolean isFoil(net.minecraft.world.item.ItemStack stack) {
                    return true;
                }
            });

    /** Reliquia del Leviatán del Abismo (jefe del Templo Sumergido): respiras bajo el agua mientras la llevas. Se ofrece en el altar para evolucionar el Grimorio de Agua. */
    public static final RegistryObject<Item> TIDE_PEARL = ITEMS.register("perla_marea",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)) {
                @Override
                public boolean isFoil(net.minecraft.world.item.ItemStack stack) {
                    return true;
                }
            });

    /** Lágrima de la Marea: una de las tres que pide Ilhara (Templo Sumergido, Bosque Arcano, santuario marino). */
    public static final RegistryObject<Item> TIDE_TEAR = simple("lagrima_marea", net.minecraft.world.item.Rarity.EPIC, true);
    /** Cuerno de la Marea Primera: despierta al Dragón en su santuario. Se forja con tres Lágrimas, la Perla de Marea y una Perla Negra. */
    public static final RegistryObject<Item> TIDE_HORN = ITEMS.register("cuerno_marea",
            () -> new com.jetvalley.magiaclover.item.TideHornItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));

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
