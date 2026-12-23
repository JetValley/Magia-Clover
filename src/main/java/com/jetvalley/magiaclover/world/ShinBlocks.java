package com.jetvalley.magiaclover.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Primitivas de construcción de la mazmorra Shinjuku: bloques, cajas, edificios de la ciudad y mobiliario urbano. */
final class ShinBlocks {
    static final int BY = 64;
    static final int GROUND = BY - 1;
    static final BlockState AIR = Blocks.AIR.defaultBlockState();

    static final Block[] CONC = {Blocks.WHITE_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.YELLOW_CONCRETE,
            Blocks.LIME_CONCRETE, Blocks.PINK_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.PURPLE_CONCRETE,
            Blocks.BLUE_CONCRETE, Blocks.BROWN_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.RED_CONCRETE, Blocks.BLACK_CONCRETE};
    static final Block[] NEON = {Blocks.SEA_LANTERN, Blocks.OCHRE_FROGLIGHT, Blocks.PEARLESCENT_FROGLIGHT, Blocks.VERDANT_FROGLIGHT, Blocks.CRYING_OBSIDIAN,
            Blocks.SHROOMLIGHT, Blocks.GLOWSTONE, Blocks.REDSTONE_LAMP};

    final ServerLevel lv;
    final RandomSource r;
    final int cx;
    private final BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();

    ShinBlocks(ServerLevel lv, RandomSource r, int cx) {
        this.lv = lv;
        this.r = r;
        this.cx = cx;
    }

    static BlockState st(Block b) {
        return b.defaultBlockState();
    }

    void p(int x, int y, int z, BlockState s) {
        lv.setBlock(mp.set(x, y, z), s, 2 | 16 | 32);
    }

    BlockState get(int x, int y, int z) {
        return lv.getBlockState(mp.set(x, y, z));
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

    /** Solo las caras exteriores de una caja (cascarón). */
    void shell(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int y = y1; y <= y2; y++) {
            for (int x = x1; x <= x2; x++) {
                for (int z = z1; z <= z2; z++) {
                    if (x == x1 || x == x2 || y == y1 || y == y2 || z == z1 || z == z2) {
                        p(x, y, z, s);
                    }
                }
            }
        }
    }

    void sphereAir(int cx0, int cy, int cz, double rad) {
        int R = (int) Math.ceil(rad);
        for (int dx = -R; dx <= R; dx++) {
            for (int dy = -R; dy <= R; dy++) {
                for (int dz = -R; dz <= R; dz++) {
                    double d = Math.sqrt(dx * dx + dy * dy * 1.3 + dz * dz) + r.nextDouble() * 0.9;
                    if (d <= rad && cy + dy > BY + 2) {
                        p(cx0 + dx, cy + dy, cz + dz, AIR);
                    }
                }
            }
        }
    }

