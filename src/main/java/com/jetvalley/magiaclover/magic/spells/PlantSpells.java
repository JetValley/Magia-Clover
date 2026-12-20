package com.jetvalley.magiaclover.magic.spells;

import com.jetvalley.magiaclover.magic.MagicUtil;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.jetvalley.magiaclover.magic.ZoneManager;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Hechizos del Grimorio de Plantas. */
public final class PlantSpells {
    private static final DustParticleOptions GREEN = MagicUtil.dust(0.35f, 1.0f, 0.5f, 1.5f);
    private static final DustParticleOptions DARK_GREEN = MagicUtil.dust(0.15f, 0.6f, 0.2f, 1.2f);
    private static final DustParticleOptions PINK = MagicUtil.dust(1.0f, 0.55f, 0.75f, 1.2f);
    private static final DustParticleOptions RED = MagicUtil.dust(0.85f, 0.1f, 0.2f, 1.3f);

    /** Cañón de Flor Mágica: rayo de maná que atraviesa a los enemigos. */
    public static int canon(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 start = player.getEyePosition().add(look.scale(1.5)).add(0, -0.3, 0);
        Vec3 end = MagicUtil.trace(player, look, 30).end();
        Vec3 delta = end.subtract(start);
        double length = Math.max(delta.length(), 0.5);
        Vec3 dir = delta.normalize();

        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, start.x, start.y, start.z, 14, 0.4, 0.4, 0.4, 0.0);
        level.sendParticles(PINK, start.x, start.y, start.z, 10, 0.3, 0.3, 0.3, 0.0);

        Set<LivingEntity> hit = new HashSet<>();
        for (double t = 0; t <= length; t += 0.5) {
            Vec3 q = start.add(dir.scale(t));
            level.sendParticles(GREEN, q.x, q.y, q.z, 2, 0.1, 0.1, 0.1, 0.0);
            if (((int) (t * 2)) % 3 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, q.x, q.y, q.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
            hit.addAll(level.getEntitiesOfClass(LivingEntity.class, new AABB(q, q).inflate(0.8),
                    e -> MagicUtil.canHurt(e, player)));
        }
        for (LivingEntity target : hit) {
            target.invulnerableTime = 0;
            target.hurt(level.damageSources().indirectMagic(player, player), 10.0f);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT,
                SoundSource.PLAYERS, 1.0f, 1.4f);
        return def.cooldown;
    }

