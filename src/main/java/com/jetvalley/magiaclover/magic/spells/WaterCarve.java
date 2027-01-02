package com.jetvalley.magiaclover.magic.spells;

import com.jetvalley.magiaclover.magic.king.BlockDestroyer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Destrucción de las ultimates de agua: cráter con un lago en el fondo y barrido de la vegetación por un tsunami.
 * Todo se mide desde el nivel del suelo en el punto de impacto (una torre o un monte no deben subir el agua) y respeta la
 * regla de destrucción y las mazmorras ({@link BlockDestroyer#allowed}).
 */
final class WaterCarve {
    /**
     * Arrasa lo que hay encima, excava un cráter en terrazas y deja agua en el fondo.
     *
     * @param rc       radio interior (profundo)
     * @param depthMax profundidad en el centro
     * @param up       cuántos bloques hacia arriba se arrasa dentro de {@code rc}
     * @param rClear   radio exterior donde solo se arrasa lo blando
     * @param clearH   altura que se arrasa en el anillo exterior
     */
    static void carve(ServerLevel lv, Vec3 impact, int rc, int depthMax, int up, int rClear, int clearH) {
        if (!BlockDestroyer.allowed(lv)) {
            return;
        }
        int cx = Mth.floor(impact.x);
        int cz = Mth.floor(impact.z);
        int y0 = Mth.floor(impact.y);
        int waterY = y0 - depthMax + 3;
        List<int[]> wet = new ArrayList<>();
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int dx = -rClear; dx <= rClear; dx++) {
            for (int dz = -rClear; dz <= rClear; dz++) {
                int r2 = dx * dx + dz * dz;
                if (r2 > rClear * rClear) {
                    continue;
                }
                int x = cx + dx;
                int z = cz + dz;
                if (!lv.hasChunkAt(mp.set(x, y0, z))) {
                    continue;
                }
                if (r2 <= rc * rc) {
                    double f = 1.0 - r2 / (double) (rc * rc);
                    int d = (int) Math.round(depthMax * f);
                    int floor = y0 - d - 1;
                    boolean solidFloor = !lv.getBlockState(mp.set(x, floor, z)).isAir();
                    for (int y = Math.max(lv.getMinBuildHeight() + 1, y0 - d); y <= y0 + up; y++) {
                        BlockPos bp = mp.set(x, y, z);
                        if (!lv.getBlockState(bp).isAir()) {
                            BlockDestroyer.queue(lv, bp.immutable(), BlockDestroyer.Mode.ALL_BUT_OBSIDIAN);
                        }
                    }
                    if (solidFloor && floor + 1 <= waterY) {
                        wet.add(new int[]{x, floor, z});
                    }
                } else {
                    for (int y = y0; y <= y0 + clearH; y++) {
                        BlockPos bp = mp.set(x, y, z);
                        if (!lv.getBlockState(bp).isAir()) {
                            BlockDestroyer.queue(lv, bp.immutable(), BlockDestroyer.Mode.SOFT);
                        }
                    }
                }
            }
        }
        // el agua se pone después de quitar los bloques (la cola es en orden)
        for (int[] w : wet) {
            for (int y = w[1] + 1; y <= waterY; y++) {
                BlockDestroyer.queueWater(lv, new BlockPos(w[0], y, w[2]));
            }
        }
    }

    private static boolean sweepable(BlockState s) {
        return s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.is(BlockTags.PLANKS) || s.is(BlockTags.WOOL)
                || s.is(BlockTags.FLOWERS) || s.is(BlockTags.REPLACEABLE) || s.is(BlockTags.CROPS) || s.is(BlockTags.SAPLINGS)
                || s.is(BlockTags.WOODEN_STAIRS) || s.is(BlockTags.WOODEN_SLABS) || s.is(BlockTags.WOODEN_FENCES)
                || s.is(BlockTags.WOODEN_DOORS) || s.is(BlockTags.SNOW) || s.is(BlockTags.CORAL_PLANTS);
    }

    /** Una pasada del tsunami: arrasa árboles, flores, plantas y cultivos en el anillo de radio {@code r}. */
    static void sweep(ServerLevel lv, Vec3 c, double r, double width) {
        if (!BlockDestroyer.allowed(lv)) {
            return;
        }
        int n = (int) Math.ceil(2 * Math.PI * r * 1.1);
        Set<Long> seen = new HashSet<>();
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            for (int k = -1; k <= 1; k += 2) {
                double rr = r + k * width * 0.5;
                int x = Mth.floor(c.x + Math.cos(a) * rr);
                int z = Mth.floor(c.z + Math.sin(a) * rr);
                long key = ((long) x << 32) ^ (z & 0xffffffffL);
                if (!seen.add(key) || !lv.hasChunkAt(mp.set(x, c.y, z))) {
                    continue;
                }
                int top = lv.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                for (int y = top; y >= top - 18; y--) {
                    BlockPos bp = mp.set(x, y, z);
                    BlockState s = lv.getBlockState(bp);
                    if (!s.isAir() && sweepable(s)) {
                        BlockDestroyer.queue(lv, bp.immutable(), BlockDestroyer.Mode.SOFT);
                    }
                }
            }
        }
    }

    private WaterCarve() {
    }
}
