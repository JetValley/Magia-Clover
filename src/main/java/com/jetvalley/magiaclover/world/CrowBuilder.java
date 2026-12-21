package com.jetvalley.magiaclover.world;

import com.jetvalley.magiaclover.block.DungeonPortalBlock;
import com.jetvalley.magiaclover.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.ArrayList;
import java.util.List;

import static com.jetvalley.magiaclover.world.DungeonBuilder.*;

/**
 * Mazmorra de Cuervos: isla de tierra árida bajo la noche estrellada (cementerio, camino, pueblo medieval,
 * iglesia con campanario) y debajo la catedral gótica: escalinata, nave de ácido, galerías, capilla y la sala del jefe.
 */
final class CrowBuilder {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final int HW = 46; // medio ancho de la isla

    private static BlockState b(Block bl) {
        return bl.defaultBlockState();
    }

    private static BlockState stair(Block bl, Direction f) {
        return bl.defaultBlockState().setValue(StairBlock.FACING, f);
    }

    static void plan(Job j) {
        DungeonData.Instance in = j.in;
        int cx = j.cx;
        int z0 = in.origin.getZ();
        RandomSource r = j.r;
        j.by = FY;
        final int by = FY;
        List<int[]> doors = new ArrayList<>();

        // ------------------------------------------------------------ isla de tierra árida
        int zEnd = z0 + 226;
        for (int x = cx - HW; x <= cx + HW; x++) {
            for (int z = z0 - 6; z <= zEnd; z++) {
                int k = r.nextInt(14);
                BlockState top = k < 6 ? b(Blocks.COARSE_DIRT) : k < 9 ? b(Blocks.GRAVEL) : k < 11 ? b(Blocks.DIRT) : k < 12 ? b(Blocks.PACKED_MUD) : b(Blocks.PODZOL);
                set(j, x, by - 1, z, top);
                set(j, x, by - 2, z, b(Blocks.DIRT));
                set(j, x, by - 3, z, b(Blocks.DIRT));
                set(j, x, by - 4, z, r.nextInt(3) == 0 ? b(Blocks.COBBLED_DEEPSLATE) : b(Blocks.STONE));
            }
        }
        // raíces secas y estalactitas bajo los bordes: la isla "flota" en el vacío
        for (int i = 0; i < 90; i++) {
            int x = cx - HW + r.nextInt(2 * HW + 1);
            int z = z0 - 6 + r.nextInt(zEnd - z0 + 7);
            int len = 3 + r.nextInt(9);
            for (int y = 0; y < len; y++) {
                set(j, x, by - 5 - y, z, y == len - 1 ? b(Blocks.POINTED_DRIPSTONE) : b(Blocks.DEEPSLATE));
            }
        }
        flush(j);

        // ------------------------------------------------------------ 1. CEMENTERIO (entrada)
        int len = 38;
        int ez = z0;
        fence(j, cx - 17, ez, cx - 17, ez + len, 6);
        fence(j, cx + 17, ez, cx + 17, ez + len, 6);
        stoneWall(j, cx - 17, ez, cx + 17, ez, 13);
        fence(j, cx - 17, ez + len, cx + 17, ez + len, 6);
        for (int x = cx - 14; x <= cx + 14; x++) { // anillo rúnico
            for (int z = ez + 4; z < ez + len - 2; z++) {
                double d = Math.hypot(x - cx, z - (ez + 20));
                if (d >= 7 && d < 8.2) {
                    set(j, x, by - 1, z, b(Blocks.POLISHED_BLACKSTONE_BRICKS));
                } else if (d < 2.6) {
                    set(j, x, by - 1, z, b(Blocks.CRYING_OBSIDIAN));
                }
            }
        }
        // portal de regreso: arco gótico en el muro norte
        int pz = ez + 1;
        for (int y = 0; y <= 8; y++) {
            for (int dx : new int[]{-4, -3, 3, 4}) {
                set(j, cx + dx, by + y, pz, y == 8 ? b(Blocks.CRYING_OBSIDIAN) : b(Blocks.CHISELED_POLISHED_BLACKSTONE));
            }
        }
        for (int x = -3; x <= 3; x++) {
            set(j, cx + x, by + 7, pz, b(Blocks.POLISHED_BLACKSTONE_BRICKS));
            set(j, cx + x, by + 8, pz, b(Blocks.POLISHED_BLACKSTONE_BRICKS));
        }
        for (int x = -1; x <= 1; x++) {
            for (int y = 0; y <= 5; y++) {
                set(j, cx + x, by + y, pz, ModBlocks.DUNGEON_PORTAL.get().defaultBlockState().setValue(DungeonPortalBlock.THEME, 1));
            }
        }
        set(j, cx - 4, by + 9, pz, b(Blocks.SOUL_CAMPFIRE));
        set(j, cx + 4, by + 9, pz, b(Blocks.SOUL_CAMPFIRE));
        for (int i = 0; i < 26; i++) {
            int gx = cx - 14 + r.nextInt(29), gz = ez + 6 + r.nextInt(len - 9);
            if (Math.hypot(gx - cx, gz - (ez + 20)) > 9 && Math.abs(gx - cx) > 2) {
                grave(j, gx, gz, r);
            }
        }
        for (int i = 0; i < 7; i++) {
            deadTree(j, cx - 15 + r.nextInt(31), ez + 6 + r.nextInt(len - 10), 8 + r.nextInt(8), 1 + r.nextInt(2));
        }
        for (int dz = 6; dz < len; dz += 8) {
            lampPost(j, cx - 16, ez + dz, true);
            lampPost(j, cx + 16, ez + dz, true);
        }
        DungeonData.Room entry = addRoom(j, DungeonData.T_ENTRY, cx - 16, by, ez + 1, cx + 16, by + 14, ez + len - 1);
        in.spawn = new BlockPos(cx, by, ez + 10);
        int prevEnd = ez + len;
        flush(j);

        // ------------------------------------------------------------ 2. CAMINO (dardos y pinchos)
        int z = ez + len;
        len = 46;
        int hw = 3;
        for (int zz = z; zz < z + len; zz++) {
            for (int x = cx - hw; x <= cx + hw; x++) {
                set(j, x, by - 1, zz, r.nextInt(4) == 0 ? b(Blocks.COBBLESTONE) : b(Blocks.GRAVEL));
            }
        }
        stoneWall(j, cx - hw - 1, z, cx - hw - 1, z + len, 7);
        stoneWall(j, cx + hw + 1, z, cx + hw + 1, z + len, 7);
        addRoom(j, DungeonData.T_CORR, cx - hw, by, z + 1, cx + hw, by + 6, z + len - 2);
        for (int i = 0; i < 5; i++) {
            int tz = z + 5 + i * 8;
            int side = i % 2 == 0 ? 1 : -1;
            // tumba con dispensador oculto
            set(j, cx + side * (hw + 1), by + 1, tz, b(Blocks.AIR));
            dispenser(j, cx + side * (hw + 1), by + 1, tz, -side, 0, i * 17);
            set(j, cx + side * (hw + 2), by + 1, tz, b(Blocks.CRACKED_STONE_BRICKS));
        }
        for (int i = 0; i < 3; i++) {
            spikePad(j, cx - 2, z + 9 + i * 12, 5, 2, i * 30);
        }
        for (int dz = 4; dz < len; dz += 9) {
            lampPost(j, cx - hw, z + dz, false);
            lampPost(j, cx + hw, z + dz, false);
        }
        // fuera del camino: tumbas, árboles muertos y cuervos de piedra
        scenery(j, cx - HW + 1, z, cx - hw - 3, z + len, r, 0.020);
        scenery(j, cx + hw + 3, z, cx + HW - 1, z + len, r, 0.020);
        doors.add(new int[]{prevEnd - 1, z, 2, 5});
        flush(j);
        prevEnd = z + len;

        // ------------------------------------------------------------ 3. PUEBLO: puerta, plaza, callejón, plaza de la iglesia
        z = prevEnd;
        int gateZ = z;
        townWallAndGate(j, cx, z);
        doors.add(new int[]{gateZ, gateZ + 3, 2, 5});
        prevEnd = z + 4;
        z = prevEnd;
        // 3a. plaza principal (oleadas)
        int plazaLen = 40, plazaHw = 16;
        townFloor(j, cx - 31, z, cx + 31, z + plazaLen, r);
        plaza(j, cx, z, plazaLen, plazaHw, r);
        DungeonData.Room combat = addRoom(j, DungeonData.T_COMBAT, cx - plazaHw, by, z + 1, cx + plazaHw, by + 14, z + plazaLen - 2);
        houseRows(j, cx, plazaHw + 1, z, plazaLen, r);
        endWall(j, cx, z, plazaHw + 1);
        endWall(j, cx, z + plazaLen - 1, plazaHw + 1);
        doors.add(new int[]{prevEnd - 1, z, 2, 5});
        gate(j, combat, cx, z, 2, 4);
        gate(j, combat, cx, z + plazaLen - 1, 2, 4);
        chest(j, cx - plazaHw + 1, z + 3, Direction.EAST, combat);
        prevEnd = z + plazaLen;
        z = prevEnd;
        // 3b. callejón (llamas y dardos)
        int alleyLen = 40;
        hw = 3;
        townFloor(j, cx - 31, z, cx + 31, z + alleyLen, r);
        houseRows(j, cx, hw + 1, z, alleyLen, r);
        for (int zz = z; zz < z + alleyLen; zz++) {
            for (int x = cx - hw; x <= cx + hw; x++) {
                set(j, x, by - 1, zz, (x + zz) % 3 == 0 ? b(Blocks.STONE_BRICKS) : b(Blocks.COBBLESTONE));
            }
        }
        addRoom(j, DungeonData.T_CORR, cx - hw, by, z + 1, cx + hw, by + 8, z + alleyLen - 2);
        for (int i = 0; i < 5; i++) {
            int tz = z + 5 + i * 7;
            int side = i % 2 == 0 ? 1 : -1;
            flameVent(j, cx + side * (hw + 1), by, tz, -side, 0, i * 23);
            if (i % 2 == 1) {
                dispenser(j, cx - side * (hw + 1), by + 1, tz + 3, side, 0, i * 11);
            }
        }
        for (int i = 0; i < 2; i++) {
            spikePad(j, cx - 3, z + 12 + i * 14, 7, 2, i * 40);
        }
        doors.add(new int[]{prevEnd - 1, z, 2, 5});
        flush(j);
        prevEnd = z + alleyLen;
        z = prevEnd;
        // 3c. plaza de la iglesia (mini-jefe)
        int chLen = 50, chHw = 20;
        townFloor(j, cx - 31, z, cx + 31, z + chLen, r);
        churchPlaza(j, cx, z, chLen, chHw, r);
        DungeonData.Room mini = addRoom(j, DungeonData.T_MINI, cx - chHw, by, z + 1, cx + chHw, by + 14, z + chLen - 2);
        houseRows(j, cx, chHw + 1, z, chLen, r);
        endWall(j, cx, z, chHw + 1);
        doors.add(new int[]{prevEnd - 1, z, 2, 5});
        gate(j, mini, cx, z, 2, 4);
        mini.chest = new BlockPos(cx, by, z + chLen - 6);
        for (int sx : new int[]{-1, 1}) {
            set(j, cx + sx * 3, by, z + chLen - 5, b(Blocks.SOUL_CAMPFIRE));
        }
        // muralla perimetral del pueblo
        stoneWall(j, cx - 31, gateZ, cx - 31, z + chLen, 10);
        stoneWall(j, cx + 31, gateZ, cx + 31, z + chLen, 10);
        flush(j);
        // la iglesia cierra la plaza
        int churchZ = z + chLen - 1;
        gate(j, mini, cx, churchZ - 1, 3, 5); // el portón de la catedral se abre al vencer
        church(j, cx, churchZ);
        prevEnd = churchZ + 4;
        z = prevEnd;

        // ------------------------------------------------------------ 4. ATRIO + GRAN ESCALINATA
        int atriumLen = 24;
        hw = 8;
        shell(j, hw, z, atriumLen, 16);
        addRoom(j, DungeonData.T_CORR, cx - hw, by, z + 1, cx + hw, by + 15, z + atriumLen - 2);
        for (int zz = z + 3; zz < z + atriumLen - 2; zz += 6) {
            for (int sx : new int[]{-1, 1}) {
                for (int y = 0; y < 15; y++) {
                    set(j, cx + sx * hw, by + y, zz, b(Blocks.POLISHED_BLACKSTONE_BRICKS));
                }
                candelabra(j, cx + sx * (hw - 1), zz + 2);
            }
        }
        for (int zz = z + 6; zz < z + atriumLen - 4; zz += 8) {
            chandelier(j, cx, zz, by + 16 + hw / 2);
        }
        // alfombra roja hacia la escalinata
        for (int zz = z + 1; zz < z + atriumLen - 1; zz++) {
            for (int x = cx - 2; x <= cx + 2; x++) {
                set(j, x, by, zz, x == cx - 2 || x == cx + 2 ? b(Blocks.BLACK_CARPET) : b(Blocks.RED_CARPET));
            }
        }
        flush(j);
        doors.add(new int[]{churchZ + 2, z, 3, 7});
        doors.add(new int[]{z + atriumLen - 1, z + atriumLen - 1, 5, 11}); // el atrio se abre a la gran escalinata
        prevEnd = z + atriumLen - 1;
        z = z + atriumLen;
        int tunnelStart = z;
        int tunnelHw = 5;
        // escalinata en dos tramos con descanso intermedio
        int below = 44;
        int total = 22 + 9 + 22;
        for (int i = 0; i < total; i++) {
            int level; // altura de pie
            if (i < 22) {
                level = by - 1 - i;
            } else if (i < 31) {
                level = by - 22;
            } else {
                level = by - 22 - (i - 30);
            }
            boolean step = i < 22 || i >= 31;
            for (int x = cx - tunnelHw - 1; x <= cx + tunnelHw + 1; x++) {
                boolean wallCol = x == cx - tunnelHw - 1 || x == cx + tunnelHw + 1;
                int zz = z + i;
                if (wallCol) {
                    for (int y = level - 2; y <= level + 13; y++) {
                        set(j, x, y, zz, j.p.mixWall(r));
                    }
                } else {
                    set(j, x, level - 2, zz, b(Blocks.DEEPSLATE_BRICKS));
                    set(j, x, level - 1, zz, step ? stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.NORTH) : (r.nextInt(5) == 0 ? j.p.floor2 : j.p.floor));
                    for (int y = level; y <= level + 11; y++) {
                        set(j, x, y, zz, AIR);
                    }
                    set(j, x, level + 12, zz, j.p.ceil);
                    set(j, x, level + 13, zz, j.p.ceil);
                    if (Math.abs(x - cx) <= tunnelHw && (zz - z) % 6 == 0) {
                        set(j, x, level + 11, zz, j.p.pillar);
                    }
                }
            }
            if (i % 6 == 3) {
                for (int sx : new int[]{-1, 1}) {
                    set(j, cx + sx * tunnelHw, level + 3, z + i, b(Blocks.SOUL_LANTERN));
                    set(j, cx + sx * (tunnelHw + 1), level + 3, z + i, j.p.light);
                }
            }
            if (i % 11 == 5) {
                chandelier(j, cx, z + i, level + 12);
            }
        }
        flush(j);
        int landingY = by - 22;
        int saveBy = j.by;
        j.by = landingY;
        crushPad(j, cx - 2, z + 25, 5, 3, 0, 12);
        crushPad(j, cx - 2, z + 28, 5, 2, 40, 12);
        for (int sx : new int[]{-1, 1}) {
            candelabra(j, cx + sx * (tunnelHw - 1), z + 23);
            candelabra(j, cx + sx * (tunnelHw - 1), z + 30);
        }
        flush(j);
        j.by = saveBy;
        addRoom(j, DungeonData.T_CORR, cx - tunnelHw, by - below, z + 1, cx + tunnelHw, by + 13, z + total - 1).sy = by - below;
        prevEnd = z + total - 1;
        z = z + total;
        j.by = by - below; // todo lo demás es subterráneo
        in.floorY = j.by - 1;

