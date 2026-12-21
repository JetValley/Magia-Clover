package com.jetvalley.magiaclover.magic.spells;

import com.jetvalley.magiaclover.magic.MagicManager;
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
        final float pw = MagicManager.power(magic);
        Vec3 end = MagicUtil.trace(player, look, 30 * (0.8 + 0.4 * pw)).end();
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
            hit.addAll(level.getEntitiesOfClass(LivingEntity.class, new AABB(q, q).inflate(0.8 * Math.min(1.8, 0.7 + 0.3 * pw)),
                    e -> MagicUtil.canHurt(e, player)));
        }
        for (LivingEntity target : hit) {
            target.invulnerableTime = 0;
            target.hurt(level.damageSources().indirectMagic(player, player), 10.0f * pw);
        }
        com.jetvalley.magiaclover.network.SpellFxPacket.send(level, "canon_flor", start, end, 16);
        level.playSound(null, player.blockPosition(), com.jetvalley.magiaclover.registry.ModSounds.CANON_SHOT.get(),
                SoundSource.PLAYERS, 1.2f, 1.0f);
        return def.cooldown;
    }

    /** Látigo de Enredaderas: daño directo y jala al enemigo hacia ti. */
    public static int latigo(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        final float pw = MagicManager.power(magic);
        LivingEntity target = MagicUtil.targetEntity(player, 14 * (0.8 + 0.4 * pw));
        if (target == null) {
            MagicUtil.msg(player, "Sin objetivo a la vista.");
            return -1;
        }
        ServerLevel level = player.serverLevel();
        Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.6)).add(0, -0.4, 0);
        com.jetvalley.magiaclover.network.SpellFxPacket.send(level, "latigo_vides", hand, MagicUtil.mid(target), 15);

        target.invulnerableTime = 0;
        target.hurt(level.damageSources().indirectMagic(player, player), 5.0f * pw);
        // la enredadera se engancha al enemigo y lo arrastra hacia ti durante 12 ticks; luego lo suelta
        final LivingEntity hooked = target;
        ZoneManager.add(level, () -> hooked.position(), 13, (lv, pos, age) -> {
            if (!hooked.isAlive() || !player.isAlive()) {
                return;
            }
            if (age < 12) {
                Vec3 pull = player.position().subtract(hooked.position());
                double dist = pull.length();
                if (dist > 2.2) {
                    pull = new Vec3(pull.x, 0, pull.z).normalize().scale(0.55);
                    hooked.setDeltaMovement(pull.x, hooked.getDeltaMovement().y, pull.z);
                    hooked.hurtMarked = true;
                }
                if (age >= 3 && age % 3 == 0) {
                    Vec3 h = player.getEyePosition().add(player.getLookAngle().scale(0.6)).add(0, -0.4, 0);
                    com.jetvalley.magiaclover.network.SpellFxPacket.send(lv, "latigo_vides", h, MagicUtil.mid(hooked), 5);
                }
            }
        });
        target.hurtMarked = true;

        level.playSound(null, player.blockPosition(), com.jetvalley.magiaclover.registry.ModSounds.LATIGO_WHIP.get(), SoundSource.PLAYERS, 1.2f, 1.0f);
        return def.cooldown;
    }

    /** Dionea Voraz: planta que muerde sola a los enemigos cercanos y cura a los aliados. */
    public static int dionea(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
        // trampa: brota donde apuntas (hasta 14 bloques) y espera
        Vec3 end = MagicUtil.trace(player, look, 14).end();
        final Vec3 base = end;
        final Vec3 faceDir = flat;

        com.jetvalley.magiaclover.network.SpellFxPacket.send(level, "dionea_voraz", base, base.add(faceDir), 260);
        ZoneManager.add(level, () -> base, 260, (lv, pos, age) -> {
            if (age >= 12 && age % 20 == 12) {
                LivingEntity best = null;
                double bestDist = Double.MAX_VALUE;
                for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(6.0, 3.0, 6.0),
                        x -> MagicUtil.canHurt(x, player))) {
                    double dist = e.position().distanceToSqr(pos);
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = e;
                    }
                }
                if (best != null) {
                    com.jetvalley.magiaclover.network.SpellFxPacket.send(lv, "dionea_bite", pos, best.position(), 40);
                    com.jetvalley.magiaclover.network.SpellFxPacket.send(lv, "dionea_root", pos, player.position(), 24);
                    // la planta gira, muerde y retiene a la presa en su boca
                    final LivingEntity prey = best;
                    for (int k = 0; k < 4; k++) {
                        final int delay = 5 + k * 6;
                        com.jetvalley.magiaclover.magic.ZoneManager.add(lv, () -> prey.position(), delay + 1, (lv2, p2, a2) -> {
                            if (a2 == delay && prey.isAlive()) {
                                prey.invulnerableTime = 0;
                                prey.hurt(lv2.damageSources().indirectMagic(player, player), 2.0f);
                                Vec3 mouth = pos.add(0, 1.0, 0);
                                Vec3 pull = mouth.subtract(prey.position()).scale(0.35);
                                prey.setDeltaMovement(pull.x, Math.max(0.05, pull.y), pull.z);
                                prey.hurtMarked = true;
                                lv2.sendParticles(ParticleTypes.CRIT, prey.getX(), prey.getY() + 1.0, prey.getZ(), 8, 0.3, 0.3, 0.3, 0.1);
                                lv2.playSound(null, prey.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.8f, 0.6f);
                                lv2.playSound(null, prey.blockPosition(), com.jetvalley.magiaclover.registry.ModSounds.DIONEA_BITE.get(), SoundSource.PLAYERS, 1.2f, 1.0f);
                            }
                        });
                    }
                    best.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 5));
                    for (Player ally : lv.getEntitiesOfClass(Player.class, new AABB(pos, pos).inflate(40.0), p -> com.jetvalley.magiaclover.magic.Party.friendly(p, player))) {
                        MagicManager.healAlly(player, ally, 1.0f, true);
                        lv.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + 1.8, ally.getZ(), 1, 0.2, 0.1, 0.2, 0.0);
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
            com.jetvalley.magiaclover.network.SpellFxPacket.sendFollow(level, "poste_flores", e.position(), e.position().add(0, e.getBbHeight(), 0), 70, e.getId());
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0, player.getZ(),
                25, 1.5, 0.8, 1.5, 0.0);
        MagicUtil.msg(player, "Flores marcaron " + count + " seres vivos.");
        return def.cooldown;
    }

    /** Cortina de Flores: escudo de absorción para ti y tus aliados cercanos. */
    public static int cortina(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        for (Player ally : level.getEntitiesOfClass(Player.class, player.getBoundingBox().inflate(8.0), p -> com.jetvalley.magiaclover.magic.Party.friendly(p, player))) {
            ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, def.cooldown, 2));
            com.jetvalley.magiaclover.network.SpellFxPacket.send(level, "cortina_flores", ally.position(), ally.position(), def.cooldown);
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
        com.jetvalley.magiaclover.network.SpellFxPacket.send(level, "cesta_flores", center, center, 120);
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
                for (Player ally : lv.getEntitiesOfClass(Player.class, new AABB(pos, pos).inflate(6.0, 3.0, 6.0), p -> com.jetvalley.magiaclover.magic.Party.friendly(p, player))) {
                    MagicManager.healAlly(player, ally, 2.0f, true);
                    lv.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + 1.8, ally.getZ(),
                            2, 0.2, 0.1, 0.2, 0.0);
                }
            }
        });
        level.playSound(null, player.blockPosition(), com.jetvalley.magiaclover.registry.ModSounds.CESTA_BLOOM.get(), SoundSource.PLAYERS, 1.2f, 1.0f);
        return def.cooldown;
    }

    private static final DustParticleOptions WHITE = MagicUtil.dust(1.0f, 1.0f, 0.95f, 1.2f);

    /** Túnica de Princesa Sanadora (secreto): vestido de flores que te regenera y sana a los aliados cercanos. */
    public static int tunica(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        int duration = 600;
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, duration, 1));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, duration, 1));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration, 0));
        com.jetvalley.magiaclover.network.SpellFxPacket.send(level, "tunica_princesa", player.position(), player.position(), duration);
        ZoneManager.add(level, () -> player.isAlive() ? player.position() : null, duration, (lv, pos, age) -> {
            for (int i = 0; i < 8; i++) {
                double a = age * 0.25 + i * Math.PI / 4.0;
                double h = (i * 0.17 + age * 0.05) % 1.3;
                double r = 0.25 + (1.3 - h) * 0.55;
                lv.sendParticles(i % 2 == 0 ? PINK : WHITE, pos.x + Math.cos(a) * r, pos.y + h,
                        pos.z + Math.sin(a) * r, 1, 0.0, 0.0, 0.0, 0.0);
            }
            if (age % 20 == 0) {
                for (Player ally : lv.getEntitiesOfClass(Player.class, new AABB(pos, pos).inflate(10.0, 4.0, 10.0), p -> com.jetvalley.magiaclover.magic.Party.friendly(p, player))) {
                    MagicManager.healAlly(player, ally, 2.0f, true);
                    ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0));
                    lv.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + 1.8, ally.getZ(),
                            2, 0.2, 0.1, 0.2, 0.0);
                }
            }
        });
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5f, 1.3f);
        level.sendParticles(PINK, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.6, 0.8, 0.6, 0.1);
        return def.cooldown;
    }

    private PlantSpells() {
    }
}
