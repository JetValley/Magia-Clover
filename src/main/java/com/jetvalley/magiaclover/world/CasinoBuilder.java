package com.jetvalley.magiaclover.world;

import com.jetvalley.magiaclover.block.CintaBlock;
import com.jetvalley.magiaclover.block.DungeonPortalBlock;
import com.jetvalley.magiaclover.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.List;

/**
 * Casino Carmesí: un único salón larguísimo a lo largo de +Z (mármol negro, alfombra roja, dorado). Se ve de punta a punta:
 * vestíbulo, tres zonas de juego separadas solo por cintas (postes dorados con cuerda roja) y el Salón del Trono al fondo,
 * con una arena en forma de ruleta frente al trono del jefe. Todo por código.
 */
final class CasinoBuilder {
    static final int BY = 64, FLOOR = BY - 1;
    static final int HW = 44;                  // medio ancho interior
    static final int H = 28, TH = 56;           // alto de los salones y del salón del trono
    static final int Z_FRONT = 2, Z_BACK = 342; // muros de fondo
    static final int Z_SPAWN = 16, Z_PORTAL = 4;
    /** Cintas que cierran: vestíbulo, zona 1, zona 2, zona 3. */
    static final int[] RIB = {48, 112, 176, 240};
    static final int GATE_HALF = 3;             // la apertura de cada cinta mide 7 bloques
    static final int ZA = 284, ARENA_R = 34;    // centro de la arena (ruleta) y su radio
    static final int Z_DAIS = 318, Z_THRONE = 334;
    /** Estaciones: {zona, juego (0 blackjack, 1 ruleta, 2 tragamonedas, 3 blackjack VIP), dx, z}. Se ven desde la entrada. */
    static final int[][] STATIONS = {
            {1, 0, -30, 84}, {1, 0, -10, 84}, {1, 0, 10, 84}, {1, 0, 30, 84},
            {2, 1, -30, 148}, {2, 1, -10, 148}, {2, 1, 10, 148}, {2, 1, 30, 148},
            {3, 3, -30, 212}, {3, 2, -14, 212}, {3, 2, 0, 212}, {3, 2, 14, 212}, {3, 3, 30, 212},
    };
    static final int CASHIER_Z = 30;

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private CasinoBuilder() {
    }

    // ------------------------------------------------------------ utilidades
    private static final class W {
        final ServerLevel lv;
        final int cx;
        final BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();

        W(ServerLevel lv, int cx) {
            this.lv = lv;
            this.cx = cx;
        }

        void p(int x, int y, int z, BlockState s) {
            lv.setBlock(mp.set(x, y, z), s, 2 | 16 | 32);
        }

