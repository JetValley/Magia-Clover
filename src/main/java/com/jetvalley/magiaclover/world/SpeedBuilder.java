package com.jetvalley.magiaclover.world;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GlazedTerracottaBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

import static com.jetvalley.magiaclover.world.DungeonBuilder.*;

/**
 * Mazmorra Godspeed: el Circuito Relámpago. Una pista flotante de cuarzo y cobre en un cielo de tormenta:
 * hangar de salida, carril de impulso con pulsos eléctricos, arena, circuito de saltos con placas de impulso sobre agua cargada,
 * cámara del centinela, galería del trueno, descanso, pista de aceleración y la arena de Kairós.
 */
final class SpeedBuilder {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private SpeedBuilder() {
    }

    /** Placa de impulso: terracota vidriada azul con flechas hacia delante (el suelo "especial" de la mazmorra). */
    static void boostPad(Job j, int x, int z, int sx, int sz, int dx, int dz) {
        Direction f = dx > 0 ? Direction.EAST : dx < 0 ? Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        BlockState arrow = Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA.defaultBlockState().setValue(GlazedTerracottaBlock.FACING, f);
        for (int i = 0; i < sx; i++) {
            for (int k = 0; k < sz; k++) {
                set(j, x + i, j.by - 1, z + k, arrow);
            }
        }
        for (int k = 0; k < sz; k++) {
            set(j, x - 1, j.by - 1, z + k, Blocks.SEA_LANTERN.defaultBlockState());
            set(j, x + sx, j.by - 1, z + k, Blocks.SEA_LANTERN.defaultBlockState());
        }
        trap(j, DungeonData.TR_BOOST, x, j.by, z, dx, dz, sx, sz, 0);
    }

    /** Pasillo de pulsos: franjas de pista en el suelo y un pulso eléctrico que barre el carril. */
    static void sweepLane(Job j, int x, int z, int w, int len, int phase) {
        for (int zz = z; zz < z + len; zz++) {
            for (int xx = x; xx < x + w; xx++) {
                boolean stripe = Math.floorMod(zz - z, 6) < 2;
                set(j, xx, j.by - 1, zz, stripe ? Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState() : j.p.floor);
            }
        }
        trap(j, DungeonData.TR_SWEEP, x, j.by, z, 0, 1, w, len, phase);
    }


    // ------------------------------------------------------------------ física de los saltos (misma que el servidor)
    /** Factor medido en juego: alcance real / alcance del modelo. */
    static final double REAL = 1.0;

    /** Devuelve {vel. horizontal inicial, impulso vertical} para recorrer R bloques y aterrizar a dy de altura, o null. */
    static double[] solveJump(double reach, double dy) {
        for (int u = 40; u <= 130; u += 2) {
            double up = u / 100.0;
            double lo = 0.4, hi = 2.3;
            for (int it = 0; it < 40; it++) {
                double m = (lo + hi) / 2;
                double d = landDist(m, up, dy);
                if (d < 0 || d < reach) {
                    lo = m;
                } else {
                    hi = m;
                }
            }
            double d = landDist(hi, up, dy);
            if (d < 0 || Math.abs(d - reach) > 0.08 || hi > 2.2) {
                continue;
            }
            double[] ac = apexAndClear(hi, up, dy, reach - 2.5);
            if (ac[0] >= dy + 0.5 && ac[1] >= dy + 0.25) {
                return new double[]{hi, up};
            }
        }
        return null;
    }

    private static double landDist(double hs, double up, double dy) {
        double y = 0, vy = up, d = 0;
        for (int n = 1; n < 120; n++) {
            y += vy;
            d += hs * Math.pow(0.91, n - 1);
            vy = (vy - 0.08) * 0.98;
            if (vy < 0 && y <= dy) {
                return d;
            }
        }
        return -1;
    }

    private static double[] apexAndClear(double hs, double up, double dy, double nearDist) {
        double y = 0, vy = up, d = 0, apex = 0, clear = Double.NaN;
        for (int n = 1; n < 120; n++) {
            y += vy;
            d += hs * Math.pow(0.91, n - 1);
            apex = Math.max(apex, y);
            if (Double.isNaN(clear) && d >= nearDist) {
                clear = y;
            }
            vy = (vy - 0.08) * 0.98;
            if (vy < 0 && y <= dy) {
                break;
            }
        }
        return new double[]{apex, Double.isNaN(clear) ? 99 : clear};
    }

