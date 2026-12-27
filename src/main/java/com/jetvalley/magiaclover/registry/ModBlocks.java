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

    // ------------------------------------------------------------------ Bosque Arcano
    private static boolean never(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.BlockGetter g, net.minecraft.core.BlockPos p) {
        return false;
    }

    private static BlockBehaviour.Properties wood(float strength) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(strength, 3.0f).sound(SoundType.WOOD).ignitedByLava();
    }

    public static final RegistryObject<Block> ARCANE_LOG = BLOCKS.register("tronco_arcano",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(wood(2.0f)) {
                @Override
                public boolean isFlammable(net.minecraft.world.level.block.state.BlockState st, net.minecraft.world.level.BlockGetter lv, net.minecraft.core.BlockPos ps, net.minecraft.core.Direction d) {
                    return true;
                }

                @Override
                public int getFlammability(net.minecraft.world.level.block.state.BlockState st, net.minecraft.world.level.BlockGetter lv, net.minecraft.core.BlockPos ps, net.minecraft.core.Direction d) {
                    return 5;
                }

                @Override
                public int getFireSpreadSpeed(net.minecraft.world.level.block.state.BlockState st, net.minecraft.world.level.BlockGetter lv, net.minecraft.core.BlockPos ps, net.minecraft.core.Direction d) {
                    return 5;
                }
            });
    public static final RegistryObject<Block> ARCANE_LOG_STRIPPED = BLOCKS.register("tronco_arcano_desbastado",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(wood(2.0f)) {
                @Override
                public boolean isFlammable(net.minecraft.world.level.block.state.BlockState st, net.minecraft.world.level.BlockGetter lv, net.minecraft.core.BlockPos ps, net.minecraft.core.Direction d) {
                    return true;
                }

                @Override
                public int getFlammability(net.minecraft.world.level.block.state.BlockState st, net.minecraft.world.level.BlockGetter lv, net.minecraft.core.BlockPos ps, net.minecraft.core.Direction d) {
                    return 5;
                }

                @Override
                public int getFireSpreadSpeed(net.minecraft.world.level.block.state.BlockState st, net.minecraft.world.level.BlockGetter lv, net.minecraft.core.BlockPos ps, net.minecraft.core.Direction d) {
                    return 5;
                }
            });
    public static final RegistryObject<Block> ARCANE_PLANKS = BLOCKS.register("tablones_arcanos",
            () -> new Block(wood(2.0f)) {
                @Override
                public boolean isFlammable(net.minecraft.world.level.block.state.BlockState st, net.minecraft.world.level.BlockGetter lv, net.minecraft.core.BlockPos ps, net.minecraft.core.Direction d) {
                    return true;
                }

                @Override
                public int getFlammability(net.minecraft.world.level.block.state.BlockState st, net.minecraft.world.level.BlockGetter lv, net.minecraft.core.BlockPos ps, net.minecraft.core.Direction d) {
                    return 5;
                }

                @Override
                public int getFireSpreadSpeed(net.minecraft.world.level.block.state.BlockState st, net.minecraft.world.level.BlockGetter lv, net.minecraft.core.BlockPos ps, net.minecraft.core.Direction d) {
                    return 20;
                }
            });
    public static final RegistryObject<Block> ARCANE_STAIRS = BLOCKS.register("escalera_arcana",
            () -> new net.minecraft.world.level.block.StairBlock(() -> ARCANE_PLANKS.get().defaultBlockState(), wood(2.0f)) {
                @Override
                public boolean isFlammable(net.minecraft.world.level.block.state.BlockState st, net.minecraft.world.level.BlockGetter lv, net.minecraft.core.BlockPos ps, net.minecraft.core.Direction d) {
                    return true;
                }

                @Override
                public int getFlammability(net.minecraft.world.level.block.state.BlockState st, net.minecraft.world.level.BlockGetter lv, net.minecraft.core.BlockPos ps, net.minecraft.core.Direction d) {
                    return 5;
                }

                @Override
                public int getFireSpreadSpeed(net.minecraft.world.level.block.state.BlockState st, net.minecraft.world.level.BlockGetter lv, net.minecraft.core.BlockPos ps, net.minecraft.core.Direction d) {
                    return 20;
                }
            });
    public static final RegistryObject<Block> ARCANE_SLAB = BLOCKS.register("losa_arcana",
            () -> new net.minecraft.world.level.block.SlabBlock(wood(2.0f)) {
                @Override
                public boolean isFlammable(net.minecraft.world.level.block.state.BlockState st, net.minecraft.world.level.BlockGetter lv, net.minecraft.core.BlockPos ps, net.minecraft.core.Direction d) {
                    return true;
                }

                @Override
                public int getFlammability(net.minecraft.world.level.block.state.BlockState st, net.minecraft.world.level.BlockGetter lv, net.minecraft.core.BlockPos ps, net.minecraft.core.Direction d) {
                    return 5;
                }

                @Override
                public int getFireSpreadSpeed(net.minecraft.world.level.block.state.BlockState st, net.minecraft.world.level.BlockGetter lv, net.minecraft.core.BlockPos ps, net.minecraft.core.Direction d) {
                    return 20;
                }
            });
    public static final RegistryObject<Block> ARCANE_LEAVES = BLOCKS.register("hojas_arcanas",
            () -> new com.jetvalley.magiaclover.block.ArcaneLeavesBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                    .strength(0.2f).randomTicks().sound(SoundType.AZALEA_LEAVES).noOcclusion().ignitedByLava()
                    .isValidSpawn((s, g, p, t) -> false).isSuffocating(ModBlocks::never).isViewBlocking(ModBlocks::never)
                    .lightLevel(s -> 4).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final RegistryObject<Block> ARCANE_SAPLING = BLOCKS.register("retono_arcano",
            () -> new net.minecraft.world.level.block.SaplingBlock(new com.jetvalley.magiaclover.world.ArcaneTreeGrower(),
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).noCollission().randomTicks().instabreak()
                            .sound(SoundType.GRASS).lightLevel(s -> 3).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final RegistryObject<Block> MANA_FLOWER = BLOCKS.register("flor_de_mana",
            () -> new com.jetvalley.magiaclover.block.ManaFlowerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .noCollission().instabreak().sound(SoundType.GRASS).lightLevel(s -> 9)
                    .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final RegistryObject<Block> GLOW_MUSHROOM = BLOCKS.register("hongo_luminico",
            () -> new com.jetvalley.magiaclover.block.ArcaneMushroomBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE)
                    .noCollission().instabreak().sound(SoundType.FUNGUS).lightLevel(s -> 8)
                    .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final RegistryObject<Block> MANA_CRYSTAL = BLOCKS.register("cristal_de_mana",
            () -> new com.jetvalley.magiaclover.block.ManaCrystalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                    .strength(1.0f).sound(SoundType.AMETHYST_CLUSTER).noOcclusion().lightLevel(s -> 11)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));

    private ModBlocks() {
    }
}
