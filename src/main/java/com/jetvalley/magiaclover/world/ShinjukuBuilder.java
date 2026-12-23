package com.jetvalley.magiaclover.world;

import com.jetvalley.magiaclover.block.DungeonPortalBlock;
import com.jetvalley.magiaclover.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static com.jetvalley.magiaclover.world.ShinBlocks.*;

/**
 * Mazmorra Shinjuku: calle con oleada, estación de metro (Yuta), plaza volcánica (Jogo), parkour de azoteas, azotea de Gojo y la calle abierta final.
 * Todo corre a lo largo de +Z. Las coordenadas Z son absolutas dentro de la instancia.
 */
final class ShinjukuBuilder {
    // -------- disposición (Z absoluta)
    static final int Z_PORTAL = 10, Z_SPAWN = 18;
    static final int Z_W1 = 76, Z_W2 = 148;               // puertas de la oleada
    static final int Z_PAV0 = 210, Z_PAV1 = 222;           // pabellón de la estación
    static final int Z_STAIR0 = 217;                       // bajada: k=0..20, bloque y=63-k
    static final int Z_HALL0 = 237, Z_HALL1 = 380;         // interior del andén
    static final int HALL_BLOCK = 43;                      // suelo del andén (se pisa y=44)
    static final int Z_UP0 = 382;                          // subida: k=0..20, bloque y=43+k
    static final int Z_KIOSK0 = 403, Z_KIOSK1 = 416;
    static final int Z_PLAZA0 = 418, Z_PLAZA1 = 505, PLAZA_CZ = 462;
    static final int Z_TOWER0 = 506, Z_TOWER1 = 568;
    static final int Z_STAIR_T = 512;                      // escaleras de la torre: k=0..40, bloque y=63+k
    static final int ROOF0 = 103;
    // azoteas del parkour: {zIni, zFin, xMin, xMax, yBloque}
    static final int[][] ROOFS = {
            {572, 581, -6, 6, 103}, {585, 593, -8, 0, 104}, {599, 609, -4, 8, 102}, {613, 620, 0, 9, 103},
            {624, 637, -9, 3, 104}, {643, 650, -4, 4, 103}, {654, 663, -8, 6, 104}, {668, 676, -3, 9, 103},
            {680, 687, -5, 5, 104}};
    static final int Z_GOJO0 = 692, Z_GOJO1 = 786, GOJO_Y = 104, GOJO_HW = 38;
    static final int Z_EXIT0 = 788;                        // escalera de salida: k=0..40, bloque y=103-k
    static final int Z_FINAL0 = 829, Z_FINAL1 = 1010, FINAL_CZ = 930, FINAL_R = 62;

    private ShinjukuBuilder() {
    }

    private static void task(DungeonBuilder.Job j, Runnable r) {
        j.q.add(r);
    }

    static void plan(DungeonBuilder.Job j) {
        final ShinBlocks s = new ShinBlocks(j.lv, j.r, j.cx);
        final int cx = j.cx;
        j.by = BY;
        j.in.spawn = new BlockPos(cx, BY, Z_SPAWN);
        j.in.floorY = GROUND;
        j.in.arenaCenter = new BlockPos(cx, BY, FINAL_CZ);
        j.in.arenaR = FINAL_R;
        // ---------------- suelo general
        for (int z0 = 4; z0 <= Z_FINAL1 + 6; z0 += 16) {
            final int za = z0;
            task(j, () -> {
                for (int z = za; z < za + 16; z++) {
                    for (int dx = -75; dx <= 75; dx++) {
                        s.p(cx + dx, 59, z, st(Blocks.STONE));
                        s.p(cx + dx, 60, z, st(Blocks.STONE));
                        s.p(cx + dx, 61, z, st(Blocks.COBBLESTONE));
                        s.p(cx + dx, 62, z, st(Blocks.STONE));
                        s.p(cx + dx, GROUND, z, s.sidewalk(cx + dx, z));
                    }
                }
            });
        }
        // ---------------- calle 1: portal de entrada, avenida, cruce y plaza de la oleada
        task(j, () -> {
            s.street(8, Z_PAV0 - 1, 9, 5);
            for (int z : new int[]{22, 60, 98}) {
                s.crosswalk(z, 9, 3);
            }
            // calle transversal de la oleada (z 100..116)
            for (int z = 100; z <= 116; z++) {
                for (int dx = -72; dx <= 72; dx++) {
                    int x = cx + dx;
                    BlockState b = s.asphalt(x, z);
                    if (z == 108 && dx % 8 < 4) {
                        b = st(Blocks.WHITE_CONCRETE);
                    }
                    s.p(x, GROUND, z, z == 100 || z == 116 ? st(Blocks.SMOOTH_STONE) : b);
                }
            }
            s.crosswalk(117, 9, 3);
            // cierre de las calles transversales (vallas de obra)
            for (int side : new int[]{-1, 1}) {
                for (int z = 100; z <= 116; z++) {
                    for (int y = 0; y < 5; y++) {
                        s.p(cx + side * 73, BY + y, z, y < 2 ? st(Blocks.YELLOW_CONCRETE) : st(Blocks.IRON_BARS));
                    }
                }
            }
            // portal de salida (torii)
            torii(s, cx, Z_PORTAL);
        });
        task(j, () -> {
            // mobiliario de la calle 1
            for (int z = 24; z < Z_PAV0 - 4; z += 14) {
                if (z > 96 && z < 120) {
                    continue;
                }
                s.lamp(cx - 12, z, 1);
                s.lamp(cx + 12, z + 7, -1);
            }
            for (int side : new int[]{-1, 1}) {
                int px = cx + side * 14;
                int last = 18;
                for (int z = 30; z < Z_PAV0 - 10; z += 26) {
                    if (z > 92 && z < 124) {
                        continue;
                    }
                    s.pole(px, z);
                    if (z - last >= 20 && last > 18) {
                        s.wires(px, last, z);
                    }
                    last = z;
                }
            }
            s.trafficLight(cx + 10, 94, -1);
            s.trafficLight(cx - 10, 122, 1);
            for (int z = 30; z < Z_PAV0 - 12; z += 21) {
                if (z > 96 && z < 120) {
                    continue;
                }
                s.vending(cx - 14, z + 3, Direction.EAST, 3 + z % 5);
                s.vending(cx + 14, z + 9, Direction.WEST, 14 - z % 4);
            }
            // coches
            for (int z = 34; z < Z_PAV0 - 14; z += 17) {
                if (z > 90 && z < 124) {
                    continue;
                }
                int side = (z / 17) % 2 == 0 ? -1 : 1;
                s.car(cx + side * 6 - 1, z, true, 1 + (z * 7) % 14, s.r.nextInt(5) == 0);
            }
            // restos del combate en la plaza de la oleada
            for (int i = 0; i < 26; i++) {
                int x = cx - 9 + s.r.nextInt(19), z = 80 + s.r.nextInt(60);
                s.p(x, BY, z, st(s.r.nextBoolean() ? Blocks.COBBLED_DEEPSLATE : Blocks.GRAY_CONCRETE_POWDER));
            }
            s.car(cx - 6, 112, false, 14, true);
            s.car(cx + 3, 126, true, 4, true);
            s.car(cx - 7, 84, true, 9, false);
        });
        // ---------------- edificios de la calle 1
        task(j, () -> city(s, cx, 10, 70, 15, 70, 28, 64, false, new int[][]{{98, 118}}));
        task(j, () -> city(s, cx, 70, 140, 15, 70, 28, 64, false, new int[][]{{98, 118}}));
        task(j, () -> city(s, cx, 140, Z_PAV0 - 2, 15, 70, 28, 64, false, new int[][]{{98, 118}}));
        // ---------------- pabellón de la estación (fachada + vestíbulo)
        task(j, () -> pavilion(s, cx - 34, cx + 34, Z_PAV0, Z_PAV1, 22, 8, true, false));
        task(j, () -> city(s, cx, Z_PAV1 + 2, 300, 15, 70, 26, 60, false, new int[0][]));
        task(j, () -> city(s, cx, 300, 400, 15, 70, 26, 60, false, new int[0][]));
        task(j, () -> {
            s.street(Z_PAV1 + 1, Z_KIOSK0 - 1, 9, 5);
        });
        // ---------------- estación de metro
        // macizo de tierra y roca alrededor del metro: la estación queda realmente enterrada
        for (int zz = Z_STAIR0 - 3; zz <= Z_UP0 + 24; zz += 16) {
            final int za = zz;
            task(j, () -> {
                for (int z = za; z < Math.min(za + 16, Z_UP0 + 25); z++) {
                    for (int dx = -19; dx <= 19; dx++) {
                        for (int y = 34; y <= 58; y++) {
                            Block b = y < 46 ? Blocks.DEEPSLATE : y < 52 ? (s.r.nextInt(5) == 0 ? Blocks.TUFF : Blocks.STONE) : (s.r.nextInt(6) == 0 ? Blocks.DIRT : Blocks.STONE);
                            s.p(cx + dx, y, z, st(b));
                        }
                    }
                }
            });
        }
        task(j, () -> stationShell(s, cx));
        task(j, () -> stationDetail(s, cx));
        task(j, () -> train(s, cx, 300, 316));
        task(j, () -> train(s, cx, 318, 334));
        task(j, () -> stations(s, cx));
        // ---------------- pabellón de salida del metro
        task(j, () -> pavilion(s, cx - 13, cx + 13, Z_KIOSK0, Z_KIOSK1, 16, 8, false, true));
        // ---------------- plaza de Jogo
        task(j, () -> plaza(s, cx));
        task(j, () -> city(s, cx, Z_PLAZA0, Z_PLAZA1, 37, 72, 34, 60, true, new int[0][]));
        task(j, () -> shelters(s, cx));
        task(j, () -> tower(s, cx));
        // ---------------- azoteas
        for (int i = 0; i < ROOFS.length; i++) {
            final int[] rf = ROOFS[i];
            final int idx = i;
            task(j, () -> parkourRoof(s, cx, rf, idx));
        }
        task(j, () -> canyon(s, cx));
        task(j, () -> gojoRoof(s, cx));
        task(j, () -> exitStairs(s, cx));
        // ---------------- calle final
        task(j, () -> finalStreet(s, cx));
        task(j, () -> finalRuins(s, cx));
        // ---------------- salas (puertas "velo" negro) y marcas
        task(j, () -> registerRooms(j, cx));
    }

