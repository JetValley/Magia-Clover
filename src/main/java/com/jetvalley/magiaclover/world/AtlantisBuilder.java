package com.jetvalley.magiaclover.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

import static com.jetvalley.magiaclover.world.DungeonBuilder.*;

/**
 * Templo Sumergido (tema 5): ciudad-templo de la Marea Profunda. Salas secas de prismarina con acuarios sellados
 * en las paredes (se ve el océano tras el cristal), una cámara inundada, el tritón centinela y la guarida del Leviatán.
 */
final class AtlantisBuilder {
    private static final BlockState GLASS = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private static final Block[] CORALS = {Blocks.TUBE_CORAL, Blocks.BRAIN_CORAL, Blocks.BUBBLE_CORAL, Blocks.FIRE_CORAL, Blocks.HORN_CORAL,
            Blocks.TUBE_CORAL_FAN, Blocks.BRAIN_CORAL_FAN, Blocks.BUBBLE_CORAL_FAN, Blocks.FIRE_CORAL_FAN, Blocks.SEAGRASS};
    private static final Block[] CORAL_BLOCKS = {Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK};

    private AtlantisBuilder() {
    }

    /** Acuarios sellados incrustados en las paredes laterales: cristal hacia la sala y agua de verdad detrás. */
    static void aquariums(Job j, int hw, int z0, int len, int h) {
        if (hw < 2 || h < 8 || len < 18) {
            return;
        }
        int by = j.by, cx = j.cx;
        RandomSource r = j.r;
        int wh = Math.min(5, h - 4);
        BlockState shellB = Blocks.DARK_PRISMARINE.defaultBlockState();
        for (int side : new int[]{-1, 1}) {
            int wallX = cx + side * (hw + 1);
            for (int zc = z0 + 6; zc + 4 < z0 + len - 2; zc += 10) {
                int backX = wallX + side * 5;
                // caja exterior
                for (int i = 0; i <= 5; i++) {
                    int x = wallX + side * i;
                    for (int y = by - 1; y <= by + wh + 1; y++) {
                        for (int z = zc - 3; z <= zc + 3; z++) {
                            boolean edge = i == 5 || y == by - 1 || y == by + wh + 1 || z == zc - 3 || z == zc + 3;
                            if (edge) {
                                set(j, x, y, z, (x + y + z) % 5 == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : shellB);
                            }
                        }
                    }
                }
                // interior de agua
                for (int i = 1; i <= 4; i++) {
                    int x = wallX + side * i;
                    for (int y = by; y <= by + wh; y++) {
                        for (int z = zc - 2; z <= zc + 2; z++) {
                            set(j, x, y, z, WATER);
                        }
                    }
                }
                // fondo marino
                for (int i = 1; i <= 4; i++) {
                    int x = wallX + side * i;
                    for (int z = zc - 2; z <= zc + 2; z++) {
                        if (r.nextInt(3) == 0) {
                            set(j, x, by, z, CORAL_BLOCKS[r.nextInt(CORAL_BLOCKS.length)].defaultBlockState());
                            if (r.nextInt(2) == 0 && by + 1 <= by + wh) {
                                set(j, x, by + 1, z, CORALS[r.nextInt(CORALS.length)].defaultBlockState());
                            }
                        } else if (r.nextInt(2) == 0) {
                            set(j, x, by, z, CORALS[r.nextInt(CORALS.length)].defaultBlockState());
                        }
                    }
                }
                set(j, backX - side, by + wh / 2, zc, Blocks.SEA_LANTERN.defaultBlockState());
                // ventana
                for (int y = by; y <= by + wh; y++) {
                    for (int z = zc - 2; z <= zc + 2; z++) {
                        set(j, wallX, y, z, GLASS);
                    }
                }
            }
        }
    }

    /** Cuenca hundida en el suelo con agua y coral en el centro (sellada por abajo). */
    private static void basin(Job j, int x, int z, int rad) {
        int by = j.by;
        for (int dx = -rad - 1; dx <= rad + 1; dx++) {
            for (int dz = -rad - 1; dz <= rad + 1; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= rad + 0.3) {
                    set(j, x + dx, by - 2, z + dz, Blocks.DARK_PRISMARINE.defaultBlockState());
                    set(j, x + dx, by - 1, z + dz, WATER);
                } else if (d <= rad + 1.6) {
                    set(j, x + dx, by - 1, z + dz, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
                }
            }
        }
        set(j, x, by - 1, z, Blocks.BRAIN_CORAL_BLOCK.defaultBlockState());
        set(j, x, by, z, Blocks.SEA_LANTERN.defaultBlockState());
        for (Direction d : Direction.Plane.HORIZONTAL) {
            set(j, x + d.getStepX() * 2, by - 1, z + d.getStepZ() * 2, Blocks.FIRE_CORAL_BLOCK.defaultBlockState());
        }
    }

