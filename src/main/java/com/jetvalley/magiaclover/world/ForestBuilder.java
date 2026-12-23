package com.jetvalley.magiaclover.world;

import com.jetvalley.magiaclover.block.DungeonPortalBlock;
import com.jetvalley.magiaclover.entity.YggraEntity;
import com.jetvalley.magiaclover.registry.ModBlocks;
import com.jetvalley.magiaclover.registry.ModEntities;
import com.jetvalley.magiaclover.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.jetvalley.magiaclover.world.DungeonBuilder.*;

/**
 * Mazmorra de Plantas: una isla flotante con un bosque mágico (senda, claro de combate, pantano venenoso, claro del
 * mini-jefe, manantial) y en el centro el Gran Árbol: se sube por dentro cuatro pisos hasta la copa, donde espera Yggra.
 */
final class ForestBuilder {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final int HW = 44;
    static final double R_IN = 16.5, R_OUT = 19.5;
    static final int FLOOR_H = 18;

    private static BlockState b(Block bl) {
        return bl.defaultBlockState();
    }

    static BlockState leaf(Block bl) {
        return bl.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    private static BlockState randLeaf(RandomSource r) {
        int k = r.nextInt(12);
        return k < 6 ? leaf(Blocks.DARK_OAK_LEAVES) : k < 8 ? leaf(Blocks.AZALEA_LEAVES) : k < 10 ? leaf(Blocks.FLOWERING_AZALEA_LEAVES) : leaf(Blocks.CHERRY_LEAVES);
    }

    // ============================================================ plan
    static void plan(Job j) {
        DungeonData.Instance in = j.in;
        int cx = j.cx;
        int z0 = in.origin.getZ();
        RandomSource r = j.r;
        final int by = FY;
        j.by = by;
        List<int[]> doors = new ArrayList<>();
        int[] lens = {34, 44, 42, 40, 50, 36, 46, 52, 26};
        int sum = 0;
        for (int l : lens) {
            sum += l;
        }
        int zEndPath = z0 + sum;
        int zt = zEndPath + 30;

        // ------------------------------------------------------------ la isla
        for (int x = cx - HW; x <= cx + HW; x++) {
            for (int z = z0 - 6; z <= zt + 44; z++) {
                double edge = Math.max(Math.abs(x - cx) - (HW - 6), 0);
                int k = r.nextInt(16);
                set(j, x, by - 1, z, k < 11 ? b(Blocks.GRASS_BLOCK) : k < 13 ? b(Blocks.PODZOL) : k < 14 ? b(Blocks.MOSS_BLOCK) : b(Blocks.ROOTED_DIRT));
                set(j, x, by - 2, z, b(Blocks.DIRT));
                set(j, x, by - 3, z, r.nextInt(3) == 0 ? b(Blocks.MOSSY_COBBLESTONE) : b(Blocks.STONE));
                if (edge > 0 && r.nextInt(2) == 0) {
                    set(j, x, by - 4, z, b(Blocks.DIRT));
                }
            }
        }
        // raíces que cuelgan bajo la isla
        for (int i = 0; i < 160; i++) {
            int x = cx - HW + r.nextInt(2 * HW + 1);
            int z = z0 - 6 + r.nextInt(zt + 51 - z0);
            int len = 4 + r.nextInt(14);
            for (int y = 0; y < len; y++) {
                set(j, x, by - 4 - y, z, y > len - 3 ? b(Blocks.HANGING_ROOTS) : b(Blocks.MANGROVE_ROOTS));
            }
        }
        flush(j);

        // ------------------------------------------------------------ 1. CLARO DE ENTRADA
        int z = z0;
        int len = lens[0];
        sideHedges(j, cx, 15, z, len, 14);
        hedgeRow(j, cx, 15, z, 18);
        hedgeRow(j, cx, 15, z + len, 14);
        flora(j, cx - 15, z, cx + 15, z + len, 0.20, 0, r);
        lineTrees(j, cx, 15, z, len, 11, r, 18);
        for (int x = cx - 13; x <= cx + 13; x++) { // círculo rúnico de musgo
            for (int zz = z + 4; zz < z + len - 2; zz++) {
                double d = Math.hypot(x - cx, zz - (z + 19));
                if (d >= 7 && d < 8.2) {
                    set(j, x, by - 1, zz, b(Blocks.MOSSY_STONE_BRICKS));
                } else if (d < 2.6) {
                    set(j, x, by - 1, zz, b(Blocks.STRIPPED_DARK_OAK_WOOD));
                }
            }
        }
        // portal: arco de raíces vivas
        int pz = z + 1;
        for (int y = 0; y <= 8; y++) {
            for (int dx : new int[]{-4, -3, 3, 4}) {
                set(j, cx + dx, by + y, pz, y == 8 ? b(Blocks.MOSS_BLOCK) : b(Blocks.DARK_OAK_WOOD));
            }
        }
        for (int x = -3; x <= 3; x++) {
            set(j, cx + x, by + 7, pz, b(Blocks.STRIPPED_DARK_OAK_WOOD));
            set(j, cx + x, by + 8, pz, leaf(Blocks.FLOWERING_AZALEA_LEAVES));
        }
        for (int x = -1; x <= 1; x++) {
            for (int y = 0; y <= 5; y++) {
                set(j, cx + x, by + y, pz, ModBlocks.DUNGEON_PORTAL.get().defaultBlockState().setValue(DungeonPortalBlock.THEME, 0));
            }
        }
        set(j, cx - 4, by + 9, pz, b(Blocks.SHROOMLIGHT));
        set(j, cx + 4, by + 9, pz, b(Blocks.SHROOMLIGHT));
        giantFlower(j, cx - 9, z + 9, 9, b(Blocks.PINK_WOOL), r);
        giantFlower(j, cx + 10, z + 11, 11, b(Blocks.MAGENTA_WOOL), r);
        bigMushroom(j, cx - 11, z + 27, 7, 4, b(Blocks.RED_MUSHROOM_BLOCK));
        bigMushroom(j, cx + 11, z + 28, 6, 3, b(Blocks.BROWN_MUSHROOM_BLOCK));
        addRoom(j, DungeonData.T_ENTRY, cx - 14, by, z + 2, cx + 14, by + 14, z + len - 2);
        in.spawn = new BlockPos(cx, by, z + 10);
        int prevEnd = z + len;
        flush(j);

        // ------------------------------------------------------------ 2. SENDA (dardos de espinas y pinchos)
        z = prevEnd;
        len = lens[1];
        int hw = 3;
        sideHedges(j, cx, hw, z, len, 14);
        flora(j, cx - hw - 1, z, cx + hw + 1, z + len, 0.14, 1, r);
        for (int zz = z; zz < z + len; zz++) {
            for (int x = cx - 1; x <= cx + 1; x++) {
                if (r.nextInt(4) != 0) {
                    set(j, x, by - 1, zz, b(Blocks.DIRT_PATH));
                }
            }
        }
        lineTrees(j, cx, hw, z, len, 8, r, 22);
        addRoom(j, DungeonData.T_CORR, cx - hw, by, z + 1, cx + hw, by + 6, z + len - 2);
        for (int i = 0; i < 5; i++) {
            int tz = z + 5 + i * 8;
            int side = i % 2 == 0 ? 1 : -1;
            dispenser(j, cx + side * (hw + 1), by + 1, tz, -side, 0, i * 17);
            set(j, cx + side * (hw + 1), by + 2, tz, b(Blocks.SWEET_BERRY_BUSH).setValue(net.minecraft.world.level.block.SweetBerryBushBlock.AGE, 3));
        }
        for (int i = 0; i < 3; i++) {
            spikePad(j, cx - 2, z + 9 + i * 12, 5, 2, i * 30);
            flytrap(j, cx - hw - 2, z + 8 + i * 12, r);
            flytrap(j, cx + hw + 2, z + 14 + i * 12, r);
        }
        giantFern(j, cx - 7, z + 14, r);
        giantFern(j, cx + 7, z + 31, r);
        doors.add(new int[]{prevEnd - 1, z + 1, 2, 5});
        flush(j);
        prevEnd = z + len;

        // ------------------------------------------------------------ 3. CLARO DE COMBATE
        z = prevEnd;
        len = lens[2];
        hw = 20;
        sideHedges(j, cx, hw, z, len, 16);
        hedgeRow(j, cx, hw, z, 16);
        hedgeRow(j, cx, hw, z + len - 1, 16);
        flora(j, cx - hw, z, cx + hw, z + len, 0.22, 0, r);
        lineTrees(j, cx, hw, z, len, 9, r, 24);
        DungeonData.Room combat = addRoom(j, DungeonData.T_COMBAT, cx - hw, by, z + 1, cx + hw, by + 14, z + len - 2);
        int zc = z + len / 2;
        for (int x = cx - hw; x <= cx + hw; x++) { // anillos de flores y musgo
            for (int zz = z + 1; zz < z + len - 1; zz++) {
                double d = Math.hypot(x - cx, zz - zc);
                if ((d >= 11 && d < 12) || (d >= 5 && d < 6)) {
                    set(j, x, by - 1, zz, b(Blocks.MOSS_BLOCK));
                } else if (d < 2) {
                    set(j, x, by - 1, zz, b(Blocks.STRIPPED_DARK_OAK_WOOD));
                }
            }
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + 0.4;
            giantFlower(j, cx + (int) Math.round(Math.cos(a) * 16), zc + (int) Math.round(Math.sin(a) * 14), 8 + r.nextInt(6), randPetal(r), r);
        }
        for (int i = 0; i < 4; i++) {
            flytrap(j, cx + (i < 2 ? -1 : 1) * 17, zc + (i % 2 == 0 ? -1 : 1) * 12, r);
        }
        for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
                bigMushroom(j, cx + sx * 9, zc + sz * 9, 5, 3, r.nextBoolean() ? b(Blocks.RED_MUSHROOM_BLOCK) : b(Blocks.BROWN_MUSHROOM_BLOCK));
            }
        }
        chest(j, cx - hw, z + 3, Direction.EAST, combat);
        doors.add(new int[]{prevEnd - 1, z + 1, 2, 5});
        gate(j, combat, cx, z, 2, 4);
        gate(j, combat, cx, z + len - 1, 2, 4);
        flush(j);
        prevEnd = z + len;

