package com.jetvalley.magiaclover.world.village;

import com.jetvalley.magiaclover.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Plano de la Aldea Arcana en coordenadas locales (norte = -z):
 * plaza circular con fuente de maná al centro, la Torre del Mercader al norte, tres casas (oeste, este y sur),
 * dos jardines de cristal, dos estanques y farolas. y = 0 es el nivel del pavimento.
 */
public final class ArcaneVillageLayout {
    /** Radio plano (todo el terreno se allana a esta altura) y ancho de la transición hacia el terreno natural. */
    public static final int R_FLAT = 22;
    public static final int BLEND = 6;
    public static final int R_TOTAL = R_FLAT + BLEND;
    /** Dónde vive el mercader (bloque local sobre el suelo de la torre). */
    public static final BlockPos MERCHANT = new BlockPos(0, 1, -17);
    /** Dónde vive la Escobera: dentro del taller de escobas (casa del este), de cara a la puerta. */
    public static final BlockPos BROOMWRIGHT = new BlockPos(16, 1, 0);

    private final VillageGrid g = new VillageGrid();
    private final RandomSource r;

    private ArcaneVillageLayout(RandomSource r) {
        this.r = r;
    }

    public static java.util.Map<BlockPos, BlockState> build(RandomSource r) {
        ArcaneVillageLayout l = new ArcaneVillageLayout(r);
        l.plaza();
        l.tower();
        l.cottageAt(-15, 0, Rotation.COUNTERCLOCKWISE_90);
        l.workshopAt(15, 0, Rotation.CLOCKWISE_90);
        l.cottageAt(0, 15, Rotation.CLOCKWISE_180);
        l.paths();
        l.crystalGarden(-12, -10);
        l.crystalGarden(12, -10);
        l.pond(-11, 10);
        l.pond(11, 10);
        l.g.fixStairs();
        l.g.fixConnections();
        return l.g.m;
    }

    // ------------------------------------------------------------------ paleta
    private static BlockState planks() {
        return ModBlocks.ARCANE_PLANKS.get().defaultBlockState();
    }