    /** Altura (sobre la placa) a la que vuela quien sale con (hs, up) al llegar a la distancia dist. */
    static double heightAt(double hs, double up, double dist) {
        double y = 0, vy = up, d = 0;
        for (int n = 1; n < 120; n++) {
            y += vy;
            d += hs * Math.pow(0.91, n - 1);
            if (d >= dist) {
                return y;
            }
            vy = (vy - 0.08) * 0.98;
        }
        return -9;
    }

    /** Impulso (hs 1.5) que pasa por encima de una valla de altura wallH situada a dist bloques de la placa. */
    static int phaseWall(double dist, double wallH) {
        for (int u = 50; u <= 130; u += 2) {
            double up = u / 100.0;
            if (heightAt(1.5, up, dist) >= wallH + 0.5 && landDist(1.5, up, 0) >= dist + 2.5) {
                return phaseFor(new double[]{1.5, up});
            }
        }
        return phaseFor(new double[]{1.5, 1.0});
    }

    static int phaseFor(double[] hu) {
        if (hu == null) {
            hu = new double[]{1.4, 0.9};
        }
        return (int) Math.round(hu[0] * 100) * 1000 + (int) Math.round(hu[1] * 100);
    }

    /** Placa con impulso calculado, a una altura de suelo dada. */
    static void boostPadAt(Job j, int x, int z, int sx, int sz, int dx, int dz, int phase, int floorY) {
        int old = j.by;
        j.by = floorY + 1;
        Direction f = dx > 0 ? Direction.EAST : dx < 0 ? Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        BlockState arrow = Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA.defaultBlockState().setValue(GlazedTerracottaBlock.FACING, f);
        for (int i = 0; i < sx; i++) {
            for (int k = 0; k < sz; k++) {
                set(j, x + i, floorY, z + k, arrow);
            }
        }
        trap(j, DungeonData.TR_BOOST, x, floorY + 1, z, dx, dz, sx, sz, phase);
        j.by = old;
    }

    /** Isla o plataforma: columna sólida hasta el fondo del foso. */
    static void island(Job j, int x0, int z0, int sx, int sz, int fy, int pitBottom) {
        for (int x = x0; x < x0 + sx; x++) {
            for (int z = z0; z < z0 + sz; z++) {
                boolean edge = x == x0 || z == z0 || x == x0 + sx - 1 || z == z0 + sz - 1;
                set(j, x, fy, z, edge ? j.p.floor2 : ((x + z) % 4 == 0 ? j.p.floor2 : j.p.floor));
                if (edge || (x + z) % 3 == 0) {
                    for (int y = pitBottom + 1; y < fy; y++) {
                        set(j, x, y, z, j.p.wall);
                    }
                }
            }
        }
        // balizas en las esquinas
        set(j, x0, fy, z0, Blocks.SEA_LANTERN.defaultBlockState());
        set(j, x0 + sx - 1, fy, z0, Blocks.SEA_LANTERN.defaultBlockState());
        set(j, x0, fy, z0 + sz - 1, Blocks.SEA_LANTERN.defaultBlockState());
        set(j, x0 + sx - 1, fy, z0 + sz - 1, Blocks.SEA_LANTERN.defaultBlockState());
    }

    private static final class Isl {
        int x0, z0, sx, sz, fy;

        Isl(int x0, int z0, int sx, int sz, int fy) {
            this.x0 = x0;
            this.z0 = z0;
            this.sx = sx;
            this.sz = sz;
            this.fy = fy;
        }

        double cxw() {
            return x0 + sx / 2.0;
        }

        double czw() {
            return z0 + sz / 2.0;
        }
    }

