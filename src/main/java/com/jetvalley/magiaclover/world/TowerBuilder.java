package com.jetvalley.magiaclover.world;

import com.jetvalley.magiaclover.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Random;

/**
 * Torre del Mago: torre circular cuya sala interior es una biblioteca enorme (paredes de estantes hasta la cúpula,
 * escalera en espiral y altar de grimorios en el centro rodeado de pilares de estanterías mágicas).
 * Los libros flotantes se dibujan en el cliente (ver TowerBooks).
 */
public final class TowerBuilder {
    public static final int WALL_H = 52;
    public static final double R_IN = 12.5;
    public static final double R_SHELF = 14.5;
    public static final double R_OUT = 15.5;
    private static final int DOME = 17;
    private static final int FLAGS = 2 | 16;

    /** Busca un lugar razonable cerca del spawn y construye la torre. */
    public static void buildNearSpawn(ServerLevel level, TowerData data) {
        BlockPos spawn = level.getSharedSpawnPos();
        int bestX = spawn.getX() + 36;
        int bestZ = spawn.getZ() + 36;
        int bestScore = Integer.MAX_VALUE;
        int[] dists = {36, 48, 60};
        for (int dist : dists) {
            for (int k = 0; k < 8; k++) {
                double a = k * Math.PI / 4 + 0.4;
                int x = spawn.getX() + (int) Math.round(Math.cos(a) * dist);
                int z = spawn.getZ() + (int) Math.round(Math.sin(a) * dist);
                int min = Integer.MAX_VALUE;
                int max = Integer.MIN_VALUE;
                int wet = 0;
                for (int s = 0; s < 9; s++) {
                    int sx = s == 8 ? x : x + (int) Math.round(Math.cos(s * Math.PI / 4) * 14);
                    int sz = s == 8 ? z : z + (int) Math.round(Math.sin(s * Math.PI / 4) * 14);
                    int h = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, sx, sz);
                    min = Math.min(min, h);
                    max = Math.max(max, h);
                    if (!level.getFluidState(new BlockPos(sx, h - 1, sz)).isEmpty()) {
                        wet++;
                    }
                }
                int score = (max - min) + wet * 12 + dist / 12;
                if (score < bestScore) {
                    bestScore = score;
                    bestX = x;
                    bestZ = z;
                }
            }
            if (bestScore <= 8) {
                break;
            }
        }
        int ground = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, bestX, bestZ) - 1;
        build(level, new BlockPos(bestX, ground, bestZ), data);
    }

    public static void build(ServerLevel level, BlockPos center, TowerData data) {
        int cx = center.getX();
        int fy = Math.max(level.getMinBuildHeight() + 30, Math.min(center.getY(), level.getMaxBuildHeight() - WALL_H - DOME - 6));
        int cz = center.getZ();
        Random rnd = new Random(center.asLong());
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int reach = (int) Math.ceil(R_OUT) + 5;
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState magic = ModBlocks.MAGIC_SHELF.get().defaultBlockState();

        // 1) despejar el volumen y rellenar cimientos
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                boolean pad = dz > 0 && Math.abs(dx) <= 4 && dz <= 20;
                if (d > R_OUT + 1.5 && !pad) {
                    continue;
                }
                int x = cx + dx;
                int z = cz + dz;
                for (int y = fy + 1; y <= fy + WALL_H + DOME + 2; y++) {
                    p.set(x, y, z);
                    if (!level.getBlockState(p).isAir()) {
                        level.setBlock(p, air, FLAGS);
                    }
                }
                if (d <= R_OUT + 0.5 || pad) {
                    for (int y = fy; y >= fy - 28; y--) {
                        p.set(x, y, z);
                        BlockState s = level.getBlockState(p);
                        if (y < fy && !s.isAir() && s.getFluidState().isEmpty() && s.canOcclude()) {
                            break;
                        }
                        level.setBlock(p, y < fy - 1 && rnd.nextInt(4) == 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState()
                                : Blocks.STONE_BRICKS.defaultBlockState(), FLAGS);
                    }
                }
            }
        }

        // 2) piso, muros, estantes y ventanas
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > R_OUT) {
                    continue;
                }
                int x = cx + dx;
                int z = cz + dz;
                double ang = Math.atan2(dz, dx);
                p.set(x, fy, z);
                level.setBlock(p, floorBlock(d, dx, dz, rnd), FLAGS);
                if (d <= R_IN) {
                    continue;
                }
                double deg = Math.toDegrees(ang);
                double pillar = Math.abs(((deg % 22.5) + 22.5) % 22.5 - 11.25);
                boolean pillarCol = pillar > 9.6 || pillar < 1.6;
                double win = Math.abs(((deg + 22.5 + 360) % 45.0) - 22.5);
                boolean winCol = win < 3.2;
                for (int ry = 1; ry <= WALL_H; ry++) {
                    p.set(x, fy + ry, z);
                    BlockState st;
                    if (d > R_SHELF) {
                        boolean windowBand = winCol && (ry % 13) >= 5 && (ry % 13) <= 10 && ry > 6;
                        if (windowBand) {
                            st = ((ry % 13) == 10) ? Blocks.TINTED_GLASS.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState();
                            st = Blocks.GLASS.defaultBlockState();
                        } else if (ry <= 3 || ry % 13 == 0) {
                            st = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                        } else {
                            st = stoneBrick(rnd);
                        }
                    } else {
                        boolean windowBand = winCol && (ry % 13) >= 5 && (ry % 13) <= 10 && ry > 6;
                        if (windowBand) {
                            st = air; // el hueco del ventanal deja pasar la luz
                        } else if (ry % 13 == 0) {
                            st = Blocks.DARK_OAK_PLANKS.defaultBlockState();
                        } else if (pillarCol) {
                            st = (ry % 6 == 3) ? Blocks.SHROOMLIGHT.defaultBlockState() : Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
                        } else {
                            st = rnd.nextInt(100) < 24 ? magic : Blocks.BOOKSHELF.defaultBlockState();
                        }
                    }
                    level.setBlock(p, st, FLAGS);
                }
            }
        }

        // 3) cúpula con tragaluz
        for (int k = 0; k < DOME; k++) {
            double t = (k + 0.5) / DOME;
            double outer = R_OUT * Math.cos(t * Math.PI / 2);
            double inner = Math.max(0, outer - 1.9);
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > outer || d < inner - 0.01) {
                        continue;
                    }
                    p.set(cx + dx, fy + WALL_H + 1 + k, cz + dz);
                    boolean skylight = d < 2.6;
                    BlockState st = skylight ? Blocks.TINTED_GLASS.defaultBlockState()
                            : (rnd.nextInt(7) == 0 ? Blocks.DEEPSLATE_BRICKS.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState());
                    if (k == DOME - 1 || d < inner + 0.01 && k > 0 && false) {
                        st = skylight ? Blocks.GLASS.defaultBlockState() : st;
                    }
                    level.setBlock(p, st, FLAGS);
                }
            }
        }
        // aro de luz bajo la cúpula
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            p.set(cx + (int) Math.round(Math.cos(a) * 13), fy + WALL_H, cz + (int) Math.round(Math.sin(a) * 13));
            level.setBlock(p, Blocks.SEA_LANTERN.defaultBlockState(), FLAGS);
        }

        // 4) escalera en espiral (media altura por escalón)
        BlockState planks = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState slab = Blocks.DARK_OAK_SLAB.defaultBlockState();
        BlockState fence = Blocks.DARK_OAK_FENCE.defaultBlockState();
        double top = WALL_H - 9;
        for (int dx = -13; dx <= 13; dx++) {
            for (int dz = -13; dz <= 13; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= 10.5 || d > 12.4) {
                    continue;
                }
                double ang = Math.atan2(dz, dx);
                for (int m = 0; m < 3; m++) {
                    double h = (ang + 2 * Math.PI * m) * 5.75;
                    double q = Math.round(h * 2) / 2.0;
                    if (q < 0.5 || q > top) {
                        continue;
                    }
                    int whole = (int) Math.floor(q);
                    boolean half = q - whole > 0.25;
                    p.set(cx + dx, half ? fy + 1 + whole : fy + whole, cz + dz);
                    level.setBlock(p, half ? slab : planks, FLAGS);
                    if (d < 11.35) {
                        p.set(cx + dx, (half ? fy + 1 + whole : fy + whole) + 1, cz + dz);
                        level.setBlock(p, fence, FLAGS);
                    }
                }
            }
        }

        // 5) puerta al sur con arco y plataforma de entrada
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = 11; dz <= 17; dz++) {
                for (int ry = 1; ry <= 6; ry++) {
                    boolean arch = ry <= 4 || (ry == 5 && Math.abs(dx) <= 1) || (ry == 6 && dx == 0);
                    if (arch && dz <= 16) {
                        p.set(cx + dx, fy + ry, cz + dz);
                        level.setBlock(p, air, FLAGS);
                    }
                }
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = 15; dz <= 19; dz++) {
                p.set(cx + dx, fy, cz + dz);
                level.setBlock(p, Blocks.STONE_BRICKS.defaultBlockState(), FLAGS);
            }
        }
        for (int dz = 14; dz <= 18; dz++) {
            for (int s : new int[]{-3, 3}) {
                p.set(cx + s, fy + 1, cz + dz);
                level.setBlock(p, Blocks.LANTERN.defaultBlockState(), FLAGS);
                p.set(cx + s, fy, cz + dz);
                level.setBlock(p, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), FLAGS);
                if (dz == 14 || dz == 18) {
                    p.set(cx + s, fy + 1, cz + dz);
                    level.setBlock(p, Blocks.LANTERN.defaultBlockState(), FLAGS);
                } else {
                    p.set(cx + s, fy + 1, cz + dz);
                    level.setBlock(p, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState(), FLAGS);
                }
            }
        }

        // 6) altar rodeado de pilares de estanterías mágicas
        p.set(cx, fy + 1, cz);
        level.setBlock(p, ModBlocks.ALTAR.get().defaultBlockState(), FLAGS);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + Math.PI / 6;
            int px = cx + (int) Math.round(Math.cos(a) * 5);
            int pz = cz + (int) Math.round(Math.sin(a) * 5);
            for (int ry = 1; ry <= 3; ry++) {
                p.set(px, fy + ry, pz);
                level.setBlock(p, magic, FLAGS);
            }
            p.set(px, fy + 4, pz);
            level.setBlock(p, Blocks.AMETHYST_CLUSTER.defaultBlockState(), FLAGS);
        }

        data.built = true;
        data.center = new BlockPos(cx, fy + 1, cz);
        data.floorY = fy;
        data.setDirty();
    }

    public static final long RESPAWN_TICKS = 36000;

    private static boolean doorCell(int dx, int ry) {
        return ry >= 1 && (ry <= 4 && Math.abs(dx) <= 2 || ry == 5 && Math.abs(dx) <= 1 || ry == 6 && dx == 0);
    }

    /** Cierra la puerta con sellos mágicos y protege la torre. */
    public static void seal(ServerLevel ow) {
        TowerData d = TowerData.get(ow);
        if (!d.built) {
            return;
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = 13; dz <= 14; dz++) {
                for (int ry = 1; ry <= 6; ry++) {
                    if (doorCell(dx, ry)) {
                        p.set(d.center.getX() + dx, d.floorY + ry, d.center.getZ() + dz);
                        ow.setBlock(p, ModBlocks.TOWER_SEAL.get().defaultBlockState(), 3);
                    }
                }
            }
        }
        ow.playSound(null, d.center, net.minecraft.sounds.SoundEvents.IRON_DOOR_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, 2.0f, 0.5f);
        d.sealed = true;
        d.setDirty();
    }

    public static void unseal(ServerLevel ow) {
        TowerData d = TowerData.get(ow);
        if (!d.sealed) {
            return;
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = 13; dz <= 14; dz++) {
                for (int ry = 1; ry <= 6; ry++) {
                    p.set(d.center.getX() + dx, d.floorY + ry, d.center.getZ() + dz);
                    if (ow.getBlockState(p).is(ModBlocks.TOWER_SEAL.get())) {
                        ow.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }
        ow.playSound(null, d.center, net.minecraft.sounds.SoundEvents.IRON_DOOR_OPEN, net.minecraft.sounds.SoundSource.BLOCKS, 2.0f, 0.7f);
        d.sealed = false;
        d.setDirty();
    }

    /** ¿Está esta posición dentro del volumen protegido de la torre mientras está sellada? */
    public static boolean protectedAt(ServerLevel level, double x, double y, double z) {
        if (level.dimension() != net.minecraft.world.level.Level.OVERWORLD) {
            return false;
        }
        TowerData d = TowerData.get(level.getServer().overworld());
        if (!d.sealed) {
            return false;
        }
        double dx = x - d.center.getX() - 0.5;
        double dz = z - d.center.getZ() - 0.5;
        return dx * dx + dz * dz <= 21 * 21 && y >= d.floorY - 3 && y <= d.floorY + WALL_H + DOME + 4;
    }

    /** Mantiene al Guardián: lo crea si falta y lo vuelve a crear un rato después de ser derrotado. */
    public static void guardianTick(net.minecraft.server.MinecraftServer server) {
        if (server.getTickCount() % 200 != 0) {
            return;
        }
        ServerLevel ow = server.overworld();
        TowerData data = TowerData.get(ow);
        if (!data.built || !ow.isLoaded(data.center)) {
            return;
        }
        var box = new net.minecraft.world.phys.AABB(data.center).inflate(30, 60, 30);
        boolean exists = !ow.getEntities(com.jetvalley.magiaclover.registry.ModEntities.GUARDIAN.get(), box, e -> true).isEmpty();
        if (data.sealed && !exists && ow.getEntities(com.jetvalley.magiaclover.registry.ModEntities.BOOK_PORTAL.get(), box, e -> true).isEmpty()) {
            unseal(ow);
        }
        if (exists) {
            return;
        }
        if (data.guardianState == 2 && ow.getGameTime() < data.guardianDeadTime + RESPAWN_TICKS) {
            return;
        }
        spawnGuardian(ow, data);
    }

    public static void spawnGuardian(ServerLevel level, TowerData data) {
        var g = com.jetvalley.magiaclover.registry.ModEntities.GUARDIAN.get().create(level);
        if (g == null) {
            return;
        }
        g.moveTo(data.center.getX() + 0.5, data.floorY + 1, data.center.getZ() - 3.2, 0, 0);
        g.setDormant(true);
        g.setPersistenceRequired();
        level.addFreshEntity(g);
        data.guardianState = 1;
        data.setDirty();
    }

    private static BlockState stoneBrick(Random r) {
        int v = r.nextInt(10);
        return v < 6 ? Blocks.STONE_BRICKS.defaultBlockState() : v < 8 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                : Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
    }

    private static BlockState floorBlock(double d, int dx, int dz, Random r) {
        if (d < 2.4) {
            return Blocks.POLISHED_BLACKSTONE.defaultBlockState();
        }
        if (d >= 5.6 && d < 6.2 || d >= 9.4 && d < 9.9) {
            return Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        }
        int v = r.nextInt(12);
        if (v < 5) {
            return Blocks.SMOOTH_STONE.defaultBlockState();
        }
        if (v < 8) {
            return Blocks.POLISHED_ANDESITE.defaultBlockState();
        }
        return v < 10 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
    }

    private TowerBuilder() {
    }
}
