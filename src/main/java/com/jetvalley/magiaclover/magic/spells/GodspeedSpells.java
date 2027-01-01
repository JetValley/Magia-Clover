package com.jetvalley.magiaclover.magic.spells;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.MagicUtil;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.jetvalley.magiaclover.magic.ZoneManager;
import com.jetvalley.magiaclover.network.ModNetwork;
import com.jetvalley.magiaclover.network.SpellAnimPacket;
import com.jetvalley.magiaclover.network.SpellFxPacket;
import com.jetvalley.magiaclover.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Libro Godspeed: velocidad tan extrema que el mundo parece en cámara lenta. Los rayos azules son la energía cinética y
 * estática que genera la propia velocidad. Muchos golpes en muy poco tiempo e imágenes residuales.
 */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID)
public final class GodspeedSpells {
    /** Fuerza de la Velocidad activa (UUID del jugador, tick de fin). */
    private static final Map<UUID, Long> FORM = new HashMap<>();
    /** Impulso: cada hechizo seguido baja las recargas (UUID, {cargas, tick de fin}). */
    private static final Map<UUID, long[]> IMPULSE = new HashMap<>();
    /** Estática: enemigos golpeados que reciben más daño del siguiente rayo (UUID entidad, tick de fin). */
    private static final Map<UUID, Long> STATIC = new HashMap<>();
    /** Jugadores protegidos mientras ejecutan una secuencia (UUID, tick de fin). */
    private static final Map<UUID, Long> PROTECT = new HashMap<>();
    /** Jugadores a los que hay que quitar la gravedad flotante si algo falla. */
    private static final Set<UUID> HOVER = new HashSet<>();
    public static final Map<UUID, String> HOLDING = new HashMap<>();

    // ------------------------------------------------------------------ utilidades

    public static boolean inForm(ServerPlayer p) {
        Long end = FORM.get(p.getUUID());
        return end != null && end > p.level().getGameTime();
    }

    public static int impulse(ServerPlayer p) {
        long[] i = IMPULSE.get(p.getUUID());
        return i != null && i[1] > p.level().getGameTime() ? (int) i[0] : 0;
    }

    /** Poder del hechizo (sin la carga: cada hechizo usa la suya). */
    public static float pow(ServerPlayer p, PlayerMagic m) {
        return (m.leaves >= 4 ? 1.35f : 1.0f) * (inForm(p) ? 1.25f : 1.0f) * (1.0f + 0.04f * impulse(p));
    }

    /** Recarga final: la Fuerza de la Velocidad la reduce a la mitad y el Impulso un 8 % por cada hechizo encadenado. */
    public static int cd(ServerPlayer p, int base) {
        int stacks = impulse(p);
        float f = (inForm(p) ? 0.5f : 1.0f) * (1.0f - 0.08f * stacks);
        long now = p.level().getGameTime();
        long[] i = IMPULSE.computeIfAbsent(p.getUUID(), k -> new long[]{0, 0});
        i[0] = Math.min(5, (i[1] > now ? i[0] : 0) + 1);
        i[1] = now + 120;
        return Math.max(4, Math.round(base * f));
    }

    public static void protect(ServerPlayer p, int ticks) {
        PROTECT.merge(p.getUUID(), p.level().getGameTime() + ticks, Math::max);
    }