    /**
     * Salto desde una isla/plataforma: placa en el borde de salida (dir: 'F' adelante, 'L' izquierda (-x), 'R' derecha (+x))
     * con el impulso exacto para llegar a la isla de destino (sizeX x sizeZ) a dd bloques de centro a centro y dy de diferencia.
     */
    static Isl hop(Job j, List<Isl> all, Isl from, char dir, int dd, int dy, int sizeX, int sizeZ) {
        int dx = dir == 'R' ? 1 : dir == 'L' ? -1 : 0;
        int dz = dir == 'F' ? 1 : 0;
        double px, pz; // borde de entrada de la placa (por donde se pisa) en la dirección del salto
        int padX, padZ, padSx, padSz;
        if (dz == 1) {
            px = from.cxw();
            pz = from.z0 + from.sz - 2.25;
            padX = (int) Math.round(px - 2.5);
            padZ = from.z0 + from.sz - 2;
            padSx = 5;
            padSz = 2;
        } else if (dx == 1) {
            px = from.x0 + from.sx - 2.25;
            pz = from.czw();
            padX = from.x0 + from.sx - 2;
            padZ = (int) Math.round(pz - 2.5);
            padSx = 2;
            padSz = 5;
        } else {
            px = from.x0 + 2.25;
            pz = from.czw();
            padX = from.x0;
            padZ = (int) Math.round(pz - 2.5);
            padSx = 2;
            padSz = 5;
        }
        double tx = from.cxw() + dx * dd, tz = from.czw() + dz * dd;
        Isl to = new Isl((int) Math.round(tx - sizeX / 2.0), (int) Math.round(tz - sizeZ / 2.0), sizeX, sizeZ, from.fy + dy);
        double reach = (dx != 0 ? Math.abs(to.cxw() - px) : Math.abs(to.czw() - pz)) / REAL;
        boostPadAt(j, padX, padZ, padSx, padSz, dx, dz, phaseFor(solveJump(reach, dy)), from.fy);
        all.add(to);
        return to;
    }

    /** Pared con hueco de 3 bloques (a un lado u otro). */
    static void slalomWall(Job j, int cx, int hw, int z, int h, boolean gapLeft) {
        for (int x = cx - hw; x <= cx + hw; x++) {
            if (gapLeft ? x <= cx - hw + 2 : x >= cx + hw - 2) {
                continue;
            }
            for (int y = j.by; y < j.by + h - 1; y++) {
                set(j, x, y, z, y == j.by + h - 2 ? Blocks.SEA_LANTERN.defaultBlockState() : j.p.wall2);
            }
        }
    }

    /** Hueco en el suelo sobre una cubeta de agua (inofensiva): hay que cruzarlo con una placa o saltando. */
    static void waterGap(Job j, int cx, int hw, int z0, int len) {
        BlockState water = Blocks.WATER.defaultBlockState();
        for (int x = cx - hw; x <= cx + hw; x++) {
            for (int z = z0; z < z0 + len; z++) {
                set(j, x, j.by - 1, z, AIR);
                set(j, x, j.by - 4, z, j.p.wall);
                set(j, x, j.by - 3, z, water);
                set(j, x, j.by - 2, z, water);
            }
        }
        for (int y = j.by - 4; y <= j.by - 2; y++) {
            for (int x = cx - hw - 1; x <= cx + hw + 1; x++) {
                set(j, x, y, z0 - 1, j.p.wall);
                set(j, x, y, z0 + len, j.p.wall);
            }
            for (int z = z0 - 1; z <= z0 + len; z++) {
                set(j, cx - hw - 1, y, z, j.p.wall);
                set(j, cx + hw + 1, y, z, j.p.wall);
            }
        }
    }

    /** Valla baja que hay que saltar. */
    static void hurdle(Job j, int cx, int hw, int z, int height) {
        for (int x = cx - hw; x <= cx + hw; x++) {
            for (int y = 0; y < height; y++) {
                set(j, x, j.by + y, z, y == height - 1 ? j.p.trim : j.p.wall);
            }
        }
    }

    /** Emboscada: al pasar por aquí aparecen enemigos más adelante. kind: 0 chispas, 1 mixto, 2 pesado. */
    static void ambush(Job j, int x, int z, int kind) {
        trap(j, DungeonData.TR_AMBUSH, x, j.by, z, 0, 1, kind, 0, 0);
    }

    /** Punto de guardado: si caes al agua del foso reapareces en el último que tocaste. */
    static void checkpoint(Job j, int idx, int x, int y, int z) {
        trap(j, DungeonData.TR_CHECK, x, y, z, 0, 0, idx, 0, j.in.id);
    }

    private static void door(List<int[]> doors, int prevEnd, int z) {
        doors.add(new int[]{prevEnd, z, 2, 5});
    }

