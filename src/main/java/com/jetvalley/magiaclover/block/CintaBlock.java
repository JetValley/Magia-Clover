package com.jetvalley.magiaclover.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Poste dorado con cuerda de terciopelo rojo, como los que separan las zonas de un casino.
 * POST = hay poste en este bloque; NORTH/EAST/SOUTH/WEST = cuerda que sale hacia ese lado (la pone el constructor del casino).
 * Cuando no hay poste el bloque es solo un tramo de cuerda colgando. Tiene la altura de colisión de una valla.
 */
public class CintaBlock extends Block {
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty POST = BooleanProperty.create("post");

    private static final VoxelShape[] SHAPE = new VoxelShape[16];
    private static final VoxelShape[] COLL = new VoxelShape[16];

    static {
        for (int m = 0; m < 16; m++) {
            SHAPE[m] = shape(m, 16);
            COLL[m] = shape(m, 24);
        }
    }

    private static VoxelShape shape(int mask, double h) {
        VoxelShape s = Block.box(6, 0, 6, 10, h, 10);
        if ((mask & 1) != 0) {
            s = Shapes.or(s, Block.box(7, 0, 0, 9, h, 8));
        }
        if ((mask & 2) != 0) {
            s = Shapes.or(s, Block.box(8, 0, 7, 16, h, 9));
        }
        if ((mask & 4) != 0) {
            s = Shapes.or(s, Block.box(7, 0, 8, 9, h, 16));
        }
        if ((mask & 8) != 0) {
            s = Shapes.or(s, Block.box(0, 0, 7, 8, h, 9));
        }
        return s;
    }

    private static int mask(BlockState s) {
        return (s.getValue(NORTH) ? 1 : 0) | (s.getValue(EAST) ? 2 : 0) | (s.getValue(SOUTH) ? 4 : 0) | (s.getValue(WEST) ? 8 : 0);
    }

    public CintaBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false).setValue(WEST, false).setValue(POST, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(NORTH, EAST, SOUTH, WEST, POST);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
        return SHAPE[mask(s)];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
        return COLL[mask(s)];
    }

    @Override
    public boolean propagatesSkylightDown(BlockState s, BlockGetter g, BlockPos p) {
        return true;
    }

    @Override
    public float getShadeBrightness(BlockState s, BlockGetter g, BlockPos p) {
        return 1.0f;
    }

    /** Poste (con cuerdas en los lados indicados). */
    public BlockState post(boolean n, boolean e, boolean s, boolean w) {
        return defaultBlockState().setValue(POST, true).setValue(NORTH, n).setValue(EAST, e).setValue(SOUTH, s).setValue(WEST, w);
    }

    /** Tramo de cuerda suelto a lo largo del eje X (este-oeste) o Z (norte-sur). */
    public BlockState rope(boolean alongX) {
        return defaultBlockState().setValue(POST, false).setValue(NORTH, !alongX).setValue(SOUTH, !alongX).setValue(EAST, alongX).setValue(WEST, alongX);
    }

    @SuppressWarnings("unused")
    private static Direction unused() {
        return Direction.NORTH;
    }
}
