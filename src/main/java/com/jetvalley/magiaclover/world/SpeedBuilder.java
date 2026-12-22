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

        // ------------------------------------------------------------ 2. CARRIL DE IMPULSO
        len = 60;
        hw = 4;
        h = 8;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_CORR, cx - hw, by, z + 1, cx + hw, by + h - 1, z + len - 2);
        sideLights(j, hw, z, len, h, 5, 4);
        sweepLane(j, cx - hw, z + 6, 2 * hw + 1, 50, 0);
        sweepLane(j, cx - hw, z + 6, 2 * hw + 1, 50, 55);
        boostPad(j, cx - 2, z + 2, 5, 2, 0, 1);
        boostPad(j, cx - 2, z + 31, 5, 2, 0, 1);
        for (int i = 0; i < 4; i++) {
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

        // ------------------------------------------------------------ 4. CIRCUITO DE SALTOS (placas de impulso sobre agua cargada)
        len = 60;
        hw = 9;
        h = 15;
        int zb = z + len - 1;
        int pitBottom = by - 9;
        for (int x = cx - hw - 1; x <= cx + hw + 1; x++) {
            for (int zz = z; zz <= zb; zz++) {
                set(j, x, by + h, zz, j.p.ceil);
            }
        }
        // tramos: salida (7), 3 islas separadas por huecos de 8, llegada (7)
        int[][] islands = {{z + 1, z + 7}, {z + 16, z + 19}, {z + 28, z + 31}, {z + 40, z + 43}, {z + 52, z + 58}};
        for (int x = cx - hw - 1; x <= cx + hw + 1; x++) {
            for (int zz = z; zz <= zb; zz++) {
                boolean wallCol = x == cx - hw - 1 || x == cx + hw + 1;
                boolean land = false;
                for (int[] is : islands) {
                    int half = is[1] - is[0] >= 6 ? hw : 3;
                    if (zz >= is[0] && zz <= is[1] && Math.abs(x - cx) <= half) {
                        land = true;
                    }
                }
                if (!wallCol) {
                    if (land) {
                        set(j, x, by - 1, zz, (x + zz) % 5 == 0 ? j.p.floor2 : j.p.floor);
                        for (int y = pitBottom + 1; y < by - 1; y++) {
                            set(j, x, y, zz, j.p.wall);
                        }
                    } else {
                        set(j, x, pitBottom, zz, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                        for (int y = pitBottom + 1; y <= by - 6; y++) {
                            set(j, x, y, zz, Blocks.WATER.defaultBlockState());
                        }
                    }
                }
            }
        }
        boxWall(j, cx - hw - 1, pitBottom, z, cx - hw - 1, by + h - 1, zb);
        boxWall(j, cx + hw + 1, pitBottom, z, cx + hw + 1, by + h - 1, zb);
        boxWall(j, cx - hw - 1, pitBottom, z, cx + hw + 1, by + h - 1, z);
        boxWall(j, cx - hw - 1, pitBottom, zb, cx + hw + 1, by + h - 1, zb);
        // rampa de servicio en la pared oeste: sube poco a poco hacia la salida para volver tras una caída
        for (int zz = z + 8; zz <= zb - 8; zz++) {
            int lvl = pitBottom + 1 + (zb - 8 - zz) / 6;
            lvl = Math.min(lvl, by - 1);
            for (int xx = cx - hw; xx <= cx - hw + 1; xx++) {
                for (int y = pitBottom + 1; y <= lvl; y++) {
                    set(j, xx, y, zz, y == lvl ? j.p.floor : j.p.wall);
                }
            }
        }
        // placas al final de cada isla (la última no)
        boostPad(j, cx - 2, z + 5, 5, 2, 0, 1);
        boostPad(j, cx - 2, z + 18, 5, 2, 0, 1);
        boostPad(j, cx - 2, z + 30, 5, 2, 0, 1);
        boostPad(j, cx - 2, z + 42, 5, 2, 0, 1);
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

        // ------------------------------------------------------------ 6. GALERÍA DEL TRUENO
        len = 66;
        hw = 4;
        h = 9;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_GAUNT, cx - hw, by, z + 1, cx + hw, by + h - 1, z + len - 2);
        sideLights(j, hw, z, len, h, 5, 5);
        decorCeiling(j, hw, z, len, h, 16);
        sweepLane(j, cx - hw, z + 6, 2 * hw + 1, 56, 0);
        sweepLane(j, cx - hw, z + 6, 2 * hw + 1, 56, 37);
        sweepLane(j, cx - hw, z + 6, 2 * hw + 1, 56, 74);
        boostPad(j, cx - 2, z + 2, 5, 2, 0, 1);
        boostPad(j, cx - 2, z + 36, 5, 2, 0, 1);
        for (int i = 0; i < 5; i++) {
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

        // ------------------------------------------------------------ 8. PISTA DE ACELERACIÓN (hacia el jefe)
        len = 32;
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
        boostPad(j, cx - 2, z + 5, 5, 2, 0, 1);
        boostPad(j, cx - 2, z + 15, 5, 2, 0, 1);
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
