package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.network.GambitFxPacket;
import com.jetvalley.magiaclover.network.ShinFxPacket;
import com.jetvalley.magiaclover.registry.ModSounds;
import com.jetvalley.magiaclover.world.CasinoBoss;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Mammón, Serafín de la Casa: jefe colosal del Casino Carmesí. Sentado en su trono hasta que el grupo apuesta con él;
 * después se levanta y pelea con cartas, guantes gigantes, fichas, la ruleta del suelo, dados, tablero y tragamonedas.
 * Cada vez que baja de fase propone un "Doble o nada" (lo gestiona {@link CasinoBoss}).
 */
public class CasinoBossEntity extends Monster implements MagiaBoss {
    private static final EntityDataAccessor<Integer> ATK = SynchedEntityData.defineId(CasinoBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATKT = SynchedEntityData.defineId(CasinoBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FLAGS = SynchedEntityData.defineId(CasinoBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> POSE = SynchedEntityData.defineId(CasinoBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SEAT = SynchedEntityData.defineId(CasinoBossEntity.class, EntityDataSerializers.INT);

    public static final int F_P2 = 1, F_P3 = 2, F_SHOW = 4, F_RAGE = 8, F_BET = 16, F_FIGHT = 32;
    public static final int A_CARDS = 1, A_SLAM = 2, A_SWEEP = 3, A_CHIPS = 4, A_ROUL = 5, A_DICE = 6, A_TILES = 7, A_JACK = 8;
    public static final int P_STAND = 0, P_SEAT = 1, P_RISE = 2, P_LAUGH = 3, P_FURY = 4, P_BET = 5, P_DEAD = 6, P_STUN = 7;
    public static final float W = 6.5f, H = 19.5f;

    public int inst = -1;
    /** Centro de la arena (ruleta) y superficie del suelo. */
    public double ax, az;
    public int fy;
    /** Trono: posición del jefe sentado y de pie sobre la tarima. */
    public Vec3 seatPos = Vec3.ZERO, standPos = Vec3.ZERO, landPos = Vec3.ZERO;

    private int introT = -1;
    private boolean introLaugh;
    private int cd = 60, atkT, stun, last1 = -1, last2 = -1;
    private boolean dying;
    private int deathT;
    private Vec3 lock = Vec3.ZERO;
    private Vec3 lockDir = new Vec3(0, 0, -1);
    private int call;
    private int tileCol;

    private static final class Later {
        int t;
        Runnable r;
    }

    private final List<Later> later = new ArrayList<>();

    private static final class Proj {
        Vec3 pos, vel;
        int age, life;
        float dmg, blast;
    }

    private final List<Proj> projs = new ArrayList<>();

    public CasinoBossEntity(EntityType<? extends CasinoBossEntity> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.setPersistenceRequired();
        this.setMaxUpStep(2.6f);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 2600)
                .add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 120)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 6);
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
        entityData.define(POSE, P_SEAT);
        entityData.define(SEAT, 100);
    }

    @Override
    protected void registerGoals() {
    }

    // ------------------------------------------------------------------ estado sincronizado
    public int atk() {
        return entityData.get(ATK);
    }

    public int atkT() {
        return entityData.get(ATKT);
    }

    public int pose() {
        return entityData.get(POSE);
    }

    public int seat() {
        return entityData.get(SEAT);
    }

    public boolean flag(int f) {
        return (entityData.get(FLAGS) & f) != 0;
    }

    private void setFlag(int f, boolean on) {
        int v = entityData.get(FLAGS);
        entityData.set(FLAGS, on ? v | f : v & ~f);
    }

    public boolean phase2() {
        return flag(F_P2);
    }

    public boolean phase3() {
        return flag(F_P3);
    }

    public boolean inBet() {
        return flag(F_BET);
    }

    public boolean fighting() {
        return flag(F_FIGHT) && !dying;
    }

    // ------------------------------------------------------------------ MagiaBoss
    @Override
    public boolean bossActive() {
        return isAlive() && flag(F_SHOW);
    }

    @Override
    public String bossTitle() {
        return "Mammón, Serafín de la Casa";
    }

    @Override
    public int bossTheme() {
        return 8;
    }

    @Override
    public int bossPhase() {
        return phase3() ? 2 : phase2() ? 1 : 0;
    }

    @Override
    public float[] bossMarks() {
        return new float[]{0.66f, 0.33f};
    }

    @Override
    public String bossSubtitle() {
        if (!fighting()) {
            return "La casa te espera";
        }
        return phase3() ? "La casa siempre gana" : phase2() ? "Todo al rojo" : "Mesa abierta";
    }

    @Override
    public boolean bossColossal() {
        return true;
    }

    // ------------------------------------------------------------------ guardado
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("CasInst", inst);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        inst = tag.getInt("CasInst");
    }

