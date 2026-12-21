package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.registry.ModEntities;
import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Yggra, la Raíz Eterna: ent colosal. Golpes que parten el suelo, raíces con aviso, esporas y retoños. */
public class YggraEntity extends ColossusEntity {
    public YggraEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.deathTicks = 120;
    }

    public static AttributeSupplier.Builder attributes() {
        return baseAttributes(1800, 0.2, 20);
    }

    @Override
    protected String modelId() {
        return "yggra";
    }

    @Override
    protected String[] triggerAnims() {
        return new String[]{"slam", "sweep", "roots", "spores", "summon", "awaken"};
    }

    @Override
    protected double hpBase() {
        return 1800;
    }

    @Override
    protected double hpPerExtra() {
        return 650;
    }

    @Override
    protected int phaseFor(float r) {
        return r > 0.66f ? 1 : r > 0.33f ? 2 : 3;
    }

    @Override
    protected double chaseSpeed() {
        return phase() == 3 ? 1.3 : 1.0;
    }

    @Override
    protected double meleeRange() {
        return 11;
    }

    @Override
    public String bossTitle() {
        return "YGGRA, LA RAÍZ ETERNA";
    }

    @Override
    public int bossTheme() {
        return 1;
    }

    @Override
    public String bossSubtitle() {
        return switch (phase()) {
            case 1 -> "Madre del Bosque";
            case 2 -> "Las raíces despiertan";
            default -> "La Floración Final";
        };
    }

    @Override
    protected String awakenMessage() {
        return "Yggra despierta: «El bosque recuerda a quienes pisan su corazón.»";
    }

    @Override
    protected String defeatedMessage() {
        return "☘ Yggra se desploma y el bosque vuelve a dormir.";
    }

    @Override
    protected void giveRelics(ServerPlayer p) {
        giveItem(p, new ItemStack(ModItems.ROOT_ESSENCE.get(), 3 + random.nextInt(3)));
        if (!p.getInventory().contains(new ItemStack(ModItems.YGGRA_SEED.get()))) {
            giveItem(p, new ItemStack(ModItems.YGGRA_SEED.get()));
        }
    }

    @Override
    protected ParticleOptions waveParticle() {
        return ParticleTypes.COMPOSTER;
    }

    @Override
    protected ParticleOptions deathParticle() {
        return ParticleTypes.SPORE_BLOSSOM_AIR;
    }

    @Override
    protected void clientTick() {
        if (!isDormant() && !isDeadOrDying() && tickCount % 2 == 0) {
            level().addParticle(ParticleTypes.SPORE_BLOSSOM_AIR, getX() + (random.nextDouble() - 0.5) * 8, getY() + 2 + random.nextDouble() * 9,
                    getZ() + (random.nextDouble() - 0.5) * 8, 0, -0.04, 0);
        }
        if (isDeadOrDying() && tickCount % 2 == 0) {
            level().addParticle(ParticleTypes.COMPOSTER, getX() + (random.nextDouble() - 0.5) * 7, getY() + random.nextDouble() * 10, getZ() + (random.nextDouble() - 0.5) * 7, 0, 0.05, 0);
        }
    }

    @Override
    protected void awakenEffects(ServerLevel sl, int remaining) {
        super.awakenEffects(sl, remaining);
        if (remaining == 40) {
            playAt(sl, position(), SoundEvents.RAVAGER_ROAR, 6.0f, 0.4f);
            playAt(sl, position(), SoundEvents.ENDER_DRAGON_GROWL, 5.0f, 0.55f);
            shockwave(position(), 20, 6, 1.4f);
            smash(sl, position(), 8, 0.3);
        }
        if (remaining % 3 == 0) {
            sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 6, getZ(), 12, 4, 5, 4, 0.01);
        }
    }

    @Override
    protected void chooseAttack(ServerLevel sl, LivingEntity t) {
        double d = distanceTo(t);
        int ph = phase();
        int roll = random.nextInt(100);
        int minions = sl.getEntitiesOfClass(DungeonMobEntity.class, getBoundingBox().inflate(70, 30, 70), DungeonMobEntity::isMinion).size();
        if (ph >= 3 && roll < 22) {
            start("thorns", "summon");
        } else if (minions < 3 && roll < 26 && ph >= 2) {
            start("summon", "summon");
        } else if (d < 12 && roll < 55) {
            String nm = random.nextBoolean() ? "slam" : "sweep";
            start(nm, nm);
        } else if (roll < 75) {
            start("roots", "roots");
        } else if (d < 18) {
            start("slam", "slam");
        } else {
            start("spores", "spores");
        }
    }

    @Override
    protected void progressAttack(ServerLevel sl, LivingEntity t) {
        switch (attack) {
            case "slam" -> {
                if (attackTick < 20) {
                    faceTarget(t, 6f);
                }
                if (attackTick == 21) {
                    Vec3 f = Vec3.directionFromRotation(0, getYRot()).scale(8.5);
                    Vec3 c = position().add(f);
                    playAt(sl, c, SoundEvents.ANVIL_LAND, 5.0f, 0.4f);
                    playAt(sl, c, SoundEvents.GENERIC_EXPLODE, 5.0f, 0.5f);
                    shockwave(new Vec3(c.x, getY(), c.z), 21, 14, 1.8f);
                    smash(sl, c, 10, 0.4);
                    sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
                    for (Player p : players(sl, 22)) {
                        if (p.distanceToSqr(c.x, c.y, c.z) < 7 * 7) {
                            p.hurt(damageSources().mobAttack(this), dmg(14));
                        }
                    }
                }
                if (attackTick >= 44) {
                    end(phaseCooldown(60));
                }
            }
            case "sweep" -> {
                if (attackTick < 22) {
                    faceTarget(t, 7f);
                }
                if (attackTick == 23) {
                    playAt(sl, position(), SoundEvents.PLAYER_ATTACK_SWEEP, 6.0f, 0.4f);
                    playAt(sl, position(), SoundEvents.AZALEA_LEAVES_BREAK, 4.0f, 0.5f);
                    Vec3 dir = Vec3.directionFromRotation(0, getYRot());
                    for (int i = -8; i <= 8; i++) {
                        double a = Math.toRadians(i * 8);
                        Vec3 d2 = dir.yRot((float) -a);
                        for (double s = 3; s < 19; s += 1.6) {
                            sl.sendParticles(ParticleTypes.COMPOSTER, getX() + d2.x * s, getY() + 1.8, getZ() + d2.z * s, 1, 0.2, 0.5, 0.2, 0.02);
                            sl.sendParticles(ParticleTypes.CLOUD, getX() + d2.x * s, getY() + 1.3, getZ() + d2.z * s, 1, 0.1, 0.1, 0.1, 0.02);
                        }
                        smash(sl, position().add(d2.scale(9)).add(0, 0, 0), 3.5, 0.18);
                    }
                    for (Player p : players(sl, 22)) {
                        Vec3 rel = p.position().subtract(position());
                        double dist = Math.hypot(rel.x, rel.z);
                        if (dist < 19 && dist > 1) {
                            double ang = Math.acos(Math.max(-1, Math.min(1, (rel.x * dir.x + rel.z * dir.z) / dist)));
                            if (ang < Math.toRadians(75) && p.getY() < getY() + 5) {
                                p.hurt(damageSources().mobAttack(this), dmg(13));
                                Vec3 kn = new Vec3(rel.x, 0, rel.z).normalize().scale(2.1).add(0, 0.6, 0);
                                p.setDeltaMovement(p.getDeltaMovement().add(kn));
                                p.hurtMarked = true;
                            }
                        }
                    }
                }
                if (attackTick >= 48) {
                    end(phaseCooldown(55));
                }
            }
            case "roots" -> {
                if (attackTick < 14) {
                    faceTarget(t, 8f);
                }
                if (attackTick == 14) {
                    playAt(sl, position(), SoundEvents.ROOTED_DIRT_BREAK, 5.0f, 0.4f);
                    Vec3 dir = new Vec3(t.getX() - getX(), 0, t.getZ() - getZ()).normalize();
                    double dist = Math.hypot(t.getX() - getX(), t.getZ() - getZ());
                    int n = (int) Math.min(12, Math.max(5, dist / 3.2));
                    for (int i = 1; i <= n; i++) {
                        double s = 4 + i * (dist / n);
                        queueBlast(getX() + dir.x * s, getY(), getZ() + dir.z * s, 22 + i * 4, 2.6, 11, Style.ROOT, true);
                    }
                    int extra = 2 + 2 * phase() + playerCount(sl);
                    for (int i = 0; i < extra; i++) {
                        Player p = pickPlayer(sl);
                        if (p != null) {
                            queueBlast(p.getX() + (random.nextDouble() - 0.5) * 6, p.getY(), p.getZ() + (random.nextDouble() - 0.5) * 6, 34 + i * 7, 2.8, 11, Style.ROOT, true);
                        }
                    }
                }
                if (attackTick >= 52) {
                    end(phaseCooldown(55));
                }
            }
            case "spores" -> {
                if (attackTick == 20) {
                    playAt(sl, position(), SoundEvents.WARDEN_SONIC_BOOM, 3.0f, 0.4f);
                    sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 6, getZ(), 120, 6, 5, 6, 0.1);
                    int n = 3 + phase();
                    for (int i = 0; i < n; i++) {
                        Player p = pickPlayer(sl);
                        double ox = p != null ? p.getX() : getX() + (random.nextDouble() - 0.5) * 20;
                        double oz = p != null ? p.getZ() : getZ() + (random.nextDouble() - 0.5) * 20;
                        addZone(ox + (random.nextDouble() - 0.5) * 6, getY(), oz + (random.nextDouble() - 0.5) * 6, 5.5, 180, true);
                    }
                    addZone(getX(), getY(), getZ(), 7, 120, true);
                }
                if (attackTick >= 56) {
                    end(phaseCooldown(60));
                }
            }
            case "summon" -> {
                if (attackTick == 30) {
                    playAt(sl, position(), SoundEvents.EVOKER_PREPARE_SUMMON, 5.0f, 0.5f);
                    int n = 3 + playerCount(sl) / 2;
                    for (int i = 0; i < n; i++) {
                        double a = i * Math.PI * 2 / n;
                        spawnMinion(sl, ModEntities.BROTE.get(), getX() + Math.cos(a) * 8, getZ() + Math.sin(a) * 8, t);
                    }
                    if (phase() >= 3) {
                        for (int i = 0; i < 2; i++) {
                            spawnMinion(sl, ModEntities.ESPORA.get(), getX() + (random.nextDouble() - 0.5) * 14, getZ() + (random.nextDouble() - 0.5) * 14, t);
                        }
                    }
                }
                if (attackTick >= 52) {
                    end(phaseCooldown(70));
                }
            }
            case "thorns" -> {
                if (attackTick >= 26 && attackTick < 110 && attackTick % 5 == 0) {
                    for (Player p : players(sl, 50)) {
                        queueBlast(p.getX() + (random.nextDouble() - 0.5) * 8, p.getY(), p.getZ() + (random.nextDouble() - 0.5) * 8, 26, 2.4, 11, Style.THORN, false);
                    }
                    if (attackTick % 15 == 0 && arenaCenter != null) {
                        queueBlast(arenaCenter.getX() + (random.nextDouble() - 0.5) * arenaR, floorY + 1, arenaCenter.getZ() + (random.nextDouble() - 0.5) * arenaR, 30, 4.0, 11, Style.THORN, false);
                    }
                }
                if (attackTick == 30) {
                    playAt(sl, position(), SoundEvents.RAVAGER_ROAR, 5.0f, 0.5f);
                }
                if (attackTick >= 130) {
                    end(phaseCooldown(70));
                }
            }
            default -> end(40);
        }
    }

    private Player pickPlayer(ServerLevel sl) {
        var list = players(sl, 55);
        return list.isEmpty() ? null : list.get(random.nextInt(list.size()));
    }

    private void spawnMinion(ServerLevel sl, EntityType<? extends DungeonMobEntity> type, double x, double z, LivingEntity target) {
        DungeonMobEntity m = type.create(sl);
        if (m == null) {
            return;
        }
        m.moveTo(x, getY() + 0.5, z, random.nextFloat() * 360, 0);
        m.setMinion(true);
        m.finalizeSpawn(sl, sl.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
        m.setTarget(target);
        sl.addFreshEntity(m);
        sl.sendParticles(ParticleTypes.COMPOSTER, x, getY() + 1, z, 20, 0.5, 0.7, 0.5, 0.1);
    }
}
