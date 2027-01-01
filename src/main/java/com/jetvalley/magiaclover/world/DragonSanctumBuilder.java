package com.jetvalley.magiaclover.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

import static com.jetvalley.magiaclover.world.DungeonBuilder.*;

/** Santuario del Dragón: atrio, nave procesional y la gran arena circular del Dragón de la Marea Primera. */
final class DragonSanctumBuilder {
    private DragonSanctumBuilder() {
    }

    static void plan(Job j) {
        DungeonData.Instance in = j.in;
        int cx = j.cx;
        int z0 = in.origin.getZ();
        j.by = FY;
        final int by = FY;
        List<int[]> doors = new ArrayList<>();

        // 1. atrio
        int z = z0;
        int len = 30, hw = 11, h = 13;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_ENTRY, cx - hw, by, z + 1, cx + hw, by + h, z + len - 2);
        entryDecor(j, hw, z, len, h);
        in.spawn = new BlockPos(cx, by, z + 9);
        flush(j);
        int prevEnd = z + len - 1;
        z += len;

        // 2. nave procesional con columnas y linternas
        len = 44;
        hw = 6;
        h = 13;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_BOSSCORR, cx - hw, by, z + 1, cx + hw, by + h - 1, z + len - 2);
        for (int zz = z + 4; zz < z + len - 3; zz += 6) {
            pillar(j, cx - hw, zz, h - 1, 1);
            pillar(j, cx + hw, zz, h - 1, 1);
            light(j, cx - hw - 1, by + 7, zz);
            light(j, cx + hw + 1, by + 7, zz);
        }
        // canal de agua central con arcos
        for (int zz = z + 2; zz < z + len - 2; zz++) {
            set(j, cx - 1, by - 1, zz, Blocks.SEA_LANTERN.defaultBlockState());
            set(j, cx, by - 1, zz, Blocks.SEA_LANTERN.defaultBlockState());
            set(j, cx + 1, by - 1, zz, Blocks.SEA_LANTERN.defaultBlockState());
        }
        flush(j);
        doors.add(new int[]{prevEnd, z, 2, 5});
        int corrEnd = z + len - 1;
        in.bossGate.add(new int[]{cx - 5, by, z + len - 2, cx + 5, by + 9, z + len - 2});
        z += len;

        // 3. arena
        arena(j, cx, z, corrEnd);
        for (int[] d : doors) {
            final int[] dd = d;
            j.late.add(() -> CrowBuilder.carveDoorAt(j, dd[0], dd[1], dd[2], dd[3], by));
        }
        flush(j);
        for (Runnable rr : j.late) {
            j.q.add(rr);
        }
    }
}