    static void plan(Job j) {
        DungeonData.Instance in = j.in;
        int cx = j.cx;
        int z0 = in.origin.getZ();
        RandomSource r = j.r;
        j.by = FY;
        final int by = FY;
        List<int[]> doors = new ArrayList<>();

        // ------------------------------------------------------------ 1. HANGAR DE SALIDA
        int z = z0;
        int len = 34, hw = 12, h = 13;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_ENTRY, cx - hw, by, z + 1, cx + hw, by + h, z + len - 2);
        entryDecor(j, hw, z, len, h);
        in.spawn = new BlockPos0(cx, by, z + 9).pos();
        // línea de salida: franjas cuadriculadas
        for (int x = cx - hw; x <= cx + hw; x++) {
            set(j, x, by - 1, z + len - 5, (x & 1) == 0 ? Blocks.WHITE_CONCRETE.defaultBlockState() : Blocks.BLACK_CONCRETE.defaultBlockState());
            set(j, x, by - 1, z + len - 4, (x & 1) == 1 ? Blocks.WHITE_CONCRETE.defaultBlockState() : Blocks.BLACK_CONCRETE.defaultBlockState());
        }
        flush(j);
        int prevEnd = z + len - 1;
        z += len;

        // ------------------------------------------------------------ 2. CARRIL DE IMPULSO (largo)
        len = 230;
        hw = 4;
        h = 8;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_CORR, cx - hw, by, z + 1, cx + hw, by + h - 1, z + len - 2);
        sideLights(j, hw, z, len, h, 5, 4);
        for (int s0 = 6; s0 < len - 14; s0 += 100) {
            int sl = Math.min(100, len - 8 - s0);
            sweepLane(j, cx - hw, z + s0, 2 * hw + 1, sl, 0);
            sweepLane(j, cx - hw, z + s0, 2 * hw + 1, sl, 55);
        }
        for (int pz = 2; pz < len - 12; pz += 34) {
            boostPad(j, cx - 2, z + pz, 5, 2, 0, 1);
        }
        for (int i = 0; z + 12 + i * 11 < z + len - 14; i++) {
            dispenser(j, cx + (i % 2 == 0 ? hw + 1 : -(hw + 1)), by + 1, z + 12 + i * 11, i % 2 == 0 ? -1 : 1, 0, i * 17);
        }
        decorCeiling(j, hw, z, len, h, 14);
        flush(j);
        door(doors, prevEnd, z);
        prevEnd = z + len - 1;
        z += len;

        // ------------------------------------------------------------ 3. ARENA DEL PULSO (oleadas)
        len = 38;
        hw = 15;
        h = 14;
        shell(j, hw, z, len, h);
        DungeonData.Room combat = addRoom(j, DungeonData.T_COMBAT, cx - hw, by, z + 1, cx + hw, by + h - 1, z + len - 2);
        combatDecor(j, hw, z, len, h, combat);
        gate(j, combat, cx, z, 2, 4);
        gate(j, combat, cx, z + len - 1, 2, 4);
        door(doors, prevEnd, z);
        prevEnd = z + len - 1;
        z += len;

        // ------------------------------------------------------------ 4. CIRCUITO DE SALTOS (rectas + parkour con placas de impulso, compuerta y palanca)
        hw = 9;
        h = 15;
        final int pitBottom = by - 9;
        List<Isl> all = new ArrayList<>();
        int t = z + 1;
        final int fy0 = by - 1;
        // plataformas anchas (puntos de guardado) ocupan todo el ancho del foso
        Isl p0 = new Isl(cx - hw, t, 2 * hw + 1, 7, fy0);
        all.add(p0);
        checkpoint(j, 0, cx, by, t + 3);
        // --- sección 1: recta (islas de 7x5 con huecos de 8)
        Isl cur = hop(j, all, p0, 'F', 14, 0, 7, 5);
        for (int k = 0; k < 3; k++) {
            cur = hop(j, all, cur, 'F', 13, 0, 7, 5);
        }
        Isl p1 = hop(j, all, cur, 'F', 14, 0, 2 * hw + 1, 7);
        p1.x0 = cx - hw;
        checkpoint(j, 1, cx, by, p1.z0 + 3);
        // --- sección 2: parkour hacia la palanca (islas 5x5)
        cur = hop(j, all, p1, 'F', 12, 0, 6, 6);
        cur = hop(j, all, cur, 'R', 6, 2, 6, 6);
        cur = hop(j, all, cur, 'F', 11, 2, 6, 6);
        cur = hop(j, all, cur, 'L', 11, 0, 6, 6);
        cur = hop(j, all, cur, 'F', 11, -3, 6, 6);
        cur = hop(j, all, cur, 'R', 11, 1, 6, 6);
        cur = hop(j, all, cur, 'F', 10, 3, 6, 6);
        cur = hop(j, all, cur, 'L', 8, -2, 6, 6);
        cur = hop(j, all, cur, 'F', 11, -1, 6, 6);
        // zona de la palanca (punto de guardado 2) y compuerta sellada justo detrás
        Isl lp = hop(j, all, cur, 'F', 14, 0, 2 * hw + 1, 11);
        lp.x0 = cx - hw;
        checkpoint(j, 2, cx, lp.fy + 1, lp.z0 + 3);
        final int gateZ = lp.z0 + lp.sz;
        // --- sección 3: parkour de salida (con la compuerta abierta)
        cur = hop(j, all, lp, 'F', 17, -1, 6, 6);
        cur = hop(j, all, cur, 'L', 6, 2, 6, 6);
        cur = hop(j, all, cur, 'F', 11, 2, 6, 6);
        cur = hop(j, all, cur, 'R', 11, -1, 6, 6);
        cur = hop(j, all, cur, 'F', 11, -4, 6, 6);
        cur = hop(j, all, cur, 'L', 11, 3, 6, 6);
        cur = hop(j, all, cur, 'F', 10, -2, 6, 6);
        cur = hop(j, all, cur, 'R', 7, 0, 6, 6);
        Isl fp = hop(j, all, cur, 'F', 14, -1, 2 * hw + 1, 9);
        fp.x0 = cx - hw;
        checkpoint(j, 3, cx, fp.fy + 1, fp.z0 + 3);
        int zb = fp.z0 + fp.sz;
        len = zb - z + 1;
        // techo
        for (int x = cx - hw - 1; x <= cx + hw + 1; x++) {
            for (int zz = z; zz <= zb; zz++) {
                set(j, x, by + h, zz, j.p.ceil);
            }
        }
        // agua cargada en todo el foso; tierra firme solo bajo las islas
        boolean[][] land = new boolean[2 * hw + 3][zb - z + 1];
        for (Isl is : all) {
            for (int x = is.x0; x < is.x0 + is.sx; x++) {
                for (int zz = is.z0; zz < is.z0 + is.sz; zz++) {
                    land[x - (cx - hw - 1)][zz - z] = true;
                }
            }
        }
        for (int x = cx - hw; x <= cx + hw; x++) {
            for (int zz = z + 1; zz < zb; zz++) {
                if (!land[x - (cx - hw - 1)][zz - z]) {
                    set(j, x, pitBottom, zz, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    for (int y = pitBottom + 1; y <= by - 6; y++) {
                        set(j, x, y, zz, Blocks.WATER.defaultBlockState());
                    }
                }
            }
        }
        for (Isl is : all) {
            island(j, is.x0, is.z0, is.sx, is.sz, is.fy, pitBottom);
        }
        boxWall(j, cx - hw - 1, pitBottom, z, cx - hw - 1, by + h - 1 + 1, zb);
        boxWall(j, cx + hw + 1, pitBottom, z, cx + hw + 1, by + h - 1 + 1, zb);
        boxWall(j, cx - hw - 1, pitBottom, z, cx + hw + 1, by + h - 1 + 1, z);
        boxWall(j, cx - hw - 1, pitBottom, zb, cx + hw + 1, by + h - 1 + 1, zb);
        // compuerta sellada (barrotes de hierro de lado a lado, también bajo el agua)
        for (int x = cx - hw; x <= cx + hw; x++) {
            for (int y = pitBottom + 1; y <= by + h - 1; y++) {
                set(j, x, y, gateZ, Blocks.IRON_BARS.defaultBlockState());
            }
        }
        for (int x = cx - hw; x <= cx + hw; x += 3) {
            set(j, x, by + 6, gateZ - 1, Blocks.SEA_LANTERN.defaultBlockState());
        }
        // palanca
        int lvx = cx + hw - 2, lvz = lp.z0 + 3;
        set(j, lvx, lp.fy, lvz, Blocks.SEA_LANTERN.defaultBlockState());
        set(j, lvx, lp.fy + 1, lvz, Blocks.LEVER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LeverBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR)
                .setValue(net.minecraft.world.level.block.LeverBlock.FACING, Direction.WEST));
        set(j, lvx, lp.fy + 2, lvz, Blocks.LIGHTNING_ROD.defaultBlockState());
        trap(j, DungeonData.TR_LEVER, lvx, lp.fy + 1, lvz, 2 * hw + 1, pitBottom + 1, cx - hw, gateZ, 0);
        for (int zz = z + 3; zz < zb; zz += 7) {
            light(j, cx - hw - 1, by + 8, zz);
            light(j, cx + hw + 1, by + 8, zz);
        }
        for (int zz = z + 10; zz < zb - 6; zz += 12) {
            chandelier(j, cx, zz, by + h);
        }
        flush(j);
        DungeonData.Room pit = addRoom(j, DungeonData.T_PIT, cx - hw, by - 9, z + 1, cx + hw, by + h - 1, zb - 1);
        chest(j, cx + hw - 1, zb - 2, Direction.WEST, pit);
        door(doors, prevEnd, z);
        prevEnd = zb;
        z += len;

        // ------------------------------------------------------------ 5. CÁMARA DEL CENTINELA (minijefe)
        len = 46;
        hw = 19;
        h = 15;
        shell(j, hw, z, len, h);
        DungeonData.Room mini = addRoom(j, DungeonData.T_MINI, cx - hw, by, z + 1, cx + hw, by + h - 1, z + len - 2);
        miniDecor(j, hw, z, len, h, mini);
        gate(j, mini, cx, z, 2, 4);
        // placas a los lados para flanquear al centinela
        boostPad(j, cx - 15, z + len / 2 - 1, 2, 3, 1, 0);
        boostPad(j, cx + 14, z + len / 2 - 1, 2, 3, -1, 0);
        door(doors, prevEnd, z);
        prevEnd = z + len - 1;
        z += len;

        // ------------------------------------------------------------ 6. GALERÍA DEL TRUENO (larga)
        len = 210;
        hw = 4;
        h = 9;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_GAUNT, cx - hw, by, z + 1, cx + hw, by + h - 1, z + len - 2);
        sideLights(j, hw, z, len, h, 6, 6);
        decorCeiling(j, hw, z, len, h, 16);
        for (int s0 = 6; s0 < len - 14; s0 += 100) {
            int sl = Math.min(100, len - 8 - s0);
            sweepLane(j, cx - hw, z + s0, 2 * hw + 1, sl, 0);
            sweepLane(j, cx - hw, z + s0, 2 * hw + 1, sl, 37);
            sweepLane(j, cx - hw, z + s0, 2 * hw + 1, sl, 74);
        }
        // obstáculos: el recorrido ya no es solo correr recto
        for (int zz : new int[]{40, 48, 56, 64}) {
            slalomWall(j, cx, hw, z + zz, h, (zz / 8) % 2 == 0);
        }
        for (int zz : new int[]{92, 96, 100, 104}) {
            hurdle(j, cx, hw, z + zz, 1);
        }
        for (int zz : new int[]{118, 126, 134, 142}) {
            slalomWall(j, cx, hw, z + zz, h, (zz / 8) % 2 == 1);
        }
        for (int zz : new int[]{172, 176, 180}) {
            hurdle(j, cx, hw, z + zz, 1);
        }
        for (int[] g : new int[][]{{76, 5}, {152, 6}}) {
            waterGap(j, cx, hw, z + g[0], g[1]);
            boostPadAt(j, cx - 2, z + g[0] - 4, 5, 2, 0, 1, phaseFor(solveJump((g[1] + 6.5) / REAL, 0)), by - 1);
        }
        for (int pz : new int[]{2, 30, 88, 110, 168, 192}) {
            boostPad(j, cx - 2, z + pz, 5, 2, 0, 1);
        }
        ambush(j, cx, z + 52, 0);
        ambush(j, cx, z + 108, 1);
        ambush(j, cx, z + 158, 2);
        ambush(j, cx, z + 186, 1);
        for (int i = 0; z + 10 + i * 10 < z + len - 12; i++) {
            dispenser(j, cx + (i % 2 == 0 ? hw + 1 : -(hw + 1)), by + 1, z + 10 + i * 10, i % 2 == 0 ? -1 : 1, 0, i * 13);
        }
        flush(j);
        door(doors, prevEnd, z);
        prevEnd = z + len - 1;
        z += len;

        // ------------------------------------------------------------ 7. DESCANSO
        len = 23;
        hw = 9;
        h = 10;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_ANTE, cx - hw, by, z + 1, cx + hw, by + h - 1, z + len - 2);
        anteDecor(j, hw, z, len, h);
        door(doors, prevEnd, z);
        prevEnd = z + len - 1;
        z += len;

        // ------------------------------------------------------------ 8. PISTA DE ACELERACIÓN (hacia el jefe, larga)
        len = 160;
        hw = 5;
        h = 11;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_BOSSCORR, cx - hw, by, z + 1, cx + hw, by + h - 1, z + len - 2);
        for (int zz = z + 4; zz < z + len - 3; zz += 6) {
            pillar(j, cx - hw, zz, h - 1, 1);
            pillar(j, cx + hw, zz, h - 1, 1);
            light(j, cx - hw - 1, by + 6, zz);
            light(j, cx + hw + 1, by + 6, zz);
        }
        for (int s0 = 10; s0 < len - 20; s0 += 70) {
            int sl = Math.min(70, len - 18 - s0);
            sweepLane(j, cx - hw, z + s0, 2 * hw + 1, sl, 0);
            sweepLane(j, cx - hw, z + s0, 2 * hw + 1, sl, 55);
        }
        for (int zz : new int[]{24, 31, 38, 45, 52}) {
            slalomWall(j, cx, hw, z + zz, h, (zz / 7) % 2 == 0);
        }
        for (int[] g : new int[][]{{62, 6}, {118, 6}}) {
            waterGap(j, cx, hw, z + g[0], g[1]);
            boostPadAt(j, cx - 2, z + g[0] - 4, 5, 2, 0, 1, phaseFor(solveJump((g[1] + 6.5) / REAL, 0)), by - 1);
        }
        // valla alta (2 bloques): placa con impulso vertical para pasarla
        boostPadAt(j, cx - 2, z + 76, 5, 2, 0, 1, phaseWall(8.0 / REAL, 2.0), by - 1);
        hurdle(j, cx, hw, z + 84, 2);
        for (int zz : new int[]{96, 99, 102, 105}) {
            hurdle(j, cx, hw, z + zz, 1);
        }
        for (int zz : new int[]{130, 136, 142}) {
            slalomWall(j, cx, hw, z + zz, h, (zz / 6) % 2 == 0);
        }
        for (int pz : new int[]{5, 17, 148}) {
            boostPad(j, cx - 2, z + pz, 5, 2, 0, 1);
        }
        ambush(j, cx, z + 20, 1);
        ambush(j, cx, z + 70, 2);
        ambush(j, cx, z + 110, 2);
        ambush(j, cx, z + 138, 1);
        for (int i = 0; z + 14 + i * 12 < z + len - 14; i++) {
            dispenser(j, cx + (i % 2 == 0 ? hw + 1 : -(hw + 1)), by + 1, z + 14 + i * 12, i % 2 == 0 ? -1 : 1, 0, i * 11);
        }
        flush(j);
        door(doors, prevEnd, z);
        int bossCorrEnd = z + len - 1;
        in.bossGate.add(new int[]{cx - 4, by, z + len - 2, cx + 4, by + 9, z + len - 2});
        z += len;

        // ------------------------------------------------------------ 9. ARENA DE KAIRÓS
        arena(j, cx, z, bossCorrEnd);

        for (int[] d : doors) {
            final int[] dd = d;
            j.late.add(() -> CrowBuilder.carveDoorAt(j, dd[0], dd[1], dd[2], dd[3], by));
        }
        flush(j);
        for (Runnable rr : j.late) {
            j.q.add(rr);
        }
    }

    /** Auxiliar mínimo para convertir coordenadas en BlockPos sin importar la clase en la firma. */
    private record BlockPos0(int x, int y, int z) {
        net.minecraft.core.BlockPos pos() {
            return new net.minecraft.core.BlockPos(x, y, z);
        }
    }
}
