package com.jetvalley.magiaclover.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

import java.util.function.Supplier;

/** Ácido: como la lava quema y hace daño, y además envenena. */
public class AcidBlock extends LiquidBlock {
    public AcidBlock(Supplier<? extends FlowingFluid> fluid, Properties props) {
        super(fluid, props);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living) || living.isSpectator()) {
            return;
        }
        living.addEffect(new MobEffectInstance(MobEffects.POISON, 160, 2));
        if (!living.fireImmune()) {
            living.setSecondsOnFire(6);
        }
        if (living.hurt(level.damageSources().lava(), 4.0f)) {
            living.invulnerableTime = 10;
        }
    }
}