    static BlockState stairs(Block b, Direction up, boolean top) {
        return b.defaultBlockState().setValue(StairBlock.FACING, up).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    static BlockState slab(Block b, boolean top) {
        return b.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    static BlockState conc(int i) {
        return CONC[Math.floorMod(i, CONC.length)].defaultBlockState();
    }

    // ------------------------------------------------------------------ suelo y calles
    /** Asfalto con parches, líneas y alcantarillas. */
    BlockState asphalt(int x, int z) {
        int h = (x * 73856093) ^ (z * 19349663);
        h = Math.floorMod(h, 100);
        if (h < 10) {
            return st(Blocks.BLACK_CONCRETE);
        }
        if (h < 14) {
            return st(Blocks.GRAY_CONCRETE_POWDER);
        }
        return st(Blocks.GRAY_CONCRETE);
    }

    BlockState sidewalk(int x, int z) {
        int h = Math.floorMod((x * 31) ^ (z * 17), 7);
        return h == 0 ? st(Blocks.POLISHED_ANDESITE) : ((x + z) % 4 == 0 ? st(Blocks.LIGHT_GRAY_CONCRETE) : st(Blocks.LIGHT_GRAY_CONCRETE_POWDER));
    }

    /** Una calle recta a lo largo de +Z: asfalto, líneas discontinuas centrales y bordes, aceras. */
    void street(int zA, int zB, int half, int walk) {
        for (int z = zA; z <= zB; z++) {
            for (int dx = -half - walk; dx <= half + walk; dx++) {
                int x = cx + dx;
                if (Math.abs(dx) <= half) {
                    BlockState s = asphalt(x, z);
                    if (dx == 0 && z % 8 < 4) {
                        s = st(Blocks.YELLOW_CONCRETE);
                    } else if ((Math.abs(dx) == half - 1) && z % 2 == 0) {
                        s = st(Blocks.WHITE_CONCRETE);
                    } else if (Math.abs(dx) == half) {
                        s = st(Blocks.SMOOTH_STONE);
                    }
                    p(x, GROUND, z, s);
                } else {
                    p(x, GROUND, z, Math.abs(dx) == half + 1 ? st(Blocks.STONE_BRICKS) : sidewalk(x, z));
                }
            }
        }
    }

    void crosswalk(int z, int half, int len) {
        for (int dx = -half + 1; dx <= half - 1; dx++) {
            for (int k = 0; k < len; k++) {
                p(cx + dx, GROUND, z + k, (dx % 2 == 0) ? st(Blocks.WHITE_CONCRETE) : asphalt(cx + dx, z + k));
            }
        }
    }

    // ------------------------------------------------------------------ mobiliario urbano
    void lamp(int x, int z, int dir) {
        for (int y = 0; y < 7; y++) {
            p(x, BY + y, z, st(Blocks.POLISHED_BLACKSTONE_WALL));
        }
        for (int k = 1; k <= 3; k++) {
            p(x + dir * k, BY + 7, z, st(Blocks.POLISHED_BLACKSTONE_SLAB));
        }
        p(x + dir * 3, BY + 6, z, st(Blocks.SEA_LANTERN));
        p(x + dir * 2, BY + 6, z, st(Blocks.LANTERN));
    }

    void pole(int x, int z) {
        for (int y = 0; y < 10; y++) {
            p(x, BY + y, z, st(Blocks.DARK_OAK_LOG));
        }
        for (int dx = -2; dx <= 2; dx++) {
            p(x + dx, BY + 9, z, Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X));
        }
        p(x, BY + 10, z, st(Blocks.LIGHTNING_ROD));
        p(x - 2, BY + 10, z, st(Blocks.LIGHTNING_ROD));
        p(x + 2, BY + 10, z, st(Blocks.LIGHTNING_ROD));
        // transformador
        p(x + 1, BY + 6, z, st(Blocks.GRAY_CONCRETE));
        p(x + 1, BY + 7, z, st(Blocks.GRAY_CONCRETE));
    }

    /** Cables entre dos postes de la misma acera (cadenas horizontales con una pequeña caída central). */
    void wires(int x, int z0, int z1) {
        BlockState ch = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Z);
        for (int off : new int[]{-2, 0, 2}) {
            for (int z = z0 + 1; z < z1; z++) {
                int mid = (z0 + z1) / 2;
                int drop = Math.abs(z - mid) < (z1 - z0) / 4 ? 1 : 0;
                p(x + off, BY + 9 - drop, z, ch);
            }
        }
    }

    void trafficLight(int x, int z, int dir) {
        for (int y = 0; y < 6; y++) {
            p(x, BY + y, z, st(Blocks.POLISHED_BLACKSTONE_WALL));
        }
        for (int k = 1; k <= 4; k++) {
            p(x + dir * k, BY + 6, z, st(Blocks.POLISHED_BLACKSTONE_WALL));
        }
        int bx = x + dir * 4;
        p(bx, BY + 5, z, st(Blocks.BLACK_CONCRETE));
        p(bx, BY + 4, z, st(Blocks.RED_CONCRETE));
        p(bx, BY + 3, z, st(Blocks.BLACK_CONCRETE));
    }

