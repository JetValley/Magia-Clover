package com.jetvalley.magiaclover.registry;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.item.GrimoireItem;
import com.jetvalley.magiaclover.magic.BookType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MagiaClover.MODID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("principal",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.magiaclover"))
                    .icon(() -> GrimoireItem.make(BookType.PLANTAS, 4))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.ALTAR_ITEM.get());
                        output.accept(ModItems.ANCIENT_PAGE.get());
                        output.accept(ModItems.MAGIC_HELMET.get());
                        output.accept(ModItems.MAGIC_CHESTPLATE.get());
                        output.accept(ModItems.MAGIC_LEGGINGS.get());
                        output.accept(ModItems.MAGIC_BOOTS.get());
                        output.accept(ModItems.MAGIC_SWORD.get());
                        output.accept(ModItems.MAGIC_PICKAXE.get());
                        output.accept(ModItems.MAGIC_AXE.get());
                        output.accept(ModItems.MAGIC_SHOVEL.get());
                        output.accept(ModItems.MAGIC_HOE.get());
                        output.accept(ModItems.FORGET_INK.get());
                        output.accept(ModItems.MAGE_EGG.get());
                        output.accept(ModItems.MERCHANT_EGG.get());
                        output.accept(ModItems.BROOMWRIGHT_EGG.get());
                        ModItems.BROOM_COSMETICS.values().forEach(r -> output.accept(r.get()));
                        output.accept(ModItems.MANA_POTION.get());
                        output.accept(ModItems.ARCANE_LOG_ITEM.get());
                        output.accept(ModItems.ARCANE_LOG_STRIPPED_ITEM.get());
                        output.accept(ModItems.ARCANE_PLANKS_ITEM.get());
                        output.accept(ModItems.ARCANE_STAIRS_ITEM.get());
                        output.accept(ModItems.ARCANE_SLAB_ITEM.get());
                        output.accept(ModItems.ARCANE_LEAVES_ITEM.get());
                        output.accept(ModItems.ARCANE_SAPLING_ITEM.get());
                        output.accept(ModItems.MANA_FLOWER_ITEM.get());
                        output.accept(ModItems.GLOW_MUSHROOM_ITEM.get());
                        output.accept(ModItems.MANA_CRYSTAL_ITEM.get());
                        output.accept(ModItems.SAP_CORE.get());
                        output.accept(ModItems.CULT_EYE.get());
                        output.accept(ModItems.THUNDER_CRYSTAL.get());
                        output.accept(ModItems.CURSE_SHARD.get());
                        output.accept(ModItems.MARKED_CHIP.get());
                        output.accept(ModItems.SEA_SCALE.get());
                        output.accept(ModItems.BLACK_PEARL.get());
                        ModItems.CATALYSTS.values().forEach(r -> output.accept(r.get()));
                        ModItems.DUNGEON_ARMOR.values().forEach(r -> output.accept(r.get()));
                        output.accept(ModItems.RULER_FINGER.get());
                        output.accept(ModItems.BOOKMARK.get());
                        output.accept(ModItems.MAGIC_SHELF_ITEM.get());
                        output.accept(ModItems.BROOM.get());
                        output.accept(ModItems.RUIN_COMPASS.get());
                        output.accept(ModItems.ROOT_ESSENCE.get());
                        output.accept(ModItems.MIDNIGHT_FEATHER.get());
                        output.accept(ModItems.YGGRA_SEED.get());
                        output.accept(ModItems.MORVATH_PLUME.get());
                        output.accept(ModItems.LIGHTNING_ESSENCE.get());
                        output.accept(ModItems.KAIROS_SPARK.get());
                        output.accept(ModItems.NOXAEL_EYE.get());
                        output.accept(ModItems.MAMMON_CHIP.get());
                        output.accept(ModItems.TIDE_PEARL.get());
                        output.accept(ModItems.TIDE_TEAR.get());
                        output.accept(ModItems.TIDE_HORN.get());
                        output.accept(ModItems.DUNGEON_PORTAL_ITEM.get());
                        for (BookType type : BookType.values()) {
                            output.accept(GrimoireItem.make(type, 3));
                            output.accept(GrimoireItem.make(type, 4));
                        }
                    })
                    .build());

    private ModTabs() {
    }
}