    // ------------------------------------------------------------------ utilidades
    private double dmgMul() {
        return (flag(F_RAGE) ? 1.15 : 1.0) * (phase3() ? 1.1 : 1.0);
    }

    private float dmg(float base) {
        return (float) (base * dmgMul());
    }

    private void later(int delay, Runnable r) {
        Later l = new Later();
        l.t = delay;
        l.r = r;
        later.add(l);
    }

    private void gfx(int kind, Vec3 pos, float a, float b, int life, int extra) {
        if (level() instanceof ServerLevel lv) {
            GambitFxPacket.send(lv, pos, new GambitFxPacket(kind, pos, Vec3.ZERO, a, b, life, extra));
        }
    }

    private void sfx(ShinFxPacket p) {
        if (level() instanceof ServerLevel lv) {
            ShinFxPacket.send(lv, position(), p);
        }
    }

    private void snd(Vec3 at, SoundEvent ev, float vol, float pitch) {
        level().playSound(null, at.x, at.y, at.z, ev, SoundSource.HOSTILE, vol, pitch);
    }

    private void shake(float amp, int life) {
        sfx(new ShinFxPacket(ShinFxPacket.SHAKE, Vec3.ZERO, Vec3.ZERO, amp, 0, life, 0));
    }

    private List<ServerPlayer> players() {
        return level().getEntitiesOfClass(ServerPlayer.class, new AABB(ax - 70, fy - 10, az - 70, ax + 70, fy + 60, az + 70),
                p -> p.isAlive() && !p.isSpectator());
    }

    private ServerPlayer nearest(List<ServerPlayer> ps) {
        ServerPlayer best = null;
        double bd = 1e18;
        for (ServerPlayer p : ps) {
            double d = p.distanceToSqr(this);
            if (d < bd) {
                bd = d;
                best = p;
            }
        }
        return best;
    }

    private void face(Vec3 to) {
        double dx = to.x - getX(), dz = to.z - getZ();
        if (dx * dx + dz * dz < 1e-4) {
            return;
        }
        float yaw = (float) (Mth.atan2(dz, dx) * 180 / Math.PI) - 90f;
        float cur = getYRot();
        float d = Mth.wrapDegrees(yaw - cur);
        float lim = 14f;
        float ny = cur + Mth.clamp(d, -lim, lim);
        setYRot(ny);
        yBodyRot = ny;
        yHeadRot = ny;
    }