    private static void registerRooms(DungeonBuilder.Job j, int cx) {
        if (!j.in.rooms.isEmpty()) {
            return;
        }
        DungeonData.Room w = DungeonBuilder.addRoom(j, 20, cx - 15, BY, Z_W1, cx + 15, BY + 30, Z_W2);
        w.gates.add(new int[]{cx - 15, BY, Z_W1, cx + 15, BY + 26, Z_W1});
        w.gates.add(new int[]{cx - 15, BY, Z_W2, cx + 15, BY + 26, Z_W2});
        DungeonData.Room h = DungeonBuilder.addRoom(j, 21, cx - 12, 44, Z_HALL0, cx + 12, 56, Z_HALL1);
        h.gates.add(new int[]{cx - 5, 45, Z_STAIR0 + 19, cx + 5, 52, Z_STAIR0 + 19});
        h.gates.add(new int[]{cx - 5, 44, Z_HALL1 + 1, cx + 5, 52, Z_HALL1 + 1});
        DungeonData.Room p = DungeonBuilder.addRoom(j, 22, cx - 36, BY, Z_PLAZA0, cx + 36, BY + 60, Z_PLAZA1);
        p.gates.add(new int[]{cx - 9, BY, Z_KIOSK1, cx + 9, BY + 9, Z_KIOSK1});
        p.gates.add(new int[]{cx - 6, BY, Z_TOWER0, cx + 6, BY + 9, Z_TOWER0});
        DungeonData.Room g = DungeonBuilder.addRoom(j, 23, cx - GOJO_HW, GOJO_Y + 1, Z_GOJO0, cx + GOJO_HW, GOJO_Y + 60, Z_GOJO1);
        g.gates.add(new int[]{cx - GOJO_HW, GOJO_Y + 1, Z_GOJO0 + 2, cx + GOJO_HW, GOJO_Y + 40, Z_GOJO0 + 2});
        g.gates.add(new int[]{cx - 6, GOJO_Y + 1, Z_GOJO1 + 1, cx + 6, GOJO_Y + 24, Z_GOJO1 + 1});
        DungeonBuilder.addRoom(j, 24, cx - FINAL_R, BY, FINAL_CZ - FINAL_R, cx + FINAL_R, BY + 120, FINAL_CZ + FINAL_R);
    }

    // ------------------------------------------------------------------ ciudad: manzanas de edificios a ambos lados
    /** Edificios a los dos lados de la calle entre zA y zB (inner = |dx| de la fachada, outer = límite exterior). */
    static void city(ShinBlocks s, int cx, int zA, int zB, int inner, int outer, int hMin, int hMax, boolean damaged, int[][] skip) {
        RandomSource r = s.r;
        for (int side : new int[]{-1, 1}) {
            int z = zA;
            while (z < zB - 12) {
                int len = 13 + r.nextInt(14);
                boolean skipped = false;
                for (int[] sk : skip) {
                    if (z + len >= sk[0] && z <= sk[1]) {
                        z = sk[1] + 1;
                        skipped = true;
                        break;
                    }
                }
                if (skipped) {
                    continue;
                }
                len = Math.min(len, zB - z);
                int depth = Math.min(outer - inner, 16 + r.nextInt(22));
                int h = hMin + r.nextInt(Math.max(1, hMax - hMin));
                int style = r.nextInt(4);
                int xa, xb;
                if (side < 0) {
                    xb = cx - inner;
                    xa = xb - depth;
                } else {
                    xa = cx + inner;
                    xb = xa + depth;
                }
                s.building(xa, xb, z, z + len - 1, h, style, side < 0 ? 1 : -1, damaged, GROUND);
                // fondo: torre más alta detrás para el horizonte
                if (outer - inner - depth > 10 && r.nextInt(2) == 0) {
                    int d2 = Math.min(outer - inner - depth - 2, 14 + r.nextInt(12));
                    int xa2 = side < 0 ? xa - d2 - 1 : xb + 1, xb2 = side < 0 ? xa - 1 : xb + d2 + 1;
                    s.building(xa2, xb2, z + 1, z + len - 2, h + 14 + r.nextInt(30), r.nextInt(4), side < 0 ? 1 : -1, damaged, GROUND);
                }
                z += len + (r.nextInt(4) == 0 ? 3 + r.nextInt(3) : 1);
            }
        }
    }