    private static BlockState log(Direction.Axis a) {
        return ModBlocks.ARCANE_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, a);
    }

    private static BlockState stairs(Direction facing) {
        return ModBlocks.ARCANE_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, facing);
    }

    private static BlockState slab(SlabType t) {
        return ModBlocks.ARCANE_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, t);
    }

    private static BlockState st(Block b) {
        return b.defaultBlockState();
    }

    private BlockState brick() {
        float f = r.nextFloat();
        return st(f < 0.7f ? Blocks.STONE_BRICKS : f < 0.88f ? Blocks.MOSSY_STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS);
    }

    private static BlockState lantern(boolean hanging) {
        return st(Blocks.LANTERN).setValue(LanternBlock.HANGING, hanging);
    }

    private static BlockState door(Direction facing, DoubleBlockHalf half) {
        return st(Blocks.WARPED_DOOR).setValue(DoorBlock.FACING, facing).setValue(DoorBlock.HALF, half);
    }

    private static BlockState pane() {
        return st(Blocks.PURPLE_STAINED_GLASS_PANE);
    }

    // ------------------------------------------------------------------ plaza y fuente
    private void plaza() {
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 9.5) {
                    continue;
                }
                BlockState s = brick();
                boolean diag = x == 0 || z == 0 || Math.abs(x) == Math.abs(z);
                if (d > 5.5 && d <= 6.6) {
                    s = diag ? st(Blocks.AMETHYST_BLOCK) : st(Blocks.PURPLE_TERRACOTTA);
                } else if (d > 2.7 && d <= 5.5 && (x == 0 || z == 0)) {
                    s = st(Blocks.PURPLE_TERRACOTTA);
                } else if (d > 8.5 && (x == 0 || z == 0)) {
                    s = st(Blocks.CHISELED_STONE_BRICKS);
                }
                g.set(x, 0, z, s);
                if (d <= 1.7) {
                    g.set(x, 0, z, st(Blocks.WATER));
                    g.set(x, -1, z, st(Blocks.STONE_BRICKS));
                } else if (d <= 2.7) {
                    g.set(x, 0, z, st(Blocks.STONE_BRICKS));
                    g.set(x, 1, z, st(Blocks.STONE_BRICK_SLAB));
                }
            }
        }
        g.set(0, 0, 0, st(Blocks.CHISELED_STONE_BRICKS));
        g.set(0, 1, 0, st(Blocks.CHISELED_STONE_BRICKS));
        g.set(0, 2, 0, ModBlocks.MANA_CRYSTAL.get().defaultBlockState());
        g.set(0, 3, 0, ModBlocks.MANA_CRYSTAL.get().defaultBlockState());
        g.set(0, 4, 0, st(Blocks.AMETHYST_CLUSTER).setValue(AmethystClusterBlock.FACING, Direction.UP));
        // farolas en las esquinas de la plaza
        post(6, 6);
        post(-6, 6);
        post(6, -6);
        post(-6, -6);
    }

    private void post(int x, int z) {
        g.fill(x, 1, z, x, 3, z, log(Direction.Axis.Y));
        g.set(x, 4, z, lantern(false));
    }

    // ------------------------------------------------------------------ caminos
    private void paths() {
        strip(-1, -11, 1, -10);
        strip(-11, -1, -10, 1);
        strip(10, -1, 11, 1);
        strip(-1, 10, 1, 11);
    }

    private void strip(int x1, int z1, int x2, int z2) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                g.set(x, 0, z, st(r.nextInt(3) == 0 ? Blocks.GRAVEL : Blocks.DIRT_PATH));
            }
        }
    }

    // ------------------------------------------------------------------ Torre del Mercader
    private void tower() {
        final int x0 = -4, x1 = 4, z0 = -20, z1 = -12, cz = -16;
        g.fill(x0, 0, z0, x1, 0, z1, planks());
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (x == x0 || x == x1 || z == z0 || z == z1) {
                    g.set(x, 0, z, brick());
                }
            }
        }
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                if (!edge) {
                    continue;
                }
                boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                Direction.Axis beam = (z == z0 || z == z1) ? Direction.Axis.X : Direction.Axis.Z;
                for (int y = 1; y <= 13; y++) {
                    if (corner) {
                        g.set(x, y, z, log(Direction.Axis.Y));
                    } else if (y == 7 || y == 13) {
                        g.set(x, y, z, log(beam));
                    } else if (y <= 2) {
                        g.set(x, y, z, brick());
                    } else {
                        g.set(x, y, z, planks());
                    }
                }
            }
        }
        // suelo del segundo piso (con el hueco de la escalera) y techo
        for (int x = -3; x <= 3; x++) {
            for (int z = -19; z <= -13; z++) {
                boolean hole = x == 3 && z >= -18;
                if (!hole) {
                    g.set(x, 7, z, planks());
                }
                g.set(x, 13, z, planks());
            }
        }
        // escalera de caracol recta pegada a la pared este
        for (int i = 0; i <= 6; i++) {
            int y = 1 + i, z = -13 - i;
            g.set(3, y, z, stairs(Direction.NORTH));
            for (int yy = 1; yy < y; yy++) {
                g.set(3, yy, z, planks());
            }
        }
        // puerta
        g.set(0, 1, z1, door(Direction.NORTH, DoubleBlockHalf.LOWER));
        g.set(0, 2, z1, door(Direction.NORTH, DoubleBlockHalf.UPPER));
        g.set(0, 3, z1, lantern(true));
        // ventanas
        for (int x : new int[]{-2, 2}) {
            g.fill(x, 3, z1, x, 4, z1, pane());
            g.fill(x, 3, z0, x, 4, z0, pane());
        }
        for (int z : new int[]{-18, -16, -14}) {
            g.fill(x0, 3, z, x0, 4, z, pane());
        }
        for (int x : new int[]{-2, 0, 2}) {
            g.fill(x, 9, z1, x, 10, z1, pane());
            g.fill(x, 9, z0, x, 10, z0, pane());
        }
        for (int z : new int[]{-18, -16, -14}) {
            g.fill(x0, 9, z, x0, 10, z, pane());
            g.fill(x1, 9, z, x1, 10, z, pane());
        }
        // planta baja: alfombra, mostrador, estantes, araña de luz
        for (int x = -3; x <= 2; x++) {
            for (int z = -19; z <= -13; z++) {
                g.set(x, 1, z, st(Blocks.PURPLE_CARPET));
            }
        }
        for (int x = -3; x <= 1; x++) {
            g.set(x, 1, -15, planks());
        }
        // mostrador: x = 0 queda libre para ver y hablar con el mercader
        g.set(-3, 2, -15, st(Blocks.BREWING_STAND));
        g.set(-2, 2, -15, st(Blocks.PURPLE_CANDLE).setValue(CandleBlock.LIT, true).setValue(CandleBlock.CANDLES, 3));
        g.set(-1, 2, -15, st(Blocks.LECTERN).setValue(net.minecraft.world.level.block.LecternBlock.FACING, Direction.SOUTH));
        g.set(1, 2, -15, st(Blocks.AMETHYST_CLUSTER).setValue(AmethystClusterBlock.FACING, Direction.UP));
        g.set(-3, 1, -13, st(Blocks.CAULDRON));
        for (int z = -19; z <= -16; z++) {
            g.fill(-3, 1, z, -3, 3, z, st(Blocks.BOOKSHELF));
        }
        for (int x : new int[]{-2, -1, 1, 2}) {
            g.fill(x, 1, -19, x, 2, -19, st(Blocks.BOOKSHELF));
        }
        g.fill(0, 1, -19, 0, 2, -19, planks());
        g.set(0, 3, -19, lantern(false));
        g.fill(0, 5, cz, 0, 5, cz, lantern(true));
        g.set(0, 6, cz, st(Blocks.CHAIN));
        g.set(-3, 5, -13, lantern(true));
        // segundo piso: mesa de encantamiento, estantes, alfombra
        for (int x = -3; x <= 2; x++) {
            for (int z = -19; z <= -13; z++) {
                g.set(x, 8, z, st(Blocks.PURPLE_CARPET));
            }
        }
        g.set(0, 8, cz, st(Blocks.ENCHANTING_TABLE));
        for (int z = -19; z <= -13; z++) {
            g.fill(-3, 8, z, -3, 9, z, st(Blocks.BOOKSHELF));
        }
        for (int x = -2; x <= 2; x++) {
            g.fill(x, 8, -19, x, 9, -19, st(Blocks.BOOKSHELF));
        }
        for (int z = -18; z <= -13; z++) {
            g.set(2, 8, z, st(Blocks.WARPED_FENCE));
        }
        g.set(0, 11, cz, lantern(true));
        g.set(0, 12, cz, st(Blocks.CHAIN));
        // tejado piramidal de escaleras arcanas, con aguja de amatista
        for (int k = 0; k <= 4; k++) {
            int h = 5 - k, y = 14 + k;
            for (int dx = -h; dx <= h; dx++) {
                for (int dz = -h; dz <= h; dz++) {
                    int m = Math.max(Math.abs(dx), Math.abs(dz));
                    if (m < h) {
                        g.set(dx, y, cz + dz, planks());
                    } else {
                        Direction f = Math.abs(dz) == h ? (dz > 0 ? Direction.NORTH : Direction.SOUTH) : (dx > 0 ? Direction.WEST : Direction.EAST);
                        g.set(dx, y, cz + dz, stairs(f));
                    }
                }
            }
        }
        g.set(0, 19, cz, st(Blocks.AMETHYST_BLOCK));
        g.set(0, 20, cz, st(Blocks.AMETHYST_CLUSTER).setValue(AmethystClusterBlock.FACING, Direction.UP));
        g.set(0, 21, cz, st(Blocks.END_ROD));
        g.set(0, 22, cz, st(Blocks.END_ROD));
        // farolas junto a la puerta
        post(-3, -10);
        post(3, -10);
    }

    // ------------------------------------------------------------------ casas
    private void cottageAt(int cx, int cz, Rotation rot) {
        VillageGrid c = new VillageGrid();
        cottage(c, false);
        g.stamp(c, cx, 0, cz, rot);
    }

    /** Taller de escobas: la misma casita pero con escobas en un soporte, un telar, heno y detalles rosas. */
    private void workshopAt(int cx, int cz, Rotation rot) {
        VillageGrid c = new VillageGrid();
        cottage(c, true);
        g.stamp(c, cx, 0, cz, rot);
    }

    /** Casita de 7x7 con la puerta al sur (+z). */
    private void cottage(VillageGrid c, boolean workshop) {
        c.fill(-3, 0, -3, 3, 0, 3, planks());
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                boolean edge = Math.abs(x) == 3 || Math.abs(z) == 3;
                if (!edge) {
                    continue;
                }
                boolean corner = Math.abs(x) == 3 && Math.abs(z) == 3;
                Direction.Axis beam = Math.abs(z) == 3 ? Direction.Axis.X : Direction.Axis.Z;
                for (int y = 1; y <= 4; y++) {
                    if (corner) {
                        c.set(x, y, z, log(Direction.Axis.Y));
                    } else if (y == 4) {
                        c.set(x, y, z, log(beam));
                    } else if (y == 1) {
                        c.set(x, y, z, brick());
                    } else {
                        c.set(x, y, z, planks());
                    }
                }
            }
        }
        c.set(0, 1, 3, door(Direction.NORTH, DoubleBlockHalf.LOWER));
        c.set(0, 2, 3, door(Direction.NORTH, DoubleBlockHalf.UPPER));
        BlockState glass = workshop ? st(Blocks.PINK_STAINED_GLASS_PANE) : pane();
        c.set(-3, 3, 0, glass);
        c.set(3, 3, 0, glass);
        c.set(0, 3, -3, glass);
        c.set(-2, 3, 3, glass);
        c.set(2, 3, 3, glass);
        // techo a dos aguas con el caballete a lo largo de x
        for (int j = 0; j <= 3; j++) {
            int y = 5 + j, zz = 4 - j;
            for (int x = -4; x <= 4; x++) {
                c.set(x, y, zz, stairs(Direction.NORTH));
                c.set(x, y, -zz, stairs(Direction.SOUTH));
            }
            for (int z = -(zz - 1); z <= zz - 1; z++) {
                for (int x = -3; x <= 3; x++) {
                    c.set(x, y, z, planks());
                }
            }
        }
        for (int x = -4; x <= 4; x++) {
            c.set(x, 9, 0, slab(SlabType.BOTTOM));
        }
        // interior
        if (workshop) {
            // cuatro escobas de pie en su soporte (paja abajo, mango arriba), un telar y un caldero de tinte
            for (int x = -2; x <= 1; x++) {
                c.set(x, 1, -2, st(Blocks.HAY_BLOCK));
                c.set(x, 2, -2, st(Blocks.LIGHTNING_ROD));
                c.set(x, 3, -2, st(Blocks.LIGHTNING_ROD));
            }
            c.set(2, 1, -2, st(Blocks.LOOM).setValue(net.minecraft.world.level.block.LoomBlock.FACING, Direction.SOUTH));
            c.set(2, 1, -1, st(Blocks.CAULDRON));
            c.set(-2, 1, 1, st(Blocks.HAY_BLOCK));
            c.set(-2, 1, 2, st(Blocks.HAY_BLOCK));
            c.set(-2, 2, 2, st(Blocks.PINK_CARPET));
            c.fill(-1, 1, 0, 1, 1, 1, st(Blocks.PINK_CARPET));
        } else {
            c.set(-2, 1, -1, st(Blocks.PURPLE_BED).setValue(BedBlock.PART, BedPart.FOOT).setValue(BedBlock.FACING, Direction.NORTH));
            c.set(-2, 1, -2, st(Blocks.PURPLE_BED).setValue(BedBlock.PART, BedPart.HEAD).setValue(BedBlock.FACING, Direction.NORTH));
            c.set(2, 1, -2, st(Blocks.CRAFTING_TABLE));
            c.set(2, 1, -1, st(Blocks.CAULDRON));
            c.fill(0, 1, -2, 1, 2, -2, st(Blocks.BOOKSHELF));
            c.fill(-1, 1, 0, 1, 1, 1, st(Blocks.PURPLE_CARPET));
        }
        c.set(0, 4, 0, lantern(true));
        // farolillos junto a la puerta
        c.fill(2, 1, 4, 2, 2, 4, log(Direction.Axis.Y));
        c.set(2, 3, 4, lantern(false));
        c.fill(-2, 1, 4, -2, 2, 4, log(Direction.Axis.Y));
        c.set(-2, 3, 4, lantern(false));
    }

    // ------------------------------------------------------------------ jardines
    private void crystalGarden(int cx, int cz) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= 2.5) {
                    g.set(cx + x, 0, cz + z, st(Blocks.MOSS_BLOCK));
                    if (d > 0.5 && r.nextFloat() < 0.42f) {
                        g.set(cx + x, 1, cz + z, r.nextFloat() < 0.8f ? ModBlocks.MANA_FLOWER.get().defaultBlockState() : ModBlocks.GLOW_MUSHROOM.get().defaultBlockState());
                    }
                } else if (d <= 3.2) {
                    g.set(cx + x, 0, cz + z, st(Blocks.STONE_BRICKS));
                    g.set(cx + x, 1, cz + z, st(Blocks.STONE_BRICK_SLAB));
                }
            }
        }
        g.set(cx, 1, cz, ModBlocks.MANA_CRYSTAL.get().defaultBlockState());
        g.set(cx, 2, cz, ModBlocks.MANA_CRYSTAL.get().defaultBlockState());
        g.set(cx + 1, 1, cz, ModBlocks.MANA_CRYSTAL.get().defaultBlockState());
        g.set(cx - 1, 1, cz + 1, ModBlocks.MANA_CRYSTAL.get().defaultBlockState());
        g.set(cx, 1, cz - 1, st(Blocks.AMETHYST_CLUSTER).setValue(AmethystClusterBlock.FACING, Direction.UP));
    }

    private void pond(int cx, int cz) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= 1.6) {
                    g.set(cx + x, 0, cz + z, st(Blocks.WATER));
                    g.set(cx + x, -1, cz + z, st(Blocks.STONE_BRICKS));
                } else if (d <= 2.6) {
                    g.set(cx + x, 0, cz + z, st(Blocks.STONE_BRICKS));
                }
            }
        }
        g.set(cx + 1, 1, cz, st(Blocks.LILY_PAD));
        g.set(cx - 1, 1, cz - 1, st(Blocks.LILY_PAD));
        // banco de escaleras arcanas al borde
        g.set(cx, 1, cz + 3, stairs(Direction.NORTH));
        g.set(cx, 0, cz + 3, st(Blocks.STONE_BRICKS));
        g.set(cx - 2, 1, cz - 2, ModBlocks.ARCANE_SAPLING.get().defaultBlockState());
        g.set(cx - 2, 0, cz - 2, st(Blocks.COARSE_DIRT));
        g.set(cx + 2, 1, cz - 2, ModBlocks.MANA_CRYSTAL.get().defaultBlockState());
    }

    public static BlockState leaves() {
        return ModBlocks.ARCANE_LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }
}
