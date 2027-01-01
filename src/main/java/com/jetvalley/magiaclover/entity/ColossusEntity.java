package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.registry.ModItems;
import com.jetvalley.magiaclover.world.DungeonManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Jefe colosal: base común de Yggra y Morvath. Gestiona el sueño, el despertar, las fases, el movimiento directo
 * (sin pathfinding), y las herramientas destructivas: ondas de choque, explosiones con aviso, nubes de efecto,
 * bloques temporales y destrozo del escenario.
 */
public abstract class ColossusEntity extends Monster implements GeoEntity, MagiaBoss {
    protected static final EntityDataAccessor<Boolean> DORMANT = SynchedEntityData.defineId(ColossusEntity.class, EntityDataSerializers.BOOLEAN);
    protected static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(ColossusEntity.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    protected String attack = "";
    protected int attackTick;
    protected int cooldown = 80;
    protected int awakening;
    protected int idleTicks;
    protected BlockPos arenaCenter;
    protected int arenaR = 30;
    protected int floorY;
    protected int instanceId = -1;
    protected boolean arenaSet;
    protected int deathTicks = 110;

    // herramientas
    protected final List<Wave> waves = new ArrayList<>();
    protected final List<Blast> blasts = new ArrayList<>();
    protected final List<Zone> zones = new ArrayList<>();
    protected final List<Temp> temps = new ArrayList<>();

    protected ColossusEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        setMaxUpStep(2.6f);
        this.noCulling = true;
    }

