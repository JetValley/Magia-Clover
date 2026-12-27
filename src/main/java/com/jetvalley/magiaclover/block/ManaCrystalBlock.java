package com.jetvalley.magiaclover.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Cristal de Maná: racimo translúcido que crece del suelo del bosque; al picarlo da fragmentos de amatista. */
public class ManaCrystalBlock extends BushBlock {
    private static final VoxelShape SHAPE = Block.box(2, 0, 3, 14, 15, 14);

    public ManaCrystalBlock(Properties props) {
        super(props);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rnd) {
        if (rnd.nextInt(12) == 0) {
            level.addParticle(ParticleTypes.GLOW, pos.getX() + 0.2 + rnd.nextDouble() * 0.6, pos.getY() + 0.3 + rnd.nextDouble() * 0.9,
                    pos.getZ() + 0.2 + rnd.nextDouble() * 0.6, 0, 0.01, 0);
        }
    }
}
