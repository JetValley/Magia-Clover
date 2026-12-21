package com.jetvalley.magiaclover.world;

import com.jetvalley.magiaclover.block.DungeonPortalBlock;
import com.jetvalley.magiaclover.entity.MorvathEntity;
import com.jetvalley.magiaclover.entity.YggraEntity;
import com.jetvalley.magiaclover.registry.ModBlocks;
import com.jetvalley.magiaclover.registry.ModEntities;
import com.jetvalley.magiaclover.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Construye una mazmorra completa (9 estancias en fila a lo largo de +Z) como una cola de pasos pequeños que el
 * gestor ejecuta con un presupuesto de tiempo por tick. Todo es por código: sin plantillas NBT.
 */
public final class DungeonBuilder {
    public static final int SLOT = 160;
    public static final int FY = 64; // primer bloque de aire sobre el suelo
    public static final int ARENA_R = 34;

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    public static final class Job {
        final ServerLevel lv;
        final DungeonData.Instance in;
        final Pal p;
        final Deque<Runnable> q = new ArrayDeque<>();
        final List<Object[]> sets = new ArrayList<>();
        final List<Runnable> late = new ArrayList<>();
        final RandomSource r;
        final int cx;
        public boolean done;

        Job(ServerLevel lv, DungeonData.Instance in) {
            this.lv = lv;
            this.in = in;
            this.p = Pal.of(in.theme);
            this.r = RandomSource.create(in.id * 7919L + 13);
            this.cx = in.origin.getX() + SLOT / 2;
        }
    }

    /** Paleta de bloques por tema. */
    static final class Pal {
        BlockState floor, floor2, wall, wall2, wall3, pillar, ceil, light, trim, gate, crumble, brazier, soft;
        int theme;

        static Pal of(int theme) {
            Pal p = new Pal();
            p.theme = theme;
            p.gate = Blocks.IRON_BARS.defaultBlockState();
            if (theme == 0) {
                p.floor = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
                p.floor2 = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
                p.wall = Blocks.STONE_BRICKS.defaultBlockState();
                p.wall2 = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
                p.wall3 = Blocks.MOSS_BLOCK.defaultBlockState();
                p.pillar = Blocks.DARK_OAK_LOG.defaultBlockState();
                p.ceil = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
                p.light = Blocks.SHROOMLIGHT.defaultBlockState();
                p.trim = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
                p.crumble = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
                p.brazier = Blocks.CAMPFIRE.defaultBlockState();
                p.soft = Blocks.MOSS_BLOCK.defaultBlockState();
            } else {
                p.floor = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                p.floor2 = Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                p.wall = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                p.wall2 = Blocks.BLACKSTONE.defaultBlockState();
                p.wall3 = Blocks.DEEPSLATE_TILES.defaultBlockState();
                p.pillar = Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
                p.ceil = Blocks.DEEPSLATE_TILES.defaultBlockState();
                p.light = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
                p.trim = Blocks.CRYING_OBSIDIAN.defaultBlockState();
                p.crumble = Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState();
                p.brazier = Blocks.SOUL_CAMPFIRE.defaultBlockState();
                p.soft = Blocks.BLACKSTONE.defaultBlockState();
            }
            return p;
        }

        BlockState mixWall(RandomSource r) {
            int k = r.nextInt(10);
            return k < 6 ? wall : k < 9 ? wall2 : wall3;
        }
    }

    // ------------------------------------------------------------ cola
    public static Job create(ServerLevel lv, DungeonData.Instance in) {
        Job j = new Job(lv, in);
        plan(j);
        return j;
    }

    /** Ejecuta pasos hasta agotar el presupuesto; devuelve true cuando terminó. */
    public static boolean step(Job j, long nanos) {
        long end = System.nanoTime() + nanos;
        while (!j.q.isEmpty() && System.nanoTime() < end) {
            j.q.poll().run();
        }
        if (j.q.isEmpty()) {
            j.done = true;
        }
        return j.done;
    }

    public static int remaining(Job j) {
        return j.q.size();
    }

    private static void flush(Job j) {
        if (j.sets.isEmpty()) {
            return;
        }
        final List<Object[]> batch = new ArrayList<>(j.sets);
        j.sets.clear();
        j.q.add(() -> {
            for (Object[] o : batch) {
                j.lv.setBlock((BlockPos) o[0], (BlockState) o[1], 2 | 16 | 32);
            }
        });
    }

    private static void set(Job j, int x, int y, int z, BlockState s) {
        j.sets.add(new Object[]{new BlockPos(x, y, z), s});
        if (j.sets.size() >= 1500) {
            flush(j);
        }
    }