        // ------------------------------------------------------------ 5. NAVE DE ÁCIDO
        hw = 13;
        len = 47;
        int h = 16;
        pitRoom(j, hw, z, len, h);
        doors.add(new int[]{prevEnd, z, 2, 5});
        prevEnd = z + len - 1;
        z += len;

        // ------------------------------------------------------------ 6. CRIPTA (aplastadores y pinchos)
        len = 30;
        h = 7;
        hw = 2;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_CORR, cx - hw, j.by, z + 1, cx + hw, j.by + h - 1, z + len - 2);
        sideLights(j, hw, z, len, h, 6, 4);
        for (int i = 0; i < 3; i++) {
            crushPad(j, cx - 2, z + 5 + i * 8, 5, 3, i * 33, h);
        }
        for (int i = 0; i < 2; i++) {
            spikePad(j, cx - 2, z + 9 + i * 8, 5, 2, 20 + i * 40);
        }
        flush(j);
        doors.add(new int[]{prevEnd, z, 2, 5});
        prevEnd = z + len - 1;
        z += len;

        // ------------------------------------------------------------ 7. GALERÍA DE LA BIBLIOTECA (trampas + enemigos)
        len = 54;
        hw = 3;
        h = 8;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_GAUNT, cx - hw, j.by, z + 1, cx + hw, j.by + h - 1, z + len - 2);
        sideLights(j, hw, z, len, h, 5, 5);
        decorCeiling(j, hw, z, len, h, 12);
        for (int i = 0; i < 8; i++) {
            int tz = z + 4 + i * 6;
            switch (i % 4) {
                case 0 -> dispenser(j, cx + (hw + 1), j.by + 1, tz, -1, 0, i * 9);
                case 1 -> spikePad(j, cx - 3, tz, 7, 2, i * 25);
                case 2 -> flameVent(j, cx - (hw + 1), j.by, tz, 1, 0, i * 13);
                default -> crushPad(j, cx - 3, tz, 7, 3, i * 19, h);
            }
        }
        flush(j);
        doors.add(new int[]{prevEnd, z, 2, 5});
        prevEnd = z + len - 1;
        z += len;

        // ------------------------------------------------------------ 8. CAPILLA DE DESCANSO
        len = 23;
        hw = 9;
        h = 10;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_ANTE, cx - hw, j.by, z + 1, cx + hw, j.by + h - 1, z + len - 2);
        anteDecor(j, hw, z, len, h);
        doors.add(new int[]{prevEnd, z, 2, 5});
        prevEnd = z + len - 1;
        z += len;

        // ------------------------------------------------------------ 9. NAVE AL JEFE
        len = 26;
        hw = 4;
        h = 10;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_BOSSCORR, cx - hw, j.by, z + 1, cx + hw, j.by + h - 1, z + len - 2);
        for (int zz = z + 4; zz < z + len - 3; zz += 6) {
            pillar(j, cx - hw, zz, h - 1, 1);
            pillar(j, cx + hw, zz, h - 1, 1);
            light(j, cx - hw - 1, j.by + 6, zz);
            light(j, cx + hw + 1, j.by + 6, zz);
        }
        flush(j);
        doors.add(new int[]{prevEnd, z, 2, 5});
        int bossCorrEnd = z + len - 1;
        in.bossGate.add(new int[]{cx - 4, j.by, z + len - 2, cx + 4, j.by + 9, z + len - 2});
        z += len;

        // ------------------------------------------------------------ 10. SALA DEL CUERVO
        arena(j, cx, z, bossCorrEnd);

        // aberturas (las del subsuelo se tallan al final; las de la superficie ya van en la cola)
        for (int[] d : doors) {
            final int[] dd = d;
            final int y0 = dd[0] < tunnelStart ? FY : j.by;
            j.late.add(() -> carveDoorAt(j, dd[0], dd[1], dd[2], dd[3], y0));
        }
        flush(j);
        for (Runnable rr : j.late) {
            j.q.add(rr);
        }
    }

    static void carveDoorAt(Job j, int zA, int zB, int hw, int height, int y0) {
        int cx = j.cx;
        for (int zz = Math.min(zA, zB); zz <= Math.max(zA, zB); zz++) {
            for (int x = cx - hw; x <= cx + hw; x++) {
                for (int y = y0; y < y0 + height; y++) {
                    j.lv.setBlock(new BlockPos(x, y, zz), AIR, 2 | 16 | 32);
                }
            }
        }
    }

    // ============================================================ decorados de superficie
    private static void fence(Job j, int x1, int z1, int x2, int z2, int h) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                set(j, x, FY, z, b(Blocks.STONE_BRICKS));
                for (int y = 1; y < h; y++) {
                    set(j, x, FY + y, z, ((x + z) % 6 == 0) ? b(Blocks.POLISHED_BLACKSTONE_BRICKS) : b(Blocks.IRON_BARS));
                }
                if ((x + z) % 6 == 0) {
                    set(j, x, FY + h, z, b(Blocks.POLISHED_BLACKSTONE_BRICK_WALL));
                    set(j, x, FY + h + 1, z, b(Blocks.SOUL_LANTERN));
                }
            }
        }
    }

    private static void stoneWall(Job j, int x1, int z1, int x2, int z2, int h) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                int hh = h - (j.r.nextInt(5) == 0 ? j.r.nextInt(3) : 0);
                for (int y = 0; y < hh; y++) {
                    set(j, x, FY + y, z, j.p.mixWall(j.r));
                }
                if (hh == h && (x + z) % 2 == 0) {
                    set(j, x, FY + h, z, b(Blocks.POLISHED_BLACKSTONE_BRICK_SLAB));
                }
            }
        }
    }

    private static void lampPost(Job j, int x, int z, boolean tall) {
        int hgt = tall ? 4 : 3;
        for (int y = 0; y < hgt; y++) {
            set(j, x, FY + y, z, b(Blocks.POLISHED_BLACKSTONE_BRICK_WALL));
        }
        set(j, x, FY + hgt, z, b(Blocks.SOUL_LANTERN));
    }

    private static void grave(Job j, int x, int z, RandomSource r) {
        int k = r.nextInt(4);
        set(j, x, FY - 1, z, b(Blocks.COARSE_DIRT));
        if (k == 0) { // cruz
            for (int y = 0; y < 3; y++) {
                set(j, x, FY + y, z, b(Blocks.COBBLESTONE_WALL));
            }
            set(j, x - 1, FY + 1, z, b(Blocks.COBBLESTONE_WALL));
            set(j, x + 1, FY + 1, z, b(Blocks.COBBLESTONE_WALL));
        } else if (k == 1) { // lápida
            set(j, x, FY, z, b(Blocks.STONE_BRICKS));
            set(j, x, FY + 1, z, b(Blocks.STONE_BRICK_SLAB));
            set(j, x, FY, z + 1, b(Blocks.MOSSY_COBBLESTONE_SLAB));
        } else if (k == 2) { // ángel roto
            set(j, x, FY, z, b(Blocks.DEEPSLATE_BRICKS));
            set(j, x, FY + 1, z, b(Blocks.CHISELED_DEEPSLATE));
            set(j, x, FY + 2, z, b(Blocks.SKELETON_SKULL));
        } else {
            set(j, x, FY, z, b(Blocks.BONE_BLOCK));
            if (r.nextBoolean()) {
                set(j, x + 1, FY, z, b(Blocks.COBWEB));
            }
        }
    }

    /** Árbol seco y retorcido sin hojas. */
    static void deadTree(Job j, int x, int z, int h, int rad) {
        RandomSource r = j.r;
        double px = x, pz = z;
        double dx = (r.nextDouble() - 0.5) * 0.35, dz = (r.nextDouble() - 0.5) * 0.35;
        BlockState log = b(Blocks.DARK_OAK_WOOD);
        for (int y = 0; y < h; y++) {
            px += dx + (r.nextDouble() - 0.5) * 0.4;
            pz += dz + (r.nextDouble() - 0.5) * 0.4;
            int rr = y < h / 3 ? rad : Math.max(0, rad - 1);
            for (int a = -rr; a <= rr; a++) {
                for (int c = -rr; c <= rr; c++) {
                    if (a * a + c * c <= rr * rr + rr / 2) {
                        set(j, (int) Math.round(px) + a, FY + y, (int) Math.round(pz) + c, log);
                    }
                }
            }
            if (y > h / 2 && y % 3 == 0) {
                double ang = r.nextDouble() * Math.PI * 2;
                int bl = 3 + r.nextInt(4);
                for (int i = 1; i <= bl; i++) {
                    set(j, (int) Math.round(px + Math.cos(ang) * i), FY + y + i / 2, (int) Math.round(pz + Math.sin(ang) * i), log);
                }
            }
        }
    }

    private static void scenery(Job j, int x1, int z1, int x2, int z2, RandomSource r, double density) {
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                double d = r.nextDouble();
                if (d < density * 0.5) {
                    grave(j, x, z, r);
                } else if (d < density * 0.7) {
                    deadTree(j, x, z, 7 + r.nextInt(9), 1 + r.nextInt(2));
                } else if (d < density * 0.8) {
                    set(j, x, FY, z, b(Blocks.DEAD_BUSH));
                } else if (d < density * 0.83) {
                    crowStatue(j, x, z);
                }
            }
        }
    }

    private static void crowStatue(Job j, int x, int z) {
        for (int y = 0; y < 3; y++) {
            set(j, x, FY + y, z, b(Blocks.POLISHED_BLACKSTONE_BRICKS));
        }
        set(j, x, FY + 3, z, b(Blocks.BLACKSTONE));
        set(j, x, FY + 4, z, b(Blocks.COAL_BLOCK));
        set(j, x + 1, FY + 4, z, b(Blocks.BLACKSTONE_SLAB));
        set(j, x - 1, FY + 4, z, b(Blocks.BLACKSTONE_SLAB));
        set(j, x, FY + 5, z + 1, b(Blocks.COAL_BLOCK));
        set(j, x, FY + 5, z + 2, b(Blocks.BLACKSTONE_SLAB));
    }

    // ============================================================ pueblo
    private static void townFloor(Job j, int x1, int z1, int x2, int z2, RandomSource r) {
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z < z2; z++) {
                int k = r.nextInt(8);
                set(j, x, FY - 1, z, k < 4 ? b(Blocks.COBBLESTONE) : k < 6 ? b(Blocks.STONE_BRICKS) : k < 7 ? b(Blocks.MOSSY_COBBLESTONE) : b(Blocks.ANDESITE));
            }
        }
    }

    private static void townWallAndGate(Job j, int cx, int z) {
        for (int x = cx - 31; x <= cx + 31; x++) {
            for (int zz = z; zz < z + 4; zz++) {
                for (int y = 0; y < 11; y++) {
                    set(j, x, FY + y, zz, j.p.mixWall(j.r));
                }
                if ((x + zz) % 2 == 0) {
                    set(j, x, FY + 11, zz, b(Blocks.POLISHED_BLACKSTONE_BRICK_SLAB));
                }
            }
        }
        // torres de la puerta
        for (int sx : new int[]{-1, 1}) {
            tower(j, cx + sx * 8, z + 2, 3, 16, 10);
        }
        // arco de la puerta (se talla con la abertura estándar de 5 de ancho)
        for (int x = -4; x <= 4; x++) {
            set(j, cx + x, FY + 6, z, b(Blocks.CRYING_OBSIDIAN));
        }
        set(j, cx, FY + 12, z, b(Blocks.SOUL_LANTERN));
    }

    /** Torre cilíndrica hueca con tejado cónico y ventanas encendidas. */
    static void tower(Job j, int cx, int cz, int rad, int h, int coneH) {
        for (int y = 0; y < h; y++) {
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d <= rad + 0.3 && d > rad - 1.0) {
                        boolean win = y % 6 == 3 && ((dx == 0 && Math.abs(dz) == rad) || (dz == 0 && Math.abs(dx) == rad));
                        set(j, cx + dx, FY + y, cz + dz, win ? b(Blocks.OCHRE_FROGLIGHT) : (y % 6 == 0 ? b(Blocks.POLISHED_BLACKSTONE_BRICKS) : b(Blocks.STONE_BRICKS)));
                    }
                }
            }
        }
        for (int k = 0; k < coneH; k++) {
            double rr = (rad + 1) * (1.0 - k / (double) coneH);
            for (int dx = -rad - 1; dx <= rad + 1; dx++) {
                for (int dz = -rad - 1; dz <= rad + 1; dz++) {
                    if (Math.hypot(dx, dz) <= rr + 0.3) {
                        set(j, cx + dx, FY + h + k, cz + dz, b(Blocks.DEEPSLATE_TILES));
                    }
                }
            }
        }
        set(j, cx, FY + h + coneH, cz, b(Blocks.LIGHTNING_ROD));
    }

    private static void endWall(Job j, int cx, int z, int hw) {
        for (int x = cx - hw; x <= cx + hw; x++) {
            for (int y = 0; y < 9; y++) {
                set(j, x, FY + y, z, y == 8 ? b(Blocks.POLISHED_BLACKSTONE_BRICK_SLAB) : j.p.mixWall(j.r));
            }
        }
        for (int x = -3; x <= 3; x++) {
            set(j, cx + x, FY + 6, z, b(Blocks.DEEPSLATE_BRICKS));
        }
        lampPost(j, cx - 3, z - 1, true);
        lampPost(j, cx + 3, z - 1, true);
    }

    private static void plaza(Job j, int cx, int z0, int len, int hw, RandomSource r) {
        int zc = z0 + len / 2;
        for (int x = cx - hw; x <= cx + hw; x++) {
            for (int z = z0 + 1; z < z0 + len - 1; z++) {
                double d = Math.hypot(x - cx, z - zc);
                if ((d >= 9 && d < 10.2) || (d >= 13 && d < 14)) {
                    set(j, x, FY - 1, z, b(Blocks.POLISHED_ANDESITE));
                } else if (d < 5.8 && d >= 4) {
                    set(j, x, FY - 1, z, b(Blocks.POLISHED_BLACKSTONE_BRICKS));
                }
            }
        }
        // fuente central con una estatua de cuervo
        for (int a = -4; a <= 4; a++) {
            for (int c = -4; c <= 4; c++) {
                double d = Math.hypot(a, c);
                if (d <= 4.4 && d > 3.2) {
                    set(j, cx + a, FY, zc + c, b(Blocks.STONE_BRICK_WALL));
                } else if (d <= 3.2) {
                    set(j, cx + a, FY - 1, zc + c, b(Blocks.WATER));
                }
            }
        }
        for (int y = 0; y < 4; y++) {
            set(j, cx, FY + y, zc, b(Blocks.POLISHED_BLACKSTONE_BRICKS));
        }
        set(j, cx, FY + 4, zc, b(Blocks.BLACKSTONE));
        set(j, cx, FY + 5, zc, b(Blocks.COAL_BLOCK));
        set(j, cx - 1, FY + 5, zc, b(Blocks.BLACKSTONE_SLAB));
        set(j, cx + 1, FY + 5, zc, b(Blocks.BLACKSTONE_SLAB));
        set(j, cx, FY + 6, zc + 1, b(Blocks.COAL_BLOCK));
        set(j, cx, FY + 6, zc + 2, b(Blocks.BLACKSTONE_SLAB));
        set(j, cx, FY + 6, zc - 1, b(Blocks.SOUL_LANTERN));
        // puestos de mercado abandonados
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + Math.PI / 4;
            stall(j, cx + (int) Math.round(Math.cos(a) * 11.5), zc + (int) Math.round(Math.sin(a) * 11.5), r);
        }
        for (int i = 0; i < 14; i++) {
            int x = cx - hw + 1 + r.nextInt(2 * hw - 1), z = z0 + 3 + r.nextInt(len - 6);
            if (Math.hypot(x - cx, z - zc) > 6 && r.nextBoolean()) {
                set(j, x, FY, z, r.nextInt(3) == 0 ? b(Blocks.BARREL) : r.nextInt(2) == 0 ? b(Blocks.HAY_BLOCK) : b(Blocks.COBWEB));
            }
        }
        for (int a = 0; a < 8; a++) {
            double an = a * Math.PI / 4;
            lampPost(j, cx + (int) Math.round(Math.cos(an) * 15), zc + (int) Math.round(Math.sin(an) * 15), true);
        }
    }

    private static void stall(Job j, int x, int z, RandomSource r) {
        BlockState fence = b(Blocks.DARK_OAK_FENCE);
        for (int sx : new int[]{0, 3}) {
            for (int sz : new int[]{0, 2}) {
                for (int y = 0; y < 3; y++) {
                    set(j, x + sx, FY + y, z + sz, fence);
                }
            }
        }
        for (int a = 0; a <= 3; a++) {
            for (int c = 0; c <= 2; c++) {
                set(j, x + a, FY + 3, z + c, (a + c) % 2 == 0 ? b(Blocks.RED_WOOL) : b(Blocks.BLACK_WOOL));
            }
        }
        set(j, x + 1, FY, z + 1, b(Blocks.BARREL));
        set(j, x + 2, FY, z + 1, b(Blocks.HAY_BLOCK));
        set(j, x + 1, FY + 2, z + 1, b(Blocks.LANTERN).setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
    }

    private static void churchPlaza(Job j, int cx, int z0, int len, int hw, RandomSource r) {
        int zc = z0 + len / 2 + 4;
        for (int x = cx - hw; x <= cx + hw; x++) {
            for (int z = z0 + 1; z < z0 + len - 1; z++) {
                double d = Math.hypot(x - cx, z - zc);
                if (d < 8) {
                    set(j, x, FY - 1, z, d < 6 ? b(Blocks.POLISHED_BLACKSTONE_BRICKS) : b(Blocks.CRYING_OBSIDIAN));
                } else if (d >= 13 && d < 14) {
                    set(j, x, FY - 1, z, b(Blocks.POLISHED_ANDESITE));
                }
            }
        }
        // estatuas de cuervos y tumbas dentro de la plaza
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + 0.5;
            crowStatue(j, cx + (int) Math.round(Math.cos(a) * 12), zc + (int) Math.round(Math.sin(a) * 12));
        }
        for (int a = 0; a < 10; a++) {
            double an = a * Math.PI / 5;
            lampPost(j, cx + (int) Math.round(Math.cos(an) * 17), zc + (int) Math.round(Math.sin(an) * 14), true);
        }
        for (int i = 0; i < 12; i++) {
            int x = cx - hw + 1 + r.nextInt(2 * hw - 1), z = z0 + 3 + r.nextInt(len - 12);
            if (Math.hypot(x - cx, z - zc) > 9) {
                grave(j, x, z, r);
            }
        }
    }

    private static void houseRows(Job j, int cx, int hwIn, int z0, int len, RandomSource r) {
        for (int side : new int[]{-1, 1}) {
            int zs = z0 + 1;
            while (zs < z0 + len - 9) {
                int w = 7 + r.nextInt(5);
                if (zs + w > z0 + len - 2) {
                    w = z0 + len - 2 - zs;
                }
                if (w < 6) {
                    break;
                }
                house(j, cx + side * hwIn, side, zs, w, 9, 5 + r.nextInt(3), r);
                zs += w + 1;
            }
        }
    }

    /** Casa con entramado de madera: u = profundidad desde la fachada, v = a lo largo de la calle. */
    static void house(Job j, int xi, int side, int zs, int w, int d, int wallH, RandomSource r) {
        BlockState plaster = b(Blocks.WHITE_TERRACOTTA);
        BlockState timber = b(Blocks.DARK_OAK_LOG);
        BlockState beam = b(Blocks.DARK_OAK_PLANKS);
        BlockState base = b(Blocks.STONE_BRICKS);
        for (int u = 0; u < d; u++) {
            for (int v = 0; v < w; v++) {
                int x = xi + side * u, z = zs + v;
                boolean edge = u == 0 || u == d - 1 || v == 0 || v == w - 1;
                set(j, x, FY - 1, z, b(Blocks.SPRUCE_PLANKS));
                if (!edge) {
                    continue;
                }
                boolean corner = (u == 0 || u == d - 1) && (v == 0 || v == w - 1);
                for (int y = 0; y < wallH; y++) {
                    BlockState s;
                    if (corner) {
                        s = timber;
                    } else if (y == 0) {
                        s = base;
                    } else if (y == wallH - 1 || (wallH >= 6 && y == wallH / 2 + 1)) {
                        s = beam;
                    } else if ((u == 0 || u == d - 1) && v % 3 == 0) {
                        s = timber;
                    } else {
                        s = plaster;
                    }
                    set(j, x, FY + y, z, s);
                }
            }
        }
        // ventanas encendidas y puerta en la fachada
        int dv = w / 2;
        Direction face = side > 0 ? Direction.WEST : Direction.EAST;
        BlockState lower = b(Blocks.SPRUCE_DOOR).setValue(DoorBlock.FACING, face).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        BlockState upper = b(Blocks.SPRUCE_DOOR).setValue(DoorBlock.FACING, face).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        set(j, xi, FY + 1, zs + dv, lower);
        set(j, xi, FY + 2, zs + dv, upper);
        int[] wv = {1 + (w > 8 ? 1 : 0), w - 2 - (w > 8 ? 1 : 0)};
        for (int k = 0; k < 2; k++) {
            BlockState win = r.nextInt(3) == 0 ? b(Blocks.OCHRE_FROGLIGHT) : b(Blocks.ORANGE_STAINED_GLASS);
            for (int y = 2; y <= 3; y++) {
                set(j, xi, FY + y, zs + wv[k], win);
            }
            set(j, xi, FY + 1, zs + wv[k], b(Blocks.DARK_OAK_TRAPDOOR));
        }
        set(j, xi - side, FY, zs + dv - 2, b(Blocks.DARK_OAK_FENCE));
        set(j, xi - side, FY + 1, zs + dv - 2, b(Blocks.SOUL_LANTERN));
        // tejado a dos aguas con eje a lo largo de la calle
        Direction up = side > 0 ? Direction.EAST : Direction.WEST;
        Direction down = side > 0 ? Direction.WEST : Direction.EAST;
        int half = (d - 1) / 2;
        for (int k = 0; k < half; k++) {
            for (int v = -1; v <= w; v++) {
                set(j, xi + side * k, FY + wallH + k, zs + v, stair(Blocks.DEEPSLATE_TILE_STAIRS, up));
                set(j, xi + side * (d - 1 - k), FY + wallH + k, zs + v, stair(Blocks.DEEPSLATE_TILE_STAIRS, down));
            }
            // hastiales
            for (int u = k + 1; u <= d - 2 - k; u++) {
                for (int v : new int[]{0, w - 1}) {
                    set(j, xi + side * u, FY + wallH + k, zs + v, (u == k + 1 || u == d - 2 - k) ? timber : plaster);
                }
            }
        }
        for (int v = -1; v <= w; v++) {
            set(j, xi + side * half, FY + wallH + half, zs + v, b(Blocks.DEEPSLATE_TILE_SLAB));
        }
        // ventana del hastial y chimenea con humo
        set(j, xi + side * half, FY + wallH + 1, zs, b(Blocks.OCHRE_FROGLIGHT));
        if (r.nextInt(3) != 0) {
            int cu = d - 2, cv = 2 + r.nextInt(Math.max(1, w - 4));
            int top = wallH + half + 2;
            for (int y = wallH; y <= top; y++) {
                set(j, xi + side * cu, FY + y, zs + cv, b(Blocks.STONE_BRICKS));
            }
            set(j, xi + side * cu, FY + top + 1, zs + cv, b(Blocks.CAMPFIRE).setValue(net.minecraft.world.level.block.CampfireBlock.SIGNAL_FIRE, true));
        }
        if (r.nextInt(5) == 0) {
            tower(j, xi + side * (d + 2), zs + w / 2, 3, wallH + 8, 9);
        }
    }

    // ============================================================ catedral (fachada)
    private static void church(Job j, int cx, int zf) {
        RandomSource r = j.r;
        int zt = 8;
        for (int x = cx - 22; x <= cx + 22; x++) {
            for (int z = zf; z < zf + zt; z++) {
                boolean tow = Math.abs(x - cx) >= 13;
                int hgt = tow ? 42 : (z < zf + 4 ? 30 - Math.max(0, (Math.abs(x - cx) - 8)) : 0);
                if (!tow && z >= zf + 4) {
                    continue;
                }
                for (int y = 0; y < hgt; y++) {
                    set(j, x, FY + y, z, y % 10 == 9 ? b(Blocks.POLISHED_BLACKSTONE_BRICKS) : j.p.mixWall(r));
                }
            }
        }
        // frontón triangular
        for (int k = 0; k < 10; k++) {
            for (int x = cx - 12 + k; x <= cx + 12 - k; x++) {
                for (int z = zf; z < zf + 4; z++) {
                    set(j, x, FY + 27 + k, z, j.p.mixWall(r));
                }
            }
        }
        // agujas de las torres
        for (int sx : new int[]{-1, 1}) {
            int tx = cx + sx * 17;
            for (int k = 0; k < 22; k++) {
                int half = Math.max(0, 5 - k / 4);
                for (int x = tx - half; x <= tx + half; x++) {
                    for (int z = zf + 4 - half; z <= zf + 4 + half; z++) {
                        if (k < 21 && (Math.abs(x - tx) == half || Math.abs(z - (zf + 4)) == half)) {
                            set(j, x, FY + 42 + k, z, b(Blocks.DEEPSLATE_TILES));
                        } else if (k < 21) {
                            set(j, x, FY + 42 + k, z, AIR);
                        }
                    }
                }
            }
            set(j, tx, FY + 63, zf + 4, b(Blocks.LIGHTNING_ROD));
            // campanario: ventanas con luz y campana
            for (int y = 31; y < 35; y++) {
                set(j, tx, FY + y, zf, b(Blocks.OCHRE_FROGLIGHT));
            }
            set(j, tx, FY + 39, zf + 4, b(Blocks.BELL));
            for (int y = 8; y < 29; y += 7) {
                for (int dx = -1; dx <= 1; dx++) {
                    set(j, tx + dx, FY + y, zf, b(Blocks.PURPLE_STAINED_GLASS));
                    set(j, tx + dx, FY + y + 1, zf, b(Blocks.PURPLE_STAINED_GLASS));
                }
            }
        }
        // rosetón
        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = -5; dy <= 5; dy++) {
                double d = Math.hypot(dx, dy);
                if (d <= 5.2) {
                    double ang = Math.atan2(dy, dx);
                    int seg = (int) Math.floor((ang + Math.PI) / (Math.PI / 6));
                    BlockState g = d < 1.5 ? b(Blocks.SEA_LANTERN) : (d > 4 && seg % 2 == 0) ? b(Blocks.CRYING_OBSIDIAN) : GLASS[(seg + (d > 2.8 ? 1 : 0)) % GLASS.length];
                    set(j, cx + dx, FY + 21 + dy, zf, g);
                }
            }
        }
        // pórtico ojival tallado en la puerta (9 de ancho): marco de obsidiana llorona
        int[] halfAt = {4, 4, 4, 4, 4, 4, 4, 4, 4, 3, 3, 2, 2, 1, 0};
        for (int y = 0; y < halfAt.length; y++) {
            for (int z = zf; z < zf + 4; z++) {
                for (int x = -halfAt[y] - 1; x <= halfAt[y] + 1; x++) {
                    boolean frame = Math.abs(x) > halfAt[y];
                    set(j, cx + x, FY + y, z, frame ? b(Blocks.CRYING_OBSIDIAN) : AIR);
                }
            }
        }
        set(j, cx, FY + 16, zf, b(Blocks.SOUL_LANTERN));
        // gárgolas
        for (int sx : new int[]{-1, 1}) {
            for (int y : new int[]{26, 38}) {
                set(j, cx + sx * 13, FY + y, zf - 1, b(Blocks.BLACKSTONE_STAIRS).setValue(StairBlock.FACING, Direction.NORTH));
                set(j, cx + sx * 13, FY + y + 1, zf - 1, b(Blocks.CHISELED_POLISHED_BLACKSTONE));
            }
        }
        // escalones de entrada
        for (int k = 0; k < 3; k++) {
            for (int x = cx - 6 - k; x <= cx + 6 + k; x++) {
                set(j, x, FY + 2 - k - 1 + 0, zf - 1 - (2 - k), b(Blocks.POLISHED_BLACKSTONE_BRICKS));
            }
        }
        flush(j);
    }

}
