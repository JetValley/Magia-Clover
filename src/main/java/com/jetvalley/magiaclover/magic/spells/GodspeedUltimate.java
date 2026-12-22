package com.jetvalley.magiaclover.magic.spells;

import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.MagicUtil;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.jetvalley.magiaclover.magic.ZoneManager;
import com.jetvalley.magiaclover.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Torbellino Godspeed: corres en círculos a una velocidad imposible dentro de un área del mismo tamaño que la Noche
 * de Mil Alas. Nace un torbellino azul que crece, llena el área de rayos y arrastra, golpea miles de veces y lanza por
 * los aires a todos los enemigos. No modifica el terreno.
 */
public final class GodspeedUltimate {
    /** Duración total en ticks (la música dura 17 s). */
    public static final int DURATION = 340;
    /** Ticks de preparación antes de empezar a correr. */
    public static final int WIND = 24;
    /** Tick en que el torbellino se libera y lanza a todos. */
    public static final int RELEASE = DURATION - 26;
    /** Radio del área (igual que la Noche de Mil Alas). */
    public static final double AREA = 90.0;
    /** Radio visual máximo del torbellino. */
    public static final float TORNADO_MAX = 58.0f;
    public static final float HEIGHT = 74.0f;

    /** Progreso 0..1 del crecimiento del torbellino (lo usa también el cliente). */
    public static float grow(float tick) {
        float k = Mth.clamp((tick - WIND) / (RELEASE - WIND - 40.0f), 0, 1);
        return k * k * (3 - 2 * k);
    }

    public static float radius(float tick) {
        return 3.0f + (TORNADO_MAX - 3.0f) * grow(tick);
    }

    public static int cast(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        return torbellino(player, magic, def);
    }

    public static int torbellino(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        final ServerLevel level = player.serverLevel();
        if (level.dimensionType().hasCeiling()) {
            MagicUtil.msg(player, "Necesitas cielo abierto para correr a esta velocidad.");
            return -1;
        }
        final float pow = GodspeedSpells.pow(player, magic);
        final Vec3 center = player.position();
        final int cx = Mth.floor(center.x);
        final int cz = Mth.floor(center.z);
        final double baseY = center.y;
        final float startYaw = player.getYRot();
        final float startPitch = player.getXRot();
        final boolean dungeon = com.jetvalley.magiaclover.world.DungeonManager.isDungeonDim(level.dimension());

        GodspeedSpells.protect(player, DURATION + 10);
        GodspeedSpells.fx(level, "gs_tornado", center, new Vec3(TORNADO_MAX, HEIGHT, 0), DURATION + 30, player.getId());
        GodspeedSpells.fx(level, "gs_aura", center, new Vec3(2, 0, 0), DURATION, player.getId());
        level.playSound(null, center.x, center.y, center.z, ModSounds.GS_THEME.get(), SoundSource.PLAYERS, 6.0f, 1.0f);
        level.playSound(null, center.x, center.y, center.z, ModSounds.GS_BOOM.get(), SoundSource.PLAYERS, 8.0f, 0.5f);

        final double[] ang = {Math.atan2(center.z - cz, center.x - cx) + 0.0};
        final double startAng = Math.atan2(player.getLookAngle().z, player.getLookAngle().x);
        ang[0] = startAng;
        final List<LivingEntity> victims = new ArrayList<>();

        ZoneManager.add(level, () -> player.isAlive() ? center : null, DURATION, (lv, pos, age) -> {
            // ---- el corredor ----
            if (age >= WIND && age < RELEASE) {
                float r = radius(age);
                double run = Math.max(16.0, r + 10.0);
                double speed = 2.1;
                ang[0] += speed / run;
                float yaw = (float) Math.toDegrees(Math.atan2(-Math.cos(ang[0] + Math.PI / 2), Math.sin(ang[0] + Math.PI / 2)));
                if (dungeon) {
                    // dentro de una mazmorra: el círculo se encoge hasta caber en la sala y se corre siempre sobre el suelo real
                    for (double f = 1.0; f > 0.1; f -= 0.12) {
                        double x = cx + 0.5 + Math.cos(ang[0]) * run * f;
                        double z = cz + 0.5 + Math.sin(ang[0]) * run * f;
                        double y = standY(lv, x, z, baseY);
                        if (!Double.isNaN(y)) {
                            player.connection.teleport(x, y, z, yaw, 12.0f);
                            break;
                        }
                    }
                    player.setDeltaMovement(Vec3.ZERO);
                    player.fallDistance = 0;
                } else {
                    double x = cx + 0.5 + Math.cos(ang[0]) * run;
                    double z = cz + 0.5 + Math.sin(ang[0]) * run;
                    if (lv.hasChunkAt(new net.minecraft.core.BlockPos((int) x, 64, (int) z))) {
                        double y = lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
                        y = Math.max(y, lv.getMinBuildHeight() + 2);
                        player.connection.teleport(x, y, z, yaw, 12.0f);
                        player.setDeltaMovement(Vec3.ZERO);
                        player.fallDistance = 0;
                    }
                }
            } else if (age < WIND) {
                player.setDeltaMovement(Vec3.ZERO);
                player.hurtMarked = true;
            }
            if (age == WIND - 2) {
                com.jetvalley.magiaclover.network.SpellAnimPacket.send(player, "gs_ult");
            }

            // ---- víctimas (se recalcula cada 2 ticks) ----
            if (age % 2 == 0 && age >= WIND - 4 && age <= RELEASE) {
                victims.clear();
                List<LivingEntity> found = lv.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(AREA, 80, AREA),
                        e -> MagicUtil.canHurt(e, player)
                                && (e.getX() - pos.x) * (e.getX() - pos.x) + (e.getZ() - pos.z) * (e.getZ() - pos.z) < AREA * AREA);
                found.sort(Comparator.comparingDouble(e -> e.distanceToSqr(pos)));
                for (int i = 0; i < Math.min(48, found.size()); i++) {
                    victims.add(found.get(i));
                }
            }
            if (age >= WIND && age < RELEASE) {
                float r = radius(age);
                float prog = (age - WIND) / (float) (RELEASE - WIND);
                double ground = lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz);
                for (LivingEntity e : victims) {
                    if (!e.isAlive()) {
                        continue;
                    }
                    Vec3 d = new Vec3(pos.x - e.getX(), 0, pos.z - e.getZ());
                    double dist = d.length();
                    Vec3 in = dist < 0.01 ? new Vec3(1, 0, 0) : d.scale(1.0 / dist);
                    Vec3 tang = new Vec3(-in.z, 0, in.x);
                    double inside = dist / Math.max(2.0, r);
                    Vec3 v = e.getDeltaMovement();
                    double pull = (0.10 + 0.22 * prog) * Mth.clamp(1.4 - inside * 0.25, 0.4, 1.4);
                    if (inside > 1.0) {
                        // fuera de la pared: se arrastra hacia el torbellino
                        v = v.scale(0.75).add(in.scale(pull + 0.10)).add(tang.scale(0.12));
                    } else {
                        // dentro: gira alrededor y sube en espiral
                        double lift = 0.28 + 0.22 * prog;
                        double h = e.getY() - ground;
                        if (h > HEIGHT * 0.62) {
                            lift = -0.05;
                        }
                        v = new Vec3(v.x * 0.55 + (in.x * 0.06 + tang.x * 0.62) * 0.9,
                                Mth.clamp(v.y * 0.6 + lift, -0.5, 0.75),
                                v.z * 0.55 + (in.z * 0.06 + tang.z * 0.62) * 0.9);
                    }
                    if (!(e instanceof com.jetvalley.magiaclover.entity.ColossusEntity)) {
                        e.setDeltaMovement(v);
                        e.hurtMarked = true;
                    }
                    e.fallDistance = 0;
                    // muchos golpes en poco tiempo
                    if (age % 2 == 0 && dist < r + 5) {
                        float dmg = (0.9f + 2.1f * prog) * pow;
                        e.invulnerableTime = 0;
                        MagicManager.hurtNoCharge(e, lv.damageSources().indirectMagic(player, player), dmg);
                        if (age % 6 == 0) {
                            lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(),
                                    3, 0.3, 0.4, 0.3, 0.3);
                        }
                    }
                }
                if (age % 8 == 0) {
                    lv.playSound(null, pos.x, pos.y, pos.z, ModSounds.GS_ZAP.get(), SoundSource.PLAYERS, 6.0f, 0.6f + prog * 0.6f);
                }
            }

