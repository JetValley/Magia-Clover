package com.jetvalley.magiaclover.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * La carpa de la Casa: una pista circular de 100 bloques (suelo de ajedrez rojo/blanco/negro, gradas, escenario con cortinas,
 * paredes y techo a rayas) construida una sola vez en la dimensión del casino. Solo se usa como arena de la ultimate
 * "La Casa Siempre Gana"; las gradas son decoración y una pared invisible (barrera) deja a todos en la pista.
 */
public final class CasinoArena {
    public static final int SLOTS = 4;
    public static final int SPACING = 200;
    public static final int FLOOR_Y = 64;
    public static final int PLAY_R = 44;
    public static final int WALL_R = 58;
    public static final int ROOF_Y = 84;
    private static final double OUT_R = 59.6;
    private static final int TILE = 6;
    private static final double SEAT_R0 = 45.4;
    private static final int WEDGES = 10;
    private static final double WEDGE = Math.PI * 2 / WEDGES;

    // la marca cambia cuando cambia el diseño de la carpa: así una pista vieja se reconstruye sola
    private static final BlockState MARK = Blocks.GILDED_BLACKSTONE.defaultBlockState();

    private CasinoArena() {
    }

    public static int bx0(int slot) {
        return slot * SPACING;
    }

    public static Vec3 center(int slot) {
        return new Vec3(bx0(slot) + 0.5, FLOOR_Y, 0.5);
    }

    public static AABB bounds(int slot) {
        return new AABB(bx0(slot) - 64, 0, -64, bx0(slot) + 65, 150, 65);
    }

    /** Color de la casilla bajo una posición: 0 rojo, 1 blanco. */
    public static int tileColor(int slot, double x, double z) {
        int dx = (int) Math.floor(x) - bx0(slot);
        int dz = (int) Math.floor(z);
        return (Math.floorDiv(dx + TILE / 2, TILE) + Math.floorDiv(dz + TILE / 2, TILE)) & 1;
    }

    /** Esquina (x, z) mínima de la casilla (i, j) en coordenadas de mundo. */
    public static int tileMin(int slot, int i) {
        return (slot == Integer.MIN_VALUE ? 0 : 0) + i * TILE - TILE / 2;
    }

    public static boolean isBuilt(ServerLevel lv, int slot) {
        return lv.getBlockState(new BlockPos(bx0(slot), 2, 0)).is(MARK.getBlock());
    }

    /** Quita cualquier cosa viva o suelta que haya quedado dentro de la pista (restos de un cierre inesperado). */
    public static void clearEntities(ServerLevel lv, int slot) {
        for (Entity e : lv.getEntities((Entity) null, bounds(slot), x -> !(x instanceof Player))) {
            e.discard();
        }
    }

    public static final int HALF_EXTENT = 62;
    private static final boolean[] BUSY = new boolean[SLOTS];

    /** Reserva una pista libre (o -1 si todas están en uso). */
    public static synchronized int allocate() {
        for (int i = 0; i < SLOTS; i++) {
            if (!BUSY[i]) {
                BUSY[i] = true;
                return i;
            }
        }
        return -1;
    }

    public static synchronized void release(int slot) {
        if (slot >= 0 && slot < SLOTS) {
            BUSY[slot] = false;
        }
    }

    /** Construye toda la pista de golpe (solo para pruebas); en juego se construye por tiras en varios ticks. */
    public static void ensureBuilt(ServerLevel lv, int slot) {
        if (!isBuilt(lv, slot)) {
            buildStrip(lv, slot, -HALF_EXTENT, HALF_EXTENT);
            finishBuild(lv, slot);
        }
    }

    // ------------------------------------------------------------------ construcción
    private static void put(ServerLevel lv, BlockPos.MutableBlockPos mp, int x, int y, int z, BlockState s) {
        mp.set(x, y, z);
        lv.setBlock(mp, s, 2 | 16);
    }

    private static double hash(int a, int b) {
        double v = Math.sin(a * 12.9898 + b * 78.233) * 43758.5453;
        return v - Math.floor(v);
    }

    /** Cabezas del público. */
    private static final Block[] HEADS = {Blocks.SKELETON_SKULL, Blocks.ZOMBIE_HEAD, Blocks.CREEPER_HEAD, Blocks.PIGLIN_HEAD,
            Blocks.PLAYER_HEAD, Blocks.WITHER_SKELETON_SKULL, Blocks.PLAYER_HEAD};

