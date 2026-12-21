package com.jetvalley.magiaclover.magic.spells;

import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.MagicUtil;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.jetvalley.magiaclover.magic.ZoneManager;
import com.jetvalley.magiaclover.registry.ModSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Hechizos del Grimorio de Cuervos. */
public final class CrowSpells {
    private static final DustParticleOptions PURPLE = MagicUtil.dust(0.45f, 0.15f, 0.8f, 1.4f);
    private static final DustParticleOptions BLACK = MagicUtil.dust(0.08f, 0.05f, 0.12f, 1.6f);

    private record Mark(UUID target, long expiry) {
    }

    private static final Map<UUID, Mark> MARKS = new HashMap<>();

    private record Plague(UUID caster, long expiry, java.lang.ref.WeakReference<ServerPlayer> ref) {
    }

    private static final Map<UUID, Plague> PLAGUED = new HashMap<>();

    public static void clearRuntimeData() {
        MARKS.clear();
        PLAGUED.clear();
    }

    /** ¿Está marcado por el Ojo del Cuervo o bajo Peste Negra? Su daño carga el doble el ultimate. */
    public static boolean isTracked(LivingEntity entity, long now) {
        Plague plague = PLAGUED.get(entity.getUUID());
        if (plague != null && plague.expiry() > now) {
            return true;
        }
        for (Mark mark : MARKS.values()) {
            if (mark.target().equals(entity.getUUID()) && mark.expiry() > now) {
                return true;
            }
        }
        return false;
    }

    /** Si moría bajo Peste Negra, cuenta para el secreto del Doctor Cuervo. */
    public static void onDeath(LivingEntity entity, ServerLevel level) {
        Plague plague = PLAGUED.remove(entity.getUUID());
        if (plague == null || plague.expiry() < level.getGameTime()) {
            return;
        }
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(plague.caster());
        if (caster == null) {
            caster = plague.ref().get();
        }
        if (caster != null) {
            MagicManager.addSecretProgress(caster, BookType.CUERVOS, 1.0f);
        }
    }

    /** Plumas Afiladas: abanico de 5 plumas; cargado (R mantenida) lanza solo 3 plumas grandes y mucho más dañinas. */
    public static int plumas(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 origin = player.getEyePosition().add(0, -0.2, 0);
        boolean big = magic.charge >= 0.35f;
        int half = big ? 1 : 2;
        float spread = big ? 0.13f : 0.1f;
        float dmg = big ? 3.5f * 2.2f : 3.5f;
        for (int i = -half; i <= half; i++) {
            Vec3 dir = look.yRot(i * spread);
            MagicUtil.Hit hit = MagicUtil.trace(player, dir, big ? 30 : 22);
            Vec3 start = origin.add(dir.scale(0.8));
            com.jetvalley.magiaclover.network.SpellFxPacket.send(level, big ? "plumas_grandes" : "plumas_afiladas", start, hit.end(), big ? 18 : 14);
            if (hit.entity() != null) {
                hit.entity().invulnerableTime = 0;
                hit.entity().hurt(level.damageSources().indirectMagic(player, player), dmg * MagicManager.power(magic));
                if (big) {
                    level.sendParticles(ParticleTypes.CRIT, hit.end().x, hit.end().y, hit.end().z, 12, 0.3, 0.3, 0.3, 0.2);
                }
            }
        }
        if (level.random.nextFloat() < (big ? 0.8f : 0.4f)) {
            level.playSound(null, player.blockPosition(), ModSounds.CROW_CAW.get(), SoundSource.PLAYERS, big ? 1.0f : 0.7f, big ? 0.8f : 1.1f + level.random.nextFloat() * 0.3f);
        } else {
            level.playSound(null, player.blockPosition(), ModSounds.CROW_WINGS.get(), SoundSource.PLAYERS, 0.5f, 1.4f);
        }
        return def.cooldown;
    }

    private static Mark validMark(ServerPlayer player) {
        Mark mark = MARKS.get(player.getUUID());
        if (mark == null) {
            return null;
        }
        ServerLevel level = player.serverLevel();
        if (level.getGameTime() > mark.expiry()) {
            MARKS.remove(player.getUUID());
            return null;
        }
        Entity entity = level.getEntity(mark.target());
        if (!(entity instanceof LivingEntity living) || !living.isAlive() || living.distanceTo(player) > 60) {
            MARKS.remove(player.getUUID());
            return null;
        }
        return mark;
    }

    public static int ojoCost(ServerPlayer player, PlayerMagic magic) {
        return validMark(player) != null ? 35 : 10;
    }