    private void faceNow(float yaw) {
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    private Vec3 dirTo(Vec3 to) {
        Vec3 d = new Vec3(to.x - getX(), 0, to.z - getZ());
        return d.lengthSqr() < 1e-6 ? new Vec3(0, 0, -1) : d.normalize();
    }

    private Vec3 flat(Vec3 p) {
        return new Vec3(p.x, fy + 0.04, p.z);
    }

    private void hurtP(ServerPlayer p, float dmg, boolean magic) {
        p.hurt(magic ? damageSources().indirectMagic(this, this) : damageSources().mobAttack(this), dmg);
    }

    private void knock(ServerPlayer p, Vec3 from, double h, double up) {
        if (p.isCreative()) {
            return;
        }
        Vec3 d = new Vec3(p.getX() - from.x, 0, p.getZ() - from.z);
        d = d.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : d.normalize();
        p.setDeltaMovement(p.getDeltaMovement().add(d.x * h, up, d.z * h));
        p.hurtMarked = true;
    }

    /** Daño de área en el suelo: jugadores a menos de {@code r} (en horizontal) del punto. */
    private void blast(Vec3 at, double r, float dmg, double knockH) {
        for (ServerPlayer p : players()) {
            if (Math.hypot(p.getX() - at.x, p.getZ() - at.z) <= r && Math.abs(p.getY() - at.y) < 7) {
                hurtP(p, dmg, true);
                knock(p, at, knockH, 0.45);
            }
        }
        if (level() instanceof ServerLevel lv) {
            lv.sendParticles(ParticleTypes.CRIT, at.x, at.y + 0.5, at.z, 20, r * 0.35, 0.3, r * 0.35, 0.3);
            lv.sendParticles(ParticleTypes.WAX_ON, at.x, at.y + 0.5, at.z, 10, r * 0.3, 0.5, r * 0.3, 0.1);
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
        cd = (int) (cool * (flag(F_RAGE) ? 0.75 : 1.0));
    }

    // ------------------------------------------------------------------ control externo (CasinoBoss)
    /** Fija la geometría de la sala del trono. */
    public void setup(int inst, double ax, double az, int fy, Vec3 seat, Vec3 stand, Vec3 land) {
        this.inst = inst;
        this.ax = ax;
        this.az = az;
        this.fy = fy;
        this.seatPos = seat;
        this.standPos = stand;
        this.landPos = land;
    }

    /** Sentado y visible (la barra aparece). */
    public void sit() {
        noPhysics = true;
        setNoGravity(true);
        setPos(seatPos.x, seatPos.y, seatPos.z);
        faceNow(180f);
        entityData.set(POSE, P_SEAT);
        entityData.set(SEAT, 100);
        setFlag(F_SHOW, true);
    }

    /** Arranca la escena: se ríe (el grupo perdió la apuesta) o se enfurece (ganó), se levanta y salta a la arena. */
    public void startIntro(boolean laugh) {
        introLaugh = laugh;
        introT = 0;
        setFlag(F_RAGE, !laugh);
        entityData.set(POSE, laugh ? P_LAUGH : P_FURY);
    }

    public void beginBet() {
        setFlag(F_BET, true);
        endAtk(0);
        projs.clear();
        later.clear();
        stun = 0;
        entityData.set(POSE, P_BET);
        setDeltaMovement(Vec3.ZERO);
    }

    /** Resultado del Doble o nada: si el grupo gana el jefe queda aturdido y pierde vida; si pierde, se cura. */
    public void endBet(boolean groupWon) {
        setFlag(F_BET, false);
        float max = getMaxHealth();
        if (groupWon) {
            setHealth(Math.max(2f, getHealth() - max * 0.05f));
            stun = 170;
        } else {
            setHealth(Math.min(max, getHealth() + max * 0.06f));
            stun = 0;
            entityData.set(POSE, P_STAND);
            cd = 40;
        }
    }

    /** Comando de desarrollo: lanza un ataque ya mismo. */
    public void debugAttack(int id) {
        if (fighting() && !inBet() && atk() == 0 && introT < 0) {
            stun = 0;
            startAtk(id);
        }
    }

    public boolean introDone() {
        return introT < 0;
    }

    // ------------------------------------------------------------------ bucle
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
            return;
        }
        ServerLevel lv = (ServerLevel) level();
        if (inst < 0 && tickCount % 20 == 0) {
            inst = (int) Math.floor(getX() / com.jetvalley.magiaclover.world.DungeonBuilder.SLOT);
        }
        for (Iterator<Later> it = later.iterator(); it.hasNext(); ) {
            Later l = it.next();
            if (--l.t <= 0) {
                it.remove();
                l.r.run();
            }
        }
        tickProjs(lv);
        if (dying) {
            tickDeath(lv);
            return;
        }
        if (introT >= 0) {
            tickIntro(lv);
            return;
        }
        if (!flag(F_FIGHT)) {
            // sentado en el trono esperando la apuesta
            setDeltaMovement(Vec3.ZERO);
            if (tickCount % 6 == 0) {
                lv.sendParticles(ParticleTypes.WAX_ON, getX() + (random.nextDouble() - 0.5) * 8, getY() + 8 + random.nextDouble() * 12, getZ() + (random.nextDouble() - 0.5) * 6, 1, 0, 0, 0, 0);
            }
            return;
        }
        if (inBet()) {
            setDeltaMovement(0, getDeltaMovement().y, 0);
            return;
        }
        List<ServerPlayer> ps = players();
        ServerPlayer t = nearest(ps);
        if (t == null) {
            return;
        }
        float hp = getHealth() / getMaxHealth();
        if (!phase2() && hp <= 0.66f) {
            setFlag(F_P2, true);
            if (!CasinoBoss.requestBet(lv, inst, this, 1)) {
                cd = 20;
            }
            return;
        }
        if (!phase3() && hp <= 0.33f) {
            setFlag(F_P3, true);
            if (!CasinoBoss.requestBet(lv, inst, this, 2)) {
                cd = 20;
            }
            return;
        }
        if (stun > 0) {
            stun--;
            entityData.set(POSE, P_STUN);
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (stun % 10 == 0) {
                lv.sendParticles(ParticleTypes.CRIT, getX(), getY() + 17, getZ(), 6, 1.5, 0.4, 1.5, 0.1);
            }
            if (stun == 0) {
                entityData.set(POSE, P_STAND);
                cd = 30;
            }
            return;
        }
        if (pose() != P_STAND) {
            entityData.set(POSE, P_STAND);
        }
        if (atk() != 0) {
            atkT++;
            entityData.set(ATKT, atkT);
            tickAttack(lv, ps, t);
            return;
        }
        face(t.position());
        double dist = Math.hypot(t.getX() - getX(), t.getZ() - getZ());
        walk(t.position(), dist > 12 ? 1.0 : 0.0);
        if (cd > 0) {
            cd--;
            return;
        }
        chooseAttack(t, dist);
    }

