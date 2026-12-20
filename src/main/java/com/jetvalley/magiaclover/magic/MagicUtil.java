package com.jetvalley.magiaclover.magic;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class MagicUtil {
    public record Hit(Vec3 end, LivingEntity entity) {
    }

    /** Se puede apuntar: mobs y jugadores que no sean del grupo del lanzador (si el PvP del servidor está activo). */
    public static boolean canTarget(LivingEntity entity, ServerPlayer caster) {
        if (entity == caster || !entity.isAlive() || entity instanceof ArmorStand) {
            return false;
        }
        if (entity instanceof Player other) {
            return caster.getServer().isPvpAllowed() && !other.isCreative() && !other.isSpectator()
                    && !Party.friendly(other, caster);
        }
        return true;
    }

    /** Se puede dañar con hechizos: hostiles y animales (no mascotas domadas ni aldeanos). */
    public static boolean canHurt(LivingEntity entity, ServerPlayer caster) {
        if (!canTarget(entity, caster)) {
            return false;
        }
        if (entity instanceof Enemy || entity instanceof Player) {
            return true;
        }
        if (entity instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isTame()) {
            return false;
        }
        if (entity instanceof net.minecraft.world.entity.npc.AbstractVillager) {
            return false;
        }
        if (entity instanceof net.minecraft.world.entity.animal.IronGolem golem && golem.isPlayerCreated()) {
            return false;
        }
        return entity instanceof Mob;
    }

    public static Hit trace(ServerPlayer player, Vec3 dir, double range) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(dir.scale(range));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        AABB box = new AABB(eye, end).inflate(1.0);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(level, player, eye, end, box,
                e -> e instanceof LivingEntity living && canTarget(living, player) && e.isPickable());
        if (entityHit != null && entityHit.getEntity() instanceof LivingEntity living) {
            return new Hit(entityHit.getLocation(), living);
        }
        return new Hit(end, null);
    }

    public static LivingEntity targetEntity(ServerPlayer player, double range) {
        return trace(player, player.getLookAngle(), range).entity();
    }

    public static Vec3 mid(LivingEntity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.5, 0);
    }

    public static void msg(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal(text), true);
    }

    public static DustParticleOptions dust(float r, float g, float b, float size) {
        return new DustParticleOptions(new Vector3f(r, g, b), size);
    }

    public static void line(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions particle, double step) {
        Vec3 delta = to.subtract(from);
        double length = delta.length();
        if (length < 0.01) {
            return;
        }
        Vec3 dir = delta.normalize();
        for (double t = 0; t <= length; t += step) {
            Vec3 q = from.add(dir.scale(t));
            level.sendParticles(particle, q.x, q.y, q.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    private MagicUtil() {
    }
}