    /** Ojo del Cuervo: primera vez marca al enemigo, segunda vez cae en picada sobre él. */
    public static int ojo(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        Mark mark = validMark(player);
        if (mark != null) {
            return picada(player, level, mark);
        }
        LivingEntity target = MagicUtil.targetEntity(player, 40);
        if (target == null) {
            MagicUtil.msg(player, "Sin objetivo a la vista.");
            return -1;
        }
        com.jetvalley.magiaclover.network.SpellAnimPacket.send(player, "ojo_mark");
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
        MARKS.put(player.getUUID(), new Mark(target.getUUID(), level.getGameTime() + 160));
        Vec3 top = target.position().add(0, target.getBbHeight() + 0.6, 0);
        com.jetvalley.magiaclover.network.SpellFxPacket.sendFollow(level, "ojo_cuervo", top, top, 160, target.getId());
        level.sendParticles(PURPLE, top.x, top.y, top.z, 20, 0.3, 0.3, 0.3, 0.0);
        level.sendParticles(ParticleTypes.SMOKE, top.x, top.y, top.z, 10, 0.3, 0.2, 0.3, 0.02);
        level.playSound(null, target.blockPosition(), ModSounds.CROW_CAW.get(), SoundSource.PLAYERS, 1.0f, 0.9f);
        MagicUtil.msg(player, "Objetivo marcado. Lanza el hechizo de nuevo para caer sobre él.");
        return def.cooldown;
    }

    private static int picada(ServerPlayer player, ServerLevel level, Mark mark) {
        Entity entity = level.getEntity(mark.target());
        if (!(entity instanceof LivingEntity target)) {
            return -1;
        }
        com.jetvalley.magiaclover.network.SpellAnimPacket.send(player, "ojo_dive");
        Vec3 targetPos = target.position();
        Vec3 away = player.position().subtract(targetPos);
        away = new Vec3(away.x, 0, away.z);
        if (away.lengthSqr() < 0.01) {
            away = new Vec3(1, 0, 0);
        }
        Vec3 dest = targetPos.add(away.normalize().scale(1.2));
        final Vec3 above = targetPos.add(0, 9.0, 0);
        com.jetvalley.magiaclover.network.SpellFxPacket.send(level, "bandada_fugaz", player.position().add(0, 1.0, 0), above, 16);
        level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.4, 0.6, 0.4, 0.05);