        // ------------------------------------------------------------ 4. SENDA DE ESPORAS (llamas y dardos)
        z = prevEnd;
        len = lens[3];
        hw = 3;
        sideHedges(j, cx, hw, z, len, 14);
        flora(j, cx - hw - 1, z, cx + hw + 1, z + len, 0.14, 1, r);
        lineTrees(j, cx, hw, z, len, 8, r, 22);
        addRoom(j, DungeonData.T_CORR, cx - hw, by, z + 1, cx + hw, by + 8, z + len - 2);
        for (int i = 0; i < 5; i++) {
            int tz = z + 5 + i * 7;
            int side = i % 2 == 0 ? 1 : -1;
            flameVent(j, cx + side * (hw + 1), by, tz, -side, 0, i * 23);
            bigMushroom(j, cx + side * (hw + 3), tz, 4, 2, b(Blocks.RED_MUSHROOM_BLOCK));
            if (i % 2 == 1) {
                dispenser(j, cx - side * (hw + 1), by + 1, tz + 3, side, 0, i * 11);
            }
        }
        for (int i = 0; i < 2; i++) {
            spikePad(j, cx - 3, z + 12 + i * 14, 7, 2, i * 40);
        }
        doors.add(new int[]{prevEnd - 1, z + 1, 2, 5});
        flush(j);
        prevEnd = z + len;

        // ------------------------------------------------------------ 5. PANTANO VENENOSO
        z = prevEnd;
        len = lens[4];
        hw = 15;
        pitRoom(j, hw, z, len, 16);
        for (int i = 0; i < 14; i++) { // troncos muertos que asoman del pantano
            int x = cx + (r.nextBoolean() ? -1 : 1) * (7 + r.nextInt(6));
            int zz = z + 12 + r.nextInt(len - 24);
            for (int y = by - 8; y <= by + 1 + r.nextInt(4); y++) {
                set(j, x, y, zz, b(Blocks.DARK_OAK_WOOD));
            }
        }
        for (int i = 0; i < 6; i++) {
            bigMushroom(j, cx + (i % 2 == 0 ? -1 : 1) * (hw - 2), z + 4 + i * 7, 5 + r.nextInt(3), 3, b(Blocks.RED_MUSHROOM_BLOCK));
        }
        flora(j, cx - hw, z, cx - hw + 3, z + len, 0.3, 0, r);
        flora(j, cx + hw - 3, z, cx + hw, z + len, 0.3, 0, r);
        lineTrees(j, cx, hw, z, len, 10, r, 26);
        doors.add(new int[]{prevEnd - 1, z + 1, 2, 5});
        flush(j);
        prevEnd = z + len;

        // ------------------------------------------------------------ 6. SENDA DE FRUTOS (aplastadores y pinchos)
        z = prevEnd;
        len = lens[5];
        hw = 3;
        sideHedges(j, cx, hw, z, len, 14);
        flora(j, cx - hw - 1, z, cx + hw + 1, z + len, 0.14, 1, r);
        lineTrees(j, cx, hw, z, len, 8, r, 22);
        addRoom(j, DungeonData.T_CORR, cx - hw, by, z + 1, cx + hw, by + 7, z + len - 2);
        for (int i = 0; i < 3; i++) {
            crushFruit(j, cx - 2, z + 5 + i * 8, 5, 3, i * 33, 8);
        }
        for (int i = 0; i < 2; i++) {
            spikePad(j, cx - 2, z + 9 + i * 8, 5, 2, 20 + i * 40);
            flytrap(j, cx + hw + 2, z + 8 + i * 8, r);
        }
        doors.add(new int[]{prevEnd - 1, z + 1, 2, 5});
        flush(j);
        prevEnd = z + len;

