package com.jetvalley.magiaclover.registry;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.block.AltarBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, MagiaClover.MODID);

    public static final RegistryObject<Block> ALTAR = BLOCKS.register("altar_grimorios",
            () -> new AltarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(3.5f, 1200.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 8)));

    public static final RegistryObject<Block> MAGIC_SHELF = BLOCKS.register("estanteria_magica",
            () -> new com.jetvalley.magiaclover.block.MagicShelfBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(1.5f)
                    .sound(SoundType.WOOD)
                    .lightLevel(state -> 6)));

    /** Sello mágico que cierra la puerta de la torre mientras dura el combate con el Guardián. */
    public static final RegistryObject<Block> TOWER_SEAL = BLOCKS.register("sello_torre",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(-1.0f, 3600000.0f)
                    .noLootTable()
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 10)));

    /** Portal de las mazmorras: en las ruinas del mundo lleva a la mazmorra, dentro de ella te saca. */
    public static final RegistryObject<Block> DUNGEON_PORTAL = BLOCKS.register("portal_mazmorra",
            () -> new com.jetvalley.magiaclover.block.DungeonPortalBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(-1.0f, 3600000.0f)
                    .noLootTable()
                    .noCollission()
                    .noOcclusion()
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 13)));

    /** Poste dorado con cuerda roja del Casino Carmesí (separa las zonas; solo lo coloca el constructor). */
    public static final RegistryObject<Block> CINTA = BLOCKS.register("cinta",
            () -> new com.jetvalley.magiaclover.block.CintaBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .strength(-1.0f, 3600000.0f)
                    .noLootTable()
                    .noOcclusion()
                    .sound(SoundType.METAL)));

    private ModBlocks() {
    }
}