        // salta sobre el objetivo y cae de pie sobre él
        float yaw = (float) Math.toDegrees(Math.atan2(-(targetPos.x - above.x), targetPos.z - above.z));
        player.connection.teleport(above.x, above.y, above.z, yaw, 30.0f);
        player.fallDistance = 0;
        level.playSound(null, target.blockPosition(), ModSounds.CROW_OMEN.get(), SoundSource.PLAYERS, 1.2f, 1.1f);
        final Vec3 landing = targetPos;
        ZoneManager.add(level, () -> landing, 12, (lv, pos, age) -> {
            if (!player.isAlive()) {
                return;
            }
            if (age < 7) {
                player.setDeltaMovement(0, -0.2 - age * 0.25, 0);
                player.hurtMarked = true;
                player.fallDistance = 0;
            } else if (age == 7) {
                Vec3 land = target.isAlive() ? target.position() : pos;
                player.connection.teleport(land.x, land.y, land.z, player.getYRot(), 10.0f);
                player.fallDistance = 0;
                player.setDeltaMovement(0, 0, 0);
                player.hurtMarked = true;
                lv.sendParticles(ParticleTypes.EXPLOSION, land.x, land.y + 0.3, land.z, 3, 1.0, 0.2, 1.0, 0.0);
                lv.sendParticles(ParticleTypes.EXPLOSION_EMITTER, land.x, land.y + 0.3, land.z, 1, 0.0, 0.0, 0.0, 0.0);
                lv.sendParticles(PURPLE, land.x, land.y + 0.3, land.z, 40, 1.8, 0.2, 1.8, 0.05);
                lv.playSound(null, net.minecraft.core.BlockPos.containing(land), ModSounds.OJO_DIVE.get(), SoundSource.PLAYERS, 1.6f, 1.0f);
                lv.playSound(null, net.minecraft.core.BlockPos.containing(land), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.0f, 0.6f);
                for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(land, land).inflate(3.5, 2.0, 3.5),
                        x -> MagicUtil.canHurt(x, player) || x == target)) {
                    e.invulnerableTime = 0;
                    e.hurt(lv.damageSources().indirectMagic(player, player), e == target ? 16.0f : 8.0f);
                    Vec3 push = e.position().subtract(land).multiply(1, 0, 1);
                    if (push.lengthSqr() > 1.0E-4) {
                        push = push.normalize().scale(0.6);
                    }
                    e.push(push.x, 0.35, push.z);
                    e.hurtMarked = true;
                }
            }
        });

        Vec3 center = targetPos;
        ZoneManager.add(level, () -> center, 100, (lv, pos, age) -> {
            AABB box = new AABB(pos, pos).inflate(6.0, 3.0, 6.0);
            if (age % 5 == 0) {
                for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, box,
                        x -> MagicUtil.canHurt(x, player) || x == target)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 15, 2));
                }
            }
            for (Projectile projectile : lv.getEntitiesOfClass(Projectile.class, box, x -> x.getOwner() != player)) {
                projectile.setDeltaMovement(projectile.getDeltaMovement().scale(0.8));
            }
            if (age % 2 == 0) {
                for (int i = 0; i < 14; i++) {
                    double a = i * Math.PI * 2.0 / 14.0 + age * 0.05;
                    lv.sendParticles(PURPLE, pos.x + Math.cos(a) * 6.0, pos.y + 0.15, pos.z + Math.sin(a) * 6.0,
                            1, 0.0, 0.0, 0.0, 0.0);
                }
                lv.sendParticles(ParticleTypes.ASH, pos.x, pos.y + 2.5, pos.z, 3, 4.0, 1.5, 4.0, 0.0);
            }
        });
        MARKS.remove(player.getUUID());
        return 300;
    }

    /** Bandada Fugaz: te desplazas unos bloques convertido en cuervos y dañas a quien atravieses. */
    public static int bandada(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 dir = new Vec3(look.x, look.y * 0.5, look.z).normalize();
        Vec3 from = player.position().add(0, player.getBbHeight() * 0.5, 0);
        Vec3 to = from.add(dir.scale(7.0));
        BlockHitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) {
            to = block.getLocation().subtract(dir.scale(0.8));
        }

        com.jetvalley.magiaclover.network.SpellFxPacket.send(level, "bandada_fugaz", from, to, 16);
        double length = from.distanceTo(to);
        List<LivingEntity> hit = new ArrayList<>();
        for (double t = 0; t <= length; t += 0.5) {
            Vec3 q = from.add(dir.scale(t));
            level.sendParticles(BLACK, q.x, q.y, q.z, 3, 0.3, 0.3, 0.3, 0.0);
            level.sendParticles(ParticleTypes.SMOKE, q.x, q.y, q.z, 1, 0.2, 0.2, 0.2, 0.01);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(q, q).inflate(1.2),
                    x -> MagicUtil.canHurt(x, player))) {
                if (!hit.contains(e)) {
                    hit.add(e);
                }
            }
        }
        for (LivingEntity e : hit) {
            e.invulnerableTime = 0;
            e.hurt(level.damageSources().indirectMagic(player, player), 4.0f * MagicManager.power(magic));
        }

        Vec3 dest = to.subtract(0, player.getBbHeight() * 0.5, 0);
        player.connection.teleport(dest.x, dest.y, dest.z, player.getYRot(), player.getXRot());
        player.fallDistance = 0;
        level.sendParticles(PURPLE, dest.x, dest.y + 1.0, dest.z, 25, 0.5, 0.7, 0.5, 0.0);
        level.playSound(null, player.blockPosition(), ModSounds.CROW_WINGS.get(), SoundSource.PLAYERS, 1.2f, 1.3f);
        return def.cooldown;
    }

    public static void infect(ServerLevel level, LivingEntity entity, ServerPlayer caster) {
        entity.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 0));
        if (PLAGUED.size() > 300) {
            long now = level.getGameTime();
            PLAGUED.values().removeIf(p -> p.expiry() < now);
        }
        PLAGUED.put(entity.getUUID(), new Plague(caster.getUUID(), level.getGameTime() + 200, new java.lang.ref.WeakReference<>(caster)));
        level.sendParticles(BLACK, entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ(),
                20, 0.4, 0.5, 0.4, 0.0);
    }

    /** Peste Negra: maldición con daño en el tiempo que se contagia a un máximo de 5 enemigos. */
    public static int peste(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        LivingEntity target = MagicUtil.targetEntity(player, 22);
        if (target == null) {
            MagicUtil.msg(player, "Sin objetivo a la vista.");
            return -1;
        }
        ServerLevel level = player.serverLevel();
        infect(level, target, player);
        com.jetvalley.magiaclover.network.SpellFxPacket.sendFollow(level, "peste_negra", MagicUtil.mid(target), MagicUtil.mid(target), 50, target.getId());
        int spread = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(6.0),
                x -> x != target && MagicUtil.canHurt(x, player))) {
            if (spread >= 5) {
                break;
            }
            infect(level, e, player);
            com.jetvalley.magiaclover.network.SpellFxPacket.sendFollow(level, "peste_negra", MagicUtil.mid(e), MagicUtil.mid(e), 50, e.getId());
            spread++;
        }
        level.playSound(null, target.blockPosition(), ModSounds.CROW_OMEN.get(), SoundSource.PLAYERS, 0.9f, 1.3f);
        return def.cooldown;
    }

    /** Remedio del Doctor: limpia efectos negativos de los jugadores cercanos y cura un poco. */
    public static int remedio(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        for (Player ally : level.getEntitiesOfClass(Player.class, player.getBoundingBox().inflate(6.0), p -> com.jetvalley.magiaclover.magic.Party.friendly(p, player))) {
            List<MobEffectInstance> effects = new ArrayList<>(ally.getActiveEffects());
            for (MobEffectInstance effect : effects) {
                if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                    ally.removeEffect(effect.getEffect());
                }
            }
            ally.heal(4.0f);
            com.jetvalley.magiaclover.network.SpellFxPacket.send(level, "remedio_doctor", ally.position(), ally.position(), 40);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, ally.getX(), ally.getY() + 1.0, ally.getZ(),
                    12, 0.4, 0.6, 0.4, 0.0);
            level.sendParticles(PURPLE, ally.getX(), ally.getY() + 1.0, ally.getZ(), 10, 0.4, 0.6, 0.4, 0.0);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 1.0f, 1.0f);
        return def.cooldown;
    }

    /** Torbellino de Cuervos: bandada que gira alrededor de ti, daña a los cercanos y bloquea proyectiles. */
    public static int torbellino(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        com.jetvalley.magiaclover.network.SpellFxPacket.send(level, "torbellino_cuervos", player.position(), player.position(), 100);
        ZoneManager.add(level, () -> player.isAlive() ? player.position().add(0, 1.0, 0) : null, 100,
                (lv, pos, age) -> {
                    for (int i = 0; i < 6; i++) {
                        double a = age * 0.45 + i * Math.PI / 3.0;
                        double y = pos.y + Math.sin(age * 0.2 + i) * 0.6;
                        lv.sendParticles(BLACK, pos.x + Math.cos(a) * 2.4, y, pos.z + Math.sin(a) * 2.4,
                                1, 0.0, 0.0, 0.0, 0.0);
                        if (i % 2 == 0) {
                            lv.sendParticles(ParticleTypes.SMOKE, pos.x + Math.cos(a) * 2.4, y, pos.z + Math.sin(a) * 2.4,
                                    1, 0.0, 0.0, 0.0, 0.0);
                        }
                    }
                    if (age % 4 == 0) {
                        AABB box = new AABB(pos, pos).inflate(3.5);
                        for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, box,
                                x -> MagicUtil.canHurt(x, player))) {
                            e.invulnerableTime = 0;
                            e.hurt(lv.damageSources().indirectMagic(player, player), 2.0f);
                            Vec3 push = e.position().subtract(pos).multiply(1, 0, 1).normalize().scale(0.35);
                            e.push(push.x, 0.1, push.z);
                            e.hurtMarked = true;
                        }
                        for (Projectile projectile : lv.getEntitiesOfClass(Projectile.class, box,
                                x -> x.getOwner() != player)) {
                            projectile.discard();
                        }
                    }
                });
        level.playSound(null, player.blockPosition(), ModSounds.CROW_FLOCK.get(), SoundSource.PLAYERS, 1.2f, 1.0f);
        return def.cooldown;
    }

    /** Doctor Cuervo (secreto): alas de cuervo con velocidad, saltos y caída lenta; la peste golpea a los cercanos. */
    public static int doctor(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        int duration = 500;
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 1));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP, duration, 1));
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, duration, 0));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, duration, 0));
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, duration, 0));
        com.jetvalley.magiaclover.network.SpellFxPacket.send(level, "doctor_cuervo", player.position(), player.position(), duration);
        ZoneManager.add(level, () -> player.isAlive() ? player.position() : null, duration, (lv, pos, age) -> {
            Vec3 look = player.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0, look.z);
            final Vec3 fwd = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
            final Vec3 right = fwd.cross(new Vec3(0, 1, 0));
            double flap = Math.sin(age * 0.25) * 0.3;
            if (age % 20 == 10) {
                for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(6.0),
                        x -> MagicUtil.canHurt(x, player))) {
                    e.invulnerableTime = 0;
                    e.hurt(lv.damageSources().indirectMagic(player, player), 5.0f);
                    infect(lv, e, player);
                    lv.sendParticles(ParticleTypes.SMOKE, e.getX(), e.getY() + 1.0, e.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
                }
                lv.playSound(null, player.blockPosition(), ModSounds.CROW_WINGS.get(), SoundSource.PLAYERS, 1.0f, 0.8f);
            }
        });
        level.playSound(null, player.blockPosition(), ModSounds.CROW_OMEN.get(), SoundSource.PLAYERS, 1.4f, 0.9f);
        level.sendParticles(BLACK, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.8, 0.9, 0.8, 0.05);
        return def.cooldown;
    }

    private CrowSpells() {
    }
}