    private static void torii(ShinBlocks s, int cx, int z) {
        for (int side : new int[]{-5, 5}) {
            for (int y = 0; y < 9; y++) {
                for (int d = -1; d <= 0; d++) {
                    s.p(cx + side + d, BY + y, z, st(Blocks.RED_CONCRETE));
                    s.p(cx + side + d, BY + y, z + 1, st(Blocks.RED_CONCRETE));
                }
            }
        }
        for (int dx = -8; dx <= 8; dx++) {
            s.p(cx + dx, BY + 7, z, st(Blocks.RED_CONCRETE));
            s.p(cx + dx, BY + 8, z, st(Blocks.BLACK_CONCRETE));
            s.p(cx + dx, BY + 9, z, st(Math.abs(dx) > 6 ? Blocks.BLACK_CONCRETE : Blocks.RED_CONCRETE));
        }
        for (int dx = -10; dx <= 10; dx++) {
            s.p(cx + dx, BY + 10, z, st(Blocks.BLACK_CONCRETE));
        }
        s.p(cx - 10, BY + 11, z, st(Blocks.BLACK_CONCRETE));
        s.p(cx + 10, BY + 11, z, st(Blocks.BLACK_CONCRETE));
        for (int dx = -4; dx <= 4; dx++) {
            for (int y = 0; y <= 6; y++) {
                s.p(cx + dx, BY + y, z, ModBlocks.DUNGEON_PORTAL.get().defaultBlockState().setValue(DungeonPortalBlock.THEME, 3));
            }
        }
        for (int side : new int[]{-6, 6}) {
            s.p(cx + side, BY, z - 2, st(Blocks.STONE_BRICKS));
            s.p(cx + side, BY + 1, z - 2, st(Blocks.LANTERN));
        }
    }

    /** Edificio con aberturas en las caras norte/sur (pabellones de la estación). */
    private static void pavilion(ShinBlocks s, int xa, int xb, int za, int zb, int h, int openH, boolean bigSign, boolean exit) {
        int cx = s.cx;
        int top = GROUND + h;
        for (int y = GROUND; y <= top; y++) {
            int rel = y - GROUND;
            for (int x = xa; x <= xb; x++) {
                for (int z = za; z <= zb; z++) {
                    boolean edge = x == xa || x == xb || z == za || z == zb;
                    if (!edge) {
                        if (rel == 0) {
                            s.p(x, y, z, st(Blocks.POLISHED_ANDESITE));
                        } else if (rel == top - GROUND) {
                            s.p(x, y, z, st(Blocks.GRAY_CONCRETE));
                        }
                        continue;
                    }
                    BlockState b;
                    if (rel % 4 == 0) {
                        b = st(Blocks.LIGHT_GRAY_CONCRETE);
                    } else if ((x - xa + z - za) % 3 == 0) {
                        b = st(Blocks.WHITE_CONCRETE);
                    } else {
                        b = rel < 3 ? st(Blocks.GLASS) : st(Blocks.LIGHT_BLUE_STAINED_GLASS);
                    }
                    s.p(x, y, z, b);
                }
            }
        }
        for (int x = xa; x <= xb; x++) {
            for (int z = za; z <= zb; z++) {
                s.p(x, top, z, st(Blocks.GRAY_CONCRETE));
                if (x == xa || x == xb || z == za || z == zb) {
                    s.p(x, top + 1, z, st(Blocks.LIGHT_GRAY_CONCRETE));
                }
            }
        }
        // aberturas centrales en N y S
        for (int zz : new int[]{za, zb}) {
            for (int x = cx - 8; x <= cx + 8; x++) {
                for (int y = BY; y < BY + openH + 1; y++) {
                    s.p(x, y, zz, AIR);
                }
            }
            for (int x = cx - 9; x <= cx + 9; x++) {
                s.p(x, BY + openH + 1, zz, st(Blocks.BLACK_CONCRETE));
                s.p(x, BY + openH + 2, zz, x % 2 == 0 ? st(Blocks.VERDANT_FROGLIGHT) : st(Blocks.BLACK_CONCRETE));
            }
        }
        if (bigSign) {
            // cartel luminoso de la estación sobre la entrada
            for (int x = cx - 14; x <= cx + 14; x++) {
                for (int y = BY + openH + 4; y <= BY + openH + 9; y++) {
                    boolean edge = x == cx - 14 || x == cx + 14 || y == BY + openH + 4 || y == BY + openH + 9;
                    s.p(x, y, za - 1, edge ? st(Blocks.BLACK_CONCRETE) : ((x + y) % 5 == 0 ? st(Blocks.VERDANT_FROGLIGHT) : st(Blocks.SEA_LANTERN)));
                }
            }
            for (int x = cx - 10; x <= cx + 10; x += 2) {
                s.p(x, BY + openH + 6, za - 1, st(Blocks.BLACK_CONCRETE));
                s.p(x, BY + openH + 7, za - 1, st(Blocks.BLACK_CONCRETE));
            }
        }
        // suelo del vestíbulo
        for (int x = xa + 1; x <= xb - 1; x++) {
            for (int z = za + 1; z <= zb - 1; z++) {
                s.p(x, GROUND, z, ((x + z) % 2 == 0) ? st(Blocks.SMOOTH_QUARTZ) : st(Blocks.QUARTZ_BRICKS));
            }
        }
        for (int dx = -8; dx <= 8; dx += 4) {
            for (int y = 1; y < openH; y++) {
                s.p(cx + dx, BY + y, (za + zb) / 2, y % 2 == 0 ? st(Blocks.WHITE_CONCRETE) : st(Blocks.LIGHT_GRAY_CONCRETE));
            }
        }
        if (!exit) {
            // luces del vestíbulo
            for (int x = cx - 6; x <= cx + 6; x += 4) {
                s.p(x, top - 1, za + 3, st(Blocks.SEA_LANTERN));
                s.p(x, top - 1, zb - 3, st(Blocks.SEA_LANTERN));
            }
        }
    }

