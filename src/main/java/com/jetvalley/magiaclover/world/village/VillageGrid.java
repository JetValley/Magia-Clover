package com.jetvalley.magiaclover.world.village;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.StairsShape;

import java.util.HashMap;
import java.util.Map;

/** Cuadrícula dispersa de bloques en coordenadas locales (y = 0 es el nivel del suelo de la aldea). */
final class VillageGrid {
    final Map<BlockPos, BlockState> m = new HashMap<>();

    void set(int x, int y, int z, BlockState s) {
        m.put(new BlockPos(x, y, z), s);
    }

    BlockState get(int x, int y, int z) {
        return m.get(new BlockPos(x, y, z));
    }

    void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    set(x, y, z, s);
                }
            }
        }
    }

    static BlockPos rotate(int x, int y, int z, Rotation r) {
        return switch (r) {
            case NONE -> new BlockPos(x, y, z);
            case CLOCKWISE_90 -> new BlockPos(-z, y, x);
            case CLOCKWISE_180 -> new BlockPos(-x, y, -z);
            default -> new BlockPos(z, y, -x);
        };
    }

    static BlockState rotateState(BlockState st, Rotation r) {
        if (r == Rotation.NONE) {
            return st;
        }
        BlockState out = st.rotate(r);
        if (out == st && st.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            out = st.setValue(BlockStateProperties.HORIZONTAL_FACING, r.rotate(st.getValue(BlockStateProperties.HORIZONTAL_FACING)));
        }
        return out;
    }

    /** Copia otra cuadrícula aquí, girada y desplazada. */
    void stamp(VillageGrid src, int ox, int oy, int oz, Rotation r) {
        src.m.forEach((p, s) -> {
            BlockPos q = rotate(p.getX(), p.getY(), p.getZ(), r);
            set(ox + q.getX(), oy + q.getY(), oz + q.getZ(), rotateState(s, r));
        });
    }

    // ------------------------------------------------------------------ pasos finales
    /** Calcula la forma de las escaleras (esquinas) como lo haría el juego al colocarlas. */
    void fixStairs() {
        Map<BlockPos, BlockState> updates = new HashMap<>();
        m.forEach((p, s) -> {
            if (s.getBlock() instanceof StairBlock) {
                updates.put(p, s.setValue(StairBlock.SHAPE, stairShape(s, p)));
            }
        });
        m.putAll(updates);
    }

    private boolean isStairs(BlockState s) {
        return s != null && s.getBlock() instanceof StairBlock;
    }

    private StairsShape stairShape(BlockState state, BlockPos pos) {
        Direction facing = state.getValue(StairBlock.FACING);
        BlockState front = m.get(pos.relative(facing));
        if (isStairs(front) && state.getValue(StairBlock.HALF) == front.getValue(StairBlock.HALF)) {
            Direction d1 = front.getValue(StairBlock.FACING);
            if (d1.getAxis() != facing.getAxis() && canTakeShape(state, pos, d1.getOpposite())) {
                return d1 == facing.getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
            }
        }
        BlockState back = m.get(pos.relative(facing.getOpposite()));
        if (isStairs(back) && state.getValue(StairBlock.HALF) == back.getValue(StairBlock.HALF)) {
            Direction d2 = back.getValue(StairBlock.FACING);
            if (d2.getAxis() != facing.getAxis() && canTakeShape(state, pos, d2)) {
                return d2 == facing.getCounterClockWise() ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
            }
        }
        return StairsShape.STRAIGHT;
    }

    private boolean canTakeShape(BlockState state, BlockPos pos, Direction face) {
        BlockState other = m.get(pos.relative(face));
        return !isStairs(other) || other.getValue(StairBlock.FACING) != state.getValue(StairBlock.FACING)
                || other.getValue(StairBlock.HALF) != state.getValue(StairBlock.HALF);
    }

    /** Conecta paneles de cristal y vallas con sus vecinos. */
    void fixConnections() {
        Map<BlockPos, BlockState> updates = new HashMap<>();
        m.forEach((p, s) -> {
            Block b = s.getBlock();
            if (!(b instanceof IronBarsBlock) && !(b instanceof FenceBlock)) {
                return;
            }
            BlockState out = s;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockState n = m.get(p.relative(d));
                boolean connect = n != null && (n.getBlock() == b || n.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, d.getOpposite()));
                out = out.setValue(switch (d) {
                    case NORTH -> IronBarsBlock.NORTH;
                    case SOUTH -> IronBarsBlock.SOUTH;
                    case EAST -> IronBarsBlock.EAST;
                    default -> IronBarsBlock.WEST;
                }, connect);
            }
            updates.put(p, out);
        });
        m.putAll(updates);
    }
}
