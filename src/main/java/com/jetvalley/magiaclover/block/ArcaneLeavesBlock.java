package com.jetvalley.magiaclover.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/** Hojas moradas que brillan un poco y sueltan motas de luz que caen despacio. */
public class ArcaneLeavesBlock extends LeavesBlock {
    private static final DustParticleOptions PINK = new DustParticleOptions(new Vector3f(0.92f, 0.5f, 1f), 0.9f);
    private static final DustParticleOptions CYAN = new DustParticleOptions(new Vector3f(0.55f, 0.95f, 1f), 0.8f);

    public ArcaneLeavesBlock(Properties props) {
        super(props);
    }

    @Override
    public boolean isFlammable(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.core.Direction face) {
        return true;
    }

    @Override
    public int getFlammability(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.core.Direction face) {
        return 60;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.core.Direction face) {
        return 30;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rnd) {
        super.animateTick(state, level, pos, rnd);
        if (rnd.nextInt(16) == 0) {
            BlockPos below = pos.below();
            if (!level.getBlockState(below).isSolidRender(level, below)) {
                level.addParticle(rnd.nextBoolean() ? PINK : CYAN, pos.getX() + rnd.nextDouble(), pos.getY() - 0.05, pos.getZ() + rnd.nextDouble(), 0, -0.03, 0);
            }
        }
    }
}