    private static void door(List<int[]> doors, int prevEnd, int z) {
        doors.add(new int[]{prevEnd, z, 2, 5});
    }

    static final Block[] TIDE_COLORS = {Blocks.WHITE_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.BLUE_CONCRETE};

    /**
     * Acertijo de las mareas en el santuario de descanso: tres fuentes (blanca = pleamar, celeste, azul profundo = bajamar) que
     * hay que activar en el orden que muestra el mural de la pared norte. Al acertar se abre el sello del suelo y aparece una
     * escalera que baja a la Cámara de la Primera Marea, donde espera Ilhara.
     */
    static void tideSecret(Job j, int hw, int z0, int len, int h) {
        int cx = j.cx, by = j.by, zc = z0 + len / 2;
        DungeonData.Instance in = j.in;
        in.tide.clear();
        int[] ord = {0, 1, 2};
        for (int i = 2; i > 0; i--) {
            int k = j.r.nextInt(i + 1);
            int tmp = ord[i];
            ord[i] = ord[k];
            ord[k] = tmp;
        }
        in.tide.add(new int[]{2, ord[0], ord[1], ord[2], 0});
        BlockState sl = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState dp = Blocks.DARK_PRISMARINE.defaultBlockState();
        BlockState pb = Blocks.PRISMARINE_BRICKS.defaultBlockState();

        // --- mural de la pared norte: de arriba abajo, el orden de las mareas
        for (int k = 0; k < 3; k++) {
            int y = by + 8 - k;
            set(j, cx, y, z0, TIDE_COLORS[ord[k]].defaultBlockState());
            set(j, cx - 1, y, z0, sl);
            set(j, cx + 1, y, z0, sl);
        }
        set(j, cx, by + 9, z0, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        set(j, cx, by + 5, z0, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());

        // --- tres fuentes en la pared este
        int fx = cx + 8;
        for (int f = 0; f < 3; f++) {
            int fz = zc - 5 + f * 5;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx != 0 || dz != 0) {
                        set(j, fx + dx, by, fz + dz, Blocks.PRISMARINE_BRICK_SLAB.defaultBlockState());
                    }
                }
            }
            BlockState col = TIDE_COLORS[f].defaultBlockState();
            set(j, fx, by, fz, col);
            set(j, fx, by + 1, fz, col);
            set(j, fx, by + 2, fz, sl);
            in.tide.add(new int[]{0, fx, by, fz, f});
        }

        // --- sello del suelo, escalera y cámara
        int tx = cx - 6, tcz = zc + 12;
        int sx1 = tx - 1, sx2 = tx + 1, sz1 = zc - 8, sz2 = zc - 6;
        // macizo (casco de prismarina oscura)
        for (int x = cx - 8; x <= cx - 4; x++) {
            for (int z = zc - 9; z <= zc + 6; z++) {
                for (int y = by - 15; y <= by - 2; y++) {
                    set(j, x, y, z, dp);
                }
            }
        }
        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                if (Math.hypot(dx, dz) <= 9.6) {
                    for (int y = by - 15; y <= by - 3; y++) {
                        set(j, tx + dx, y, tcz + dz, dp);
                    }
                }
            }
        }
        flush(j);
        // escalera que desciende hacia el sur
        BlockState stair = Blocks.PRISMARINE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
        for (int i = 0; i < 12; i++) {
            int z = zc - 8 + i, ys = by - 2 - i;
            for (int x = tx - 1; x <= tx + 1; x++) {
                set(j, x, ys, z, stair);
                for (int y = ys + 1; y <= ys + 3; y++) {
                    if (y <= by - 2) {
                        set(j, x, y, z, Blocks.AIR.defaultBlockState());
                    }
                }
            }
            set(j, tx - 2, ys + 1, z, (i % 3 == 0) ? sl : pb);
            set(j, tx + 2, ys + 1, z, (i % 3 == 0) ? sl : pb);
        }
        // tramo final hasta la cámara
        for (int z = zc + 4; z <= zc + 8; z++) {
            for (int x = tx - 1; x <= tx + 1; x++) {
                for (int y = by - 13; y <= by - 10; y++) {
                    set(j, x, y, z, Blocks.AIR.defaultBlockState());
                }
            }
        }
        // cámara circular
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 8.4) {
                    continue;
                }
                int x = tx + dx, z = tcz + dz;
                for (int y = by - 13; y <= by - 4; y++) {
                    set(j, x, y, z, Blocks.AIR.defaultBlockState());
                }
                BlockState fl;
                if (d < 2.2) {
                    fl = WATER;
                } else if (d < 3.3) {
                    fl = (dx + dz) % 2 == 0 ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : sl;
                } else if (d > 4.6 && d < 5.4) {
                    fl = (dx + dz) % 2 == 0 ? sl : Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState();
                } else if (d > 6.6 && d < 7.4) {
                    fl = Blocks.CYAN_TERRACOTTA.defaultBlockState();
                } else {
                    fl = (dx * 3 + dz) % 4 == 0 ? Blocks.PRISMARINE.defaultBlockState() : pb;
                }
                set(j, x, by - 14, z, fl);
                if (d < 2.2) {
                    set(j, x, by - 15, z, Blocks.BRAIN_CORAL_BLOCK.defaultBlockState());
                }
                // techo: anillos de luz
                if ((d > 2.5 && d < 3.3) || (d > 5.6 && d < 6.4) || d < 0.6) {
                    set(j, x, by - 3, z, sl);
                }
            }
        }
        // columnas alrededor
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4 + Math.PI / 8;
            int px = tx + (int) Math.round(Math.cos(a) * 7.6), pz = tcz + (int) Math.round(Math.sin(a) * 7.6);
            for (int y = by - 13; y <= by - 4; y++) {
                set(j, px, y, pz, y == by - 8 || y == by - 13 ? sl : Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
            }
        }
        // corales del fondo
        RandomSource r = j.r;
        for (int n = 0; n < 40; n++) {
            double a = r.nextDouble() * Math.PI * 2, d = 3.6 + r.nextDouble() * 3.6;
            int x = tx + (int) Math.round(Math.cos(a) * d), z = tcz + (int) Math.round(Math.sin(a) * d);
            BlockState cs = CORALS[r.nextInt(CORALS.length - 1)].defaultBlockState();
            if (cs.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)) {
                cs = cs.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, false);
            }
            set(j, x, by - 13, z, cs);
        }
        // sello: suelo del santuario sobre la escalera
        for (int x = sx1; x <= sx2; x++) {
            for (int z = sz1; z <= sz2; z++) {
                set(j, x, by - 1, z, (x == tx && z == zc - 7) ? sl : dp);
            }
        }
        in.tide.add(new int[]{1, sx1, by - 1, sz1, sx2, by - 1, sz2});
        // pedestal de la primera Lágrima de la Marea (cuarzo cincelado, obsidiana llorosa, linterna marina)
        int ped = tcz + 5;
        set(j, tx, by - 14, ped, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        set(j, tx, by - 13, ped, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        set(j, tx, by - 12, ped, Blocks.CRYING_OBSIDIAN.defaultBlockState());
        set(j, tx, by - 11, ped, Blocks.SEA_LANTERN.defaultBlockState());
        for (int[] o : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
            set(j, tx + o[0], by - 13, ped + o[1], Blocks.QUARTZ_SLAB.defaultBlockState());
        }
        int nx = tx, ny = by - 12, nz = tcz;
        in.tide.add(new int[]{3, nx, ny, nz});
        flush(j);
        j.late.add(() -> {
            com.jetvalley.magiaclover.entity.IlharaEntity il = com.jetvalley.magiaclover.registry.ModEntities.ILHARA.get().create(j.lv);
            if (il != null) {
                il.moveTo(nx + 0.5, ny, nz + 0.5, 180f, 0f);
                il.setPersistenceRequired();
                j.lv.addFreshEntity(il);
            }
        });
    }

    static void plan(Job j) {
        DungeonData.Instance in = j.in;
        int cx = j.cx;
        int z0 = in.origin.getZ();
        j.by = FY;
        final int by = FY;
        List<int[]> doors = new ArrayList<>();

        // ------------------------------------------------------------ 1. ATRIO DEL TEMPLO
        int z = z0;
        int len = 34, hw = 12, h = 13;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_ENTRY, cx - hw, by, z + 1, cx + hw, by + h, z + len - 2);
        entryDecor(j, hw, z, len, h);
        basin(j, cx - 8, z + len - 9, 2);
        basin(j, cx + 8, z + len - 9, 2);
        in.spawn = new BlockPos(cx, by, z + 9);
        flush(j);
        int prevEnd = z + len - 1;
        z += len;

        // ------------------------------------------------------------ 2. GALERÍA DE CRISTAL
        len = 64;
        hw = 3;
        h = 9;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_CORR, cx - hw, by, z + 1, cx + hw, by + h - 1, z + len - 2);
        sideLights(j, hw, z, len, h, 6, 7);
        decorCeiling(j, hw, z, len, h, 12);
        for (int i = 0; i < 5; i++) {
            int tz = z + 7 + i * 11;
            switch (i % 3) {
                case 0 -> dispenser(j, cx + (hw + 1), by + 1, tz, -1, 0, i * 9);
                case 1 -> spikePad(j, cx - 3, tz, 7, 2, i * 25);
                default -> crushPad(j, cx - 3, tz, 7, 3, i * 19, h);
            }
        }
        flush(j);
        door(doors, prevEnd, z);
        prevEnd = z + len - 1;
        z += len;

        // ------------------------------------------------------------ 3. SALA DE LAS CORRIENTES (combate)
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

        // ------------------------------------------------------------ 4. CÁMARA INUNDADA (foso de agua con plataformas)
        len = 57;
        hw = 11;
        h = 14;
        pitRoom(j, hw, z, len, h);
        door(doors, prevEnd, z);
        prevEnd = z + len - 1;
        z += len;

        // ------------------------------------------------------------ 5. CÁMARA DEL TRITÓN (minijefe)
        len = 46;
        hw = 19;
        h = 15;
        shell(j, hw, z, len, h);
        DungeonData.Room mini = addRoom(j, DungeonData.T_MINI, cx - hw, by, z + 1, cx + hw, by + h - 1, z + len - 2);
        miniDecor(j, hw, z, len, h, mini);
        gate(j, mini, cx, z, 2, 4);
        basin(j, cx - 14, z + len / 2, 2);
        basin(j, cx + 14, z + len / 2, 2);
        door(doors, prevEnd, z);
        prevEnd = z + len - 1;
        z += len;

        // ------------------------------------------------------------ 6. PASILLO DE LAS MAREAS (trampas)
        len = 66;
        hw = 3;
        h = 8;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_GAUNT, cx - hw, by, z + 1, cx + hw, by + h - 1, z + len - 2);
        sideLights(j, hw, z, len, h, 5, 5);
        decorCeiling(j, hw, z, len, h, 12);
        for (int i = 0; i < 8; i++) {
            int tz = z + 5 + i * 7;
            switch (i % 4) {
                case 0 -> dispenser(j, cx + (hw + 1), by + 1, tz, -1, 0, i * 9);
                case 1 -> spikePad(j, cx - 3, tz, 7, 2, i * 25);
                case 2 -> dispenser(j, cx - (hw + 1), by + 1, tz, 1, 0, i * 13);
                default -> crushPad(j, cx - 3, tz, 7, 3, i * 19, h);
            }
        }
        flush(j);
        door(doors, prevEnd, z);
        prevEnd = z + len - 1;
        z += len;

        // ------------------------------------------------------------ 7. SANTUARIO DE DESCANSO
        len = 23;
        hw = 9;
        h = 10;
        shell(j, hw, z, len, h);
        addRoom(j, DungeonData.T_ANTE, cx - hw, by, z + 1, cx + hw, by + h - 1, z + len - 2);
        anteDecor(j, hw, z, len, h);
        tideSecret(j, hw, z, len, h);
        door(doors, prevEnd, z);
        prevEnd = z + len - 1;
        z += len;

        // ------------------------------------------------------------ 8. NAVE DEL LEVIATÁN
        len = 40;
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
        flush(j);
        door(doors, prevEnd, z);
        int bossCorrEnd = z + len - 1;
        in.bossGate.add(new int[]{cx - 4, by, z + len - 2, cx + 4, by + 9, z + len - 2});
        z += len;

        // ------------------------------------------------------------ 9. GUARIDA DEL LEVIATÁN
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
}