    private static final Block[] CONFETTI = {Blocks.YELLOW_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.PINK_CONCRETE,
            Blocks.LIME_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.MAGENTA_CONCRETE};

    /** Construye las columnas de bloques con dx entre dxFrom y dxTo (relativo al centro de la pista). */
    public static void buildStrip(ServerLevel lv, int slot, int dxFrom, int dxTo) {
        final int bx = bx0(slot);
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        BlockState red = Blocks.RED_CONCRETE.defaultBlockState();
        BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState();
        BlockState black = Blocks.BLACK_CONCRETE.defaultBlockState();
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState redWool = Blocks.RED_WOOL.defaultBlockState();
        BlockState whiteWool = Blocks.WHITE_WOOL.defaultBlockState();
        BlockState yellowWool = Blocks.YELLOW_WOOL.defaultBlockState();
        BlockState barrier = Blocks.BARRIER.defaultBlockState();
        BlockState light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15);
        BlockState lantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        BlockState planks = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState gray = Blocks.GRAY_CONCRETE.defaultBlockState();

        final int R = HALF_EXTENT;
        for (int dx = Math.max(-R, dxFrom); dx <= Math.min(R, dxTo); dx++) {
            for (int dz = -R; dz <= R; dz++) {
                double r = Math.sqrt((double) dx * dx + (double) dz * dz);
                if (r > OUT_R + 0.5) {
                    continue;
                }
                int x = bx + dx;
                int z = dz;
                double ang = Math.atan2(dz, dx) + Math.PI;
                int sector32 = (int) (ang / (Math.PI * 2) * 32) & 31;
                int sector24 = (int) (ang / (Math.PI * 2) * 24) % 24;
                boolean alcove = dz < -40 && Math.abs(dx) <= 15 && r >= 45.4;

                // ---------- suelo (y = 63)
                BlockState floor;
                if (r < 43) {
                    int tx = Math.floorDiv(dx + TILE / 2, TILE);
                    int tz = Math.floorDiv(dz + TILE / 2, TILE);
                    boolean line = Math.floorMod(dx + TILE / 2, TILE) == 0 || Math.floorMod(dz + TILE / 2, TILE) == 0;
                    if (r < 3.2) {
                        floor = (Math.abs(dx) + Math.abs(dz) < 2) ? black : gold;
                    } else if (line) {
                        floor = black;
                    } else if (hash(dx, dz) < 0.022) {
                        floor = CONFETTI[(int) (hash(dz, dx) * CONFETTI.length) % CONFETTI.length].defaultBlockState();
                    } else {
                        floor = ((tx + tz) & 1) == 0 ? red : white;
                    }
                } else if (r < 44) {
                    floor = gold;
                } else {
                    floor = alcove ? planks : black;
                }
                put(lv, mp, x, FLOOR_Y - 1, z, floor);
                put(lv, mp, x, FLOOR_Y - 2, z, black);

                // ---------- pared invisible alrededor de la pista
                if (r >= 43.8 && r < 45.4) {
                    for (int y = FLOOR_Y; y <= FLOOR_Y + 11; y++) {
                        put(lv, mp, x, y, z, barrier);
                    }
                }

                // ---------- barda acolchada roja que rodea la pista (como la de un circo de verdad)
                if (r >= 44.0 && r < SEAT_R0) {
                    put(lv, mp, x, FLOOR_Y, z, red);
                    put(lv, mp, x, FLOOR_Y + 1, z, red);
                    put(lv, mp, x, FLOOR_Y + 2, z, Blocks.DARK_OAK_SLAB.defaultBlockState());
                }

                // ---------- gradas: filas escalonadas de butacas por cuñas, con pasillos de cuarzo y barandales (solo decoración)
                if (r >= SEAT_R0 && r < WALL_R && !alcove) {
                    int q = (int) ((r - SEAT_R0) / 2.0);
                    boolean seatRow = ((r - SEAT_R0) % 2.0) < 1.0;
                    int top = FLOOR_Y + 1 + q;
                    double wv = (ang - Math.PI / 2 + WEDGE / 2) / WEDGE;
                    int wi = Math.floorMod((int) Math.floor(wv), WEDGES);
                    double fr = wv - Math.floor(wv);
                    double edge = Math.min(fr, 1 - fr) * WEDGE * r;   // distancia (en bloques) al pasillo más cercano
                    boolean aisle = edge < 1.5;
                    boolean rail = !aisle && edge < 2.5;
                    for (int y = FLOOR_Y; y < top; y++) {
                        put(lv, mp, x, y, z, black);
                    }
                    put(lv, mp, x, top, z, aisle ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : seatRow ? gray : black);
                    if (rail) {
                        BlockState fe = Blocks.DARK_OAK_FENCE.defaultBlockState();
                        boolean alongX = Math.abs(dx) >= Math.abs(dz);
                        fe = fe.setValue(alongX ? net.minecraft.world.level.block.FenceBlock.EAST : net.minecraft.world.level.block.FenceBlock.NORTH, true)
                                .setValue(alongX ? net.minecraft.world.level.block.FenceBlock.WEST : net.minecraft.world.level.block.FenceBlock.SOUTH, true);
                        put(lv, mp, x, top + 1, z, fe);
                    } else if (!aisle && seatRow && ((dx + dz) & 1) == 0) {
                        Direction out = Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
                        Block seatBlock = (wi & 1) == 0 ? Blocks.RED_NETHER_BRICK_STAIRS : Blocks.DEEPSLATE_TILE_STAIRS;
                        put(lv, mp, x, top + 1, z, seatBlock.defaultBlockState().setValue(StairBlock.FACING, out).setValue(StairBlock.HALF, Half.BOTTOM));
                        // algún espectador sentado (solo la cabeza asoma sobre el respaldo)
                        if (hash(dx * 3 + 11, dz * 7 + 5) < 0.16) {
                            int rot = Math.floorMod((int) Math.round(Math.atan2(dx, -dz) / (Math.PI / 8)), 16);
                            Block head = HEADS[(int) (hash(dz + 9, dx * 3 + 1) * HEADS.length) % HEADS.length];
                            put(lv, mp, x, top + 2, z, head.defaultBlockState().setValue(SkullBlock.ROTATION, rot));
                        }
                    }
                }

                // ---------- banderines colgando de la pared, sobre las gradas
                if (r >= WALL_R - 1.5 && r < WALL_R && !alcove) {
                    double q = (Math.abs(Math.sin(ang * 14)) - 0.9) / 0.1;
                    if (q > 0) {
                        int len = 3 + (int) (q * 6);
                        int idx = ((int) Math.floor(ang * 14 / Math.PI + 0.5)) % 3;
                        BlockState pen = idx == 0 ? redWool : idx == 1 ? yellowWool : whiteWool;
                        for (int i = 0; i < len; i++) {
                            put(lv, mp, x, FLOOR_Y + 19 - i, z, pen);
                        }
                    }
                }

                // luces invisibles de las gradas
                if (((r >= 49 && r < 50) || (r >= 55 && r < 56)) && Math.floorMod(dx, 6) == 0 && Math.floorMod(dz, 6) == 0) {
                    put(lv, mp, x, FLOOR_Y + 11, z, light);
                }

                // ---------- pared de la carpa
                if (r >= WALL_R && r < OUT_R) {
                    for (int y = FLOOR_Y; y < ROOF_Y; y++) {
                        BlockState s;
                        if (y < FLOOR_Y + 3) {
                            s = red;
                        } else if (y >= ROOF_Y - 2) {
                            s = yellowWool;
                        } else {
                            s = (sector32 & 1) == 0 ? redWool : whiteWool;
                        }
                        put(lv, mp, x, y, z, s);
                    }
                }

                // ---------- techo cónico a rayas
                if (r < OUT_R) {
                    int yTop = ROOF_Y + (int) Math.round((OUT_R - r) * 0.64);
                    BlockState s = r > OUT_R - 4 ? yellowWool : r < 2.0 ? gold : ((sector32 & 1) == 0 ? redWool : whiteWool);
                    put(lv, mp, x, yTop, z, s);
                    put(lv, mp, x, yTop - 1, z, s);
                    // farolillos colgando del techo
                    boolean ring1 = r >= 53.5 && r < 54.5 && (int) (ang / (Math.PI * 2) * 48) % 2 == 0 && Math.abs(Math.sin(ang * 24)) > 0.96;
                    boolean ring2 = r >= 29.5 && r < 30.5 && Math.abs(Math.sin(ang * 16)) > 0.97;
                    boolean ring3 = r >= 14.5 && r < 15.5 && Math.abs(Math.sin(ang * 10)) > 0.97;
                    if (ring1 || ring2 || ring3) {
                        put(lv, mp, x, yTop - 2, z, lantern);
                    }
                }

                // ---------- luces invisibles que iluminan la pista
                if (r <= 44 && Math.floorMod(dx, 8) == 0 && Math.floorMod(dz, 8) == 0) {
                    put(lv, mp, x, FLOOR_Y + 4, z, light);
                }
            }
        }

    }

    /** Escenario, lámpara central y piezas de ajedrez; al final deja la marca de pista terminada. */
    public static void finishBuild(ServerLevel lv, int slot) {
        final int bx = bx0(slot);
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        buildStage(lv, mp, bx);
        buildChandelier(lv, mp, bx);
        buildPieces(lv, mp, bx);
        lv.setBlock(new BlockPos(bx, 2, 0), MARK, 2 | 16);
    }

    private static void buildStage(ServerLevel lv, BlockPos.MutableBlockPos mp, int bx) {
        BlockState red = Blocks.RED_CONCRETE.defaultBlockState();
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState mag = Blocks.MAGENTA_WOOL.defaultBlockState();
        BlockState pur = Blocks.PURPLE_WOOL.defaultBlockState();
        BlockState lantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false);
        BlockState sea = Blocks.SEA_LANTERN.defaultBlockState();
        // pilares rojos con anillos dorados
        for (int side = -1; side <= 1; side += 2) {
            for (int px = 11; px <= 13; px++) {
                for (int pz = -50; pz <= -47; pz++) {
                    for (int y = FLOOR_Y; y <= FLOOR_Y + 19; y++) {
                        BlockState s = (y - FLOOR_Y) % 6 == 5 || y == FLOOR_Y ? gold : red;
                        put(lv, mp, bx + side * px, y, pz, s);
                    }
                    put(lv, mp, bx + side * px, FLOOR_Y + 20, pz, gold);
                }
            }
            // luces en los pilares
            put(lv, mp, bx + side * 10, FLOOR_Y + 3, -48, sea);
            put(lv, mp, bx + side * 10, FLOOR_Y + 9, -48, sea);
            put(lv, mp, bx + side * 10, FLOOR_Y + 15, -48, sea);
        }
        // dintel y letrero
        for (int dx = -13; dx <= 13; dx++) {
            for (int dz = -50; dz <= -47; dz++) {
                put(lv, mp, bx + dx, FLOOR_Y + 17, dz, gold);
                put(lv, mp, bx + dx, FLOOR_Y + 18, dz, red);
                put(lv, mp, bx + dx, FLOOR_Y + 19, dz, red);
                put(lv, mp, bx + dx, FLOOR_Y + 20, dz, gold);
            }
        }
        for (int dx = -9; dx <= 9; dx++) {
            for (int y = FLOOR_Y + 21; y <= FLOOR_Y + 26; y++) {
                boolean border = y == FLOOR_Y + 21 || y == FLOOR_Y + 26 || Math.abs(dx) == 9;
                put(lv, mp, bx + dx, y, -49, border ? gold : red);
            }
        }
        // cortinas moradas con lazos dorados y cenefa
        for (int dx = -10; dx <= 10; dx++) {
            for (int y = FLOOR_Y; y <= FLOOR_Y + 16; y++) {
                BlockState s = ((dx + 20) % 3 == 0) ? pur : mag;
                if (y >= FLOOR_Y + 14) {
                    s = ((dx & 1) == 0) ? red : gold;
                }
                if ((Math.abs(dx) == 4 && y == FLOOR_Y + 7) || (Math.abs(dx) == 5 && y == FLOOR_Y + 6)) {
                    s = gold;
                }
                put(lv, mp, bx + dx, y, -49, s);
            }
        }
        // farolas en la entrada
        put(lv, mp, bx - 8, FLOOR_Y, -47, lantern);
        put(lv, mp, bx + 8, FLOOR_Y, -47, lantern);
    }

    private static void buildChandelier(ServerLevel lv, BlockPos.MutableBlockPos mp, int bx) {
        BlockState chain = Blocks.CHAIN.defaultBlockState();
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState sea = Blocks.SEA_LANTERN.defaultBlockState();
        int apex = ROOF_Y + (int) Math.round(OUT_R * 0.64) - 2;
        for (int y = apex - 1; y >= apex - 12; y--) {
            put(lv, mp, bx, y, 0, chain);
        }
        int ry = apex - 13;
        put(lv, mp, bx, ry, 0, gold);
        for (int i = 1; i <= 6; i++) {
            put(lv, mp, bx + i, ry, 0, chain.setValue(BlockStateProperties.AXIS, net.minecraft.core.Direction.Axis.X));
            put(lv, mp, bx - i, ry, 0, chain.setValue(BlockStateProperties.AXIS, net.minecraft.core.Direction.Axis.X));
            put(lv, mp, bx, ry, i, chain.setValue(BlockStateProperties.AXIS, net.minecraft.core.Direction.Axis.Z));
            put(lv, mp, bx, ry, -i, chain.setValue(BlockStateProperties.AXIS, net.minecraft.core.Direction.Axis.Z));
        }
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2 * i / 16;
            int x = bx + (int) Math.round(Math.cos(a) * 7);
            int z = (int) Math.round(Math.sin(a) * 7);
            put(lv, mp, x, ry, z, gold);
            put(lv, mp, x, ry - 1, z, sea);
            put(lv, mp, x, ry + 1, z, sea);
        }
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            int x = bx + (int) Math.round(Math.cos(a) * 3.5);
            int z = (int) Math.round(Math.sin(a) * 3.5);
            put(lv, mp, x, ry - 1, z, sea);
        }
    }

    /** Piezas de ajedrez gigantes de adorno sobre las gradas (rojas y blancas con coronas doradas). */
    private static void buildPieces(ServerLevel lv, BlockPos.MutableBlockPos mp, int bx) {
        int[][] pawn = {{3, 3}, {3, 3}, {2, 2}, {1, 1}, {1, 1}, {1, 1}, {1, 1}, {2, 2}, {2, 2}, {2, 2}, {1, 1}};
        int[] king = {4, 4, 3, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 2, 1};
        for (int i = 0; i < 14; i++) {
            double deg = i * (360.0 / 14) + 12;
            if (deg > 232 && deg < 308) {
                continue;
            }
            double a = Math.toRadians(deg);
            int px = bx + (int) Math.round(Math.cos(a) * 56.2);
            int pz = (int) Math.round(Math.sin(a) * 56.2);
            BlockState body = (i & 1) == 0 ? Blocks.RED_CONCRETE.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState();
            BlockState trim = Blocks.GOLD_BLOCK.defaultBlockState();
            int y0 = FLOOR_Y + 7;
            boolean big = i % 7 == 3;
            int h = big ? king.length : pawn.length;
            // pedestal hasta el piso de las gradas, para que no floten sobre los escalones
            int pr = big ? king[0] : pawn[0][0];
            for (int ox = -pr; ox <= pr; ox++) {
                for (int oz = -pr; oz <= pr; oz++) {
                    if (ox * ox + oz * oz <= pr * pr + pr * 0.6) {
                        for (int py = FLOOR_Y; py < y0; py++) {
                            put(lv, mp, px + ox, py, pz + oz, body);
                        }
                    }
                }
            }
            for (int hy = 0; hy < h; hy++) {
                int rad = big ? king[hy] : pawn[hy][0];
                BlockState s = (hy % 5 == 4 || hy == h - 1) ? trim : body;
                for (int ox = -rad; ox <= rad; ox++) {
                    for (int oz = -rad; oz <= rad; oz++) {
                        if (ox * ox + oz * oz <= rad * rad + rad * 0.6) {
                            put(lv, mp, px + ox, y0 + hy, pz + oz, s);
                        }
                    }
                }
            }
            if (big) {
                for (int hy = 0; hy < 4; hy++) {
                    put(lv, mp, px, y0 + h + hy, pz, trim);
                }
                put(lv, mp, px + 1, y0 + h + 2, pz, trim);
                put(lv, mp, px - 1, y0 + h + 2, pz, trim);
            } else {
                put(lv, mp, px, y0 + h, pz, trim);
            }
        }
    }
}
