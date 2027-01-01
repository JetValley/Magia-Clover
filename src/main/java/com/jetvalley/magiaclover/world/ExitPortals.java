package com.jetvalley.magiaclover.world;

import com.jetvalley.magiaclover.block.DungeonPortalBlock;
import com.jetvalley.magiaclover.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

/**
 * Salidas de los jefes de mazmorra, una por temática y construidas al vencerlos:
 * Plantas: un arco de raíces vivas que crece del suelo junto a un estanque, con el portal verde dentro.
 * Cuervos: una puerta gótica de pórtico apuntado, cuervos de piedra y un portal violeta bajo una lluvia de plumas.
 * Se desvanecen a los 5 minutos.
 */
public final class ExitPortals {
    private static final int LIFETIME = 6000;
    private static final List<Anim> ANIMS = new ArrayList<>();

    private record Step(int tick, BlockPos pos, BlockState state) {
    }

    private static final class Anim {
        ServerLevel lv;
        int theme;
        BlockPos center;
        List<Step> steps = new ArrayList<>();
        List<BlockPos> placed = new ArrayList<>();
        int idx;
        int age;
        int lastTick;
    }

    private static BlockState b(Block bl) {
        return bl.defaultBlockState();
    }

    private static BlockState leaf(Block bl) {
        return bl.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    public static void spawn(ServerLevel lv, BlockPos arena, int floorY, int theme) {
        Anim a = new Anim();
        a.lv = lv;
        a.theme = theme;
        a.center = new BlockPos(arena.getX(), floorY + 1, arena.getZ() - 15);
        if (theme == 0) {
            planForest(a);
        } else if (theme == 2) {
            planSpeed(a);
        } else if (theme == 4) {
            planCasino(a);
        } else if (theme >= 5) {
            planAbismo(a);
        } else {
            planCrows(a);
        }
        a.steps.sort(Comparator.comparingInt(Step::tick));
        a.lastTick = a.steps.isEmpty() ? 0 : a.steps.get(a.steps.size() - 1).tick();
        ANIMS.add(a);
        lv.playSound(null, a.center, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 3.0f, theme == 0 ? 0.8f : 0.5f);
    }

    private static void add(Anim a, int tick, int dx, int dy, int dz, BlockState s) {
        a.steps.add(new Step(tick, a.center.offset(dx, dy, dz), s));
    }

    /** Cimientos: rellena el área con bloques sólidos (por si el jefe destrozó el suelo) antes de construir encima. */
    private static void baseSlab(Anim a, int rad, int depthZ, BlockState top, BlockState under) {
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad + 3; dz <= depthZ; dz++) {
                if (Math.hypot(dx, dz - 3) > rad - 0.2) {
                    continue;
                }
                add(a, 0, dx, -1, dz, top);
                add(a, 0, dx, -2, dz, under);
                add(a, 0, dx, -3, dz, under);
            }
        }
    }

    // ------------------------------------------------------------------ Plantas
    private static void planForest(Anim a) {
        RandomSource r = a.lv.random;
        BlockState portal = ModBlocks.DUNGEON_PORTAL.get().defaultBlockState().setValue(DungeonPortalBlock.THEME, 0);
        baseSlab(a, 10, 13, b(Blocks.STONE), b(Blocks.DIRT));
        // suelo vivo que se expande desde el centro (el estanque queda hundido y rodeado de tierra)
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -4; dz <= 12; dz++) {
                double d = Math.hypot(dx, dz - 3);
                if (d > 8.8) {
                    continue;
                }
                int t = (int) (d * 3);
                boolean pool = d < 3.2 && dz > 1;
                BlockState f = pool ? b(Blocks.WATER) : (r.nextInt(3) == 0 ? b(Blocks.MOSS_BLOCK) : b(Blocks.PODZOL));
                if (f.is(Blocks.WATER)) {
                    add(a, t, dx, -2, dz, b(Blocks.CLAY));
                    add(a, t + 1, dx, -1, dz, f);
                    if (r.nextInt(3) == 0) {
                        add(a, t + 4, dx, 0, dz, b(Blocks.LILY_PAD));
                    }
                } else {
                    add(a, t, dx, -1, dz, f);
                    if (r.nextInt(3) == 0) {
                        add(a, t + 6, dx, 0, dz, r.nextInt(3) == 0 ? b(Blocks.FLOWERING_AZALEA) : r.nextBoolean() ? b(Blocks.PINK_PETALS) : b(Blocks.FERN));
                    }
                }
            }
        }
        // pilares: raíces retorcidas que crecen hacia arriba
        for (int side : new int[]{-1, 1}) {
            for (int y = 0; y <= 9; y++) {
                int wob = (int) Math.round(Math.sin(y * 0.8 + side) * 0.7);
                int t = 20 + y * 3;
                for (int w = 0; w < 2; w++) {
                    int dx = side * (3 + w) + (y > 6 ? -side * (y - 6) / 2 : 0);
                    BlockState s = r.nextInt(4) == 0 ? b(Blocks.MOSS_BLOCK) : r.nextInt(5) == 0 ? b(Blocks.STRIPPED_DARK_OAK_WOOD) : b(Blocks.DARK_OAK_WOOD);
                    add(a, t + w, dx, y, wob, s);
                    if (y < 4) {
                        add(a, t + w, dx + side, y - 1 + 1, wob + w, y < 2 ? b(Blocks.MANGROVE_ROOTS) : b(Blocks.MOSS_BLOCK));
                    }
                }
                if (y % 3 == 1) {
                    add(a, t + 2, side * 5, y, 1, leaf(Blocks.FLOWERING_AZALEA_LEAVES));
                    add(a, t + 2, side * 5, y + 1, 1, leaf(Blocks.AZALEA_LEAVES));
                    add(a, t + 3, side * 5, y, 2, b(Blocks.SHROOMLIGHT));
                }
            }
        }
        // dintel arqueado
        for (int dx = -4; dx <= 4; dx++) {
            int h = 9 + (4 - Math.abs(dx)) / 2;
            add(a, 55 + Math.abs(dx) * 2, dx, h, 0, b(Blocks.DARK_OAK_WOOD));
            add(a, 56 + Math.abs(dx) * 2, dx, h - 1, 0, b(Blocks.STRIPPED_DARK_OAK_WOOD));
            add(a, 62 + Math.abs(dx), dx, h + 1, 0, leaf(r.nextBoolean() ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.CHERRY_LEAVES));
            add(a, 64 + Math.abs(dx), dx, h + 1, 1, leaf(Blocks.AZALEA_LEAVES));
            add(a, 64 + Math.abs(dx), dx, h + 1, -1, leaf(Blocks.DARK_OAK_LEAVES));
            if (r.nextInt(2) == 0) {
                for (int v = 0; v < 2 + r.nextInt(4); v++) {
                    add(a, 70 + v, dx, h - 2 - v, 1, v == 0 ? b(Blocks.CAVE_VINES_PLANT) : b(Blocks.CAVE_VINES));
                }
            }
        }
        // portal: se llena de abajo hacia arriba
        for (int y = 0; y <= 6; y++) {
            for (int dx = -2; dx <= 2; dx++) {
                add(a, 85 + y * 5, dx, y, 0, portal);
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int y = 0; y <= 7; y++) {
                if (Math.abs(dx) == 3 || y == 7) {
                    add(a, 84, dx, y, 0, y == 7 ? b(Blocks.MOSS_BLOCK) : b(Blocks.DARK_OAK_WOOD));
                }
            }
        }
    }

    // ------------------------------------------------------------------ Godspeed
    private static void planSpeed(Anim a) {
        RandomSource r = a.lv.random;
        BlockState portal = ModBlocks.DUNGEON_PORTAL.get().defaultBlockState().setValue(DungeonPortalBlock.THEME, 2);
        baseSlab(a, 10, 13, b(Blocks.QUARTZ_BRICKS), b(Blocks.WAXED_OXIDIZED_CUT_COPPER));
        // anillo de circuito que se enciende desde el centro
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -6; dz <= 12; dz++) {
                double d = Math.hypot(dx, dz - 3);
                int t = (int) (d * 1.5);
                if (d < 9 && d >= 8) {
                    add(a, t, dx, -1, dz, b(Blocks.LIGHT_BLUE_CONCRETE));
                } else if (d < 6 && d >= 5.2) {
                    add(a, t, dx, -1, dz, b(Blocks.SEA_LANTERN));
                } else if (d < 2.5) {
                    add(a, t, dx, -1, dz, b(Blocks.CHISELED_QUARTZ_BLOCK));
                }
            }
        }
        // dos pilares de rayo y un arco
        for (int side : new int[]{-1, 1}) {
            for (int y = 0; y <= 8; y++) {
                int t = 14 + y * 2;
                add(a, t, side * 3, y, 0, b(y % 4 == 3 ? Blocks.SEA_LANTERN : Blocks.CHISELED_QUARTZ_BLOCK));
                add(a, t, side * 4, y, 0, b(Blocks.WAXED_OXIDIZED_CUT_COPPER));
            }
            add(a, 40, side * 3, 9, 0, b(Blocks.LIGHTNING_ROD));
        }
        for (int dx = -4; dx <= 4; dx++) {
            add(a, 44 + Math.abs(dx), dx, 7, 0, b(Blocks.LIGHT_BLUE_CONCRETE));
            add(a, 44 + Math.abs(dx), dx, 8, 0, b(Blocks.QUARTZ_BRICKS));
        }
        for (int y = 0; y <= 6; y++) {
            for (int dx = -2; dx <= 2; dx++) {
                add(a, 60 + y * 4, dx, y, 0, portal);
            }
        }
        for (int i = 0; i < 6; i++) {
            add(a, 70 + i * 4, r.nextInt(7) - 3, 10, 0, b(Blocks.LIGHTNING_ROD));
        }
    }

    // ------------------------------------------------------------------ Cuervos
    private static void planCrows(Anim a) {
        RandomSource r = a.lv.random;
        BlockState portal = ModBlocks.DUNGEON_PORTAL.get().defaultBlockState().setValue(DungeonPortalBlock.THEME, 1);
        baseSlab(a, 10, 13, b(Blocks.DEEPSLATE_BRICKS), b(Blocks.DEEPSLATE));
        // círculo rúnico en el suelo
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -6; dz <= 12; dz++) {
                double d = Math.hypot(dx, dz - 3);
                int t = (int) (d * 2);
                if (d < 9 && d >= 8) {
                    add(a, t, dx, -1, dz, b(Blocks.CRYING_OBSIDIAN));
                } else if (d < 6 && d >= 5.2) {
                    add(a, t, dx, -1, dz, b(Blocks.POLISHED_BLACKSTONE_BRICKS));
                } else if (d < 2.5) {
                    add(a, t, dx, -1, dz, b(Blocks.POLISHED_BLACKSTONE));
                    if (d > 1.0 && r.nextInt(2) == 0) {
                        add(a, t + 3, dx, 0, dz, b(Blocks.SOUL_TORCH));
                    }
                }
            }
        }
        // pórtico apuntado
        for (int dx = -5; dx <= 5; dx++) {
            int ymax = 13 - Math.abs(dx);
            for (int y = 0; y <= ymax; y++) {
                boolean inPortal = Math.abs(dx) <= 3 && y <= 9 - Math.abs(dx);
                if (inPortal) {
                    continue;
                }
                boolean inner = Math.abs(dx) <= 4 && y <= 10 - Math.abs(dx) + 1;
                int t = 10 + y * 3 + Math.abs(dx);
                BlockState s;
                int k = r.nextInt(10);
                if (inner) {
                    s = k < 5 ? b(Blocks.CRYING_OBSIDIAN) : b(Blocks.POLISHED_BLACKSTONE_BRICKS);
                } else {
                    s = k < 5 ? b(Blocks.DEEPSLATE_BRICKS) : k < 7 ? b(Blocks.POLISHED_DEEPSLATE) : k < 9 ? b(Blocks.CRACKED_DEEPSLATE_BRICKS) : b(Blocks.DEEPSLATE_TILES);
                }
                add(a, t, dx, y, 0, s);
                if (Math.abs(dx) >= 4 && y <= 8) {
                    add(a, t, dx, y, 1, b(Blocks.DEEPSLATE_BRICKS));
                    add(a, t, dx, y, -1, b(Blocks.DEEPSLATE_BRICKS));
                }
            }
        }
        // cuervos de piedra sobre los contrafuertes
        for (int side : new int[]{-1, 1}) {
            int x = side * 5;
            add(a, 70, x, 9, 0, b(Blocks.POLISHED_BLACKSTONE_BRICK_WALL));
            add(a, 71, x, 10, 0, b(Blocks.BLACKSTONE));
            add(a, 72, x, 11, 0, b(Blocks.BLACKSTONE));
            add(a, 73, x, 12, 0, b(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS).setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.SOUTH));
            add(a, 74, x + side, 11, 0, b(Blocks.BLACKSTONE_STAIRS).setValue(net.minecraft.world.level.block.StairBlock.FACING, side > 0 ? Direction.EAST : Direction.WEST).setValue(net.minecraft.world.level.block.StairBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
            add(a, 74, x - side, 11, 0, b(Blocks.BLACKSTONE_STAIRS).setValue(net.minecraft.world.level.block.StairBlock.FACING, side > 0 ? Direction.WEST : Direction.EAST).setValue(net.minecraft.world.level.block.StairBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
            add(a, 75, x, 11, -1, b(Blocks.SOUL_LANTERN));
            add(a, 75, x, 12, 1, b(Blocks.SOUL_LANTERN));
            for (int y = 0; y <= 3; y++) {
                add(a, 60 + y, side * 7, y, 2, b(Blocks.DEEPSLATE_BRICK_WALL));
            }
            add(a, 64, side * 7, 4, 2, b(Blocks.SOUL_LANTERN));
        }
        // clave del arco: ojo de cuervo
        add(a, 78, 0, 13, 0, b(Blocks.SEA_LANTERN));
        add(a, 79, 0, 12, 1, b(Blocks.CRYING_OBSIDIAN));
        // portal que se enciende de abajo hacia arriba
        for (int y = 0; y <= 9; y++) {
            for (int dx = -3; dx <= 3; dx++) {
                if (y <= 9 - Math.abs(dx)) {
                    add(a, 85 + y * 4, dx, y, 0, portal);
                }
            }
        }
    }


    // ------------------------------------------------------------------ Casino Carmesí
    private static void planCasino(Anim a) {
        RandomSource r = a.lv.random;
        BlockState portal = ModBlocks.DUNGEON_PORTAL.get().defaultBlockState().setValue(DungeonPortalBlock.THEME, 4);
        baseSlab(a, 10, 13, b(Blocks.POLISHED_BLACKSTONE), b(Blocks.BLACKSTONE));
        // suelo: damero rojo y negro con anillo dorado
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -6; dz <= 12; dz++) {
                double d = Math.hypot(dx, dz - 3);
                int t = (int) (d * 2);
                if (d < 9 && d >= 8) {
                    add(a, t, dx, -1, dz, b(Blocks.GOLD_BLOCK));
                } else if (d < 8 && d >= 2.5) {
                    add(a, t, dx, -1, dz, ((dx + dz) & 1) == 0 ? b(Blocks.RED_CONCRETE) : b(Blocks.BLACK_CONCRETE));
                } else if (d < 2.5) {
                    add(a, t, dx, -1, dz, b(Blocks.GOLD_BLOCK));
                }
            }
        }
        // arco: columnas doradas, dintel rojo y clave luminosa
        for (int dx = -5; dx <= 5; dx++) {
            for (int y = 0; y <= 11; y++) {
                boolean inPortal = Math.abs(dx) <= 3 && y <= 8;
                if (inPortal) {
                    continue;
                }
                boolean edge = Math.abs(dx) == 5 || y == 11 || (Math.abs(dx) == 4 && (y % 3 == 0)) || (y == 9 && Math.abs(dx) <= 4);
                BlockState s = edge ? b(Blocks.GOLD_BLOCK) : (Math.abs(dx) == 4 ? b(Blocks.RED_NETHER_BRICKS) : r.nextInt(6) == 0 ? b(Blocks.NETHER_BRICKS) : b(Blocks.RED_CONCRETE));
                if (Math.abs(dx) <= 4 && y == 10) {
                    s = ((dx + 8) % 3 == 0) ? b(Blocks.SHROOMLIGHT) : b(Blocks.RED_NETHER_BRICKS);
                }
                add(a, 8 + y * 3 + Math.abs(dx), dx, y, 0, s);
            }
        }
        for (int side : new int[]{-1, 1}) {
            for (int y = 0; y <= 3; y++) {
                add(a, 50 + y, side * 7, y, 2, b(Blocks.GOLD_BLOCK));
            }
            add(a, 54, side * 7, 4, 2, b(Blocks.LANTERN));
        }
        // portal que se enciende de abajo hacia arriba
        for (int y = 0; y <= 8; y++) {
            for (int dx = -3; dx <= 3; dx++) {
                add(a, 70 + y * 4, dx, y, 0, portal);
            }
        }
    }

    // ------------------------------------------------------------------ Templo Sumergido
    private static void planAbismo(Anim a) {
        RandomSource r = a.lv.random;
        BlockState portal = ModBlocks.DUNGEON_PORTAL.get().defaultBlockState().setValue(DungeonPortalBlock.THEME, 5);
        baseSlab(a, 10, 13, b(Blocks.PRISMARINE_BRICKS), b(Blocks.DARK_PRISMARINE));
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -6; dz <= 12; dz++) {
                double d = Math.hypot(dx, dz - 3);
                int t = (int) (d * 2);
                if (d < 9 && d >= 8) {
                    add(a, t, dx, -1, dz, b(Blocks.SEA_LANTERN));
                } else if (d < 8 && d >= 2.5) {
                    add(a, t, dx, -1, dz, ((dx + dz) & 1) == 0 ? b(Blocks.PRISMARINE_BRICKS) : b(Blocks.DARK_PRISMARINE));
                } else if (d < 2.5) {
                    add(a, t, dx, -1, dz, b(Blocks.CHISELED_QUARTZ_BLOCK));
                }
            }
        }
        for (int dx = -5; dx <= 5; dx++) {
            for (int y = 0; y <= 11; y++) {
                boolean inPortal = Math.abs(dx) <= 3 && y <= 8;
                if (inPortal) {
                    continue;
                }
                boolean edge = Math.abs(dx) == 5 || y == 11 || (Math.abs(dx) == 4 && (y % 3 == 0)) || (y == 9 && Math.abs(dx) <= 4);
                BlockState s = edge ? b(Blocks.CHISELED_QUARTZ_BLOCK) : (Math.abs(dx) == 4 ? b(Blocks.PRISMARINE_BRICKS) : r.nextInt(6) == 0 ? b(Blocks.DARK_PRISMARINE) : b(Blocks.PRISMARINE));
                if (Math.abs(dx) <= 4 && y == 10) {
                    s = ((dx + 8) % 3 == 0) ? b(Blocks.SEA_LANTERN) : b(Blocks.WAXED_OXIDIZED_CUT_COPPER);
                }
                add(a, 8 + y * 3 + Math.abs(dx), dx, y, 0, s);
            }
        }
        for (int side : new int[]{-1, 1}) {
            for (int y = 0; y <= 3; y++) {
                add(a, 50 + y, side * 7, y, 2, b(Blocks.PRISMARINE_BRICKS));
            }
            add(a, 54, side * 7, 4, 2, b(Blocks.SEA_LANTERN));
        }
        for (int y = 0; y <= 8; y++) {
            for (int dx = -3; dx <= 3; dx++) {
                add(a, 70 + y * 4, dx, y, 0, portal);
            }
        }
    }

    // ------------------------------------------------------------------ tick
    public static void tick(MinecraftServer server) {
        Iterator<Anim> it = ANIMS.iterator();
        while (it.hasNext()) {
            Anim a = it.next();
            ServerLevel lv = a.lv;
            a.age++;
            while (a.idx < a.steps.size() && a.steps.get(a.idx).tick() <= a.age) {
                Step s = a.steps.get(a.idx++);
                lv.setBlock(s.pos(), s.state(), 2 | 16);
                a.placed.add(s.pos());
                if (a.age % 3 == 0) {
                    lv.sendParticles(a.theme == 0 ? ParticleTypes.HAPPY_VILLAGER : a.theme == 2 ? ParticleTypes.ELECTRIC_SPARK : a.theme >= 5 ? ParticleTypes.BUBBLE_POP : a.theme == 4 ? ParticleTypes.WAX_ON : ParticleTypes.SOUL, s.pos().getX() + 0.5, s.pos().getY() + 0.5, s.pos().getZ() + 0.5, 2, 0.3, 0.3, 0.3, 0.01);
                }
                if (s.state().is(ModBlocks.DUNGEON_PORTAL.get()) && s.pos().getX() == a.center.getX()) {
                    lv.playSound(null, s.pos(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.4f, 0.6f + a.age % 20 * 0.03f);
                }
            }
            if (a.age % 10 == 0 && a.age < a.lastTick) {
                lv.playSound(null, a.center, a.theme == 0 ? SoundEvents.ROOTED_DIRT_BREAK : SoundEvents.DEEPSLATE_BRICKS_PLACE, SoundSource.BLOCKS, 2.0f, 0.5f);
            }
            // ambiente: hojas luminosas o plumas negras cayendo
            if (a.idx > 0 && a.age % 3 == 0) {
                double cx = a.center.getX() + 0.5, cy = a.center.getY(), cz = a.center.getZ() + 0.5;
                if (a.theme == 0) {
                    lv.sendParticles(ParticleTypes.FALLING_SPORE_BLOSSOM, cx + (lv.random.nextDouble() - 0.5) * 8, cy + 9, cz, 2, 0.5, 0.3, 0.5, 0);
                    lv.sendParticles(ParticleTypes.END_ROD, cx + (lv.random.nextDouble() - 0.5) * 4, cy + 1, cz, 1, 0.3, 1.5, 0.2, 0.01);
                } else if (a.theme == 4) {
                    lv.sendParticles(ParticleTypes.WAX_ON, cx + (lv.random.nextDouble() - 0.5) * 9, cy + 1 + lv.random.nextDouble() * 10, cz + (lv.random.nextDouble() - 0.5) * 3, 2, 0.4, 0.4, 0.3, 0.05);
                    lv.sendParticles(ParticleTypes.FIREWORK, cx + (lv.random.nextDouble() - 0.5) * 4, cy + 1, cz, 1, 0.3, 1.5, 0.2, 0.02);
                } else if (a.theme == 2) {
                    lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, cx + (lv.random.nextDouble() - 0.5) * 9, cy + 1 + lv.random.nextDouble() * 8, cz + (lv.random.nextDouble() - 0.5) * 3, 3, 0.4, 0.4, 0.3, 0.2);
                    lv.sendParticles(ParticleTypes.END_ROD, cx + (lv.random.nextDouble() - 0.5) * 4, cy + 1, cz, 1, 0.3, 1.5, 0.2, 0.01);
                } else {
                    lv.sendParticles(ParticleTypes.SQUID_INK, cx + (lv.random.nextDouble() - 0.5) * 9, cy + 13, cz + (lv.random.nextDouble() - 0.5) * 3, 2, 0.4, 0.1, 0.3, 0.01);
                    lv.sendParticles(ParticleTypes.WHITE_ASH, cx + (lv.random.nextDouble() - 0.5) * 9, cy + 12, cz, 3, 0.4, 0.1, 0.3, 0);
                    lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx + (lv.random.nextDouble() - 0.5) * 5, cy + 0.3, cz + 0.5, 1, 0.2, 0.2, 0.2, 0.01);
                }
            }
            if (a.age >= LIFETIME) {
                for (BlockPos p : a.placed) {
                    if (p.getY() < a.center.getY()) {
                        continue; // el suelo y los cimientos se quedan
                    }
                    if (lv.getBlockState(p).is(ModBlocks.DUNGEON_PORTAL.get()) || !lv.getBlockState(p).isAir()) {
                        BlockState cur = lv.getBlockState(p);
                        if (cur.is(Blocks.CHEST)) {
                            continue;
                        }
                        lv.setBlock(p, cur.getFluidState().isEmpty() ? Blocks.AIR.defaultBlockState() : cur, 2 | 16);
                    }
                }
                lv.sendParticles(ParticleTypes.POOF, a.center.getX() + 0.5, a.center.getY() + 5, a.center.getZ() + 0.5, 80, 3, 4, 1, 0.05);
                lv.playSound(null, a.center, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 3.0f, 0.5f);
                it.remove();
            }
        }
    }

    private ExitPortals() {
    }
}
