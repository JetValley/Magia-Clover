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

    private ModBlocks() {
    }
}
