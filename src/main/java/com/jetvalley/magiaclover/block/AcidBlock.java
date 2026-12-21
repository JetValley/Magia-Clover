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
    public static final int IMMUNITY_TICKS = 1200;
    private static final java.util.Map<java.util.UUID, Long> IMMUNE_UNTIL = new java.util.concurrent.ConcurrentHashMap<>();

    /** Inmunidad de 1 minuto al ácido para quien lanzó la ultimate y su grupo. */
    public static void grantImmunity(net.minecraft.server.level.ServerPlayer p) {
        IMMUNE_UNTIL.put(p.getUUID(), p.level().getGameTime() + IMMUNITY_TICKS);
    }

    public static boolean isImmune(Entity e) {
        Long t = IMMUNE_UNTIL.get(e.getUUID());
        if (t == null) return false;
        if (e.level().getGameTime() > t) { IMMUNE_UNTIL.remove(e.getUUID()); return false; }
        return true;
    }

    public AcidBlock(Supplier<? extends FlowingFluid> fluid, Properties props) {
        super(fluid, props);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living) || living.isSpectator()) {
            return;
        }
        if (isImmune(living)) {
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
