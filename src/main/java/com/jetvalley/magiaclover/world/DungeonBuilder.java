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
    public static final int ARENA_R = 46;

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
        int by = FY;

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
            if (theme == 2) {
                p.floor = Blocks.QUARTZ_BRICKS.defaultBlockState();
                p.floor2 = Blocks.WAXED_OXIDIZED_COPPER.defaultBlockState();
                p.wall = Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState();
                p.wall2 = Blocks.WAXED_WEATHERED_CUT_COPPER.defaultBlockState();
                p.wall3 = Blocks.SMOOTH_QUARTZ.defaultBlockState();
                p.pillar = Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
                p.ceil = Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState();
                p.light = Blocks.SEA_LANTERN.defaultBlockState();
                p.trim = Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState();
                p.crumble = Blocks.CYAN_TERRACOTTA.defaultBlockState();
                p.brazier = Blocks.SEA_LANTERN.defaultBlockState();
                p.soft = Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState();
            } else if (theme >= 5) {
                p.floor = Blocks.PRISMARINE_BRICKS.defaultBlockState();
                p.floor2 = Blocks.DARK_PRISMARINE.defaultBlockState();
                p.wall = Blocks.PRISMARINE_BRICKS.defaultBlockState();
                p.wall2 = Blocks.PRISMARINE.defaultBlockState();
                p.wall3 = Blocks.DARK_PRISMARINE.defaultBlockState();
                p.pillar = Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
                p.ceil = Blocks.DARK_PRISMARINE.defaultBlockState();
                p.light = Blocks.SEA_LANTERN.defaultBlockState();
                p.trim = Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState();
                p.crumble = Blocks.LIGHT_BLUE_TERRACOTTA.defaultBlockState();
                p.brazier = Blocks.SEA_LANTERN.defaultBlockState();
                p.soft = Blocks.PRISMARINE.defaultBlockState();
            } else if (theme == 0) {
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

    static void flush(Job j) {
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

    static void set(Job j, int x, int y, int z, BlockState s) {
        j.sets.add(new Object[]{new BlockPos(x, y, z), s});
        if (j.sets.size() >= 1500) {
            flush(j);
        }
    }

    static void box(Job j, int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        int ax = Math.min(x1, x2), bx = Math.max(x1, x2), ay = Math.min(y1, y2), by = Math.max(y1, y2), az = Math.min(z1, z2), bz = Math.max(z1, z2);
        for (int y = ay; y <= by; y++) {
            for (int x = ax; x <= bx; x++) {
                for (int z = az; z <= bz; z++) {
                    set(j, x, y, z, s);
                }
            }
        }
    }

    static void boxWall(Job j, int x1, int y1, int z1, int x2, int y2, int z2) {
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
    static DungeonData.Room addRoom(Job j, int type, int x1, int y1, int z1, int x2, int y2, int z2) {
        DungeonData.Room r = new DungeonData.Room();
        r.type = type;
        r.x1 = x1;
        r.y1 = y1;
        r.sy = j.by;
        r.z1 = z1;
        r.x2 = x2;
        r.y2 = y2;
        r.z2 = z2;
        j.in.rooms.add(r);
        return r;
    }

    /** Casco: suelo, techo y cuatro muros. En el tema gótico el techo es una bóveda con nervaduras y hay vitrales. */
    static void shell(Job j, int hw, int z0, int len, int h) {
        int cx = j.cx;
        int xa = cx - hw - 1, xb = cx + hw + 1, zb = z0 + len - 1;
        boolean goth = j.p.theme == 1;
        for (int x = xa; x <= xb; x++) {
            int dx = Math.abs(x - cx);
            int top = goth ? h + Math.max(0, (hw - dx) / 2) : h;
            for (int z = z0; z <= zb; z++) {
                set(j, x, j.by - 1, z, (x + z) % 7 == 0 && j.r.nextInt(3) == 0 ? j.p.floor2 : j.p.floor);
                set(j, x, j.by + top, z, j.p.ceil);
                if (goth) {
                    set(j, x, j.by + top + 1, z, j.p.ceil);
                    if (z % 6 == 0 && dx <= hw) {
                        set(j, x, j.by + top - 1, z, j.p.pillar);
                    }
                }
            }
        }
        boxWall(j, xa, j.by, z0, xa, j.by + h - 1, zb);
        boxWall(j, xb, j.by, z0, xb, j.by + h - 1, zb);
        boxWall(j, xa, j.by, z0, xb, j.by + h - 1, z0);
        boxWall(j, xa, j.by, zb, xb, j.by + h - 1, zb);
        if (goth && hw >= 4) {
            gothicDetail(j, hw, z0, len, h);
        }
        if (j.p.theme >= 5) {
            AtlantisBuilder.aquariums(j, hw, z0, len, h);
        }
        flush(j);
    }

    static final BlockState[] GLASS = {Blocks.BLUE_STAINED_GLASS.defaultBlockState(), Blocks.PURPLE_STAINED_GLASS.defaultBlockState(),
            Blocks.MAGENTA_STAINED_GLASS.defaultBlockState(), Blocks.CYAN_STAINED_GLASS.defaultBlockState()};

    /** Vitrales con luz detrás, pilastras, candelabros y candelabros colgantes. */
    static void gothicDetail(Job j, int hw, int z0, int len, int h) {
        int cx = j.cx, zb = z0 + len - 1;
        int k = 0;
        for (int z = z0 + 4; z < zb - 3; z += 6) {
            for (int side : new int[]{-1, 1}) {
                int wx = cx + side * (hw + 1);
                BlockState g = GLASS[(k++) % GLASS.length];
                int top = Math.min(h - 2, 9);
                for (int y = 2; y <= top; y++) {
                    int half = y > top - 3 ? (top - y) : 1; // punta ojival
                    for (int dz = -half; dz <= half; dz++) {
                        set(j, wx, j.by + y, z + dz, g);
                    }
                }
                set(j, wx + side, j.by + 5, z, Blocks.SEA_LANTERN.defaultBlockState());
                // pilastras entre ventanas
                for (int y = 0; y < h - 1; y++) {
                    set(j, wx - side, j.by + y, z + 3, j.p.pillar);
                }
                // candelabro
                if (z % 12 == 4) {
                    int cxx = wx - side * 2;
                    candelabra(j, cxx, z);
                }
            }
        }
        for (int z = z0 + 8; z < zb - 6; z += 12) {
            chandelier(j, cx, z, j.by + h + hw / 2);
        }
    }

    static void candelabra(Job j, int x, int z) {
        set(j, x, j.by, z, Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState());
        set(j, x, j.by + 1, z, Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState());
        set(j, x, j.by + 2, z, Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, 4).setValue(net.minecraft.world.level.block.CandleBlock.LIT, true));
    }

    /** Lámpara colgante: cadena, cruz de barras y farolillos de almas. */
    static void chandelier(Job j, int x, int z, int ceilY) {
        for (int y = ceilY - 1; y >= ceilY - 4; y--) {
            set(j, x, y, z, Blocks.CHAIN.defaultBlockState());
        }
        int ay = ceilY - 5;
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        set(j, x, ay, z, bars);
        for (int d = 1; d <= 2; d++) {
            set(j, x + d, ay, z, bars);
            set(j, x - d, ay, z, bars);
            set(j, x, ay, z + d, bars);
            set(j, x, ay, z - d, bars);
        }
        BlockState lan = Blocks.SOUL_LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true);
        set(j, x, ay - 1, z, lan);
        set(j, x + 2, ay - 1, z, lan);
        set(j, x - 2, ay - 1, z, lan);
        set(j, x, ay - 1, z + 2, lan);
        set(j, x, ay - 1, z - 2, lan);
    }

    static void light(Job j, int x, int y, int z) {
        set(j, x, y, z, j.p.light);
    }

    static void pillar(Job j, int x, int z, int h, int size) {
        for (int dx = 0; dx < size; dx++) {
            for (int dz = 0; dz < size; dz++) {
                for (int y = 0; y < h; y++) {
                    set(j, x + dx, j.by + y, z + dz, j.p.pillar);
                }
            }
        }
    }

    static void trap(Job j, int type, int x, int y, int z, int dx, int dz, int a, int b, int phase) {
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

    static void sideLights(Job j, int hw, int z0, int len, int h, int every, int y) {
        for (int z = z0 + 3; z < z0 + len - 2; z += every) {
            light(j, j.cx - hw - 1, j.by + y, z);
            light(j, j.cx + hw + 1, j.by + y, z);
        }
    }

    static void decorCeiling(Job j, int hw, int z0, int len, int h, int count) {
        for (int i = 0; i < count; i++) {
            int x = j.cx - hw + j.r.nextInt(2 * hw + 1);
            int z = z0 + 1 + j.r.nextInt(len - 2);
            int y = j.by + h - 1;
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
            } else if (j.p.theme == 2) {
                set(j, x, y, z, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.DOWN));
            } else if (j.p.theme >= 5) {
                set(j, x, y, z, Blocks.PRISMARINE_WALL.defaultBlockState());
                set(j, x, y - 1, z, j.r.nextInt(3) == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.PRISMARINE_WALL.defaultBlockState());
            } else {
                set(j, x, y, z, Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.DOWN));
            }
        }
    }

    static void floorPatch(Job j, int hw, int z0, int len, int count) {
        for (int i = 0; i < count; i++) {
            int x = j.cx - hw + j.r.nextInt(2 * hw + 1);
            int z = z0 + 1 + j.r.nextInt(len - 2);
            if (j.p.theme == 0) {
                set(j, x, j.by - 1, z, j.r.nextBoolean() ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.PODZOL.defaultBlockState());
                if (j.r.nextInt(3) == 0) {
                    set(j, x, j.by, z, Blocks.MOSS_CARPET.defaultBlockState());
                }
            } else if (j.p.theme == 2) {
                set(j, x, j.by - 1, z, j.r.nextBoolean() ? Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState() : Blocks.WAXED_EXPOSED_CUT_COPPER.defaultBlockState());
            } else if (j.p.theme >= 5) {
                set(j, x, j.by - 1, z, j.r.nextBoolean() ? Blocks.PRISMARINE.defaultBlockState() : Blocks.DARK_PRISMARINE.defaultBlockState());
                if (j.r.nextInt(4) == 0) {
                    set(j, x, j.by, z, Blocks.LIGHT_BLUE_CARPET.defaultBlockState());
                }
            } else {
                set(j, x, j.by - 1, z, j.r.nextBoolean() ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.GILDED_BLACKSTONE.defaultBlockState());
                if (j.r.nextInt(4) == 0) {
                    set(j, x, j.by, z, Blocks.BONE_BLOCK.defaultBlockState());
                }
            }
        }
    }

    static void chest(Job j, int x, int z, Direction face, DungeonData.Room room) {
        j.sets.add(new Object[]{new BlockPos(x, j.by, z), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, face)});
        flush(j);
        final BlockPos cp = new BlockPos(x, j.by, z);
        final int tier = room == null ? 1 : room.type == DungeonData.T_MINI ? 2 : 1;
        j.q.add(() -> DungeonManager.fillLoot(j.lv, cp, j.p.theme, tier, j.r));
        if (room != null && room.chest == null) {
            room.chest = cp;
        }
    }

    // ------------------------------------------------------------ plan completo
    private static void plan(Job j) {
        if (j.in.theme == 6) {
            DragonSanctumBuilder.plan(j);
        } else if (j.in.theme >= 5) {
            AtlantisBuilder.plan(j);
        } else if (j.in.theme == 4) {
            CasinoBuilder.plan(j);
        } else if (j.in.theme == 3) {
            ShinjukuBuilder.plan(j);
        } else if (j.in.theme == 0) {
            ForestBuilder.plan(j);
        } else if (j.in.theme == 2) {
            SpeedBuilder.plan(j);
        } else {
            CrowBuilder.plan(j);
        }
    }

    static void carveDoor(Job j, int zA, int zB, int hw, int height) {
        int cx = j.cx;
        for (int zz = Math.min(zA, zB); zz <= Math.max(zA, zB); zz++) {
            for (int x = cx - hw; x <= cx + hw; x++) {
                for (int y = j.by; y < j.by + height; y++) {
                    j.lv.setBlock(new BlockPos(x, y, zz), AIR, 2 | 16 | 32);
                }
            }
        }
    }

    static void gate(Job j, DungeonData.Room r, int cx, int zRow, int hw, int height) {
        r.gates.add(new int[]{cx - hw, j.by, zRow, cx + hw, j.by + height - 1, zRow});
    }

    // ------------------------------------------------------------ trampas
    static void dispenser(Job j, int x, int y, int z, int dx, int dz, int phase) {
        Direction face = dx > 0 ? Direction.EAST : dx < 0 ? Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        set(j, x, y, z, Blocks.DISPENSER.defaultBlockState().setValue(DirectionalBlock.FACING, face));
        trap(j, DungeonData.TR_DART, x, y, z, dx, dz, 0, 0, phase);
    }

    static void flameVent(Job j, int x, int y, int z, int dx, int dz, int phase) {
        Direction face = dx > 0 ? Direction.EAST : dx < 0 ? Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        set(j, x, y, z, Blocks.BLAST_FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.BlastFurnaceBlock.FACING, face));
        set(j, x, y + 1, z, j.p.floor2);
        trap(j, DungeonData.TR_FLAME, x, y, z, dx, dz, 0, 0, phase);
    }

    static void spikePad(Job j, int x, int z, int sx, int sz, int phase) {
        for (int dx = 0; dx < sx; dx++) {
            for (int dz = 0; dz < sz; dz++) {
                set(j, x + dx, j.by - 1, z + dz, dx % 2 == dz % 2 ? j.p.floor2 : Blocks.COBBLESTONE.defaultBlockState());
            }
        }
        trap(j, DungeonData.TR_SPIKES, x, j.by, z, 0, 0, sx, sz, phase);
    }

    static void crushPad(Job j, int x, int z, int sx, int sz, int phase, int h) {
        for (int dx = 0; dx < sx; dx++) {
            for (int dz = 0; dz < sz; dz++) {
                set(j, x + dx, j.by - 1, z + dz, dx % 2 == dz % 2 ? Blocks.DEEPSLATE_TILES.defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                set(j, x + dx, j.by + h - 1, z + dz, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
            }
        }
        trap(j, DungeonData.TR_CRUSH, x, j.by, z, 0, 0, sx, sz, phase);
    }

    // ------------------------------------------------------------ decorados
    static void entryDecor(Job j, int hw, int z0, int len, int h) {
        int cx = j.cx;
        Pal p = j.p;
        // anillo rúnico en el suelo
        for (int dx = -hw; dx <= hw; dx++) {
            for (int dz = 1; dz < len - 1; dz++) {
                double d = Math.hypot(dx, dz - len / 2.0);
                if (d >= 6 && d < 7.2) {
                    set(j, cx + dx, j.by - 1, z0 + dz, p.floor2);
                } else if (d < 2.5) {
                    set(j, cx + dx, j.by - 1, z0 + dz, p.trim);
                }
            }
        }
        // marco del portal de regreso (pared del fondo)
        int pz = z0 + 1;
        for (int y = 0; y <= 6; y++) {
            set(j, cx - 3, j.by + y, pz, p.pillar);
            set(j, cx - 2, j.by + y, pz, p.pillar);
            set(j, cx + 2, j.by + y, pz, p.pillar);
            set(j, cx + 3, j.by + y, pz, p.pillar);
        }
        for (int x = -3; x <= 3; x++) {
            set(j, cx + x, j.by + 6, pz, p.trim);
            set(j, cx + x, j.by + 7, pz, p.trim);
        }
        for (int x = -1; x <= 1; x++) {
            for (int y = 0; y <= 4; y++) {
                set(j, cx + x, j.by + y, pz, ModBlocks.DUNGEON_PORTAL.get().defaultBlockState().setValue(DungeonPortalBlock.THEME, Math.min(5, p.theme)));
            }
        }
        light(j, cx - 3, j.by + 7, pz + 1);
        light(j, cx + 3, j.by + 7, pz + 1);
        for (int zz : new int[]{z0 + 1, z0 + len - 2}) {
            pillar(j, cx - hw, zz, h - 1, 1);
            pillar(j, cx + hw, zz, h - 1, 1);
        }
        sideLights(j, hw, z0, len, h, 6, 6);
        decorCeiling(j, hw, z0, len, h, 26);
        floorPatch(j, hw, z0, len, 30);
        flush(j);
    }

    static void combatDecor(Job j, int hw, int z0, int len, int h, DungeonData.Room room) {
        int cx = j.cx;
        int zc = z0 + len / 2;
        Pal p = j.p;
        for (int dx = -hw; dx <= hw; dx++) {
            for (int dz = -len / 2 + 1; dz < len / 2; dz++) {
                double d = Math.hypot(dx, dz);
                if ((d >= 11 && d < 12) || (d >= 5 && d < 6)) {
                    set(j, cx + dx, j.by - 1, zc + dz, p.floor2);
                } else if (d < 2) {
                    set(j, cx + dx, j.by - 1, zc + dz, p.trim);
                }
            }
        }
        for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
                pillar(j, cx + sx * 8 - (sx > 0 ? 0 : 1), zc + sz * 8 - (sz > 0 ? 0 : 1), h, 2);
                set(j, cx + sx * (hw - 1), j.by, zc + sz * (len / 2 - 3), p.brazier);
            }
        }
        sideLights(j, hw, z0, len, h, 5, 7);
        decorCeiling(j, hw, z0, len, h, 40);
        floorPatch(j, hw, z0, len, 40);
        chest(j, cx - hw, z0 + 3, Direction.EAST, null);
        flush(j);
    }

    static void miniDecor(Job j, int hw, int z0, int len, int h, DungeonData.Room room) {
        int cx = j.cx;
        int zc = z0 + len / 2;
        Pal p = j.p;
        for (int dx = -hw; dx <= hw; dx++) {
            for (int dz = -len / 2 + 1; dz < len / 2; dz++) {
                double d = Math.hypot(dx, dz);
                if (d < 7) {
                    set(j, cx + dx, j.by - 1, zc + dz, d < 5.5 ? p.floor2 : p.trim);
                } else if (d >= 12 && d < 13) {
                    set(j, cx + dx, j.by - 1, zc + dz, p.floor2);
                }
            }
        }
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + Math.PI / 8;
            int px = cx + (int) Math.round(Math.cos(a) * 12);
            int pz = zc + (int) Math.round(Math.sin(a) * 12);
            pillar(j, px, pz, h - 1, 2);
            set(j, px, j.by + h - 2, pz, p.light);
        }
        sideLights(j, hw, z0, len, h, 6, 8);
        decorCeiling(j, hw, z0, len, h, 50);
        floorPatch(j, hw, z0, len, 50);
        // sitio del cofre de recompensa (aparece al vencer al minijefe)
        room.chest = new BlockPos(cx, j.by, z0 + len - 4);
        for (int sx : new int[]{-1, 1}) {
            set(j, cx + sx * 3, j.by, z0 + len - 3, p.brazier);
        }
        flush(j);
    }

    static void anteDecor(Job j, int hw, int z0, int len, int h) {
        int cx = j.cx;
        int zc = z0 + len / 2;
        Pal p = j.p;
        for (int dx = -hw; dx <= hw; dx++) {
            for (int dz = -len / 2 + 1; dz < len / 2; dz++) {
                double d = Math.hypot(dx, dz);
                if (d < 4.5) {
                    set(j, cx + dx, j.by - 1, zc + dz, d < 2 ? p.light : (d < 3.4 ? p.trim : p.floor2));
                }
            }
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            int px = cx + (int) Math.round(Math.cos(a) * 6);
            int pz = zc + (int) Math.round(Math.sin(a) * 6);
            pillar(j, px, pz, 5, 1);
            set(j, px, j.by + 5, pz, p.theme == 0 ? Blocks.LANTERN.defaultBlockState() : Blocks.SOUL_LANTERN.defaultBlockState());
        }
        sideLights(j, hw, z0, len, h, 6, 5);
        decorCeiling(j, hw, z0, len, h, 20);
        floorPatch(j, hw, z0, len, 18);
        j.in.rest = new BlockPos(cx, j.by, zc);
        chest(j, cx - hw, zc, Direction.EAST, null);
        flush(j);
    }

    static void pitRoom(Job j, int hw, int z0, int len, int h) {
        int cx = j.cx;
        Pal p = j.p;
        int zb = z0 + len - 1;
        // casco (sin suelo en el foso)
        if (p.theme == 1) {
            for (int x = cx - hw - 1; x <= cx + hw + 1; x++) {
                for (int z = z0; z <= zb; z++) {
                    set(j, x, j.by + h, z, p.ceil);
                }
            }
        }
        int ledgeA = z0 + 7, ledgeB = zb - 7; // el foso va entre estas filas
        int pitBottom = j.by - 9;
        for (int x = cx - hw - 1; x <= cx + hw + 1; x++) {
            for (int z = z0; z <= zb; z++) {
                boolean pit = z > ledgeA && z < ledgeB && x >= cx - hw && x <= cx + hw;
                if (pit) {
                    set(j, x, pitBottom, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    for (int y = pitBottom + 1; y <= (p.theme >= 5 ? j.by - 2 : j.by - 5); y++) {
                        set(j, x, y, z, p.theme >= 5 ? Blocks.WATER.defaultBlockState() : ModFluids.ACID_BLOCK.get().defaultBlockState());
                    }
                } else {
                    set(j, x, j.by - 1, z, (x + z) % 5 == 0 ? p.floor2 : p.floor);
                }
            }
        }
        boxWall(j, cx - hw - 1, pitBottom, z0, cx - hw - 1, j.by + h - 1, zb);
        boxWall(j, cx + hw + 1, pitBottom, z0, cx + hw + 1, j.by + h - 1, zb);
        boxWall(j, cx - hw - 1, j.by, z0, cx + hw + 1, j.by + h - 1, z0);
        boxWall(j, cx - hw - 1, j.by, zb, cx + hw + 1, j.by + h - 1, zb);
        // pared del foso (visible bajo el borde)
        boxWall(j, cx - hw, pitBottom, ledgeA, cx + hw, j.by - 2, ledgeA);
        boxWall(j, cx - hw, pitBottom, ledgeB, cx + hw, j.by - 2, ledgeB);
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
                    set(j, x, j.by - 1, zz, safe ? p.floor : p.crumble);
                    for (int yy = j.by - 4; yy < j.by - 1; yy++) {
                        if (safe) {
                            set(j, x, yy, zz, p.wall);
                        }
                    }
                    if (!safe) {
                        trap(j, DungeonData.TR_CRUMBLE, x, j.by - 1, zz, 0, 0, 0, 0, 0);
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
                    set(j, cx + side * hw, j.by - 1, z + dz, p.wall);
                    set(j, cx + side * (hw - 1), j.by - 1, z + dz, p.wall);
                }
            }
        }
        for (int zz = z0 + 3; zz < zb; zz += 7) {
            light(j, cx - hw - 1, j.by + 8, zz);
            light(j, cx + hw + 1, j.by + 8, zz);
        }
        if (p.theme == 1) {
            decorCeiling(j, hw, z0, len, h, 30);
        }
        // cofre al fondo
        flush(j);
        DungeonData.Room room = addRoom(j, DungeonData.T_PIT, cx - hw, j.by - 9, z0 + 1, cx + hw, j.by + h - 1, zb - 1);
        chest(j, cx + hw - 1, zb - 2, Direction.WEST, room);
    }

    static void arena(Job j, int cx, int zStart, int corrEnd) {
        Pal p = j.p;
        int R = ARENA_R;
        int zc = zStart + R + 1;
        int floorTop = j.by - 1;
        DungeonData.Instance in = j.in;
        in.arenaCenter = new BlockPos(cx, j.by, zc);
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
                    int ch = (int) (36 + 16 * (1 - Math.pow((R + 0.5) / (double) R, 2)));
                    for (int y = floorTop - 3; y <= j.by + 38; y++) {
                        set(j, cx + dx, y, zc + dz, j.p.mixWall(j.r));
                    }
                    // luces en el muro
                    if (d <= R + 1.2 && (Math.round(Math.toDegrees(Math.atan2(dz, dx)) / 12.0) * 12) % 24 == 0) {
                        for (int y : new int[]{j.by + 5, j.by + 13, j.by + 21}) {
                            set(j, cx + dx, y, zc + dz, p.light);
                        }
                    }
                }
                if (d <= R + 2.0) {
                    double k = Math.min(1.0, d / R);
                    int ch = (int) (36 + 16 * (1 - k * k));
                    set(j, cx + dx, j.by + ch, zc + dz, p.ceil);
                    for (int y = j.by + ch + 1; y <= j.by + 52 && d > R; y++) {
                        set(j, cx + dx, y, zc + dz, p.wall);
                    }
                    if (d <= R && d > 6 && (dx + dz) % 9 == 0 && j.r.nextInt(2) == 0) {
                        set(j, cx + dx, j.by + ch, zc + dz, p.light);
                    }
                    if (d <= R && j.r.nextInt(90) == 0) {
                        if (p.theme == 0) {
                            set(j, cx + dx, j.by + ch - 1, zc + dz, Blocks.HANGING_ROOTS.defaultBlockState());
                            set(j, cx + dx, j.by + ch - 2, zc + dz, Blocks.HANGING_ROOTS.defaultBlockState());
                        } else if (p.theme == 2) {
                            set(j, cx + dx, j.by + ch - 1, zc + dz, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.DOWN));
                        } else {
                            set(j, cx + dx, j.by + ch - 1, zc + dz, Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.DOWN));
                        }
                    }
                }
            }
        }
        flush(j);
        // columnas destructibles en anillo
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + Math.PI / 8;
            int px = cx + (int) Math.round(Math.cos(a) * 31) - 1;
            int pz = zc + (int) Math.round(Math.sin(a) * 31) - 1;
            for (int dx = 0; dx < 3; dx++) {
                for (int dz = 0; dz < 3; dz++) {
                    for (int y = 0; y < 18; y++) {
                        set(j, px + dx, j.by + y, pz + dz, y == 0 || y == 17 ? p.trim : (dx == 1 && dz == 1 ? p.light : p.pillar));
                    }
                }
            }
            set(j, px + 1, j.by + 18, pz + 1, p.brazier);
        }
        // hogueras y vegetación/hueso
        for (int i = 0; i < 60; i++) {
            double a = j.r.nextDouble() * Math.PI * 2;
            double d = 6 + j.r.nextDouble() * (R - 8);
            int x = cx + (int) Math.round(Math.cos(a) * d), z = zc + (int) Math.round(Math.sin(a) * d);
            if (p.theme == 0) {
                set(j, x, j.by, z, j.r.nextInt(3) == 0 ? Blocks.MANGROVE_ROOTS.defaultBlockState() : Blocks.MOSS_CARPET.defaultBlockState());
            } else if (p.theme >= 5) {
                set(j, x, j.by, z, j.r.nextInt(3) == 0 ? Blocks.PRISMARINE_SLAB.defaultBlockState() : Blocks.CYAN_CARPET.defaultBlockState());
            } else if (p.theme == 2) {
                set(j, x, j.by, z, j.r.nextInt(3) == 0 ? Blocks.LIGHTNING_ROD.defaultBlockState() : Blocks.LIGHT_BLUE_CARPET.defaultBlockState());
            } else {
                set(j, x, j.by, z, j.r.nextInt(3) == 0 ? Blocks.BONE_BLOCK.defaultBlockState() : Blocks.BLACK_CARPET.defaultBlockState());
            }
        }
        flush(j);
        // entrada: abre el muro del arco sur
        final int zRow = zStart - 1;
        j.late.add(() -> {
            for (int zz = corrEnd; zz <= zc - R + 1; zz++) {
                for (int x = cx - 4; x <= cx + 4; x++) {
                    for (int y = j.by; y < j.by + 9; y++) {
                        j.lv.setBlock(new BlockPos(x, y, zz), AIR, 2 | 16 | 32);
                    }
                }
            }
        });
        // jefe dormido
        final BlockPos bossPos = new BlockPos(cx, j.by, zc + 6);
        j.late.add(() -> spawnBoss(j, bossPos, zc));
        DungeonData.Room r = addRoom(j, DungeonData.T_BOSS, cx - R, j.by, zc - R, cx + R, j.by + 52, zc + R);
    }

    static void spawnBoss(Job j, BlockPos pos, int zc) {
        ServerLevel lv = j.lv;
        lv.getChunk(pos);
        if (j.p.theme == 6) {
            com.jetvalley.magiaclover.entity.DragonEntity b = ModEntities.DRAGON_MAREA.get().create(lv);
            if (b != null) {
                b.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180, 0);
                b.setArena(new BlockPos(j.cx, j.by, zc), ARENA_R, j.by - 1, j.in.id);
                b.setDormant(true);
                b.setPersistenceRequired();
                lv.addFreshEntity(b);
            }
        } else if (j.p.theme >= 5) {
            com.jetvalley.magiaclover.entity.LeviatanEntity b = ModEntities.LEVIATAN.get().create(lv);
            if (b != null) {
                b.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180, 0);
                b.setArena(new BlockPos(j.cx, j.by, zc), ARENA_R, j.by - 1, j.in.id);
                b.setDormant(true);
                b.setPersistenceRequired();
                lv.addFreshEntity(b);
            }
        } else if (j.p.theme == 2) {
            com.jetvalley.magiaclover.entity.KairosEntity b = ModEntities.KAIROS.get().create(lv);
            if (b != null) {
                b.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180, 0);
                b.setArena(new BlockPos(j.cx, j.by, zc), ARENA_R, j.by - 1, j.in.id);
                b.setDormant(true);
                b.setPersistenceRequired();
                lv.addFreshEntity(b);
            }
        } else if (j.p.theme == 0) {
            YggraEntity b = ModEntities.YGGRA.get().create(lv);
            if (b != null) {
                b.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180, 0);
                b.setArena(new BlockPos(j.cx, j.by, zc), ARENA_R, j.by - 1, j.in.id);
                b.setDormant(true);
                b.setPersistenceRequired();
                lv.addFreshEntity(b);
            }
        } else {
            MorvathEntity b = ModEntities.MORVATH.get().create(lv);
            if (b != null) {
                b.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180, 0);
                b.setArena(new BlockPos(j.cx, j.by, zc), ARENA_R, j.by - 1, j.in.id);
                b.setDormant(true);
                b.setPersistenceRequired();
                lv.addFreshEntity(b);
            }
        }
    }
}
