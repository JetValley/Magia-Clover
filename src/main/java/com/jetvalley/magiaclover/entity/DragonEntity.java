package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.magic.TideQuest;
import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Dragón de la Marea Primera: jefe del Santuario del Dragón. Mordiscos, cola, aliento, lluvia de gotas y gran diluvio. */
public class DragonEntity extends ColossusEntity {
    private Vec3 beamDir = Vec3.ZERO;

    public DragonEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.deathTicks = 160;
    }

    public static AttributeSupplier.Builder attributes() {
        return baseAttributes(2600, 0.22, 22);
    }

    @Override
    protected String modelId() {
        return "dragon_marea";
    }

    @Override
    protected String[] triggerAnims() {
        return new String[]{"bite", "tail", "breath", "flap", "slam", "roar", "awaken"};
    }

    @Override
    protected double hpBase() {
        return 2600;
    }

    @Override
    protected double hpPerExtra() {
        return 900;
    }

    @Override
    protected int phaseFor(float r) {
        return r > 0.66f ? 1 : r > 0.33f ? 2 : 3;
    }

    @Override
    protected double chaseSpeed() {
        return phase() == 3 ? 1.35 : 1.05;
    }

    @Override
    protected double meleeRange() {
        return 19;
    }

    @Override
    public String bossTitle() {
        return "DRAGÓN DE LA MAREA PRIMERA";
    }

    @Override
    public int bossTheme() {
        return 9;
    }

    @Override
    public String bossSubtitle() {
        return switch (phase()) {
            case 1 -> "Guardián de Ilhara";
            case 2 -> "El cielo se vuelve mar";
            default -> "Diluvio";
        };
    }

    @Override
    protected String awakenMessage() {
        return "El Dragón de la Marea despierta: «Demuestra que el agua te reconoce.»";
    }

    @Override
    protected String defeatedMessage() {
        return "≈ El Dragón se deshace en lluvia y la marea te reconoce. Vuelve con Ilhara.";
    }

    @Override
    protected void onPhase(ServerLevel sl, int ph) {
        triggerAnim("action", "roar");
    }

    @Override
    protected void giveRelics(ServerPlayer p) {
        giveItem(p, new ItemStack(ModItems.SEA_SCALE.get(), 4 + random.nextInt(3)));
        giveItem(p, new ItemStack(ModItems.BLACK_PEARL.get(), 1));
        if (TideQuest.stage(p) == 2) {
            TideQuest.setStage(p, 3);
            p.displayClientMessage(Component.translatable("msg.magiaclover.tide_dragon_down"), false);
        }
    }

    @Override
    protected ParticleOptions waveParticle() {
        return ParticleTypes.SPLASH;
    }

    @Override
    protected ParticleOptions deathParticle() {
        return ParticleTypes.BUBBLE_POP;
    }

    @Override
    protected void clientTick() {
        if (!isDormant() && !isDeadOrDying() && tickCount % 2 == 0) {
            level().addParticle(ParticleTypes.FALLING_WATER, getX() + (random.nextDouble() - 0.5) * 10, getY() + 5 + random.nextDouble() * 6,
                    getZ() + (random.nextDouble() - 0.5) * 10, 0, -0.1, 0);
            level().addParticle(ParticleTypes.BUBBLE, getX() + (random.nextDouble() - 0.5) * 8, getY() + 1 + random.nextDouble() * 8,
                    getZ() + (random.nextDouble() - 0.5) * 8, 0, 0.05, 0);
        }
    }

    @Override
    protected void awakenEffects(ServerLevel sl, int remaining) {
        if (remaining % 4 == 0) {
            sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 1, getZ(), 30, 5, 0.5, 5, 0.4);
        }
        if (remaining == 40) {
            playAt(sl, position(), SoundEvents.ENDER_DRAGON_GROWL, 7.0f, 0.6f);
            playAt(sl, position(), SoundEvents.GENERIC_SPLASH, 6.0f, 0.4f);
            shockwave(position(), 30, 6, 1.4f);
        }
    }

    @Override
    protected void chooseAttack(ServerLevel sl, LivingEntity t) {
        double d = distanceTo(t);
        int ph = phase();
        int roll = random.nextInt(100);
        if (ph >= 3 && roll < 16) {
            start("deluge", "roar");
        } else if (ph >= 2 && roll < 32) {
            start("rain", "flap");
        } else if (d < 20 && roll < 62) {
            String nm = random.nextBoolean() ? "bite" : "tail";
            start(nm, nm);
        } else if (roll < 80) {
            start("breath", "breath");
        } else if (roll < 90 && ph >= 2) {
            start("rain", "flap");
        } else {
            start("slam", "slam");
        }
    }

    private Player pickPlayer(ServerLevel sl) {
        var list = players(sl, 60);
        return list.isEmpty() ? null : list.get(random.nextInt(list.size()));
    }

    @Override
    protected void progressAttack(ServerLevel sl, LivingEntity t) {
        switch (attack) {
            case "bite" -> {
                if (attackTick < 16) {
                    faceTarget(t, 8f);
                }
                if (attackTick == 16) {
                    playAt(sl, position(), SoundEvents.PLAYER_ATTACK_STRONG, 6.0f, 0.4f);
                    Vec3 dir = Vec3.directionFromRotation(0, getYRot());
                    Vec3 c = position().add(dir.scale(16));
                    sl.sendParticles(ParticleTypes.SPLASH, c.x, getY() + 3, c.z, 120, 2.5, 1.5, 2.5, 0.5);
                    for (Player p : players(sl, 30)) {
                        Vec3 rel = p.position().subtract(position());
                        double dist = Math.hypot(rel.x, rel.z);
                        if (dist < 24 && dist > 0.5) {
                            double ang = Math.acos(Math.max(-1, Math.min(1, (rel.x * dir.x + rel.z * dir.z) / dist)));
                            if (ang < Math.toRadians(42)) {
                                p.hurt(damageSources().mobAttack(this), dmg(16));
                                p.setDeltaMovement(p.getDeltaMovement().add(new Vec3(rel.x, 0, rel.z).normalize().scale(1.6).add(0, 0.5, 0)));
                                p.hurtMarked = true;
                            }
                        }
                    }
                }
                if (attackTick >= 36) {
                    end(phaseCooldown(46));
                }
            }
            case "tail" -> {
                if (attackTick < 14) {
                    faceTarget(t, 6f);
                }
                if (attackTick == 22) {
                    playAt(sl, position(), SoundEvents.PLAYER_ATTACK_SWEEP, 6.0f, 0.4f);
                    playAt(sl, position(), SoundEvents.GENERIC_SPLASH, 5.0f, 0.5f);
                    shockwave(position(), 25, 12, 2.0f);
                    for (int i = 0; i < 24; i++) {
                        double a = i * Math.PI / 12;
                        sl.sendParticles(ParticleTypes.SPLASH, getX() + Math.cos(a) * 18, getY() + 1.4, getZ() + Math.sin(a) * 12, 6, 0.6, 0.6, 0.6, 0.2);
                    }
                }
                if (attackTick >= 42) {
                    end(phaseCooldown(50));
                }
            }
            case "breath" -> {
                if (attackTick < 20) {
                    faceTarget(t, 7f);
                    beamDir = new Vec3(t.getX() - getX(), 0, t.getZ() - getZ()).normalize();
                }
                if (attackTick == 18) {
                    playAt(sl, position(), SoundEvents.WARDEN_SONIC_BOOM, 4.0f, 0.5f);
                }
                if (attackTick >= 24 && attackTick <= 70) {
                    double sweep = phase() >= 2 ? Math.toRadians((attackTick - 47) * 0.9) : 0;
                    Vec3 dir = beamDir.yRot((float) sweep);
                    Vec3 head = new Vec3(getX() + dir.x * 10, getY() + 15, getZ() + dir.z * 10);
                    for (double s = 0; s < 44; s += 1.4) {
                        Vec3 pt = head.add(dir.x * s, -s * 0.36, dir.z * s);
                        sl.sendParticles(ParticleTypes.SPLASH, pt.x, pt.y, pt.z, 3, 0.25 + s * 0.02, 0.2, 0.25 + s * 0.02, 0.1);
                        if (s % 4.2 < 1.4) {
                            sl.sendParticles(ParticleTypes.BUBBLE_POP, pt.x, pt.y, pt.z, 1, 0.2, 0.2, 0.2, 0.02);
                        }
                    }
                    if (attackTick % 6 == 0) {
                        playAt(sl, position(), SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 4.0f, 0.6f);
                        for (Player p : players(sl, 50)) {
                            Vec3 rel = p.position().subtract(position());
                            double dist = Math.hypot(rel.x, rel.z);
                            if (dist > 3 && dist < 46) {
                                double ang = Math.acos(Math.max(-1, Math.min(1, (rel.x * dir.x + rel.z * dir.z) / dist)));
                                if (ang < Math.toRadians(11 + 100 / Math.max(6.0, dist))) {
                                    p.hurt(damageSources().indirectMagic(this, this), dmg(6));
                                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                                    p.setDeltaMovement(p.getDeltaMovement().add(dir.x * 0.5, 0.15, dir.z * 0.5));
                                    p.hurtMarked = true;
                                }
                            }
                        }
                    }
                    if (attackTick % 12 == 0) {
                        queueBlast(getX() + dir.x * 34, getY(), getZ() + dir.z * 34, 16, 3.4, 10, Style.WATER, false);
                    }
                }
                if (attackTick >= 84) {
                    end(phaseCooldown(60));
                }
            }
            case "rain" -> {
                // aleteo: lluvia de gotas gigantes con aviso sobre todos los jugadores y el campo
                if (attackTick == 14) {
                    playAt(sl, position(), SoundEvents.ENDER_DRAGON_FLAP, 6.0f, 0.5f);
                }
                if (attackTick >= 20 && attackTick < 96 && attackTick % 4 == 0) {
                    for (Player p : players(sl, 55)) {
                        queueBlast(p.getX() + (random.nextDouble() - 0.5) * 7, p.getY(), p.getZ() + (random.nextDouble() - 0.5) * 7, 26, 2.6, 10, Style.WATER, false);
                    }
                    for (int i = 0; i < 2; i++) {
                        double a = random.nextDouble() * Math.PI * 2;
                        double r = 6 + random.nextDouble() * 30;
                        queueBlast(arenaCenter.getX() + Math.cos(a) * r, floorY + 1, arenaCenter.getZ() + Math.sin(a) * r, 30, 3.2, 10, Style.WATER, false);
                    }
                }
                if (attackTick % 8 == 0 && attackTick >= 14 && attackTick < 90) {
                    sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 20, getZ(), 60, 14, 1, 14, 0.2);
                    sl.sendParticles(ParticleTypes.FALLING_WATER, getX(), getY() + 14, getZ(), 40, 14, 1, 14, 0.0);
                }
                if (attackTick >= 110) {
                    end(phaseCooldown(66));
                }
            }
            case "slam" -> {
                if (attackTick < 16) {
                    faceTarget(t, 6f);
                }
                if (attackTick == 25) {
                    playAt(sl, position(), SoundEvents.GENERIC_EXPLODE, 6.0f, 0.5f);
                    playAt(sl, position(), SoundEvents.GENERIC_SPLASH, 6.0f, 0.4f);
                    shockwave(position(), 34, 14, 2.0f);
                    sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.5, getZ(), 260, 7, 0.5, 7, 0.9);
                    sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1, getZ(), 1, 0, 0, 0, 0);
                    smash(sl, position(), 14, 0.3);
                    for (Player p : players(sl, 22)) {
                        if (p.distanceTo(this) < 14) {
                            p.hurt(damageSources().mobAttack(this), dmg(14));
                        }
                    }
                }
                if (attackTick >= 44) {
                    end(phaseCooldown(58));
                }
            }
            case "deluge" -> {
                // gran diluvio: olas concéntricas, géiseres a los pies de todos y un remolino final
                if (attackTick == 26 || attackTick == 48 || attackTick == 70) {
                    playAt(sl, position(), SoundEvents.ENDER_DRAGON_GROWL, 6.0f, 0.5f);
                    shockwave(position(), 24 + (attackTick - 26) / 2.0, 12, 1.7f);
                }
                if (attackTick >= 28 && attackTick < 120 && attackTick % 5 == 0) {
                    for (Player p : players(sl, 60)) {
                        queueBlast(p.getX() + (random.nextDouble() - 0.5) * 5, p.getY(), p.getZ() + (random.nextDouble() - 0.5) * 5, 24, 2.6, 11, Style.WATER, false);
                    }
                }
                if (attackTick >= 40 && attackTick < 100) {
                    for (Player p : players(sl, 40)) {
                        Vec3 to = position().subtract(p.position());
                        double dist = Math.hypot(to.x, to.z);
                        if (dist > 5) {
                            p.setDeltaMovement(p.getDeltaMovement().add(new Vec3(to.x, 0, to.z).normalize().scale(0.09)));
                            p.hurtMarked = true;
                        }
                    }
                }
                if (attackTick == 104) {
                    playAt(sl, position(), SoundEvents.GENERIC_EXPLODE, 6.0f, 0.5f);
                    shockwave(position(), 30, 14, 2.4f);
                    sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 1, getZ(), 400, 8, 1, 8, 1.0);
                }
                if (attackTick >= 140) {
                    end(phaseCooldown(70));
                }
            }
            default -> end(40);
        }
    }
}