            // ---- liberación: todos salen despedidos en distintas direcciones ----
            if (age == RELEASE) {
                lv.playSound(null, pos.x, pos.y, pos.z, ModSounds.GS_BOOM.get(), SoundSource.PLAYERS, 14.0f, 0.4f);
                lv.playSound(null, pos.x, pos.y, pos.z, net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 14.0f, 0.6f);
                GodspeedSpells.fx(lv, "gs_release", pos, new Vec3(TORNADO_MAX, 0, 0), 40, -1);
                for (LivingEntity e : victims) {
                    if (!e.isAlive()) {
                        continue;
                    }
                    double a = lv.random.nextDouble() * Math.PI * 2;
                    double sp = 2.2 + lv.random.nextDouble() * 1.6;
                    if (!(e instanceof com.jetvalley.magiaclover.entity.ColossusEntity)) {
                        e.setDeltaMovement(Math.cos(a) * sp, 1.0 + lv.random.nextDouble() * 0.9, Math.sin(a) * sp);
                        e.hurtMarked = true;
                    }
                    e.invulnerableTime = 0;
                    MagicManager.hurtNoCharge(e, lv.damageSources().indirectMagic(player, player), 70.0f * pow);
                    lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 1.0, e.getZ(), 30, 0.5, 0.7, 0.5, 0.6);
                }
                // el corredor vuelve exactamente al punto donde empezó
                player.connection.teleport(center.x, center.y, center.z, startYaw, startPitch);
                player.setDeltaMovement(Vec3.ZERO);
                player.fallDistance = 0;
                com.jetvalley.magiaclover.network.SpellAnimPacket.send(player, "gs_slam");
            }
        });
        return def.cooldown;
    }

    /** Altura donde se puede estar de pie en esa columna cerca de refY (NaN si no hay suelo con 2 bloques de aire). */
    private static double standY(ServerLevel lv, double x, double z, double refY) {
        int bx = Mth.floor(x), bz = Mth.floor(z);
        if (!lv.hasChunkAt(new net.minecraft.core.BlockPos(bx, (int) refY, bz))) {
            return Double.NaN;
        }
        for (int y = (int) refY + 4; y >= (int) refY - 6; y--) {
            net.minecraft.core.BlockPos p = new net.minecraft.core.BlockPos(bx, y, bz);
            if (!lv.getBlockState(p.below()).getCollisionShape(lv, p.below()).isEmpty()
                    && lv.getBlockState(p).getCollisionShape(lv, p).isEmpty()
                    && lv.getBlockState(p.above()).getCollisionShape(lv, p.above()).isEmpty()) {
                return y;
            }
        }
        return Double.NaN;
    }

    private GodspeedUltimate() {
    }
}