    private static void box(Job j, int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        int ax = Math.min(x1, x2), bx = Math.max(x1, x2), ay = Math.min(y1, y2), by = Math.max(y1, y2), az = Math.min(z1, z2), bz = Math.max(z1, z2);
        for (int y = ay; y <= by; y++) {
            for (int x = ax; x <= bx; x++) {
                for (int z = az; z <= bz; z++) {
                    set(j, x, y, z, s);
                }
            }
        }
    }

    private static void boxWall(Job j, int x1, int y1, int z1, int x2, int y2, int z2) {
        int ax = Math.min(x1, x2), bx = Math.max(x1, x2), ay = Math.min(y1, y2), by = Math.max(y1, y2), az = Math.min(z1, z2), bz = Math.max(z1, z2);
        for (int y = ay; y <= by; y++) {
            for (int x = ax; x <= bx; x++) {
                for (int z = az; z <= bz; z++) {
                    set(j, x, y, z, j.p.mixWall(j.r));
                }
            }
        }
    }

    // ------------------------------------------------------------ estancias
    private static DungeonData.Room addRoom(Job j, int type, int x1, int y1, int z1, int x2, int y2, int z2) {
        DungeonData.Room r = new DungeonData.Room();
        r.type = type;
        r.x1 = x1;
        r.y1 = y1;
        r.z1 = z1;
        r.x2 = x2;
        r.y2 = y2;
        r.z2 = z2;
        j.in.rooms.add(r);
        return r;
    }

    /** Casco: suelo, techo y cuatro muros. */
    private static void shell(Job j, int hw, int z0, int len, int h) {
        int cx = j.cx;
        int xa = cx - hw - 1, xb = cx + hw + 1, zb = z0 + len - 1;
        for (int x = xa; x <= xb; x++) {
            for (int z = z0; z <= zb; z++) {
                set(j, x, FY - 1, z, (x + z) % 7 == 0 && j.r.nextInt(3) == 0 ? j.p.floor2 : j.p.floor);
                set(j, x, FY + h, z, j.p.ceil);
            }
        }
        boxWall(j, xa, FY, z0, xa, FY + h - 1, zb);
        boxWall(j, xb, FY, z0, xb, FY + h - 1, zb);
        boxWall(j, xa, FY, z0, xb, FY + h - 1, z0);
        boxWall(j, xa, FY, zb, xb, FY + h - 1, zb);
        flush(j);
    }

    private static void light(Job j, int x, int y, int z) {
        set(j, x, y, z, j.p.light);
    }

    private static void pillar(Job j, int x, int z, int h, int size) {
        for (int dx = 0; dx < size; dx++) {
            for (int dz = 0; dz < size; dz++) {
                for (int y = 0; y < h; y++) {
                    set(j, x + dx, FY + y, z + dz, j.p.pillar);
                }
            }
        }
    }

    private static void trap(Job j, int type, int x, int y, int z, int dx, int dz, int a, int b, int phase) {
        DungeonData.Trap t = new DungeonData.Trap();
        t.type = type;
        t.x = x;
        t.y = y;
        t.z = z;
        t.dx = dx;
        t.dz = dz;
        t.a = a;
        t.b = b;
        t.phase = phase;
        j.in.traps.add(t);
    }

    private static void sideLights(Job j, int hw, int z0, int len, int h, int every, int y) {
        for (int z = z0 + 3; z < z0 + len - 2; z += every) {
            light(j, j.cx - hw - 1, FY + y, z);
            light(j, j.cx + hw + 1, FY + y, z);
        }
    }

    private static void decorCeiling(Job j, int hw, int z0, int len, int h, int count) {
        for (int i = 0; i < count; i++) {
            int x = j.cx - hw + j.r.nextInt(2 * hw + 1);
            int z = z0 + 1 + j.r.nextInt(len - 2);
            int y = FY + h - 1;
            if (j.p.theme == 0) {
                if (j.r.nextBoolean()) {
                    set(j, x, y, z, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
                    if (j.r.nextBoolean()) {
                        set(j, x, y - 1, z, Blocks.HANGING_ROOTS.defaultBlockState());
                    }
                } else {
                    set(j, x, y, z, Blocks.HANGING_ROOTS.defaultBlockState());
                    set(j, x, y - 1, z, Blocks.HANGING_ROOTS.defaultBlockState());
                }
            } else {
                set(j, x, y, z, Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.DOWN));
            }
        }
    }