    private void walk(Vec3 to, double amount) {
        if (amount <= 0) {
            return;
        }
        double speed = (flag(F_RAGE) ? 0.26 : 0.21) + (phase3() ? 0.03 : 0.0);
        Vec3 d = dirTo(to);
        double dist = Math.hypot(to.x - getX(), to.z - getZ());
        double step = Math.min(speed, Math.max(0, dist - 9));
        double nx = getX() + d.x * step, nz = getZ() + d.z * step;
        // dentro de la sala del trono
        double rx = nx - ax, rz = nz - az;
        double rr = Math.hypot(rx, rz);
        if (rr > 31) {
            nx = ax + rx / rr * 31;
            nz = az + rz / rr * 31;
        }
        Vec3 dm = getDeltaMovement();
        setDeltaMovement(0, dm.y, 0);
        move(MoverType.SELF, new Vec3(nx - getX(), 0, nz - getZ()));
    }

    private void chooseAttack(ServerPlayer t, double dist) {
        List<Integer> pool = new ArrayList<>();
        pool.add(A_CARDS);
        pool.add(A_SLAM);
        pool.add(A_SWEEP);
        if (phase2() || phase3()) {
            pool.add(A_CHIPS);
            pool.add(A_ROUL);
            pool.add(A_SLAM);
        }
        if (phase3()) {
            pool.add(A_DICE);
            pool.add(A_TILES);
            pool.add(A_JACK);
        }
        pool.removeIf(a -> a == last1 || a == last2);
        if (pool.isEmpty()) {
            pool.add(A_CARDS);
        }
        // si está muy lejos prefiere ataques a distancia; si hay alguien pegado, los de contacto
        if (dist > 16) {
            pool.removeIf(a -> a == A_SLAM || a == A_SWEEP);
            if (pool.isEmpty()) {
                pool.add(A_CARDS);
            }
        } else if (dist < 11) {
            pool.add(A_SLAM);
            pool.add(A_SWEEP);
        }
        int id = pool.get(random.nextInt(pool.size()));
        last2 = last1;
        last1 = id;
        startAtk(id);
    }