    public static boolean isProtected(ServerPlayer p) {
        Long end = PROTECT.get(p.getUUID());
        return end != null && end > p.level().getGameTime();
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp && isProtected(sp)
                && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    /** Intangible (Cámara Lenta y secuencias): los proyectiles atraviesan al jugador y siguen de largo. */
    @SubscribeEvent
    public static void onProjectileImpact(net.minecraftforge.event.entity.ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult hit
                && hit.getEntity() instanceof ServerPlayer sp && isProtected(sp)) {
            event.setImpactResult(net.minecraftforge.event.entity.ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp && !sp.isCreative() && !sp.isSpectator()) {
            sp.setNoGravity(false);
        }
    }

    public static void fx(ServerLevel level, String id, Vec3 a, Vec3 b, int life, int followId) {
        ModNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                a.x, a.y, a.z, 110, level.dimension())), new SpellFxPacket(id, a, b, life, followId));
    }

    public static void sound(ServerLevel level, Vec3 at, net.minecraft.sounds.SoundEvent s, float vol, float pitch) {
        level.playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, vol, pitch);
    }

    private static double distSeg(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double t = Mth.clamp(p.subtract(a).dot(ab) / Math.max(1.0E-6, ab.lengthSqr()), 0, 1);
        return p.distanceTo(a.add(ab.scale(t)));
    }

    private static boolean griefing(ServerLevel level) {
        return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                && !com.jetvalley.magiaclover.world.DungeonManager.isDungeonDim(level.dimension());
    }

    /** Golpe de Godspeed: ignora los fotogramas de invulnerabilidad; la marca Estática lo potencia. */
    public static boolean hit(ServerPlayer p, ServerLevel level, LivingEntity e, float dmg, boolean consumeStatic) {
        long now = level.getGameTime();
        Long mark = STATIC.get(e.getUUID());
        if (consumeStatic && mark != null && mark > now) {
            dmg *= 1.35f;
            STATIC.remove(e.getUUID());
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(), 14, 0.3, 0.4, 0.3, 0.3);
        }
        e.invulnerableTime = 0;
        return e.hurt(level.damageSources().indirectMagic(p, p), dmg);
    }

    private static void mark(ServerLevel level, LivingEntity e) {
        if (STATIC.size() > 400) {
            long now = level.getGameTime();
            STATIC.values().removeIf(t -> t < now);
        }
        STATIC.put(e.getUUID(), level.getGameTime() + 160);
    }

    /** Cuenta un golpe conectado para el secreto y la misión de ascenso. */
    private static void scored(ServerPlayer p, Set<UUID> seen, LivingEntity e) {
        if (seen.add(e.getUUID())) {
            MagicManager.addSecretProgress(p, BookType.GODSPEED, 1.0f);
            MagicManager.questProgress(p, 0);
        }
    }

    private static boolean free(ServerLevel level, ServerPlayer p, Vec3 pos) {
        AABB box = p.getBoundingBox().move(pos.x - p.getX(), pos.y - p.getY(), pos.z - p.getZ());
        return level.noCollision(p, box) && level.hasChunkAt(BlockPos.containing(pos));
    }

    /** Recorre la dirección en pasos pequeños hasta chocar; devuelve el último punto libre. */
    private static Vec3 sweep(ServerLevel level, ServerPlayer p, Vec3 dir, double dist) {
        Vec3 pos = p.position();
        Vec3 last = pos;
        for (double t = 0.4; t <= dist + 0.001; t += 0.4) {
            Vec3 q = pos.add(dir.scale(t));
            if (!free(level, p, q)) {
                // un escalón de un bloque se puede subir
                Vec3 up = q.add(0, 1.0, 0);
                if (dir.y > -0.3 && free(level, p, up)) {
                    q = up;
                    pos = pos.add(0, 1.0, 0);
                } else {
                    break;
                }
            }
            last = q;
        }
        return last;
    }

    private static void tp(ServerPlayer p, Vec3 pos, float yaw, float pitch) {
        p.connection.teleport(pos.x, pos.y, pos.z, yaw, pitch);
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        p.hurtMarked = true;
    }

    private static float yawTo(Vec3 from, Vec3 to) {
        return (float) (Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z)));
    }

    // ------------------------------------------------------------------ Estampida Relámpago

    public static int estampidaCost(ServerPlayer p, PlayerMagic m) {
        return Math.round(14 * (1.0f + 1.3f * m.charge));
    }

    /** Dash a toda velocidad: 6 bloques, y hasta ~50 con la carga completa. */
    public static int estampida(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        float c = magic.charge;
        double dist = 6.0 + 44.0 * c * c * 0.6 + 44.0 * c * 0.4;
        Vec3 look = player.getLookAngle();
        Vec3 dir = new Vec3(look.x, Mth.clamp(look.y, -0.7, 0.7), look.z).normalize();
        Vec3 from = player.position();
        Vec3 to = sweep(level, player, dir, dist);
        if (to.distanceToSqr(from) < 1.0) {
            MagicUtil.msg(player, "No hay espacio para correr.");
            return -1;
        }
        float pow = pow(player, magic);
        float dmg = (5.0f + 6.0f * c) * pow;
        Vec3 a = from.add(0, 0.9, 0);
        Vec3 b = to.add(0, 0.9, 0);
        Set<UUID> seen = new HashSet<>();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(a, b).inflate(1.6),
                x -> MagicUtil.canHurt(x, player))) {
            if (distSeg(MagicUtil.mid(e), a, b) < 1.7) {
                hit(player, level, e, dmg, false);
                mark(level, e);
                scored(player, seen, e);
                Vec3 push = e.position().subtract(from).multiply(1, 0, 1);
                if (push.lengthSqr() > 1.0E-4) {
                    e.push(push.normalize().x * 0.5, 0.25, push.normalize().z * 0.5);
                    e.hurtMarked = true;
                }
            }
        }
        fx(level, "gs_dash", a, b, 16, player.getId());
        sound(level, from, ModSounds.GS_BOOM.get(), 1.4f, 1.1f - 0.3f * c);
        sound(level, to, ModSounds.GS_ZAP.get(), 1.0f, 1.0f);
        tp(player, to, player.getYRot(), player.getXRot());
        protect(player, 6);
        return cd(player, Math.round(def.cooldown * (1.0f + 3.0f * c)));
    }

    // ------------------------------------------------------------------ Rayo Cinético

    public static int rayoCost(ServerPlayer p, PlayerMagic m) {
        return Math.round(12 * (1.0f + 1.4f * m.charge));
    }

    /** Rayo con la punta del dedo: sin carga es un hilo; con carga máxima es una columna que rompe bloques. */
    public static int rayo(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        float c = magic.charge;
        float pow = pow(player, magic);
        double range = 14 + 48 * c;
        double radius = 0.16 + 1.55 * c;
        float dmg = (4.0f + 15.0f * c) * pow;
        Vec3 look = player.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 origin = player.getEyePosition().add(right.scale(0.28)).add(0, -0.22, 0).add(look.scale(0.7));
        Vec3 end = origin.add(look.scale(range));
        boolean breaker = c >= 0.95f && griefing(level);
        if (!breaker) {
            BlockHitResult block = level.clip(new ClipContext(origin, end, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, player));
            if (block.getType() != HitResult.Type.MISS) {
                end = block.getLocation();
            }
        } else {
            int broken = 0;
            double len = origin.distanceTo(end);
            BlockPos.MutableBlockPos bp = new BlockPos.MutableBlockPos();
            for (double t = 1.0; t <= len && broken < 320; t += 0.7) {
                Vec3 q = origin.add(look.scale(t));
                int r = (int) Math.ceil(radius * 0.8);
                for (int dx = -r; dx <= r; dx++) {
                    for (int dy = -r; dy <= r; dy++) {
                        for (int dz = -r; dz <= r; dz++) {
                            if (dx * dx + dy * dy + dz * dz > radius * radius * 0.7) {
                                continue;
                            }
                            bp.set(q.x + dx, q.y + dy, q.z + dz);
                            BlockState st = level.getBlockState(bp);
                            if (st.isAir() || st.getDestroySpeed(level, bp) < 0 || st.getDestroySpeed(level, bp) > 50
                                    || level.getBlockEntity(bp) != null) {
                                continue;
                            }
                            level.destroyBlock(bp, false, player);
                            broken++;
                        }
                    }
                }
            }
        }
        Set<UUID> seen = new HashSet<>();
        Vec3 a = origin;
        Vec3 b = end;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(a, b).inflate(radius + 1.5),
                x -> MagicUtil.canHurt(x, player))) {
            if (distSeg(MagicUtil.mid(e), a, b) < radius + 0.7) {
                hit(player, level, e, dmg, true);
                scored(player, seen, e);
                e.push(look.x * (0.4 + c), 0.2 + 0.3 * c, look.z * (0.4 + c));
                e.hurtMarked = true;
            }
        }
        fx(level, "gs_beam", a, b, 12 + (int) (8 * c), Math.round((float) radius * 100));
        sound(level, origin, ModSounds.GS_ZAP.get(), 0.7f + 0.8f * c, 1.5f - 0.7f * c);
        if (c > 0.5f) {
            sound(level, origin, ModSounds.GS_BOOM.get(), 0.9f * c + 0.3f, 1.2f - 0.5f * c);
        }
        return cd(player, Math.round(def.cooldown + 90 * c));
    }

    // ------------------------------------------------------------------ Ráfaga de Mil Golpes

    public static int milGolpes(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        final LivingEntity target = MagicUtil.targetEntity(player, 16);
        if (target == null || !MagicUtil.canHurt(target, player)) {
            MagicUtil.msg(player, "Sin objetivo a la vista.");
            return -1;
        }
        final ServerLevel level = player.serverLevel();
        final float pow = pow(player, magic);
        final int HITS = 26;
        final Set<UUID> seen = new HashSet<>();
        Vec3 tm = MagicUtil.mid(target);
        fx(level, "gs_flurry", tm, tm, HITS + 8, player.getId());
        sound(level, tm, ModSounds.GS_BOOM.get(), 1.2f, 1.3f);
        SpellAnimPacket.send(player, "gs_flurry");
        protect(player, HITS + 8);
        ZoneManager.add(level, () -> player.isAlive() ? player.position() : null, HITS + 4, (lv, pos, age) -> {
            if (!target.isAlive() && age < HITS) {
                tpAround(lv, player, target, age, true);
                return;
            }
            // el objetivo queda casi congelado
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 6, 9, false, false));
            target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
            if (target instanceof Mob mob) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
            if (age < HITS) {
                tpAround(lv, player, target, age, false);
                hit(player, lv, target, 1.25f * pow, true);
                scored(player, seen, target);
                Vec3 m = MagicUtil.mid(target);
                lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, m.x, m.y, m.z, 4, 0.3, 0.4, 0.3, 0.25);
                if (age % 3 == 0) {
                    lv.playSound(null, m.x, m.y, m.z, ModSounds.GS_ZAP.get(), SoundSource.PLAYERS, 0.8f, 0.9f + lv.random.nextFloat() * 0.8f);
                }
            } else if (age == HITS) {
                // golpe final
                Vec3 m = MagicUtil.mid(target);
                hit(player, lv, target, 7.0f * pow, true);
                Vec3 away = target.position().subtract(player.position()).multiply(1, 0, 1);
                away = away.lengthSqr() < 1.0E-4 ? player.getLookAngle() : away.normalize();
                target.push(away.x * 2.2, 0.7, away.z * 2.2);
                target.hurtMarked = true;
                lv.sendParticles(ParticleTypes.FLASH, m.x, m.y, m.z, 1, 0, 0, 0, 0);
                lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, m.x, m.y, m.z, 40, 0.5, 0.6, 0.5, 0.6);
                sound(lv, m, ModSounds.GS_BOOM.get(), 1.6f, 0.8f);
                Vec3 back = target.position().subtract(away.scale(-2.6));
                if (free(lv, player, back)) {
                    tp(player, back, yawTo(back, target.position()), 0);
                }
            }
        });
        return cd(player, def.cooldown);
    }

    private static void tpAround(ServerLevel lv, ServerPlayer player, LivingEntity target, int age, boolean stop) {
        if (stop) {
            return;
        }
        double ang = lv.random.nextDouble() * Math.PI * 2;
        double r = 1.5 + lv.random.nextDouble() * 1.2;
        Vec3 q = target.position().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
        if (free(lv, player, q)) {
            tp(player, q, yawTo(q, target.position()), 8);
        }
    }

    // ------------------------------------------------------------------ Cámara Lenta

    public static int camaraLenta(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        final int duration = 120;
        final double R = 16.0;
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 2));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP, duration, 1));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration, 1));
        fx(level, "gs_slowmo", player.position(), player.position(), duration, player.getId());
        sound(level, player.position(), ModSounds.GS_ZAP.get(), 1.2f, 0.5f);
        final Set<Integer> slowed = new HashSet<>();
        protect(player, 6);
        ZoneManager.add(level, () -> player.isAlive() ? player.position() : null, duration, (lv, pos, age) -> {
            // intangible mientras dura el tiempo lento: ataques y proyectiles lo atraviesan, y se regenera
            if (age < duration - 1 && player.isAlive()) {
                protect(player, 5);
                if (age % 8 == 4) {
                    player.heal(1.5f);
                    lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0, player.getZ(), 4, 0.4, 0.6, 0.4, 0.0);
                }
                if (age % 3 == 0) {
                    lv.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 1, 0.3, 0.7, 0.3, 0.01);
                }
            }
            if (age % 4 == 0) {
                for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(R), x -> MagicUtil.canTarget(x, player))) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 3, false, false));
                    e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 10, 2, false, false));
                }
            }
            for (Projectile pr : lv.getEntitiesOfClass(Projectile.class, new AABB(pos, pos).inflate(R),
                    x -> x.getOwner() != player)) {
                pr.setDeltaMovement(pr.getDeltaMovement().scale(0.45));
                if (slowed.add(pr.getId())) {
                    pr.setNoGravity(true);
                }
            }
            if (age == duration - 1) {
                for (int id : slowed) {
                    if (lv.getEntity(id) != null) {
                        lv.getEntity(id).setNoGravity(false);
                    }
                }
            }
        });
        return cd(player, def.cooldown);
    }

    // ------------------------------------------------------------------ Estela Eléctrica

    public static int estela(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        final int duration = 160;
        final float pow = pow(player, magic);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 9, false, false, true));
        fx(level, "gs_aura", player.position(), new Vec3(0, 0, 0), duration, player.getId());
        sound(level, player.position(), ModSounds.GS_BOOM.get(), 1.0f, 1.2f);
        final Set<UUID> seen = new HashSet<>();
        final Vec3[] last = {player.position()};
        ZoneManager.add(level, () -> player.isAlive() ? player.position() : null, duration, (lv, pos, age) -> {
            double moved = pos.distanceTo(last[0]);
            last[0] = pos;
            walkOnWater(lv, player);
            if (age % 2 == 0 && moved > 0.12) {
                lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y + 0.2, pos.z, 6, 0.4, 0.1, 0.4, 0.2);
                for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(2.2, 0.6, 2.2),
                        x -> MagicUtil.canHurt(x, player))) {
                    hit(player, lv, e, 3.2f * pow, false);
                    scored(player, seen, e);
                    e.push(0, 0.2, 0);
                    e.hurtMarked = true;
                }
            }
            if (age % 10 == 0) {
                lv.playSound(null, pos.x, pos.y, pos.z, ModSounds.GS_ZAP.get(), SoundSource.PLAYERS, 0.5f, 1.4f);
            }
        });
        return cd(player, def.cooldown);
    }

    /** Corre sobre el agua sin crear hielo: se mantiene el jugador en la superficie (el cliente hace lo mismo). */
    private static void walkOnWater(ServerLevel lv, ServerPlayer p) {
        double top = waterSurface(lv, p);
        if (top > Double.NEGATIVE_INFINITY && !p.isShiftKeyDown()) {
            Vec3 v = p.getDeltaMovement();
            p.setPos(p.getX(), top, p.getZ());
            p.setDeltaMovement(v.x, 0, v.z);
            p.setOnGround(true);
            p.fallDistance = 0;
        }
    }

    /** Altura de la superficie del agua bajo los pies o NEGATIVE_INFINITY. */
    public static double waterSurface(net.minecraft.world.level.Level lv, net.minecraft.world.entity.Entity p) {
        BlockPos b = BlockPos.containing(p.getX(), p.getY() + 0.2, p.getZ());
        for (int k = 0; k < 2; k++) {
            BlockPos q = b.below(k);
            var fs = lv.getFluidState(q);
            if (fs.is(net.minecraft.tags.FluidTags.WATER)) {
                double top = q.getY() + fs.getHeight(lv, q);
                if (lv.getBlockState(q.above()).getFluidState().isEmpty() && p.getY() < top + 0.6) {
                    return top;
                }
            }
        }
        return Double.NEGATIVE_INFINITY;
    }

    // ------------------------------------------------------------------ Agarre: Downslam

    public static int agarre(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        final LivingEntity target = MagicUtil.targetEntity(player, 13);
        if (target == null || !MagicUtil.canHurt(target, player)) {
            MagicUtil.msg(player, "Sin objetivo a la vista.");
            return -1;
        }
        final ServerLevel level = player.serverLevel();
        final float pow = pow(player, magic);
        final Vec3 startPos = player.position();
        final Vec3 tStart = target.position();
        Vec3 toP = startPos.subtract(tStart).multiply(1, 0, 1);
        toP = toP.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : toP.normalize();
        final Vec3 toPF = toP;
        Vec3 front = tStart.add(toP.scale(1.9));
        if (!free(level, player, front)) {
            front = tStart.add(toP.scale(1.2));
            if (!free(level, player, front)) {
                front = startPos;
            }
        }
        final Vec3 frontPos = front;
        // altura de espera: espacio libre sobre el objetivo (máx. 8 bloques)
        double h = 8.0;
        BlockHitResult up = level.clip(new ClipContext(tStart.add(0, target.getBbHeight(), 0), tStart.add(0, target.getBbHeight() + 9.5, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (up.getType() != HitResult.Type.MISS) {
            h = Math.max(3.0, up.getLocation().y - tStart.y - target.getBbHeight() - 1.2);
        }
        final Vec3 hover = tStart.add(0, h, 0);
        // suelo bajo el objetivo
        BlockHitResult down = level.clip(new ClipContext(tStart.add(0, 0.5, 0), tStart.add(0, -24, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        final Vec3 ground = down.getType() == HitResult.Type.MISS ? tStart : new Vec3(tStart.x, down.getLocation().y, tStart.z);
        final Set<UUID> seen = new HashSet<>();
        final float faceYaw = yawTo(frontPos, tStart);

        protect(player, 70);
        fx(level, "gs_grab", startPos.add(0, 0.9, 0), frontPos.add(0, 0.9, 0), 14, player.getId());
        sound(level, startPos, ModSounds.GS_BOOM.get(), 1.3f, 1.4f);
        tp(player, frontPos, faceYaw, 0);
        SpellAnimPacket.send(player, "gs_grab");
        ZoneManager.add(level, () -> player.isAlive() ? player.position() : null, 36, (lv, pos, age) -> {
            if (!target.isAlive() && age < 22) {
                endGrab(player);
                return;
            }
            if (target.isAlive() && age <= 22) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 6, 9, false, false));
                if (target instanceof Mob mob) {
                    mob.setTarget(null);
                    mob.getNavigation().stop();
                }
            }
            if (age == 1) {
                // el verdadero tú sube y espera mientras la imagen residual prepara el golpe
                HOVER.add(player.getUUID());
                player.setNoGravity(true);
                tp(player, hover, faceYaw, 60);
                fx(lv, "gs_ghost_upper", frontPos, new Vec3(faceYaw, 0, 0), 14, player.getId());
                SpellAnimPacket.send(player, "gs_wait");
            }
            if (age >= 1 && age <= 18) {
                player.setDeltaMovement(Vec3.ZERO);
                player.hurtMarked = true;
            }
            if (age < 10 && target.isAlive()) {
                target.setDeltaMovement(0, 0, 0);
            }
            if (age == 10 && target.isAlive()) {
                // uppercut cargado
                hit(player, lv, target, 6.0f * pow, false);
                scored(player, seen, target);
                Vec3 m = MagicUtil.mid(target);
                lv.sendParticles(ParticleTypes.FLASH, m.x, m.y, m.z, 1, 0, 0, 0, 0);
                lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, m.x, m.y, m.z, 40, 0.4, 0.6, 0.4, 0.5);
                sound(lv, m, ModSounds.GS_BOOM.get(), 1.5f, 1.0f);
                fx(lv, "gs_burst", m, new Vec3(0, 1, 0), 10, -1);
            }
            if (age >= 10 && age <= 18 && target.isAlive()) {
                // sube hacia ti
                float k = Mth.clamp((age - 10) / 8.0f, 0, 1);
                k = 1 - (1 - k) * (1 - k);
                Vec3 to = hover.add(0, -target.getBbHeight() - 0.3, 0);
                moveEntity(target, tStart.add(to.subtract(tStart).scale(k)));
            }
            if (age == 19) {
                SpellAnimPacket.send(player, "gs_slam");
            }
            if (age >= 20 && age <= 22 && target.isAlive()) {
                float k = (age - 19) / 3.0f;
                k = k * k;
                Vec3 from = hover.add(0, -target.getBbHeight() - 0.3, 0);
                moveEntity(target, from.add(ground.subtract(from).scale(k)));
                Vec3 pf = hover.add(ground.add(0, 1.0, 0).subtract(hover).scale(k));
                player.connection.teleport(pf.x, pf.y, pf.z, faceYaw, 40);
                player.setDeltaMovement(Vec3.ZERO);
            }
            if (age == 22) {
                impact(lv, player, target, ground, pow, seen);
                endGrab(player);
                Vec3 land = ground.add(toPF.scale(1.4));
                tp(player, free(lv, player, land) ? land : ground, faceYaw, 10);
            }
        });
        return cd(player, def.cooldown);
    }

    private static void moveEntity(LivingEntity e, Vec3 p) {
        if (e instanceof ServerPlayer sp) {
            sp.connection.teleport(p.x, p.y, p.z, sp.getYRot(), sp.getXRot());
        } else {
            e.setPos(p.x, p.y, p.z);
            e.xo = p.x;
            e.yo = p.y;
            e.zo = p.z;
        }
        e.setDeltaMovement(Vec3.ZERO);
        e.fallDistance = 0;
        e.hurtMarked = true;
    }

    private static void endGrab(ServerPlayer player) {
        HOVER.remove(player.getUUID());
        player.setNoGravity(false);
        player.fallDistance = 0;
    }

    private static void impact(ServerLevel lv, ServerPlayer player, LivingEntity target, Vec3 ground, float pow, Set<UUID> seen) {
        if (target.isAlive()) {
            moveEntity(target, ground);
            hit(player, lv, target, 20.0f * pow, true);
            target.fallDistance = 0;
        }
        for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(ground, ground).inflate(4.5, 2.5, 4.5),
                x -> x != target && MagicUtil.canHurt(x, player))) {
            hit(player, lv, e, 8.0f * pow, false);
            scored(player, seen, e);
            Vec3 push = e.position().subtract(ground).multiply(1, 0, 1);
            push = push.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 0) : push.normalize();
            e.push(push.x * 1.2, 0.6, push.z * 1.2);
            e.hurtMarked = true;
        }
        fx(lv, "gs_crack", ground, ground, 100, -1);
        sound(lv, ground, ModSounds.GS_BOOM.get(), 2.2f, 0.6f);
        sound(lv, ground, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE, 1.0f, 1.2f);
        lv.sendParticles(ParticleTypes.EXPLOSION, ground.x, ground.y + 0.4, ground.z, 2, 0.5, 0.1, 0.5, 0);
        lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, ground.x, ground.y + 0.4, ground.z, 60, 1.6, 0.3, 1.6, 0.4);
    }

    // ------------------------------------------------------------------ Fuerza de la Velocidad (secreto)

    public static int fuerza(ServerPlayer player, PlayerMagic magic, SpellDef def) {
        ServerLevel level = player.serverLevel();
        final int duration = 800;
        FORM.put(player.getUUID(), level.getGameTime() + duration);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 1));
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, duration, 1));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP, duration, 1));
        fx(level, "gs_aura", player.position(), new Vec3(1, 0, 0), duration, player.getId());
        sound(level, player.position(), ModSounds.GS_BOOM.get(), 1.8f, 0.7f);
        sound(level, player.position(), ModSounds.GS_ZAP.get(), 1.4f, 0.8f);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0, player.getZ(), 80, 0.8, 1.0, 0.8, 0.6);
        return def.cooldown;
    }

    // ------------------------------------------------------------------ Sostener R (animación para todos)

    public static void hold(ServerPlayer player, String id, boolean on) {
        if (id.startsWith("rey_")) {
            KingSpells.hold(player, id, on);
            return;
        }
        if (!on) {
            if (HOLDING.remove(player.getUUID()) != null) {
                SpellAnimPacket.send(player, "hold_off");
            }
            return;
        }
        if (!"rayo_cinetico".equals(id) && !"estampida_relampago".equals(id)) {
            return;
        }
        if (on) {
            HOLDING.put(player.getUUID(), id);
            SpellAnimPacket.send(player, "hold_on:" + id);
        } else {
            HOLDING.remove(player.getUUID());
            SpellAnimPacket.send(player, "hold_off");
        }
    }

    private GodspeedSpells() {
    }
}