    public static AttributeSupplier.Builder baseAttributes(double hp, double speed, double dmg) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, hp)
                .add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.ATTACK_DAMAGE, dmg)
                .add(Attributes.FOLLOW_RANGE, 70.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 10.0);
    }

    // ------------------------------------------------------------ a definir
    protected abstract String modelId();

    protected abstract String[] triggerAnims();

    protected abstract double hpBase();

    protected abstract double hpPerExtra();

    protected abstract int phaseFor(float ratio);

    protected abstract void chooseAttack(ServerLevel sl, LivingEntity target);

    protected abstract void progressAttack(ServerLevel sl, LivingEntity target);

    protected void onPhase(ServerLevel sl, int phase) {
    }

    protected void onWake(ServerLevel sl) {
    }

    protected void bossTick(ServerLevel sl) {
    }

    protected abstract void giveRelics(ServerPlayer p);

    protected abstract String defeatedMessage();

    protected abstract String awakenMessage();

    protected double wakeRange() {
        return 30;
    }

    protected double chaseSpeed() {
        return 1.0;
    }

    protected double meleeRange() {
        return 9;
    }

    // ------------------------------------------------------------ datos
    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DORMANT, false);
        entityData.define(PHASE, 1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 40.0f));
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

    public void setArena(BlockPos center, int radius, int floorY, int instanceId) {
        this.arenaCenter = center;
        this.arenaR = radius;
        this.floorY = floorY;
        this.instanceId = instanceId;
        this.arenaSet = true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("dormant", isDormant());
        tag.putInt("phase", phase());
        tag.putInt("instance", instanceId);
        tag.putBoolean("arenaSet", arenaSet);
        if (arenaCenter != null) {
            tag.putInt("ax", arenaCenter.getX());
            tag.putInt("ay", arenaCenter.getY());
            tag.putInt("az", arenaCenter.getZ());
        }
        tag.putInt("arenaR", arenaR);
        tag.putInt("floorY", floorY);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setDormant(tag.getBoolean("dormant"));
        entityData.set(PHASE, Math.max(1, tag.getInt("phase")));
        instanceId = tag.contains("instance") ? tag.getInt("instance") : -1;
        arenaSet = tag.getBoolean("arenaSet");
        if (tag.contains("ax")) {
            arenaCenter = new BlockPos(tag.getInt("ax"), tag.getInt("ay"), tag.getInt("az"));
        }
        arenaR = tag.contains("arenaR") ? tag.getInt("arenaR") : 30;
        floorY = tag.getInt("floorY");
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isDormant() || awakening > 0) {
            return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
        }
        if (!source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount = Math.min(amount, getMaxHealth() * 0.05f);
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeLeashed(Player p) {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public boolean causeFallDamage(float dist, float mult, DamageSource src) {
        return false;
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
    }

    // ------------------------------------------------------------ bucle
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        if (!arenaSet) {
            arenaCenter = blockPosition();
            floorY = blockPosition().getY() - 1;
            arenaSet = true;
        }
        tickTemps(sl);
        if (isDeadOrDying()) {
            return;
        }
        if (isDormant()) {
            getNavigation().stop();
            if (tickCount % 10 == 0) {
                if (instanceId >= 0) {
                    // en las mazmorras despierta solo cuando TODO el grupo ya está dentro de la arena
                    int inside = 0, outside = 0;
                    for (ServerPlayer sp : sl.players()) {
                        if (!sp.isAlive() || sp.isSpectator() || Math.floorDiv(sp.getBlockX(), com.jetvalley.magiaclover.world.DungeonBuilder.SLOT) != instanceId) {
                            continue;
                        }
                        double dx = sp.getX() - arenaCenter.getX(), dz = sp.getZ() - arenaCenter.getZ();
                        boolean in = dx * dx + dz * dz < (arenaR - 3.0) * (arenaR - 3.0) && sp.getY() > floorY + 0.9 && sp.getY() < floorY + 40;
                        if (in) {
                            inside++;
                        } else {
                            outside++;
                        }
                    }
                    if (inside > 0 && outside == 0) {
                        awaken(sl);
                    } else if (inside > 0 && tickCount % 40 == 0) {
                        for (ServerPlayer sp : sl.players()) {
                            if (sp.isAlive() && Math.floorDiv(sp.getBlockX(), com.jetvalley.magiaclover.world.DungeonBuilder.SLOT) == instanceId) {
                                sp.displayClientMessage(Component.literal("§7El coloso duerme... aguarda a que todo el grupo entre (§f" + outside + "§7 faltan)"), true);
                            }
                        }
                    }
                } else {
                    for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(wakeRange(), 25, wakeRange()))) {
                        if (p.isAlive() && !p.isSpectator() && p instanceof ServerPlayer) {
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
            awakenEffects(sl, awakening);
            return;
        }
        if (tickCount % 20 == 0) {
            boolean any = false;
            for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(60, 60, 60))) {
                if (p.isAlive() && !p.isSpectator()) {
                    any = true;
                    break;
                }
            }
            idleTicks = any ? 0 : idleTicks + 20;
            if (idleTicks >= 300) {
                idleTicks = 0;
                resetFight(sl);
                return;
            }
        }
        int ph = phaseFor(getHealth() / getMaxHealth());
        if (ph != phase()) {
            entityData.set(PHASE, ph);
            attack = "";
            cooldown = 50;
            shockwave(position(), 18, 8, 1.6f);
            sl.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 6.0f, 0.5f);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 4, getZ(), 2, 3, 3, 3, 0);
            onPhase(sl, ph);
        }
        tickWaves(sl);
        tickBlasts(sl);
        tickZones(sl);
        bossTick(sl);
        if (tickCount % 20 == 0 && (getTarget() == null || !getTarget().isAlive() || getTarget() instanceof Player tp && tp.isSpectator())) {
            Player best = null;
            double bd = 70 * 70;
            for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(70, 40, 70))) {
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
        LivingEntity t = getTarget();
        if (t == null || !t.isAlive()) {
            attack = "";
            return;
        }
        if (attack.isEmpty()) {
            getLookControl().setLookAt(t, 20, 20);
            faceTarget(t, 4f);
            if (distanceTo(t) > meleeRange() * 0.8) {
                chase(t, chaseSpeed());
            }
            if (--cooldown <= 0) {
                chooseAttack(sl, t);
            }
        } else {
            attackTick++;
            progressAttack(sl, t);
        }
    }

    protected void clientTick() {
    }

    protected void awakenEffects(ServerLevel sl, int remaining) {
        if (remaining % 6 == 0) {
            sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 14, 3.5, 0.4, 3.5, 0.03);
            sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.0f, 0.5f);
        }
    }

    public void chase(LivingEntity t, double speed) {
        getMoveControl().setWantedPosition(t.getX(), t.getY(), t.getZ(), speed);
    }

    protected void faceTarget(LivingEntity t, float maxTurn) {
        double dx = t.getX() - getX();
        double dz = t.getZ() - getZ();
        float want = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
        float diff = Mth.wrapDegrees(want - getYRot());
        float ny = getYRot() + Mth.clamp(diff, -maxTurn, maxTurn);
        setYRot(ny);
        setYHeadRot(ny);
        yBodyRot = ny;
    }

    protected void start(String name, String anim) {
        attack = name;
        attackTick = 0;
        getNavigation().stop();
        triggerAnim("action", anim);
    }

    protected void end(int cd) {
        attack = "";
        cooldown = cd;
    }

    protected int phaseCooldown(int base) {
        return Math.max(14, base - 18 * (phase() - 1));
    }

    protected float dmg(float base) {
        return base * (1f + 0.2f * (phase() - 1));
    }

    protected List<Player> players(ServerLevel sl, double range) {
        List<Player> out = new ArrayList<>();
        for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(range, range, range))) {
            if (p.isAlive() && !p.isSpectator() && !p.isCreative()) {
                out.add(p);
            }
        }
        return out;
    }

    protected int playerCount(ServerLevel sl) {
        int n = 0;
        for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(70, 40, 70))) {
            if (!p.isSpectator() && p.isAlive()) {
                n++;
            }
        }
        return Math.max(1, n);
    }

    // ------------------------------------------------------------ despertar y reinicio
    protected void awaken(ServerLevel sl) {
        int n = playerCount(sl);
        double hp = hpBase() + hpPerExtra() * (n - 1);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
        setHealth((float) hp);
        setDormant(false);
        awakening = 84;
        cooldown = 60;
        if (instanceId >= 0) {
            DungeonManager.sealBoss(sl, instanceId, true);
        }
        triggerAnim("action", "awaken");
        onWake(sl);
        for (ServerPlayer sp : sl.players()) {
            if (sp.distanceToSqr(this) < 90 * 90) {
                sp.displayClientMessage(Component.literal(awakenMessage()), false);
            }
        }
    }

    protected void resetFight(ServerLevel sl) {
        setDormant(true);
        setTarget(null);
        attack = "";
        waves.clear();
        blasts.clear();
        zones.clear();
        entityData.set(PHASE, 1);
        setHealth(getMaxHealth());
        cooldown = 80;
        if (arenaCenter != null && getY() > floorY + 4) {
            // volver a su sitio si se quedó en el aire
            moveTo(getX(), floorY + 1, getZ());
        }
        if (instanceId >= 0) {
            DungeonManager.sealBoss(sl, instanceId, false);
        }
        for (var e : sl.getEntitiesOfClass(DungeonMobEntity.class, getBoundingBox().inflate(80, 40, 80))) {
            if (e.isMinion()) {
                e.discard();
            }
        }
    }

    // ------------------------------------------------------------ ondas, explosiones y zonas
    /** Onda expansiva que rompe suelo y empuja a los que no saltan. */
    public void shockwave(Vec3 center, double maxR, float damage, float knock) {
        waves.add(new Wave(center, maxR, damage, knock));
    }

    public record Wave(Vec3 c, double maxR, float dmg, float knock, double[] r, Set<UUID> hit) {
        Wave(Vec3 c, double maxR, float dmg, float knock) {
            this(c, maxR, dmg, knock, new double[]{1.5}, new HashSet<>());
        }
    }

    protected void tickWaves(ServerLevel sl) {
        Iterator<Wave> it = waves.iterator();
        while (it.hasNext()) {
            Wave w = it.next();
            double r = w.r[0];
            int pts = (int) Math.min(90, 12 + r * 5);
            for (int i = 0; i < pts; i++) {
                double a = i * Math.PI * 2 / pts;
                double px = w.c.x + Math.cos(a) * r;
                double pz = w.c.z + Math.sin(a) * r;
                sl.sendParticles(waveParticle(), px, w.c.y + 0.3, pz, 1, 0.1, 0.35, 0.1, 0.02);
                if (i % 6 == 0) {
                    sl.sendParticles(ParticleTypes.CLOUD, px, w.c.y + 0.2, pz, 1, 0.1, 0.1, 0.1, 0.01);
                }
            }
            if (((int) r) % 3 == 0) {
                sl.playSound(null, w.c.x + Math.cos(r) * r, w.c.y, w.c.z + Math.sin(r) * r, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.8f, 0.6f);
            }
            // rompe suelo en el anillo
            if (sl.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
                int bx = Mth.floor(w.c.x), bz = Mth.floor(w.c.z);
                int cnt = (int) Math.min(40, 8 + r * 3);
                for (int i = 0; i < cnt; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    int px = bx + (int) Math.round(Math.cos(a) * r);
                    int pz = bz + (int) Math.round(Math.sin(a) * r);
                    breakColumn(sl, px, floorY, pz, 1);
                }
            }
            for (Player p : players(sl, w.maxR + 4)) {
                if (w.hit.contains(p.getUUID())) {
                    continue;
                }
                double d = Math.hypot(p.getX() - w.c.x, p.getZ() - w.c.z);
                if (Math.abs(d - r) < 1.9 && p.getY() < w.c.y + 1.6) {
                    w.hit.add(p.getUUID());
                    p.hurt(damageSources().mobAttack(this), dmg(w.dmg));
                    Vec3 dir = new Vec3(p.getX() - w.c.x, 0, p.getZ() - w.c.z).normalize();
                    p.setDeltaMovement(p.getDeltaMovement().add(dir.scale(w.knock * 0.7).add(0, 0.55, 0)));
                    p.hurtMarked = true;
                }
            }
            w.r[0] += 1.4;
            if (w.r[0] > w.maxR) {
                it.remove();
            }
        }
    }

    protected ParticleOptions waveParticle() {
        return ParticleTypes.CRIT;
    }

    public enum Style {ROOT, THORN, FEATHER, DARK, FIRE, BOLT, WATER}

    public static final class Blast {
        double x, y, z, radius;
        int delay, total;
        float dmg;
        Style style;
        boolean poison;
    }

    /** Explosión con aviso: un círculo se llena en el suelo y al final golpea. */
    public void queueBlast(double x, double y, double z, int delay, double radius, float dmg, Style style, boolean poison) {
        Blast b = new Blast();
        b.x = x;
        b.y = y;
        b.z = z;
        b.delay = delay;
        b.total = delay;
        b.radius = radius;
        b.dmg = dmg;
        b.style = style;
        b.poison = poison;
        blasts.add(b);
    }

    protected void tickBlasts(ServerLevel sl) {
        Iterator<Blast> it = blasts.iterator();
        while (it.hasNext()) {
            Blast b = it.next();
            b.delay--;
            ParticleOptions warn = switch (b.style) {
                case ROOT, THORN -> ParticleTypes.COMPOSTER;
                case FEATHER -> ParticleTypes.WITCH;
                case DARK -> ParticleTypes.SMOKE;
                case FIRE -> ParticleTypes.FLAME;
                case BOLT -> ParticleTypes.ELECTRIC_SPARK;
                case WATER -> ParticleTypes.BUBBLE_POP;
            };
            if (b.delay > 0) {
                if (b.delay % 2 == 0) {
                    double prog = 1.0 - b.delay / (double) b.total;
                    int pts = (int) (8 + b.radius * 4);
                    for (int i = 0; i < pts; i++) {
                        double a = i * Math.PI * 2 / pts + b.delay * 0.15;
                        sl.sendParticles(warn, b.x + Math.cos(a) * b.radius, b.y + 0.15, b.z + Math.sin(a) * b.radius, 1, 0, 0, 0, 0);
                    }
                    int in = (int) (b.radius * 5 * prog);
                    for (int i = 0; i < in; i++) {
                        double a = random.nextDouble() * Math.PI * 2;
                        double rr = Math.sqrt(random.nextDouble()) * b.radius * prog;
                        sl.sendParticles(warn, b.x + Math.cos(a) * rr, b.y + 0.12, b.z + Math.sin(a) * rr, 1, 0, 0.02, 0, 0.01);
                    }
                }
                continue;
            }
            detonate(sl, b);
            it.remove();
        }
    }

    protected void detonate(ServerLevel sl, Blast b) {
        switch (b.style) {
            case ROOT, THORN -> {
                sl.playSound(null, b.x, b.y, b.z, SoundEvents.ROOTS_BREAK, SoundSource.HOSTILE, 2.4f, 0.55f);
                sl.playSound(null, b.x, b.y, b.z, SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.HOSTILE, 1.8f, 0.7f);
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MANGROVE_ROOTS.defaultBlockState()), b.x, b.y + 1.2, b.z, 60, b.radius * 0.5, 1.4, b.radius * 0.5, 0.2);
                sl.sendParticles(ParticleTypes.COMPOSTER, b.x, b.y + 1.5, b.z, 30, b.radius * 0.5, 1.6, b.radius * 0.5, 0.1);
                if (b.style == Style.ROOT) {
                    int h = 5 + random.nextInt(3);
                    for (int y = 0; y < h; y++) {
                        placeTemp(sl, new BlockPos(Mth.floor(b.x), Mth.floor(b.y) + y, Mth.floor(b.z)), Blocks.MANGROVE_ROOTS.defaultBlockState(), 28 + y * 2);
                    }
                }
            }
            case FEATHER -> {
                sl.playSound(null, b.x, b.y, b.z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 2.6f, 0.5f);
                sl.playSound(null, b.x, b.y, b.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 1.2f, 1.4f);
                sl.sendParticles(ParticleTypes.WITCH, b.x, b.y + 1.2, b.z, 60, b.radius * 0.5, 1.5, b.radius * 0.5, 0.2);
                sl.sendParticles(ParticleTypes.PORTAL, b.x, b.y + 1.5, b.z, 60, b.radius * 0.4, 2, b.radius * 0.4, 0.8);
                for (int y = 1; y < 8; y++) {
                    sl.sendParticles(ParticleTypes.END_ROD, b.x, b.y + y * 1.5, b.z, 2, 0.15, 0.2, 0.15, 0.01);
                }
            }
            case DARK -> {
                sl.playSound(null, b.x, b.y, b.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.0f, 0.7f);
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, b.x, b.y + 1, b.z, 40, b.radius * 0.5, 1, b.radius * 0.5, 0.05);
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, b.x, b.y + 1, b.z, 40, b.radius * 0.5, 1, b.radius * 0.5, 0.1);
            }
            case BOLT -> {
                sl.playSound(null, b.x, b.y, b.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.6f, 1.5f);
                sl.playSound(null, b.x, b.y, b.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 1.6f, 1.2f);
                for (int y = 0; y < 14; y++) {
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, b.x + (random.nextDouble() - 0.5) * 0.8, b.y + y, b.z + (random.nextDouble() - 0.5) * 0.8, 6, 0.2, 0.3, 0.2, 0.2);
                    sl.sendParticles(ParticleTypes.END_ROD, b.x, b.y + y, b.z, 1, 0.05, 0.3, 0.05, 0.02);
                }
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, b.x, b.y + 0.5, b.z, 50, b.radius * 0.5, 0.4, b.radius * 0.5, 0.4);
            }
            case WATER -> {
                sl.playSound(null, b.x, b.y, b.z, SoundEvents.GENERIC_SPLASH, SoundSource.HOSTILE, 2.6f, 0.6f);
                sl.playSound(null, b.x, b.y, b.z, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.HOSTILE, 2.0f, 0.8f);
                for (int y = 0; y < 16; y++) {
                    sl.sendParticles(ParticleTypes.SPLASH, b.x + (random.nextDouble() - 0.5) * 0.8, b.y + y * 0.8, b.z + (random.nextDouble() - 0.5) * 0.8, 10, 0.4, 0.3, 0.4, 0.3);
                    sl.sendParticles(ParticleTypes.BUBBLE, b.x, b.y + y * 0.8, b.z, 3, 0.3, 0.3, 0.3, 0.05);
                }
                sl.sendParticles(ParticleTypes.SPLASH, b.x, b.y + 0.3, b.z, 80, b.radius * 0.6, 0.3, b.radius * 0.6, 0.6);
            }
            case FIRE -> {
                sl.playSound(null, b.x, b.y, b.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.0f, 0.9f);
                sl.sendParticles(ParticleTypes.FLAME, b.x, b.y + 1, b.z, 60, b.radius * 0.5, 1.2, b.radius * 0.5, 0.15);
                sl.sendParticles(ParticleTypes.EXPLOSION, b.x, b.y + 0.5, b.z, 3, b.radius * 0.4, 0.2, b.radius * 0.4, 0);
            }
        }
        sl.sendParticles(ParticleTypes.EXPLOSION, b.x, b.y + 0.4, b.z, 2, b.radius * 0.3, 0.1, b.radius * 0.3, 0);
        for (Player p : sl.getEntitiesOfClass(Player.class, new AABB(b.x - b.radius, b.y - 2.5, b.z - b.radius, b.x + b.radius, b.y + 4.5, b.z + b.radius))) {
            if (p.isCreative() || p.isSpectator() || !p.isAlive()) {
                continue;
            }
            if (Math.hypot(p.getX() - b.x, p.getZ() - b.z) <= b.radius) {
                p.hurt(damageSources().indirectMagic(this, this), dmg(b.dmg));
                p.setDeltaMovement(p.getDeltaMovement().add(0, 0.7, 0));
                p.hurtMarked = true;
                if (b.poison) {
                    p.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
                }
                if (b.style == Style.BOLT) {
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                }
                if (b.style == Style.WATER) {
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
                    p.setDeltaMovement(p.getDeltaMovement().add(0, 0.5, 0));
                }
                if (b.style == Style.FEATHER || b.style == Style.DARK) {
                    p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
                }
            }
        }
        if (sl.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) && b.radius >= 2.5) {
            smash(sl, new Vec3(b.x, b.y, b.z), b.radius * 0.8, 0.35);
        }
    }

    public static final class Zone {
        double x, y, z, r;
        int ticks;
        boolean toxic;
    }

    public void addZone(double x, double y, double z, double r, int ticks, boolean toxic) {
        Zone z0 = new Zone();
        z0.x = x;
        z0.y = y;
        z0.z = z;
        z0.r = r;
        z0.ticks = ticks;
        z0.toxic = toxic;
        zones.add(z0);
    }

    protected void tickZones(ServerLevel sl) {
        Iterator<Zone> it = zones.iterator();
        while (it.hasNext()) {
            Zone z = it.next();
            if (--z.ticks <= 0) {
                it.remove();
                continue;
            }
            for (int i = 0; i < 6; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                double rr = Math.sqrt(random.nextDouble()) * z.r;
                sl.sendParticles(z.toxic ? ParticleTypes.SPORE_BLOSSOM_AIR : ParticleTypes.SQUID_INK, z.x + Math.cos(a) * rr, z.y + 0.3 + random.nextDouble() * 2.5, z.z + Math.sin(a) * rr, 1, 0.1, 0.1, 0.1, 0.01);
            }
            if (z.ticks % 4 == 0) {
                sl.sendParticles(z.toxic ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.ASH, z.x, z.y + 1, z.z, 4, z.r * 0.4, 1.2, z.r * 0.4, 0.01);
            }
            if (z.ticks % 10 == 0) {
                for (Player p : sl.getEntitiesOfClass(Player.class, new AABB(z.x - z.r, z.y - 1, z.z - z.r, z.x + z.r, z.y + 4, z.z + z.r))) {
                    if (p.isCreative() || p.isSpectator() || Math.hypot(p.getX() - z.x, p.getZ() - z.z) > z.r) {
                        continue;
                    }
                    if (z.toxic) {
                        p.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 1));
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                    } else {
                        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0));
                        p.addEffect(new MobEffectInstance(MobEffects.WITHER, 50, 0));
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------ bloques
    public static final class Temp {
        BlockPos pos;
        BlockState state;
        int ticks;
    }

    public void placeTemp(ServerLevel sl, BlockPos pos, BlockState state, int ticks) {
        if (!sl.getBlockState(pos).isAir()) {
            return;
        }
        sl.setBlock(pos, state, 3);
        Temp t = new Temp();
        t.pos = pos;
        t.state = state;
        t.ticks = ticks;
        temps.add(t);
    }

    protected void tickTemps(ServerLevel sl) {
        Iterator<Temp> it = temps.iterator();
        while (it.hasNext()) {
            Temp t = it.next();
            if (--t.ticks <= 0) {
                if (sl.getBlockState(t.pos).is(t.state.getBlock())) {
                    sl.setBlock(t.pos, Blocks.AIR.defaultBlockState(), 3);
                    sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, t.state), t.pos.getX() + 0.5, t.pos.getY() + 0.5, t.pos.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.05);
                }
                it.remove();
            }
        }
    }

    protected boolean canBreak(ServerLevel sl, BlockPos p, BlockState st) {
        if (st.isAir() || st.getDestroySpeed(sl, p) < 0 || st.is(Blocks.BEDROCK) || !st.getFluidState().isEmpty()) {
            return false;
        }
        if (st.is(com.jetvalley.magiaclover.registry.ModBlocks.TOWER_SEAL.get())) {
            return false;
        }
        if (arenaCenter != null) {
            double dx = p.getX() + 0.5 - arenaCenter.getX();
            double dz = p.getZ() + 0.5 - arenaCenter.getZ();
            if (dx * dx + dz * dz > (arenaR - 3.5) * (arenaR - 3.5)) {
                return false;
            }
            int dy = p.getY() - floorY;
            return dy >= -1 && dy <= 26;
        }
        return false;
    }

    protected void breakColumn(ServerLevel sl, int x, int y, int z, int depth) {
        for (int dy = 0; dy >= -depth; dy--) {
            BlockPos p = new BlockPos(x, y + dy, z);
            BlockState st = sl.getBlockState(p);
            if (canBreak(sl, p, st)) {
                sl.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                if (random.nextInt(4) == 0) {
                    sl.levelEvent(2001, p, Block.getId(st));
                }
            }
        }
    }

    /** Destrozo del escenario: rompe suelo (cráter) y todo lo que hay encima dentro del radio. */
    public void smash(ServerLevel sl, Vec3 center, double radius, double chance) {
        if (!sl.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return;
        }
        int r = (int) Math.ceil(radius);
        int cx = Mth.floor(center.x), cy = Mth.floor(center.y), cz = Mth.floor(center.z);
        int count = 0;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d2 = dx * dx + dz * dz;
                if (d2 > radius * radius) {
                    continue;
                }
                double falloff = 1.0 - Math.sqrt(d2) / (radius + 0.01);
                for (int dy = -2; dy <= Math.min(r + 4, 16); dy++) {
                    BlockPos p = new BlockPos(cx + dx, cy + dy, cz + dz);
                    BlockState st = sl.getBlockState(p);
                    if (!canBreak(sl, p, st)) {
                        continue;
                    }
                    double ch = dy <= 0 ? chance + falloff * 0.5 : chance * (0.6 + falloff);
                    if (random.nextDouble() < ch) {
                        sl.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                        count++;
                        if (count % 5 == 0 && count < 120) {
                            sl.levelEvent(2001, p, Block.getId(st));
                        }
                    }
                }
            }
        }
        sl.sendParticles(ParticleTypes.POOF, center.x, center.y + 1, center.z, 30, radius * 0.4, 1.0, radius * 0.4, 0.08);
    }

    // ------------------------------------------------------------ muerte
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            ServerLevel sl = (ServerLevel) level();
            if (instanceId >= 0) {
                DungeonManager.sealBoss(sl, instanceId, false);
            }
            sl.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_DEATH, SoundSource.HOSTILE, 6.0f, 0.5f);
            for (var e : sl.getEntitiesOfClass(DungeonMobEntity.class, getBoundingBox().inflate(90, 40, 90))) {
                if (e.isMinion()) {
                    e.hurt(damageSources().magic(), 1000);
                }
            }
            tickTempsNow(sl);
        }
    }

    private void tickTempsNow(ServerLevel sl) {
        for (Temp t : temps) {
            t.ticks = 1;
        }
        tickTemps(sl);
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level().isClientSide) {
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        if (deathTime % 4 == 0) {
            sl.sendParticles(ParticleTypes.EXPLOSION, getX() + (random.nextDouble() - 0.5) * 6, getY() + random.nextDouble() * 9, getZ() + (random.nextDouble() - 0.5) * 6, 2, 0.5, 0.5, 0.5, 0);
            sl.sendParticles(deathParticle(), getX(), getY() + 4, getZ(), 40, 3, 4, 3, 0.4);
        }
        if (deathTime % 12 == 0) {
            sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4.0f, 0.5f + random.nextFloat() * 0.3f);
        }
        if (deathTime % 20 == 0 && deathTime < deathTicks - 20) {
            smash(sl, position().add((random.nextDouble() - 0.5) * 10, 0, (random.nextDouble() - 0.5) * 10), 4, 0.5);
        }
        if (deathTime >= deathTicks && !isRemoved()) {
            reward(sl);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 4, getZ(), 3, 3, 3, 3, 0);
            DungeonManager.onBossDefeated(sl, instanceId, arenaCenter == null ? blockPosition() : arenaCenter, floorY, this);
            remove(RemovalReason.KILLED);
        }
    }

    protected ParticleOptions deathParticle() {
        return ParticleTypes.POOF;
    }

    /** Recompensas: puntos, Páginas Antiguas, materiales y reliquia. Nunca un grimorio de 4 hojas. */
    protected void reward(ServerLevel sl) {
        for (ServerPlayer p : sl.players()) {
            if (p.distanceToSqr(this) > 90 * 90 || p.isSpectator()) {
                continue;
            }
            var magic = MagicCapability.of(p);
            if (magic.hasBook()) {
                magic.keptPoints += 3;
                com.jetvalley.magiaclover.magic.MagicManager.sync(p);
            }
            int pages = 8 + random.nextInt(5);
            giveItem(p, new ItemStack(ModItems.ANCIENT_PAGE.get(), pages));
            giveRelics(p);
            ExperienceOrb.award(sl, p.position(), 1500);
            p.displayClientMessage(Component.literal(defeatedMessage() + " +3 puntos de habilidad y " + pages + " Páginas Antiguas."), false);
        }
    }

    protected static void giveItem(ServerPlayer p, ItemStack st) {
        if (!p.getInventory().add(st)) {
            p.drop(st, false);
        }
    }

    // ------------------------------------------------------------ MagiaBoss
    @Override
    public boolean bossActive() {
        return !isDormant() && !isDeadOrDying();
    }

    @Override
    public int bossPhase() {
        return phase();
    }

    @Override
    public float[] bossMarks() {
        return new float[]{0.66f, 0.33f};
    }

    @Override
    public boolean bossColossal() {
        return true;
    }

    // ------------------------------------------------------------ GeckoLib
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        final String id = modelId();
        controllers.add(new AnimationController<>(this, "move", 8, state -> {
            if (isDeadOrDying()) {
                return state.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + id + ".death"));
            }
            if (isDormant()) {
                return state.setAndContinue(RawAnimation.begin().thenLoop("animation." + id + ".dormant"));
            }
            if (state.isMoving()) {
                return state.setAndContinue(RawAnimation.begin().thenLoop("animation." + id + ".walk"));
            }
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation." + id + ".idle"));
        }));
        AnimationController<ColossusEntity> action = new AnimationController<>(this, "action", 4, state -> PlayState.STOP);
        for (String n : triggerAnims()) {
            action.triggerableAnim(n, RawAnimation.begin().then("animation." + id + "." + n, Animation.LoopType.PLAY_ONCE));
        }
        controllers.add(action);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    protected void playAt(ServerLevel sl, Vec3 p, SoundEvent s, float vol, float pitch) {
        sl.playSound(null, p.x, p.y, p.z, s, SoundSource.HOSTILE, vol, pitch);
    }
}