    private static void floorPatch(Job j, int hw, int z0, int len, int count) {
        for (int i = 0; i < count; i++) {
            int x = j.cx - hw + j.r.nextInt(2 * hw + 1);
            int z = z0 + 1 + j.r.nextInt(len - 2);
            if (j.p.theme == 0) {
                set(j, x, FY - 1, z, j.r.nextBoolean() ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.PODZOL.defaultBlockState());
                if (j.r.nextInt(3) == 0) {
                    set(j, x, FY, z, Blocks.MOSS_CARPET.defaultBlockState());
                }
            } else {
                set(j, x, FY - 1, z, j.r.nextBoolean() ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.GILDED_BLACKSTONE.defaultBlockState());
                if (j.r.nextInt(4) == 0) {
                    set(j, x, FY, z, Blocks.BONE_BLOCK.defaultBlockState());
                }
            }
        }
    }

    private static void chest(Job j, int x, int z, Direction face, DungeonData.Room room) {
        j.sets.add(new Object[]{new BlockPos(x, FY, z), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, face)});
        flush(j);
        final BlockPos cp = new BlockPos(x, FY, z);
        final int tier = room == null ? 1 : room.type == DungeonData.T_MINI ? 2 : 1;
        j.q.add(() -> DungeonManager.fillLoot(j.lv, cp, j.p.theme, tier, j.r));
        if (room != null && room.chest == null) {
            room.chest = cp;
        }
    }

    // ------------------------------------------------------------ plan completo
    private static void plan(Job j) {
        DungeonData.Instance in = j.in;
        int cx = j.cx;
        int z = in.origin.getZ();
        Pal p = j.p;
        List<int[]> doors = new ArrayList<>(); // {zRow1, zRow2, halfWidth, height}

        // 1. ENTRADA
        int hw = 10, len = 23, h = 12;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_ENTRY, cx - hw, FY, z + 1, cx + hw, FY + h - 1, z + len - 2);
        entryDecor(j, hw, z, len, h);
        in.spawn = new BlockPos(cx, FY, z + 9);
        int prevEnd = z + len - 1;
        int zc = z + len;

        // 2. PASILLO A: dardos y pinchos
        int[] segs = new int[]{0};
        z = zc;
        len = 30;
        h = 6;
        hw = 2;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_CORR, cx - hw, FY, z + 1, cx + hw, FY + h - 1, z + len - 2);
        sideLights(j, hw, z, len, h, 6, 4);
        for (int i = 0; i < 4; i++) {
            int tz = z + 4 + i * 6;
            int side = i % 2 == 0 ? 1 : -1;
            dispenser(j, cx + side * (hw + 1), FY + 1, tz, -side, 0, i * 17);
        }
        for (int i = 0; i < 3; i++) {
            spikePad(j, cx - 2, z + 7 + i * 7, 5, 2, i * 30);
        }
        flush(j);
        doors.add(new int[]{prevEnd, z, 2, 5});
        prevEnd = z + len - 1;
        zc = z + len;

        // 3. SALA DE COMBATE (oleadas)
        z = zc;
        hw = 15;
        len = 35;
        h = 14;
        shell(j, hw, z, len, h);
        DungeonData.Room combat = addRoom(j, DungeonData.T_COMBAT, cx - hw, FY, z + 1, cx + hw, FY + h - 1, z + len - 2);
        combatDecor(j, hw, z, len, h, combat);
        doors.add(new int[]{prevEnd, z, 2, 5});
        gate(j, combat, cx, z, 2, 4);
        gate(j, combat, cx, z + len - 1, 2, 4);
        prevEnd = z + len - 1;
        zc = z + len;

        // 4. PASILLO B: llamas y dardos
        z = zc;
        len = 32;
        h = 6;
        hw = 2;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_CORR, cx - hw, FY, z + 1, cx + hw, FY + h - 1, z + len - 2);
        sideLights(j, hw, z, len, h, 8, 4);
        for (int i = 0; i < 4; i++) {
            int tz = z + 5 + i * 7;
            int side = i % 2 == 0 ? 1 : -1;
            flameVent(j, cx + side * (hw + 1), FY, tz, -side, 0, i * 23);
            if (i % 2 == 1) {
                dispenser(j, cx - side * (hw + 1), FY + 1, tz + 3, side, 0, i * 11);
            }
        }
        flush(j);
        doors.add(new int[]{prevEnd, z, 2, 5});
        prevEnd = z + len - 1;
        zc = z + len;

        // 5. FOSO DE ÁCIDO
        z = zc;
        hw = 13;
        len = 47;
        h = 16;
        pitRoom(j, hw, z, len, h);
        doors.add(new int[]{prevEnd, z, 2, 5});
        prevEnd = z + len - 1;
        zc = z + len;

        // 6. PASILLO C: aplastadores y pinchos
        z = zc;
        len = 30;
        h = 7;
        hw = 2;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_CORR, cx - hw, FY, z + 1, cx + hw, FY + h - 1, z + len - 2);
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
        zc = z + len;

        // 7. MINIJEFE
        z = zc;
        hw = 17;
        len = 43;
        h = 18;
        shell(j, hw, z, len, h);
        DungeonData.Room mini = addRoom(j, DungeonData.T_MINI, cx - hw, FY, z + 1, cx + hw, FY + h - 1, z + len - 2);
        miniDecor(j, hw, z, len, h, mini);
        doors.add(new int[]{prevEnd, z, 2, 5});
        gate(j, mini, cx, z, 2, 4);
        gate(j, mini, cx, z + len - 1, 2, 4);
        prevEnd = z + len - 1;
        zc = z + len;

        // 8. GALERÍA (trampas + enemigos)
        z = zc;
        hw = 3;
        len = 54;
        h = 8;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_GAUNT, cx - hw, FY, z + 1, cx + hw, FY + h - 1, z + len - 2);
        sideLights(j, hw, z, len, h, 5, 5);
        decorCeiling(j, hw, z, len, h, 12);
        for (int i = 0; i < 8; i++) {
            int tz = z + 4 + i * 6;
            switch (i % 4) {
                case 0 -> dispenser(j, cx + (hw + 1), FY + 1, tz, -1, 0, i * 9);
                case 1 -> spikePad(j, cx - 3, tz, 7, 2, i * 25);
                case 2 -> flameVent(j, cx - (hw + 1), FY, tz, 1, 0, i * 13);
                default -> crushPad(j, cx - 3, tz, 7, 3, i * 19, h);
            }
        }
        flush(j);
        doors.add(new int[]{prevEnd, z, 2, 5});
        prevEnd = z + len - 1;
        zc = z + len;

        // 9. ANTESALA DE DESCANSO
        z = zc;
        hw = 9;
        len = 23;
        h = 10;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_ANTE, cx - hw, FY, z + 1, cx + hw, FY + h - 1, z + len - 2);
        anteDecor(j, hw, z, len, h);
        doors.add(new int[]{prevEnd, z, 2, 5});
        prevEnd = z + len - 1;
        zc = z + len;

        // 10. PASILLO AL JEFE
        z = zc;
        hw = 4;
        len = 26;
        h = 10;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_BOSSCORR, cx - hw, FY, z + 1, cx + hw, FY + h - 1, z + len - 2);
        for (int zz = z + 4; zz < z + len - 3; zz += 6) {
            pillar(j, cx - hw, zz, h - 1, 1);
            pillar(j, cx + hw, zz, h - 1, 1);
            light(j, cx - hw - 1, FY + 6, zz);
            light(j, cx + hw + 1, FY + 6, zz);
        }
        decorCeiling(j, hw, z, len, h, 12);
        flush(j);
        doors.add(new int[]{prevEnd, z, 2, 5});
        int bossCorrEnd = z + len - 1;
        // la puerta del jefe: se cierra al despertar
        in.bossGate.add(new int[]{cx - 4, FY, z + len - 2, cx + 4, FY + 9, z + len - 2});
        zc = z + len;

        // 11. ARENA
        arena(j, cx, zc, bossCorrEnd);

        // abrir todos los umbrales al final
        for (int[] d : doors) {
            final int[] dd = d;
            j.late.add(() -> carveDoor(j, dd[0], dd[1], dd[2], dd[3]));
        }
        flush(j);
        for (Runnable r : j.late) {
            j.q.add(r);
        }
        j.q.add(() -> {
            // bloquea la huella de las salas con un marcador de "construida" (solo el registro)
        });
    }

    private static void carveDoor(Job j, int zA, int zB, int hw, int height) {
        int cx = j.cx;
        for (int zz = Math.min(zA, zB); zz <= Math.max(zA, zB); zz++) {
            for (int x = cx - hw; x <= cx + hw; x++) {
                for (int y = FY; y < FY + height; y++) {
                    j.lv.setBlock(new BlockPos(x, y, zz), AIR, 2 | 16 | 32);
                }
            }
        }
    }

    private static void gate(Job j, DungeonData.Room r, int cx, int zRow, int hw, int height) {
        r.gates.add(new int[]{cx - hw, FY, zRow, cx + hw, FY + height - 1, zRow});
    }

    // ------------------------------------------------------------ trampas
    private static void dispenser(Job j, int x, int y, int z, int dx, int dz, int phase) {
        Direction face = dx > 0 ? Direction.EAST : dx < 0 ? Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        set(j, x, y, z, Blocks.DISPENSER.defaultBlockState().setValue(DirectionalBlock.FACING, face));
        trap(j, DungeonData.TR_DART, x, y, z, dx, dz, 0, 0, phase);
    }

    private static void flameVent(Job j, int x, int y, int z, int dx, int dz, int phase) {
        Direction face = dx > 0 ? Direction.EAST : dx < 0 ? Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        set(j, x, y, z, Blocks.BLAST_FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.BlastFurnaceBlock.FACING, face));
        set(j, x, y + 1, z, j.p.floor2);
        trap(j, DungeonData.TR_FLAME, x, y, z, dx, dz, 0, 0, phase);
    }

    private static void spikePad(Job j, int x, int z, int sx, int sz, int phase) {
        for (int dx = 0; dx < sx; dx++) {
            for (int dz = 0; dz < sz; dz++) {
                set(j, x + dx, FY - 1, z + dz, dx % 2 == dz % 2 ? j.p.floor2 : Blocks.COBBLESTONE.defaultBlockState());
            }
        }
        trap(j, DungeonData.TR_SPIKES, x, FY, z, 0, 0, sx, sz, phase);
    }

    private static void crushPad(Job j, int x, int z, int sx, int sz, int phase, int h) {
        for (int dx = 0; dx < sx; dx++) {
            for (int dz = 0; dz < sz; dz++) {
                set(j, x + dx, FY - 1, z + dz, dx % 2 == dz % 2 ? Blocks.DEEPSLATE_TILES.defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                set(j, x + dx, FY + h - 1, z + dz, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
            }
        }
        trap(j, DungeonData.TR_CRUSH, x, FY, z, 0, 0, sx, sz, phase);
    }

    // ------------------------------------------------------------ decorados
    private static void entryDecor(Job j, int hw, int z0, int len, int h) {
        int cx = j.cx;
        Pal p = j.p;
        // anillo rúnico en el suelo
        for (int dx = -hw; dx <= hw; dx++) {
            for (int dz = 1; dz < len - 1; dz++) {
                double d = Math.hypot(dx, dz - len / 2.0);
                if (d >= 6 && d < 7.2) {
                    set(j, cx + dx, FY - 1, z0 + dz, p.floor2);
                } else if (d < 2.5) {
                    set(j, cx + dx, FY - 1, z0 + dz, p.trim);
                }
            }
        }
        // marco del portal de regreso (pared del fondo)
        int pz = z0 + 1;
        for (int y = 0; y <= 6; y++) {
            set(j, cx - 3, FY + y, pz, p.pillar);
            set(j, cx - 2, FY + y, pz, p.pillar);
            set(j, cx + 2, FY + y, pz, p.pillar);
            set(j, cx + 3, FY + y, pz, p.pillar);
        }
        for (int x = -3; x <= 3; x++) {
            set(j, cx + x, FY + 6, pz, p.trim);
            set(j, cx + x, FY + 7, pz, p.trim);
        }
        for (int x = -1; x <= 1; x++) {
            for (int y = 0; y <= 4; y++) {
                set(j, cx + x, FY + y, pz, ModBlocks.DUNGEON_PORTAL.get().defaultBlockState().setValue(DungeonPortalBlock.THEME, p.theme));
            }
        }
        light(j, cx - 3, FY + 7, pz + 1);
        light(j, cx + 3, FY + 7, pz + 1);
        for (int zz : new int[]{z0 + 1, z0 + len - 2}) {
            pillar(j, cx - hw, zz, h - 1, 1);
            pillar(j, cx + hw, zz, h - 1, 1);
        }
        sideLights(j, hw, z0, len, h, 6, 6);
        decorCeiling(j, hw, z0, len, h, 26);
        floorPatch(j, hw, z0, len, 30);
        flush(j);
    }

    private static void combatDecor(Job j, int hw, int z0, int len, int h, DungeonData.Room room) {
        int cx = j.cx;
        int zc = z0 + len / 2;
        Pal p = j.p;
        for (int dx = -hw; dx <= hw; dx++) {
            for (int dz = -len / 2 + 1; dz < len / 2; dz++) {
                double d = Math.hypot(dx, dz);
                if ((d >= 11 && d < 12) || (d >= 5 && d < 6)) {
                    set(j, cx + dx, FY - 1, zc + dz, p.floor2);
                } else if (d < 2) {
                    set(j, cx + dx, FY - 1, zc + dz, p.trim);
                }
            }
        }
        for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
                pillar(j, cx + sx * 8 - (sx > 0 ? 0 : 1), zc + sz * 8 - (sz > 0 ? 0 : 1), h, 2);
                set(j, cx + sx * (hw - 1), FY, zc + sz * (len / 2 - 3), p.brazier);
            }
        }
        sideLights(j, hw, z0, len, h, 5, 7);
        decorCeiling(j, hw, z0, len, h, 40);
        floorPatch(j, hw, z0, len, 40);
        chest(j, cx - hw, z0 + 3, Direction.EAST, null);
        flush(j);
    }

    private static void miniDecor(Job j, int hw, int z0, int len, int h, DungeonData.Room room) {
        int cx = j.cx;
        int zc = z0 + len / 2;
        Pal p = j.p;
        for (int dx = -hw; dx <= hw; dx++) {
            for (int dz = -len / 2 + 1; dz < len / 2; dz++) {
                double d = Math.hypot(dx, dz);
                if (d < 7) {
                    set(j, cx + dx, FY - 1, zc + dz, d < 5.5 ? p.floor2 : p.trim);
                } else if (d >= 12 && d < 13) {
                    set(j, cx + dx, FY - 1, zc + dz, p.floor2);
                }
            }
        }
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + Math.PI / 8;
            int px = cx + (int) Math.round(Math.cos(a) * 12);
            int pz = zc + (int) Math.round(Math.sin(a) * 12);
            pillar(j, px, pz, h - 1, 2);
            set(j, px, FY + h - 2, pz, p.light);
        }
        sideLights(j, hw, z0, len, h, 6, 8);
        decorCeiling(j, hw, z0, len, h, 50);
        floorPatch(j, hw, z0, len, 50);
        // sitio del cofre de recompensa (aparece al vencer al minijefe)
        room.chest = new BlockPos(cx, FY, z0 + len - 4);
        for (int sx : new int[]{-1, 1}) {
            set(j, cx + sx * 3, FY, z0 + len - 3, p.brazier);
        }
        flush(j);
    }

    private static void anteDecor(Job j, int hw, int z0, int len, int h) {
        int cx = j.cx;
        int zc = z0 + len / 2;
        Pal p = j.p;
        for (int dx = -hw; dx <= hw; dx++) {
            for (int dz = -len / 2 + 1; dz < len / 2; dz++) {
                double d = Math.hypot(dx, dz);
                if (d < 4.5) {
                    set(j, cx + dx, FY - 1, zc + dz, d < 2 ? p.light : (d < 3.4 ? p.trim : p.floor2));
                }
            }
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            int px = cx + (int) Math.round(Math.cos(a) * 6);
            int pz = zc + (int) Math.round(Math.sin(a) * 6);
            pillar(j, px, pz, 5, 1);
            set(j, px, FY + 5, pz, p.theme == 0 ? Blocks.LANTERN.defaultBlockState() : Blocks.SOUL_LANTERN.defaultBlockState());
        }
        sideLights(j, hw, z0, len, h, 6, 5);
        decorCeiling(j, hw, z0, len, h, 20);
        floorPatch(j, hw, z0, len, 18);
        j.in.rest = new BlockPos(cx, FY, zc);
        chest(j, cx - hw, zc, Direction.EAST, null);
        flush(j);
    }

    private static void pitRoom(Job j, int hw, int z0, int len, int h) {
        int cx = j.cx;
        Pal p = j.p;
        int zb = z0 + len - 1;
        // casco (sin suelo en el foso)
        for (int x = cx - hw - 1; x <= cx + hw + 1; x++) {
            for (int z = z0; z <= zb; z++) {
                set(j, x, FY + h, z, p.ceil);
            }
        }
        int ledgeA = z0 + 7, ledgeB = zb - 7; // el foso va entre estas filas
        int pitBottom = FY - 9;
        for (int x = cx - hw - 1; x <= cx + hw + 1; x++) {
            for (int z = z0; z <= zb; z++) {
                boolean pit = z > ledgeA && z < ledgeB && x >= cx - hw && x <= cx + hw;
                if (pit) {
                    set(j, x, pitBottom, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    for (int y = pitBottom + 1; y <= FY - 5; y++) {
                        set(j, x, y, z, ModFluids.ACID_BLOCK.get().defaultBlockState());
                    }
                } else {
                    set(j, x, FY - 1, z, (x + z) % 5 == 0 ? p.floor2 : p.floor);
                }
            }
        }
        boxWall(j, cx - hw - 1, pitBottom, z0, cx - hw - 1, FY + h - 1, zb);
        boxWall(j, cx + hw + 1, pitBottom, z0, cx + hw + 1, FY + h - 1, zb);
        boxWall(j, cx - hw - 1, FY, z0, cx + hw + 1, FY + h - 1, z0);
        boxWall(j, cx - hw - 1, FY, zb, cx + hw + 1, FY + h - 1, zb);
        // pared del foso (visible bajo el borde)
        boxWall(j, cx - hw, pitBottom, ledgeA, cx + hw, FY - 2, ledgeA);
        boxWall(j, cx - hw, pitBottom, ledgeB, cx + hw, FY - 2, ledgeB);
        // escalera para salir del ácido (pared oeste, sube hacia la repisa de entrada)
        for (int i = 0; i < 8; i++) {
            int y = pitBottom + 1 + i;
            int z = ledgeA + 8 - i;
            for (int yy = pitBottom + 1; yy < y; yy++) {
                set(j, cx - hw, yy, z, p.wall);
            }
            set(j, cx - hw, y, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.NORTH));
        }
        // plataformas: ruta en zigzag de bloques que se rompen y dos islas fijas
        int zStart = ledgeA + 3;
        int zEnd = ledgeB - 3;
        int n = 0;
        for (int z = zStart; z <= zEnd; z += 5) {
            int off = ((n % 3) - 1) * 3;
            boolean safe = n == 2 || n == 5;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int x = cx + off + dx, zz = z + dz;
                    set(j, x, FY - 1, zz, safe ? p.floor : p.crumble);
                    for (int yy = FY - 4; yy < FY - 1; yy++) {
                        if (safe) {
                            set(j, x, yy, zz, p.wall);
                        }
                    }
                    if (!safe) {
                        trap(j, DungeonData.TR_CRUMBLE, x, FY - 1, zz, 0, 0, 0, 0, 0);
                        j.in.traps.get(j.in.traps.size() - 1).block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(p.crumble.getBlock()).toString();
                    }
                }
            }
            n++;
        }
        // repisas laterales con tiradores
        for (int side : new int[]{-1, 1}) {
            for (int z = ledgeA + 6; z < ledgeB - 4; z += 12) {
                for (int dz = 0; dz < 3; dz++) {
                    set(j, cx + side * hw, FY - 1, z + dz, p.wall);
                    set(j, cx + side * (hw - 1), FY - 1, z + dz, p.wall);
                }
            }
        }
        for (int zz = z0 + 3; zz < zb; zz += 7) {
            light(j, cx - hw - 1, FY + 8, zz);
            light(j, cx + hw + 1, FY + 8, zz);
        }
        decorCeiling(j, hw, z0, len, h, 30);
        // cofre al fondo
        flush(j);
        DungeonData.Room room = addRoom(j, DungeonData.T_PIT, cx - hw, FY - 9, z0 + 1, cx + hw, FY + h - 1, zb - 1);
        chest(j, cx + hw - 1, zb - 2, Direction.WEST, room);
    }

    private static void arena(Job j, int cx, int zStart, int corrEnd) {
        Pal p = j.p;
        int R = ARENA_R;
        int zc = zStart + R + 1;
        int floorTop = FY - 1;
        DungeonData.Instance in = j.in;
        in.arenaCenter = new BlockPos(cx, FY, zc);
        in.arenaR = R;
        in.floorY = floorTop;
        for (int dx = -R - 2; dx <= R + 2; dx++) {
            for (int dz = -R - 2; dz <= R + 2; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= R + 0.5) {
                    double ring = d % 9;
                    BlockState top = d < 4 ? p.trim : (ring < 1.1 ? p.floor2 : (j.r.nextInt(9) == 0 ? p.floor2 : p.floor));
                    set(j, cx + dx, floorTop, zc + dz, top);
                    set(j, cx + dx, floorTop - 1, zc + dz, p.wall);
                    set(j, cx + dx, floorTop - 2, zc + dz, Blocks.DEEPSLATE.defaultBlockState());
                    set(j, cx + dx, floorTop - 3, zc + dz, Blocks.BEDROCK.defaultBlockState());
                }
                if (d > R + 0.5 && d <= R + 2.0) {
                    int ch = (int) (26 + 14 * (1 - Math.pow((R + 0.5) / (double) R, 2)));
                    for (int y = floorTop - 3; y <= FY + 28; y++) {
                        set(j, cx + dx, y, zc + dz, j.p.mixWall(j.r));
                    }
                    // luces en el muro
                    if (d <= R + 1.2 && (Math.round(Math.toDegrees(Math.atan2(dz, dx)) / 12.0) * 12) % 24 == 0) {
                        for (int y : new int[]{FY + 5, FY + 13, FY + 21}) {
                            set(j, cx + dx, y, zc + dz, p.light);
                        }
                    }
                }
                if (d <= R + 2.0) {
                    double k = Math.min(1.0, d / R);
                    int ch = (int) (26 + 14 * (1 - k * k));
                    set(j, cx + dx, FY + ch, zc + dz, p.ceil);
                    for (int y = FY + ch + 1; y <= FY + 41 && d > R; y++) {
                        set(j, cx + dx, y, zc + dz, p.wall);
                    }
                    if (d <= R && d > 6 && (dx + dz) % 9 == 0 && j.r.nextInt(2) == 0) {
                        set(j, cx + dx, FY + ch, zc + dz, p.light);
                    }
                    if (d <= R && j.r.nextInt(90) == 0) {
                        if (p.theme == 0) {
                            set(j, cx + dx, FY + ch - 1, zc + dz, Blocks.HANGING_ROOTS.defaultBlockState());
                            set(j, cx + dx, FY + ch - 2, zc + dz, Blocks.HANGING_ROOTS.defaultBlockState());
                        } else {
                            set(j, cx + dx, FY + ch - 1, zc + dz, Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.DOWN));
                        }
                    }
                }
            }
        }
        flush(j);
        // columnas destructibles en anillo
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + Math.PI / 8;
            int px = cx + (int) Math.round(Math.cos(a) * 23) - 1;
            int pz = zc + (int) Math.round(Math.sin(a) * 23) - 1;
            for (int dx = 0; dx < 3; dx++) {
                for (int dz = 0; dz < 3; dz++) {
                    for (int y = 0; y < 18; y++) {
                        set(j, px + dx, FY + y, pz + dz, y == 0 || y == 17 ? p.trim : (dx == 1 && dz == 1 ? p.light : p.pillar));
                    }
                }
            }
            set(j, px + 1, FY + 18, pz + 1, p.brazier);
        }
        // hogueras y vegetación/hueso
        for (int i = 0; i < 60; i++) {
            double a = j.r.nextDouble() * Math.PI * 2;
            double d = 6 + j.r.nextDouble() * (R - 8);
            int x = cx + (int) Math.round(Math.cos(a) * d), z = zc + (int) Math.round(Math.sin(a) * d);
            if (p.theme == 0) {
                set(j, x, FY, z, j.r.nextInt(3) == 0 ? Blocks.MANGROVE_ROOTS.defaultBlockState() : Blocks.MOSS_CARPET.defaultBlockState());
            } else {
                set(j, x, FY, z, j.r.nextInt(3) == 0 ? Blocks.BONE_BLOCK.defaultBlockState() : Blocks.BLACK_CARPET.defaultBlockState());
            }
        }
        flush(j);
        // entrada: abre el muro del arco sur
        final int zRow = zStart - 1;
        j.late.add(() -> {
            for (int zz = corrEnd; zz <= zc - R + 1; zz++) {
                for (int x = cx - 4; x <= cx + 4; x++) {
                    for (int y = FY; y < FY + 9; y++) {
                        j.lv.setBlock(new BlockPos(x, y, zz), AIR, 2 | 16 | 32);
                    }
                }
            }
        });
        // jefe dormido
        final BlockPos bossPos = new BlockPos(cx, FY, zc + 6);
        j.late.add(() -> spawnBoss(j, bossPos, zc));
        DungeonData.Room r = addRoom(j, DungeonData.T_BOSS, cx - R, FY, zc - R, cx + R, FY + 40, zc + R);
    }

    private static void spawnBoss(Job j, BlockPos pos, int zc) {
        ServerLevel lv = j.lv;
        lv.getChunk(pos);
        if (j.p.theme == 0) {
            YggraEntity b = ModEntities.YGGRA.get().create(lv);
            if (b != null) {
                b.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180, 0);
                b.setArena(new BlockPos(j.cx, FY, zc), ARENA_R, FY - 1, j.in.id);
                b.setDormant(true);
                b.setPersistenceRequired();
                lv.addFreshEntity(b);
            }
        } else {
            MorvathEntity b = ModEntities.MORVATH.get().create(lv);
            if (b != null) {
                b.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180, 0);
                b.setArena(new BlockPos(j.cx, FY, zc), ARENA_R, FY - 1, j.in.id);
                b.setDormant(true);
                b.setPersistenceRequired();
                lv.addFreshEntity(b);
            }
        }
    }
}
