package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.registry.ModItems;
import com.jetvalley.magiaclover.world.TowerData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * Guardián de la Torre: un enorme tomo viviente que custodia la biblioteca. Duerme sobre el altar hasta que se
 * acerca alguien que ya tiene grimorio ("el libro te eligió, ahora demuestra tu valía"). Tres fases:
 * porrazo y rayos de saber, tomos vivos que invoca, y lluvia de libros.
 */
public class GuardianEntity extends Monster implements GeoEntity, MagiaBoss {
    private static final EntityDataAccessor<Boolean> DORMANT = SynchedEntityData.defineId(GuardianEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(GuardianEntity.class, EntityDataSerializers.INT);
    private static final int DEATH_TICKS = 60;
    private static final int AWAKEN_TICKS = 44;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar = new ServerBossEvent(Component.literal("Guardián de la Torre"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);

    private String attack = "";
    private int attackTick;
    private int cooldown = 60;
    private int awakening;
    private int idle;
    private Vec3 beamDir = Vec3.ZERO;
    private final List<double[]> rainSpots = new ArrayList<>();

    public GuardianEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 400.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 8.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DORMANT, false);
        entityData.define(PHASE, 1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 24.0f));
    }

    @Override
    public boolean bossActive() {
        return !isDormant() && !isDeadOrDying();
    }

    @Override
    public String bossTitle() {
        return "GUARDIÁN DE LA TORRE";
    }

    @Override
    public int bossTheme() {
        return 0;
    }

    @Override
    public int bossPhase() {
        return phase();
    }

    @Override
    public String bossSubtitle() {
        return switch (phase()) {
            case 1 -> "Archivista de los Grimorios";
            case 2 -> "Los tomos despiertan";
            default -> "La biblioteca enfurece";
        };
    }

    public boolean isDormant() {
        return entityData.get(DORMANT);
    }

    public void setDormant(boolean d) {
        entityData.set(DORMANT, d);
    }

    public int phase() {
        return entityData.get(PHASE);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("dormant", isDormant());
        tag.putInt("phase", phase());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setDormant(tag.getBoolean("dormant"));
        entityData.set(PHASE, Math.max(1, tag.getInt("phase")));
        if (hasCustomName()) {
            bar.setName(getDisplayName());
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isDormant() || awakening > 0) {
            return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        bar.removePlayer(p);
    }

    // ---------- lógica ----------
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (!isDormant() && tickCount % 3 == 0 && !isDeadOrDying()) {
                level().addParticle(ParticleTypes.ENCHANT, getX() + (random.nextDouble() - 0.5) * 3, getY() + 1 + random.nextDouble() * 3,
                        getZ() + (random.nextDouble() - 0.5) * 3, 0, 0.1, 0);
            }
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        bar.setVisible(!isDormant());
        bar.setProgress(Math.max(0f, getHealth() / getMaxHealth()));
        if (isDeadOrDying()) {
            return;
        }
        if (isDormant()) {
            getNavigation().stop();
            if (tickCount % 10 == 0) {
                for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(7, 4, 7))) {
                    if (!p.isSpectator() && !p.isCreative() || p.isCreative() && !p.isSpectator()) {
                        if (p instanceof ServerPlayer sp && MagicCapability.of(sp).hasBook()) {
                            awaken(sl);
                            break;
                        }
                    }
                }
            }
            return;
        }
        if (awakening > 0) {
            awakening--;
            getNavigation().stop();
            if (awakening == AWAKEN_TICKS - 20) {
                sl.playSound(null, blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.6f, 0.7f);
            }
            if (awakening % 4 == 0) {
                sl.sendParticles(ParticleTypes.ENCHANT, getX(), getY() + 2, getZ(), 12, 1.5, 1.5, 1.5, 0.6);
            }
            return;
        }
        if (tickCount % 20 == 0) {
            boolean any = false;
            for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(24, 70, 24))) {
                if (p.isAlive() && !p.isSpectator()) {
                    any = true;
                    break;
                }
            }
            idle = any ? 0 : idle + 20;
            if (idle >= 200) {
                idle = 0;
                resetFight(sl);
                return;
            }
        }
        updatePhase(sl);
        if (tickCount % 20 == 0 && (getTarget() == null || !getTarget().isAlive())) {
            Player best = null;
            double bd = 1600;
            for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(32, 16, 32))) {
                if (p.isCreative() || p.isSpectator() || !p.isAlive()) {
                    continue;
                }
                double d = p.distanceToSqr(this);
                if (d < bd) {
                    bd = d;
                    best = p;
                }
            }
            setTarget(best);
        }
        tickRain(sl);
        var t = getTarget();
        if (t == null || !t.isAlive()) {
            attack = "";
            return;
        }
        if (attack.isEmpty()) {
            getLookControl().setLookAt(t, 30, 30);
            if (distanceToSqr(t) > 9.0 && tickCount % 5 == 0) {
                getNavigation().moveTo(t, phase() == 3 ? 1.35 : 1.0);
            } else if (distanceToSqr(t) <= 9.0) {
                getNavigation().stop();
            }
            if (--cooldown <= 0) {
                chooseAttack(sl, t);
            }
        } else {
            progressAttack(sl, t);
        }
    }

    private void updatePhase(ServerLevel sl) {
        float r = getHealth() / getMaxHealth();
        int ph = r > 0.6f ? 1 : r > 0.3f ? 2 : 3;
        if (ph != phase()) {
            entityData.set(PHASE, ph);
            sl.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 2.0f, 0.6f);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 2, getZ(), 1, 0, 0, 0, 0);
            triggerAnim("action", "summon");
            for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(8))) {
                p.setDeltaMovement(p.getDeltaMovement().add(p.position().subtract(position()).normalize().scale(1.2).add(0, 0.5, 0)));
                p.hurtMarked = true;
            }
            attack = "";
            cooldown = 40;
        }
    }

    private void awaken(ServerLevel sl) {
        int n = 0;
        for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(40, 20, 40))) {
            if (!p.isSpectator()) {
                n++;
            }
        }
        double hp = 400 + 130 * Math.max(0, n - 1);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
        setHealth((float) hp);
        setDormant(false);
        awakening = AWAKEN_TICKS;
        sealTower(sl);
        triggerAnim("action", "awaken");
        for (ServerPlayer sp : sl.players()) {
            if (sp.distanceToSqr(this) < 2500) {
                sp.displayClientMessage(Component.literal("El Guardián despierta: «El libro te eligió. Ahora demuestra tu valía.»"), false);
            }
        }
    }

    private boolean nearTower(ServerLevel sl) {
        var td = TowerData.get(sl.getServer().overworld());
        return td.built && Math.abs(getX() - td.center.getX()) < 25 && Math.abs(getZ() - td.center.getZ()) < 25;
    }

    private void sealTower(ServerLevel sl) {
        if (nearTower(sl)) {
            com.jetvalley.magiaclover.world.TowerBuilder.seal(sl.getServer().overworld());
        }
    }

    /** Si todos los jugadores caen o se van, el Guardián se duerme, se cura y abre la puerta. */
    private void resetFight(ServerLevel sl) {
        setDormant(true);
        setTarget(null);
        attack = "";
        rainSpots.clear();
        entityData.set(PHASE, 1);
        setHealth(getMaxHealth());
        cooldown = 60;
        if (nearTower(sl)) {
            com.jetvalley.magiaclover.world.TowerBuilder.unseal(sl.getServer().overworld());
        }
        for (Vex v : sl.getEntitiesOfClass(Vex.class, getBoundingBox().inflate(40))) {
            if (v.hasCustomName()) {
                v.discard();
            }
        }
    }

    private void chooseAttack(ServerLevel sl, net.minecraft.world.entity.LivingEntity t) {
        double d = distanceTo(t);
        int ph = phase();
        int minions = sl.getEntitiesOfClass(Vex.class, getBoundingBox().inflate(40)).size();
        int roll = random.nextInt(100);
        if (ph >= 3 && roll < 28) {
            start("rain", "summon");
        } else if (ph >= 2 && minions < 3 && roll < 30) {
            start("summon", "summon");
        } else if (d < 5.5 && roll < 70) {
            start("slam", "slam");
        } else {
            start("beam", "cast");
        }
    }

    private void start(String name, String anim) {
        attack = name;
        attackTick = 0;
        getNavigation().stop();
        triggerAnim("action", anim);
    }

    private void end() {
        attack = "";
        cooldown = phase() == 1 ? 60 : phase() == 2 ? 45 : 28;
    }

    private float dmg(float base) {
        return base * (1f + 0.15f * (phase() - 1));
    }

    private void progressAttack(ServerLevel sl, net.minecraft.world.entity.LivingEntity t) {
        attackTick++;
        switch (attack) {
            case "slam" -> {
                getLookControl().setLookAt(t, 40, 40);
                if (attackTick == 17) {
                    sl.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2.0f, 0.5f);
                    sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.5f, 0.8f);
                    for (int i = 0; i < 48; i++) {
                        double a = i * Math.PI / 24;
                        for (double r = 1.5; r <= 7; r += 1.75) {
                            sl.sendParticles(ParticleTypes.CLOUD, getX() + Math.cos(a) * r, getY() + 0.2, getZ() + Math.sin(a) * r, 1, 0.05, 0.1, 0.05, 0.02);
                        }
                    }
                    sl.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.3, getZ(), 6, 2, 0.1, 2, 0);
                    for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(7, 2, 7))) {
                        if (!p.isCreative() && !p.isSpectator() && p.distanceTo(this) < 7.5f) {
                            p.hurt(damageSources().mobAttack(this), dmg(16));
                            p.setDeltaMovement(p.getDeltaMovement().add(p.position().subtract(position()).normalize().scale(1.4).add(0, 0.7, 0)));
                            p.hurtMarked = true;
                        }
                    }
                }
                if (attackTick >= 30) {
                    end();
                }
            }
            case "beam" -> {
                if (attackTick < 20) {
                    getLookControl().setLookAt(t, 40, 40);
                    Vec3 from = position().add(0, 3.0, 0);
                    beamDir = t.getEyePosition().subtract(from).normalize();
                }
                Vec3 from = position().add(0, 3.0, 0);
                if (attackTick <= 32 && attackTick % 2 == 0) {
                    for (double s = 1; s < 28; s += 1.4) {
                        Vec3 p = from.add(beamDir.scale(s));
                        sl.sendParticles(attackTick > 24 ? ParticleTypes.WITCH : ParticleTypes.ENCHANT, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0);
                    }
                }
                if (attackTick == 32) {
                    sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 3.0f, 0.5f);
                    sl.playSound(null, blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.0f, 1.6f);
                    for (double s = 0.5; s < 30; s += 0.5) {
                        Vec3 p = from.add(beamDir.scale(s));
                        sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 2, 0.1, 0.1, 0.1, 0.02);
                        sl.sendParticles(ParticleTypes.GLOW, p.x, p.y, p.z, 1, 0.2, 0.2, 0.2, 0.02);
                    }
                    for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(32))) {
                        if (p.isCreative() || p.isSpectator()) {
                            continue;
                        }
                        Vec3 rel = p.getBoundingBox().getCenter().subtract(from);
                        double along = rel.dot(beamDir);
                        if (along > 0 && along < 30 && rel.subtract(beamDir.scale(along)).length() < 1.6) {
                            p.hurt(damageSources().indirectMagic(this, this), dmg(14));
                            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50));
                        }
                    }
                }
                if (attackTick >= 42) {
                    end();
                }
            }
            case "summon" -> {
                if (attackTick == 30) {
                    sl.playSound(null, blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 2.0f, 0.7f);
                    for (int i = 0; i < 3; i++) {
                        Vex v = EntityType.VEX.create(sl);
                        if (v != null) {
                            double a = i * Math.PI * 2 / 3 + random.nextDouble();
                            v.moveTo(getX() + Math.cos(a) * 3, getY() + 2.5, getZ() + Math.sin(a) * 3, 0, 0);
                            v.setCustomName(Component.literal("Tomo Vivo"));
                            v.setLimitedLife(900);
                            v.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                            v.finalizeSpawn(sl, sl.getCurrentDifficultyAt(v.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
                            v.setTarget(t);
                            sl.addFreshEntity(v);
                            sl.sendParticles(ParticleTypes.ENCHANT, v.getX(), v.getY() + 0.5, v.getZ(), 20, 0.4, 0.4, 0.4, 0.5);
                        }
                    }
                }
                if (attackTick >= 48) {
                    end();
                }
            }
            case "rain" -> {
                if (attackTick >= 20 && attackTick < 110 && attackTick % 5 == 0) {
                    for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(32, 16, 32))) {
                        if (p.isCreative() || p.isSpectator()) {
                            continue;
                        }
                        rainSpots.add(new double[]{p.getX() + (random.nextDouble() - 0.5) * 7, p.getY(), p.getZ() + (random.nextDouble() - 0.5) * 7, 16});
                    }
                }
                if (attackTick >= 124) {
                    end();
                }
            }
            default -> end();
        }
    }

    private void tickRain(ServerLevel sl) {
        var it = rainSpots.iterator();
        while (it.hasNext()) {
            double[] s = it.next();
            s[3]--;
            if (s[3] > 0) {
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3 + s[3] * 0.3;
                    sl.sendParticles(ParticleTypes.ENCHANT, s[0] + Math.cos(a) * 1.6, s[1] + 0.2 + (16 - s[3]) * 0.05, s[2] + Math.sin(a) * 1.6, 1, 0, 0, 0, 0);
                }
                sl.sendParticles(ParticleTypes.WITCH, s[0], s[1] + 12 * (s[3] / 16.0), s[2], 2, 0.3, 0.3, 0.3, 0);
            } else {
                sl.playSound(null, s[0], s[1], s[2], SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 2.0f, 0.6f);
                sl.playSound(null, s[0], s[1], s[2], SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.6f, 1.2f);
                sl.sendParticles(ParticleTypes.CRIT, s[0], s[1] + 0.3, s[2], 30, 0.9, 0.2, 0.9, 0.3);
                sl.sendParticles(ParticleTypes.EXPLOSION, s[0], s[1] + 0.3, s[2], 1, 0, 0, 0, 0);
                for (Player p : sl.getEntitiesOfClass(Player.class, new AABB(s[0] - 2.3, s[1] - 2, s[2] - 2.3, s[0] + 2.3, s[1] + 3, s[2] + 2.3))) {
                    if (!p.isCreative() && !p.isSpectator()) {
                        p.hurt(damageSources().indirectMagic(this, this), dmg(11));
                    }
                }
                it.remove();
            }
        }
    }

    // ---------- muerte y recompensas ----------
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            ServerLevel sl = (ServerLevel) level();
            bar.setVisible(false);
            var td = TowerData.get(sl.getServer().overworld());
            td.guardianState = 2;
            td.guardianDeadTime = sl.getGameTime();
            td.setDirty();
            sl.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_DEATH, SoundSource.HOSTILE, 1.5f, 0.6f);
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level().isClientSide) {
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        if (deathTime % 5 == 0) {
            sl.sendParticles(ParticleTypes.ENCHANT, getX(), getY() + 2, getZ(), 25, 1.4, 1.6, 1.4, 0.7);
            sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 6, 1.2, 1, 1.2, 0.02);
        }
        if (deathTime >= DEATH_TICKS && !isRemoved()) {
            reward(sl);
            if (nearTower(sl)) {
                var portal = com.jetvalley.magiaclover.registry.ModEntities.BOOK_PORTAL.get().create(sl);
                if (portal != null) {
                    var td = TowerData.get(sl.getServer().overworld());
                    portal.moveTo(td.center.getX() + 8.5, td.floorY + 0.5, td.center.getZ() + 0.5, 0, 0);
                    sl.addFreshEntity(portal);
                }
            }
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 2, getZ(), 1, 0, 0, 0, 0);
            remove(RemovalReason.KILLED);
        }
    }

    /** Recompensas: puntos de habilidad, Páginas Antiguas y experiencia. Nunca un grimorio de 4 hojas. */
    private void reward(ServerLevel sl) {
        for (ServerPlayer p : sl.players()) {
            if (p.distanceToSqr(this) > 60 * 60 || p.isSpectator()) {
                continue;
            }
            var magic = MagicCapability.of(p);
            if (magic.hasBook()) {
                magic.keptPoints += 2;
                com.jetvalley.magiaclover.magic.MagicManager.sync(p);
            }
            int pages = 4 + random.nextInt(4);
            ItemStack st = new ItemStack(ModItems.ANCIENT_PAGE.get(), pages);
            if (!p.getInventory().add(st)) {
                p.drop(st, false);
            }
            ExperienceOrb.award(sl, p.position(), 400);
            p.displayClientMessage(Component.literal("☘ El Guardián cae. +2 puntos de habilidad y " + pages + " Páginas Antiguas."), false);
        }
    }

    // ---------- GeckoLib ----------
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 6, state -> {
            if (isDeadOrDying()) {
                return state.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation.guardian.death"));
            }
            if (isDormant()) {
                return state.setAndContinue(RawAnimation.begin().thenLoop("animation.guardian.dormant"));
            }
            if (state.isMoving()) {
                return state.setAndContinue(RawAnimation.begin().thenLoop("animation.guardian.walk"));
            }
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation.guardian.idle"));
        }));
        controllers.add(new AnimationController<>(this, "action", 3, state -> PlayState.STOP)
                .triggerableAnim("slam", RawAnimation.begin().then("animation.guardian.attack_slam", Animation.LoopType.PLAY_ONCE))
                .triggerableAnim("cast", RawAnimation.begin().then("animation.guardian.attack_cast", Animation.LoopType.PLAY_ONCE))
                .triggerableAnim("summon", RawAnimation.begin().then("animation.guardian.summon", Animation.LoopType.PLAY_ONCE))
                .triggerableAnim("awaken", RawAnimation.begin().then("animation.guardian.awaken", Animation.LoopType.PLAY_ONCE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
