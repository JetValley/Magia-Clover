package com.jetvalley.magiaclover.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.Block;
import org.joml.Vector3f;

/** Hongo Lumínico: pequeño hongo azul que ilumina el suelo del bosque; crece en cualquier tierra, sin importar la luz. */
public class ArcaneMushroomBlock extends BushBlock {
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 8, 12);
    private static final DustParticleOptions SPORE = new DustParticleOptions(new Vector3f(0.45f, 0.62f, 1f), 0.7f);

    public ArcaneMushroomBlock(Properties props) {
        super(props);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.MOSS_REPLACEABLE) || state.is(net.minecraft.world.level.block.Blocks.MOSS_BLOCK);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rnd) {
        if (rnd.nextInt(14) == 0) {
            level.addParticle(SPORE, pos.getX() + 0.2 + rnd.nextDouble() * 0.6, pos.getY() + 0.5 + rnd.nextDouble() * 0.3,
                    pos.getZ() + 0.2 + rnd.nextDouble() * 0.6, 0, 0.01, 0);
        }
    }
}
