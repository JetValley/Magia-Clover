package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.network.SpellAnimPacket;
import com.jetvalley.magiaclover.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Escoba voladora: asiento de piloto y de pasajero, como un bote pero en el aire. */
public class BroomEntity extends Entity {
    public static final int POSE_SIT = 0;
    public static final int POSE_SIDE = 1;
    public static final int POSE_STAND = 2;

    public static final int UPG_SPEED = 1;
    public static final int UPG_STAMINA = 2;
    public static final int UPG_TAKEOFF = 4;
    public static final int UPG_LANDING = 8;
    public static final int UPG_PASSENGER = 16;

    private static final EntityDataAccessor<Integer> POSE = SynchedEntityData.defineId(BroomEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> STAMINA = SynchedEntityData.defineId(BroomEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(BroomEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> UPG = SynchedEntityData.defineId(BroomEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STYLE = SynchedEntityData.defineId(BroomEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRAIL = SynchedEntityData.defineId(BroomEntity.class, EntityDataSerializers.INT);

    public static boolean DEBUG_FREEZE_YAW;
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYRot, lerpXRot;
    private final int[] seatAge = {99, 99};
    private final Vec3[] seatFrom = new Vec3[2];
    private Vec3 lastPos = Vec3.ZERO;
    private float flightAcc;
    public float speedVis;
    public float speedVisO;

    public BroomEntity(EntityType<? extends BroomEntity> type, Level level) {
        super(type, level);
        this.noPhysics = false;
    }

    public static BroomEntity summon(ServerPlayer player) {
        PlayerMagic magic = MagicCapability.of(player);
        BroomEntity broom = new BroomEntity(ModEntities.BROOM.get(), player.level());
        broom.moveTo(player.getX(), player.getY() + 0.9, player.getZ(), player.getYRot(), 0f);
        broom.entityData.set(KIND, magic.book);
        broom.entityData.set(UPG, magic.broomUpg);
        broom.entityData.set(STAMINA, broom.maxStamina());
        broom.entityData.set(POSE, magic.broomPose);
        broom.entityData.set(STYLE, magic.broomStyle);
        broom.entityData.set(TRAIL, magic.broomTrail);
        player.level().addFreshEntity(broom);
        player.startRiding(broom, true);
        return broom;
    }

    public float maxStamina() {
        return 100f * (hasUpgrade(UPG_STAMINA) ? 1.5f : 1f);
    }

    public boolean hasUpgrade(int bit) {
        return (entityData.get(UPG) & bit) != 0;
    }

    public boolean isCrow() {
        return entityData.get(KIND) == BookType.CUERVOS.id;
    }

    /** Ticks desde que este pasajero subió (para animaciones de subida y transformación). */
    public int mountAge(Entity passenger) {
        int idx = getPassengers().indexOf(passenger);
        return idx < 0 || idx > 1 ? 99 : seatAge[idx];
    }

    /** Cosméticos (solo de tienda): modelo completo de la escoba y estela de partículas. 0 = la del grimorio. */
    public int getStyle() {
        return entityData.get(STYLE);
    }

    public void setStyle(int v) {
        entityData.set(STYLE, v);
    }

    public int getTrail() {
        return entityData.get(TRAIL);
    }

    public void setTrail(int v) {
        entityData.set(TRAIL, v);
    }

    public int getPoseMode() {
        return entityData.get(POSE);
    }

    public void setPoseMode(int mode) {
        entityData.set(POSE, mode);
    }

    public float getStamina() {
        return entityData.get(STAMINA);
    }

    public BookType getBookType() {
        return BookType.byId(entityData.get(KIND));
    }

    public Player pilot() {
        return getFirstPassenger() instanceof Player p ? p : null;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(POSE, 0);
        entityData.define(STAMINA, 100f);
        entityData.define(KIND, 0);
        entityData.define(UPG, 0);
        entityData.define(STYLE, 0);
        entityData.define(TRAIL, 0);
    }

    /** Solo para pruebas: /summon magiaclover:escoba ~ ~ ~ {Display:1b,Style:2,Trail:4,Kind:1} deja una escoba de exhibición sin piloto. */
    private boolean display;

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        display = tag.getBoolean("Display");
        if (tag.contains("Style")) {
            entityData.set(STYLE, tag.getInt("Style"));
        }
        if (tag.contains("Trail")) {
            entityData.set(TRAIL, tag.getInt("Trail"));
        }
        if (tag.contains("Kind")) {
            entityData.set(KIND, tag.getInt("Kind"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean isInvulnerable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldRiderSit() {
        return getPoseMode() != POSE_STAND && !isCrow();
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < (hasUpgrade(UPG_PASSENGER) ? 2 : 1);
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return pilot();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive() || player.isPassenger()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide) {
            if (!hasUpgrade(UPG_PASSENGER)) {
                player.displayClientMessage(Component.literal("Esta escoba solo tiene lugar para su dueño."), true);
                return InteractionResult.CONSUME;
            }
            if (player.startRiding(this)) {
                SpellAnimPacket.send((ServerPlayer) player, "subir_escoba");
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        int idx = getPassengers().indexOf(passenger);
        if (idx >= 0 && idx < 2) {
            seatAge[idx] = 0;
            seatFrom[idx] = passenger.position();
        }
        if (!level().isClientSide && idx == 0) {
            level().playSound(null, getX(), getY(), getZ(), net.minecraft.sounds.SoundEvents.ENCHANTMENT_TABLE_USE,
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.4f);
            setDeltaMovement(0, 0.12, 0);
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide && passenger instanceof ServerPlayer sp) {
            boolean soft = hasUpgrade(UPG_LANDING);
            Vec3 f = Vec3.directionFromRotation(0, getYRot()).scale(soft ? 0.12 : 0.28);
            sp.setDeltaMovement(f.x, soft ? 0.22 : 0.36, f.z);
            sp.hurtMarked = true;
            sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, soft ? 240 : 100, 0, false, false, false));
            SpellAnimPacket.send(sp, "bajar_escoba");
            ((net.minecraft.server.level.ServerLevel) level()).sendParticles(ParticleTypes.CLOUD, sp.getX(), sp.getY() + 0.3, sp.getZ(),
                    10, 0.3, 0.1, 0.3, 0.04);
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYRot = yRot;
        lerpXRot = xRot;
        lerpSteps = 10;
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (!hasPassenger(passenger)) {
            return;
        }
        int idx = getPassengers().indexOf(passenger);
        if (idx < 0 || idx > 1) {
            return;
        }
        double yaw = Math.toRadians(getYRot());
        double fx = -Math.sin(yaw);
        double fz = Math.cos(yaw);
        int pose = getPoseMode();
        double along = idx == 0 ? 0.12 : -0.78;
        double y = pose == POSE_STAND ? 0.26 : -0.34;
        if (isCrow()) {
            along = idx == 0 ? 0.0 : -1.05;
            y = idx == 0 ? -1.15 : -1.55;
        }
        double sx = getX() + fx * along;
        double sy = getY() + y;
        double sz = getZ() + fz * along;
        int age = seatAge[idx];
        if (age < 10 && seatFrom[idx] != null) {
            float t = age / 10f;
            float e = t * t * (3 - 2 * t);
            Vec3 from = seatFrom[idx];
            double hop = Math.sin(Math.PI * t) * 0.9;
            sx = Mth.lerp(e, from.x, sx);
            sy = Mth.lerp(e, from.y, sy) + hop;
            sz = Mth.lerp(e, from.z, sz);
        }
        move.accept(passenger, sx, sy, sz);
    }

    /** Progreso 0..1 de la animación de subir (para la pose del jugador). */
    public float mountProgress(Entity passenger) {
        int idx = getPassengers().indexOf(passenger);
        return idx < 0 || idx > 1 ? 1f : Math.min(1f, seatAge[idx] / 10f);
    }

    @Override
    public void tick() {
        super.tick();
        speedVisO = speedVis;
        for (int i = 0; i < 2; i++) {
            if (seatAge[i] < 99) {
                seatAge[i]++;
            }
        }
        tickLerp();
        Player pilot = pilot();
        if (isControlledByLocalInstance() && level().isClientSide && pilot != null) {
            com.jetvalley.magiaclover.client.BroomClient.control(this, pilot);
        } else {
            setDeltaMovement(Vec3.ZERO);
        }
        Vec3 now = position();
        double dx = now.x - lastPos.x;
        double dz = now.z - lastPos.z;
        double dy = now.y - lastPos.y;
        double speed = Math.sqrt(dx * dx + dy * dy + dz * dz);
        lastPos = now;
        speedVis = Mth.lerp(0.3f, speedVis, (float) speed);
        if (level().isClientSide) {
            clientFx(speed);
        } else {
            serverTick(pilot, speed, Math.sqrt(dx * dx + dz * dz), dy);
        }
    }

    private void tickLerp() {
        if (isControlledByLocalInstance()) {
            lerpSteps = 0;
            syncPacketPositionCodec(getX(), getY(), getZ());
        }
        if (lerpSteps > 0) {
            double x = getX() + (lerpX - getX()) / lerpSteps;
            double y = getY() + (lerpY - getY()) / lerpSteps;
            double z = getZ() + (lerpZ - getZ()) / lerpSteps;
            double yr = Mth.wrapDegrees(lerpYRot - getYRot());
            setYRot(getYRot() + (float) yr / lerpSteps);
            setXRot(getXRot() + (float) (lerpXRot - getXRot()) / lerpSteps);
            lerpSteps--;
            setPos(x, y, z);
            setRot(getYRot(), getXRot());
        }
    }

    private void serverTick(Player pilot, double speed, double horiz, double dy) {
        if (display) {
            return;
        }
        if (tickCount > 4 && pilot == null) {
            ejectPassengers();
            discard();
            return;
        }
        if (pilot == null) {
            return;
        }
        float stam = getStamina();
        float drain;
        if (speed > 0.7) {
            drain = 0.9f;
        } else if (speed > 0.12) {
            drain = 0.045f;
        } else {
            drain = -0.22f;
        }
        if (dy > 0.1) {
            drain += 0.18f;
        }
        stam = Mth.clamp(stam - drain, 0f, maxStamina());
        entityData.set(STAMINA, stam);
        if (stam <= 0f && tickCount > 20) {
            pilot.displayClientMessage(Component.literal("Tu escoba se quedó sin fuerzas.").withStyle(ChatFormatting.RED), true);
            ejectPassengers();
            discard();
            return;
        }
        if (stam < 20f && tickCount % 40 == 0) {
            pilot.displayClientMessage(Component.literal("La escoba se cansa... aterriza pronto.").withStyle(ChatFormatting.GOLD), true);
        }
        if (pilot instanceof ServerPlayer sp) {
            PlayerMagic magic = MagicCapability.of(sp);
            flightAcc += (float) horiz;
            if (flightAcc >= 20f) {
                magic.flightDist += flightAcc;
                flightAcc = 0f;
                if (magic.flightDist >= MagicManager.FLIGHT_DIST_PER_POINT) {
                    magic.flightDist -= MagicManager.FLIGHT_DIST_PER_POINT;
                    magic.flightPoints++;
                    sp.displayClientMessage(Component.literal("☘ +1 punto de vuelo (tecla N para mejorar tu escoba)")
                            .withStyle(ChatFormatting.AQUA), true);
                    MagicManager.sync(sp);
                }
            }
        }
    }

    // ---- vuelos personalizados por libro
    /** Rey Maldito: color del humo maldito. */
    private static final DustParticleOptions CURSE_RED = new DustParticleOptions(new Vector3f(0.78f, 0.04f, 0.08f), 1.1f);
    private static final DustParticleOptions CURSE_DARK = new DustParticleOptions(new Vector3f(0.12f, 0.02f, 0.05f), 1.3f);
    /** Baraja del Bufón: confeti. */
    private static final DustParticleOptions[] CONFETTI = {
            new DustParticleOptions(new Vector3f(0.92f, 0.10f, 0.22f), 0.9f),
            new DustParticleOptions(new Vector3f(1.00f, 0.80f, 0.20f), 0.9f),
            new DustParticleOptions(new Vector3f(1.00f, 0.95f, 0.85f), 0.9f),
            new DustParticleOptions(new Vector3f(0.10f, 0.10f, 0.12f), 0.9f),
            new DustParticleOptions(new Vector3f(0.15f, 0.75f, 0.75f), 0.9f)
    };
    /** Baraja: pesos de la tirada de impulso (igual de rara la cara 6 que el Jackpot) y multiplicador de velocidad de cada cara. */
    private static final float[] ROLL_W = {14f, 18f, 24f, 24f, 17.5f, 2.5f};
    private static final float[] ROLL_MULT = {1.45f, 1.6f, 1.8f, 2.0f, 2.3f, 3.0f};
    private static final String DICE_FACES = "\u2680\u2681\u2682\u2683\u2684\u2685";
    /** Solo en el cliente del piloto: el impulso estaba activo el tick anterior, y el multiplicador de la tirada vigente. */
    private boolean boostLatch;
    private float rollMult = 1.7f;

    private void clientFx(double speed) {
        BookType type = getBookType();
        if (type == BookType.CUERVOS && seatAge[0] == 2) {
            for (int i = 0; i < 40; i++) {
                double a = i * 0.6;
                level().addParticle(i % 3 == 0 ? ParticleTypes.SQUID_INK : ParticleTypes.LARGE_SMOKE,
                        getX() + Math.cos(a) * 0.5, getY() - 1.0 + (i % 8) * 0.25, getZ() + Math.sin(a) * 0.5,
                        Math.cos(a) * 0.15, 0.05, Math.sin(a) * 0.15);
            }
        }
        if (speed < 0.08 || pilot() == null) {
            return;
        }
        double yaw = Math.toRadians(getYRot());
        double bx = getX() + Math.sin(yaw) * 1.05;
        double bz = getZ() - Math.cos(yaw) * 1.05;
        double by = getY() + 0.2;
        var r = level().random;
        if (getTrail() > 0) {
            com.jetvalley.magiaclover.client.BroomTrails.spawn(this, getTrail(), bx, by, bz, yaw, speed);
            return;
        }
        if (getStyle() > 0 && type != BookType.CUERVOS) {
            com.jetvalley.magiaclover.client.BroomTrails.styleFx(this, getStyle(), bx, by, bz, yaw, speed);
            return;
        }
        if (type == BookType.PLANTAS) {
            if (r.nextInt(2) == 0) {
                level().addParticle(ParticleTypes.CHERRY_LEAVES, bx + r.nextGaussian() * 0.08, by + r.nextGaussian() * 0.06, bz + r.nextGaussian() * 0.08,
                        r.nextGaussian() * 0.01, -0.01, r.nextGaussian() * 0.01);
            }
            if (r.nextInt(5) == 0) {
                level().addParticle(ParticleTypes.HAPPY_VILLAGER, bx, by, bz, 0, 0, 0);
            }
        } else if (type == BookType.GODSPEED) {
            if (speed > 0.8) {
                for (int i = 0; i < 3; i++) {
                    level().addParticle(ParticleTypes.ELECTRIC_SPARK, bx + r.nextGaussian() * 0.4, by + r.nextGaussian() * 0.3, bz + r.nextGaussian() * 0.4,
                            -Math.sin(yaw) * 0.3, 0, Math.cos(yaw) * 0.3);
                }
            }
            if (r.nextInt(2) == 0) {
                level().addParticle(ParticleTypes.ELECTRIC_SPARK, bx + r.nextGaussian() * 0.15, by + r.nextGaussian() * 0.1, bz + r.nextGaussian() * 0.15, 0, 0, 0);
            }
        } else if (type == BookType.CUERVOS) {
            double tx = getX() + Math.sin(yaw) * 0.9;
            double tz = getZ() - Math.cos(yaw) * 0.9;
            double ty = getY() - 0.3;
            for (int i = 0; i < 2; i++) {
                level().addParticle(ParticleTypes.SQUID_INK, tx + r.nextGaussian() * 0.25, ty + r.nextGaussian() * 0.3, tz + r.nextGaussian() * 0.25,
                        0, 0.0, 0);
            }
            if (r.nextInt(2) == 0) {
                level().addParticle(ParticleTypes.WITCH, tx + r.nextGaussian() * 0.3, ty + r.nextGaussian() * 0.3, tz + r.nextGaussian() * 0.3, 0, 0.02, 0);
            }
            if (r.nextInt(3) == 0) {
                level().addParticle(ParticleTypes.DRAGON_BREATH, tx + r.nextGaussian() * 0.2, ty, tz + r.nextGaussian() * 0.2, 0, 0.0, 0);
            }
            if (getPassengers().size() > 1) {
                double px = getX() + Math.sin(yaw) * 1.3;
                double pz = getZ() - Math.cos(yaw) * 1.3;
                level().addParticle(ParticleTypes.SQUID_INK, px + r.nextGaussian() * 0.35, getY() - 1.0 + r.nextGaussian() * 0.5, pz + r.nextGaussian() * 0.35, 0, 0, 0);
                level().addParticle(ParticleTypes.WITCH, px + r.nextGaussian() * 0.35, getY() - 1.0 + r.nextGaussian() * 0.5, pz + r.nextGaussian() * 0.35, 0, 0, 0);
            }
        } else if (type == BookType.REY_MALDITO) {
            // humo maldito rojo y negro que se arrastra detrás; el tajo (a gran velocidad) deja una estela de brasas y almas
            double bkx = -Math.sin(yaw);
            double bkz = Math.cos(yaw);
            if (r.nextInt(2) == 0) {
                level().addParticle(CURSE_RED, bx + r.nextGaussian() * 0.12, by + r.nextGaussian() * 0.08, bz + r.nextGaussian() * 0.12,
                        -bkx * 0.02, 0.01, -bkz * 0.02);
            }
            if (r.nextInt(3) == 0) {
                level().addParticle(CURSE_DARK, bx + r.nextGaussian() * 0.15, by + r.nextGaussian() * 0.1, bz + r.nextGaussian() * 0.15, 0, 0.015, 0);
            }
            if (r.nextInt(8) == 0) {
                level().addParticle(ParticleTypes.SCULK_SOUL, bx, by + 0.05, bz, r.nextGaussian() * 0.01, 0.03, r.nextGaussian() * 0.01);
            }
            if (speed > 0.72) {
                level().addParticle(ParticleTypes.SMOKE, bx + r.nextGaussian() * 0.25, by + r.nextGaussian() * 0.2, bz + r.nextGaussian() * 0.25,
                        -bkx * 0.06, 0.0, -bkz * 0.06);
                level().addParticle(CURSE_RED, bx + r.nextGaussian() * 0.3, by + r.nextGaussian() * 0.2, bz + r.nextGaussian() * 0.3,
                        -bkx * 0.05, 0.0, -bkz * 0.05);
                if (r.nextInt(2) == 0) {
                    level().addParticle(ParticleTypes.CRIMSON_SPORE, bx + r.nextGaussian() * 0.5, by + r.nextGaussian() * 0.35, bz + r.nextGaussian() * 0.5, 0, 0.02, 0);
                }
            }
        } else if (type == BookType.AGUA || type == BookType.MAREA) {
            // espuma y salpicaduras; con impulso, una estela de olas
            if (r.nextInt(2) == 0) {
                level().addParticle(ParticleTypes.SPLASH, bx + r.nextGaussian() * 0.25, by - 0.05, bz + r.nextGaussian() * 0.25, 0, 0.05, 0);
            }
            if (r.nextInt(3) == 0) {
                level().addParticle(ParticleTypes.BUBBLE, bx + r.nextGaussian() * 0.3, by, bz + r.nextGaussian() * 0.3, 0, 0.03, 0);
            }
            if (r.nextInt(4) == 0) {
                level().addParticle(ParticleTypes.FALLING_WATER, bx + r.nextGaussian() * 0.2, by + 0.1, bz + r.nextGaussian() * 0.2, 0, 0, 0);
            }
            if (speed > 0.7) {
                for (int i = 0; i < 3; i++) {
                    level().addParticle(ParticleTypes.SPLASH, bx + r.nextGaussian() * 0.4, by - 0.1, bz + r.nextGaussian() * 0.4,
                            -Math.sin(yaw) * -0.05, 0.08, Math.cos(yaw) * -0.05);
                }
            }
        } else if (type == BookType.BARAJA) {
            // confeti, notas de cascabel y chispas doradas; con impulso la estela se llena de fuegos artificiales
            if (r.nextInt(2) == 0) {
                level().addParticle(CONFETTI[r.nextInt(CONFETTI.length)], bx + r.nextGaussian() * 0.18, by + r.nextGaussian() * 0.12, bz + r.nextGaussian() * 0.18,
                        r.nextGaussian() * 0.012, -0.018, r.nextGaussian() * 0.012);
            }
            if (r.nextInt(7) == 0) {
                level().addParticle(ParticleTypes.NOTE, bx, by + 0.4, bz, r.nextInt(24) / 24.0, 0, 0);
            }
            if (r.nextInt(5) == 0) {
                level().addParticle(ParticleTypes.WAX_ON, bx + r.nextGaussian() * 0.2, by + r.nextGaussian() * 0.15, bz + r.nextGaussian() * 0.2, 0, 0, 0);
            }
            if (speed > 0.7) {
                for (int i = 0; i < 3; i++) {
                    level().addParticle(CONFETTI[r.nextInt(CONFETTI.length)], bx + r.nextGaussian() * 0.45, by + r.nextGaussian() * 0.35, bz + r.nextGaussian() * 0.45,
                            r.nextGaussian() * 0.03, 0.01, r.nextGaussian() * 0.03);
                }
                if (r.nextInt(3) == 0) {
                    level().addParticle(ParticleTypes.FIREWORK, bx + r.nextGaussian() * 0.3, by + r.nextGaussian() * 0.2, bz + r.nextGaussian() * 0.3,
                            -Math.sin(yaw) * 0.05, 0.02, Math.cos(yaw) * 0.05);
                }
            }
        } else {
            level().addParticle(ParticleTypes.ENCHANT, bx, by, bz, 0, 0.02, 0);
        }
    }

    /** Física del vuelo (la ejecuta el cliente del piloto). Cada libro con vuelo propio ajusta peso, inercia e impulso. */
    public void drive(LivingEntity pilot, float fwd, float side, boolean jump, boolean boost) {
        float stam = getStamina();
        BookType bk = getBookType();
        boolean gs = bk == BookType.GODSPEED;
        boolean king = bk == BookType.REY_MALDITO;
        boolean joker = bk == BookType.BARAJA;
        boolean surf = bk == BookType.AGUA || bk == BookType.MAREA;
        double max = 0.50 * (hasUpgrade(UPG_SPEED) ? 1.25 : 1.0) * (gs ? 1.15 : king ? 1.08 : surf ? 1.1 : 1.0);
        boolean lunge = false;
        if (boost && stam > 8f) {
            if (!boostLatch) {
                boostLatch = true;
                if (king) {
                    lunge = true;
                    level().playLocalSound(getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.3f, 0.55f, false);
                    level().playLocalSound(getX(), getY(), getZ(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.35f, 1.7f, false);
                    for (int i = 0; i < 18; i++) {
                        double a = i * Mth.TWO_PI / 18.0;
                        level().addParticle(CURSE_RED, getX() + Math.cos(a) * 0.5, getY() + 0.2, getZ() + Math.sin(a) * 0.5,
                                Math.cos(a) * 0.18, 0.02, Math.sin(a) * 0.18);
                    }
                } else if (joker) {
                    rollImpulse(pilot);
                }
            }
            max *= gs ? 2.6 : king ? 2.0 : joker ? rollMult : surf ? 1.9 : 1.7;
        } else {
            boostLatch = false;
        }
        if (stam <= 2f) {
            max *= 0.4;
        }
        float py = pilot.getYRot();
        float pp = pilot.getXRot();
        float dyaw = Mth.wrapDegrees(py - getYRot());
        if (!DEBUG_FREEZE_YAW) {
            // el Rey Maldito pesa: gira más despacio
            float turn = king ? 15f : 22f;
            setYRot(getYRot() + Mth.clamp(dyaw, -turn, turn));
        }
        setXRot(Mth.lerp(0.25f, getXRot(), Mth.clamp(pp * 0.7f, -45f, 45f)));
        double yr = Math.toRadians(py);
        double pr = Math.toRadians(pp);
        Vec3 look = new Vec3(-Math.sin(yr) * Math.cos(pr), -Math.sin(pr), Math.cos(yr) * Math.cos(pr));
        Vec3 left = new Vec3(Math.cos(yr), 0, Math.sin(yr));
        Vec3 want = look.scale(fwd).add(left.scale(side * 0.7));
        if (want.lengthSqr() > 1e-4) {
            want = want.normalize().scale(max * (fwd < 0 ? 0.45 : 1.0));
        } else {
            want = Vec3.ZERO;
        }
        if (jump) {
            want = want.add(0, 0.28 * (hasUpgrade(UPG_TAKEOFF) ? 1.5 : 1.0), 0);
        }
        Vec3 v = getDeltaMovement();
        // aceleración y frenado: Rey Maldito = mucha inercia (se arrastra al soltar), Bufón = ligera y juguetona
        double kIn = gs ? 0.24 : king ? 0.10 : joker ? 0.17 : surf ? 0.11 : 0.14;
        double kIdle = gs ? 0.12 : king ? 0.045 : joker ? 0.065 : surf ? 0.035 : 0.08;
        double k = want.equals(Vec3.ZERO) ? kIdle : kIn;
        double bob = surf ? Math.sin(tickCount * 0.14) * 0.009 : joker ? Math.sin(tickCount * 0.26) * 0.011 : Math.sin(tickCount * 0.2) * 0.004;
        v = v.add(want.subtract(v).scale(k)).add(0, bob, 0);
        if (surf && v.horizontalDistanceSqr() > 0.01) {
            // oleaje: cabeceo lateral suave de quien surfea
            double sw = Math.sin(tickCount * 0.11) * 0.008;
            v = v.add(left.x * sw, 0, left.z * sw);
        }
        if (joker && v.horizontalDistanceSqr() > 0.01) {
            // vaivén lateral de bufón
            double sw = Math.sin(tickCount * 0.17) * 0.012;
            v = v.add(left.x * sw, 0, left.z * sw);
        }
        if (lunge) {
            // el tajo: un empujón instantáneo hacia donde mira el piloto
            v = v.add(look.scale(0.34));
        }
        setDeltaMovement(v);
        move(MoverType.SELF, v);
    }

    /** Baraja del Bufón: cada impulso es una tirada de dado; la cara decide el multiplicador (el 6 es muy raro). */
    private void rollImpulse(LivingEntity pilot) {
        var r = level().random;
        float total = 0f;
        for (float w : ROLL_W) {
            total += w;
        }
        float x = r.nextFloat() * total;
        int face = 0;
        for (int i = 0; i < ROLL_W.length; i++) {
            x -= ROLL_W[i];
            if (x <= 0f) {
                face = i;
                break;
            }
            face = i;
        }
        rollMult = ROLL_MULT[face];
        boolean jackpot = face == 5;
        float pitch = 0.7f + face * 0.14f;
        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1.1f, pitch, false);
        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.7f, pitch * 1.26f, false);
        if (jackpot) {
            level().playLocalSound(getX(), getY(), getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.2f, false);
        }
        int n = jackpot ? 60 : 22 + face * 4;
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Mth.TWO_PI;
            double sp = 0.08 + r.nextDouble() * (jackpot ? 0.35 : 0.2);
            level().addParticle(CONFETTI[r.nextInt(CONFETTI.length)], getX(), getY() + 0.3, getZ(), Math.cos(a) * sp, 0.05 + r.nextDouble() * 0.2, Math.sin(a) * sp);
        }
        if (jackpot) {
            for (int i = 0; i < 14; i++) {
                level().addParticle(ParticleTypes.FIREWORK, getX() + r.nextGaussian() * 0.3, getY() + 0.4, getZ() + r.nextGaussian() * 0.3,
                        r.nextGaussian() * 0.12, 0.1 + r.nextDouble() * 0.1, r.nextGaussian() * 0.12);
            }
        }
        if (pilot instanceof Player p) {
            String msg = DICE_FACES.charAt(face) + " Tirada de impulso: " + (face + 1) + "  \u00d7" + String.format(java.util.Locale.ROOT, "%.1f", rollMult);
            p.displayClientMessage(Component.literal(jackpot ? "\u2605 JACKPOT! " + msg : msg)
                    .withStyle(jackpot ? ChatFormatting.GOLD : face >= 3 ? ChatFormatting.YELLOW : ChatFormatting.WHITE), true);
        }
    }

    public int[] debugSeatAge() {
        return seatAge;
    }
}