    // ------------------------------------------------------------------ estación
    private static void stationShell(ShinBlocks s, int cx) {
        // bajada: macizo de hormigón + escalones + hueco
        for (int k = 0; k <= 20; k++) {
            int z = Z_STAIR0 + k;
            int by = GROUND - k;
            for (int dx = -7; dx <= 7; dx++) {
                for (int y = 38; y < by; y++) {
                    s.p(cx + dx, y, z, st(Blocks.GRAY_CONCRETE));
                }
            }
            for (int dx = -5; dx <= 5; dx++) {
                s.p(cx + dx, by, z, stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH, false));
                for (int y = by + 1; y <= by + 7; y++) {
                    s.p(cx + dx, y, z, k < 5 && y >= GROUND + 1 ? AIR : (y <= GROUND ? AIR : AIR));
                }
            }
            for (int y = by + 1; y <= GROUND + 5 && k >= 5; y++) {
                for (int side : new int[]{-6, 6}) {
                    s.p(cx + side, y, z, st(Blocks.LIGHT_GRAY_CONCRETE));
                }
            }
            if (k % 4 == 2) {
                s.p(cx - 5, by + 6, z, st(Blocks.SEA_LANTERN));
                s.p(cx + 5, by + 6, z, st(Blocks.SEA_LANTERN));
            }
            // barandillas
            s.p(cx - 5, by + 1, z, st(Blocks.IRON_BARS));
            s.p(cx + 5, by + 1, z, st(Blocks.IRON_BARS));
        }
        // andén: caja con paredes de 2 de grosor
        for (int z = Z_HALL0 - 1; z <= Z_HALL1 + 1; z++) {
            for (int dx = -13; dx <= 13; dx++) {
                for (int y = 40; y <= 57; y++) {
                    boolean wall = Math.abs(dx) >= 12 || y <= 42 || y >= 56 || z <= Z_HALL0 || z >= Z_HALL1;
                    if (wall) {
                        s.p(cx + dx, y, z, st(Blocks.GRAY_CONCRETE));
                    } else {
                        s.p(cx + dx, y, z, AIR);
                    }
                }
            }
        }
        // abre el extremo norte (boca de la escalera) y el sur (subida)
        for (int dx = -5; dx <= 5; dx++) {
            for (int y = 44; y <= 52; y++) {
                for (int z = Z_HALL0 - 1; z <= Z_HALL0; z++) {
                    s.p(cx + dx, y, z, AIR);
                }
                for (int z = Z_HALL1; z <= Z_HALL1 + 1; z++) {
                    s.p(cx + dx, y, z, AIR);
                }
            }
        }
        // subida (k=0..20): bloque y = 43 + k
        for (int k = 0; k <= 20; k++) {
            int z = Z_UP0 + k;
            int by = HALL_BLOCK + k;
            for (int dx = -7; dx <= 7; dx++) {
                for (int y = 38; y < by; y++) {
                    s.p(cx + dx, y, z, st(Blocks.GRAY_CONCRETE));
                }
            }
            for (int dx = -5; dx <= 5; dx++) {
                s.p(cx + dx, by, z, stairs(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, false));
                for (int y = by + 1; y <= by + 7 && y <= GROUND - 1; y++) {
                    s.p(cx + dx, y, z, AIR);
                }
                if (by + 8 <= GROUND - 1) {
                    s.p(cx + dx, by + 8, z, st(Blocks.GRAY_CONCRETE));
                }
            }
            for (int side : new int[]{-6, 6}) {
                for (int y = by + 1; y <= by + 8 && y <= GROUND; y++) {
                    s.p(cx + side, y, z, st(Blocks.LIGHT_GRAY_CONCRETE));
                }
            }
            if (k % 4 == 1) {
                s.p(cx - 5, by + 6, z, st(Blocks.SEA_LANTERN));
                s.p(cx + 5, by + 6, z, st(Blocks.SEA_LANTERN));
            }
        }
        // abre el suelo de la superficie sobre la salida
        for (int dx = -5; dx <= 5; dx++) {
            for (int z = Z_UP0 + 19; z <= Z_KIOSK1; z++) {
                for (int y = GROUND; y <= GROUND + 6; y++) {
                    if (z >= Z_KIOSK0 || y > GROUND) {
                        s.p(cx + dx, y, z, y == GROUND ? st(Blocks.SMOOTH_QUARTZ) : AIR);
                    }
                }
            }
        }
    }

    private static void stationDetail(ShinBlocks s, int cx) {
        RandomSource r = s.r;
        for (int z = Z_HALL0 + 1; z <= Z_HALL1 - 1; z++) {
            for (int dx = -11; dx <= 11; dx++) {
                int x = cx + dx;
                int ad = Math.abs(dx);
                if (ad >= 8) {
                    // andenes
                    BlockState f = (z + ad) % 6 < 3 ? st(Blocks.LIGHT_GRAY_CONCRETE) : st(Blocks.POLISHED_ANDESITE);
                    if (ad == 8) {
                        f = st(Blocks.YELLOW_CONCRETE); // línea táctil
                    }
                    s.p(x, HALL_BLOCK, z, f);
                } else if (ad == 7) {
                    s.p(x, HALL_BLOCK - 1, z, st(Blocks.LIGHT_GRAY_CONCRETE)); // reborde de servicio
                    s.p(x, HALL_BLOCK - 2, z, st(Blocks.GRAY_CONCRETE));
                } else {
                    BlockState bed = r.nextInt(3) == 0 ? st(Blocks.COBBLESTONE) : st(Blocks.GRAVEL);
                    s.p(x, HALL_BLOCK - 2, z, bed);
                    if (ad == 0) {
                        s.p(x, HALL_BLOCK - 2, z, st(Blocks.GRAY_CONCRETE));
                    } else if (z % 2 == 0 && ad >= 2 && ad <= 5) {
                        s.p(x, HALL_BLOCK - 2, z, st(Blocks.DARK_OAK_PLANKS));
                    }
                }
            }
            for (int rx : new int[]{-5, -3, 3, 5}) {
                s.p(cx + rx, HALL_BLOCK - 1, z, st(Blocks.RAIL));
            }
            // paredes laterales de azulejos con franja
            for (int side : new int[]{-11, 11}) {
                for (int y = 44; y <= 55; y++) {
                    BlockState b = y <= 46 ? st(Blocks.LIGHT_GRAY_CONCRETE) : y == 47 ? st(Blocks.BLUE_CONCRETE) : y == 48 ? st(Blocks.LIGHT_BLUE_CONCRETE) : st(Blocks.WHITE_CONCRETE);
                    s.p(cx + side, y, z, b);
                }
            }
            // luces
            if (z % 4 == 0) {
                for (int lx : new int[]{-9, 0, 9}) {
                    s.p(cx + lx, 55, z, st(Blocks.SEA_LANTERN));
                }
            }
            // pilares
            if (z % 8 == 0) {
                for (int side : new int[]{-9, 9}) {
                    for (int y = 44; y <= 55; y++) {
                        s.p(cx + side, y, z, y == 47 || y == 48 ? st(Blocks.BLUE_CONCRETE) : st(Blocks.WHITE_CONCRETE));
                    }
                    s.p(cx + side, 49, z + 1, st(Blocks.BLACK_CONCRETE));
                }
            }
            // bancos y máquinas
            if (z % 16 == 6) {
                for (int side : new int[]{-1, 1}) {
                    for (int k = 0; k < 3; k++) {
                        s.p(cx + side * 10, 44, z + k, stairs(Blocks.SPRUCE_STAIRS, side < 0 ? Direction.EAST : Direction.WEST, false));
                    }
                }
            }
            if (z % 22 == 10) {
                s.vending(cx - 10, z, Direction.EAST, 3 + z % 6);
                s.vending(cx + 10, z + 3, Direction.WEST, 12 - z % 5);
            }
            // carteles de la estación (franjas de color de línea)
            if (z % 24 == 12) {
                for (int side : new int[]{-1, 1}) {
                    for (int dz = -3; dz <= 3; dz++) {
                        for (int y = 51; y <= 53; y++) {
                            s.p(cx + side * 11, y, z + dz, y == 52 ? st(Blocks.LIME_CONCRETE) : st(Blocks.BLACK_CONCRETE));
                        }
                    }
                }
            }
        }
        // rampas de escape (escalones del andén a la vía cada 40)
        for (int k = 0; k < 3; k++) {
            int zz = Z_HALL0 + 30 + k * 40;
            for (int side : new int[]{-1, 1}) {
                s.p(cx + side * 6, HALL_BLOCK - 1, zz, st(Blocks.LIGHT_GRAY_CONCRETE));
            }
        }
        // escombros del combate
        for (int i = 0; i < 46; i++) {
            int x = cx - 7 + r.nextInt(15), z = Z_HALL0 + 6 + r.nextInt(Z_HALL1 - Z_HALL0 - 12);
            s.p(x, HALL_BLOCK, z, st(r.nextInt(3) == 0 ? Blocks.COBBLED_DEEPSLATE : Blocks.GRAY_CONCRETE_POWDER));
        }
    }

    /** Un vagón parado en la vía izquierda (x -6..-1). */
    private static void train(ShinBlocks s, int cx, int z0, int z1) {
        RandomSource r = s.r;
        for (int z = z0; z <= z1; z++) {
            for (int dx = -6; dx <= -1; dx++) {
                for (int y = 42; y <= 47; y++) {
                    int rel = y - 42;
                    boolean wall = dx == -6 || dx == -1;
                    boolean roof = y == 47;
                    boolean floor = y == 42;
                    BlockState b = AIR;
                    if (floor) {
                        b = st(Blocks.GRAY_CONCRETE);
                    } else if (roof) {
                        b = st(Blocks.WHITE_CONCRETE);
                    } else if (wall) {
                        boolean door = (z - z0) % 6 == 2 || (z - z0) % 6 == 3;
                        if (rel == 1 || rel == 5) {
                            b = st(Blocks.LIME_CONCRETE);
                        } else if (door && rel >= 2 && rel <= 4) {
                            b = st(Blocks.GRAY_CONCRETE);
                        } else if (rel >= 2 && rel <= 4) {
                            b = r.nextInt(40) == 0 ? AIR : st(Blocks.LIGHT_BLUE_STAINED_GLASS);
                        } else {
                            b = st(Blocks.LIGHT_GRAY_CONCRETE);
                        }
                    } else if (z == z0 || z == z1) {
                        b = rel >= 2 && rel <= 4 ? st(Blocks.LIGHT_BLUE_STAINED_GLASS) : st(Blocks.LIGHT_GRAY_CONCRETE);
                    } else if (rel == 4 && dx % 2 == 0 && (z - z0) % 4 == 0) {
                        b = st(Blocks.SEA_LANTERN);
                    }
                    s.p(cx + dx, y, z, b);
                }
            }
        }
        // faros / luces de cabina
        for (int dx : new int[]{-5, -2}) {
            s.p(cx + dx, 44, z1 + 1, st(Blocks.SEA_LANTERN));
        }
        // daños
        for (int i = 0; i < 4; i++) {
            s.sphereAir(cx - 6, 45 + r.nextInt(2), z0 + 2 + r.nextInt(z1 - z0 - 3), 1.6);
        }
    }

    private static void stations(ShinBlocks s, int cx) {
        // reservado: señalización adicional del andén
        for (int z = Z_HALL0 + 8; z < Z_HALL1 - 8; z += 36) {
            for (int side : new int[]{-1, 1}) {
                for (int y = 52; y <= 54; y++) {
                    s.p(cx + side * 9, y, z, st(Blocks.BLACK_CONCRETE));
                    s.p(cx + side * 9, y, z + 1, y == 53 ? st(Blocks.OCHRE_FROGLIGHT) : st(Blocks.BLACK_CONCRETE));
                }
            }
        }
    }

    // ------------------------------------------------------------------ plaza de Jogo
    private static void plaza(ShinBlocks s, int cx) {
        RandomSource r = s.r;
        for (int z = Z_PLAZA0 - 4; z <= Z_TOWER0 - 1; z++) {
            for (int dx = -36; dx <= 36; dx++) {
                int x = cx + dx;
                BlockState b = s.asphalt(x, z);
                int n = Math.floorMod((x * 7349) ^ (z * 9151), 100);
                if (n < 9) {
                    b = st(Blocks.BLACKSTONE);
                } else if (n < 12) {
                    b = st(Blocks.MAGMA_BLOCK);
                } else if (n < 16) {
                    b = st(Blocks.COBBLED_DEEPSLATE);
                }
                if (Math.abs(dx) >= 30) {
                    b = s.sidewalk(x, z);
                }
                s.p(x, GROUND, z, b);
            }
        }
        // grietas de lava (venas decorativas bajo vidrio... bordeadas de piedra negra)
        for (int i = 0; i < 7; i++) {
            double ang = r.nextDouble() * Math.PI * 2;
            int px = cx + (int) (Math.cos(ang) * (8 + r.nextInt(20)));
            int pz = PLAZA_CZ + (int) (Math.sin(ang) * (8 + r.nextInt(26)));
            int len = 8 + r.nextInt(10);
            double dx = Math.cos(ang + 1.2), dz = Math.sin(ang + 1.2);
            for (int k = 0; k < len; k++) {
                int x = px + (int) (dx * k + Math.sin(k * 0.7)), z = pz + (int) (dz * k);
                s.p(x, GROUND, z, st(Blocks.MAGMA_BLOCK));
                s.p(x + 1, GROUND, z, st(Blocks.BLACKSTONE));
                s.p(x - 1, GROUND, z, st(Blocks.BLACKSTONE));
                if (k % 3 == 0) {
                    s.p(x, GROUND - 1, z, st(Blocks.LAVA));
                    s.p(x, GROUND, z, st(Blocks.ORANGE_STAINED_GLASS));
                }
            }
        }
        // cráteres pequeños y coches quemados
        for (int i = 0; i < 9; i++) {
            int x = cx - 28 + r.nextInt(57), z = Z_PLAZA0 + 6 + r.nextInt(Z_PLAZA1 - Z_PLAZA0 - 12);
            double rad = 1.8 + r.nextDouble() * 2.2;
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d <= rad) {
                        s.p(x + dx, GROUND, z + dz, st(Blocks.BLACKSTONE));
                        s.p(x + dx, GROUND - 1, z + dz, d < rad - 1 ? st(Blocks.MAGMA_BLOCK) : st(Blocks.STONE));
                    }
                }
            }
        }
        for (int i = 0; i < 10; i++) {
            int x = cx - 30 + r.nextInt(58), z = Z_PLAZA0 + 8 + r.nextInt(Z_PLAZA1 - Z_PLAZA0 - 16);
            s.car(x, z, r.nextBoolean(), 7 + r.nextInt(8), true);
        }
        // farolas rotas
        for (int z = Z_PLAZA0 + 4; z < Z_PLAZA1 - 4; z += 14) {
            s.lamp(cx - 32, z, 1);
            s.lamp(cx + 32, z + 7, -1);
        }
        // abre la entrada de la torre
        for (int dx = -6; dx <= 6; dx++) {
            for (int y = BY; y <= BY + 8; y++) {
                for (int z = Z_TOWER0; z <= Z_TOWER0 + 5; z++) {
                    s.p(cx + dx, y, z, AIR);
                }
            }
        }
    }

    /** Cuatro refugios con techo: tienda, parada de autobús, casilla de policía y marquesina. */
    private static void shelters(ShinBlocks s, int cx) {
        // 1. tienda de conveniencia
        shed(s, cx - 29, cx - 18, 438, 447, 6, true);
        // 2. parada de autobús (marquesina abierta)
        canopy(s, cx + 18, cx + 29, 436, 445, 5);
        // 3. koban
        shed(s, cx - 29, cx - 20, 478, 485, 6, false);
        // 4. marquesina de gasolinera
        canopy(s, cx + 15, cx + 29, 476, 486, 6);
    }

    private static void shed(ShinBlocks s, int xa, int xb, int za, int zb, int h, boolean store) {
        for (int x = xa; x <= xb; x++) {
            for (int z = za; z <= zb; z++) {
                boolean edge = x == xa || x == xb || z == za || z == zb;
                for (int y = BY; y < BY + h; y++) {
                    int rel = y - BY;
                    BlockState b = AIR;
                    if (edge) {
                        b = (rel >= 1 && rel <= 3 && !(x == xa || x == xb)) ? st(Blocks.GLASS) : (store ? (rel == 4 ? st(Blocks.LIGHT_BLUE_CONCRETE) : st(Blocks.WHITE_CONCRETE)) : (rel == 4 ? st(Blocks.BLUE_CONCRETE) : st(Blocks.WHITE_CONCRETE)));
                        if (x == xa || x == xb) {
                            b = rel >= 1 && rel <= 3 && (z - za) % 3 == 1 ? st(Blocks.GLASS) : st(Blocks.WHITE_CONCRETE);
                        }
                    }
                    s.p(x, y, z, b);
                }
                s.p(x, BY + h, z, st(Blocks.GRAY_CONCRETE));
                s.p(x, BY + h - 1, z, edge ? st(Blocks.GRAY_CONCRETE) : (((x + z) % 4 == 0) ? st(Blocks.SEA_LANTERN) : st(Blocks.LIGHT_GRAY_CONCRETE)));
            }
        }
        // puerta hacia el centro de la plaza (lado -X→+X según posición)
        int zc = (za + zb) / 2;
        int doorX = xa < s.cx ? xb : xa;
        for (int dz = -1; dz <= 1; dz++) {
            for (int y = BY; y <= BY + 2; y++) {
                s.p(doorX, y, zc + dz, AIR);
            }
        }
        // estanterías / mostrador
        for (int x = xa + 2; x <= xb - 2; x += 2) {
            s.p(x, BY, za + 2, st(store ? Blocks.BOOKSHELF : Blocks.SPRUCE_PLANKS));
            s.p(x, BY + 1, za + 2, st(store ? Blocks.ORANGE_CONCRETE : Blocks.LANTERN));
        }
    }

    private static void canopy(ShinBlocks s, int xa, int xb, int za, int zb, int h) {
        for (int x = xa; x <= xb; x++) {
            for (int z = za; z <= zb; z++) {
                s.p(x, BY + h, z, st(Blocks.LIGHT_GRAY_CONCRETE));
                s.p(x, BY + h + 1, z, x == xa || x == xb || z == za || z == zb ? st(Blocks.YELLOW_CONCRETE) : st(Blocks.GRAY_CONCRETE));
                if (((x - xa) % 4 == 2) && ((z - za) % 4 == 2)) {
                    s.p(x, BY + h - 1, z, st(Blocks.SEA_LANTERN));
                }
            }
        }
        for (int x : new int[]{xa, xb}) {
            for (int z : new int[]{za, zb, (za + zb) / 2}) {
                for (int y = BY; y < BY + h; y++) {
                    s.p(x, y, z, st(Blocks.IRON_BLOCK));
                }
            }
        }
        for (int x = xa + 2; x <= xb - 2; x += 3) {
            s.p(x, BY, za + 1, stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH, false));
        }
    }

    // ------------------------------------------------------------------ torre de ascenso
    private static void tower(ShinBlocks s, int cx) {
        int xa = cx - 16, xb = cx + 16, za = Z_TOWER0, zb = Z_TOWER1;
        s.building(xa, xb, za, zb, ROOF0 - GROUND, 3, 1, false, GROUND);
        // vaciar el interior de la planta baja hasta el vestíbulo y abrir la entrada
        for (int dx = -6; dx <= 6; dx++) {
            for (int y = BY; y <= BY + 8; y++) {
                for (int z = Z_TOWER0; z <= Z_TOWER0 + 5; z++) {
                    s.p(cx + dx, y, z, AIR);
                }
            }
        }
        for (int dx = -15; dx <= 15; dx++) {
            for (int z = za + 1; z <= zb - 1; z++) {
                s.p(cx + dx, GROUND, z, ((dx + z) % 2 == 0) ? st(Blocks.SMOOTH_QUARTZ) : st(Blocks.POLISHED_ANDESITE));
            }
        }
        // escalera principal
        for (int k = 0; k <= 40; k++) {
            int z = Z_STAIR_T + k;
            int by = GROUND + k;
            for (int dx = -6; dx <= 6; dx++) {
                for (int y = GROUND + 1; y < by; y++) {
                    s.p(cx + dx, y, z, st(Blocks.GRAY_CONCRETE));
                }
                s.p(cx + dx, by, z, Math.abs(dx) == 6 ? st(Blocks.GRAY_CONCRETE) : stairs(Blocks.QUARTZ_STAIRS, Direction.SOUTH, false));
                for (int y = by + 1; y <= by + 7 && y < ROOF0; y++) {
                    s.p(cx + dx, y, z, Math.abs(dx) == 6 ? st(Blocks.GRAY_CONCRETE) : AIR);
                }
                if (by + 8 < ROOF0 && Math.abs(dx) < 6) {
                    s.p(cx + dx, by + 8, z, st(Blocks.GRAY_CONCRETE));
                }
            }
            if (k % 4 == 0) {
                s.p(cx - 5, by + 6, z, st(Blocks.SEA_LANTERN));
                s.p(cx + 5, by + 6, z, st(Blocks.SEA_LANTERN));
            }
        }
        // techo plano al final y salida a la azotea
        for (int dx = -15; dx <= 15; dx++) {
            for (int z = Z_STAIR_T + 41; z <= zb; z++) {
                s.p(cx + dx, ROOF0, z, st(Blocks.GRAY_CONCRETE));
            }
        }
        // parapeto con hueco en el extremo sur para saltar
        for (int dx = -16; dx <= 16; dx++) {
            if (Math.abs(dx) <= 7) {
                s.p(cx + dx, ROOF0 + 1, zb, AIR);
            }
        }
        // carteles verticales en la torre
        for (int y = ROOF0 - 18; y < ROOF0 - 3; y++) {
            s.p(cx - 1, y, za - 1, y % 3 == 0 ? st(Blocks.BLACK_CONCRETE) : st(Blocks.PEARLESCENT_FROGLIGHT));
            s.p(cx, y, za - 1, y % 3 == 0 ? st(Blocks.BLACK_CONCRETE) : st(Blocks.PEARLESCENT_FROGLIGHT));
        }
    }

    // ------------------------------------------------------------------ azoteas
    private static void parkourRoof(ShinBlocks s, int cx, int[] rf, int idx) {
        RandomSource r = s.r;
        int za = rf[0], zb = rf[1], xa = cx + rf[2], xb = cx + rf[3], y = rf[4];
        int h = y - GROUND;
        s.building(xa, xb, za, zb, h, (idx + 1) % 4, 1, idx % 3 == 1, GROUND);
        // el parapeto se retira para poder saltar; se deja un reborde bajo
        for (int x = xa; x <= xb; x++) {
            for (int z = za; z <= zb; z++) {
                s.p(x, y + 1, z, AIR);
                for (int dy = 2; dy < 14; dy++) {
                    s.p(x, y + dy, z, AIR);
                }
                s.p(x, y, z, ((x + z) % 7 == 0) ? st(Blocks.LIGHT_GRAY_CONCRETE) : st(Blocks.GRAY_CONCRETE));
            }
        }
        // obstáculos saltables: tuberías, unidades de aire y vallas
        int n = 1 + (xb - xa) * (zb - za) / 40;
        for (int i = 0; i < n; i++) {
            int x = xa + 1 + r.nextInt(Math.max(1, xb - xa - 1)), z = za + 2 + r.nextInt(Math.max(1, zb - za - 3));
            switch (r.nextInt(3)) {
                case 0 -> {
                    s.p(x, y + 1, z, st(Blocks.LIGHT_GRAY_CONCRETE));
                    s.p(x, y + 2, z, st(Blocks.IRON_BARS));
                }
                case 1 -> {
                    for (int dx = 0; dx < 2; dx++) {
                        s.p(Math.min(xb, x + dx), y + 1, z, st(Blocks.GRAY_CONCRETE));
                    }
                    s.p(x, y + 2, z, st(Blocks.IRON_BARS));
                }
                default -> {
                    s.p(x, y + 1, z, st(Blocks.IRON_BARS));
                    s.p(Math.min(xb, x + 1), y + 1, z, st(Blocks.IRON_BARS));
                }
            }
        }
        // luz y antena
        s.p(xb, y + 1, zb, st(Blocks.IRON_BARS));
        s.p(xb, y + 2, zb, st(Blocks.IRON_BARS));
        s.p(xb, y + 3, zb, st(Blocks.SHROOMLIGHT));
        // cartel de neón sobre la pared contigua
        s.p(xa, y + 1, za, st(Blocks.SEA_LANTERN));
    }

    /** Suelo del cañón de calle bajo las azoteas y edificios altos a ambos lados. */
    private static void canyon(ShinBlocks s, int cx) {
        s.street(Z_TOWER1 + 1, Z_GOJO1 + 40, 9, 6);
        for (int z = Z_TOWER1 + 4; z < Z_GOJO1; z += 15) {
            s.car(cx + (z % 2 == 0 ? -4 : 3), z, true, 1 + (z % 12), z % 3 == 0);
            s.lamp(cx - 12, z, 1);
        }
        // paredes altas laterales del cañón
        city(s, cx, Z_TOWER1 + 3, Z_GOJO1 + 2, 20, 70, 50, 105, false, new int[0][]);
    }

    // ------------------------------------------------------------------ azotea de Gojo
    private static void gojoRoof(ShinBlocks s, int cx) {
        RandomSource r = s.r;
        int xa = cx - GOJO_HW, xb = cx + GOJO_HW, za = Z_GOJO0, zb = Z_GOJO1;
        int h = GOJO_Y - GROUND;
        s.building(xa, xb, za, zb, h, 3, 1, false, GROUND);
        for (int x = xa; x <= xb; x++) {
            for (int z = za; z <= zb; z++) {
                for (int dy = 1; dy < 30; dy++) {
                    s.p(x, GOJO_Y + dy, z, AIR);
                }
                boolean edge = x == xa || x == xb || z == za || z == zb;
                s.p(x, GOJO_Y, z, ((x / 4 + z / 4) % 2 == 0) ? st(Blocks.GRAY_CONCRETE) : st(Blocks.LIGHT_GRAY_CONCRETE));
                if (edge) {
                    s.p(x, GOJO_Y + 1, z, st(Blocks.STONE_BRICK_WALL));
                    s.p(x, GOJO_Y + 2, z, (x + z) % 3 == 0 ? st(Blocks.LANTERN) : st(Blocks.IRON_BARS));
                }
            }
        }
        // entrada: hueco en el parapeto norte y salida sur
        for (int dx = -7; dx <= 7; dx++) {
            for (int dy = 1; dy <= 3; dy++) {
                s.p(cx + dx, GOJO_Y + dy, za, AIR);
                if (Math.abs(dx) <= 6) {
                    s.p(cx + dx, GOJO_Y + dy, zb, AIR);
                }
            }
        }
        int cz = (za + zb) / 2;
        // helipuerto
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -14; dz <= 14; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 14) {
                    BlockState b = d >= 12.5 ? st(Blocks.YELLOW_CONCRETE) : st(Blocks.GRAY_CONCRETE);
                    boolean hh = (Math.abs(dx) == 4 && Math.abs(dz) <= 6) || (Math.abs(dz) <= 0 && Math.abs(dx) <= 4);
                    if (hh) {
                        b = st(Blocks.WHITE_CONCRETE);
                    }
                    if (d < 12.5 && (dx + dz) % 9 == 0 && r.nextInt(3) == 0) {
                        b = st(Blocks.CRACKED_STONE_BRICKS);
                    }
                    s.p(cx + dx, GOJO_Y, cz + dz, b);
                }
            }
        }
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            s.p(cx + (int) Math.round(Math.cos(a) * 14), GOJO_Y + 1, cz + (int) Math.round(Math.sin(a) * 14), st(Blocks.SEA_LANTERN));
        }
        // coberturas: contenedores y unidades de aire grandes
        int[][] cover = {{-26, -26}, {24, -24}, {-30, 4}, {28, 6}, {-22, 28}, {22, 30}, {-8, -34}, {10, 34}, {-34, -8}, {34, -6}};
        for (int i = 0; i < cover.length; i++) {
            int x0 = cx + cover[i][0], z0 = cz + cover[i][1];
            int w = 6 + r.nextInt(3), dpt = 3 + r.nextInt(3), hh = 3 + r.nextInt(2);
            if (i % 3 == 0) {
                BlockState col = conc(1 + (i * 5) % 12);
                for (int dx = 0; dx < w; dx++) {
                    for (int dz = 0; dz < dpt; dz++) {
                        for (int dy = 1; dy <= hh; dy++) {
                            boolean rib = dx % 2 == 0;
                            s.p(x0 + dx, GOJO_Y + dy, z0 + dz, rib ? col : st(Blocks.IRON_BLOCK));
                        }
                    }
                }
            } else {
                for (int dx = 0; dx < w; dx++) {
                    for (int dz = 0; dz < dpt; dz++) {
                        for (int dy = 1; dy <= hh; dy++) {
                            s.p(x0 + dx, GOJO_Y + dy, z0 + dz, dy == hh ? st(Blocks.LIGHT_GRAY_CONCRETE) : (dx % 3 == 1 ? st(Blocks.IRON_BARS) : st(Blocks.GRAY_CONCRETE)));
                        }
                    }
                }
            }
        }
        // dos tanques de agua cilíndricos
        for (int[] t : new int[][]{{-30, -30}, {31, 28}}) {
            int tx = cx + t[0], tz = cz + t[1];
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d <= 3.2) {
                        for (int dy = 1; dy <= 8; dy++) {
                            if (d >= 2.2 || dy == 8) {
                                s.p(tx + dx, GOJO_Y + dy, tz + dz, dy % 3 == 0 ? st(Blocks.IRON_BLOCK) : st(Blocks.SPRUCE_PLANKS));
                            }
                        }
                    }
                }
            }
        }
        // torres de antena en las esquinas
        for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
                int ax = cx + sx * (GOJO_HW - 3), az = cz + sz * 40;
                for (int dy = 1; dy <= 22; dy++) {
                    s.p(ax, GOJO_Y + dy, az, st(Blocks.IRON_BARS));
                    if (dy % 5 == 0) {
                        s.p(ax + 1, GOJO_Y + dy, az, st(Blocks.IRON_BARS));
                        s.p(ax - 1, GOJO_Y + dy, az, st(Blocks.IRON_BARS));
                    }
                }
                s.p(ax, GOJO_Y + 23, az, st(Blocks.SHROOMLIGHT));
            }
        }
    }

    private static void exitStairs(ShinBlocks s, int cx) {
        for (int k = 0; k <= 40; k++) {
            int z = Z_EXIT0 + k;
            int by = GOJO_Y - 1 - k;
            for (int dx = -6; dx <= 6; dx++) {
                s.p(cx + dx, by, z, stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH, false));
                s.p(cx + dx, by - 1, z, st(Blocks.LIGHT_GRAY_CONCRETE));
                for (int y = by + 1; y <= by + 4; y++) {
                    s.p(cx + dx, y, z, AIR);
                }
            }
            for (int side : new int[]{-7, 7}) {
                s.p(cx + side, by + 1, z, st(Blocks.IRON_BARS));
                s.p(cx + side, by + 2, z, st(Blocks.IRON_BARS));
                s.p(cx + side, by, z, st(Blocks.LIGHT_GRAY_CONCRETE));
            }
            if (k % 8 == 0) {
                for (int side : new int[]{-5, 0, 5}) {
                    for (int y = GROUND + 1; y < by - 1; y++) {
                        s.p(cx + side, y, z, st(Blocks.LIGHT_GRAY_CONCRETE));
                        s.p(cx + side + 1, y, z, st(Blocks.LIGHT_GRAY_CONCRETE));
                    }
                }
            }
            if (k % 6 == 3) {
                s.p(cx - 7, by + 3, z, st(Blocks.SEA_LANTERN));
                s.p(cx + 7, by + 3, z, st(Blocks.SEA_LANTERN));
            }
        }
        // rellano plano antes de la escalera
        for (int dx = -6; dx <= 6; dx++) {
            for (int z = Z_GOJO1 + 1; z < Z_EXIT0; z++) {
                s.p(cx + dx, GOJO_Y, z, st(Blocks.GRAY_CONCRETE));
                s.p(cx + dx, GOJO_Y - 1, z, st(Blocks.LIGHT_GRAY_CONCRETE));
            }
        }
    }

    // ------------------------------------------------------------------ calle final
    private static void finalStreet(ShinBlocks s, int cx) {
        RandomSource r = s.r;
        for (int z = Z_FINAL0; z <= Z_FINAL1; z++) {
            for (int dx = -75; dx <= 75; dx++) {
                int x = cx + dx;
                double d = Math.hypot(dx, z - FINAL_CZ);
                BlockState b;
                if (d <= FINAL_R) {
                    b = s.asphalt(x, z);
                    int n = Math.floorMod((x * 7349) ^ (z * 9151), 100);
                    if (n < 6) {
                        b = st(Blocks.COBBLED_DEEPSLATE);
                    } else if (n < 8) {
                        b = st(Blocks.BLACKSTONE);
                    }
                    if (d > FINAL_R - 3) {
                        b = st(Blocks.YELLOW_CONCRETE);
                    }
                    if (Math.abs(dx) <= 1 && z % 6 < 3 && d > 6) {
                        b = st(Blocks.WHITE_CONCRETE);
                    }
                } else {
                    b = Math.abs(dx) <= 9 ? s.asphalt(x, z) : s.sidewalk(x, z);
                    if (Math.abs(dx) == 9) {
                        b = st(Blocks.SMOOTH_STONE);
                    }
                }
                s.p(x, GROUND, z, b);
            }
        }
        // restos en el perímetro del círculo
        for (int i = 0; i < 70; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            int x = cx + (int) (Math.cos(a) * (FINAL_R - 2 - r.nextInt(12)));
            int z = FINAL_CZ + (int) (Math.sin(a) * (FINAL_R - 2 - r.nextInt(12)));
            int hh = 1 + r.nextInt(3);
            for (int dy = 0; dy < hh; dy++) {
                s.p(x, BY + dy, z, st(r.nextBoolean() ? Blocks.COBBLED_DEEPSLATE : Blocks.GRAY_CONCRETE));
            }
        }
        for (int i = 0; i < 14; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            int x = cx + (int) (Math.cos(a) * (14 + r.nextInt(44)));
            int z = FINAL_CZ + (int) (Math.sin(a) * (14 + r.nextInt(44)));
            s.car(x, z, r.nextBoolean(), 1 + r.nextInt(14), true);
        }
        for (int a = 0; a < 12; a++) {
            double ang = a * Math.PI / 6;
            s.lamp(cx + (int) (Math.cos(ang) * (FINAL_R - 1)), FINAL_CZ + (int) (Math.sin(ang) * (FINAL_R - 1)), a % 2 == 0 ? 1 : -1);
        }
    }

    private static void finalRuins(ShinBlocks s, int cx) {
        // calle de acceso en el norte
        s.street(Z_FINAL0 - 1, FINAL_CZ - FINAL_R, 9, 5);
        city(s, cx, Z_FINAL0, FINAL_CZ - 40, 15, 72, 30, 80, true, new int[0][]);
        // anillo de edificios destrozados alrededor de la plaza
        RandomSource r = s.r;
        for (int side : new int[]{-1, 1}) {
            for (int z = FINAL_CZ - 36; z < Z_FINAL1 - 8; z += 20) {
                int hh = 40 + r.nextInt(70);
                int xa = side < 0 ? cx - 72 : cx + FINAL_R + 2;
                int xb = side < 0 ? cx - FINAL_R - 2 : cx + 72;
                int len = 16 + r.nextInt(8);
                s.building(xa, xb, z, Math.min(Z_FINAL1, z + len), hh, r.nextInt(4), side < 0 ? 1 : -1, true, GROUND);
            }
        }
        // fondo
        for (int x = cx - 72; x < cx + 72; x += 24) {
            s.building(x, x + 22, Z_FINAL1 - 14, Z_FINAL1, 60 + r.nextInt(60), r.nextInt(4), 1, true, GROUND);
        }
    }
}