        void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
                    for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                        p(x, y, z, s);
                    }
                }
            }
        }
    }

    static BlockState st(Block b) {
        return b.defaultBlockState();
    }

    static BlockState stair(Block b, Direction facing, boolean top) {
        return b.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    static BlockState slab(Block b, boolean top) {
        return b.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    static BlockState lantern(boolean hanging) {
        return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, hanging);
    }

    static BlockState light(int level) {
        return Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, level);
    }

    private static void task(DungeonBuilder.Job j, Runnable r) {
        j.q.add(r);
    }

    // ------------------------------------------------------------ suelo
    /** Piso del salón (damero de mármol negro, líneas doradas y pasillo rojo); también sirve para restaurarlo. */
    static BlockState floorAt(int cx, int x, int z) {
        int dx = x - cx;
        double ad = Math.abs(dx);
        // arena: ruleta gigante
        double ddx = dx, ddz = z - ZA;
        double rr = Math.hypot(ddx, ddz);
        if (rr <= ARENA_R) {
            return wheelAt(ddx, ddz, rr);
        }
        if (z >= Z_DAIS) {
            return (x + z) % 2 == 0 ? st(Blocks.RED_NETHER_BRICKS) : st(Blocks.NETHER_BRICKS);
        }
        if (ad == 5) {
            return st(Blocks.GOLD_BLOCK);
        }
        if (ad < 5) {
            return (z % 8 == 4 && ad < 3) ? st(Blocks.GOLD_BLOCK) : st(Blocks.RED_WOOL);
        }
        if ((z - 3) % 16 == 0) {
            return st(Blocks.GOLD_BLOCK);
        }
        return (((x >> 1) + (z >> 1)) & 1) == 0 ? st(Blocks.POLISHED_BLACKSTONE) : st(Blocks.BLACK_CONCRETE);
    }

    /** Ruleta de 37 casillas: verde el cero, rojo/negro alternados; anillo exterior dorado. */
    static BlockState wheelAt(double dx, double dz, double rr) {
        if (rr < 5.5) {
            double a = Math.atan2(dz, dx);
            return rr < 2.2 || (int) Math.floor((a + Math.PI) / (Math.PI / 4)) % 2 == 0 ? st(Blocks.GOLD_BLOCK) : st(Blocks.BLACK_CONCRETE);
        }
        if (rr < 7.0) {
            return rr < 6.2 ? st(Blocks.NETHER_BRICKS) : st(Blocks.GOLD_BLOCK);
        }
        if (rr < 27.5) {
            int k = (int) Math.floor((Math.atan2(dz, dx) + Math.PI) / (Math.PI * 2) * 37) % 37;
            if (k == 0) {
                return st(Blocks.GREEN_CONCRETE);
            }
            return k % 2 == 1 ? st(Blocks.RED_CONCRETE) : st(Blocks.BLACK_CONCRETE);
        }
        if (rr < 29.0) {
            return st(Blocks.GOLD_BLOCK);
        }
        if (rr < 32.5) {
            int k = (int) Math.floor((Math.atan2(dz, dx) + Math.PI) / (Math.PI * 2) * 37) % 37;
            return k == 0 ? st(Blocks.GREEN_TERRACOTTA) : k % 2 == 1 ? st(Blocks.RED_TERRACOTTA) : st(Blocks.BLACKSTONE);
        }
        return rr < 33.5 ? st(Blocks.GOLD_BLOCK) : st(Blocks.POLISHED_BLACKSTONE);
    }

    // ------------------------------------------------------------ plan
    static void plan(DungeonBuilder.Job j) {
        final W w = new W(j.lv, j.cx);
        final int cx = j.cx;
        j.by = BY;
        j.in.spawn = new BlockPos(cx, BY, Z_SPAWN);
        j.in.floorY = FLOOR;
        j.in.arenaCenter = new BlockPos(cx, BY, ZA);
        j.in.arenaR = ARENA_R;

        // ---------- piso por tiras
        for (int z0 = Z_FRONT; z0 <= Z_BACK; z0 += 8) {
            final int za = z0;
            task(j, () -> {
                for (int z = za; z < Math.min(za + 8, Z_BACK + 1); z++) {
                    for (int x = cx - HW - 1; x <= cx + HW + 1; x++) {
                        w.p(x, FLOOR - 2, z, st(Blocks.DEEPSLATE));
                        w.p(x, FLOOR - 1, z, st(Blocks.DEEPSLATE));
                        w.p(x, FLOOR, z, floorAt(cx, x, z));
                    }
                }
            });
        }
        // ---------- muros, techo y columnas
        for (int z0 = Z_FRONT; z0 <= Z_BACK; z0 += 6) {
            final int za = z0;
            task(j, () -> shellStrip(w, cx, za, Math.min(za + 5, Z_BACK)));
        }
        task(j, () -> arch(w, cx));
        // ---------- luz invisible uniforme
        task(j, () -> {
            for (int z = 8; z < Z_BACK; z += 9) {
                for (int x = cx - HW + 6; x <= cx + HW - 6; x += 12) {
                    int top = z >= RIB[3] ? TH : H;
                    w.p(x, BY + top - 5, z, light(z >= RIB[3] ? 12 : 13));
                    w.p(x, BY + 6, z + 4, light(z >= RIB[3] ? 11 : 12));
                }
            }
        });
        // luz invisible baja en rejilla de 5 x 5 (la luz decae 1 por bloque: arriba no llega al suelo)
        for (int z0 = Z_FRONT + 1; z0 < Z_BACK; z0 += 40) {
            final int za = z0;
            task(j, () -> {
                for (int z = za; z < Math.min(za + 40, Z_BACK); z += 5) {
                    for (int x = cx - HW + 2; x <= cx + HW - 2; x += 5) {
                        w.p(x, BY + 1, z, light(z >= RIB[3] ? 12 : 14));
                    }
                }
            });
        }
        // ---------- vestíbulo
        task(j, () -> lobby(w, cx));
        // ---------- zonas y estaciones
        for (int zone = 1; zone <= 3; zone++) {
            final int zn = zone;
            task(j, () -> zoneDecor(w, cx, zn, j));
        }
        task(j, () -> {
            for (int[] s : STATIONS) {
                station(w, cx, s[1], cx + s[2], s[3]);
            }
        });
        // ---------- cintas
        for (int i = 0; i < RIB.length; i++) {
            final int k = i;
            task(j, () -> ribbon(w, cx, RIB[k]));
            DungeonData.Room r = DungeonBuilder.addRoom(j, DungeonData.T_COMBAT, cx - GATE_HALF, BY, RIB[i], cx + GATE_HALF, BY + 1, RIB[i]);
            r.gates.add(new int[]{cx - GATE_HALF, BY, RIB[i], cx + GATE_HALF, BY, RIB[i]});
        }
        // ---------- salón del trono
        task(j, () -> throne(w, cx));
        task(j, () -> throneDecor(w, cx));
        // ---------- PNJ y letreros
        task(j, () -> CasinoManager.populate(j.lv, j.in, cx));
        // la construcción solo "termina" cuando se vacía la cola
    }

    // ------------------------------------------------------------ casco
    private static void shellStrip(W w, int cx, int za, int zb) {
        for (int z = za; z <= zb; z++) {
            boolean throneRoom = z >= RIB[3];
            int hgt = throneRoom ? TH : H;
            for (int x = cx - HW - 1; x <= cx + HW + 1; x++) {
                // techo artesonado
                boolean wallX = x == cx - HW - 1 || x == cx + HW + 1;
                BlockState ceil;
                int dx = x - cx;
                if ((z % 6 == 0) || (dx % 8 == 0)) {
                    ceil = (z % 6 == 0 && dx % 8 == 0) ? st(Blocks.GOLD_BLOCK) : st(Blocks.RED_NETHER_BRICKS);
                } else {
                    ceil = st(Blocks.BLACKSTONE);
                }
                w.p(x, BY + hgt, z, ceil);
                if (!wallX && z % 6 != 0 && dx % 8 != 0 && (z % 3 == 0)) {
                    w.p(x, BY + hgt - 1, z, st(Blocks.GLOWSTONE));
                }
                // aire interior
                if (!wallX) {
                    for (int y = BY; y < BY + hgt; y++) {
                        if (z == Z_FRONT || z == Z_BACK) {
                            continue;
                        }
                        w.p(x, y, z, AIR);
                    }
                }
            }
            // muros laterales
            for (int side : new int[]{-1, 1}) {
                int wx = cx + side * (HW + 1);
                for (int y = BY; y < BY + hgt; y++) {
                    w.p(wx, y, z, wallBlock(y - BY, z, hgt));
                }
                // pilastra dorada cada 12
                if (z % 12 == 4) {
                    for (int y = BY; y < BY + hgt; y++) {
                        int h = y - BY;
                        BlockState pil = h % 7 == 6 ? st(Blocks.GOLD_BLOCK) : st(Blocks.POLISHED_BLACKSTONE);
                        w.p(wx - side, y, z, pil);
                        w.p(wx - side, y, z + 1, pil);
                    }
                    w.p(wx - side * 2, BY + 6, z, lantern(false).setValue(LanternBlock.HANGING, false));
                }
            }
            // sala de ventanas ciegas / apliques: faroles en la pared
            if (z % 12 == 10) {
                for (int side : new int[]{-1, 1}) {
                    w.p(cx + side * HW, BY + 9, z, lantern(false));
                    w.p(cx + side * HW, BY + 8, z, st(Blocks.GOLD_BLOCK));
                }
            }
        }
        // muros de fondo y de entrada
        for (int z : new int[]{Z_FRONT, Z_BACK}) {
            if (z < za || z > zb) {
                continue;
            }
            int hgt = z == Z_BACK ? TH : H;
            for (int x = cx - HW - 1; x <= cx + HW + 1; x++) {
                for (int y = BY; y < BY + hgt; y++) {
                    w.p(x, y, z, wallBlock(y - BY, x - cx, hgt));
                }
            }
        }
    }

    /** Papel tapiz: zócalo de madera oscura con línea dorada, rayas rojas y negras, cornisa dorada. */
    private static BlockState wallBlock(int h, int along, int hgt) {
        if (h < 3) {
            return st(Blocks.DARK_OAK_PLANKS);
        }
        if (h == 3) {
            return st(Blocks.GOLD_BLOCK);
        }
        if (h >= hgt - 2) {
            return h == hgt - 2 ? st(Blocks.GOLD_BLOCK) : st(Blocks.BLACKSTONE);
        }
        int k = Math.floorMod(along, 6);
        if (k == 0 || k == 3) {
            return st(Blocks.BLACK_CONCRETE);
        }
        return (h % 5 == 2 && k == 1) ? st(Blocks.NETHER_BRICKS) : st(Blocks.RED_NETHER_BRICKS);
    }

    /** Gran pórtico entre la zona 3 y el Salón del Trono (el techo sube de 28 a 56). */
    private static void arch(W w, int cx) {
        int z = RIB[3] + 1;
        for (int dz = 0; dz < 3; dz++) {
            for (int x = cx - HW; x <= cx + HW; x++) {
                int dx = x - cx;
                for (int y = BY + H; y < BY + TH; y++) {
                    // ventana arqueada central
                    double ay = (y - (BY + H)) / 26.0;
                    boolean open = Math.abs(dx) < 36 - ay * 18 * 0 && y < BY + H + 18 && Math.abs(dx) < Math.sqrt(Math.max(0, 1 - Math.pow((y - (BY + H) - 2) / 18.0, 2))) * 38;
                    if (open && dz < 3) {
                        continue;
                    }
                    w.p(x, y, z + dz, y == BY + H || y == BY + TH - 1 || dx % 6 == 0 ? st(Blocks.GOLD_BLOCK) : st(Blocks.RED_NETHER_BRICKS));
                }
            }
        }
    }

    // ------------------------------------------------------------ vestíbulo
    private static void lobby(W w, int cx) {
        // portal de salida: arco rojo y dorado en el muro frontal
        int z = Z_FRONT + 1;
        for (int y = 0; y <= 9; y++) {
            for (int dx = -4; dx <= 4; dx++) {
                boolean frame = Math.abs(dx) == 4 || y == 9 || (y == 8 && Math.abs(dx) >= 3);
                if (frame) {
                    w.p(cx + dx, BY + y, z, y % 3 == 0 ? st(Blocks.GOLD_BLOCK) : st(Blocks.POLISHED_BLACKSTONE));
                    w.p(cx + dx, BY + y, z + 1, st(Blocks.RED_NETHER_BRICKS));
                } else if (y < 8) {
                    w.p(cx + dx, BY + y, z, st(ModBlocks.DUNGEON_PORTAL.get()).setValue(DungeonPortalBlock.THEME, 4));
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            w.p(cx + dx, BY + 10, z, st(Blocks.GOLD_BLOCK));
            w.p(cx + dx, BY + 11, z, dx == 0 ? st(Blocks.RED_CONCRETE) : st(Blocks.BLACK_CONCRETE));
        }
        w.p(cx, BY + 12, z, lantern(false));
        // mostrador del cajero (media luna de madera oscura y oro) + estantes con fichas
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -2; dz <= 1; dz++) {
                double d = Math.hypot(dx / 9.0 * 1.0, dz / 3.0);
                if (dz == -2 && Math.abs(dx) < 8) {
                    w.p(cx + dx, BY, CASHIER_Z + dz, st(Blocks.DARK_OAK_PLANKS));
                    w.p(cx + dx, BY + 1, CASHIER_Z + dz, Math.abs(dx) % 3 == 0 ? st(Blocks.GOLD_BLOCK) : slab(Blocks.DARK_OAK_SLAB, false));
                }
            }
        }
        for (int dx = -9; dx <= 9; dx += 2) {
            w.p(cx + dx, BY, CASHIER_Z + 3, st(Blocks.GOLD_BLOCK));
        }
        // tarima del cajero detrás del mostrador (así asoma por encima)
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -1; dz <= 2; dz++) {
                w.p(cx + dx, BY, CASHIER_Z + dz, dz == -1 && Math.abs(dx) < 4 ? st(Blocks.GOLD_BLOCK) : st(Blocks.RED_CONCRETE));
            }
        }
        // estatuas: dados dorados gigantes a los lados de la entrada
        for (int side : new int[]{-1, 1}) {
            die(w, cx + side * 14, Z_FRONT + 4, 4, true);
            chipStack(w, cx + side * 22, Z_FRONT + 6, 2, 6);
        }
        // alfombra redonda de bienvenida
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 9.4 && Math.abs(dx) > 5) {
                    w.p(cx + dx, FLOOR, CASHIER_Z + 9 + dz, d > 8.2 ? st(Blocks.GOLD_BLOCK) : d > 7.0 ? st(Blocks.BLACK_CONCRETE) : st(Blocks.RED_WOOL));
                }
            }
        }
        // lámparas de araña
        for (int z0 : new int[]{14, 30, 42}) {
            chandelier(w, cx, BY + H - 1, z0, 4);
        }
    }

    // ------------------------------------------------------------ zonas
    private static void zoneDecor(W w, int cx, int zone, DungeonBuilder.Job j) {
        int z0 = RIB[zone - 1] + 1, z1 = RIB[zone] - 1;
        int zc = (z0 + z1) / 2;
        // lámparas de araña en el eje y sobre las estaciones
        for (int z = z0 + 10; z < z1 - 4; z += 20) {
            chandelier(w, cx, BY + H - 1, z, 6);
        }
        for (int[] s : STATIONS) {
            if (s[0] == zone) {
                chandelier(w, cx + s[2], BY + H - 1, s[3], 3);
                // alfombra redonda bajo la estación
                for (int dx = -9; dx <= 9; dx++) {
                    for (int dz = -9; dz <= 9; dz++) {
                        double d = Math.hypot(dx, dz);
                        if (d <= 9.4 && Math.abs(cx + s[2] + dx - cx) > 5) {
                            w.p(cx + s[2] + dx, FLOOR, s[3] + dz, d > 8.6 ? st(Blocks.GOLD_BLOCK) : d > 7.4 ? st(Blocks.BLACK_CONCRETE) : d > 6.9 ? st(Blocks.GOLD_BLOCK) : st(Blocks.RED_WOOL));
                        }
                    }
                }
            }
        }
        // bancos de tragamonedas decorativos contra las paredes
        for (int side : new int[]{-1, 1}) {
            for (int z = z0 + 4; z <= z1 - 8; z += 12) {
                slotBank(w, cx + side * (HW - 1), z, side, 5, zone);
            }
        }
        // ruletas y mesas decorativas junto a las columnas del fondo de la zona
        for (int side : new int[]{-1, 1}) {
            decoTable(w, cx + side * 20, z1 - 9, zone);
        }
    }

    /** Fila de tragamonedas pegadas a la pared (decorativas, con pantallas luminosas). */
    private static void slotBank(W w, int wallX, int z, int side, int n, int zone) {
        Block[] glass = {Blocks.LIME_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS, Blocks.MAGENTA_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS};
        int inward = -side;
        for (int i = 0; i < n; i++) {
            int zz = z + i * 2;
            int fx = wallX;
            // cuerpo
            w.p(fx, BY, zz, st(Blocks.BLACK_CONCRETE));
            w.p(fx + inward, BY, zz, st(Blocks.BLACK_CONCRETE));
            w.p(fx, BY + 1, zz, st(Blocks.RED_CONCRETE));
            w.p(fx + inward, BY + 1, zz, stair(Blocks.RED_NETHER_BRICK_STAIRS, side < 0 ? Direction.WEST : Direction.EAST, false));
            w.p(fx, BY + 2, zz, st(Blocks.BLACK_CONCRETE));
            w.p(fx + inward, BY + 2, zz, glassState(glass[(i + zone) % glass.length]));
            w.p(fx, BY + 3, zz, st(Blocks.GLOWSTONE));
            w.p(fx + inward, BY + 3, zz, glassState(glass[(i + zone + 2) % glass.length]));
            w.p(fx, BY + 4, zz, st(Blocks.GOLD_BLOCK));
            w.p(fx + inward, BY + 4, zz, st(Blocks.BLACK_CONCRETE));
            // taburete
            w.p(fx + inward * 2, BY, zz, slab(Blocks.DARK_OAK_SLAB, false));
        }
    }

    private static BlockState glassState(Block b) {
        return b.defaultBlockState();
    }

    /** Mesa decorativa de ruleta / póker (no interactiva). */
    private static void decoTable(W w, int x0, int z0, int zone) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean rim = Math.abs(dx) == 4 || Math.abs(dz) == 2;
                w.p(x0 + dx, BY, z0 + dz, rim ? st(Blocks.DARK_OAK_PLANKS) : zone == 2 ? st(Blocks.GREEN_WOOL) : st(Blocks.RED_WOOL));
            }
        }
        // rueda: disco dorado y canica en un extremo
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                w.p(x0 - 3 + dx, BY, z0 + dz, (dx + dz) % 2 == 0 ? st(Blocks.RED_CONCRETE) : st(Blocks.BLACK_CONCRETE));
            }
        }
        w.p(x0 - 3, BY, z0, st(Blocks.GOLD_BLOCK));
        for (int dx = 0; dx <= 3; dx++) {
            w.p(x0 + dx, BY + 1, z0, dx % 2 == 0 ? st(Blocks.RED_CARPET) : st(Blocks.BLACK_CARPET));
        }
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                w.p(x0 + dx, BY + 1, z0 + dz, Blocks.BARRIER.defaultBlockState());
            }
        }
        for (int dx : new int[]{-4, 4}) {
            for (int dz : new int[]{-2, 2}) {
                w.p(x0 + dx, BY + 1, z0 + dz, lantern(false));
            }
        }
    }

    // ------------------------------------------------------------ estaciones (mesas de juego)
    /** Construye la mesa de la estación: la media luna de blackjack, la mesa de ruleta o el nicho de la tragamonedas. */
    private static void station(W w, int cx, int game, int sx, int sz) {
        if (game == 0 || game == 3) {
            boolean vip = game == 3;
            BlockState felt = vip ? st(Blocks.PURPLE_WOOL) : st(Blocks.RED_WOOL);
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 1; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > 5.2) {
                        continue;
                    }
                    boolean rim = d > 4.1;
                    w.p(sx + dx, BY, sz + dz, rim ? st(vip ? Blocks.CRIMSON_PLANKS : Blocks.DARK_OAK_PLANKS) : felt);
                    w.p(sx + dx, BY + 1, sz + dz, Blocks.BARRIER.defaultBlockState());
                    if (d > 4.9) {
                        w.p(sx + dx, BY - 1, sz + dz, st(Blocks.GOLD_BLOCK));
                    }
                }
            }
            // línea dorada en el borde recto y marcas de apuesta
            for (int dx = -4; dx <= 4; dx++) {
                w.p(sx + dx, BY, sz + 1, st(Blocks.GOLD_BLOCK));
            }
            for (int a = 0; a < 5; a++) {
                double ang = Math.PI + (a + 0.5) * Math.PI / 5;
                int px = sx + (int) Math.round(Math.cos(ang) * 2.9), pz = sz - (int) Math.round(Math.sin(ang) * -2.9) + 0;
                w.p(px, BY, sz - Math.abs((int) Math.round(Math.sin(ang) * 2.9)), vip ? st(Blocks.GOLD_BLOCK) : st(Blocks.BLACK_CONCRETE));
            }
            // plataforma del crupier y respaldo
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = 2; dz <= 4; dz++) {
                    w.p(sx + dx, FLOOR, sz + dz, st(vip ? Blocks.PURPLE_CONCRETE : Blocks.RED_CONCRETE));
                }
                w.p(sx + dx, BY, sz + 5, st(Blocks.DARK_OAK_PLANKS));
                w.p(sx + dx, BY + 1, sz + 5, slab(Blocks.DARK_OAK_SLAB, false));
            }
            for (int dx : new int[]{-3, 3}) {
                for (int y = 0; y < 5; y++) {
                    w.p(sx + dx, BY + y, sz + 5, y == 4 ? lantern(false).setValue(LanternBlock.HANGING, false) : st(Blocks.POLISHED_BLACKSTONE_BRICK_WALL));
                }
            }
        } else if (game == 1) {
            // mesa de ruleta: tablero largo con rueda dorada y casillas
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -3; dz <= 1; dz++) {
                    boolean rim = Math.abs(dx) == 6 || dz == -3;
                    w.p(sx + dx, BY, sz + dz, rim ? st(Blocks.DARK_OAK_PLANKS) : st(Blocks.GREEN_WOOL));
                    w.p(sx + dx, BY + 1, sz + dz, Blocks.BARRIER.defaultBlockState());
                }
            }
            for (int dx = -5; dx <= 0; dx++) {
                int k = dx + 5;
                w.p(sx + dx, BY, sz - 2, k == 0 ? st(Blocks.GREEN_CONCRETE) : k % 2 == 1 ? st(Blocks.RED_CONCRETE) : st(Blocks.BLACK_CONCRETE));
                w.p(sx + dx, BY, sz - 1, k % 2 == 1 ? st(Blocks.BLACK_CONCRETE) : st(Blocks.RED_CONCRETE));
            }
            // rueda hundida (disco de 5x5 rojo/negro con borde dorado)
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d <= 2.6) {
                        w.p(sx + 3 + dx, BY, sz - 1 + dz, d < 0.6 ? st(Blocks.GOLD_BLOCK) : d > 2.0 ? st(Blocks.GOLD_BLOCK) : (dx + dz) % 2 == 0 ? st(Blocks.RED_CONCRETE) : st(Blocks.BLACK_CONCRETE));
                    }
                }
            }
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = 2; dz <= 4; dz++) {
                    w.p(sx + dx, FLOOR, sz + dz, st(Blocks.GREEN_CONCRETE));
                }
                w.p(sx + dx, BY, sz + 5, st(Blocks.DARK_OAK_PLANKS));
            }
            for (int dx : new int[]{-3, 3}) {
                for (int y = 0; y < 5; y++) {
                    w.p(sx + dx, BY + y, sz + 5, y == 4 ? lantern(false) : st(Blocks.POLISHED_BLACKSTONE_BRICK_WALL));
                }
            }
        } else {
            // nicho de la tragamonedas viviente: pedestal dorado y marco de luz
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -1; dz <= 2; dz++) {
                    w.p(sx + dx, FLOOR, sz + dz, (dx + dz) % 2 == 0 ? st(Blocks.GOLD_BLOCK) : st(Blocks.RED_CONCRETE));
                }
            }
            for (int dx : new int[]{-3, 3}) {
                for (int y = 0; y < 6; y++) {
                    w.p(sx + dx, BY + y, sz + 1, y == 5 ? lantern(false) : st(y % 2 == 0 ? Blocks.GOLD_BLOCK : Blocks.POLISHED_BLACKSTONE));
                }
            }
            for (int dx = -3; dx <= 3; dx++) {
                w.p(sx + dx, BY + 6, sz + 1, st(dx % 2 == 0 ? Blocks.GOLD_BLOCK : Blocks.RED_CONCRETE));
            }
        }
    }

    // ------------------------------------------------------------ cintas
    private static void ribbon(W w, int cx, int z) {
        CintaBlock cinta = (CintaBlock) ModBlocks.CINTA.get();
        int x0 = cx - HW;
        for (int x = x0; x <= cx + HW; x++) {
            int u = x - x0;
            boolean post = u % 2 == 0;
            if (post) {
                w.p(x, BY, z, cinta.post(false, u < 2 * HW, false, u > 0));
            } else {
                w.p(x, BY, z, cinta.rope(true));
            }
        }
    }

    /** Restaura el suelo del salón del trono tras el combate (el suelo se voltea y se daña durante la pelea). */
    static void restoreThroneRoom(ServerLevel lv, int cx) {
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int z = RIB[3] + 1; z < Z_BACK; z++) {
            for (int x = cx - HW; x <= cx + HW; x++) {
                BlockState want = floorAt(cx, x, z);
                mp.set(x, FLOOR, z);
                if (lv.getBlockState(mp) != want) {
                    lv.setBlock(mp, want, 2 | 16 | 32);
                }
            }
        }
    }

    /** Abre o cierra la cinta de la zona k (0..3): quita/pone postes y cuerdas del paso central y actualiza los postes vecinos. */
    static void setGate(ServerLevel lv, int cx, int k, boolean closed) {
        CintaBlock cinta = (CintaBlock) ModBlocks.CINTA.get();
        int z = RIB[k];
        int x0 = cx - HW;
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int x = cx - GATE_HALF; x <= cx + GATE_HALF; x++) {
            int u = x - x0;
            BlockState s = !closed ? AIR : u % 2 == 0 ? cinta.post(false, true, false, true) : cinta.rope(true);
            lv.setBlock(mp.set(x, BY, z), s, 2 | 16 | 32);
        }
        // postes que flanquean el paso
        int ul = cx - GATE_HALF - 1 - x0, ur = cx + GATE_HALF + 1 - x0;
        lv.setBlock(mp.set(x0 + ul, BY, z), cinta.post(false, closed, false, true), 2 | 16 | 32);
        lv.setBlock(mp.set(x0 + ur, BY, z), cinta.post(false, true, false, closed), 2 | 16 | 32);
    }

    // ------------------------------------------------------------ objetos grandes
    static void chandelier(W w, int x, int topY, int z, int r) {
        for (int y = topY; y >= topY - 5; y--) {
            w.p(x, y, z, st(Blocks.CHAIN));
        }
        int ay = topY - 6;
        w.p(x, ay, z, st(Blocks.GOLD_BLOCK));
        for (int d = 1; d <= r; d++) {
            for (int[] dir : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                w.p(x + dir[0] * d, ay, z + dir[1] * d, d == r ? st(Blocks.GOLD_BLOCK) : st(Blocks.IRON_BARS));
                if (d == r) {
                    w.p(x + dir[0] * d, ay - 1, z + dir[1] * d, lantern(true));
                    w.p(x + dir[0] * d, ay + 1, z + dir[1] * d, st(Blocks.CANDLE).setValue(net.minecraft.world.level.block.CandleBlock.LIT, true));
                }
            }
        }
        w.p(x, ay - 1, z, lantern(true));
        w.p(x, ay - 2, z, st(Blocks.AMETHYST_CLUSTER).setValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING, Direction.DOWN));
        int r2 = Math.max(2, r / 2);
        for (int[] dir : new int[][]{{1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) {
            w.p(x + dir[0] * r2, ay - 1, z + dir[1] * r2, lantern(true));
            w.p(x + dir[0] * r2, ay, z + dir[1] * r2, st(Blocks.IRON_BARS));
        }
    }

    /** Dado gigante: cubo de cuarzo con puntos rojos (solo la cara visible hacia -Z, +X y -X y arriba). */
    static void die(W w, int x, int z, int s, boolean gold) {
        BlockState body = gold ? st(Blocks.GOLD_BLOCK) : st(Blocks.SMOOTH_QUARTZ);
        BlockState pip = st(Blocks.RED_CONCRETE);
        w.fill(x - s / 2, BY, z - s / 2, x + s / 2, BY + s, z + s / 2, body);
        // cara -Z: cinco
        int fz = z - s / 2;
        int c = BY + s / 2;
        for (int[] p : new int[][]{{0, 0}, {-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
            w.p(x + p[0] * (s / 2 - 1), c + p[1] * (s / 2 - 1), fz, pip);
        }
    }

    /** Pila de fichas: cilindro de discos de colores. */
    static void chipStack(W w, int x, int z, int r, int h) {
        Block[] cols = {Blocks.RED_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.BLACK_CONCRETE, Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.BLACK_CONCRETE};
        for (int y = 0; y < h; y++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.hypot(dx, dz) <= r + 0.4) {
                        boolean edge = Math.hypot(dx, dz) > r - 0.6;
                        w.p(x + dx, BY + y, z + dz, edge && y % 2 == 0 ? st(Blocks.WHITE_CONCRETE) : st(cols[y % cols.length]));
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------ salón del trono
    private static void throne(W w, int cx) {
        // tarima de tres escalones (mármol rojo y oro)
        for (int step = 0; step < 3; step++) {
            int zf = Z_DAIS + step * 4;
            int hw = 36 - step * 4;
            for (int z = zf; z <= Z_BACK - 1; z++) {
                for (int dx = -hw; dx <= hw; dx++) {
                    int top = BY + step;
                    for (int y = FLOOR; y <= top; y++) {
                        BlockState b = (y == top) ? ((dx + z) % 2 == 0 ? st(Blocks.RED_NETHER_BRICKS) : st(Blocks.NETHER_BRICKS)) : st(Blocks.POLISHED_BLACKSTONE);
                        if (y == top && (z == zf || Math.abs(dx) == hw)) {
                            b = st(Blocks.GOLD_BLOCK);
                        }
                        w.p(cx + dx, y, z, b);
                    }
                }
            }
        }
        int ty = BY + 3;
        // trono: asiento acolchado, brazos dorados, respaldo gigantesco
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = 0; dz <= 9; dz++) {
                int z = Z_THRONE - 6 + dz;
                int h = 1 + (Math.abs(dx) >= 6 ? 3 : 0);
                for (int y = 0; y < h; y++) {
                    w.p(cx + dx, ty + y, z, Math.abs(dx) >= 6 ? st(y == h - 1 ? Blocks.GOLD_BLOCK : Blocks.RED_WOOL) : st(Blocks.RED_WOOL));
                }
            }
        }
        for (int y = 0; y < 44; y++) {
            double half = y < 30 ? 9 : 9 * Math.max(0.0, 1 - (y - 30) / 14.0);
            int ih = (int) Math.round(half);
            for (int dx = -ih; dx <= ih; dx++) {
                boolean border = Math.abs(dx) >= ih - 1 || y >= 43 || y < 1;
                BlockState b = border ? st(Blocks.GOLD_BLOCK) : ((dx + y) % 6 == 0 ? st(Blocks.NETHER_BRICKS) : st(Blocks.RED_WOOL));
                w.p(cx + dx, ty + y, Z_THRONE + 3, b);
                w.p(cx + dx, ty + y, Z_THRONE + 4, st(Blocks.RED_NETHER_BRICKS));
            }
        }
        // rueda de ruleta gigante tras el trono (decoración)
        int wy = ty + 26;
        for (int dx = -9; dx <= 9; dx++) {
            for (int dy = -9; dy <= 9; dy++) {
                double d = Math.hypot(dx, dy);
                if (d > 9.4) {
                    continue;
                }
                BlockState b;
                if (d > 8.2) {
                    b = st(Blocks.GOLD_BLOCK);
                } else if (d < 2.0) {
                    b = st(Blocks.GOLD_BLOCK);
                } else {
                    int k = (int) Math.floor((Math.atan2(dy, dx) + Math.PI) / (Math.PI * 2) * 37) % 37;
                    b = k == 0 ? st(Blocks.GREEN_CONCRETE) : k % 2 == 1 ? st(Blocks.RED_CONCRETE) : st(Blocks.BLACK_CONCRETE);
                }
                w.p(cx + dx, wy + dy, Z_THRONE + 2, b);
            }
        }
    }

    private static void throneDecor(W w, int cx) {
        // cortinas rojas colgando del techo en el muro de fondo
        for (int side : new int[]{-1, 1}) {
            for (int dx = 14; dx <= 42; dx++) {
                int fold = (dx % 3 == 0) ? 0 : 1;
                for (int y = BY + 2; y < BY + TH - 2; y++) {
                    w.p(cx + side * dx, y, Z_BACK - 1 - fold, st(y > BY + TH - 8 ? Blocks.GOLD_BLOCK : Blocks.RED_WOOL));
                }
            }
        }
        // pilas de fichas y dados a los lados del trono
        for (int side : new int[]{-1, 1}) {
            chipStack(w, cx + side * 26, Z_THRONE - 2, 4, 14);
            chipStack(w, cx + side * 34, Z_THRONE - 8, 3, 9);
            die(w, cx + side * 20, Z_THRONE - 14, 6, side > 0);
        }
        // columnas doradas del salón del trono y candelabros gigantes
        for (int side : new int[]{-1, 1}) {
            for (int z = RIB[3] + 12; z < Z_DAIS - 6; z += 16) {
                for (int y = BY; y < BY + TH - 1; y++) {
                    int h = y - BY;
                    BlockState b = h % 9 == 8 ? st(Blocks.GOLD_BLOCK) : h % 9 == 0 ? st(Blocks.CHISELED_POLISHED_BLACKSTONE) : st(Blocks.POLISHED_BLACKSTONE);
                    w.fill(cx + side * (HW - 4) - 1, y, z - 1, cx + side * (HW - 4) + 1, y, z + 1, b);
                }
            }
        }
        chandelier(w, cx, BY + TH - 1, ZA, 10);
        chandelier(w, cx, BY + TH - 1, Z_THRONE - 18, 8);
        for (int z = RIB[3] + 10; z < Z_DAIS - 4; z += 18) {
            chandelier(w, cx - 24, BY + TH - 1, z, 5);
            chandelier(w, cx + 24, BY + TH - 1, z, 5);
        }
    }

    static List<int[]> stationList() {
        List<int[]> l = new ArrayList<>();
        for (int[] s : STATIONS) {
            l.add(s);
        }
        return l;
    }
}
