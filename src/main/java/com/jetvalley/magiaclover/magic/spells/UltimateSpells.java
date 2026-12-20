package com.jetvalley.magiaclover.magic.spells;

import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.MagicUtil;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.jetvalley.magiaclover.magic.ZoneManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ultimates de los grimorios de 4 hojas. Se cargan con daño, curación y derrotas. */
public final class UltimateSpells {
    private static final DustParticleOptions STEM = MagicUtil.dust(0.2f, 0.65f, 0.2f, 2.8f);
    private static final DustParticleOptions LEAF = MagicUtil.dust(0.3f, 0.85f, 0.25f, 2.4f);
    private static final DustParticleOptions YELLOW = MagicUtil.dust(1.0f, 0.85f, 0.1f, 2.4f);
    private static final DustParticleOptions ORANGE = MagicUtil.dust(1.0f, 0.55f, 0.05f, 2.2f);
    private static final DustParticleOptions BROWN = MagicUtil.dust(0.35f, 0.2f, 0.08f, 1.9f);
    private static final DustParticleOptions BLACK = MagicUtil.dust(0.08f, 0.05f, 0.12f, 2.2f);
    private static final DustParticleOptions PURPLE = MagicUtil.dust(0.45f, 0.15f, 0.8f, 1.8f);

    /** Altura del girasol en bloques. */
    private static final double SUNFLOWER_HEIGHT = 28.0;
    /** Radio del cráter del rayo (se respeta la regla mobGriefing). */
    private static final int CRATER_RADIUS = 6;