        // ------------------------------------------------------------ 7. CLARO DEL GUARDIÁN
        z = prevEnd;
        len = lens[6];
        hw = 22;
        sideHedges(j, cx, hw, z, len, 18);
        hedgeRow(j, cx, hw, z, 18);
        hedgeRow(j, cx, hw, z + len - 1, 18);
        flora(j, cx - hw, z, cx + hw, z + len, 0.18, 0, r);
        lineTrees(j, cx, hw, z, len, 9, r, 28);
        DungeonData.Room mini = addRoom(j, DungeonData.T_MINI, cx - hw, by, z + 1, cx + hw, by + 16, z + len - 2);
        zc = z + len / 2;
        for (int x = cx - hw; x <= cx + hw; x++) { // gran tocón central
            for (int zz = z + 1; zz < z + len - 1; zz++) {
                double d = Math.hypot(x - cx, zz - zc);
                if (d < 7) {
                    set(j, x, by - 1, zz, d < 5.5 ? b(Blocks.STRIPPED_DARK_OAK_WOOD) : b(Blocks.DARK_OAK_WOOD));
                    if (d < 6.2 && d > 5.2 && ((int) (d * 7 + x) % 3 == 0)) {
                        set(j, x, by, zz, b(Blocks.MOSS_CARPET));
                    }
                } else if (d >= 12 && d < 13) {
                    set(j, x, by - 1, zz, b(Blocks.MOSS_BLOCK));
                }
            }
        }
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + Math.PI / 8;
            int px = cx + (int) Math.round(Math.cos(a) * 14), pz2 = zc + (int) Math.round(Math.sin(a) * 14);
            if (i % 2 == 0) {
                bigMushroom(j, px, pz2, 9, 4, i % 4 == 0 ? b(Blocks.RED_MUSHROOM_BLOCK) : b(Blocks.BROWN_MUSHROOM_BLOCK));
            } else {
                giantFlower(j, px, pz2, 10 + r.nextInt(4), randPetal(r), r);
            }
        }
        mini.chest = new BlockPos(cx, by, z + len - 4);
        for (int sx : new int[]{-1, 1}) {
            set(j, cx + sx * 3, by, z + len - 3, b(Blocks.CAMPFIRE));
        }
        doors.add(new int[]{prevEnd - 1, z + 1, 2, 5});
        gate(j, mini, cx, z, 2, 4);
        gate(j, mini, cx, z + len - 1, 2, 4);
        flush(j);
        prevEnd = z + len;

        // ------------------------------------------------------------ 8. SENDA DE ESPINAS (trampas + enemigos)
        z = prevEnd;
        len = lens[7];
        hw = 4;
        sideHedges(j, cx, hw, z, len, 14);
        flora(j, cx - hw - 1, z, cx + hw + 1, z + len, 0.12, 1, r);
        lineTrees(j, cx, hw, z, len, 7, r, 24);
        for (int zz = z + 1; zz < z + len - 1; zz++) { // túnel de ramas
            for (int x = cx - hw - 1; x <= cx + hw + 1; x++) {
                double t = Math.abs(x - cx) / (double) (hw + 1);
                int yy = 9 + (int) Math.round((1 - t * t) * 3);
                if ((zz + x) % 5 != 0) {
                    set(j, x, by + yy, zz, r.nextInt(3) == 0 ? b(Blocks.DARK_OAK_WOOD) : randLeaf(r));
                }
                if ((zz % 4 == 0) && Math.abs(x - cx) <= hw && r.nextInt(3) == 0) {
                    vine(j, x, by + yy - 1, zz, 2 + r.nextInt(5));
                }
            }
        }
        addRoom(j, DungeonData.T_GAUNT, cx - hw, by, z + 1, cx + hw, by + 8, z + len - 2);
        for (int i = 0; i < 8; i++) {
            int tz = z + 4 + i * 6;
            switch (i % 4) {
                case 0 -> dispenser(j, cx + (hw + 1), by + 1, tz, -1, 0, i * 9);
                case 1 -> spikePad(j, cx - 4, tz, 9, 2, i * 25);
                case 2 -> flameVent(j, cx - (hw + 1), by, tz, 1, 0, i * 13);
                default -> crushFruit(j, cx - 4, tz, 9, 3, i * 19, 8);
            }
        }
        doors.add(new int[]{prevEnd - 1, z + 1, 2, 5});
        flush(j);
        prevEnd = z + len;

        // ------------------------------------------------------------ 9. MANANTIAL (descanso)
        z = prevEnd;
        len = lens[8];
        hw = 10;
        sideHedges(j, cx, hw, z, len, 16);
        hedgeRow(j, cx, hw, z, 16);
        flora(j, cx - hw, z, cx + hw, z + len, 0.35, 0, r);
        lineTrees(j, cx, hw, z, len, 9, r, 26);
        addRoom(j, DungeonData.T_ANTE, cx - hw, by, z + 1, cx + hw, by + 10, z + len - 2);
        zc = z + len / 2;
        for (int x = cx - 6; x <= cx + 6; x++) {
            for (int zz = zc - 6; zz <= zc + 6; zz++) {
                double d = Math.hypot(x - cx, zz - zc);
                if (d < 2.4) {
                    set(j, x, by - 1, zz, b(Blocks.WATER));
                    set(j, x, by - 2, zz, b(Blocks.CLAY));
                } else if (d < 3.6) {
                    set(j, x, by - 1, zz, b(Blocks.MOSS_BLOCK));
                    set(j, x, by, zz, b(Blocks.MOSS_CARPET));
                } else if (d < 4.6) {
                    set(j, x, by - 1, zz, b(Blocks.STRIPPED_DARK_OAK_WOOD));
                } else if (d < 5.6) {
                    set(j, x, by - 1, zz, b(Blocks.SHROOMLIGHT));
                }
            }
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            int px = cx + (int) Math.round(Math.cos(a) * 7), pz3 = zc + (int) Math.round(Math.sin(a) * 7);
            for (int y = 0; y < 5; y++) {
                set(j, px, by + y, pz3, b(Blocks.DARK_OAK_WOOD));
            }
            set(j, px, by + 5, pz3, b(Blocks.LANTERN));
            set(j, px + 1, by, pz3, b(Blocks.AZALEA));
        }
        in.rest = new BlockPos(cx, by, zc);
        chest(j, cx - hw, zc, Direction.EAST, null);
        doors.add(new int[]{prevEnd - 1, z + 1, 2, 5});
        flush(j);
        prevEnd = z + len;

        // ------------------------------------------------------------ 10. EL GRAN ÁRBOL
        sideHedges(j, cx, 10, prevEnd, zt - 24 - prevEnd, 18);
        lineTrees(j, cx, 10, prevEnd, zt - 24 - prevEnd, 8, r, 26);
        flora(j, cx - 10, prevEnd, cx + 10, zt - 24, 0.3, 0, r);
        hedgeLine(j, cx - HW + 1, zt - 24, cx - HW + 1, zt + 42, 24);
        hedgeLine(j, cx + HW - 1, zt - 24, cx + HW - 1, zt + 42, 24);
        hedgeLine(j, cx - HW + 1, zt + 42, cx + HW - 1, zt + 42, 24);
        hedgeLine(j, cx - HW + 1, zt - 24, cx - 12, zt - 24, 20);
        hedgeLine(j, cx + 12, zt - 24, cx + HW - 1, zt - 24, 20);
        flora(j, cx - HW + 3, zt - 22, cx + HW - 3, zt + 40, 0.12, 0, r);
        for (int i = 0; i < 26; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 36 + r.nextDouble() * 6;
            int tx = cx + (int) Math.round(Math.cos(a) * d), tzz = zt + (int) Math.round(Math.sin(a) * d);
            if (Math.abs(tx - cx) < HW - 4 && tzz > zt - 20 && tzz < zt + 38) {
                tree(j, tx, tzz, 18 + r.nextInt(14), 2 + r.nextInt(2), r);
            }
        }
        greatTree(j, cx, zt, prevEnd, doors);

        // ------------------------------------------------------------ rincones secretos
        secretNook(j, cx + 26, z0 + 97, -1, r);
        secretNook(j, cx - 26, z0 + 268, 1, r);

        for (int[] d : doors) {
            final int[] dd = d;
            j.late.add(() -> CrowBuilder.carveDoorAt(j, dd[0], dd[1], dd[2], dd[3], FY));
        }
        flush(j);
        for (Runnable rr : j.late) {
            j.q.add(rr);
        }
    }

    // ============================================================ el Gran Árbol
    private static void greatTree(Job j, int cx, int zt, int approachZ, List<int[]> doors) {
        DungeonData.Instance in = j.in;
        RandomSource r = j.r;
        int y0 = FY;
        int[] yf = {y0, y0 + FLOOR_H, y0 + 2 * FLOOR_H, y0 + 3 * FLOOR_H, y0 + 4 * FLOOR_H};
        int top = yf[4];

        // tronco (cilindro hueco con base ensanchada)
        for (int y = y0 - 3; y < top - 1; y++) {
            double flare = y < y0 + 12 ? (y0 + 12 - y) * 0.7 : 0;
            int rr = (int) Math.ceil(R_OUT + flare) + 1;
            for (int x = cx - rr; x <= cx + rr; x++) {
                for (int z = zt - rr; z <= zt + rr; z++) {
                    double d = Math.hypot(x - cx, z - zt);
                    if (d >= R_IN && d < R_OUT + flare) {
                        int k = r.nextInt(14);
                        BlockState s = k < 8 ? b(Blocks.DARK_OAK_WOOD) : k < 10 ? b(Blocks.STRIPPED_DARK_OAK_WOOD) : k < 12 ? b(Blocks.MOSS_BLOCK) : b(Blocks.DARK_OAK_LOG);
                        if (d > R_OUT + flare - 1.2 && r.nextInt(30) == 0) {
                            s = b(Blocks.SHROOMLIGHT);
                        }
                        set(j, x, y, z, s);
                    }
                }
            }
        }
        flush(j);
        // raíces enormes
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6 + r.nextDouble() * 0.3;
            double len = 12 + r.nextInt(12);
            for (double t = 0; t < len; t += 0.5) {
                double rad = R_OUT + t;
                int x = cx + (int) Math.round(Math.cos(a + t * 0.02) * rad), z = zt + (int) Math.round(Math.sin(a + t * 0.02) * rad);
                int y = y0 + (int) Math.round(10 * Math.exp(-t / 6.0)) - 1;
                int th = t < 8 ? 2 : 1;
                for (int dx = 0; dx < th + 1; dx++) {
                    for (int dy = 0; dy < th + 1; dy++) {
                        set(j, x + dx, y + dy, z, b(Blocks.DARK_OAK_WOOD));
                        set(j, x, y + dy, z + dx, b(Blocks.DARK_OAK_WOOD));
                    }
                }
                if (r.nextInt(8) == 0) {
                    set(j, x, y + th + 1, z, b(Blocks.MOSS_CARPET));
                }
            }
        }
        flush(j);
        // pisos y huecos de escalera
        for (int k = 0; k <= 3; k++) {
            int y = yf[k];
            for (int x = cx - 17; x <= cx + 17; x++) {
                for (int z = zt - 17; z <= zt + 17; z++) {
                    double d = Math.hypot(x - cx, z - zt);
                    if (d < R_IN) {
                        BlockState s;
                        if (k == 0) {
                            s = d < 3 ? b(Blocks.STRIPPED_DARK_OAK_WOOD) : (d >= 6 && d < 7 ? b(Blocks.STRIPPED_DARK_OAK_WOOD) : r.nextInt(3) == 0 ? b(Blocks.PODZOL) : b(Blocks.MOSS_BLOCK));
                        } else {
                            s = d < 2.5 ? b(Blocks.SHROOMLIGHT) : (d >= 9 && d < 9.6) ? b(Blocks.MOSS_BLOCK) : ((x + z) % 2 == 0 ? b(Blocks.DARK_OAK_PLANKS) : b(Blocks.STRIPPED_DARK_OAK_LOG));
                        }
                        set(j, x, y - 1, z, s);
                        set(j, x, y - 2, z, b(Blocks.DARK_OAK_WOOD));
                    }
                }
            }
        }
        flush(j);
        // escaleras: cuatro tramos alrededor del hueco
        for (int k = 0; k <= 3; k++) {
            stairRun(j, cx, zt, k, yf[k]);
        }
        flush(j);
        // decoración interior por piso
        for (int k = 0; k <= 3; k++) {
            int y = yf[k];
            int ceil = yf[k + 1] - 3;
            for (int i = 0; i < 60; i++) {
                double a = r.nextDouble() * Math.PI * 2, d = r.nextDouble() * 14;
                int x = cx + (int) Math.round(Math.cos(a) * d), z = zt + (int) Math.round(Math.sin(a) * d);
                if (Math.abs(x - cx) >= 8 || Math.abs(z - zt) >= 8) {
                    continue; // deja libre la franja de escaleras
                }
                int hl = 2 + r.nextInt(5);
                for (int h2 = 0; h2 < hl; h2++) {
                    set(j, x, ceil - h2, z, h2 == hl - 1 ? b(Blocks.HANGING_ROOTS) : b(Blocks.MANGROVE_ROOTS));
                }
                if (r.nextInt(4) == 0) {
                    vine(j, x + 1, ceil, z, 3 + r.nextInt(5));
                }
            }
            for (int i = 0; i < 18; i++) {
                double a = r.nextDouble() * Math.PI * 2, d = r.nextDouble() * 6;
                set(j, cx + (int) Math.round(Math.cos(a) * d), y, zt + (int) Math.round(Math.sin(a) * d), r.nextBoolean() ? b(Blocks.RED_MUSHROOM) : b(Blocks.BROWN_MUSHROOM));
            }
            // luces: racimos de shroomlight en el techo
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 + 0.4;
                set(j, cx + (int) Math.round(Math.cos(a) * 12), ceil, zt + (int) Math.round(Math.sin(a) * 12), b(Blocks.SHROOMLIGHT));
            }
            set(j, cx, ceil, zt, b(Blocks.SHROOMLIGHT));
            set(j, cx + 1, ceil, zt, b(Blocks.SHROOMLIGHT));
            // ventanales de savia (vidrio teñido) en los puntos cardinales y diagonales
            for (int w = 0; w < 8; w++) {
                double a = w * Math.PI / 4 + Math.PI / 8;
                for (int dy = 3; dy <= 9; dy++) {
                    int half = dy > 6 ? 9 - dy : 1;
                    for (int dd = -half; dd <= half; dd++) {
                        double rad = R_IN + 0.6;
                        double px = cx + Math.cos(a) * rad - Math.sin(a) * dd, pz2 = zt + Math.sin(a) * rad + Math.cos(a) * dd;
                        for (double t = 0; t < 3.2; t += 0.5) {
                            int x = (int) Math.round(px + Math.cos(a) * t), z = (int) Math.round(pz2 + Math.sin(a) * t);
                            set(j, x, y + dy, z, (dd + dy) % 2 == 0 ? b(Blocks.LIME_STAINED_GLASS) : b(Blocks.YELLOW_STAINED_GLASS));
                        }
                    }
                }
            }
        }
        flush(j);

        // ---- puerta (norte) y habitaciones
        int zDoorIn = zt - (int) Math.round(R_IN);
        for (int y = 0; y < 8; y++) {
            for (int dx = -3; dx <= 3; dx++) {
                int half = y < 5 ? 3 : y == 5 ? 2 : y == 6 ? 1 : 0;
                for (int z = zt - 28; z <= zDoorIn; z++) {
                    double d = Math.hypot(dx, z - zt);
                    if (d >= R_IN - 0.5 && d < R_OUT + 8 && Math.abs(dx) <= half) {
                        set(j, cx + dx, y0 + y, z, AIR);
                    }
                }
            }
        }
        flush(j);
        DungeonData.Room[] rooms = new DungeonData.Room[4];
        int[] types = {DungeonData.T_COMBAT, DungeonData.T_GAUNT, DungeonData.T_MINI, DungeonData.T_ANTE};
        for (int k = 0; k < 4; k++) {
            j.by = yf[k];
            rooms[k] = addRoom(j, types[k], cx - 16, yf[k], zt - 16, cx + 16, yf[k] + FLOOR_H - 3, zt + 16);
            rooms[k].sy = yf[k];
        }
        // piso 0: combate (puerta + base de escalera)
        j.by = yf[0];
        gate(j, rooms[0], cx, zt - 18, 3, 5);
        rooms[0].gates.add(new int[]{cx - 11, yf[0] + 1, zt + 9, cx - 11, yf[0] + 4, zt + 11});
        // piso 1: galería de trampas en anillo
        j.by = yf[1];
        for (int i = 0; i < 4; i++) {
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            int px = cx - dirs[i][0] * 16, pz2 = zt - dirs[i][1] * 16;
            dispenser(j, px, yf[1] + 1, pz2, dirs[i][0], dirs[i][1], i * 15);
        }
        flameVent(j, cx + 15, yf[1], zt + 2, -1, 0, 20);
        flameVent(j, cx - 15, yf[1], zt - 2, 1, 0, 60);
        spikePad(j, cx - 3, zt - 5, 7, 2, 10);
        spikePad(j, cx - 3, zt + 4, 7, 2, 50);
        spikePad(j, cx - 6, zt - 2, 2, 5, 30);
        spikePad(j, cx + 4, zt - 2, 2, 5, 70);
        crushFruit(j, cx - 2, zt - 1, 5, 3, 40, FLOOR_H - 4);
        // piso 2: mini-jefe (portones)
        j.by = yf[2];
        rooms[2].gates.add(new int[]{cx + 8, yf[2] + 1, zt - 11, cx + 8, yf[2] + 4, zt - 9}); // arranque del tramo 2 (hacia el oeste)
        rooms[2].chest = new BlockPos(cx - 6, yf[2], zt);
        for (int sx : new int[]{-1, 1}) {
            set(j, cx - 5, yf[2], zt + sx * 3, b(Blocks.CAMPFIRE));
        }
        // piso 3: descanso con manantial de savia
        j.by = yf[3];
        for (int x = cx - 5; x <= cx + 5; x++) {
            for (int z = zt - 5; z <= zt + 5; z++) {
                double d = Math.hypot(x - cx, z - zt);
                if (d < 2.2) {
                    set(j, x, yf[3] - 1, z, b(Blocks.WATER));
                    set(j, x, yf[3] - 2, z, b(Blocks.CLAY));
                } else if (d < 3.5) {
                    set(j, x, yf[3] - 1, z, b(Blocks.MOSS_BLOCK));
                    set(j, x, yf[3], z, b(Blocks.MOSS_CARPET));
                } else if (d < 4.8) {
                    set(j, x, yf[3] - 1, z, b(Blocks.SHROOMLIGHT));
                }
            }
        }
        in.rest2 = new BlockPos(cx, yf[3], zt);
        j.by = yf[3];
        chest(j, cx + 7, zt, Direction.WEST, null);
        flush(j);

        // ---- la copa
        crown(j, cx, zt, yf, top);

        // jefe dormido
        in.arenaCenter = new BlockPos(cx, top, zt);
        in.arenaR = ARENA_R;
        in.floorY = top - 1;
        in.bossGate.add(new int[]{cx - 11, top - 1, zt + 8, cx - 9, top + 3, zt + 8});
        final BlockPos bossPos = new BlockPos(cx, top, zt + 6);
        final int fz = zt;
        j.late.add(() -> {
            ServerLevel lv = j.lv;
            lv.getChunk(bossPos);
            YggraEntity b = ModEntities.YGGRA.get().create(lv);
            if (b != null) {
                b.moveTo(bossPos.getX() + 0.5, bossPos.getY(), bossPos.getZ() + 0.5, 180, 0);
                b.setArena(new BlockPos(j.cx, top, fz), ARENA_R, top - 1, j.in.id);
                b.setDormant(true);
                b.setPersistenceRequired();
                lv.addFreshEntity(b);
            }
        });
        DungeonData.Room br = addRoom(j, DungeonData.T_BOSS, cx - ARENA_R, top, zt - ARENA_R, cx + ARENA_R, top + 50, zt + ARENA_R);
        br.sy = top;
        addRoom(j, DungeonData.T_BOSSCORR, cx - 12, yf[3], zt + 5, cx - 8, yf[3] + 17, zt + 12).sy = yf[3];
    }

    /** Tramo k: sube del piso k al k+1 (18 peldaños), alrededor del hueco. */
    private static void stairRun(Job j, int cx, int zt, int k, int y) {
        Direction dir;
        int sx, sz, ox, oz; // inicio y paso lateral
        switch (k) {
            case 0 -> {
                dir = Direction.EAST;
                sx = cx - 11;
                sz = zt + 9;
                ox = 0;
                oz = 1;
            }
            case 1 -> {
                dir = Direction.NORTH;
                sx = cx + 9;
                sz = zt + 8;
                ox = 1;
                oz = 0;
            }
            case 2 -> {
                dir = Direction.WEST;
                sx = cx + 8;
                sz = zt - 11;
                ox = 0;
                oz = 1;
            }
            default -> {
                dir = Direction.SOUTH;
                sx = cx - 11;
                sz = zt - 8;
                ox = 1;
                oz = 0;
            }
        }
        int dx = dir.getStepX(), dz = dir.getStepZ();
        int next = y + FLOOR_H;
        BlockState st = Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dir);
        for (int i = 0; i < 18; i++) {
            for (int w = 0; w < 3; w++) {
                int x = sx + dx * i + ox * w, z = sz + dz * i + oz * w;
                if (i >= 11 && i <= 17) {
                    // despeja todo el techo/suelo del piso superior sobre el peldaño (3 de altura libre)
                    for (int yy = Math.max(y + i + 1, next - 4); yy <= y + i + 4; yy++) {
                        if (yy <= next + 1) {
                            set(j, x, yy, z, AIR);
                        }
                    }
                }
            }
        }
        flush(j);
        for (int i = 0; i < 18; i++) {
            for (int w = 0; w < 3; w++) {
                int x = sx + dx * i + ox * w, z = sz + dz * i + oz * w;
                set(j, x, y + i, z, st);
                for (int yy = Math.max(y - 2, y + i - 3); yy < y + i; yy++) {
                    set(j, x, yy, z, b(Blocks.DARK_OAK_PLANKS));
                }
            }
        }
        for (int i = 1; i < 17; i += 4) {
            set(j, sx + dx * i + ox, y + i + 3, sz + dz * i + oz, b(Blocks.LANTERN).setValue(net.minecraft.world.level.block.LanternBlock.HANGING, false));
        }
    }

    /** La copa: plataforma de combate, muralla de hojas, pilares-raíz y ramas gigantes. */
    private static void crown(Job j, int cx, int zt, int[] yf, int top) {
        RandomSource r = j.r;
        int R = ARENA_R;
        for (int dx = -R - 3; dx <= R + 3; dx++) {
            for (int dz = -R - 3; dz <= R + 3; dz++) {
                double d = Math.hypot(dx, dz);
                int x = cx + dx, z = zt + dz;
                if (d <= R + 0.5) {
                    double ring = d % 9;
                    BlockState s = d < 4 ? b(Blocks.STRIPPED_DARK_OAK_WOOD) : (ring < 1.1 ? b(Blocks.MOSS_BLOCK) : r.nextInt(7) == 0 ? b(Blocks.PODZOL) : b(Blocks.GRASS_BLOCK));
                    set(j, x, top - 1, z, s);
                    set(j, x, top - 2, z, b(Blocks.BEDROCK));
                    if (d < R_IN) {
                        set(j, x, top - 3, z, b(Blocks.DARK_OAK_PLANKS));
                    } else {
                        set(j, x, top - 3, z, r.nextInt(3) == 0 ? randLeaf(r) : b(Blocks.DARK_OAK_WOOD));
                        if (r.nextInt(5) == 0) {
                            vine(j, x, top - 4, z, 3 + r.nextInt(8));
                        }
                    }
                }
                if (d > R + 0.5 && d <= R + 3.0) {
                    int h = 30 + r.nextInt(8);
                    for (int y = top - 3; y <= top + h; y++) {
                        int k = r.nextInt(10);
                        set(j, x, y, z, k < 5 ? leaf(Blocks.DARK_OAK_LEAVES) : k < 7 ? b(Blocks.DARK_OAK_WOOD) : k < 8 ? randLeaf(r) : b(Blocks.MOSS_BLOCK));
                    }
                    if (d <= R + 1.4 && r.nextInt(22) == 0) {
                        set(j, x, top + 6 + r.nextInt(10), z, b(Blocks.SHROOMLIGHT));
                    }
                }
            }
        }
        // flora de la copa
        for (int i = 0; i < 240; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 5 + r.nextDouble() * (R - 6);
            int x = cx + (int) Math.round(Math.cos(a) * d), z = zt + (int) Math.round(Math.sin(a) * d);
            int k = r.nextInt(8);
            set(j, x, top, z, k == 0 ? b(Blocks.AZALEA) : k == 1 ? b(Blocks.FLOWERING_AZALEA) : k == 2 ? b(Blocks.PINK_PETALS) : k == 3 ? b(Blocks.POPPY) : k == 4 ? b(Blocks.BLUE_ORCHID) : k == 5 ? b(Blocks.MOSS_CARPET) : k == 6 ? b(Blocks.FERN) : b(Blocks.LILY_OF_THE_VALLEY));
        }
        flush(j);
        // pilares-raíz destructibles
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + Math.PI / 8;
            int px = cx + (int) Math.round(Math.cos(a) * 31) - 1, pz = zt + (int) Math.round(Math.sin(a) * 31) - 1;
            for (int dx = 0; dx < 3; dx++) {
                for (int dz = 0; dz < 3; dz++) {
                    for (int y = 0; y < 18; y++) {
                        set(j, px + dx, top + y, pz + dz, y == 0 || y == 17 ? b(Blocks.STRIPPED_DARK_OAK_WOOD) : (dx == 1 && dz == 1 ? b(Blocks.SHROOMLIGHT) : b(Blocks.DARK_OAK_WOOD)));
                    }
                }
            }
            set(j, px + 1, top + 18, pz + 1, b(Blocks.CAMPFIRE));
        }
        // ramas gigantes que se arquean sobre la arena + follaje
        for (int i = 0; i < 7; i++) {
            double a = i * Math.PI * 2 / 7 + 0.3;
            double len = 30 + r.nextInt(12);
            for (double t = 0; t <= len; t += 0.5) {
                double rad = R + 2 - t;
                int x = cx + (int) Math.round(Math.cos(a) * rad), z = zt + (int) Math.round(Math.sin(a) * rad);
                int y = top + 14 + (int) Math.round(Math.sin(t / len * Math.PI) * 9);
                int th = t < len * 0.6 ? 1 : 0;
                for (int dx = 0; dx <= th; dx++) {
                    for (int dy = 0; dy <= th; dy++) {
                        set(j, x + dx, y + dy, z, b(Blocks.DARK_OAK_WOOD));
                    }
                }
                if (r.nextInt(5) == 0) {
                    leafBlob(j, x, y + 1, z, 2 + r.nextInt(2), r, null);
                }
                if (r.nextInt(6) == 0) {
                    vine(j, x, y - 1, z, 3 + r.nextInt(8));
                }
            }
        }
        // vuelve a abrir la boca de la escalera que sale a la copa
        for (int x = cx - 11; x <= cx - 9; x++) {
            for (int z = zt + 5; z <= zt + 8; z++) {
                for (int y = top - 1; y <= top + 3; y++) {
                    set(j, x, y, z, AIR);
                }
            }
        }
        stairRun(j, cx, zt, 3, yf[3]);
        // copa exterior vista desde el bosque
        for (int i = 0; i < 22; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = R + 2 + r.nextDouble() * 12;
            leafBlob(j, cx + (int) Math.round(Math.cos(a) * d), top + 2 + r.nextInt(24), zt + (int) Math.round(Math.sin(a) * d), 6 + r.nextInt(5), r, null);
        }
        for (int i = 0; i < 12; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = R + 6 + r.nextDouble() * 10;
            leafBlob(j, cx + (int) Math.round(Math.cos(a) * d), top - 6 - r.nextInt(8), zt + (int) Math.round(Math.sin(a) * d), 5 + r.nextInt(4), r, null);
        }
        flush(j);
    }

    // ============================================================ vegetación
    private static BlockState randPetal(RandomSource r) {
        Block[] bl = {Blocks.PINK_WOOL, Blocks.MAGENTA_WOOL, Blocks.PURPLE_WOOL, Blocks.ORANGE_WOOL, Blocks.YELLOW_WOOL, Blocks.WHITE_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.RED_WOOL};
        return bl[r.nextInt(bl.length)].defaultBlockState();
    }

    private static void sideHedges(Job j, int cx, int hw, int z0, int len, int h) {
        for (int t = 1; t <= 2; t++) {
            hedgeLine(j, cx - hw - t, z0, cx - hw - t, z0 + len, h);
            hedgeLine(j, cx + hw + t, z0, cx + hw + t, z0 + len, h);
        }
    }

    private static void hedgeLine(Job j, int x1, int z1, int x2, int z2, int h) {
        RandomSource r = j.r;
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                int hh = h + r.nextInt(4) - 1;
                for (int y = 0; y < hh; y++) {
                    int k = r.nextInt(12);
                    set(j, x, FY + y, z, k < 7 ? randLeaf(r) : k < 9 ? b(Blocks.DARK_OAK_WOOD) : k < 11 ? b(Blocks.MOSS_BLOCK) : b(Blocks.FLOWERING_AZALEA_LEAVES));
                }
            }
        }
    }

    private static void hedgeRow(Job j, int cx, int hw, int z, int h) {
        for (int dz = 0; dz < 2; dz++) {
            hedgeLine(j, cx - hw - 2, z + dz, cx + hw + 2, z + dz, h);
        }
    }

    private static void lineTrees(Job j, int cx, int hw, int z0, int len, int every, RandomSource r, int hmax) {
        for (int z = z0 + 3; z < z0 + len - 2; z += every) {
            for (int side : new int[]{-1, 1}) {
                int x = cx + side * (hw + 3 + r.nextInt(3));
                tree(j, x, z + r.nextInt(3), hmax - 4 + r.nextInt(10), 2 + r.nextInt(2), r);
            }
        }
    }

    /** Árbol retorcido y enorme: tronco que serpentea, raíces, ramas y follaje en bolas. */
    static void tree(Job j, int x, int z, int h, int rad, RandomSource r) {
        Set<Long> used = new HashSet<>();
        double px = x, pz = z;
        double ang = r.nextDouble() * Math.PI * 2;
        double lean = 0.12 + r.nextDouble() * 0.22;
        double dx = Math.cos(ang) * lean, dz = Math.sin(ang) * lean;
        List<double[]> pts = new ArrayList<>();
        BlockState wood = b(Blocks.DARK_OAK_WOOD);
        for (int y = 0; y < h; y++) {
            px += dx + (r.nextDouble() - 0.5) * 0.35;
            pz += dz + (r.nextDouble() - 0.5) * 0.35;
            if (r.nextInt(7) == 0) {
                double c = Math.cos(0.6), s = Math.sin(0.6);
                double ndx = dx * c - dz * s;
                dz = dx * s + dz * c;
                dx = ndx;
            }
            double rr = Math.max(0.7, rad * (1 - 0.65 * y / (double) h) + (y < 3 ? 0.8 : 0));
            for (int a = -rad - 1; a <= rad + 1; a++) {
                for (int c = -rad - 1; c <= rad + 1; c++) {
                    if (a * a + c * c <= rr * rr + 0.4) {
                        int xx = (int) Math.round(px) + a, zz = (int) Math.round(pz) + c;
                        used.add(BlockPos.asLong(xx, FY + y, zz));
                        set(j, xx, FY + y, zz, wood);
                    }
                }
            }
            if (y > h * 0.4 && y % 3 == 0) {
                pts.add(new double[]{px, y, pz});
            }
        }
        for (int i = 0; i < 5; i++) { // raíces
            double a = i * Math.PI * 2 / 5 + r.nextDouble();
            int rl = rad * 3 + r.nextInt(3);
            for (int t = 1; t <= rl; t++) {
                int rx = x + (int) Math.round(Math.cos(a) * (rad + t * 0.9)), rz = z + (int) Math.round(Math.sin(a) * (rad + t * 0.9));
                int ry = FY + Math.max(0, rad + 1 - t / 2) - 1;
                used.add(BlockPos.asLong(rx, ry, rz));
                set(j, rx, ry, rz, wood);
                if (t < rl / 2) {
                    set(j, rx, ry + 1, rz, wood);
                }
            }
        }
        for (double[] p : pts) {
            double a = r.nextDouble() * Math.PI * 2;
            int bl = 4 + r.nextInt(5);
            double bx = p[0], by2 = FY + p[1], bz = p[2];
            for (int t = 0; t < bl; t++) {
                bx += Math.cos(a) * 1.0;
                bz += Math.sin(a) * 1.0;
                by2 += 0.55;
                used.add(BlockPos.asLong((int) Math.round(bx), (int) Math.round(by2), (int) Math.round(bz)));
                set(j, (int) Math.round(bx), (int) Math.round(by2), (int) Math.round(bz), wood);
            }
            leafBlob(j, (int) Math.round(bx), (int) Math.round(by2), (int) Math.round(bz), 3 + r.nextInt(2), r, used);
        }
        leafBlob(j, (int) Math.round(px), FY + h, (int) Math.round(pz), 4 + rad, r, used);
    }

    static void leafBlob(Job j, int cx, int cy, int cz, int rad, RandomSource r, Set<Long> used) {
        BlockState lf = randLeaf(r);
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dy = -rad; dy <= rad; dy++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    double d = Math.sqrt(dx * dx + dy * dy * 1.5 + dz * dz);
                    if (d <= rad + 0.3 && r.nextInt(10) != 0) {
                        long key = BlockPos.asLong(cx + dx, cy + dy, cz + dz);
                        if (used != null && used.contains(key)) {
                            continue;
                        }
                        set(j, cx + dx, cy + dy, cz + dz, r.nextInt(6) == 0 ? randLeaf(r) : lf);
                        if (dy == -rad && r.nextInt(9) == 0) {
                            vine(j, cx + dx, cy + dy - 1, cz + dz, 2 + r.nextInt(5));
                        }
                    }
                }
            }
        }
    }

    /** Enredadera colgante con bayas luminosas. */
    static void vine(Job j, int x, int y, int z, int len) {
        for (int i = 0; i < len; i++) {
            boolean tip = i == len - 1;
            BlockState s = tip ? Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVines.BERRIES, true).setValue(net.minecraft.world.level.block.GrowingPlantHeadBlock.AGE, 25)
                    : Blocks.CAVE_VINES_PLANT.defaultBlockState().setValue(CaveVines.BERRIES, j.r.nextInt(3) == 0);
            set(j, x, y - i, z, s);
        }
    }

    private static void flora(Job j, int x1, int z1, int x2, int z2, double dens, int avoidHw, RandomSource r) {
        int cx = j.cx;
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z < z2; z++) {
                if (avoidHw > 0 && Math.abs(x - cx) <= avoidHw) {
                    continue;
                }
                if (r.nextDouble() >= dens) {
                    continue;
                }
                int k = r.nextInt(22);
                BlockState s;
                if (k < 6) {
                    s = b(Blocks.GRASS);
                } else if (k < 9) {
                    s = b(Blocks.FERN);
                } else if (k < 10) {
                    s = b(Blocks.POPPY);
                } else if (k < 11) {
                    s = b(Blocks.DANDELION);
                } else if (k < 12) {
                    s = b(Blocks.BLUE_ORCHID);
                } else if (k < 13) {
                    s = b(Blocks.ALLIUM);
                } else if (k < 14) {
                    s = b(Blocks.AZURE_BLUET);
                } else if (k < 15) {
                    s = b(Blocks.PINK_PETALS);
                } else if (k < 16) {
                    s = b(Blocks.LILY_OF_THE_VALLEY);
                } else if (k < 17) {
                    s = b(Blocks.RED_MUSHROOM);
                } else if (k < 18) {
                    s = b(Blocks.BROWN_MUSHROOM);
                } else if (k < 19) {
                    s = b(Blocks.AZALEA);
                } else if (k < 20) {
                    s = b(Blocks.FLOWERING_AZALEA);
                } else if (k < 21) {
                    s = b(Blocks.MOSS_CARPET);
                } else {
                    s = b(Blocks.SWEET_BERRY_BUSH).setValue(net.minecraft.world.level.block.SweetBerryBushBlock.AGE, 3);
                }
                set(j, x, FY, z, s);
            }
        }
    }

    static void giantFlower(Job j, int x, int z, int h, BlockState petal, RandomSource r) {
        double px = x, pz = z;
        double dx = (r.nextDouble() - 0.5) * 0.3, dz = (r.nextDouble() - 0.5) * 0.3;
        for (int y = 0; y < h; y++) {
            px += dx;
            pz += dz;
            int xx = (int) Math.round(px), zz = (int) Math.round(pz);
            set(j, xx, FY + y, zz, b(Blocks.MOSS_BLOCK));
            if (y % 3 == 1 && y < h - 2) {
                int side = (y / 3) % 2 == 0 ? 1 : -1;
                for (int l = 1; l <= 3; l++) {
                    set(j, xx + side * l, FY + y + (l > 1 ? 0 : 0), zz, leaf(Blocks.JUNGLE_LEAVES));
                    set(j, xx + side * l, FY + y + 1 - (l == 3 ? 1 : 0), zz + (l > 1 ? 1 : 0), leaf(Blocks.JUNGLE_LEAVES));
                }
            }
        }
        int cx = (int) Math.round(px), cz = (int) Math.round(pz), cy = FY + h;
        for (int a = -3; a <= 3; a++) {
            for (int c = -3; c <= 3; c++) {
                double d = Math.hypot(a, c);
                if (d <= 3.4) {
                    int yy = cy + (d > 2.2 ? 1 : 0) + (d > 3.0 ? 1 : 0);
                    set(j, cx + a, yy, cz + c, d < 1.2 ? b(Blocks.SHROOMLIGHT) : petal);
                }
            }
        }
        set(j, cx, cy + 1, cz, b(Blocks.HONEYCOMB_BLOCK));
    }

    /** Planta carnívora: tallo curvo y mandíbulas con dientes; decorativa pero muy amenazante. */
    static void flytrap(Job j, int x, int z, RandomSource r) {
        int h = 3 + r.nextInt(3);
        for (int y = 0; y < h; y++) {
            set(j, x, FY + y, z, b(Blocks.MOSS_BLOCK));
        }
        BlockState red = b(Blocks.NETHER_WART_BLOCK), green = b(Blocks.WARPED_WART_BLOCK);
        boolean ew = r.nextBoolean();
        for (int a = -2; a <= 2; a++) {
            for (int dy = 0; dy < 4; dy++) {
                double lift = dy * 0.6;
                int off = (int) Math.round(Math.sqrt(Math.max(0, 6.5 - (dy - 1.2) * (dy - 1.2) * 1.4)) );
                for (int side : new int[]{-1, 1}) {
                    int xx = ew ? x + a : x + side * Math.min(off, 2 + dy / 2);
                    int zz = ew ? z + side * Math.min(off, 2 + dy / 2) : z + a;
                    set(j, xx, FY + h + dy, zz, dy == 0 ? green : red);
                    if (dy == 3 && (a + 2) % 2 == 0) {
                        set(j, xx + (ew ? 0 : -side), FY + h + dy - 1, zz + (ew ? -side : 0), b(Blocks.POINTED_DRIPSTONE).setValue(net.minecraft.world.level.block.PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN));
                    }
                }
            }
        }
        set(j, x, FY + h, z, b(Blocks.SHROOMLIGHT));
    }

    static void giantFern(Job j, int x, int z, RandomSource r) {
        int h = 4 + r.nextInt(3);
        for (int y = 0; y < h; y++) {
            set(j, x, FY + y, z, b(Blocks.JUNGLE_WOOD));
        }
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            for (int t = 1; t <= 6; t++) {
                int xx = x + (int) Math.round(Math.cos(a) * t), zz = z + (int) Math.round(Math.sin(a) * t);
                int yy = FY + h + (t < 3 ? t / 2 : (5 - t) / 2 - (t > 4 ? 1 : 0));
                set(j, xx, yy, zz, leaf(Blocks.JUNGLE_LEAVES));
                if (t % 2 == 0) {
                    set(j, xx + (int) Math.round(-Math.sin(a)), yy, zz + (int) Math.round(Math.cos(a)), leaf(Blocks.JUNGLE_LEAVES));
                    set(j, xx - (int) Math.round(-Math.sin(a)), yy, zz - (int) Math.round(Math.cos(a)), leaf(Blocks.JUNGLE_LEAVES));
                }
            }
        }
    }

    static void bigMushroom(Job j, int x, int z, int h, int rad, BlockState cap) {
        for (int y = 0; y < h; y++) {
            set(j, x, FY + y, z, b(Blocks.MUSHROOM_STEM));
            if (y < 2) {
                set(j, x + 1, FY + y, z, b(Blocks.MUSHROOM_STEM));
                set(j, x, FY + y, z + 1, b(Blocks.MUSHROOM_STEM));
            }
        }
        for (int a = -rad; a <= rad; a++) {
            for (int c = -rad; c <= rad; c++) {
                double d = Math.hypot(a, c);
                if (d <= rad + 0.3) {
                    int yy = FY + h + (d > rad * 0.6 ? 0 : 1) - (d > rad - 0.8 ? 1 : 0);
                    set(j, x + a, yy, z + c, d < 1.0 && cap.is(Blocks.RED_MUSHROOM_BLOCK) ? b(Blocks.SHROOMLIGHT) : cap);
                }
            }
        }
    }

    static void crushFruit(Job j, int x, int z, int sx, int sz, int phase, int h) {
        for (int dx = 0; dx < sx; dx++) {
            for (int dz = 0; dz < sz; dz++) {
                set(j, x + dx, j.by - 1, z + dz, dx % 2 == dz % 2 ? b(Blocks.MOSS_BLOCK) : b(Blocks.ROOTED_DIRT));
                set(j, x + dx, j.by + h - 1, z + dz, (dx + dz) % 3 == 0 ? b(Blocks.SHROOMLIGHT) : b(Blocks.DARK_OAK_WOOD));
            }
        }
        for (int dx = 0; dx < sx; dx += Math.max(1, sx - 1)) {
            for (int dz = 0; dz < sz; dz += Math.max(1, sz - 1)) {
                set(j, x + dx, j.by + h, z + dz, b(Blocks.MANGROVE_ROOTS));
            }
        }
        DungeonData.Trap t = new DungeonData.Trap();
        t.type = DungeonData.TR_CRUSH;
        t.x = x;
        t.y = j.by;
        t.z = z;
        t.a = sx;
        t.b = sz;
        t.phase = phase;
        j.in.traps.add(t);
    }

    /** Rincón escondido tras un recodo del seto: cofre con botín mejor. */
    private static void secretNook(Job j, int x, int z, int side, RandomSource r) {
        // bolsillo de 3x3 con la entrada en zigzag, tallado después del seto
        j.late.add(() -> {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int y = 0; y < 4; y++) {
                        j.lv.setBlock(new BlockPos(x + dx, FY + y, z + dz), AIR, 2 | 16 | 32);
                    }
                    j.lv.setBlock(new BlockPos(x + dx, FY - 1, z + dz), b(Blocks.MOSS_BLOCK), 2 | 16 | 32);
                }
            }
            BlockPos cp = new BlockPos(x, FY, z);
            j.lv.setBlock(cp, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, side > 0 ? Direction.WEST : Direction.EAST), 3);
            DungeonManager.fillLoot(j.lv, cp, 0, 2, j.r);
            j.lv.setBlock(cp.above(2), b(Blocks.SHROOMLIGHT), 2 | 16 | 32);
            // pasaje hacia el camino principal
            for (int t = 3; t <= 14; t++) {
                int xx = x + side * t;
                for (int y = 0; y < 3; y++) {
                    j.lv.setBlock(new BlockPos(xx, FY + y, z), AIR, 2 | 16 | 32);
                }
                j.lv.setBlock(new BlockPos(xx, FY - 1, z), b(Blocks.PODZOL), 2 | 16 | 32);
            }
        });
    }
}
