package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.magic.TideDialogue;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Ilhara, la Primera Marea: espíritu de agua ancestral que flota en su cámara secreta. No combate, solo habla. */
public class IlharaEntity extends Mob {
    public IlharaEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
        noPhysics = false;
        setInvulnerable(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 200.0);
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        return src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(src, amount);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean canBeLeashed(Player p) {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide && player instanceof ServerPlayer sp) {
            TideDialogue.talk(sp, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            Player p = level().getNearestPlayer(this, 14);
            if (p != null) {
                double dx = p.getX() - getX(), dz = p.getZ() - getZ();
                float want = (float) (Mth.atan2(dz, dx) * 180.0 / Math.PI) - 90f;
                float y = Mth.approachDegrees(getYRot(), want, 6f);
                setYRot(y);
                yBodyRot = y;
                yHeadRot = y;
            }
            if (tickCount % 6 == 0 && level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.DRIPPING_WATER, getX() + (random.nextDouble() - 0.5) * 1.6, getY() + 2.6, getZ() + (random.nextDouble() - 0.5) * 1.6, 2, 0.2, 0.1, 0.2, 0);
                if (tickCount % 24 == 0) {
                    sl.sendParticles(ParticleTypes.BUBBLE_POP, getX(), getY() + 1.2, getZ(), 6, 0.9, 1.2, 0.9, 0.01);
                }
            }
        }
    }
}