    private static Vec3 groundOf(ServerLevel level, Vec3 pos) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(Mth.floor(pos.x), Mth.floor(pos.y), Mth.floor(pos.z));
        int min = level.getMinBuildHeight();
        for (int i = 0; i < 64 && p.getY() > min; i++) {
            BlockState state = level.getBlockState(p);
            if (!state.isAir() && state.blocksMotion()) {
                return new Vec3(pos.x, p.getY() + 1, pos.z);
            }
            p.move(0, -1, 0);
        }
        return pos;
    }

    private static void crater(ServerLevel level, Vec3 center, int radius) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return;
        }
        BlockPos c = BlockPos.containing(center);
        int r2 = radius * radius;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > r2) {
                        continue;
                    }
                    pos.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || !state.getFluidState().isEmpty()) {
                        continue;
                    }
                    if (state.getDestroySpeed(level, pos) < 0 || level.getBlockEntity(pos) != null) {
                        continue;
                    }
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    /** Girasol: planta gigante, carga, rayo devastador con cráter y luego pétalos curativos. */
    public static int girasol(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
        final Vec3 forward = flat;

        Vec3 target = groundOf(level, MagicUtil.trace(player, look, 45).end());
        final Vec3 base = groundOf(level, player.position().subtract(forward.scale(3.0)));
        final Vec3 head = base.add(0, SUNFLOWER_HEIGHT, 0);
        final Vec3 aim = target;
        final Vec3 sideDir = forward.cross(new Vec3(0, 1, 0)).normalize();

        level.playSound(null, base.x, base.y, base.z, SoundEvents.BIG_DRIPLEAF_PLACE, SoundSource.PLAYERS, 3.0f, 0.5f);

        ZoneManager.add(level, () -> base, 250, (lv, pos, age) -> {
            double top = SUNFLOWER_HEIGHT * Math.min(1.0, age / 60.0);

            // Tallo
            if (age < 60) {
                for (int i = 0; i < 8; i++) {
                    lv.sendParticles(STEM, pos.x, pos.y + lv.random.nextDouble() * top, pos.z, 1, 0.12, 0.0, 0.12, 0.0);
                }
                lv.sendParticles(LEAF, pos.x, pos.y + top, pos.z, 3, 0.3, 0.3, 0.3, 0.0);
            } else if (age % 4 == 0) {
                for (double y = 0; y <= SUNFLOWER_HEIGHT; y += 1.0) {
                    lv.sendParticles(STEM, pos.x, pos.y + y, pos.z, 1, 0.1, 0.0, 0.1, 0.0);
                }
            }
            // Hojas grandes
            if (age % 4 == 0) {
                for (double h : new double[]{7.0, 13.0, 19.0}) {
                    if (top < h) {
                        continue;
                    }
                    for (int s = -1; s <= 1; s += 2) {
                        for (double t = 0.5; t <= 4.5; t += 0.5) {
                            Vec3 p = pos.add(sideDir.scale(s * t)).add(0, h + t * 0.45 - t * t * 0.07, 0);
                            lv.sendParticles(LEAF, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                        }
                    }
                }
            }

            // Cabeza: disco de semillas y pétalos, orientada hacia el objetivo
            if (age >= 55 && age % 3 == 0) {
                Vec3 d = aim.subtract(head).normalize();
                Vec3 u = d.cross(new Vec3(0, 1, 0));
                u = u.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : u.normalize();
                Vec3 v = u.cross(d).normalize();
                for (int i = 0; i < 70; i++) {
                    double r = 3.0 * Math.sqrt(i / 70.0);
                    double a = i * 2.39996;
                    Vec3 q = head.add(u.scale(Math.cos(a) * r)).add(v.scale(Math.sin(a) * r));
                    lv.sendParticles(BROWN, q.x, q.y, q.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
                for (int k = 0; k < 18; k++) {
                    double a = k * Math.PI * 2.0 / 18.0 + age * 0.01;
                    for (double r = 3.3; r <= 6.8; r += 0.55) {
                        double wob = Math.sin((r - 3.3) / 3.5 * Math.PI) * 0.12;
                        for (int side = -1; side <= 1; side += 2) {
                            double aa = a + side * wob;
                            Vec3 q = head.add(u.scale(Math.cos(aa) * r)).add(v.scale(Math.sin(aa) * r));
                            lv.sendParticles(k % 2 == 0 ? YELLOW : ORANGE, q.x, q.y, q.z, 1, 0.0, 0.0, 0.0, 0.0);
                        }
                    }
                }
            }

            // Carga de energía
            if (age >= 60 && age < 100) {
                double p = (age - 60) / 40.0;
                double radius = 9.0 * (1.0 - p) + 0.8;
                for (int i = 0; i < 18; i++) {
                    Vec3 dir = new Vec3(lv.random.nextGaussian(), lv.random.nextGaussian(), lv.random.nextGaussian());
                    if (dir.lengthSqr() < 1.0E-4) {
                        continue;
                    }
                    Vec3 q = head.add(dir.normalize().scale(radius));
                    lv.sendParticles(ParticleTypes.END_ROD, q.x, q.y, q.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
                if (age == 60) {
                    lv.playSound(null, head.x, head.y, head.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 8.0f, 0.6f);
                }
                if (age == 80) {
                    lv.playSound(null, head.x, head.y, head.z, SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 8.0f, 0.5f);
                }
            }

            // Disparo
            if (age == 100) {
                lv.playSound(null, aim.x, aim.y, aim.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 8.0f, 0.6f);
                lv.playSound(null, aim.x, aim.y, aim.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 8.0f, 0.8f);
                for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(aim, aim).inflate(10.0),
                        x -> MagicUtil.canHurt(x, player))) {
                    e.invulnerableTime = 0;
                    MagicManager.hurtNoCharge(e, lv.damageSources().indirectMagic(player, player), 70.0f);
                    e.push(0.0, 1.2, 0.0);
                    e.hurtMarked = true;
                }
                crater(lv, aim, CRATER_RADIUS);
                for (int i = 0; i < 3; i++) {
                    lv.sendParticles(ParticleTypes.EXPLOSION_EMITTER, aim.x + (i - 1) * 3.0, aim.y + 1.0, aim.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
                lv.sendParticles(ParticleTypes.FLASH, head.x, head.y, head.z, 1, 0.0, 0.0, 0.0, 0.0);
                lv.sendParticles(ParticleTypes.END_ROD, aim.x, aim.y + 1.0, aim.z, 80, 3.0, 2.0, 3.0, 0.3);
            }
            if (age >= 100 && age < 125) {
                MagicUtil.line(lv, head, aim, YELLOW, 0.5);
                MagicUtil.line(lv, head, aim, ParticleTypes.END_ROD, 0.7);
                double wave = (age - 100) * 0.7;
                for (int i = 0; i < 40; i++) {
                    double a = i * Math.PI * 2.0 / 40.0;
                    lv.sendParticles(ORANGE, aim.x + Math.cos(a) * wave, aim.y + 0.4, aim.z + Math.sin(a) * wave,
                            1, 0.0, 0.0, 0.0, 0.0);
                }
            }

            // Pétalos curativos
            if (age >= 125) {
                for (int i = 0; i < 10; i++) {
                    double ox = (lv.random.nextDouble() - 0.5) * 32.0;
                    double oz = (lv.random.nextDouble() - 0.5) * 32.0;
                    lv.sendParticles(ParticleTypes.CHERRY_LEAVES, pos.x + ox, pos.y + 4.0 + lv.random.nextDouble() * 12.0,
                            pos.z + oz, 1, 0.0, 0.0, 0.0, 0.0);
                }
                if (age % 20 == 0) {
                    for (Player ally : lv.getEntitiesOfClass(Player.class, new AABB(pos, pos).inflate(16.0, 12.0, 16.0))) {
                        MagicManager.healAlly(player, ally, 3.0f, false);
                        ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0));
                        lv.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + 1.8, ally.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
                    }
                }
            }
        });
        return def.cooldown;
    }

    /** Noche de Mil Alas: cae la noche, miles de cuervos desgarran a los enemigos y un tajo final los remata. */
    public static int noche(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        final double radius = 18.0;
        final int duration = 240;

        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 2));
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, duration, 0));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, duration, 1));
        for (Player ally : level.getEntitiesOfClass(Player.class, player.getBoundingBox().inflate(radius, 8.0, radius))) {
            if (ally != player) {
                ally.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, duration, 0));
                ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 0));
            }
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius, 8.0, radius),
                x -> MagicUtil.canHurt(x, player))) {
            CrowSpells.infect(level, e, player);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 3.0f, 0.5f);

        ZoneManager.add(level, () -> player.isAlive() ? player.position() : null, duration, (lv, pos, age) -> {
            // Anillos de cuervos
            for (int k = 0; k < 5; k++) {
                double rr = radius * (0.35 + 0.15 * k);
                double y = pos.y + 1.5 + k * 2.2;
                int dir = k % 2 == 0 ? 1 : -1;
                for (int i = 0; i < 7; i++) {
                    double a = dir * age * 0.12 + i * Math.PI * 2.0 / 7.0 + k;
                    lv.sendParticles(i % 3 == 0 ? PURPLE : BLACK, pos.x + Math.cos(a) * rr,
                            y + Math.sin(age * 0.15 + i) * 0.8, pos.z + Math.sin(a) * rr, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
            // Lluvia de plumas
            for (int i = 0; i < 10; i++) {
                double ox = (lv.random.nextDouble() - 0.5) * 2.0 * radius;
                double oz = (lv.random.nextDouble() - 0.5) * 2.0 * radius;
                if (ox * ox + oz * oz < radius * radius) {
                    lv.sendParticles(ParticleTypes.ASH, pos.x + ox, pos.y + 10.0 + lv.random.nextDouble() * 4.0,
                            pos.z + oz, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
            AABB area = new AABB(pos, pos).inflate(radius, 8.0, radius);

            // Tajos de alas
            if (age % 10 == 5) {
                for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, area, x -> MagicUtil.canHurt(x, player))) {
                    if (e.position().subtract(pos).horizontalDistanceSqr() > radius * radius) {
                        continue;
                    }
                    float damage = CrowSpells.isTracked(e, lv.getGameTime()) ? 9.0f : 4.5f;
                    e.invulnerableTime = 0;
                    MagicManager.hurtNoCharge(e, lv.damageSources().indirectMagic(player, player), damage);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0));
                    lv.sendParticles(BLACK, e.getX(), e.getY() + 1.0, e.getZ(), 8, 0.4, 0.6, 0.4, 0.0);
                    lv.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + 1.0, e.getZ(), 6, 0.3, 0.5, 0.3, 0.2);
                }
                lv.playSound(null, player.blockPosition(), SoundEvents.PHANTOM_BITE, SoundSource.PLAYERS, 1.5f, 0.7f);
            }
            if (age % 40 == 0) {
                lv.playSound(null, player.blockPosition(), SoundEvents.PHANTOM_AMBIENT, SoundSource.PLAYERS, 2.0f, 0.5f);
            }

            // Tajo final
            if (age == duration - 5) {
                for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, area, x -> MagicUtil.canHurt(x, player))) {
                    if (e.position().subtract(pos).horizontalDistanceSqr() > radius * radius) {
                        continue;
                    }
                    e.invulnerableTime = 0;
                    MagicManager.hurtNoCharge(e, lv.damageSources().indirectMagic(player, player), 25.0f);
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                }
                for (int i = 0; i < 90; i++) {
                    double a = i * Math.PI * 2.0 / 90.0;
                    for (double r = 3.0; r <= radius; r += 3.0) {
                        lv.sendParticles(i % 2 == 0 ? BLACK : PURPLE, pos.x + Math.cos(a) * r, pos.y + 1.0,
                                pos.z + Math.sin(a) * r, 1, 0.0, 0.3, 0.0, 0.02);
                    }
                }
                lv.playSound(null, player.blockPosition(), SoundEvents.WITHER_DEATH, SoundSource.PLAYERS, 3.0f, 0.7f);
            }
        });
        return def.cooldown;
    }

    private UltimateSpells() {
    }
}