    /** Látigo de Enredaderas: daño directo y jala al enemigo hacia ti. */
    public static int latigo(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        LivingEntity target = MagicUtil.targetEntity(player, 14);
        if (target == null) {
            MagicUtil.msg(player, "Sin objetivo a la vista.");
            return -1;
        }
        ServerLevel level = player.serverLevel();
        Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.6)).add(0, -0.4, 0);
        MagicUtil.line(level, hand, MagicUtil.mid(target), DARK_GREEN, 0.35);

        target.invulnerableTime = 0;
        target.hurt(level.damageSources().indirectMagic(player, player), 5.0f);
        Vec3 pull = player.position().subtract(target.position());
        pull = new Vec3(pull.x, 0, pull.z).normalize().scale(0.9);
        target.setDeltaMovement(pull.x, 0.3, pull.z);
        target.hurtMarked = true;

        level.playSound(null, player.blockPosition(), SoundEvents.GRASS_BREAK, SoundSource.PLAYERS, 1.0f, 0.8f);
        return def.cooldown;
    }

    /** Dionea Voraz: planta que muerde sola a los enemigos cercanos y cura a los aliados. */
    public static int dionea(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        Vec3 base = player.position().add(flat.scale(3.0));

        ZoneManager.add(level, () -> base, 160, (lv, pos, age) -> {
            double open = (age % 20 < 4) ? 0.1 : 0.7;
            for (int i = 0; i < 6; i++) {
                lv.sendParticles(DARK_GREEN, pos.x, pos.y + i * 0.2, pos.z, 1, 0.03, 0.0, 0.03, 0.0);
            }
            for (int k = 0; k < 7; k++) {
                double along = -0.6 + k * 0.2;
                Vec3 spot = pos.add(flat.scale(along));
                lv.sendParticles(RED, spot.x, pos.y + 1.2 + open * 0.5, spot.z, 1, 0.0, 0.0, 0.0, 0.0);
                lv.sendParticles(RED, spot.x, pos.y + 1.2 - open * 0.5, spot.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
            if (age % 20 == 10) {
                LivingEntity best = null;
                double bestDist = Double.MAX_VALUE;
                for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(5.0),
                        x -> MagicUtil.canHurt(x, player))) {
                    double dist = e.position().distanceToSqr(pos);
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = e;
                    }
                }
                if (best != null) {
                    best.invulnerableTime = 0;
                    best.hurt(lv.damageSources().indirectMagic(player, player), 4.0f);
                    lv.sendParticles(ParticleTypes.CRIT, best.getX(), best.getY() + 1.0, best.getZ(),
                            10, 0.3, 0.3, 0.3, 0.1);
                    lv.playSound(null, best.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT,
                            SoundSource.PLAYERS, 0.8f, 0.6f);
                    for (Player ally : lv.getEntitiesOfClass(Player.class, new AABB(pos, pos).inflate(8.0))) {
                        ally.heal(1.0f);
                        lv.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + 1.8, ally.getZ(),
                                1, 0.2, 0.1, 0.2, 0.0);
                    }
                }
            }
        });
        level.playSound(null, player.blockPosition(), SoundEvents.BIG_DRIPLEAF_PLACE, SoundSource.PLAYERS, 1.0f, 0.7f);
        return def.cooldown;
    }

    /** Poste de Flores Mágicas: resalta a los seres vivos cercanos. */
    public static int poste(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        int count = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(24.0),
                x -> x != player && x.isAlive())) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
            level.sendParticles(PINK, e.getX(), e.getY() + e.getBbHeight() + 0.3, e.getZ(), 6, 0.2, 0.2, 0.2, 0.0);
            count++;
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0, player.getZ(),
                25, 1.5, 0.8, 1.5, 0.0);
        MagicUtil.msg(player, "Flores marcaron " + count + " seres vivos.");
        return def.cooldown;
    }

    /** Cortina de Flores: escudo de absorción para ti y tus aliados cercanos. */
    public static int cortina(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        for (Player ally : level.getEntitiesOfClass(Player.class, player.getBoundingBox().inflate(8.0))) {
            ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8.0;
                level.sendParticles(PINK, ally.getX() + Math.cos(a) * 1.0, ally.getY() + 0.2 + (i % 4) * 0.5,
                        ally.getZ() + Math.sin(a) * 1.0, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.2f);
        return def.cooldown;
    }

    /** Cesta de Flores Sanadoras: zona que cura a los jugadores dentro durante 6 segundos. */
    public static int cesta(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        Vec3 center = player.position();
        ZoneManager.add(level, () -> center, 120, (lv, pos, age) -> {
            if (age % 4 == 0) {
                for (int i = 0; i < 18; i++) {
                    double a = i * Math.PI / 9.0;
                    lv.sendParticles(PINK, pos.x + Math.cos(a) * 6.0, pos.y + 0.2, pos.z + Math.sin(a) * 6.0,
                            1, 0.0, 0.0, 0.0, 0.0);
                }
                lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.x, pos.y + 1.0, pos.z, 4, 3.0, 0.8, 3.0, 0.0);
            }
            if (age % 20 == 0) {
                for (Player ally : lv.getEntitiesOfClass(Player.class, new AABB(pos, pos).inflate(6.0, 3.0, 6.0))) {
                    ally.heal(2.0f);
                    lv.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + 1.8, ally.getZ(),
                            2, 0.2, 0.1, 0.2, 0.0);
                }
            }
        });
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS, 1.0f, 1.0f);
        return def.cooldown;
    }

    private PlantSpells() {
    }
}
