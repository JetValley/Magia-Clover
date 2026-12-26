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
        BlockState base = casino ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : shin ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : spd ? Blocks.QUARTZ_BRICKS.defaultBlockState() : plants ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState base2 = casino ? Blocks.RED_NETHER_BRICKS.defaultBlockState() : shin ? Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState() : spd ? Blocks.WAXED_WEATHERED_CUT_COPPER.defaultBlockState() : plants ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState base3 = casino ? Blocks.BLACKSTONE.defaultBlockState() : shin ? Blocks.DEEPSLATE.defaultBlockState() : spd ? Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState() : plants ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
        BlockState pillar = casino ? Blocks.GILDED_BLACKSTONE.defaultBlockState() : shin ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : spd ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : plants ? Blocks.DARK_OAK_LOG.defaultBlockState() : Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
        BlockState trim = casino ? Blocks.GOLD_BLOCK.defaultBlockState() : shin ? Blocks.MAGENTA_GLAZED_TERRACOTTA.defaultBlockState() : spd ? Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState() : plants ? Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState() : Blocks.CRYING_OBSIDIAN.defaultBlockState();
        BlockState glow = casino ? Blocks.SHROOMLIGHT.defaultBlockState() : shin ? Blocks.SEA_LANTERN.defaultBlockState() : spd ? Blocks.SEA_LANTERN.defaultBlockState() : plants ? Blocks.SHROOMLIGHT.defaultBlockState() : Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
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
                set(lv, x + dx, y - 1, z + dz, top);
                for (int yy = y; yy <= y + 22; yy++) {
                    if (d <= R + 0.4) {
                        BlockPos bp = new BlockPos(x + dx, yy, z + dz);
                        if (!lv.getBlockState(bp).isAir()) {
                            set(lv, x + dx, yy, z + dz, AIR);
                        }
                    }
                }
                if (d > 2 && d < R && r.nextInt(5) == 0) {
                    set(lv, x + dx, y, z + dz, spd ? (r.nextBoolean() ? Blocks.LIGHT_BLUE_CARPET.defaultBlockState() : Blocks.LIGHTNING_ROD.defaultBlockState()) : plants ? (r.nextBoolean() ? Blocks.MOSS_CARPET.defaultBlockState() : Blocks.AZALEA.defaultBlockState()) : (r.nextBoolean() ? Blocks.BONE_BLOCK.defaultBlockState() : Blocks.BLACK_CARPET.defaultBlockState()));
                }
            }
        }
        // pilares rotos en anillo
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.3;
            int px = x + (int) Math.round(Math.cos(a) * 7.2), pz = z + (int) Math.round(Math.sin(a) * 7.2);
            int h = 2 + r.nextInt(6);
            for (int yy = 0; yy < h; yy++) {
                set(lv, px, y + yy, pz, yy == 0 ? trim : pillar);
            }
            if (r.nextBoolean()) {
                set(lv, px, y + h, pz, spd ? Blocks.LIGHTNING_ROD.defaultBlockState() : plants ? Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true) : Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.LIT, true));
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
        // cofre escondido detrás del arco
        BlockPos cp = new BlockPos(x + 5, y, z - 3);
        lv.setBlock(cp, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST), 3);
        DungeonManager.fillLoot(lv, cp, theme, 1, r);
        // el casino no tiene guardianes: solo cintas doradas y faroles
        if (casino) {
            CintaBlockHelper.ribbonAround(lv, x, y, z);
        }
        // guardianes de la ruina
        for (int i = 0; i < 2 && !casino; i++) {
            var type = (spd ? (i == 0 ? ModEntities.CHISPA : ModEntities.CORREDOR) : plants ? (i == 0 ? ModEntities.BROTE : ModEntities.ESPORA) : (i == 0 ? ModEntities.CULTISTA : ModEntities.CUERVO)).get();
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
}
