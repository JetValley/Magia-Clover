package com.jetvalley.magiaclover.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Flor de Maná: brilla de noche y suelta chispas que suben. En el estofado sospechoso da visión nocturna. */
public class ManaFlowerBlock extends FlowerBlock {
    public ManaFlowerBlock(Properties props) {
        super(() -> MobEffects.NIGHT_VISION, 8, props);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rnd) {
        if (rnd.nextInt(10) == 0) {
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.3 + rnd.nextDouble() * 0.4, pos.getY() + 0.4 + rnd.nextDouble() * 0.4,
                    pos.getZ() + 0.3 + rnd.nextDouble() * 0.4, 0, 0.012, 0);
        }
    }
}
