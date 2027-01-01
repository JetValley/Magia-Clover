package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.registry.ModEntities;
import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Leviatán del Abismo: serpiente marina colosal. Martillazos, barridos, géiseres con aviso, remolino y mareas. */
public class LeviatanEntity extends ColossusEntity {
    public LeviatanEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.deathTicks = 140;
    }

    public static AttributeSupplier.Builder attributes() {
        return baseAttributes(1900, 0.2, 20);
    }

    @Override
    protected String modelId() {
        return "leviatan";
    }

    @Override
    protected String[] triggerAnims() {
        return new String[]{"slam", "sweep", "geyser", "whirl", "summon", "awaken"};
    }

    @Override
    protected double hpBase() {
        return 1900;
    }

    @Override
    protected double hpPerExtra() {
        return 700;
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
        return "LEVIATÁN DEL ABISMO";
    }

    @Override
    public int bossTheme() {
        return 9;
    }

    @Override
    public String bossSubtitle() {
        return switch (phase()) {
            case 1 -> "Guardián de la Marea Profunda";
            case 2 -> "El océano se alza";
            default -> "La Gran Marea";
        };
    }

    @Override
    protected String awakenMessage() {
        return "El Leviatán despierta: «Las profundidades no olvidan a quien las perturba.»";
    }

    @Override
    protected String defeatedMessage() {
        return "≈ El Leviatán se deshace en marea y el templo respira de nuevo.";
    }

    @Override
    protected void giveRelics(ServerPlayer p) {
        giveItem(p, new ItemStack(ModItems.SEA_SCALE.get(), 3 + random.nextInt(3)));
        giveItem(p, new ItemStack(ModItems.BLACK_PEARL.get(), 1 + random.nextInt(2)));
        if (!p.getInventory().contains(new ItemStack(ModItems.TIDE_PEARL.get()))) {
            giveItem(p, new ItemStack(ModItems.TIDE_PEARL.get()));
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
            level().addParticle(ParticleTypes.BUBBLE, getX() + (random.nextDouble() - 0.5) * 8, getY() + 1 + random.nextDouble() * 10,
                    getZ() + (random.nextDouble() - 0.5) * 8, 0, 0.05, 0);
            level().addParticle(ParticleTypes.FALLING_WATER, getX() + (random.nextDouble() - 0.5) * 6, getY() + 6 + random.nextDouble() * 5,
                    getZ() + (random.nextDouble() - 0.5) * 6, 0, -0.1, 0);
        }
        if (isDeadOrDying() && tickCount % 2 == 0) {
            level().addParticle(ParticleTypes.SPLASH, getX() + (random.nextDouble() - 0.5) * 7, getY() + random.nextDouble() * 10, getZ() + (random.nextDouble() - 0.5) * 7, 0, 0.05, 0);
        }
    }

    @Override
    protected void awakenEffects(ServerLevel sl, int remaining) {
        if (remaining % 4 == 0) {
            sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 1, getZ(), 30, 4.5, 0.5, 4.5, 0.4);
        }
        if (remaining == 40) {
            playAt(sl, position(), SoundEvents.ENDER_DRAGON_GROWL, 6.0f, 0.5f);
            playAt(sl, position(), SoundEvents.GENERIC_SPLASH, 6.0f, 0.4f);
            shockwave(position(), 20, 6, 1.4f);
        }
    }

    @Override
    protected void chooseAttack(ServerLevel sl, LivingEntity t) {
        double d = distanceTo(t);
        int ph = phase();
        int roll = random.nextInt(100);
        int minions = sl.getEntitiesOfClass(DungeonMobEntity.class, getBoundingBox().inflate(70, 30, 70), DungeonMobEntity::isMinion).size();
        if (ph >= 3 && roll < 20) {
            start("tide", "whirl");
        } else if (ph >= 2 && roll < 38) {
            start("whirl", "whirl");
        } else if (minions < 3 && roll < 46 && ph >= 2) {
            start("summon", "summon");
        } else if (d < 12 && roll < 70) {
            String nm = random.nextBoolean() ? "slam" : "sweep";
            start(nm, nm);
        } else if (roll < 88) {
            start("geyser", "geyser");
        } else {
            start("slam", "slam");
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
                    Vec3 c = position().add(Vec3.directionFromRotation(0, getYRot()).scale(9));
                    playAt(sl, c, SoundEvents.GENERIC_SPLASH, 6.0f, 0.5f);
                    playAt(sl, c, SoundEvents.GENERIC_EXPLODE, 4.0f, 0.6f);
                    shockwave(new Vec3(c.x, getY(), c.z), 20, 13, 1.8f);
                    sl.sendParticles(ParticleTypes.SPLASH, c.x, c.y + 0.5, c.z, 200, 5, 0.5, 5, 0.8);
                    sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
                    smash(sl, c, 9, 0.35);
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
                    playAt(sl, position(), SoundEvents.GENERIC_SPLASH, 4.0f, 0.5f);
                    Vec3 dir = Vec3.directionFromRotation(0, getYRot());
                    for (int i = -8; i <= 8; i++) {
                        Vec3 d2 = dir.yRot((float) -Math.toRadians(i * 8));
                        for (double s = 3; s < 19; s += 1.6) {
                            sl.sendParticles(ParticleTypes.SPLASH, getX() + d2.x * s, getY() + 1.4, getZ() + d2.z * s, 2, 0.3, 0.5, 0.3, 0.05);
                            sl.sendParticles(ParticleTypes.BUBBLE_POP, getX() + d2.x * s, getY() + 1.8, getZ() + d2.z * s, 1, 0.2, 0.3, 0.2, 0.02);
                        }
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
            case "geyser" -> {
                if (attackTick < 14) {
                    faceTarget(t, 8f);
                }
                if (attackTick == 14) {
                    playAt(sl, position(), SoundEvents.WARDEN_SONIC_BOOM, 3.0f, 0.5f);
                    Vec3 dir = new Vec3(t.getX() - getX(), 0, t.getZ() - getZ()).normalize();
                    double dist = Math.hypot(t.getX() - getX(), t.getZ() - getZ());
                    int n = (int) Math.min(12, Math.max(5, dist / 3.2));
                    for (int i = 1; i <= n; i++) {
                        double s = 4 + i * (dist / n);
                        queueBlast(getX() + dir.x * s, getY(), getZ() + dir.z * s, 22 + i * 4, 2.6, 11, Style.WATER, false);
                    }
                    int extra = 2 + 2 * phase() + playerCount(sl);
                    for (int i = 0; i < extra; i++) {
                        Player p = pickPlayer(sl);
                        if (p != null) {
                            queueBlast(p.getX() + (random.nextDouble() - 0.5) * 6, p.getY(), p.getZ() + (random.nextDouble() - 0.5) * 6, 34 + i * 7, 2.8, 11, Style.WATER, false);
                        }
                    }
                }
                if (attackTick >= 60) {
                    end(phaseCooldown(55));
                }
            }
            case "whirl" -> {
                // remolino: arrastra a todos hacia el centro y estalla
                if (attackTick >= 20 && attackTick < 84) {
                    for (Player p : players(sl, 34)) {
                        Vec3 to = position().subtract(p.position());
                        double dist = Math.hypot(to.x, to.z);
                        if (dist > 3.5) {
                            Vec3 pull = new Vec3(to.x, 0, to.z).normalize().scale(0.13);
                            Vec3 swirl = new Vec3(-to.z, 0, to.x).normalize().scale(0.05);
                            p.setDeltaMovement(p.getDeltaMovement().add(pull).add(swirl));
                            p.hurtMarked = true;
                        }
                    }
                    double a = attackTick * 0.5;
                    for (int k = 0; k < 3; k++) {
                        double r = 5 + k * 5;
                        sl.sendParticles(ParticleTypes.SPLASH, getX() + Math.cos(a + k * 2) * r, getY() + 0.6, getZ() + Math.sin(a + k * 2) * r, 6, 0.4, 0.3, 0.4, 0.1);
                        sl.sendParticles(ParticleTypes.BUBBLE, getX() + Math.cos(a + k * 2 + 1) * r, getY() + 1.2, getZ() + Math.sin(a + k * 2 + 1) * r, 3, 0.3, 0.6, 0.3, 0.05);
                    }
                    if (attackTick % 10 == 0) {
                        playAt(sl, position(), SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, 4.0f, 0.7f);
                    }
                }
                if (attackTick == 88) {
                    playAt(sl, position(), SoundEvents.GENERIC_EXPLODE, 5.0f, 0.5f);
                    playAt(sl, position(), SoundEvents.GENERIC_SPLASH, 6.0f, 0.4f);
                    shockwave(position(), 18, 12, 2.2f);
                    sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 1, getZ(), 300, 7, 1, 7, 1.0);
                    for (Player p : players(sl, 12)) {
                        if (p.distanceTo(this) < 9) {
                            p.hurt(damageSources().mobAttack(this), dmg(16));
                        }
                    }
                }
                if (attackTick >= 100) {
                    end(phaseCooldown(70));
                }
            }
            case "tide" -> {
                // gran marea: tres olas concéntricas y géiseres a los pies de todos
                if (attackTick == 24 || attackTick == 46 || attackTick == 68) {
                    playAt(sl, position(), SoundEvents.ENDER_DRAGON_GROWL, 4.0f, 0.6f);
                    shockwave(position(), 14 + (attackTick - 24) / 2.0, 11, 1.6f);
                }
                if (attackTick >= 26 && attackTick < 110 && attackTick % 6 == 0) {
                    for (Player p : players(sl, 50)) {
                        queueBlast(p.getX() + (random.nextDouble() - 0.5) * 6, p.getY(), p.getZ() + (random.nextDouble() - 0.5) * 6, 26, 2.4, 11, Style.WATER, false);
                    }
                }
                if (attackTick >= 130) {
                    end(phaseCooldown(70));
                }
            }
            case "summon" -> {
                if (attackTick == 30) {
                    playAt(sl, position(), SoundEvents.CONDUIT_ACTIVATE, 5.0f, 0.5f);
                    int n = 3 + playerCount(sl) / 2;
                    for (int i = 0; i < n; i++) {
                        double a = i * Math.PI * 2 / n;
                        spawnMinion(sl, ModEntities.CANGREJO.get(), getX() + Math.cos(a) * 8, getZ() + Math.sin(a) * 8, t);
                    }
                    if (phase() >= 3) {
                        for (int i = 0; i < 2; i++) {
                            spawnMinion(sl, ModEntities.MEDUSA.get(), getX() + (random.nextDouble() - 0.5) * 14, getZ() + (random.nextDouble() - 0.5) * 14, t);
                        }
                    }
                }
                if (attackTick >= 52) {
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
        sl.sendParticles(ParticleTypes.SPLASH, x, getY() + 1, z, 20, 0.5, 0.7, 0.5, 0.1);
    }
}