    // ------------------------------------------------------------------ ataques
    private void tickAttack(ServerLevel lv, List<ServerPlayer> ps, ServerPlayer target) {
        int t = atkT;
        switch (atk()) {
            case A_CARDS -> {
                face(target.position());
                if (t == 1) {
                    snd(position(), ModSounds.CASA_WHOOSH.get(), 8f, 0.6f);
                }
                if (t >= 14 && t <= 74 && t % 4 == 0) {
                    ServerPlayer p = ps.get(random.nextInt(ps.size()));
                    Vec3 at = flat(p.position().add((random.nextDouble() - 0.5) * 3, 0, (random.nextDouble() - 0.5) * 3));
                    gfx(GambitFxPacket.WARN, at, 2.6f, 0, 22, 0);
                    gfx(GambitFxPacket.CARD_DROP, at, 26f, 0, 22 + 34, random.nextInt(4));
                    later(22, () -> {
                        snd(at, ModSounds.CASA_CARD.get(), 2.6f, 0.8f + random.nextFloat() * 0.5f);
                        blast(at, 2.5, dmg(6), 0.5);
                    });
                }
                if (t >= 100) {
                    endAtk(34);
                }
            }
            case A_SLAM -> {
                if (t < 4) {
                    face(target.position());
                }
                if (t == 4) {
                    lockDir = dirTo(target.position());
                    lock = flat(position().add(lockDir.scale(9.5)));
                    gfx(GambitFxPacket.WARN, lock, 6.5f, 0, 28, 0);
                    snd(position(), ModSounds.CASA_WHOOSH.get(), 8f, 0.5f);
                }
                if (t == 32) {
                    sfx(new ShinFxPacket(ShinFxPacket.RING, lock.add(0, 0.1, 0), Vec3.ZERO, 11f, 0f, 14, 2));
                    sfx(new ShinFxPacket(ShinFxPacket.BURST, lock.add(0, 1, 0), Vec3.ZERO, 0.5f, 5f, 10, 4));
                    shake(1.1f, 12);
                    snd(lock, ModSounds.CASA_THUD.get(), 10f, 0.5f);
                    snd(lock, ModSounds.CASA_BOOM.get(), 8f, 0.7f);
                    blast(lock, 6.5, dmg(14), 1.3);
                    lv.sendParticles(ParticleTypes.EXPLOSION, lock.x, lock.y + 0.5, lock.z, 6, 3, 0.3, 3, 0);
                    lv.sendParticles(ParticleTypes.CLOUD, lock.x, lock.y + 0.3, lock.z, 30, 3.5, 0.2, 3.5, 0.12);
                }
                if (t >= 62) {
                    endAtk(30);
                }
            }
            case A_SWEEP -> {
                if (t < 4) {
                    face(target.position());
                }
                if (t == 4) {
                    lockDir = dirTo(target.position());
                    Vec3 o = position().add(lockDir.scale(1.5)).add(0, 0.12, 0);
                    sfx(new ShinFxPacket(ShinFxPacket.AIMLINE, o, lockDir, 14f, 7.5f, 32, 2));
                    snd(position(), ModSounds.CASA_ALARM.get(), 4f, 0.7f);
                }
                if (t == 38) {
                    snd(position(), ModSounds.CASA_WHOOSH.get(), 10f, 0.45f);
                    snd(position(), ModSounds.CASA_THUD.get(), 6f, 0.7f);
                    shake(0.6f, 8);
                    Vec3 perp = new Vec3(-lockDir.z, 0, lockDir.x);
                    for (ServerPlayer p : ps) {
                        Vec3 rel = new Vec3(p.getX() - getX(), 0, p.getZ() - getZ());
                        double fw = rel.dot(lockDir), sd = Math.abs(rel.dot(perp));
                        if (fw >= 0.3 && fw <= 14.5 && sd <= 7.5 && p.getY() - fy < 8) {
                            hurtP(p, dmg(11), false);
                            knock(p, position(), 1.1, 0.5);
                            p.setDeltaMovement(p.getDeltaMovement().add(lockDir.scale(1.0)));
                        }
                    }
                    for (int i = 0; i < 9; i++) {
                        Vec3 q = position().add(lockDir.scale(2 + i * 1.5)).add(perp.scale((i % 2 == 0 ? 1 : -1) * (1 + i * 0.5)));
                        lv.sendParticles(ParticleTypes.SWEEP_ATTACK, q.x, fy + 1.2, q.z, 1, 0, 0, 0, 0);
                    }
                }
                if (t >= 66) {
                    endAtk(30);
                }
            }
            case A_CHIPS -> {
                face(target.position());
                if (t == 1) {
                    snd(position(), ModSounds.CASA_COIN_RAIN.get(), 6f, 0.6f);
                }
                if (t >= 12 && t <= 54 && (t - 12) % 14 == 0) {
                    Vec3 hand = position().add(dirTo(target.position()).scale(6)).add(0, 11, 0);
                    int n = Math.min(7, ps.size() + 2);
                    for (int i = 0; i < n; i++) {
                        ServerPlayer p = ps.get(i % ps.size());
                        Vec3 to = p.position().add(0, 1, 0).add((random.nextDouble() - 0.5) * 3, (random.nextDouble() - 0.5), (random.nextDouble() - 0.5) * 3);
                        shoot(hand, to, 1.15, 0.7f, dmg(8), 2.6f, 70);
                    }
                    snd(hand, ModSounds.CASA_CANNON.get(), 4f, 1.3f);
                }
                if (t >= 86) {
                    endAtk(34);
                }
            }
            case A_ROUL -> {
                face(target.position());
                if (t == 1) {
                    call = random.nextInt(2);
                    gfx(GambitFxPacket.WHEEL, new Vec3(ax, fy + 0.06, az), 0, 70, 96, call);
                    String s = call == 1 ? "§c§l¡ROJO!" : "§8§l¡NEGRO!";
                    for (ServerPlayer p : ps) {
                        p.displayClientMessage(net.minecraft.network.chat.Component.literal("§6La casa canta: " + s + " §6· ponte en los " + (call == 1 ? "§crojos" : "§8negros") + " §6(el verde es de la casa)"), true);
                    }
                    snd(position(), ModSounds.CASA_DRUMROLL.get(), 8f, 0.9f);
                }
                if (t == 70) {
                    snd(new Vec3(ax, fy, az), ModSounds.CASA_BOOM.get(), 12f, 0.8f);
                    snd(new Vec3(ax, fy, az), ModSounds.CASA_STING.get(), 8f, 1f);
                    shake(0.8f, 12);
                    for (ServerPlayer p : ps) {
                        if (onDangerSector(p.getX(), p.getZ(), call) && p.getY() - fy < 3.5) {
                            hurtP(p, dmg(13), true);
                            knock(p, new Vec3(p.getX(), p.getY() - 1, p.getZ()), 0, 0.9);
                            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
                        }
                    }
                }
                if (t >= 104) {
                    endAtk(40);
                }
            }
            case A_DICE -> {
                face(target.position());
                if (t >= 8 && t <= 8 + 6 * 7 && (t - 8) % 7 == 0) {
                    ServerPlayer p = ps.get(random.nextInt(ps.size()));
                    Vec3 at = flat(p.position().add((random.nextDouble() - 0.5) * 4, 0, (random.nextDouble() - 0.5) * 4));
                    int face = 1 + random.nextInt(6);
                    gfx(GambitFxPacket.WARN, at, 6f, 0, 22, 1);
                    gfx(GambitFxPacket.DROP_DIE, at, 3.4f, 26f, 34, face);
                    later(20, () -> {
                        blast(at, 5.4, dmg(15), 1.2);
                        snd(at, ModSounds.CASA_THUD.get(), 6f, 0.8f);
                        shake(0.4f, 6);
                    });
                }
                if (t >= 80) {
                    endAtk(36);
                }
            }
            case A_TILES -> {
                if (t == 1 || t == 67) {
                    tileCol = t == 1 ? random.nextInt(2) : 1 - tileCol;
                    final int col = tileCol;
                    Vec3 c = new Vec3(ax, fy + 0.06, az);
                    gfx(GambitFxPacket.TILES, c, 34f, 0, 62, col);
                    snd(c, ModSounds.CASA_ALARM.get(), 6f, 0.9f);
                    later(44, () -> {
                        snd(c, ModSounds.CASA_BOOM.get(), 10f, 0.9f);
                        snd(c, ModSounds.CASA_THUD.get(), 8f, 1f);
                        for (ServerPlayer p : players()) {
                            if (tileOf(p.getX(), p.getZ()) == col && p.onGround() && Math.hypot(p.getX() - ax, p.getZ() - az) < 36) {
                                hurtP(p, dmg(12), true);
                                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3));
                                p.setDeltaMovement(p.getDeltaMovement().add(0, 0.6, 0));
                                p.hurtMarked = true;
                            }
                        }
                    });
                }
                if (t >= 134) {
                    endAtk(40);
                }
            }
            case A_JACK -> {
                face(target.position());
                if (t == 1) {
                    snd(position(), ModSounds.CASA_SLOT_SPIN.get(), 8f, 0.7f);
                }
                if (t >= 14 && t <= 14 + 12 * 5 && (t - 14) % 12 == 0) {
                    ServerPlayer p = ps.get(random.nextInt(ps.size()));
                    Vec3 at = flat(p.position());
                    gfx(GambitFxPacket.PILLAR, at, 3.2f, 0, 36, 0);
                    snd(at, ModSounds.CASA_ALARM.get(), 2.6f, 1.4f);
                    later(22, () -> {
                        snd(at, ModSounds.CASA_BOOM.get(), 5f, 1.3f);
                        blast(at, 3.4, dmg(12), 0.6);
                    });
                }
                if (t >= 100) {
                    endAtk(34);
                }
            }
            default -> endAtk(20);
        }
    }

    // ------------------------------------------------------------------ geometría de la ruleta y del tablero
    /** Casilla de la ruleta bajo (x, z): 0 = cero (verde), 1..36; -1 si está fuera del anillo de casillas. */
    public int sectorOf(double x, double z) {
        double dx = Math.floor(x) - Math.floor(ax), dz = Math.floor(z) - Math.floor(az);
        double rr = Math.hypot(dx, dz);
        if (rr < 7.0 || rr >= 33.5) {
            return -1;
        }
        return (int) Math.floor((Math.atan2(dz, dx) + Math.PI) / (Math.PI * 2) * 37) % 37;
    }

    /** Verdadero si la casilla bajo el jugador hace daño: el cero siempre, y el color contrario al cantado. */
    public boolean onDangerSector(double x, double z, int calledRed) {
        int k = sectorOf(x, z);
        if (k < 0) {
            return false;
        }
        if (k == 0) {
            return true;
        }
        boolean red = k % 2 == 1;
        return calledRed == 1 ? !red : red;
    }

    /** Color (0/1) de la casilla del tablero bajo (x, z), mismo patrón que dibuja el efecto TILES. */
    private int tileOf(double x, double z) {
        int dx = Mth.floor(x) - Mth.floor(ax), dz = Mth.floor(z) - Mth.floor(az);
        return (Math.floorDiv(dx + 3, 6) + Math.floorDiv(dz + 3, 6)) & 1;
    }

    // ------------------------------------------------------------------ proyectiles (fichas)
    private void shoot(Vec3 from, Vec3 to, double speed, float rad, float dmg, float blast, int life) {
        Vec3 d = to.subtract(from).normalize().scale(speed);
        Proj p = new Proj();
        p.pos = from;
        p.vel = d;
        p.life = life;
        p.dmg = dmg;
        p.blast = blast;
        projs.add(p);
        sfx(new ShinFxPacket(ShinFxPacket.ORB, from, d, rad, rad, life, 4));
    }

    private void tickProjs(ServerLevel lv) {
        for (Iterator<Proj> it = projs.iterator(); it.hasNext(); ) {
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
                for (ServerPlayer pl : lv.getEntitiesOfClass(ServerPlayer.class, new AABB(p.pos, p.pos).inflate(2.5), x -> x.isAlive() && !x.isSpectator())) {
                    if (pl.getBoundingBox().inflate(0.7).contains(p.pos)) {
                        det = true;
                        break;
                    }
                }
            }
            if (p.age % 2 == 0) {
                lv.sendParticles(ParticleTypes.WAX_ON, p.pos.x, p.pos.y, p.pos.z, 1, 0.1, 0.1, 0.1, 0.01);
            }
            if (det) {
                sfx(new ShinFxPacket(ShinFxPacket.BURST, p.pos, Vec3.ZERO, 0.4f, p.blast, 10, 4));
                lv.playSound(null, p.pos.x, p.pos.y, p.pos.z, ModSounds.CASA_COIN.get(), SoundSource.HOSTILE, 2.2f, 0.9f);
                lv.sendParticles(ParticleTypes.FIREWORK, p.pos.x, p.pos.y, p.pos.z, 18, p.blast * 0.3, p.blast * 0.3, p.blast * 0.3, 0.08);
                for (ServerPlayer pl : lv.getEntitiesOfClass(ServerPlayer.class, new AABB(p.pos, p.pos).inflate(p.blast + 1), x -> x.isAlive() && !x.isSpectator())) {
                    double d = pl.position().add(0, 0.9, 0).distanceTo(p.pos);
                    if (d <= p.blast + 0.6) {
                        hurtP(pl, p.dmg * (float) (1.0 - 0.4 * Math.min(1.0, d / (p.blast + 0.6))), true);
                        knock(pl, p.pos, 0.55, 0.3);
                    }
                }
                it.remove();
            }
        }
    }

    // ------------------------------------------------------------------ escena de apertura
    private void tickIntro(ServerLevel lv) {
        int t = introT++;
        setDeltaMovement(Vec3.ZERO);
        if (t == 0) {
            snd(position(), introLaugh ? SoundEvents.WITCH_CELEBRATE : SoundEvents.RAVAGER_ROAR, 14f, introLaugh ? 0.4f : 0.5f);
            shake(introLaugh ? 0.5f : 0.9f, 40);
            CasinoBoss.speak(lv, position(), introLaugh
                    ? "¡JA, JA, JA, JA! ¿Lo veis? La casa siempre gana... Vuestras almas ya son mías."
                    : "¿¡QUÉ!? ¡Imposible! ¡NADIE... NADIE le gana a la casa!");
        }
        if (t == 20 && introLaugh) {
            snd(position(), SoundEvents.WITCH_CELEBRATE, 14f, 0.35f);
        }
        if (t < 46) {
            if (t % 5 == 0) {
                lv.sendParticles(introLaugh ? ParticleTypes.WAX_ON : ParticleTypes.FLAME, getX(), getY() + 9, getZ(), 12, 3, 5, 3, 0.1);
            }
            return;
        }
        if (t < 106) {
            float u = (t - 46) / 60f;
            float e = u * u * (3 - 2 * u);
            entityData.set(POSE, P_RISE);
            entityData.set(SEAT, (int) (100 * (1 - e)));
            setPos(Mth.lerp(e, seatPos.x, standPos.x), Mth.lerp(e, seatPos.y, standPos.y), Mth.lerp(e, seatPos.z, standPos.z));
            if (t == 46) {
                snd(position(), ModSounds.CASA_THUD.get(), 12f, 0.4f);
                CasinoBoss.speak(lv, position(), "Muy bien... que empiece la partida.");
            }
            if (t % 8 == 0) {
                shake(0.35f, 8);
                snd(position(), ModSounds.CASA_RATTLE.get(), 8f, 0.5f);
            }
            return;
        }
        if (t < 130) {
            float u = (t - 106) / 24f;
            double x = Mth.lerp(u, standPos.x, landPos.x), z = Mth.lerp(u, standPos.z, landPos.z);
            double y = Mth.lerp(u, standPos.y, landPos.y) + 9 * Math.sin(u * Math.PI);
            setPos(x, y, z);
            entityData.set(POSE, P_STAND);
            entityData.set(SEAT, 0);
            if (t == 106) {
                snd(position(), ModSounds.CASA_WHOOSH.get(), 14f, 0.4f);
            }
            return;
        }
        // aterriza: onda expansiva e inicio del combate
        setPos(landPos.x, landPos.y, landPos.z);
        noPhysics = false;
        setNoGravity(false);
        fallDistance = 0;
        introT = -1;
        entityData.set(POSE, P_STAND);
        entityData.set(SEAT, 0);
        setFlag(F_FIGHT, true);
        cd = 50;
        Vec3 c = flat(landPos);
        sfx(new ShinFxPacket(ShinFxPacket.RING, c.add(0, 0.1, 0), Vec3.ZERO, 16f, 0f, 16, 2));
        sfx(new ShinFxPacket(ShinFxPacket.FLASH, Vec3.ZERO, Vec3.ZERO, 0, 0, 10, 5));
        shake(1.4f, 24);
        snd(c, ModSounds.CASA_BOOM.get(), 14f, 0.5f);
        snd(c, ModSounds.CASA_THUD.get(), 12f, 0.4f);
        blast(c, 9, dmg(8), 1.4);
        lv.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 0.5, c.z, 80, 8, 0.4, 8, 0.2);
        CasinoBoss.fightStarted(lv, inst, this);
    }

    // ------------------------------------------------------------------ muerte
    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (src.is(DamageTypes.GENERIC_KILL) || src.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return super.hurt(src, amount);
        }
        if (level().isClientSide || dying || !flag(F_FIGHT) || introT >= 0 || inBet()) {
            return false;
        }
        float amt = stun > 0 ? amount * 1.35f : amount;
        if (level() instanceof ServerLevel lv) {
            lv.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 6 + random.nextDouble() * 8, getZ(), 4, 2.2, 1.2, 2.2, 0.05);
        }
        return super.hurt(src, amt);
    }

    @Override
    public void die(DamageSource src) {
        if (level().isClientSide) {
            super.die(src);
            return;
        }
        if (!dying) {
            dying = true;
            deathT = 0;
            setInvulnerable(true);
            entityData.set(ATK, 0);
            entityData.set(POSE, P_DEAD);
            setFlag(F_BET, false);
            projs.clear();
            later.clear();
            setTarget(null);
        }
        setHealth(1.0f);
    }

    private void tickDeath(ServerLevel lv) {
        deathT++;
        setDeltaMovement(0, getDeltaMovement().y, 0);
        entityData.set(ATKT, deathT);
        if (deathT == 2) {
            CasinoBoss.speak(lv, position(), "No... no puede ser... la casa... jamás pierde...");
            CasinoBoss.titleAll(lv, position(), "§6✔ MAMMÓN HA CAÍDO", "§7La casa pierde, por esta noche");
            snd(position(), SoundEvents.RAVAGER_DEATH, 14f, 0.4f);
        }
        if (deathT % 4 == 0 && deathT < 100) {
            lv.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 12, getZ(), 16, 3.5, 7, 3.5, 0.1);
            lv.sendParticles(ParticleTypes.FIREWORK, getX(), getY() + 8, getZ(), 6, 3, 5, 3, 0.15);
            snd(position().add(0, 6, 0), ModSounds.CASA_COIN.get(), 6f, 0.6f + random.nextFloat() * 0.6f);
        }
        if (deathT % 20 == 0 && deathT < 100) {
            shake(0.9f, 14);
            snd(position().add(0, 6, 0), ModSounds.CASA_BOOM.get(), 10f, 0.6f);
            gfx(GambitFxPacket.CARD_DROP, flat(position().add((random.nextDouble() - 0.5) * 10, 0, (random.nextDouble() - 0.5) * 10)), 22f, 0, 56, random.nextInt(4));
        }
        if (deathT == 108) {
            sfx(new ShinFxPacket(ShinFxPacket.BURST, position().add(0, 10, 0), Vec3.ZERO, 3f, 40f, 24, 4));
            sfx(new ShinFxPacket(ShinFxPacket.FLASH, Vec3.ZERO, Vec3.ZERO, 0, 0, 24, 5));
            sfx(new ShinFxPacket(ShinFxPacket.RING, flat(position()).add(0, 0.1, 0), Vec3.ZERO, 26f, 0f, 20, 4));
            shake(1.6f, 28);
            snd(position().add(0, 8, 0), SoundEvents.GENERIC_EXPLODE, 16f, 0.5f);
            snd(position().add(0, 8, 0), ModSounds.CASA_JACKPOT.get(), 14f, 0.8f);
            lv.sendParticles(ParticleTypes.FIREWORK, getX(), getY() + 10, getZ(), 300, 9, 9, 9, 0.5);
            lv.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 10, getZ(), 120, 8, 8, 8, 0.3);
        }
        if (deathT >= 114) {
            ExperienceOrb.award(lv, position(), 900);
            CasinoBoss.bossDone(lv, inst);
            discard();
        }
    }

    // ------------------------------------------------------------------ varios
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
        return true;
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

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(5.5, 2.5, 5.5);
    }

    private void clientTick() {
        if (flag(F_SHOW) && random.nextInt(3) == 0) {
            level().addParticle(ParticleTypes.WAX_ON, getRandomX(1.1), getY() + 3 + random.nextDouble() * 17, getRandomZ(1.1), 0, 0.02, 0);
        }
        if (pose() == P_STUN && random.nextInt(2) == 0) {
            level().addParticle(ParticleTypes.CRIT, getRandomX(0.4), getY() + 17.5, getRandomZ(0.4), 0, 0.05, 0);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }
}