    void vending(int x, int z, Direction face, int color) {
        BlockState b = conc(color);
        p(x, BY, z, b);
        p(x, BY + 1, z, st(Blocks.SEA_LANTERN));
        p(x + face.getStepX(), BY, z + face.getStepZ(), Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, face.getOpposite()).setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true));
    }

    void car(int x, int z, boolean alongZ, int color, boolean wrecked) {
        int L = 5, W = 3;
        BlockState body = conc(color);
        BlockState dark = st(Blocks.BLACK_CONCRETE);
        for (int i = 0; i < L; i++) {
            for (int j = 0; j < W; j++) {
                int xx = alongZ ? x + j : x + i;
                int zz = alongZ ? z + i : z + j;
                if (wrecked && r.nextInt(5) == 0) {
                    continue;
                }
                p(xx, BY, zz, (i == 0 || i == L - 1) && j != 1 ? dark : body);
                if (i >= 1 && i <= L - 2) {
                    boolean edge = j == 0 || j == W - 1;
                    p(xx, BY + 1, zz, edge || ((i == 1 || i == L - 2) && !wrecked) ? st(Blocks.LIGHT_BLUE_STAINED_GLASS) : body);
                }
            }
        }
        // techo
        for (int i = 2; i <= L - 3; i++) {
            for (int j = 0; j < W; j++) {
                int xx = alongZ ? x + j : x + i;
                int zz = alongZ ? z + i : z + j;
                p(xx, BY + 1, zz, body);
            }
        }
        // faros
        p(x, BY, z, st(Blocks.GLOWSTONE));
        if (wrecked && r.nextInt(3) == 0) {
            p(alongZ ? x + 1 : x + 2, BY + 2, alongZ ? z + 2 : z + 1, st(Blocks.CAMPFIRE));
        }
    }

    // ------------------------------------------------------------------ edificios
    /** estilo: 0 oficinas, 1 apartamentos, 2 ocio con neón, 3 torre de cristal. front = +1 si la calle queda hacia +X, -1 hacia -X. */
    void building(int xa, int xb, int za, int zb, int h, int style, int front, boolean damaged, int yBase) {
        int top = yBase + h;
        BlockState conc0 = st(style == 2 ? Blocks.BLACK_CONCRETE : style == 1 ? Blocks.WHITE_TERRACOTTA : Blocks.LIGHT_GRAY_CONCRETE);
        BlockState conc1 = st(style == 1 ? Blocks.BROWN_TERRACOTTA : style == 3 ? Blocks.GRAY_CONCRETE : Blocks.WHITE_CONCRETE);
        BlockState glass = st(style == 3 ? Blocks.CYAN_STAINED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS);
        int frontX = front > 0 ? xb : xa;
        int tint = r.nextInt(4);
        int neon = r.nextInt(NEON.length);
        for (int y = yBase; y <= top; y++) {
            int rel = y - yBase;
            for (int x = xa; x <= xb; x++) {
                for (int z = za; z <= zb; z++) {
                    boolean wallX = x == xa || x == xb;
                    boolean wallZ = z == za || z == zb;
                    if (!wallX && !wallZ) {
                        // pisos interiores cada 8 de altura para que no se vea el vacío
                        if (rel % 8 == 0) {
                            p(x, y, z, st(Blocks.GRAY_CONCRETE));
                        }
                        continue;
                    }
                    int u = wallX ? z - za : x - xa;
                    boolean frontFace = wallX && x == frontX;
                    p(x, y, z, facade(style, rel, u, frontFace, conc0, conc1, glass, tint, neon, top - y));
                }
            }
        }
        // techo y parapeto
        for (int x = xa; x <= xb; x++) {
            for (int z = za; z <= zb; z++) {
                p(x, top, z, st(Blocks.GRAY_CONCRETE));
                if (x == xa || x == xb || z == za || z == zb) {
                    p(x, top + 1, z, st(Blocks.LIGHT_GRAY_CONCRETE));
                }
            }
        }
        roofProps(xa + 1, xb - 1, za + 1, zb - 1, top + 1);
        if (style == 2) {
            // carteles verticales que sobresalen de la fachada
            for (int k = 0; k < 2 + (zb - za) / 14; k++) {
                int zz = za + 2 + r.nextInt(Math.max(1, zb - za - 4));
                int sh = 8 + r.nextInt(14);
                int sy = yBase + 5 + r.nextInt(Math.max(1, h - sh - 6));
                int nb = (neon + k) % NEON.length;
                for (int dy = 0; dy < sh; dy++) {
                    for (int dz = 0; dz < 2; dz++) {
                        int xx = frontX + front;
                        p(xx, sy + dy, zz + dz, dy == 0 || dy == sh - 1 ? st(Blocks.BLACK_CONCRETE) : NEON[nb].defaultBlockState());
                        p(xx + front, sy + dy, zz + dz, dy == 0 || dy == sh - 1 || dz == 0 ? st(Blocks.BLACK_CONCRETE) : (dy % 3 == 0 ? st(Blocks.BLACK_CONCRETE) : NEON[(nb + 2) % NEON.length].defaultBlockState()));
                    }
                }
            }
        }
        if (damaged) {
            int holes = 2 + h / 14;
            for (int k = 0; k < holes; k++) {
                int hy = yBase + 8 + r.nextInt(Math.max(1, h - 8));
                int hz = za + r.nextInt(Math.max(1, zb - za));
                sphereAir(frontX, hy, hz, 2.5 + r.nextDouble() * 3.0);
            }
        }
    }

    private BlockState facade(int style, int rel, int u, boolean frontFace, BlockState conc0, BlockState conc1, BlockState glass, int tint, int neon, int fromTop) {
        if (rel < 4 && frontFace) {
            // planta baja comercial
            if (u % 6 == 0) {
                return st(Blocks.GRAY_CONCRETE);
            }
            if (rel == 3) {
                return conc(2 + (u / 6 + tint) * 3 % 9).getBlock() == Blocks.BLACK_CONCRETE ? st(Blocks.RED_CONCRETE) : conc(2 + (u / 6 + tint) * 3 % 9);
            }
            if (rel == 0) {
                return st(Blocks.DARK_OAK_PLANKS);
            }
            return r.nextInt(40) == 0 ? st(Blocks.OCHRE_FROGLIGHT) : st(Blocks.GLASS);
        }
        switch (style) {
            case 0 -> {
                if (rel % 4 == 0) {
                    return conc0;
                }
                if (u % 3 == 0) {
                    return conc1;
                }
                return r.nextInt(18) == 0 ? st(Blocks.OCHRE_FROGLIGHT) : glass;
            }
            case 1 -> {
                boolean win = (u % 4 == 1 || u % 4 == 2) && (rel % 4 == 1 || rel % 4 == 2);
                if (win) {
                    return r.nextInt(14) == 0 ? st(Blocks.OCHRE_FROGLIGHT) : st(Blocks.GLASS);
                }
                return rel % 4 == 0 ? conc1 : conc0;
            }
            case 2 -> {
                if (u % 7 == 0) {
                    return NEON[(neon + u / 7) % NEON.length].defaultBlockState();
                }
                if (rel % 6 == 0) {
                    return conc1;
                }
                boolean win = (u % 7 >= 2 && u % 7 <= 4) && rel % 6 >= 2 && rel % 6 <= 4;
                if (win) {
                    return r.nextInt(5) == 0 ? NEON[(neon + 3) % NEON.length].defaultBlockState() : st(Blocks.BLACK_STAINED_GLASS);
                }
                return conc0;
            }
            default -> {
                if (u % 3 == 0 || rel % 4 == 0) {
                    return conc1;
                }
                return r.nextInt(30) == 0 ? st(Blocks.OCHRE_FROGLIGHT) : glass;
            }
        }
    }

    void roofProps(int xa, int xb, int za, int zb, int y) {
        int n = Math.max(1, (xb - xa + 1) * (zb - za + 1) / 70);
        for (int i = 0; i < n; i++) {
            int x = xa + 1 + r.nextInt(Math.max(1, xb - xa - 2)), z = za + 1 + r.nextInt(Math.max(1, zb - za - 2));
            switch (r.nextInt(4)) {
                case 0 -> {
                    // unidad de aire acondicionado
                    for (int dx = 0; dx < 3; dx++) {
                        for (int dz = 0; dz < 2; dz++) {
                            if (x + dx <= xb && z + dz <= zb) {
                                p(x + dx, y, z + dz, st(Blocks.LIGHT_GRAY_CONCRETE));
                                p(x + dx, y + 1, z + dz, dx == 1 ? st(Blocks.IRON_BARS) : st(Blocks.GRAY_CONCRETE));
                            }
                        }
                    }
                }
                case 1 -> {
                    // tanque de agua
                    for (int dy = 0; dy < 3; dy++) {
                        for (int dx = 0; dx < 2; dx++) {
                            for (int dz = 0; dz < 2; dz++) {
                                if (x + dx <= xb && z + dz <= zb) {
                                    p(x + dx, y + 1 + dy, z + dz, dy == 2 ? st(Blocks.IRON_BLOCK) : st(Blocks.SPRUCE_PLANKS));
                                }
                            }
                        }
                    }
                    p(x, y, z, st(Blocks.IRON_BARS));
                    p(x + 1, y, z + 1, st(Blocks.IRON_BARS));
                }
                case 2 -> {
                    // antena con luz roja
                    for (int dy = 0; dy < 9; dy++) {
                        p(x, y + dy, z, st(Blocks.IRON_BARS));
                    }
                    p(x, y + 9, z, st(Blocks.SHROOMLIGHT));
                    p(x, y + 10, z, st(Blocks.LIGHTNING_ROD));
                }
                default -> {
                    // caseta de escaleras
                    for (int dx = 0; dx < 4; dx++) {
                        for (int dz = 0; dz < 4; dz++) {
                            if (x + dx <= xb && z + dz <= zb) {
                                for (int dy = 0; dy < 3; dy++) {
                                    boolean edge = dx == 0 || dz == 0 || dx == 3 || dz == 3;
                                    p(x + dx, y + dy, z + dz, edge ? st(Blocks.LIGHT_GRAY_CONCRETE) : (dy == 2 ? st(Blocks.LIGHT_GRAY_CONCRETE) : AIR));
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
