package com.jetvalley.magiaclover.world;

import com.jetvalley.magiaclover.block.DungeonPortalBlock;
import com.jetvalley.magiaclover.registry.ModBlocks;
import com.jetvalley.magiaclover.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Ruina del Portal: plataforma con arco, pilares rotos y una aguja luminosa que se ve desde lejos. */
public final class RuinBuilder {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    /** Cintas separadoras alrededor del portal del casino. */
    private static final class CintaBlockHelper {
        static void ribbonAround(ServerLevel lv, int x, int y, int z) {
            var cinta = (com.jetvalley.magiaclover.block.CintaBlock) ModBlocks.CINTA.get();
            for (int side : new int[]{-1, 1}) {
                for (int k = 0; k <= 6; k++) {
                    int zz = z + 3 + k;
                    int xx = x + side * 4;
                    lv.setBlock(new BlockPos(xx, y, zz), k % 2 == 0 ? cinta.post(k > 0, false, k < 6, false) : cinta.rope(false), 2 | 16 | 32);
                }
            }
        }
    }

    private RuinBuilder() {
    }

    private static void set(ServerLevel lv, int x, int y, int z, BlockState s) {
        lv.setBlock(new BlockPos(x, y, z), s, 2 | 16 | 32);
    }

    public static boolean build(ServerLevel lv, int x, int z, int theme) {
        lv.getChunk(x >> 4, z >> 4);
        int y = Integer.MIN_VALUE;
        for (int dx = -6; dx <= 6; dx += 6) {
            for (int dz = -6; dz <= 6; dz += 6) {
                lv.getChunk((x + dx) >> 4, (z + dz) >> 4);
                y = Math.max(y, lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz));
            }
        }
        BlockState below = lv.getBlockState(new BlockPos(x, y - 1, z));
        if (!below.getFluidState().isEmpty()) {
            return false;
        }
        return buildAt(lv, x, y, z, theme, true);
    }

    /** y = nivel del primer bloque de aire sobre el suelo. */
    public static boolean buildAt(ServerLevel lv, int x, int y, int z, int theme, boolean register) {
        RandomSource r = RandomSource.create(x * 31L + z * 17L);
        boolean plants = theme == 0;
        boolean spd = theme == 2;
        boolean shin = theme == 3;
        boolean casino = theme == 4;
        boolean sea = theme == 5;
        BlockState base = sea ? Blocks.PRISMARINE_BRICKS.defaultBlockState() : casino ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : shin ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : spd ? Blocks.QUARTZ_BRICKS.defaultBlockState() : plants ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState base2 = sea ? Blocks.PRISMARINE.defaultBlockState() : casino ? Blocks.RED_NETHER_BRICKS.defaultBlockState() : shin ? Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState() : spd ? Blocks.WAXED_WEATHERED_CUT_COPPER.defaultBlockState() : plants ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState base3 = sea ? Blocks.DARK_PRISMARINE.defaultBlockState() : casino ? Blocks.BLACKSTONE.defaultBlockState() : shin ? Blocks.DEEPSLATE.defaultBlockState() : spd ? Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState() : plants ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
        BlockState pillar = sea ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : casino ? Blocks.GILDED_BLACKSTONE.defaultBlockState() : shin ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : spd ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : plants ? Blocks.DARK_OAK_LOG.defaultBlockState() : Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
        BlockState trim = sea ? Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState() : casino ? Blocks.GOLD_BLOCK.defaultBlockState() : shin ? Blocks.MAGENTA_GLAZED_TERRACOTTA.defaultBlockState() : spd ? Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState() : plants ? Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState() : Blocks.CRYING_OBSIDIAN.defaultBlockState();
        BlockState glow = sea ? Blocks.SEA_LANTERN.defaultBlockState() : casino ? Blocks.SHROOMLIGHT.defaultBlockState() : shin ? Blocks.SEA_LANTERN.defaultBlockState() : spd ? Blocks.SEA_LANTERN.defaultBlockState() : plants ? Blocks.SHROOMLIGHT.defaultBlockState() : Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
        int R = 9;
        for (int dx = -R; dx <= R; dx++) {
            for (int dz = -R; dz <= R + 3; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > R + 0.4 && !(dz > R - 1 && Math.abs(dx) <= 2)) {
                    continue;
                }
                for (int yy = y - 7; yy < y - 1; yy++) {
                    if (lv.getBlockState(new BlockPos(x + dx, yy, z + dz)).isAir() || !lv.getBlockState(new BlockPos(x + dx, yy, z + dz)).getFluidState().isEmpty() || yy > y - 4) {
                        set(lv, x + dx, yy, z + dz, base3);
                    }
                }
                BlockState top = d < 3 ? trim : (r.nextInt(5) == 0 ? base2 : (d > 6 && r.nextInt(3) == 0 ? base3 : base));
                if (casino && d >= 3) {
                    top = d >= 8.2 ? Blocks.GOLD_BLOCK.defaultBlockState() : (((dx + dz) & 1) == 0 ? Blocks.BLACK_CONCRETE.defaultBlockState() : Blocks.RED_CONCRETE.defaultBlockState());
                } else if (shin && d >= 8.2) {
                    top = Blocks.CRIMSON_PLANKS.defaultBlockState();
                }
                set(lv, x + dx, y - 1, z + dz, top);
                for (int yy = y; yy <= y + 22; yy++) {
                    if (d <= R + 0.4) {
                        BlockPos bp = new BlockPos(x + dx, yy, z + dz);
                        if (!lv.getBlockState(bp).isAir()) {
                            set(lv, x + dx, yy, z + dz, AIR);
                        }
                    }
                }
                if (d > 2 && d < R && r.nextInt(5) == 0 && !casino) {
                    set(lv, x + dx, y, z + dz, sea ? (r.nextBoolean() ? Blocks.CYAN_CARPET.defaultBlockState() : Blocks.PRISMARINE_SLAB.defaultBlockState()) : spd ? (r.nextBoolean() ? Blocks.LIGHT_BLUE_CARPET.defaultBlockState() : Blocks.LIGHTNING_ROD.defaultBlockState()) : plants ? (r.nextBoolean() ? Blocks.MOSS_CARPET.defaultBlockState() : Blocks.AZALEA.defaultBlockState()) : (r.nextBoolean() ? Blocks.BONE_BLOCK.defaultBlockState() : Blocks.BLACK_CARPET.defaultBlockState()));
                }
            }
        }
        if (shin) {
            shrineRuin(lv, x, y, z, r, trim);
        } else if (casino) {
            casinoRuin(lv, x, y, z, r);
        } else {
            // pilares rotos en anillo
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 + 0.3;
                int px = x + (int) Math.round(Math.cos(a) * 7.2), pz = z + (int) Math.round(Math.sin(a) * 7.2);
                int h = 2 + r.nextInt(6);
                for (int yy = 0; yy < h; yy++) {
                    set(lv, px, y + yy, pz, yy == 0 ? trim : pillar);
                }
                if (r.nextBoolean()) {
                    set(lv, px, y + h, pz, sea ? Blocks.SEA_LANTERN.defaultBlockState() : spd ? Blocks.LIGHTNING_ROD.defaultBlockState() : plants ? Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true) : Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.LIT, true));
                }
            }
            // arco del portal (plano X, mira al sur)
            for (int yy = 0; yy <= 7; yy++) {
                for (int sx : new int[]{-3, -2, 2, 3}) {
                    set(lv, x + sx, y + yy, z, yy == 0 || yy >= 6 ? trim : pillar);
                }
            }
            for (int dx = -3; dx <= 3; dx++) {
                set(lv, x + dx, y + 6, z, trim);
                set(lv, x + dx, y + 7, z, base);
            }
            set(lv, x, y + 8, z, glow);
            set(lv, x - 3, y + 8, z, glow);
            set(lv, x + 3, y + 8, z, glow);
            for (int dx = -1; dx <= 1; dx++) {
                for (int yy = 0; yy <= 5; yy++) {
                    set(lv, x + dx, y + yy, z, yy == 5 ? trim : ModBlocks.DUNGEON_PORTAL.get().defaultBlockState().setValue(DungeonPortalBlock.THEME, theme));
                }
            }
            // aguja luminosa detrás
            int sz = z - 4;
            for (int yy = 0; yy < 22; yy++) {
                int w = yy < 8 ? 1 : yy < 15 ? 1 : 0;
                for (int dx = -w; dx <= w; dx++) {
                    for (int dz = -w; dz <= w; dz++) {
                        set(lv, x + dx, y + yy, sz + dz, yy % 6 == 5 ? glow : (r.nextInt(6) == 0 ? base2 : pillar));
                    }
                }
            }
            set(lv, x, y + 22, sz, glow);
            set(lv, x, y + 23, sz, spd ? Blocks.LIGHTNING_ROD.defaultBlockState() : plants ? Blocks.LANTERN.defaultBlockState() : Blocks.SOUL_LANTERN.defaultBlockState());
            // escalones al frente y linternas
            for (int dx = -2; dx <= 2; dx++) {
                set(lv, x + dx, y - 1, z + 10, base);
                set(lv, x + dx, y - 2, z + 10, base3);
            }
            set(lv, x - 3, y, z + 4, plants ? Blocks.LANTERN.defaultBlockState() : Blocks.SOUL_LANTERN.defaultBlockState());
            set(lv, x + 3, y, z + 4, plants ? Blocks.LANTERN.defaultBlockState() : Blocks.SOUL_LANTERN.defaultBlockState());
        }
        if (shin || casino) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int yy = 0; yy <= 5; yy++) {
                    set(lv, x + dx, y + yy, z, yy == 5 ? trim : ModBlocks.DUNGEON_PORTAL.get().defaultBlockState().setValue(DungeonPortalBlock.THEME, theme));
                }
            }
        }
        if (sea) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = 3; dz <= 7; dz++) {
                    boolean inner = Math.abs(dx) <= 2 && dz >= 4 && dz <= 6;
                    set(lv, x + dx, y - 2, z + dz, Blocks.DARK_PRISMARINE.defaultBlockState());
                    set(lv, x + dx, y - 1, z + dz, inner ? Blocks.WATER.defaultBlockState() : Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
                    if (inner) {
                        set(lv, x + dx, y, z + dz, AIR);
                    }
                }
            }
            set(lv, x, y - 2, z + 5, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
            set(lv, x, y - 1, z + 5, Blocks.CRYING_OBSIDIAN.defaultBlockState());
            set(lv, x, y, z + 5, Blocks.SEA_LANTERN.defaultBlockState());
        }
        // cofre escondido detrás del arco
        BlockPos cp = new BlockPos(x + 5, y, z - 3);
        lv.setBlock(cp, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST), 3);
        DungeonManager.fillLoot(lv, cp, theme, 1, r);
        // el casino no tiene guardianes: solo cintas doradas y faroles
        if (casino) {
            CintaBlockHelper.ribbonAround(lv, x, y, z);
        }
        // guardianes de la ruina
        if (shin) {
            var sp = new com.jetvalley.magiaclover.entity.CurseEntity.Species[]{com.jetvalley.magiaclover.entity.CurseEntity.Species.ENCORVADO, com.jetvalley.magiaclover.entity.CurseEntity.Species.PELUDO};
            for (int i = 0; i < 2; i++) {
                var cur = ModEntities.CURSES.get(ModEntities.curseName(sp[i], com.jetvalley.magiaclover.entity.CurseEntity.Tier.COMUN)).get().create(lv);
                if (cur != null) {
                    cur.moveTo(x + (i == 0 ? -5 : 5) + 0.5, y, z + 6.5, r.nextFloat() * 360, 0);
                    cur.setPersistenceRequired();
                    lv.addFreshEntity(cur);
                }
            }
        }
        for (int i = 0; i < 2 && !casino && !shin; i++) {
            var type = (sea ? (i == 0 ? ModEntities.CANGREJO : ModEntities.MEDUSA) : spd ? (i == 0 ? ModEntities.CHISPA : ModEntities.CORREDOR) : plants ? (i == 0 ? ModEntities.BROTE : ModEntities.ESPORA) : (i == 0 ? ModEntities.CULTISTA : ModEntities.CUERVO)).get();
            var m = type.create(lv);
            if (m != null) {
                m.moveTo(x + (i == 0 ? -5 : 5) + 0.5, y + (m.kind.flying ? 2 : 0), z + 6.5, r.nextFloat() * 360, 0);
                m.setPersistenceRequired();
                m.finalizeSpawn(lv, lv.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.STRUCTURE, null, null);
                lv.addFreshEntity(m);
            }
        }
        if (register) {
            DungeonData d = DungeonData.get(lv.getServer());
            DungeonData.Ruin ruin = new DungeonData.Ruin();
            ruin.pos = new BlockPos(x, y, z);
            ruin.theme = theme;
            d.ruins.add(ruin);
            d.setDirty();
        }
        return true;
    }

    private static BlockState axis(net.minecraft.world.level.block.Block b, Direction.Axis ax) {
        return b.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, ax);
    }

    private static BlockState hangingLantern() {
        return Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true);
    }

    /** Un torii: dos pilares rojos, viga baja, viga alta y tejadillo negro con las puntas levantadas. */
    private static void torii(ServerLevel lv, int x, int y, int z, int half, int h) {
        BlockState red = axis(Blocks.STRIPPED_CRIMSON_STEM, Direction.Axis.Y);
        BlockState beamX = axis(Blocks.STRIPPED_CRIMSON_STEM, Direction.Axis.X);
        BlockState black = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
        for (int sx : new int[]{-half, half}) {
            set(lv, x + sx, y, z, black);
            for (int yy = 1; yy <= h; yy++) {
                set(lv, x + sx, y + yy, z, red);
            }
        }
        for (int dx = -half - 1; dx <= half + 1; dx++) {
            set(lv, x + dx, y + h - 1, z, beamX);
        }
        for (int dx = -half - 2; dx <= half + 2; dx++) {
            set(lv, x + dx, y + h + 1, z, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            set(lv, x + dx, y + h, z, Math.abs(dx) <= half + 1 ? Blocks.CRIMSON_PLANKS.defaultBlockState() : AIR);
        }
        for (int sx : new int[]{-half - 2, half + 2}) {
            set(lv, x + sx, y + h + 2, z, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState());
        }
        set(lv, x - half + 1, y + h - 2, z, hangingLantern());
        set(lv, x + half - 1, y + h - 2, z, hangingLantern());
    }

    /** Ruina de Shinjuku (Rey Maldito): senda de torii rojos, templo con tejado de pizarra y una aguja maldita. */
    private static void shrineRuin(ServerLevel lv, int x, int y, int z, RandomSource r, BlockState trim) {
        // senda de alfombra roja hasta el portal
        for (int dz = 1; dz <= 10; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                set(lv, x + dx, y, z + dz, Blocks.RED_CARPET.defaultBlockState());
            }
        }
        // torii grande alrededor del portal y dos pequeños que se alejan por la senda
        torii(lv, x, y, z, 4, 8);
        torii(lv, x, y, z + 5, 3, 6);
        torii(lv, x, y, z + 9, 2, 5);
        // linternas de piedra
        for (int sx : new int[]{-5, 5}) {
            for (int dz : new int[]{3, 7}) {
                BlockState wall = Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState();
                set(lv, x + sx, y, z + dz, wall);
                set(lv, x + sx, y + 1, z + dz, wall);
                set(lv, x + sx, y + 2, z + dz, Blocks.LANTERN.defaultBlockState());
                set(lv, x + sx, y + 3, z + dz, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState());
            }
        }
        // templo en ruinas detrás del portal
        BlockState red = axis(Blocks.STRIPPED_CRIMSON_STEM, Direction.Axis.Y);
        for (int sx : new int[]{-4, 4}) {
            for (int dz : new int[]{-5, -8}) {
                for (int yy = 0; yy <= 3; yy++) {
                    set(lv, x + sx, y + yy, z + dz, yy == 0 ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : red);
                }
                if (r.nextBoolean()) {
                    set(lv, x + sx, y + 4, z + dz, Blocks.WITHER_SKELETON_SKULL.defaultBlockState());
                }
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int yy = 0; yy <= 3; yy++) {
                if (r.nextInt(5) != 0) {
                    set(lv, x + dx, y + yy, z - 8, yy == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState());
                }
            }
        }
        for (int dz = -7; dz <= -6; dz++) {
            for (int sx : new int[]{-4, 4}) {
                for (int yy = 0; yy <= 2; yy++) {
                    if (r.nextInt(3) != 0) {
                        set(lv, x + sx, y + yy, z + dz, Blocks.BLACKSTONE.defaultBlockState());
                    }
                }
            }
        }
        // altar sellado con un dedo maldito
        set(lv, x, y, z - 7, Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
        set(lv, x, y + 1, z - 7, Blocks.WITHER_SKELETON_SKULL.defaultBlockState());
        set(lv, x - 2, y, z - 6, Blocks.SOUL_LANTERN.defaultBlockState());
        set(lv, x + 2, y, z - 6, Blocks.SOUL_LANTERN.defaultBlockState());
        // tejado de pizarra
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -9; dz <= -4; dz++) {
                if (r.nextInt(7) != 0) {
                    set(lv, x + dx, y + 4, z + dz, Blocks.DEEPSLATE_TILES.defaultBlockState());
                }
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -8; dz <= -5; dz++) {
                set(lv, x + dx, y + 5, z + dz, Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState());
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            set(lv, x + dx, y + 6, z - 6, Blocks.DEEPSLATE_TILES.defaultBlockState());
            set(lv, x + dx, y + 6, z - 7, Blocks.DEEPSLATE_TILES.defaultBlockState());
        }
        // aguja maldita que se ve desde lejos
        for (int yy = 7; yy < 24; yy++) {
            set(lv, x, y + yy, z - 6, yy % 6 == 5 ? Blocks.MAGENTA_GLAZED_TERRACOTTA.defaultBlockState() : (yy % 3 == 0 ? Blocks.CRIMSON_PLANKS.defaultBlockState() : Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState()));
        }
        set(lv, x, y + 24, z - 6, Blocks.SEA_LANTERN.defaultBlockState());
        set(lv, x, y + 25, z - 6, Blocks.SOUL_LANTERN.defaultBlockState());
        // restos: huesos y telarañas por la plaza
        for (int i = 0; i < 14; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            double d = 3 + r.nextDouble() * 5.5;
            int bx = x + (int) Math.round(Math.cos(a) * d), bz = z + (int) Math.round(Math.sin(a) * d);
            if (lv.getBlockState(new BlockPos(bx, y, bz)).isAir()) {
                set(lv, bx, y, bz, r.nextInt(3) == 0 ? Blocks.COBWEB.defaultBlockState() : Blocks.BONE_BLOCK.defaultBlockState());
            }
        }
    }

    private static void dice(ServerLevel lv, int cx, int y, int cz, boolean six) {
        BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState();
        BlockState dot = Blocks.BLACK_CONCRETE.defaultBlockState();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int yy = 0; yy < 3; yy++) {
                    set(lv, cx + dx, y + yy, cz + dz, white);
                }
            }
        }
        // cara sur (+Z): 6 puntos o 5 puntos
        for (int dx = -1; dx <= 1; dx++) {
            for (int yy = 0; yy < 3; yy++) {
                boolean on = six ? dx != 0 : ((dx != 0 && yy != 1) || (dx == 0 && yy == 1));
                if (on) {
                    set(lv, cx + dx, y + yy, cz + 1, dot);
                }
            }
        }
        // cara superior con un punto central
        set(lv, cx, y + 2, cz, dot);
    }

    /** Ruina del Casino Carmesí (Baraja del Bufón): arco de marquesina dorado, suelo de tablero, dados gigantes y una aguja de neón. */
    private static void casinoRuin(ServerLevel lv, int x, int y, int z, RandomSource r) {
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState red = Blocks.RED_CONCRETE.defaultBlockState();
        BlockState bulb = Blocks.SHROOMLIGHT.defaultBlockState();
        // alfombra roja con bordes dorados
        for (int dz = 1; dz <= 10; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                set(lv, x + dx, y, z + dz, Blocks.RED_CARPET.defaultBlockState());
            }
        }
        // pilares de marquesina con bombillas
        for (int sx : new int[]{-3, 3}) {
            for (int yy = 0; yy <= 6; yy++) {
                set(lv, x + sx, y + yy, z, yy % 2 == 0 ? gold : red);
                if (yy % 2 == 1) {
                    set(lv, x + sx + (sx < 0 ? -1 : 1), y + yy, z, bulb);
                }
            }
        }
        for (int dx = -4; dx <= 4; dx++) {
            set(lv, x + dx, y + 6, z, gold);
        }
        // cartel: borde dorado, fondo rojo, rombo blanco y pica negra
        for (int dx = -6; dx <= 6; dx++) {
            for (int yy = 7; yy <= 11; yy++) {
                boolean border = Math.abs(dx) == 6 || yy == 7 || yy == 11;
                set(lv, x + dx, y + yy, z, border ? gold : red);
            }
            set(lv, x + dx, y + 12, z, Math.abs(dx) % 2 == 0 ? bulb : gold);
        }
        BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState();
        BlockState black = Blocks.BLACK_CONCRETE.defaultBlockState();
        set(lv, x, y + 10, z, white);
        for (int dx = -1; dx <= 1; dx++) {
            set(lv, x + dx, y + 9, z, white);
        }
        set(lv, x, y + 8, z, white);
        // pica (derecha) y corazón (izquierda)
        set(lv, x + 4, y + 10, z, black);
        for (int dx = 3; dx <= 5; dx++) {
            set(lv, x + dx, y + 9, z, black);
        }
        set(lv, x + 4, y + 8, z, black);
        set(lv, x - 5, y + 10, z, black);
        set(lv, x - 3, y + 10, z, black);
        for (int dx = -5; dx <= -3; dx++) {
            set(lv, x + dx, y + 9, z, black);
        }
        set(lv, x - 4, y + 8, z, black);
        // dados gigantes
        dice(lv, x - 7, y, z + 3, true);
        dice(lv, x + 7, y, z + 4, false);
        // aguja de neón detrás
        int sz = z - 4;
        for (int yy = 0; yy < 22; yy++) {
            int w = yy < 15 ? 1 : 0;
            for (int dx = -w; dx <= w; dx++) {
                for (int dz = -w; dz <= w; dz++) {
                    set(lv, x + dx, y + yy, sz + dz, yy % 6 == 5 ? bulb : (yy % 2 == 0 ? gold : Blocks.RED_NETHER_BRICKS.defaultBlockState()));
                }
            }
        }
        set(lv, x, y + 22, sz, bulb);
        set(lv, x, y + 23, sz, gold);
        set(lv, x, y + 24, sz, Blocks.LIGHTNING_ROD.defaultBlockState());
    }
}
