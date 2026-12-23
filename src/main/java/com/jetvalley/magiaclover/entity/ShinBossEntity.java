package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.network.ShinFxPacket;
import com.jetvalley.magiaclover.registry.ModSounds;
import com.jetvalley.magiaclover.world.ShinjukuManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Jefes de la mazmorra Shinjuku (todos originales):
 * Soren (espadachín del andén) con su espíritu guardián Umbra (2x), Magmor (herrero de ceniza, brasa y lava)
 * y Aurelio (vigía del alba, orbes que atraen y repelen).
 */
public class ShinBossEntity extends Monster implements MagiaBoss {
    public enum Kind {SOREN, UMBRA, MAGMOR, AURELIO, SUMMONER, NOXAEL}

    private static final EntityDataAccessor<Integer> ATK = SynchedEntityData.defineId(ShinBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATKT = SynchedEntityData.defineId(ShinBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FLAGS = SynchedEntityData.defineId(ShinBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> POSE = SynchedEntityData.defineId(ShinBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(ShinBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BAND = SynchedEntityData.defineId(ShinBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SIZEP = SynchedEntityData.defineId(ShinBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RESIST = SynchedEntityData.defineId(ShinBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WHEEL = SynchedEntityData.defineId(ShinBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WCOUNT = SynchedEntityData.defineId(ShinBossEntity.class, EntityDataSerializers.INT);

    public static final int F_P2 = 1, F_INF = 4, F_ACTIVE = 8, F_HIDDEN = 16, F_P3 = 32;
    // Aurelio: tiempos de la secuencia de muerte
    public static final int RISE_AT = 41, RISE_T = 150, POINT_T = 50, ORBIT_T = 100, CHARGE_T = 50;
    public static final double RISE_H = 34;

    public final Kind kind;
    public int inst = -1;
    /** Centro de la zona del jefe y suelo (Aurelio / Magmor). */
    public double ax, az;
    public int fy;
    /** Soren: andén (x del eje, suelo y z de ambos extremos). */
    public double hallX;
    public int hallY, hallZ0, hallZ1;

    private int cd = 50, atkT, beamCd = 0, meteorCd = 0, stun = 0, infT = 60, forceNext = 0;
    private boolean p2;
    private Vec3 lock = Vec3.ZERO;
    private final List<Vec3> locks = new ArrayList<>();
    private double beamX, beamDir;
    private int seq;
    private boolean seqDone;
    private double riseY0;
    private int meteorT;

    private static final class Proj {
        Vec3 pos, vel;
        int life, age, kind;
        float dmg, rad, blast;
    }

    private final List<Proj> projs = new ArrayList<>();

    public ShinBossEntity(EntityType<? extends ShinBossEntity> type, Level level, Kind kind) {
        super(type, level);
        this.kind = kind;
        this.xpReward = kind == Kind.UMBRA ? 0 : 200;
        if (kind == Kind.UMBRA) {
            this.noPhysics = true;
            this.setNoGravity(true);
        }
        if (kind == Kind.NOXAEL) {
            this.setMaxUpStep(2.6f);
            this.xpReward = 600;
        }
        this.setPersistenceRequired();
    }

    public static float[] size(Kind k) {
        return switch (k) {
            case SOREN -> new float[]{0.6f, 1.95f};
            case UMBRA -> new float[]{2.2f, 5.4f};
            case MAGMOR -> new float[]{0.65f, 1.95f};
            case AURELIO -> new float[]{0.6f, 1.95f};
            case SUMMONER -> new float[]{0.6f, 1.95f};
            case NOXAEL -> new float[]{3.8f, 12.4f};
        };
    }

    public static AttributeSupplier.Builder attributes(Kind k) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, k == Kind.UMBRA || k == Kind.SUMMONER ? 20 : k == Kind.NOXAEL ? 2000 : 600)
                .add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.MOVEMENT_SPEED, k == Kind.MAGMOR ? 0.27 : k == Kind.NOXAEL ? 0.34 : 0.3)
                .add(Attributes.FOLLOW_RANGE, k == Kind.NOXAEL ? 120 : 60)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 4);
    }

    public void setBossHealth(float hp) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
        setHealth(hp);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ATK, 0);
        entityData.define(ATKT, 0);
        entityData.define(FLAGS, 0);
        entityData.define(POSE, 0);
        entityData.define(OWNER, -1);
        entityData.define(BAND, 0);
        entityData.define(SIZEP, 100);
        entityData.define(RESIST, 0);
        entityData.define(WHEEL, -1000);
        entityData.define(WCOUNT, 0);
    }

    @Override
    protected void registerGoals() {
        if (kind != Kind.UMBRA && kind != Kind.SUMMONER) {
            this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 0, true, false, e -> !e.isSpectator() && !((Player) e).isCreative()));
        }
    }

    public int atk() {
        return entityData.get(ATK);
    }

    public int atkT() {
        return entityData.get(ATKT);
    }

    public int pose() {
        return entityData.get(POSE);
    }

    public boolean infinity() {
        return (entityData.get(FLAGS) & F_INF) != 0;
    }

    public boolean phase2() {
        return (entityData.get(FLAGS) & F_P2) != 0;
    }

    public int band() {
        return entityData.get(BAND);
    }

    public int sizeP() {
        return entityData.get(SIZEP);
    }

    public boolean hidden() {
        return (entityData.get(FLAGS) & F_HIDDEN) != 0;
    }

    public boolean phase3() {
        return (entityData.get(FLAGS) & F_P3) != 0;
    }

    public int wheelStart() {
        return entityData.get(WHEEL);
    }

    public int wheelCount() {
        return entityData.get(WCOUNT);
    }

    /** Resistencia (0..100) a una categoría de daño: 0 físico, 1 proyectil, 2 magia, 3 fuego/explosión. */
    public int resistPct(int cat) {
        return (entityData.get(RESIST) >> (cat * 8)) & 0xFF;
    }

    /** Factor de tamaño del jefe final (0.2 al aparecer vendado, 1.0 ya liberado). */
    public float sizeFactor() {
        return 0.2f + 0.8f * Mth.clamp(sizeP() / 100f, 0f, 1f);
    }

    @Override
    public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose) {
        var d = super.getDimensions(pose);
        return kind == Kind.NOXAEL ? d.scale(sizeFactor()) : d;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == SIZEP && kind == Kind.NOXAEL) {
            refreshDimensions();
        }
    }

    private java.util.UUID ownerUuid;

    public void setOwner(ShinBossEntity o) {
        entityData.set(OWNER, o.getId());
        ownerUuid = o.getUUID();
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ShinInst", inst);
        tag.putDouble("ShinHallX", hallX);
        tag.putInt("ShinHallY", hallY);
        tag.putInt("ShinHallZ0", hallZ0);
        tag.putInt("ShinHallZ1", hallZ1);
        tag.putDouble("ShinAx", ax);
        tag.putDouble("ShinAz", az);
        tag.putInt("ShinFy", fy);
        tag.putBoolean("ShinIntro", introDone);
        if (ownerUuid != null) {
            tag.putUUID("ShinOwner", ownerUuid);
        }
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("ShinInst")) {
            inst = tag.getInt("ShinInst");
            hallX = tag.getDouble("ShinHallX");
            hallY = tag.getInt("ShinHallY");
            hallZ0 = tag.getInt("ShinHallZ0");
            hallZ1 = tag.getInt("ShinHallZ1");
            ax = tag.getDouble("ShinAx");
            az = tag.getDouble("ShinAz");
            fy = tag.getInt("ShinFy");
            introDone = tag.getBoolean("ShinIntro");
        }
        if (tag.hasUUID("ShinOwner")) {
            ownerUuid = tag.getUUID("ShinOwner");
        }
    }

    /** Si el jefe se cargó de un guardado antiguo (sin datos), recupera la instancia y el andén por su posición. */
    private void recoverState() {
        if (inst < 0 && getX() >= 0) {
            inst = (int) Math.floor(getX() / com.jetvalley.magiaclover.world.DungeonBuilder.SLOT);
        }
        if (kind == Kind.SOREN && hallZ1 <= 0 && inst >= 0) {
            hallX = inst * com.jetvalley.magiaclover.world.DungeonBuilder.SLOT + 80.5;
            hallY = 44;
            hallZ0 = 243;
            hallZ1 = 374;
        }
    }

    public int ownerId() {
        return entityData.get(OWNER);
    }

    // ------------------------------------------------------------------ MagiaBoss
    @Override
    public boolean bossActive() {
        if (kind == Kind.NOXAEL) {
            return isAlive() && (entityData.get(FLAGS) & F_ACTIVE) != 0;
        }
        return kind != Kind.UMBRA && kind != Kind.SUMMONER && isAlive();
    }

    @Override
    public String bossTitle() {
        return switch (kind) {
            case SOREN -> "Soren, Filo del Andén";
            case MAGMOR -> "Magmor, Herrero de Ceniza";
            case AURELIO -> "Aurelio, Vigía del Alba";
            case NOXAEL -> "Noxael, Polilla del Fin";
            default -> "";
        };
    }

    @Override
    public int bossTheme() {
        return switch (kind) {
            case SOREN -> 4;
            case MAGMOR -> 5;
            case NOXAEL -> 7;
            default -> 6;
        };
    }

    @Override
    public int bossPhase() {
        return kind == Kind.NOXAEL ? (phase3() ? 2 : phase2() ? 1 : 0) : phase2() ? 1 : 0;
    }

    @Override
    public float[] bossMarks() {
        return kind == Kind.NOXAEL ? new float[]{0.66f, 0.33f} : new float[]{0.34f};
    }

    @Override
    public String bossSubtitle() {
        return switch (kind) {
            case SOREN -> phase2() ? "El espíritu despierta" : "Guardián del andén";
            case MAGMOR -> phase2() ? "Cae el cielo" : "Brasa y lava";
            case NOXAEL -> "Adaptado  Fís " + resistPct(0) + "%  Proy " + resistPct(1) + "%  Magia " + resistPct(2) + "%  Fuego " + resistPct(3) + "%";
            default -> phase2() ? "El alba se acerca" : "Atraer · Repeler · Infinito";
        };
    }

    // ------------------------------------------------------------------ utilidades
    private List<ServerPlayer> players(double r) {
        return level().getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(r, 70, r), p -> p.isAlive() && !p.isSpectator());
    }

    private void fx(ShinFxPacket p) {
        if (level() instanceof ServerLevel lv) {
            ShinFxPacket.send(lv, position(), p);
        }
    }

    private void hurtP(Player p, float dmg, boolean magic) {
        p.hurt(magic ? damageSources().indirectMagic(this, this) : damageSources().mobAttack(this), dmg);
    }

    private void face(Vec3 to) {
        double dx = to.x - getX(), dz = to.z - getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * 180 / Math.PI) - 90f;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    private Vec3 look() {
        float y = getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(y), 0, Mth.cos(y));
    }

    private void title(String t, String sub) {
        for (ServerPlayer p : players(90)) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 50, 10));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(t)));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub)));
        }
    }

    private void bar(String msg) {
        for (ServerPlayer p : players(90)) {
            p.displayClientMessage(Component.literal(msg), true);
        }
    }

    private void startAtk(int id) {
        entityData.set(ATK, id);
        atkT = 0;
        entityData.set(ATKT, 0);
    }

    private void endAtk(int cool) {
        entityData.set(ATK, 0);
        entityData.set(ATKT, 0);
        atkT = 0;
        cd = cool;
    }

    private Vec3 hand() {
        return position().add(look().scale(0.9)).add(0, 1.4, 0);
    }

    private boolean blocked(Vec3 a, Vec3 b) {
        return level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.BLOCK;
    }

    private void chase(LivingEntity t, double speed) {
        if (speed > 0) {
            getNavigation().moveTo(t, speed);
        } else {
            getNavigation().stop();
        }
        getLookControl().setLookAt(t, 40, 40);
    }

    private void shoot(Vec3 from, Vec3 to, int pk, double speed, float r, float dmg, float blast, int life, int color) {
        Vec3 d = to.subtract(from).normalize().scale(speed);
        Proj p = new Proj();
        p.pos = from;
        p.vel = d;
        p.life = life;
        p.kind = pk;
        p.dmg = dmg;
        p.rad = r;
        p.blast = blast;
        projs.add(p);
        fx(new ShinFxPacket(ShinFxPacket.ORB, from, d, r, r, life, color));
    }

    private void tickProjs(ServerLevel lv) {
        Iterator<Proj> it = projs.iterator();
        while (it.hasNext()) {
            Proj p = it.next();
            p.pos = p.pos.add(p.vel);
            p.age++;
            boolean det = p.age >= p.life;
            BlockPos bp = BlockPos.containing(p.pos);
            BlockState st = lv.getBlockState(bp);
            if (!st.isAir() && !st.getCollisionShape(lv, bp).isEmpty()) {
                det = true;
            }
            if (!det) {
                for (ServerPlayer pl : lv.getEntitiesOfClass(ServerPlayer.class, new AABB(p.pos, p.pos).inflate(p.rad + 1.5), x -> x.isAlive() && !x.isSpectator())) {
                    if (pl.getBoundingBox().inflate(p.rad).contains(p.pos)) {
                        det = true;
                        break;
                    }
                }
            }
            if (p.age % 2 == 0) {
                switch (p.kind) {
                    case 0 -> lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.pos.x, p.pos.y, p.pos.z, 1, 0.1, 0.1, 0.1, 0.01);
                    case 1 -> lv.sendParticles(ParticleTypes.FLAME, p.pos.x, p.pos.y, p.pos.z, 2, 0.2, 0.2, 0.2, 0.01);
                    case 2 -> lv.sendParticles(ParticleTypes.SMOKE, p.pos.x, p.pos.y, p.pos.z, 1, 0.05, 0.05, 0.05, 0.0);
                    case 4 -> lv.sendParticles(ParticleTypes.END_ROD, p.pos.x, p.pos.y, p.pos.z, 1, 0.1, 0.1, 0.1, 0.01);
                    default -> lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.pos.x, p.pos.y, p.pos.z, 2, 0.2, 0.2, 0.2, 0.02);
                }
            }
            if (det) {
                explode(lv, p);
                it.remove();
            }
        }
    }

    private void explode(ServerLevel lv, Proj p) {
        int color = switch (p.kind) {
            case 0 -> 0;
            case 1, 2 -> 1;
            case 4 -> 7;
            default -> 3;
        };
        fx(new ShinFxPacket(ShinFxPacket.BURST, p.pos, Vec3.ZERO, 0.4f, p.blast, 12, color));
        lv.playSound(null, p.pos.x, p.pos.y, p.pos.z, p.kind == 3 ? SoundEvents.WARDEN_SONIC_BOOM : SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.1f, p.kind == 2 ? 1.5f : 1.0f);
        lv.sendParticles(p.kind == 0 ? ParticleTypes.SOUL_FIRE_FLAME : p.kind == 3 ? ParticleTypes.ELECTRIC_SPARK : p.kind == 4 ? ParticleTypes.END_ROD : ParticleTypes.FLAME, p.pos.x, p.pos.y, p.pos.z, 30, p.blast * 0.35, p.blast * 0.35, p.blast * 0.35, 0.08);
        for (ServerPlayer pl : lv.getEntitiesOfClass(ServerPlayer.class, new AABB(p.pos, p.pos).inflate(p.blast + 1), x -> x.isAlive() && !x.isSpectator())) {
            double dist = pl.position().add(0, 0.9, 0).distanceTo(p.pos);
            if (dist > p.blast + 0.6) {
                continue;
            }
            hurtP(pl, p.dmg, p.kind != 2 && p.kind != 1 ? true : false);
            Vec3 away = pl.position().subtract(p.pos).multiply(1, 0, 1);
            away = away.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : away.normalize();
            if (p.kind == 3) {
                pl.setDeltaMovement(away.x * 1.7, 0.6, away.z * 1.7);
            } else {
                pl.setDeltaMovement(away.x * 0.5, 0.35, away.z * 0.5);
            }
            pl.hurtMarked = true;
            if (p.kind == 1 || p.kind == 2) {
                pl.setSecondsOnFire(p.kind == 2 ? 4 : 5);
            }
        }
    }

    // ------------------------------------------------------------------ tick
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
            return;
        }
        ServerLevel lv = (ServerLevel) level();
        if (tickCount == 2 || (inst < 0 && tickCount % 40 == 0)) {
            recoverState();
        }
        if (kind == Kind.UMBRA) {
            tickUmbra();
            return;
        }
        if (kind == Kind.SUMMONER) {
            tickSummoner();
            return;
        }
        tickProjs(lv);
        if (kind == Kind.NOXAEL) {
            tickNoxael(lv);
            return;
        }
        if (kind == Kind.AURELIO && seq > 0) {
            tickSequence(lv);
            return;
        }
        if (isDeadOrDying()) {
            return;
        }
        if (kind == Kind.MAGMOR && atk() != 9 && isNoGravity()) {
            setNoGravity(false);
            fallDistance = 0;
        }
        LivingEntity t = getTarget();
        if (t == null || !t.isAlive()) {
            Player np = level().getNearestPlayer(this, 60);
            if (np != null && !np.isSpectator() && !np.isCreative()) {
                setTarget(np);
                t = np;
            } else {
                if (kind == Kind.MAGMOR && atk() == 9) {
                    endAtk(60);
                    setNoGravity(false);
                }
                return;
            }
        }
        if (!p2 && getHealth() <= getMaxHealth() * 0.34f) {
            p2 = true;
            entityData.set(FLAGS, entityData.get(FLAGS) | F_P2);
            onPhase2(lv);
        }
        if (stun > 0) {
            stun--;
            getNavigation().stop();
            return;
        }
        if (beamCd > 0) {
            beamCd--;
        }
        if (meteorCd > 0) {
            meteorCd--;
        }
        if (kind == Kind.AURELIO) {
            tickInfinity(lv);
        }
        if (atk() != 0) {
            atkT++;
            entityData.set(ATKT, atkT);
        }
        switch (kind) {
            case SOREN -> stepSoren(lv, t);
            case MAGMOR -> stepMagmor(lv, t);
            case AURELIO -> stepAurelio(lv, t);
            default -> {
            }
        }
    }

    private void onPhase2(ServerLevel lv) {
        lv.playSound(null, getX(), getY(), getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 2.0f, 0.8f);
        fx(new ShinFxPacket(ShinFxPacket.BURST, position().add(0, 1, 0), Vec3.ZERO, 1f, 9f, 16, kind == Kind.SOREN ? 0 : kind == Kind.MAGMOR ? 1 : 4));
        if (kind == Kind.SOREN) {
            title("§2Umbra despierta", "§7Cuidado con el rayo");
            beamCd = 30;
        } else if (kind == Kind.MAGMOR) {
            title("§6Cae el cielo", "§7Prepárate para pisar los círculos");
            meteorCd = 40;
        } else {
            title("§eAurelio se enfurece", "§7El campo se estrecha");
        }
    }

    // ------------------------------------------------------------------ Soren
    private void stepSoren(ServerLevel lv, LivingEntity t) {
        int a = atk();
        double d = distanceTo(t);
        if (a == 0) {
            chase(t, d > 2.6 ? 1.3 : 0);
            if (cd > 0) {
                cd--;
                return;
            }
            if (p2 && beamCd <= 0 && hallZ1 > 0) {
                startAtk(9);
                return;
            }
            if (forceNext != 0) {
                int f = forceNext;
                forceNext = 0;
                startAtk(f);
                return;
            }
            float r = random.nextFloat();
            if (d < 5.5) {
                startAtk(r < 0.45f ? 1 : r < 0.65f ? 4 : r < 0.85f ? 2 : 6);
            } else {
                startAtk(r < 0.30f ? 3 : r < 0.55f ? 5 : r < 0.8f ? 2 : 6);
            }
            return;
        }
        face(t.position());
        switch (a) {
            case 1 -> {
                if (atkT == 1) {
                    lunge(t, 0.7);
                }
                if (atkT == 10 || atkT == 20 || atkT == 30) {
                    cone(lv, 3.9, 7f, atkT == 30 ? 0.8 : 0.3);
                    slashFx(0, atkT % 20 == 0 ? 1 : 0);
                }
                if (atkT >= 38) {
                    endAtk(p2 ? 14 : 24);
                }
            }
            case 2 -> {
                if (atkT == 1) {
                    lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 1, getZ(), 30, 0.4, 0.8, 0.4, 0.05);
                }
                if (atkT == 8) {
                    teleportBehind(t, 2.6);
                    lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 1, getZ(), 30, 0.4, 0.8, 0.4, 0.05);
                }
                if (atkT == 22) {
                    cone(lv, 4.2, 11f, 0.9);
                    slashFx(0, 2);
                }
                if (atkT >= 34) {
                    endAtk(p2 ? 12 : 22);
                }
            }
            case 3 -> {
                if (atkT == 16) {
                    Vec3 dir = new Vec3(t.getX() - getX(), 0, t.getZ() - getZ()).normalize();
                    wave(lv, dir, 18, 9f);
                }
                if (atkT >= 32) {
                    endAtk(p2 ? 12 : 24);
                }
            }
            case 4 -> {
                if (atkT == 1) {
                    lock = t.position();
                    fx(new ShinFxPacket(ShinFxPacket.RING, lock.add(0, 0.08, 0), Vec3.ZERO, 4.6f, 4.6f, 28, 0));
                    lv.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.4f, 0.8f);
                }
                if (atkT == 28) {
                    smash(lv, lock, 4.6, 13f, 0);
                }
                if (atkT >= 42) {
                    endAtk(p2 ? 14 : 26);
                }
            }
            case 5 -> {
                if (atkT >= 10 && atkT <= 30 && atkT % 5 == 0) {
                    Vec3 mouth = umbraMouth();
                    Vec3 aim = t.getEyePosition().add((random.nextDouble() - 0.5) * 3.5, (random.nextDouble() - 0.5), (random.nextDouble() - 0.5) * 3.5);
                    shoot(mouth, aim, 0, 0.85, 0.55f, 7f, 2.2f, 50, 0);
                    lv.playSound(null, mouth.x, mouth.y, mouth.z, SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.0f, 0.6f);
                }
                if (atkT >= 38) {
                    endAtk(p2 ? 14 : 28);
                }
            }
            case 6 -> {
                if (atkT == 1) {
                    fx(new ShinFxPacket(ShinFxPacket.RING, position().add(0, 0.08, 0), Vec3.ZERO, 14f, 14f, 30, 0));
                }
                if (atkT == 30) {
                    for (ServerPlayer p : players(14)) {
                        if (!blocked(getEyePosition(), p.getEyePosition())) {
                            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
                            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
                            p.displayClientMessage(Component.literal("§2Sello de quietud"), true);
                        }
                    }
                    fx(new ShinFxPacket(ShinFxPacket.BURST, position().add(0, 1, 0), Vec3.ZERO, 1f, 14f, 14, 0));
                    lv.playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 2.0f, 0.5f);
                    forceNext = random.nextBoolean() ? 1 : 2;
                }
                if (atkT >= 40) {
                    endAtk(6);
                }
            }
            case 9 -> stepBeam(lv, t);
            default -> endAtk(20);
        }
    }

    private Vec3 umbraMouth() {
        Vec3 l = look();
        return position().add(l.scale(-1.1)).add(0, 3.2, 0);
    }

    private void lunge(LivingEntity t, double sp) {
        Vec3 d = t.position().subtract(position()).multiply(1, 0, 1);
        if (d.lengthSqr() > 0.01) {
            d = d.normalize();
            setDeltaMovement(d.x * sp, 0.15, d.z * sp);
        }
    }

    private void teleportBehind(LivingEntity t, double dist) {
        Vec3 l = t.getLookAngle().multiply(1, 0, 1);
        l = l.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : l.normalize();
        Vec3 to = t.position().subtract(l.scale(dist));
        BlockPos bp = BlockPos.containing(to);
        if (level().getBlockState(bp).isAir() && level().getBlockState(bp.above()).isAir()) {
            teleportTo(to.x, to.y, to.z);
        }
    }

    private void cone(ServerLevel lv, double range, float dmg, double knock) {
        Vec3 l = look();
        for (ServerPlayer p : players(range + 2)) {
            Vec3 d = p.position().subtract(position()).multiply(1, 0, 1);
            double dist = d.length();
            if (dist > range || Math.abs(p.getY() - getY()) > 3) {
                continue;
            }
            if (dist > 1.0 && d.normalize().dot(l) < 0.2) {
                continue;
            }
            hurtP(p, dmg, false);
            Vec3 k = dist > 0.01 ? d.normalize() : l;
            p.setDeltaMovement(k.x * knock, 0.25, k.z * knock);
            p.hurtMarked = true;
        }
        lv.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.4f, 0.8f);
    }

    private void slashFx(int color, int variant) {
        Vec3 l = look();
        fx(new ShinFxPacket(ShinFxPacket.CRESCENT, position().add(l.scale(1.0)).add(0, 1.1, 0), l.scale(0.35), 3.4f, variant, 7, color));
    }

    private void wave(ServerLevel lv, Vec3 dir, double len, float dmg) {
        Vec3 o = position().add(0, 1.0, 0);
        fx(new ShinFxPacket(ShinFxPacket.CRESCENT, o.add(dir), dir.scale(1.8), 3.8f, 3, 12, 0));
        lv.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.HOSTILE, 1.5f, 0.9f);
        for (ServerPlayer p : players(len + 4)) {
            Vec3 rel = p.position().add(0, 0.9, 0).subtract(o);
            double along = rel.dot(dir);
            if (along < 0 || along > len) {
                continue;
            }
            Vec3 perp = rel.subtract(dir.scale(along));
            if (perp.length() < 1.9 && !blocked(o, p.position().add(0, 0.9, 0))) {
                hurtP(p, dmg, true);
                p.setDeltaMovement(dir.x * 0.7, 0.3, dir.z * 0.7);
                p.hurtMarked = true;
            }
        }
    }

    private void smash(ServerLevel lv, Vec3 c, double r, float dmg, int color) {
        fx(new ShinFxPacket(ShinFxPacket.RING, c.add(0, 0.1, 0), Vec3.ZERO, (float) r + 1.5f, (float) r + 1.5f, 14, color));
        fx(new ShinFxPacket(ShinFxPacket.BURST, c.add(0, 0.6, 0), Vec3.ZERO, 0.5f, (float) r, 10, color));
        lv.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.5f, 0.6f);
        lv.sendParticles(color == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, c.x, c.y + 0.3, c.z, 50, r * 0.4, 0.2, r * 0.4, 0.08);
        for (ServerPlayer p : players(r + 6)) {
            double dist = p.position().subtract(c).multiply(1, 0, 1).length();
            if (dist <= r && Math.abs(p.getY() - c.y) < 3.5) {
                hurtP(p, dmg, false);
                Vec3 k = p.position().subtract(c).multiply(1, 0, 1);
                k = k.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : k.normalize();
                p.setDeltaMovement(k.x * 0.8, 0.7, k.z * 0.8);
                p.hurtMarked = true;
            }
        }
    }

    /** El rayo de Umbra: cruza el andén de un extremo al otro. */
    private void stepBeam(ServerLevel lv, LivingEntity t) {
        if (atkT == 1) {
            boolean south = t.getZ() < (hallZ0 + hallZ1) / 2.0;
            double zStart = south ? hallZ1 : hallZ0;
            beamDir = south ? -1 : 1;
            beamX = Mth.clamp(t.getX(), hallX - 7, hallX + 7);
            teleportTo(hallX, hallY, zStart);
            setYRot(south ? 180f : 0f);
            yBodyRot = getYRot();
            yHeadRot = getYRot();
            getNavigation().stop();
            lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 1, getZ(), 40, 0.5, 1, 0.5, 0.05);
            lv.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 3.0f, 0.5f);
            title("§2Umbra carga el rayo", "§7¡Sal de la línea o ponte tras un pilar!");
            double len = Math.abs(zStart - (south ? hallZ0 : hallZ1)) - 2;
            fx(new ShinFxPacket(ShinFxPacket.AIMLINE, new Vec3(beamX, hallY + 0.1, zStart), new Vec3(0, 0, beamDir), (float) len, 3.4f, 70, 0));
            Vec3 mouth = new Vec3(beamX, hallY + 2.8, zStart - beamDir * 0.2);
            fx(new ShinFxPacket(ShinFxPacket.ORB, mouth, Vec3.ZERO, 0.2f, 2.6f, 70, 0));
        }
        if (atkT < 70) {
            setDeltaMovement(0, getDeltaMovement().y, 0);
            teleportTo(hallX, getY(), beamDir > 0 ? hallZ0 : hallZ1);
            setYRot(beamDir > 0 ? 0f : 180f);
            yBodyRot = getYRot();
            yHeadRot = getYRot();
            if (atkT % 10 == 0) {
                lv.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 3.0f, 0.5f + atkT / 140f);
            }
            return;
        }
        double zStart = beamDir > 0 ? hallZ0 : hallZ1;
        Vec3 origin = new Vec3(beamX, hallY + 2.8, zStart);
        if (atkT == 70) {
            double len = Math.abs(hallZ1 - hallZ0) - 2;
            fx(new ShinFxPacket(ShinFxPacket.BEAM, origin, new Vec3(0, 0, beamDir), (float) len, 2.5f, 42, 0));
            lv.playSound(null, origin.x, origin.y, origin.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 5.0f, 0.5f);
            lv.playSound(null, origin.x, origin.y, origin.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 5.0f, 1.5f);
        }
        if (atkT >= 70 && atkT <= 110 && atkT % 4 == 0) {
            for (ServerPlayer p : players(80)) {
                Vec3 pc = p.position().add(0, 0.9, 0);
                double along = (pc.z - zStart) * beamDir;
                if (along < 0 || along > Math.abs(hallZ1 - hallZ0)) {
                    continue;
                }
                if (Math.abs(pc.x - beamX) < 3.2 && Math.abs(pc.y - origin.y) < 4.5 && !blocked(origin, pc)) {
                    hurtP(p, 12f, true);
                    p.setDeltaMovement(0, 0.15, beamDir * 0.6);
                    p.hurtMarked = true;
                }
            }
            lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, origin.x, origin.y, origin.z + beamDir * 3, 10, 1.0, 1.0, 1.0, 0.1);
        }
        if (atkT >= 114) {
            endAtk(70);
            beamCd = 700;
        }
    }

    // ------------------------------------------------------------------ Magmor
    private void stepMagmor(ServerLevel lv, LivingEntity t) {
        int a = atk();
        double d = distanceTo(t);
        if (a == 0) {
            chase(t, d > 3.2 ? 1.15 : 0);
            if (cd > 0) {
                cd--;
                return;
            }
            if (p2 && meteorCd <= 0) {
                startAtk(9);
                return;
            }
            float r = random.nextFloat();
            if (d < 5) {
                startAtk(r < 0.4f ? 4 : r < 0.7f ? 2 : 1);
            } else {
                startAtk(r < 0.3f ? 1 : r < 0.6f ? 3 : 2);
            }
            return;
        }
        if (a != 9) {
            face(t.position());
        }
        switch (a) {
            case 1 -> {
                if (atkT == 12 || (p2 && (atkT == 17 || atkT == 22))) {
                    Vec3 from = hand().add(0, 0.5, 0);
                    Vec3 to = t.getEyePosition().add((random.nextDouble() - 0.5) * 2.5, -0.4, (random.nextDouble() - 0.5) * 2.5);
                    shoot(from, to, 1, 0.8, 0.8f, 9f, 3.2f, 70, 1);
                    lv.playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.5f, 0.5f);
                }
                if (atkT >= 30) {
                    endAtk(p2 ? 14 : 26);
                }
            }
            case 2 -> {
                if (atkT == 1) {
                    locks.clear();
                    List<ServerPlayer> ps = players(60);
                    int n = Math.min(ps.size(), p2 ? 4 : 3);
                    for (int i = 0; i < n; i++) {
                        ServerPlayer p = ps.get(random.nextInt(ps.size()));
                        locks.add(p.position());
                    }
                    if (locks.isEmpty()) {
                        locks.add(t.position());
                    }
                    for (Vec3 c : locks) {
                        fx(new ShinFxPacket(ShinFxPacket.RING, c.add(0, 0.1, 0), Vec3.ZERO, 3.2f, 3.2f, 36, 1));
                    }
                    lv.playSound(null, getX(), getY(), getZ(), SoundEvents.LAVA_AMBIENT, SoundSource.HOSTILE, 2.0f, 0.5f);
                }
                if (atkT == 36) {
                    for (Vec3 c : locks) {
                        fx(new ShinFxPacket(ShinFxPacket.BURST, c.add(0, 1.2, 0), Vec3.ZERO, 0.6f, 3.4f, 14, 1));
                        lv.sendParticles(ParticleTypes.LAVA, c.x, c.y + 0.3, c.z, 40, 1.4, 0.3, 1.4, 0.2);
                        lv.sendParticles(ParticleTypes.FLAME, c.x, c.y + 1, c.z, 60, 1.2, 2.5, 1.2, 0.12);
                        lv.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.2f, 0.7f);
                        for (ServerPlayer p : players(70)) {
                            if (p.position().subtract(c).multiply(1, 0, 1).length() < 3.2 && Math.abs(p.getY() - c.y) < 3) {
                                hurtP(p, 11f, false);
                                p.setDeltaMovement(0, 0.95, 0);
                                p.hurtMarked = true;
                                p.setSecondsOnFire(5);
                            }
                        }
                    }
                }
                if (atkT >= 52) {
                    endAtk(p2 ? 16 : 28);
                }
            }
            case 3 -> {
                if (atkT >= 8 && atkT <= 38 && atkT % 3 == 2) {
                    Vec3 from = position().add(0, 2.2, 0).add((random.nextDouble() - 0.5) * 2, random.nextDouble(), (random.nextDouble() - 0.5) * 2);
                    Vec3 to = t.getEyePosition().add((random.nextDouble() - 0.5) * 3, (random.nextDouble() - 0.5) * 1.5, (random.nextDouble() - 0.5) * 3);
                    shoot(from, to, 2, 0.62, 0.3f, 5f, 2.4f, 70, 2);
                }
                if (atkT == 8) {
                    lv.playSound(null, getX(), getY(), getZ(), SoundEvents.BEE_LOOP_AGGRESSIVE, SoundSource.HOSTILE, 3.0f, 0.5f);
                }
                if (atkT >= 46) {
                    endAtk(p2 ? 16 : 30);
                }
            }
            case 4 -> {
                if (atkT == 1) {
                    fx(new ShinFxPacket(ShinFxPacket.RING, position().add(look().scale(2.4)).add(0, 0.1, 0), Vec3.ZERO, 4.2f, 4.2f, 16, 1));
                }
                if (atkT == 16) {
                    smash(lv, position().add(look().scale(2.4)), 4.2, 12f, 1);
                }
                if (atkT >= 34) {
                    endAtk(p2 ? 12 : 24);
                }
            }
            case 9 -> stepMeteor(lv);
            default -> endAtk(20);
        }
    }

    private final List<List<Vec3>> safeSets = new ArrayList<>();

    /** Círculos seguros del meteorito: puntos del suelo de la plaza (sólidos con aire encima). */
    private List<Vec3> pickCircles(int n) {
        List<Vec3> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            for (int tries = 0; tries < 40; tries++) {
                double ang = random.nextDouble() * Math.PI * 2, rad = 6 + random.nextDouble() * 22;
                double x = ax + Math.cos(ang) * rad, z = az + Math.sin(ang) * rad;
                BlockPos g = BlockPos.containing(x, fy - 1, z);
                if (level().getBlockState(g).isSolid() && level().getBlockState(g.above()).isAir() && level().getBlockState(g.above(2)).isAir()) {
                    boolean far = true;
                    for (Vec3 o : out) {
                        if (o.distanceTo(new Vec3(x, fy, z)) < 9) {
                            far = false;
                        }
                    }
                    if (far) {
                        out.add(new Vec3(x, fy, z));
                        break;
                    }
                }
            }
        }
        if (out.isEmpty()) {
            out.add(new Vec3(ax, fy, az));
        }
        return out;
    }

    private static final double SAFE_R = 3.4;

    private boolean inSet(Player p, List<Vec3> set) {
        for (Vec3 c : set) {
            if (Math.hypot(p.getX() - c.x, p.getZ() - c.z) <= SAFE_R && Math.abs(p.getY() - c.y) < 3.5) {
                return true;
            }
        }
        return false;
    }

    /**
     * Meteorito: no sirve esconderse. Aparecen círculos azules en el suelo; hay que estar dentro cuando acaba cada pulso,
     * y los círculos cambian de sitio dos veces (el siguiente se ve en naranja antes de activarse). Además caen bolas de fuego.
     */
    private void stepMeteor(ServerLevel lv) {
        getNavigation().stop();
        setNoGravity(true);
        if (atkT == 1) {
            riseY0 = getY();
            safeSets.clear();
            int n = Math.max(2, players(100).size() + 1);
            safeSets.add(pickCircles(n));
            title("§6☄ ¡METEORITO!", "§bPisa los círculos azules y sigue su cambio");
            lv.playSound(null, getX(), getY(), getZ(), SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.HOSTILE, 4.0f, 0.5f);
        }
        if (atkT == 40) {
            safeSets.add(pickCircles(safeSets.get(0).size()));
        }
        if (atkT == 100) {
            safeSets.add(pickCircles(safeSets.get(0).size()));
        }
        if (atkT <= 44) {
            double k = atkT / 44.0;
            setPos(getX(), riseY0 + 20 * k * (2 - k), getZ());
            setDeltaMovement(Vec3.ZERO);
            lv.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.5, getZ(), 6, 0.5, 0.2, 0.5, 0.05);
        } else {
            setDeltaMovement(Vec3.ZERO);
        }
        if (atkT == 4) {
            fx(new ShinFxPacket(ShinFxPacket.METEOR, new Vec3(ax, fy, az), new Vec3(-26, 0, -14), 130f, 46f, 150, 1));
        }
        // círculos: el activo en azul, el siguiente (aviso) en naranja
        if (atkT >= 4 && atkT <= 154 && atkT % 8 == 0) {
            int active = atkT < 64 ? 0 : atkT < 124 ? 1 : 2;
            if (active < safeSets.size()) {
                for (Vec3 c : safeSets.get(active)) {
                    fx(new ShinFxPacket(ShinFxPacket.RING, c.add(0, 0.1, 0), Vec3.ZERO, (float) SAFE_R, (float) SAFE_R, 12, 3));
                }
            }
            if (active + 1 < safeSets.size() && (atkT >= 44 && active == 0 || atkT >= 104 && active == 1)) {
                for (Vec3 c : safeSets.get(active + 1)) {
                    fx(new ShinFxPacket(ShinFxPacket.RING, c.add(0, 0.1, 0), Vec3.ZERO, (float) SAFE_R, (float) SAFE_R, 12, 1));
                }
            }
        }
        // bolas de fuego que caen desde el cielo sobre los jugadores
        if (atkT >= 20 && atkT <= 150 && atkT % 10 == 0) {
            List<ServerPlayer> ps = players(100);
            if (!ps.isEmpty()) {
                ServerPlayer tp = ps.get(random.nextInt(ps.size()));
                Vec3 to = tp.position().add(tp.getDeltaMovement().scale(6)).add(0, 0.5, 0);
                // quien está dentro del círculo azul activo está a salvo: las bolas caen cerca pero fuera de los círculos
                int act = Math.min(safeSets.size() - 1, atkT < 64 ? 0 : atkT < 124 ? 1 : 2);
                List<Vec3> actSet = safeSets.get(act);
                if (inSet(tp, actSet)) {
                    Vec3 pick = null;
                    for (int tries = 0; tries < 14 && pick == null; tries++) {
                        double ang = random.nextDouble() * Math.PI * 2;
                        double rr = 7 + random.nextDouble() * 6;
                        Vec3 cand = new Vec3(tp.getX() + Math.cos(ang) * rr, tp.getY() + 0.5, tp.getZ() + Math.sin(ang) * rr);
                        boolean ok = true;
                        for (Vec3 c : actSet) {
                            if (Math.hypot(cand.x - c.x, cand.z - c.z) < SAFE_R + 4.5) {
                                ok = false;
                            }
                        }
                        if (ok) {
                            pick = cand;
                        }
                    }
                    to = pick != null ? pick : to.add(30, 0, 30);
                }
                Vec3 from = to.add((random.nextDouble() - 0.5) * 10, 24, (random.nextDouble() - 0.5) * 10);
                shoot(from, to, 1, 1.0, 0.8f, 8f, 3.0f, 60, 1);
            }
        }
        // pulsos intermedios: quien no esté dentro del círculo activo recibe daño
        if ((atkT == 64 || atkT == 124) && !safeSets.isEmpty()) {
            List<Vec3> set = safeSets.get(atkT == 64 ? 0 : 1);
            fx(new ShinFxPacket(ShinFxPacket.RING, new Vec3(ax, fy + 0.2, az), Vec3.ZERO, 40f, 0f, 14, 1));
            lv.playSound(null, ax, fy + 2, az, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 8.0f, 0.8f);
            for (ServerPlayer p : players(120)) {
                if (Math.hypot(p.getX() - ax, p.getZ() - az) > 46) {
                    continue;
                }
                if (inSet(p, set)) {
                    p.displayClientMessage(Component.literal("§a✔ ¡Bien! Ahora al siguiente círculo"), true);
                } else {
                    hurtP(p, 10f, true);
                    p.setSecondsOnFire(3);
                }
            }
        }
        if (atkT > 4 && atkT < 154 && atkT % 30 == 0) {
            for (ServerPlayer p : players(100)) {
                p.displayClientMessage(Component.literal("§b◎ ¡Sigue los círculos azules!"), true);
            }
        }
        if (atkT == 154 && safeSets.size() >= 3) {
            List<Vec3> set = safeSets.get(2);
            fx(new ShinFxPacket(ShinFxPacket.BURST, new Vec3(ax, fy + 1, az), Vec3.ZERO, 2f, 50f, 22, 1));
            fx(new ShinFxPacket(ShinFxPacket.FLASH, Vec3.ZERO, Vec3.ZERO, 0f, 0f, 30, 1));
            lv.playSound(null, ax, fy + 2, az, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 12.0f, 0.5f);
            lv.playSound(null, ax, fy + 2, az, SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.HOSTILE, 12.0f, 0.5f);
            for (ServerPlayer p : players(120)) {
                double dist = Math.hypot(p.getX() - ax, p.getZ() - az);
                if (dist > 46) {
                    continue;
                }
                if (inSet(p, set)) {
                    p.displayClientMessage(Component.literal("§a✔ ¡Resististe el meteorito en el círculo!"), true);
                    continue;
                }
                hurtP(p, 30f, true);
                p.setSecondsOnFire(6);
                Vec3 k = p.position().subtract(ax, p.getY(), az);
                k = k.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : k.normalize();
                p.setDeltaMovement(k.x * 1.2, 0.8, k.z * 1.2);
                p.hurtMarked = true;
            }
            lv.sendParticles(ParticleTypes.EXPLOSION_EMITTER, ax, fy + 2, az, 4, 12, 1, 12, 0);
            lv.sendParticles(ParticleTypes.LAVA, ax, fy + 2, az, 150, 20, 2, 20, 0.3);
        }
        if (atkT >= 156) {
            setNoGravity(false);
            fallDistance = 0;
        }
        if (atkT >= 190) {
            stun = 90;
            endAtk(110);
            meteorCd = 900;
        }
    }

    // ------------------------------------------------------------------ Aurelio
    private void tickInfinity(ServerLevel lv) {
        if (--infT <= 0) {
            boolean on = !infinity();
            int f = entityData.get(FLAGS);
            entityData.set(FLAGS, on ? f | F_INF : f & ~F_INF);
            infT = on ? (p2 ? 130 : 90) : (p2 ? 50 : 70);
            lv.playSound(null, getX(), getY(), getZ(), on ? SoundEvents.BEACON_POWER_SELECT : SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 2.0f, 1.2f);
        }
        if (infinity() && tickCount % 5 == 0) {
            fx(new ShinFxPacket(ShinFxPacket.AURA, position().add(0, 1.0, 0), Vec3.ZERO, 2.7f, 0, 8, 3));
            if (tickCount % 10 == 0) {
                for (ServerPlayer p : players(8)) {
                    if (p.distanceTo(this) < 7.5) {
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2, false, false));
                    }
                }
            }
        }
    }

    private void stepAurelio(ServerLevel lv, LivingEntity t) {
        int a = atk();
        double d = distanceTo(t);
        if (a == 0) {
            chase(t, d > 3 ? 1.2 : 0);
            if (cd > 0) {
                cd--;
                return;
            }
            float r = random.nextFloat();
            startAtk(d < 4.5 ? (r < 0.4f ? 3 : r < 0.7f ? 1 : 2) : (r < 0.4f ? 2 : r < 0.75f ? 1 : 3));
            return;
        }
        face(t.position());
        switch (a) {
            case 1 -> {   // orbe ámbar: atrae
                Vec3 h = position().add(look().scale(0.9)).add(0, 1.6, 0);
                if (atkT == 1) {
                    fx(new ShinFxPacket(ShinFxPacket.ORB, h, Vec3.ZERO, 0.2f, 1.5f, 30, 4));
                    lv.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 2.0f, 0.5f);
                }
                if (atkT == 30) {
                    fx(new ShinFxPacket(ShinFxPacket.AURA, position().add(0, 1.2, 0), Vec3.ZERO, 3.0f, 0, 44, 4));
                    title("§6Orbe del Ancla", "§7¡Resiste el tirón!");
                }
                if (atkT >= 30 && atkT < 74) {
                    for (ServerPlayer p : players(30)) {
                        Vec3 to = position().add(0, 0.8, 0).subtract(p.position());
                        double dist = to.length();
                        if (dist > 24 || dist < 1.6) {
                            continue;
                        }
                        Vec3 dir = to.normalize();
                        p.setDeltaMovement(p.getDeltaMovement().scale(0.55).add(dir.scale(0.36)).add(0, 0.02, 0));
                        p.hurtMarked = true;
                        if (dist < 4.5 && atkT % 10 == 0) {
                            hurtP(p, 2f, true);
                        }
                    }
                }
                if (atkT == 74) {
                    if (p2) {
                        fx(new ShinFxPacket(ShinFxPacket.BURST, position().add(0, 1.2, 0), Vec3.ZERO, 1f, 9f, 12, 3));
                        lv.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 2.0f, 1.0f);
                    }
                    for (ServerPlayer p : players(12)) {
                        double dist = p.distanceTo(this);
                        if (dist < (p2 ? 9 : 4.6)) {
                            hurtP(p, p2 ? 10f : 8f, true);
                            Vec3 k = p.position().subtract(position()).multiply(1, 0, 1);
                            k = k.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : k.normalize();
                            p.setDeltaMovement(k.x * (p2 ? 1.6 : 0.7), p2 ? 0.55 : 0.3, k.z * (p2 ? 1.6 : 0.7));
                            p.hurtMarked = true;
                        }
                    }
                }
                if (atkT >= 84) {
                    endAtk(p2 ? 14 : 26);
                }
            }
            case 2 -> {   // orbe cian: repele
                Vec3 h = position().add(look().scale(0.9)).add(0, 1.6, 0);
                if (atkT == 1) {
                    fx(new ShinFxPacket(ShinFxPacket.ORB, h, Vec3.ZERO, 0.2f, 1.0f, 14, 3));
                }
                if (atkT == 14) {
                    shoot(h, t.getEyePosition(), 3, 1.0, 0.9f, 9f, 4.6f, 60, 3);
                    lv.playSound(null, getX(), getY(), getZ(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.HOSTILE, 2.0f, 1.2f);
                }
                if (p2 && atkT == 20) {
                    shoot(h, t.getEyePosition().add(2, 0, 0), 3, 1.0, 0.9f, 9f, 4.6f, 60, 3);
                    shoot(h, t.getEyePosition().add(-2, 0, 0), 3, 1.0, 0.9f, 9f, 4.6f, 60, 3);
                }
                if (atkT >= 34) {
                    endAtk(p2 ? 12 : 22);
                }
            }
            case 3 -> {
                if (atkT == 1) {
                    lv.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 25, 0.4, 0.8, 0.4, 0.05);
                }
                if (atkT == 8) {
                    teleportBehind(t, 2.4);
                    lv.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 25, 0.4, 0.8, 0.4, 0.05);
                }
                if (atkT == 18 || atkT == 26) {
                    cone(lv, 3.8, 8f, 0.6);
                    slashFx(4, 0);
                }
                if (atkT >= 34) {
                    endAtk(p2 ? 10 : 20);
                }
            }
            default -> endAtk(20);
        }
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (kind == Kind.NOXAEL) {
            if (src.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL) || src.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)) {
                return super.hurt(src, amount);
            }
            if (!introDone || dying || level().isClientSide) {
                return false;
            }
            int cat = category(src);
            float amt = amount;
            if (vuln > 0) {
                amt *= 1.25f;
            }
            amt *= 1f - resist[cat];
            dmgAcc[cat] += amount;
            dmgTot[cat] += amount;
            if (level() instanceof ServerLevel lv) {
                lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 3 + random.nextDouble() * 4, getZ(), 5, 1.4, 1.6, 1.4, 0.1);
                if (resist[cat] >= 0.2f && adaptMsgCd <= 0 && src.getEntity() instanceof ServerPlayer sp) {
                    adaptMsgCd = 25;
                    sp.displayClientMessage(Component.literal("§7Noxael ya conoce tu §f" + CATN[cat] + " §7(" + Math.round(resist[cat] * 100) + "% menos daño)"), true);
                }
            }
            return super.hurt(src, amt);
        }
        if (kind == Kind.UMBRA || kind == Kind.SUMMONER || seq > 0) {
            return src.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL) || src.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD) ? super.hurt(src, amount) : false;
        }
        if (kind == Kind.AURELIO && infinity() && (src.is(DamageTypeTags.IS_PROJECTILE) || src.isIndirect())) {
            if (level() instanceof ServerLevel lv) {
                lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1, getZ(), 6, 0.8, 0.8, 0.8, 0.1);
            }
            return false;
        }
        return super.hurt(src, amount);
    }

    @Override
    public void die(DamageSource src) {
        if (!level().isClientSide && kind == Kind.NOXAEL && !seqDone) {
            if (!dying) {
                dying = true;
                deathSeq = 0;
                setInvulnerable(true);
                setNoAi(true);
                setTarget(null);
                projs.clear();
                rifts.clear();
                entityData.set(ATK, 0);
                entityData.set(POSE, 4);
            }
            setHealth(1.0f);
            return;
        }
        if (!level().isClientSide && kind == Kind.AURELIO && !seqDone) {
            if (seq == 0) {
                seq = 1;
                setHealth(1.0f);
                setInvulnerable(true);
                setNoAi(true);
                setNoGravity(true);
                setTarget(null);
                projs.clear();
                entityData.set(ATK, 0);
                entityData.set(FLAGS, entityData.get(FLAGS) & ~F_INF);
            }
            setHealth(1.0f);
            return;
        }
        super.die(src);
        if (!level().isClientSide && kind != Kind.UMBRA && kind != Kind.SUMMONER && kind != Kind.NOXAEL) {
            ServerLevel lv = (ServerLevel) level();
            for (ShinBossEntity e : lv.getEntitiesOfClass(ShinBossEntity.class, getBoundingBox().inflate(12), e -> e.kind == Kind.UMBRA && e.ownerId() == getId())) {
                lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, e.getX(), e.getY() + 2, e.getZ(), 60, 1, 1.5, 1, 0.08);
                e.discard();
            }
            ShinjukuManager.bossDone(lv, inst, kind == Kind.SOREN ? 0 : kind == Kind.MAGMOR ? 1 : 3);
        }
    }

    /** Muerte de Aurelio: rodilla, ascenso en la luz del alba, orbes que giran y se funden, y la explosión de nova. */
    private void tickSequence(ServerLevel lv) {
        seq++;
        setDeltaMovement(Vec3.ZERO);
        int orbStart = RISE_AT + RISE_T + POINT_T;
        int boom = orbStart + ORBIT_T + CHARGE_T;
        if (seq == 2) {
            entityData.set(POSE, 1);
            lv.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.5f, 1.4f);
            bar("§6Aurelio cae de rodillas... pero la luz no se apaga.");
        }
        if (seq < RISE_AT && seq % 4 == 0) {
            lv.sendParticles(ParticleTypes.ASH, getX(), getY() + 1, getZ(), 6, 0.5, 0.6, 0.5, 0.01);
        }
        if (seq == RISE_AT) {
            entityData.set(POSE, 2);
            riseY0 = getY();
            lv.playSound(null, getX(), getY(), getZ(), ModSounds.AURELIO_RISE.get(), SoundSource.HOSTILE, 10.0f, 1.0f);
            fx(new ShinFxPacket(ShinFxPacket.DAWN, position(), Vec3.ZERO, 0, 0, 400, 0));
        }
        if (seq > RISE_AT && seq <= RISE_AT + RISE_T) {
            double k = (seq - RISE_AT) / (double) RISE_T;
            double e = k * k * (3 - 2 * k);
            setPos(getX(), riseY0 + RISE_H * e, getZ());
            if (seq % 2 == 0) {
                lv.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 4, 0.6, 1.0, 0.6, 0.02);
                lv.sendParticles(ParticleTypes.FLAME, getX(), getY() - 0.2, getZ(), 2, 0.3, 0.1, 0.3, 0.02);
            }
        }
        if (seq == RISE_AT + RISE_T) {
            entityData.set(POSE, 3);
        }
        if (seq == orbStart) {
            entityData.set(POSE, 4);
            fx(new ShinFxPacket(ShinFxPacket.DAWN_END, position(), Vec3.ZERO, 0, 0, 1, 0));
            fx(new ShinFxPacket(ShinFxPacket.ORBS, position(), Vec3.ZERO, (float) (fy + 16), 0, ORBIT_T + CHARGE_T, ORBIT_T));
            title("§e⚠ NOVA DEL ALBA", "§7¡Ponte a cubierto tras una estructura sólida!");
            lv.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 8.0f, 0.5f);
        }
        if (seq > orbStart && seq < boom && (seq - orbStart) % 20 == 0) {
            bar("§e⚠ ¡Escóndete tras una estructura sólida! §7(" + ((boom - seq) / 20 + 1) + ")");
            lv.playSound(null, getX(), getY() - 10, getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 8.0f, 0.5f + (seq - orbStart) / 300f);
        }
        if (seq == boom) {
            Vec3 c = new Vec3(getX(), fy + 16, getZ());
            fx(new ShinFxPacket(ShinFxPacket.FLASH, Vec3.ZERO, Vec3.ZERO, 0f, 0f, 70, 5));
            fx(new ShinFxPacket(ShinFxPacket.BURST, c, Vec3.ZERO, 6f, 70f, 24, 5));
            lv.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 14.0f, 0.5f);
            lv.playSound(null, c.x, c.y, c.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 14.0f, 0.6f);
            lv.playSound(null, c.x, c.y, c.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 14.0f, 0.5f);
            for (ServerPlayer p : players(150)) {
                if (p.position().distanceTo(c) > 75) {
                    continue;
                }
                boolean covered = true;
                for (double dy : new double[]{0.2, 0.9, 1.6}) {
                    if (!blocked(c, p.position().add(0, dy, 0))) {
                        covered = false;
                        break;
                    }
                }
                if (covered) {
                    p.displayClientMessage(Component.literal("§a✔ ¡La estructura te protegió!"), true);
                    continue;
                }
                hurtP(p, 32f, true);
                Vec3 k = p.position().subtract(c).multiply(1, 0, 1);
                k = k.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : k.normalize();
                p.setDeltaMovement(k.x * 1.4, 0.7, k.z * 1.4);
                p.hurtMarked = true;
            }
            lv.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 300, 12, 8, 12, 0.5);
            lv.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 6, 8, 4, 8, 0);
        }
        if (seq == boom + 6) {
            seqDone = true;
            discard();
            ShinjukuManager.bossDone(lv, inst, 3);
        }
    }

    // ================================================================== NOXAEL, POLILLA DEL FIN (jefe final)
    private static final String[] CATN = {"físico", "proyectiles", "magia", "fuego y explosiones"};
    private static final int INTRO_END = 300;

    private int summonerId = -1;
    private boolean introDone, dying, openSlashDone, forcedSpin;
    private int intro, deathSeq, spinCd = 500, pendingSpin = -1, vuln, slashCd = 99999, adaptMsgCd, resistTick, dashT;
    private final float[] dmgAcc = new float[4], dmgTot = new float[4], resist = new float[4];
    private final List<double[]> rifts = new ArrayList<>();
    private Vec3 dashDir = Vec3.ZERO;
    private final List<Vec3> slashDirs = new ArrayList<>();
    private final java.util.Set<Integer> dashHit = new java.util.HashSet<>();
    private double slashOx, slashOz;
    private double flyX0, flyY0, flyZ0, wallX, wallY, wallZ;

    /** El gestor lo llama antes de añadirlo al mundo: queda oculto hasta que acabe el ritual de invocación. */
    public void beginIntro(ShinBossEntity summoner) {
        summonerId = summoner.getId();
        entityData.set(FLAGS, F_HIDDEN);
        entityData.set(SIZEP, 0);
        entityData.set(BAND, 0);
        entityData.set(POSE, 1);
        setInvulnerable(true);
        setNoAi(true);
    }

    private void syncResist() {
        int v = 0;
        for (int i = 0; i < 4; i++) {
            v |= (Math.round(resist[i] * 100) & 0xFF) << (i * 8);
        }
        entityData.set(RESIST, v);
    }

    private static int category(DamageSource s) {
        if (s.is(DamageTypeTags.IS_FIRE) || s.is(DamageTypeTags.IS_EXPLOSION)) {
            return 3;
        }
        if (s.is(DamageTypeTags.IS_PROJECTILE)) {
            return 1;
        }
        if (s.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK) || s.is(net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK)) {
            return 0;
        }
        return 2;
    }

    private void freezePlayers(boolean on) {
        for (ServerPlayer p : players(150)) {
            if (on) {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 9, false, false, false));
                p.addEffect(new MobEffectInstance(MobEffects.JUMP, 40, 128, false, false, false));
            } else {
                p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                p.removeEffect(MobEffects.JUMP);
            }
        }
    }

    private ShinBossEntity summoner() {
        return level().getEntity(summonerId) instanceof ShinBossEntity s && s.kind == Kind.SUMMONER ? s : null;
    }

    /** Escena de invocación: sellos, aparición vendada, las vendas se rompen, el golpe al invocador y el título. */
    private void tickIntro(ServerLevel lv) {
        intro++;
        int t = intro;
        ShinBossEntity sm = summoner();
        setDeltaMovement(Vec3.ZERO);
        getNavigation().stop();
        if (t == 1) {
            fx(new ShinFxPacket(ShinFxPacket.CINE, Vec3.ZERO, Vec3.ZERO, 0, 0, 80, 0));
            fx(new ShinFxPacket(ShinFxPacket.SHAKE, Vec3.ZERO, Vec3.ZERO, 0.5f, 0, 60, 0));
        }
        if (t <= INTRO_END - 8 && t % 20 == 1) {
            freezePlayers(true);
        }
        Vec3 sp = sm != null ? sm.position() : position();
        // ritual de sellos
        if (t < 64) {
            if (sm != null) {
                sm.entityData.set(POSE, 1);
                sm.entityData.set(ATKT, t);
                sm.face(sp.add(0, 0, -10));
            }
            if (t % 8 == 2) {
                fx(new ShinFxPacket(ShinFxPacket.RING, sp.add(0, 0.1, 0), Vec3.ZERO, 5f - t / 20f, 5f - t / 20f, 22, 6));
                lv.playSound(null, sp.x, sp.y, sp.z, SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 4.0f, 0.5f + t / 90f);
            }
            if (t % 3 == 0) {
                lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, sp.x, sp.y + 0.2, sp.z, 4, 1.6, 0.1, 1.6, 0.03);
                lv.sendParticles(ParticleTypes.ENCHANT, sp.x, sp.y + 1.0, sp.z, 8, 1.4, 1.0, 1.4, 0.4);
            }
            if (t == 30) {
                fx(new ShinFxPacket(ShinFxPacket.SHAKE, Vec3.ZERO, Vec3.ZERO, 0.9f, 0, 40, 0));
                lv.playSound(null, sp.x, sp.y, sp.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 6.0f, 0.4f);
            }
        }
        if (t == 64) {
            fx(new ShinFxPacket(ShinFxPacket.CINE, Vec3.ZERO, Vec3.ZERO, 0, 0, 24, 1));
            fx(new ShinFxPacket(ShinFxPacket.SHAKE, Vec3.ZERO, Vec3.ZERO, 2.4f, 0, 40, 0));
            lv.playSound(null, sp.x, sp.y, sp.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 8.0f, 0.5f);
            lv.playSound(null, sp.x, sp.y, sp.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 8.0f, 0.6f);
        }
        if (t == 70) {
            // aparece detrás del invocador, del tamaño de un jugador y envuelto en vendas
            Vec3 at = sp.add(0, 0, 5.5);
            setPos(at.x, at.y, at.z);
            setYRot(180f);
            yBodyRot = 180f;
            yHeadRot = 180f;
            entityData.set(FLAGS, 0);
            lv.playSound(null, at.x, at.y, at.z, SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 6.0f, 0.5f);
            lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + 1, at.z, 50, 0.6, 1.0, 0.6, 0.08);
        }
        if (t >= 70 && t < 230) {
            setYRot(180f);
            yBodyRot = 180f;
            yHeadRot = 180f;
            if (sm != null && t > 80) {
                sm.entityData.set(POSE, 3);   // el invocador baja los brazos, tembloroso
            }
        }
        // las vendas se tensan y se rompen mientras crece
        if (t >= 86 && t < 230) {
            double k = (t - 86) / 144.0;
            double e = k * k * (3 - 2 * k);
            int band = (int) Math.round(e * 100);
            entityData.set(BAND, band);
            entityData.set(SIZEP, (int) Math.round(Mth.clamp((t - 120) / 110.0, 0, 1) * 100));
            if (t % 5 == 0) {
                lv.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.WHITE_WOOL.defaultBlockState()),
                        getX(), getY() + getBbHeight() * 0.5, getZ(), 6 + band / 8, getBbWidth() * 0.6, getBbHeight() * 0.4, getBbWidth() * 0.6, 0.25);
            }
            if (t % 18 == 0) {
                lv.playSound(null, getX(), getY() + 1, getZ(), SoundEvents.WOOL_BREAK, SoundSource.HOSTILE, 5.0f, 0.5f + band / 200f);
                fx(new ShinFxPacket(ShinFxPacket.SHAKE, Vec3.ZERO, Vec3.ZERO, 0.5f + band / 70f, 0, 20, 0));
            }
            if (t == 150 || t == 190) {
                lv.playSound(null, getX(), getY() + 2, getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 8.0f, 0.5f);
            }
        }
        if (t == 230) {
            entityData.set(BAND, 100);
            entityData.set(SIZEP, 100);
            entityData.set(POSE, 2);
            entityData.set(FLAGS, F_ACTIVE);
            lv.playSound(null, getX(), getY() + 3, getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 12.0f, 0.4f);
            lv.playSound(null, getX(), getY() + 3, getZ(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 12.0f, 0.6f);
            fx(new ShinFxPacket(ShinFxPacket.BURST, position().add(0, 4, 0), Vec3.ZERO, 2f, 30f, 22, 7));
            fx(new ShinFxPacket(ShinFxPacket.FLASH, Vec3.ZERO, Vec3.ZERO, 0, 0, 12, 5));
            fx(new ShinFxPacket(ShinFxPacket.SHAKE, Vec3.ZERO, Vec3.ZERO, 2.6f, 0, 60, 0));
            title("§4☠ NOXAEL", "§7Polilla del Fin");
        }
        // el golpe: el invocador sale despedido contra un edificio
        if (t == 252) {
            entityData.set(POSE, 5);
            if (sm != null) {
                flyX0 = sm.getX();
                flyY0 = sm.getY();
                flyZ0 = sm.getZ();
                wallX = ax + 63.2;
                wallY = fy + 9;
                wallZ = flyZ0 - 2;
            }
        }
        if (t >= 252 && t <= 292 && sm != null) {
            Vec3 dd = new Vec3(sm.getX() - getX(), 0, sm.getZ() - getZ());
            if (t < 262) {
                face(new Vec3(sm.getX(), 0, sm.getZ()));
                entityData.set(ATKT, t - 252);
            }
            if (t == 262) {
                lv.playSound(null, sm.getX(), sm.getY(), sm.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 8.0f, 0.5f);
                fx(new ShinFxPacket(ShinFxPacket.BURST, sm.position().add(0, 1, 0), Vec3.ZERO, 0.5f, 7f, 10, 7));
                fx(new ShinFxPacket(ShinFxPacket.SHAKE, Vec3.ZERO, Vec3.ZERO, 3.0f, 0, 24, 0));
                sm.entityData.set(POSE, 2);
            }
            if (t > 262 && t <= 290) {
                double k = (t - 262) / 28.0;
                double x = Mth.lerp(k, flyX0, wallX), z = Mth.lerp(k, flyZ0, wallZ);
                double y = Mth.lerp(k, flyY0 + 1.0, wallY) + Math.sin(k * Math.PI) * 4.0;
                sm.setPos(x, y, z);
                sm.entityData.set(ATKT, t);
                lv.sendParticles(ParticleTypes.CLOUD, x, y + 1, z, 3, 0.2, 0.2, 0.2, 0.02);
                lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 1, z, 2, 0.2, 0.2, 0.2, 0.02);
            }
            if (t == 290) {
                Vec3 w = new Vec3(wallX, wallY, wallZ);
                fx(new ShinFxPacket(ShinFxPacket.BURST, w, Vec3.ZERO, 0.5f, 9f, 12, 6));
                fx(new ShinFxPacket(ShinFxPacket.SHAKE, Vec3.ZERO, Vec3.ZERO, 2.2f, 0, 30, 0));
                lv.playSound(null, w.x, w.y, w.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 10.0f, 0.5f);
                lv.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState()),
                        w.x - 1, w.y, w.z, 120, 2.0, 3.0, 4.0, 0.4);
                lv.sendParticles(ParticleTypes.SOUL, w.x - 1, w.y, w.z, 40, 1, 2, 2, 0.1);
                sm.discard();
                bar("§8El invocador cae... y Noxael queda libre.");
            }
        }
        if (t >= INTRO_END) {
            introDone = true;
            freezePlayers(false);
            setInvulnerable(false);
            setNoAi(false);
            entityData.set(POSE, 0);
            entityData.set(ATKT, 0);
            cd = 30;
            slashCd = 99999;
            spinCd = 360;
        }
    }

    private void tickNoxael(ServerLevel lv) {
        if (dying) {
            tickNoxDeath(lv);
            return;
        }
        if (!introDone) {
            tickIntro(lv);
            return;
        }
        tickRifts(lv);
        if (adaptMsgCd > 0) {
            adaptMsgCd--;
        }
        if (vuln > 0) {
            vuln--;
        }
        for (int i = 0; i < 4; i++) {
            dmgAcc[i] *= 0.998f;
        }
        if (++resistTick >= 20) {
            resistTick = 0;
            boolean ch = false;
            for (int i = 0; i < 4; i++) {
                if (resist[i] > 0) {
                    resist[i] = Math.max(0, resist[i] - 0.012f);
                    ch = true;
                }
            }
            if (ch) {
                syncResist();
            }
        }
        if (tickCount % 120 == 0) {
            lv.playSound(null, getX(), getY() + 3, getZ(), SoundEvents.PHANTOM_AMBIENT, SoundSource.HOSTILE, 6.0f, 0.4f);
        }
        float hp = getHealth() / getMaxHealth();
        if (!p2 && hp <= 0.66f) {
            p2 = true;
            entityData.set(FLAGS, entityData.get(FLAGS) | F_P2);
            noxPhase(lv, 2);
        }
        if (!p3 && hp <= 0.33f) {
            p3 = true;
            entityData.set(FLAGS, entityData.get(FLAGS) | F_P3);
            noxPhase(lv, 3);
        }
        LivingEntity t = getTarget();
        if (t == null || !t.isAlive()) {
            Player np = level().getNearestPlayer(this, 120);
            if (np != null && !np.isSpectator() && !np.isCreative()) {
                setTarget(np);
                t = np;
            } else {
                return;
            }
        }
        if (stun > 0) {
            stun--;
            getNavigation().stop();
            return;
        }
        if (spinCd > 0) {
            spinCd--;
        }
        if (slashCd > 0) {
            slashCd--;
        }
        if (pendingSpin < 0 && spinCd <= 0) {
            float thr = getMaxHealth() * 0.10f;
            int best = -1;
            for (int i = 0; i < 4; i++) {
                if (dmgAcc[i] >= thr && (best < 0 || dmgAcc[i] > dmgAcc[best])) {
                    best = i;
                }
            }
            if (best >= 0) {
                pendingSpin = best;
            }
        }
        if (atk() != 0) {
            atkT++;
            entityData.set(ATKT, atkT);
        }
        stepNoxael(lv, t);
    }

    private boolean p3;

    private void noxPhase(ServerLevel lv, int ph) {
        int dom = 0;
        for (int i = 1; i < 4; i++) {
            if (dmgTot[i] > dmgTot[dom]) {
                dom = i;
            }
        }
        pendingSpin = dom;
        forcedSpin = true;
        spinCd = 0;
        if (atk() != 0) {
            endAtk(0);
        }
        lv.playSound(null, getX(), getY() + 3, getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 8.0f, 0.5f);
        fx(new ShinFxPacket(ShinFxPacket.BURST, position().add(0, 4, 0), Vec3.ZERO, 2f, 26f, 18, 6));
        if (ph == 2) {
            title("§5La rueda gira", "§7Noxael aprende de ti");
            slashCd = 200;
        } else {
            title("§4Eclipse", "§7La polilla ya no se contiene");
            slashCd = 120;
        }
    }

    private void walk(LivingEntity t, double speed) {
        if (speed <= 0) {
            getNavigation().stop();
        } else {
            getNavigation().moveTo(t, speed);
            if (distanceTo(t) > 14 && getNavigation().isDone()) {
                Vec3 d = t.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.22);
                setDeltaMovement(d.x, getDeltaMovement().y, d.z);
            }
        }
        getLookControl().setLookAt(t, 40, 40);
    }

    private void stepNoxael(ServerLevel lv, LivingEntity t) {
        int a = atk();
        double d = distanceTo(t);
        if (a == 0) {
            walk(t, d > 8 ? 1.2 : 0);
            if (cd > 0) {
                cd--;
                return;
            }
            if (pendingSpin >= 0) {
                startAtk(7);
                return;
            }
            if (!openSlashDone && getHealth() <= getMaxHealth() * 0.85f) {
                openSlashDone = true;
                startAtk(9);
                return;
            }
            if (slashCd <= 0 && p2) {
                startAtk(9);
                return;
            }
            float r = random.nextFloat();
            if (d < 11) {
                startAtk(r < 0.36f ? 1 : r < 0.58f ? 2 : r < 0.78f ? 4 : 6);
            } else {
                startAtk(r < 0.28f ? 3 : r < 0.58f ? 5 : r < 0.80f ? 6 : 1);
            }
            return;
        }
        int ck = p3 ? 8 : p2 ? 16 : 26;
        if (a != 3 && a != 9 && a != 7) {
            face(t.position());
        }
        switch (a) {
            case 1 -> {   // triple tajo con la falcata lunar
                if (atkT == 6) {
                    lunge(t, 1.0);
                }
                if (atkT == 14 || atkT == 24 || atkT == 36) {
                    cone(lv, 12.5, atkT == 36 ? 22f : 14f, atkT == 36 ? 1.9 : 1.0);
                    Vec3 l = look();
                    fx(new ShinFxPacket(ShinFxPacket.CRESCENT, position().add(l.scale(3.5)).add(0, 4.2, 0), l.scale(0.6), 8.5f, atkT == 24 ? 2 : atkT == 36 ? 3 : 1, 9, 7));
                }
                if (atkT >= 50) {
                    endAtk(ck);
                }
            }
            case 2 -> {   // puño sísmico
                if (atkT == 1) {
                    lock = position().add(look().scale(6.5));
                    fx(new ShinFxPacket(ShinFxPacket.RING, lock.add(0, 0.1, 0), Vec3.ZERO, 8f, 8f, 26, 7));
                    lv.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 5.0f, 0.5f);
                }
                if (atkT == 26) {
                    lunarSmash(lv, lock, 8.0, 20f);
                }
                if (atkT >= 42) {
                    endAtk(ck);
                }
            }
            case 3 -> {   // embestida alada
                if (atkT == 1) {
                    dashDir = new Vec3(t.getX() - getX(), 0, t.getZ() - getZ()).normalize();
                    dashHit.clear();
                    fx(new ShinFxPacket(ShinFxPacket.AIMLINE, position().add(0, 0.12, 0), dashDir, 46f, 2.4f, 18, 7));
                    lv.playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_SWOOP, SoundSource.HOSTILE, 6.0f, 0.4f);
                }
                if (atkT < 18) {
                    getNavigation().stop();
                    float yaw = (float) (Mth.atan2(dashDir.z, dashDir.x) * 180 / Math.PI) - 90f;
                    setYRot(yaw);
                    yBodyRot = yaw;
                    yHeadRot = yaw;
                }
                if (atkT >= 18 && atkT <= 32) {
                    setDeltaMovement(dashDir.x * 2.0, getDeltaMovement().y, dashDir.z * 2.0);
                    for (ServerPlayer p : players(12)) {
                        if (!dashHit.contains(p.getId()) && p.position().subtract(position()).multiply(1, 0, 1).length() < 5.2 && Math.abs(p.getY() - getY()) < 7) {
                            dashHit.add(p.getId());
                            hurtP(p, 18f, false);
                            Vec3 side = new Vec3(-dashDir.z, 0, dashDir.x);
                            double sg = Math.signum(p.position().subtract(position()).dot(side));
                            p.setDeltaMovement(side.x * sg * 1.5 + dashDir.x * 0.6, 0.5, side.z * sg * 1.5 + dashDir.z * 0.6);
                            p.hurtMarked = true;
                        }
                    }
                    if (atkT % 3 == 0) {
                        lv.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 4, getZ(), 6, 1.5, 2, 1.5, 0.05);
                    }
                }
                if (atkT >= 40) {
                    endAtk(ck + 10);
                }
            }
            case 4 -> {   // ráfaga de alas
                if (atkT == 1) {
                    fx(new ShinFxPacket(ShinFxPacket.RING, position().add(0, 0.1, 0), Vec3.ZERO, 20f, 20f, 24, 7));
                    lv.playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.HOSTILE, 6.0f, 0.4f);
                }
                if (atkT == 24) {
                    fx(new ShinFxPacket(ShinFxPacket.RING, position().add(0, 0.2, 0), Vec3.ZERO, 22f, 0f, 14, 7));
                    fx(new ShinFxPacket(ShinFxPacket.BURST, position().add(0, 3, 0), Vec3.ZERO, 1f, 20f, 12, 7));
                    fx(new ShinFxPacket(ShinFxPacket.SHAKE, Vec3.ZERO, Vec3.ZERO, 1.2f, 0, 14, 0));
                    lv.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 6.0f, 0.7f);
                    for (ServerPlayer p : players(24)) {
                        Vec3 away = p.position().subtract(position()).multiply(1, 0, 1);
                        if (away.length() > 20.5) {
                            continue;
                        }
                        away = away.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : away.normalize();
                        hurtP(p, 10f, true);
                        p.setDeltaMovement(away.x * 1.8, 0.55, away.z * 1.8);
                        p.hurtMarked = true;
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
                    }
                }
                if (atkT >= 38) {
                    endAtk(ck);
                }
            }
            case 5 -> {   // polvo lunar: orbes que se abren en abanico
                if (atkT == 1) {
                    lv.playSound(null, getX(), getY() + 4, getZ(), SoundEvents.PHANTOM_AMBIENT, SoundSource.HOSTILE, 6.0f, 0.3f);
                }
                if (atkT >= 10 && atkT <= 34 && atkT % 8 == 2) {
                    int n = p3 ? 7 : p2 ? 5 : 4;
                    Vec3 base = t.getEyePosition();
                    for (int i = 0; i < n; i++) {
                        Vec3 side = new Vec3(-(base.z - getZ()), 0, base.x - getX()).normalize();
                        double off = (i - (n - 1) / 2.0) * 3.2 + (random.nextDouble() - 0.5) * 1.5;
                        Vec3 from = position().add(0, 6.0, 0).add(side.scale((i % 2 == 0 ? 1 : -1) * 3.5));
                        shoot(from, base.add(side.scale(off)), 4, 0.62, 0.7f, 9f, 3.4f, 90, 7);
                    }
                    lv.playSound(null, getX(), getY() + 5, getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 6.0f, 0.6f);
                }
                if (atkT >= 48) {
                    endAtk(ck);
                }
            }
            case 6 -> {   // derrumbe: cascotes caen sobre los jugadores
                if (atkT == 1) {
                    locks.clear();
                    List<ServerPlayer> ps = players(100);
                    int n = 6 + (p2 ? 3 : 0) + (p3 ? 3 : 0);
                    for (int i = 0; i < n; i++) {
                        Vec3 c = ps.isEmpty() ? position() : ps.get(random.nextInt(ps.size())).position();
                        locks.add(c.add((random.nextDouble() - 0.5) * 16, 0, (random.nextDouble() - 0.5) * 16));
                    }
                    for (Vec3 c : locks) {
                        fx(new ShinFxPacket(ShinFxPacket.RING, new Vec3(c.x, fy + 0.1, c.z), Vec3.ZERO, 4.4f, 4.4f, 36, 6));
                    }
                    lv.playSound(null, getX(), getY() + 5, getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 5.0f, 0.6f);
                }
                if (atkT == 20) {
                    fx(new ShinFxPacket(ShinFxPacket.SHAKE, Vec3.ZERO, Vec3.ZERO, 0.8f, 0, 18, 0));
                }
                if (atkT == 36) {
                    for (Vec3 c : locks) {
                        Vec3 g = new Vec3(c.x, fy, c.z);
                        fx(new ShinFxPacket(ShinFxPacket.BURST, g.add(0, 1, 0), Vec3.ZERO, 0.6f, 4.6f, 12, 6));
                        lv.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState()),
                                g.x, g.y + 1, g.z, 50, 1.6, 1.4, 1.6, 0.3);
                        lv.playSound(null, g.x, g.y, g.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 3.0f, 0.7f);
                        for (ServerPlayer p : players(120)) {
                            if (p.position().subtract(g).multiply(1, 0, 1).length() < 4.4 && Math.abs(p.getY() - g.y) < 3.5) {
                                hurtP(p, 16f, false);
                                p.setDeltaMovement(0, 0.8, 0);
                                p.hurtMarked = true;
                            }
                        }
                    }
                }
                if (atkT >= 52) {
                    endAtk(ck);
                }
            }
            case 7 -> stepSpin(lv);
            case 9 -> stepSlash(lv, t);
            default -> endAtk(20);
        }
    }

    private void lunarSmash(ServerLevel lv, Vec3 c, double r, float dmg) {
        fx(new ShinFxPacket(ShinFxPacket.RING, c.add(0, 0.1, 0), Vec3.ZERO, (float) r + 3f, 0f, 14, 7));
        fx(new ShinFxPacket(ShinFxPacket.BURST, c.add(0, 0.6, 0), Vec3.ZERO, 0.5f, (float) r, 12, 7));
        fx(new ShinFxPacket(ShinFxPacket.SHAKE, Vec3.ZERO, Vec3.ZERO, 1.4f, 0, 16, 0));
        lv.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 6.0f, 0.5f);
        lv.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState()), c.x, c.y + 0.4, c.z, 90, r * 0.4, 0.3, r * 0.4, 0.35);
        for (ServerPlayer p : players(r + 8)) {
            double dist = p.position().subtract(c).multiply(1, 0, 1).length();
            if (dist <= r && Math.abs(p.getY() - c.y) < 3.5) {
                hurtP(p, dmg, false);
                Vec3 k = p.position().subtract(c).multiply(1, 0, 1);
                k = k.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : k.normalize();
                p.setDeltaMovement(k.x * 1.0, 0.85, k.z * 1.0);
                p.hurtMarked = true;
            }
        }
    }

    /** La rueda lunar gira: Noxael aprende del tipo de daño que más ha recibido y gana resistencia a él; mientras gira queda expuesto. */
    private void stepSpin(ServerLevel lv) {
        getNavigation().stop();
        int c = Math.max(0, pendingSpin);
        if (atkT == 1) {
            entityData.set(WHEEL, tickCount);
            entityData.set(WCOUNT, entityData.get(WCOUNT) + 1);
            vuln = 90;
            lv.playSound(null, getX(), getY() + 6, getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 8.0f, 0.5f);
            lv.playSound(null, getX(), getY() + 6, getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 8.0f, 0.5f);
            fx(new ShinFxPacket(ShinFxPacket.RING, position().add(0, 0.1, 0), Vec3.ZERO, 9f, 9f, 24, 7));
            bar("§b☸ La rueda gira... §7Noxael estudia tu " + CATN[c]);
        }
        if (atkT == 22) {
            float gain = forcedSpin ? 0.5f : 0.4f;
            resist[c] = Math.min(0.7f, resist[c] + gain);
            dmgAcc[c] = 0;
            syncResist();
            fx(new ShinFxPacket(ShinFxPacket.BURST, position().add(0, 7.0, 0), Vec3.ZERO, 1f, 12f, 14, 7));
            lv.playSound(null, getX(), getY() + 6, getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.HOSTILE, 8.0f, 0.6f);
            for (ServerPlayer p : players(100)) {
                p.displayClientMessage(Component.literal("§b☸ Noxael se ha adaptado a: §f" + CATN[c] + " §7(" + Math.round(resist[c] * 100) + "%)  §8· cambia de método"), true);
            }
            if (forcedSpin) {
                fx(new ShinFxPacket(ShinFxPacket.RING, position().add(0, 0.2, 0), Vec3.ZERO, 22f, 0f, 14, 7));
                for (ServerPlayer p : players(24)) {
                    Vec3 away = p.position().subtract(position()).multiply(1, 0, 1);
                    if (away.length() > 20) {
                        continue;
                    }
                    away = away.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : away.normalize();
                    hurtP(p, 10f, true);
                    p.setDeltaMovement(away.x * 1.6, 0.6, away.z * 1.6);
                    p.hurtMarked = true;
                }
            }
        }
        if (atkT >= 40) {
            pendingSpin = -1;
            forcedSpin = false;
            spinCd = 360;
            endAtk(20);
        }
    }

    /** Tajo del Horizonte: una línea de corte que atraviesa toda la calle; ignora cualquier cobertura. */
    private void stepSlash(ServerLevel lv, LivingEntity t) {
        getNavigation().stop();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (atkT == 1) {
            title("§d⚔ TAJO DEL HORIZONTE", "§7¡Sal de la línea de corte!");
            lv.playSound(null, getX(), getY() + 5, getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 8.0f, 0.4f);
        }
        if (atkT < 30) {
            face(t.position());
            if (atkT % 8 == 0) {
                lv.playSound(null, getX(), getY() + 5, getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 6.0f, 0.5f + atkT / 60f);
            }
        }
        if (atkT == 30) {
            slashDirs.clear();
            slashOx = getX();
            slashOz = getZ();
            Vec3 d0 = new Vec3(t.getX() - getX(), 0, t.getZ() - getZ());
            d0 = d0.lengthSqr() < 0.01 ? look() : d0.normalize();
            slashDirs.add(d0);
            if (p3) {
                slashDirs.add(new Vec3(-d0.z, 0, d0.x));
            }
            for (Vec3 d : slashDirs) {
                fx(new ShinFxPacket(ShinFxPacket.AIMLINE, new Vec3(slashOx, fy + 0.12, slashOz), d, 150f, 1.7f, 42, 7));
            }
        }
        if (atkT > 30 && atkT < 72 && atkT % 10 == 0) {
            bar("§d⚔ ¡Sal de la línea! §7(el corte atraviesa cualquier cobertura)");
        }
        if (atkT == 72) {
            for (Vec3 d : slashDirs) {
                fx(new ShinFxPacket(ShinFxPacket.HSLASH, new Vec3(slashOx, fy, slashOz), d, 150f, 60f, 110, 7));
                rifts.add(new double[]{slashOx, slashOz, d.x, d.z, 110});
            }
            fx(new ShinFxPacket(ShinFxPacket.SHAKE, Vec3.ZERO, Vec3.ZERO, 3.2f, 0, 36, 0));
            fx(new ShinFxPacket(ShinFxPacket.FLASH, Vec3.ZERO, Vec3.ZERO, 0, 0, 10, 5));
            lv.playSound(null, slashOx, fy + 3, slashOz, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 14.0f, 0.5f);
            lv.playSound(null, slashOx, fy + 3, slashOz, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 14.0f, 1.6f);
            lv.playSound(null, slashOx, fy + 3, slashOz, SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.HOSTILE, 14.0f, 0.5f);
            for (ServerPlayer p : players(160)) {
                for (Vec3 d : slashDirs) {
                    Vec3 rel = new Vec3(p.getX() - slashOx, 0, p.getZ() - slashOz);
                    double along = rel.dot(d);
                    double lat = Math.abs(rel.x * d.z - rel.z * d.x);
                    if (along > -8 && along < 150 && lat < 1.9) {
                        hurtP(p, 40f, true);
                        double sg = Math.signum(rel.x * d.z - rel.z * d.x);
                        p.setDeltaMovement(-d.z * sg * 1.2, 0.5, d.x * sg * 1.2);
                        p.hurtMarked = true;
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                        break;
                    }
                }
            }
        }
        if (atkT >= 88) {
            endAtk(50);
            slashCd = p3 ? 600 : 900;
            vuln = 70;
            stun = 50;
        }
    }

    private void tickRifts(ServerLevel lv) {
        Iterator<double[]> it = rifts.iterator();
        while (it.hasNext()) {
            double[] r = it.next();
            r[4]--;
            if (r[4] <= 0) {
                it.remove();
                continue;
            }
            if (((int) r[4]) % 3 == 0) {
                double s = random.nextDouble() * 140;
                lv.sendParticles(ParticleTypes.END_ROD, r[0] + r[2] * s, fy + random.nextDouble() * 8, r[1] + r[3] * s, 2, 0.1, 0.4, 0.1, 0.01);
            }
            if (((int) r[4]) % 10 == 0) {
                for (ServerPlayer p : players(160)) {
                    double rx = p.getX() - r[0], rz = p.getZ() - r[1];
                    double lat = Math.abs(rx * r[3] - rz * r[2]);
                    double along = rx * r[2] + rz * r[3];
                    if (lat < 1.3 && along > -8 && along < 150) {
                        hurtP(p, 5f, true);
                    }
                }
            }
        }
    }

    private void tickNoxDeath(ServerLevel lv) {
        deathSeq++;
        setDeltaMovement(0, getDeltaMovement().y, 0);
        entityData.set(ATKT, deathSeq);
        if (deathSeq == 2) {
            title("§6✔ NOXAEL HA CAÍDO", "§7La polilla se apaga");
            lv.playSound(null, getX(), getY() + 4, getZ(), SoundEvents.ENDER_DRAGON_DEATH, SoundSource.HOSTILE, 12.0f, 0.5f);
        }
        if (deathSeq % 4 == 0 && deathSeq < 100) {
            lv.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 5, getZ(), 18, 2.2, 4.5, 2.2, 0.08);
            lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 3, getZ(), 12, 2.0, 3.0, 2.0, 0.05);
        }
        if (deathSeq % 20 == 0 && deathSeq < 100) {
            fx(new ShinFxPacket(ShinFxPacket.SHAKE, Vec3.ZERO, Vec3.ZERO, 1.4f, 0, 18, 0));
            lv.playSound(null, getX(), getY() + 3, getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 5.0f, 0.6f);
        }
        if (deathSeq == 100) {
            fx(new ShinFxPacket(ShinFxPacket.BURST, position().add(0, 5, 0), Vec3.ZERO, 3f, 36f, 22, 7));
            fx(new ShinFxPacket(ShinFxPacket.FLASH, Vec3.ZERO, Vec3.ZERO, 0, 0, 22, 5));
            lv.playSound(null, getX(), getY() + 4, getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 14.0f, 0.5f);
            lv.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 5, getZ(), 300, 6, 6, 6, 0.6);
        }
        if (deathSeq >= 104) {
            seqDone = true;
            discard();
            ShinjukuManager.bossDone(lv, inst, 4);
        }
    }

    // ------------------------------------------------------------------ Invocador (solo aparece en la escena)
    private void tickSummoner() {
        setDeltaMovement(Vec3.ZERO);
        if (tickCount > 600 && !(level().getEntity(ownerId()) instanceof ShinBossEntity)) {
            discard();
        }
    }

    // ------------------------------------------------------------------ Umbra
    private void tickUmbra() {
        Entity o = level().getEntity(ownerId());
        if (!(o instanceof ShinBossEntity) && ownerUuid != null && level() instanceof ServerLevel sl0) {
            o = sl0.getEntity(ownerUuid);
            if (o instanceof ShinBossEntity so0) {
                entityData.set(OWNER, so0.getId());
            }
        }
        if (!(o instanceof ShinBossEntity so) || !so.isAlive()) {
            if (tickCount > 10) {
                discard();
            }
            return;
        }
        float yaw = so.getYRot() * Mth.DEG_TO_RAD;
        Vec3 back = new Vec3(Mth.sin(yaw), 0, -Mth.cos(yaw));
        double dist = so.atk() == 9 ? 1.4 : 2.0;
        double bob = Math.sin(tickCount * 0.12) * 0.25;
        moveTo(so.getX() + back.x * dist, so.getY() + 0.7 + bob + (so.atk() == 9 ? 0.5 : 0), so.getZ() + back.z * dist, so.getYRot(), 0);
        yBodyRot = so.getYRot();
        yHeadRot = so.getYRot();
        entityData.set(ATK, so.atk());
        entityData.set(ATKT, so.atkT());
        entityData.set(FLAGS, so.phase2() ? F_P2 : 0);
    }

    @Override
    public boolean isPickable() {
        return kind != Kind.UMBRA && kind != Kind.SUMMONER && !hidden() && super.isPickable();
    }

    @Override
    public boolean isPushable() {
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
    public boolean fireImmune() {
        return kind == Kind.MAGMOR || kind == Kind.UMBRA || kind == Kind.NOXAEL;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean isSensitiveToWater() {
        return false;
    }

    // ------------------------------------------------------------------ cliente
    private void clientTick() {
        switch (kind) {
            case MAGMOR -> {
                if (random.nextInt(2) == 0) {
                    level().addParticle(ParticleTypes.FLAME, getRandomX(0.5), getY() + random.nextDouble() * 2.2, getRandomZ(0.5), 0, 0.03, 0);
                }
                if (random.nextInt(4) == 0) {
                    level().addParticle(ParticleTypes.LARGE_SMOKE, getRandomX(0.5), getY() + 2.2, getRandomZ(0.5), 0, 0.05, 0);
                }
                if (random.nextInt(8) == 0) {
                    level().addParticle(ParticleTypes.LAVA, getRandomX(0.5), getY() + 1.0, getRandomZ(0.5), 0, 0, 0);
                }
            }
            case UMBRA -> {
                if (random.nextInt(2) == 0) {
                    level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getRandomX(1.4), getY() + random.nextDouble() * 5.2, getRandomZ(1.4), 0, 0.03, 0);
                }
            }
            case AURELIO -> {
                if (random.nextInt(3) == 0) {
                    level().addParticle(ParticleTypes.END_ROD, getRandomX(0.6), getY() + random.nextDouble() * 2, getRandomZ(0.6), 0, 0.02, 0);
                }
            }
            case NOXAEL -> {
                if (!hidden() && random.nextInt(2) == 0) {
                    double h = getBbHeight();
                    level().addParticle(ParticleTypes.END_ROD, getRandomX(1.6), getY() + h * (0.3 + random.nextDouble() * 0.7), getRandomZ(1.6), 0, -0.02, 0);
                }
            }
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ sonidos
    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return kind == Kind.NOXAEL ? SoundEvents.PHANTOM_HURT : kind == Kind.MAGMOR ? SoundEvents.IRON_GOLEM_HURT : SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return kind == Kind.MAGMOR ? SoundEvents.IRON_GOLEM_DEATH : SoundEvents.PLAYER_DEATH;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }
}
