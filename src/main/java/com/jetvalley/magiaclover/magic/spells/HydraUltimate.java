package com.jetvalley.magiaclover.magic.spells;

import com.jetvalley.magiaclover.magic.DebugTune;
import com.jetvalley.magiaclover.magic.MagicUtil;
import com.jetvalley.magiaclover.network.GambitFxPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Set;
import java.util.UUID;

/**
 * Ultimate de Marea: Hidra del Diluvio Primordial (unos 18 s). Del suelo brota un lago y una masa de agua de la que salen
 * siete cabezas, cada una con su oficio: tres Mordedoras (muerden, arrastran por su corriente, ahogan y estrellan), dos de
 * Aliento (rayos de agua que barren), una de Torrente (ondas de choque) y una Guardiana (cura y protege a los aliados).
 * A mitad de camino cada cabeza se parte en dos (14 cabezas, las hijas más pequeñas y rápidas). Luego un remolino arrastra
 * a todos hacia el centro, las cabezas se funden y sube la Cabeza Primordial, que ruge y se deja caer: cúpula de agua,
 * tsunami que barre lo blando, cráter con lago y una lluvia.
 * <p>
 * Es el único libro con "fase 2", así que el daño total está calibrado 100 por encima de la ultimate más fuerte medida
 * (Rey Maldito, Calamidad, y Dragón de Tormenta, unos 525 a un enemigo arrastrado): quien esté en la zona recibe unos
 * 650 y quien sea mordido, arrastrado y acabe en el ojo del remolino, de 750 para arriba.
 */
final class HydraUltimate {
    // ----------------------------------------------------------------- cronología (ticks)
    private static final int T_BROTE = 40;
    private static final int T_SPLIT = 170;
    private static final int T_VORTEX = 256;
    private static final int T_FUSE = 292;
    private static final int T_PRIM = 296;
    private static final int PRIM_RISE = 32;
    private static final int PRIM_ROAR = 18;
    private static final double TOP = 46.0;
    private static final float PRIM_SCALE = 7.5f;

    // ----------------------------------------------------------------- daño (multiplicado por K)
    private static final boolean DEBUG = false;
    private static final float AMBIENT = 4f;
    /** Tope de daño "previo" (presión, mordiscos, rayos y ondas) por enemigo; el golpe final va aparte. */
    private static final float PRE_CAP = 470f;
    private static final float BITE = 55f;
    private static final float BITE_CHILD = 34f;
    private static final float DROWN = 5f;
    private static final float DROWN_CHILD = 3.5f;
    private static final float SLAM = 60f;
    private static final float SLAM_CHILD = 36f;
    private static final float BEAM = 9f;
    private static final float BEAM_CHILD = 6f;
    private static final float RING = 22f;
    private static final float RING_CHILD = 12f;
    private static final float BLAST = 300f;
    private static final float CORE = 70f;
    private static final float TSUNAMI = 50f;
    private static final double BLAST_R = 50;
    private static final double DOME_R = 44;
    private static final double ZONE = 46;
    private static final double TSUNAMI_R = 76;

    private static final int ROLE_BITER = 0;
    private static final int ROLE_BREATH = 1;
    private static final int ROLE_TORRENT = 2;
    private static final int ROLE_GUARD = 3;
    private static final int[] ROLES = {ROLE_BITER, ROLE_BITER, ROLE_BITER, ROLE_BREATH, ROLE_BREATH, ROLE_TORRENT, ROLE_GUARD};

    // estados de cabeza
    private static final int IDLE = 0;
    private static final int WIND = 1;
    private static final int STRIKE = 2;
    private static final int CARRY = 3;
    private static final int RECOVER = 4;
    private static final int AIM = 5;
    private static final int FIRE = 6;
    private static final int COOL = 7;
    private static final int RISE = 8;
    private static final int ROAR = 9;
    private static final int PLUNGE = 10;

    private static float k() {
        return Math.max(0.1f, DebugTune.V[15]);
    }

    private final class Head {
        final int idx;
        final int main;
        final boolean child;
        final int role;
        final float scale;
        Vec3 pos;
        Vec3 face = new Vec3(0, 0, 1);
        int flags;
        boolean alive = true;
        int st = IDLE;
        int sT;
        int cd;
        LivingEntity target;
        Vec3 aim = Vec3.ZERO;
        Vec3 from = Vec3.ZERO;
        Vec3 slamAt = Vec3.ZERO;
        int roarTicks;

        Head(int idx, Vec3 pos) {
            this.idx = idx;
            this.child = idx >= 7;
            this.main = child ? idx - 7 : idx;
            this.role = ROLES[main];
            this.scale = child ? 1.8f : 3.2f;
            this.pos = pos;
        }

    }

    private static final class Ring {
        final Vec3 o;
        final int t0;
        final float dmg;
        final Set<UUID> hit = new HashSet<>();

        Ring(Vec3 o, int t0, float dmg) {
            this.o = o;
            this.t0 = t0;
            this.dmg = dmg;
        }
    }

    private final ServerPlayer p;
    private final ServerLevel lv;
    private final int id = (int) (System.nanoTime() & 0x3ffffff);
    private final Vec3 c;
    private final Head[] heads = new Head[24];
    private final List<Ring> rings = new ArrayList<>();
    private final Set<UUID> busy = new HashSet<>();
    private final Map<UUID, float[]> ledger = new HashMap<>();
    private final Map<UUID, Integer> bites = new HashMap<>();
    private final Map<String, Float> dbg = new TreeMap<>();
    private int t;
    private int phase;
    private Vec3 primPos;
    private int primT;
    private boolean ended;

    private HydraUltimate(ServerPlayer p, Vec3 c) {
        this.p = p;
        this.lv = p.serverLevel();
        this.c = c;
    }

    static void start(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        Vec3 lk = p.getLookAngle();
        Vec3 flat = new Vec3(lk.x, 0, lk.z);
        flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 aim = MagicUtil.trace(p, lk, 46).end();
        double d = Math.sqrt((aim.x - p.getX()) * (aim.x - p.getX()) + (aim.z - p.getZ()) * (aim.z - p.getZ()));
        d = Mth.clamp(d, 32, 46);
        Vec3 c = GambitSpells.ground(lv, p.position().add(flat.scale(d)));
        HydraUltimate h = new HydraUltimate(p, c);
        MagicUtil.msg(p, "\u00A79\u00A7l\u00A1HIDRA DEL DILUVIO PRIMORDIAL!");
        lv.playSound(null, c.x, c.y, c.z, SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 3.0f, 0.5f);
        lv.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 4.0f, 0.4f);
        lv.playSound(null, c.x, c.y, c.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 5.0f, 0.4f);
        h.sendBody();
        GambitSpells.later(1, h::step);
    }

    // ----------------------------------------------------------------- utilidades
    private boolean casterOk() {
        return p.isAlive() && !p.hasDisconnected() && p.level() == lv;
    }

    private void sendBody() {
        GambitSpells.fx(lv, c, GambitFxPacket.HYDRA_BODY, c, Vec3.ZERO, phase, 0, 1, id);
    }

    private void sendHead(Head h) {
        GambitSpells.fx(lv, c, GambitFxPacket.HYDRA_HEAD, h.pos, h.face, h.flags, h.scale, 1, (id << 5) | h.idx);
    }

    private void removeHead(Head h) {
        if (h != null && h.alive) {
            h.alive = false;
            GambitSpells.fx(lv, c, GambitFxPacket.HYDRA_HEAD, h.pos, h.face, 0, h.scale, -1, (id << 5) | h.idx);
        }
    }

    /** Daño de la Hidra: los golpes \"previos\" tienen un tope por enemigo (así un solo objetivo no recibe el triple que cinco). */
    private void hit(LivingEntity e, float dmg, boolean fin, String cat) {
        float[] l = ledger.computeIfAbsent(e.getUUID(), u -> new float[2]);
        dmg *= k();
        if (!fin) {
            dmg = Math.min(dmg, PRE_CAP * k() - l[0]);
            if (dmg <= 0.01f) {
                return;
            }
            l[0] += dmg;
        } else {
            l[1] += dmg;
        }
        GambitSpells.hurt(p, e, dmg);
        if (DEBUG) {
            dbg.merge(e.getName().getString() + " " + cat, dmg, Float::sum);
        }
    }

    private void sound(Vec3 at, net.minecraft.sounds.SoundEvent ev, float vol, float pitch) {
        lv.playSound(null, at.x, at.y, at.z, ev, SoundSource.PLAYERS, vol, pitch);
    }

    private static double segDist(Vec3 a, Vec3 b, Vec3 q) {
        Vec3 ab = b.subtract(a);
        double l2 = ab.lengthSqr();
        double t = l2 < 1e-6 ? 0 : Mth.clamp(q.subtract(a).dot(ab) / l2, 0, 1);
        return a.add(ab.scale(t)).distanceTo(q);
    }

    private Vec3 idleSpot(Head h) {
        double base = h.main * Math.PI * 2 / 7 + 0.3;
        double a = base + t * (h.child ? -0.03 : 0.022) + (h.child ? 0.55 : 0);
        double r = h.child ? 22 : 14;
        double y = (h.child ? 17.0 : 21.0) + 2.5 * Math.sin(t * 0.09 + h.idx * 1.7);
        return new Vec3(c.x + Math.cos(a) * r, c.y + y, c.z + Math.sin(a) * r);
    }

    private Vec3 bodyBase(Head h) {
        double a = h.main * Math.PI * 2 / 7 + 0.3;
        return new Vec3(c.x + Math.cos(a) * 4.4, c.y + 10.5, c.z + Math.sin(a) * 4.4);
    }

    private void glide(Head h, Vec3 want, double k) {
        h.pos = h.pos.add(want.subtract(h.pos).scale(k));
    }

    private void lookAt(Head h, Vec3 to, double k) {
        Vec3 d = to.subtract(h.pos);
        if (d.lengthSqr() < 1e-4) {
            return;
        }
        h.face = h.face.add(d.normalize().subtract(h.face).scale(k)).normalize();
    }

    // ----------------------------------------------------------------- bucle
    private void step() {
        if (ended) {
            return;
        }
        if (!casterOk() || lv.getServer() == null) {
            abort();
            return;
        }
        t++;
        phase = t < T_BROTE ? 0 : t < T_SPLIT ? 1 : t < T_VORTEX ? 2 : t < T_PRIM ? 3 : 4;
        if (t == 1) {
            spawnMain();
        }
        if (t == 2) {
            for (LivingEntity e : GambitSpells.enemies(lv, p, c, 9)) {
                e.setDeltaMovement(e.getDeltaMovement().add(0, 0.9, 0));
                e.hurtMarked = true;
            }
        }
        if (t == T_SPLIT) {
            split();
        }
        if (t >= T_BROTE && t < T_PRIM && t % 10 == 0) {
            ambient();
        }
        if (t >= T_VORTEX && t < T_PRIM + PRIM_RISE + PRIM_ROAR + 10) {
            vortex();
        }
        for (Head h : heads) {
            if (h != null && h.alive) {
                tickHead(h);
            }
        }
        tickRings();
        if (t >= T_PRIM) {
            if (!primordial()) {
                return;
            }
        }
        for (Head h : heads) {
            if (h != null && h.alive) {
                sendHead(h);
            }
        }
        if (t % 5 == 0) {
            sendBody();
        }
        if (t % 6 == 0 && t < T_PRIM) {
            sound(c, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 3.0f, 0.5f);
        }
        GambitSpells.later(1, this::step);
    }

    private void abort() {
        ended = true;
        for (Head h : heads) {
            removeHead(h);
        }
        GambitSpells.fx(lv, c, GambitFxPacket.HYDRA_BODY, c, Vec3.ZERO, 0, 0, -1, id);
    }

    private void spawnMain() {
        for (int i = 0; i < 7; i++) {
            Head h = new Head(i, c.add(0, 10.5, 0));
            h.cd = 6 + i * 3;
            heads[i] = h;
            sendHead(h);
        }
        sound(c, SoundEvents.ELDER_GUARDIAN_CURSE, 3.0f, 0.6f);
    }

    private void split() {
        for (int i = 0; i < 7; i++) {
            Head par = heads[i];
            if (par == null || !par.alive) {
                continue;
            }
            Head ch = new Head(i + 7, par.pos);
            ch.cd = 12 + i * 2;
            ch.face = par.face;
            heads[i + 7] = ch;
            sendHead(ch);
            par.roarTicks = 10;
        }
        sound(c, SoundEvents.ENDER_DRAGON_GROWL, 6.0f, 0.5f);
        sound(c, SoundEvents.GENERIC_SPLASH, 6.0f, 0.4f);
        MagicUtil.msg(p, "\u00A79\u00A7l\u00A1LAS CABEZAS SE PARTEN!");
    }

    // ----------------------------------------------------------------- marea creciente: presión sobre todo el campo
    private void ambient() {
        for (LivingEntity e : GambitSpells.enemies(lv, p, c, ZONE)) {
            hit(e, AMBIENT, false, "ambient");
            WaterSpells.soak(p, e, 60);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 24, 1, true, false, true));
        }
        if (t % 20 == 0) {
            for (ServerPlayer a : GambitSpells.allies(lv, p, c, ZONE + 10)) {
                a.heal(1.5f);
            }
        }
    }

    // ----------------------------------------------------------------- remolino: todos hacia el centro
    private void vortex() {
        double pull = Math.min(1.0, (t - T_VORTEX) / 20.0);
        for (LivingEntity e : GambitSpells.enemies(lv, p, c, ZONE + 8)) {
            double dx = c.x - e.getX();
            double dz = c.z - e.getZ();
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d < 0.5) {
                continue;
            }
            double sp = Math.min(0.85, 0.16 + 0.017 * d) * pull;
            double nx = dx / d;
            double nz = dz / d;
            double tx = -nz;
            double tz = nx;
            double swirl = 0.16 * pull;
            Vec3 m = e.getDeltaMovement();
            double vy = m.y;
            if (e.onGround()) {
                vy = 0.12;
            }
            if (d < 2.5) {
                sp = 0.02;
            }
            e.setDeltaMovement(m.x * 0.35 + nx * sp + tx * swirl, Math.min(0.3, vy), m.z * 0.35 + nz * sp + tz * swirl);
            e.hurtMarked = true;
            e.fallDistance = 0;
        }
    }

    // ----------------------------------------------------------------- cabezas
    private void tickHead(Head h) {
        h.flags = 0;
        if (h.roarTicks > 0) {
            h.roarTicks--;
            h.flags |= 1;
        }
        if (h.role == ROLE_GUARD) {
            h.flags |= 2;
        }
        if (t < T_BROTE) {
            double q = Mth.clamp((t - 1) / (double) (T_BROTE - 1), 0, 1);
            q = 1 - (1 - q) * (1 - q) * (1 - q);
            Vec3 want = idleSpot(h);
            h.pos = bodyBase(h).add(0, 1, 0).scale(1 - q).add(want.scale(q));
            lookAt(h, h.pos.add(0, 1, 0).add(h.pos.subtract(c.add(0, 8, 0)).scale(0.5)), 0.2);
            if (t >= T_BROTE - 10) {
                h.flags |= 1;
            }
            return;
        }
        if (t >= T_FUSE) {
            Vec3 base = bodyBase(h).add(0, -0.5, 0);
            glide(h, base, 0.22);
            lookAt(h, c.add(0, 40, 0), 0.2);
            if (t >= T_FUSE + 3) {
                removeHead(h);
            }
            return;
        }
        if (t >= T_VORTEX) {
            // se repliegan hacia el cuerpo dando vueltas
            h.flags |= 1;
            double a = h.idx * 0.9 + t * 0.2;
            Vec3 want = new Vec3(c.x + Math.cos(a) * 7, c.y + 14 + 2 * Math.sin(t * 0.3 + h.idx), c.z + Math.sin(a) * 7);
            glide(h, want, 0.12);
            lookAt(h, c.add(0, 5, 0), 0.2);
            releaseTarget(h);
            return;
        }
        switch (h.role) {
            case ROLE_BITER -> biter(h);
            case ROLE_BREATH -> breath(h);
            case ROLE_TORRENT -> torrent(h);
            default -> guard(h);
        }
    }

    private void releaseTarget(Head h) {
        if (h.target != null) {
            busy.remove(h.target.getUUID());
            h.target = null;
        }
    }

    private LivingEntity pick(Head h, boolean exclusive) {
        List<LivingEntity> list = GambitSpells.enemies(lv, p, c, ZONE);
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        for (LivingEntity e : list) {
            if (exclusive && busy.contains(e.getUUID())) {
                continue;
            }
            double d = e.position().distanceToSqr(h.pos) + Math.random() * 40 + bites.getOrDefault(e.getUUID(), 0) * 6000.0;
            if (d < bd) {
                bd = d;
                best = e;
            }
        }
        return best;
    }

    private void idle(Head h) {
        Vec3 want = idleSpot(h);
        glide(h, want, 0.09);
        Vec3 look = h.target != null ? h.target.position() : want.add(want.subtract(c.add(0, 12, 0)).scale(0.6));
        lookAt(h, look, 0.12);
    }

    // ----- Mordedoras
    private void biter(Head h) {
        switch (h.st) {
            case IDLE -> {
                idle(h);
                if (h.cd > 0) {
                    h.cd--;
                } else if (t % 3 == h.idx % 3) {
                    LivingEntity e = pick(h, true);
                    if (e != null) {
                        h.target = e;
                        busy.add(e.getUUID());
                        h.st = WIND;
                        h.sT = 0;
                    }
                }
            }
            case WIND -> {
                h.sT++;
                if (!valid(h)) {
                    break;
                }
                Vec3 tp = h.target.getEyePosition();
                Vec3 toC = new Vec3(c.x - tp.x, 0, c.z - tp.z);
                toC = toC.lengthSqr() < 1e-3 ? new Vec3(1, 0, 0) : toC.normalize();
                Vec3 want = tp.add(toC.scale(-8)).add(0, 12, 0);
                glide(h, want, 0.3);
                lookAt(h, tp, 0.35);
                h.flags |= 4;
                if (h.sT >= (h.child ? 8 : 11)) {
                    h.st = STRIKE;
                    h.sT = 0;
                    sound(h.pos, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.0f, 0.6f);
                }
            }
            case STRIKE -> {
                h.sT++;
                if (!valid(h)) {
                    break;
                }
                Vec3 tp = h.target.getEyePosition();
                Vec3 d = tp.subtract(h.pos);
                double dist = d.length();
                double step = h.child ? 4.4 : 3.8;
                if (dist <= step + 1.2 * h.scale) {
                    h.pos = tp.add(0, 0.4, 0);
                    bite(h);
                } else {
                    h.pos = h.pos.add(d.scale(step / dist));
                }
                lookAt(h, tp, 0.6);
                h.flags |= 8;
                if (h.sT > 16) {
                    h.st = RECOVER;
                    h.sT = 0;
                    releaseTarget(h);
                }
            }
            case CARRY -> {
                h.sT++;
                if (!valid(h)) {
                    break;
                }
                final int dur = h.child ? 26 : 34;
                double q = Mth.clamp(h.sT / (double) dur, 0, 1);
                double e = q * q * (3 - 2 * q);
                Vec3 arc = h.from.scale(1 - e).add(h.slamAt.scale(e)).add(0, 10.0 * Math.sin(q * Math.PI), 0);
                double sw = Math.sin(q * Math.PI * 2) * 2.2;
                Vec3 side = new Vec3(-(h.slamAt.z - h.from.z), 0, h.slamAt.x - h.from.x);
                side = side.lengthSqr() < 1e-3 ? new Vec3(1, 0, 0) : side.normalize();
                Vec3 next = arc.add(side.scale(sw));
                lookAt(h, next.add(next.subtract(h.pos).scale(3)), 0.5);
                h.pos = next;
                h.flags |= 8;
                LivingEntity e2 = h.target;
                Vec3 hold = h.pos.add(h.face.scale(1.5 * h.scale)).add(0, -e2.getBbHeight() * 0.55, 0);
                e2.setDeltaMovement(hold.subtract(e2.position()).scale(0.8));
                e2.hurtMarked = true;
                e2.fallDistance = 0;
                if (h.sT % 6 == 0) {
                    hit(e2, h.child ? DROWN_CHILD : DROWN, false, "drown");
                    WaterSpells.soak(p, e2, 100);
                    e2.setAirSupply(Math.max(-20, e2.getAirSupply() - 40));
                    lv.sendParticles(ParticleTypes.BUBBLE, e2.getX(), e2.getY() + e2.getBbHeight() * 0.6, e2.getZ(), 6, 0.3, 0.4, 0.3, 0.05);
                }
                if (h.sT >= dur) {
                    slam(h);
                }
            }
            default -> {
                h.sT++;
                idle(h);
                if (h.sT >= 8) {
                    h.st = IDLE;
                    h.cd = h.child ? 3 : 6;
                }
            }
        }
    }

    private boolean valid(Head h) {
        LivingEntity e = h.target;
        if (e == null || !e.isAlive() || e.level() != lv || e.position().distanceToSqr(c) > (ZONE + 14) * (ZONE + 14)) {
            releaseTarget(h);
            h.st = RECOVER;
            h.sT = 0;
            return false;
        }
        return true;
    }

    private void bite(Head h) {
        LivingEntity e = h.target;
        hit(e, h.child ? BITE_CHILD : BITE, false, "bite");
        bites.merge(e.getUUID(), 1, Integer::sum);
        WaterSpells.soak(p, e, 200);
        sound(e.position(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.0f, 0.5f);
        lv.sendParticles(ParticleTypes.SPLASH, e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(), 30, 0.5, 0.6, 0.5, 0.3);
        double a = Math.random() * Math.PI * 2;
        double r = 3 + Math.random() * 9;
        h.from = h.pos;
        h.slamAt = new Vec3(c.x + Math.cos(a) * r, c.y + 1.3, c.z + Math.sin(a) * r);
        h.st = CARRY;
        h.sT = 0;
    }

    private void slam(Head h) {
        LivingEntity e = h.target;
        Vec3 at = h.slamAt;
        float dmg = h.child ? SLAM_CHILD : SLAM;
        if (e != null && e.isAlive()) {
            hit(e, dmg, false, "slam");
            WaterSpells.soak(p, e, 200);
            Vec3 out = new Vec3(e.getX() - c.x, 0, e.getZ() - c.z);
            out = out.lengthSqr() < 1e-3 ? new Vec3(1, 0, 0) : out.normalize();
            e.setDeltaMovement(out.x * 0.5, 0.55, out.z * 0.5);
            e.hurtMarked = true;
        }
        float aoe = h.child ? 12f : 20f;
        for (LivingEntity o : GambitSpells.enemies(lv, p, at, 5.5)) {
            if (o != e) {
                hit(o, aoe, false, "slamAoe");
                WaterSpells.soak(p, o, 100);
                Vec3 kb = o.position().subtract(at);
                kb = kb.lengthSqr() < 1e-3 ? new Vec3(1, 0, 0) : kb.normalize();
                o.setDeltaMovement(kb.x * 0.9, 0.6, kb.z * 0.9);
                o.hurtMarked = true;
            }
        }
        lv.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.5, at.z, 80, 2.5, 0.8, 2.5, 0.5);
        lv.sendParticles(ParticleTypes.BUBBLE_POP, at.x, at.y + 0.5, at.z, 20, 2, 0.5, 2, 0.2);
        sound(at, SoundEvents.GENERIC_SPLASH, 3.0f, 0.5f);
        sound(at, SoundEvents.GENERIC_EXPLODE, 1.0f, 1.3f);
        releaseTarget(h);
        h.pos = at.add(0, 1.0, 0);
        h.st = RECOVER;
        h.sT = 0;
    }

    // ----- Aliento
    private void breath(Head h) {
        final float dmg = h.child ? BEAM_CHILD : BEAM;
        switch (h.st) {
            case IDLE -> {
                idle(h);
                if (h.cd > 0) {
                    h.cd--;
                } else if (t % 3 == h.idx % 3) {
                    LivingEntity e = pick(h, false);
                    if (e != null) {
                        h.target = e;
                        h.aim = e.position().add(0, e.getBbHeight() * 0.5, 0);
                        h.st = AIM;
                        h.sT = 0;
                    }
                }
            }
            case AIM -> {
                h.sT++;
                if (h.target == null || !h.target.isAlive()) {
                    h.target = null;
                    h.st = COOL;
                    h.sT = 0;
                    break;
                }
                Vec3 tp = h.target.position();
                Vec3 dir = new Vec3(tp.x - c.x, 0, tp.z - c.z);
                dir = dir.lengthSqr() < 1e-3 ? new Vec3(1, 0, 0) : dir.normalize();
                Vec3 want = new Vec3(c.x + dir.x * 16, c.y + 19, c.z + dir.z * 16);
                glide(h, want, 0.16);
                h.aim = h.aim.add(tp.add(0, 1, 0).subtract(h.aim).scale(0.3));
                lookAt(h, h.aim, 0.4);
                h.flags |= 4;
                if (h.sT >= 9) {
                    h.st = FIRE;
                    h.sT = 0;
                    sound(h.pos, SoundEvents.ELDER_GUARDIAN_AMBIENT, 3.0f, 0.5f);
                }
            }
            case FIRE -> {
                h.sT++;
                h.flags |= 4;
                if (h.target == null || !h.target.isAlive()) {
                    h.st = COOL;
                    h.sT = 0;
                    break;
                }
                Vec3 tp = h.target.position().add(0, 1, 0);
                h.aim = h.aim.add(tp.subtract(h.aim).scale(0.16));
                Vec3 to = h.aim.subtract(h.pos);
                Vec3 side = new Vec3(-to.z, 0, to.x);
                side = side.lengthSqr() < 1e-3 ? new Vec3(1, 0, 0) : side.normalize();
                Vec3 aim = h.aim.add(side.scale(Math.sin(h.sT * 0.33) * (h.child ? 4.5 : 6.0)));
                lookAt(h, aim, 0.5);
                Vec3 mouth = h.pos.add(h.face.scale(2.3 * h.scale));
                Vec3 end = mouth.add(aim.subtract(mouth).normalize().scale(Math.min(60, mouth.distanceTo(aim) + 8)));
                GambitSpells.fx(lv, c, GambitFxPacket.HYDRA_BEAM, mouth, end.subtract(mouth), h.child ? 1.7f : 2.6f, 1f, 3, (id << 5) | (h.idx + 1));
                if (h.sT % 4 == 0) {
                    for (LivingEntity e : GambitSpells.enemies(lv, p, c, ZONE + 10)) {
                        if (segDist(mouth, end, e.position().add(0, e.getBbHeight() * 0.5, 0)) <= (h.child ? 2.8 : 3.6)) {
                            hit(e, dmg, false, "beam");
                            WaterSpells.soak(p, e, 80);
                            e.setDeltaMovement(e.getDeltaMovement().add(0, 0.05, 0));
                            e.hurtMarked = true;
                        }
                    }
                    sound(end, SoundEvents.GENERIC_SPLASH, 1.5f, 0.7f);
                }
                lv.sendParticles(ParticleTypes.SPLASH, end.x, end.y, end.z, 6, 1.0, 0.4, 1.0, 0.3);
                if (h.sT >= (h.child ? 20 : 24)) {
                    h.st = COOL;
                    h.sT = 0;
                }
            }
            default -> {
                h.sT++;
                idle(h);
                if (h.sT >= (h.child ? 10 : 16)) {
                    h.st = IDLE;
                    h.cd = 2;
                    h.target = null;
                }
            }
        }
    }

    // ----- Torrente
    private void torrent(Head h) {
        switch (h.st) {
            case IDLE -> {
                idle(h);
                if (h.cd > 0) {
                    h.cd--;
                } else {
                    h.st = RISE;
                    h.sT = 0;
                }
            }
            case RISE -> {
                h.sT++;
                Vec3 want = new Vec3(c.x + Math.cos(h.idx) * 5, c.y + 36, c.z + Math.sin(h.idx) * 5);
                glide(h, want, 0.25);
                lookAt(h, h.pos.add(0, 10, 0), 0.4);
                if (h.sT >= 9) {
                    h.st = ROAR;
                    h.sT = 0;
                    sound(h.pos, SoundEvents.ENDER_DRAGON_GROWL, 5.0f, 0.55f);
                }
            }
            case ROAR -> {
                h.sT++;
                h.flags |= 1;
                h.pos = h.pos.add(0, 0.05 * Math.sin(h.sT), 0);
                if (h.sT >= 8) {
                    h.st = PLUNGE;
                    h.sT = 0;
                    double a = Math.random() * Math.PI * 2;
                    h.slamAt = new Vec3(c.x + Math.cos(a) * 6, c.y + 1.2, c.z + Math.sin(a) * 6);
                    h.from = h.pos;
                }
            }
            case PLUNGE -> {
                h.sT++;
                double q = Mth.clamp(h.sT / 4.0, 0, 1);
                h.pos = h.from.scale(1 - q * q).add(h.slamAt.add(0, 1.5, 0).scale(q * q));
                lookAt(h, h.slamAt, 0.8);
                h.flags |= 8;
                if (h.sT >= 4) {
                    float dmg = h.child ? RING_CHILD : RING;
                    rings.add(new Ring(h.slamAt, t, dmg));
                    GambitSpells.fx(lv, c, GambitFxPacket.HYDRA_SHOCK, h.slamAt, Vec3.ZERO, 1.9f, h.child ? 3.4f : 4.4f, 27, 60);
                    lv.sendParticles(ParticleTypes.SPLASH, h.slamAt.x, h.slamAt.y + 0.5, h.slamAt.z, 120, 4, 1, 4, 0.6);
                    sound(h.slamAt, SoundEvents.GENERIC_EXPLODE, 3.0f, 0.7f);
                    sound(h.slamAt, SoundEvents.GENERIC_SPLASH, 5.0f, 0.4f);
                    h.st = RECOVER;
                    h.sT = 0;
                }
            }
            default -> {
                h.sT++;
                idle(h);
                if (h.sT >= 8) {
                    h.st = IDLE;
                    h.cd = h.child ? 16 : 24;
                }
            }
        }
    }

    private void tickRings() {
        for (Iterator<Ring> it = rings.iterator(); it.hasNext(); ) {
            Ring r = it.next();
            double rad = 6 + 1.9 * (t - r.t0);
            if (rad > 56) {
                it.remove();
                continue;
            }
            for (LivingEntity e : GambitSpells.enemies(lv, p, r.o, Math.min(56, rad + 2))) {
                if (r.hit.contains(e.getUUID())) {
                    continue;
                }
                double dx = e.getX() - r.o.x;
                double dz = e.getZ() - r.o.z;
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= rad + 1.2 && e.getY() < r.o.y + 6.0) {
                    r.hit.add(e.getUUID());
                    hit(e, r.dmg, false, "ring");
                    WaterSpells.soak(p, e, 100);
                    Vec3 kb = d < 0.5 ? new Vec3(1, 0, 0) : new Vec3(dx / d, 0, dz / d);
                    e.setDeltaMovement(kb.x * 0.7, 0.55, kb.z * 0.7);
                    e.hurtMarked = true;
                }
            }
        }
    }

    // ----- Guardiana
    private void guard(Head h) {
        idle(h);
        int every = h.child ? 16 : 20;
        if (t % every == h.idx % every) {
            for (ServerPlayer a : GambitSpells.allies(lv, p, c, ZONE + 14)) {
                a.heal(h.child ? 1.5f : 2.5f);
                a.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 50, 0, true, false, true));
                a.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 80, 0, true, false, true));
                a.clearFire();
                lv.sendParticles(ParticleTypes.FALLING_WATER, a.getX(), a.getY() + 1.6, a.getZ(), 2, 0.5, 0.3, 0.5, 0);
            }
            sound(h.pos, SoundEvents.BEACON_AMBIENT, 2.0f, 1.2f);
        }
    }

    // ----------------------------------------------------------------- la Cabeza Primordial
    /** @return false si la ultimate ya terminó */
    private boolean primordial() {
        primT++;
        if (primT == 1) {
            primPos = c.add(0, 11.5, 0);
            sound(c, SoundEvents.ELDER_GUARDIAN_CURSE, 5.0f, 0.4f);
            sound(c, SoundEvents.ENDER_DRAGON_GROWL, 7.0f, 0.4f);
            MagicUtil.msg(p, "\u00A79\u00A7l\u00A1LA CABEZA PRIMORDIAL!");
        }
        Vec3 pos;
        float sc;
        int flags = 0;
        Vec3 face = new Vec3(0.2 * Math.cos(primT * 0.2), 0.95, 0.2 * Math.sin(primT * 0.2)).normalize();
        if (primT <= PRIM_RISE) {
            double q = primT / (double) PRIM_RISE;
            double e = 1 - (1 - q) * (1 - q) * (1 - q);
            pos = c.add(Math.cos(primT * 0.3) * 1.2 * (1 - q), 11.5 + (TOP - 11.5) * e, Math.sin(primT * 0.3) * 1.2 * (1 - q));
            sc = PRIM_SCALE * (0.35f + 0.65f * (float) e);
            if (primT % 4 == 0) {
                sound(pos, SoundEvents.GENERIC_SPLASH, 4.0f, 0.5f);
            }
        } else if (primT <= PRIM_RISE + PRIM_ROAR) {
            int r = primT - PRIM_RISE;
            pos = c.add(0, TOP + 0.6 * Math.sin(r * 0.5), 0);
            sc = PRIM_SCALE * (1f + 0.06f * Mth.sin(r * 0.9f));
            flags = 1;
            if (r == 1) {
                sound(pos, SoundEvents.ENDER_DRAGON_GROWL, 12.0f, 0.4f);
                sound(pos, SoundEvents.ELDER_GUARDIAN_CURSE, 6.0f, 0.4f);
                sound(pos, SoundEvents.LIGHTNING_BOLT_THUNDER, 8.0f, 0.6f);
            }
            if (r % 3 == 0) {
                lv.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y + 2, pos.z, 12, 3, 1.2, 3, 0.05);
            }
        } else {
            int d = primT - PRIM_RISE - PRIM_ROAR;
            if (d == 1) {
                primPos = c.add(0, TOP, 0);
            }
            double v = Math.min(3.8, 0.7 + 0.4 * d);
            double y = primPos.y - v;
            face = new Vec3(0, -1, 0);
            flags = 8;
            if (y <= c.y + 2.2 || d > 26) {
                sendPrim(c.add(0, 2.2, 0), face, flags, PRIM_SCALE);
                impact();
                return false;
            }
            primPos = new Vec3(c.x + Math.cos(d * 0.5) * 0.3, y, c.z + Math.sin(d * 0.5) * 0.3);
            pos = primPos;
            sc = PRIM_SCALE;
            if (d % 2 == 0) {
                sound(pos, SoundEvents.GENERIC_SPLASH, 4.0f, 0.5f);
            }
        }
        sendPrim(pos, face, flags, sc);
        return true;
    }

    private void sendPrim(Vec3 pos, Vec3 face, int flags, float sc) {
        GambitSpells.fx(lv, c, GambitFxPacket.HYDRA_HEAD, pos, face, flags, sc, 1, (id << 5) | 20);
    }

    // ----------------------------------------------------------------- el golpe final
    private void impact() {
        ended = true;
        for (Head h : heads) {
            removeHead(h);
        }
        GambitSpells.fx(lv, c, GambitFxPacket.HYDRA_HEAD, c, Vec3.ZERO, 0, PRIM_SCALE, -1, (id << 5) | 20);
        GambitSpells.fx(lv, c, GambitFxPacket.HYDRA_BODY, c, Vec3.ZERO, 4, 0, -1, id);
        sound(c, SoundEvents.GENERIC_EXPLODE, 10.0f, 0.5f);
        sound(c, SoundEvents.GENERIC_EXPLODE, 10.0f, 0.8f);
        sound(c, SoundEvents.LIGHTNING_BOLT_THUNDER, 10.0f, 0.5f);
        sound(c, SoundEvents.ELDER_GUARDIAN_DEATH, 5.0f, 0.5f);
        sound(c, SoundEvents.GENERIC_SPLASH, 10.0f, 0.4f);
        GambitSpells.fx(lv, c, GambitFxPacket.HYDRA_BLAST, c, Vec3.ZERO, (float) DOME_R, (float) TSUNAMI_R, 200, 0);
        lv.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 2, c.z, 4, 3.5, 0.5, 3.5, 0);
        lv.sendParticles(ParticleTypes.SPLASH, c.x, c.y + 1, c.z, 800, 12, 3, 12, 0.8);
        lv.sendParticles(ParticleTypes.BUBBLE_POP, c.x, c.y + 1, c.z, 260, 14, 4, 14, 0.3);

        for (LivingEntity e : GambitSpells.enemies(lv, p, c, BLAST_R)) {
            double dx = e.getX() - c.x;
            double dz = e.getZ() - c.z;
            double d = Math.sqrt(dx * dx + dz * dz);
            float dmg = BLAST * (float) (1.0 - 0.25 * Math.min(1.0, d / BLAST_R));
            if (d < 9) {
                dmg += CORE;
            }
            hit(e, dmg, true, "blast");
            WaterSpells.soak(p, e, WaterSpells.SOAK_TICKS * 3);
            Vec3 kb = d < 0.5 ? new Vec3(Math.random() - 0.5, 0, Math.random() - 0.5).normalize() : new Vec3(dx / d, 0, dz / d);
            double force = 2.2 * (1.0 - 0.5 * Math.min(1.0, d / BLAST_R));
            e.setDeltaMovement(kb.x * force, 0.9, kb.z * force);
            e.hurtMarked = true;
        }
        for (ServerPlayer a : GambitSpells.allies(lv, p, c, BLAST_R + 10)) {
            a.heal(30f);
            a.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 240, 1, true, false, true));
            a.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 2, true, false, true));
            a.clearFire();
            WaterSpells.soak(p, a, 200);
        }
        WaterCarve.carve(lv, c, 28, 12, 32, 38, 18);
        // tsunami: un muro que se abre desde el centro, dañando una vez a cada uno y barriendo lo blando
        final Set<UUID> wet = new HashSet<>();
        final int ticks = (int) ((TSUNAMI_R - 8) / 1.9);
        for (int i = 1; i <= ticks; i++) {
            final double r = 8 + 1.9 * i;
            GambitSpells.later(i, () -> {
                for (LivingEntity e : GambitSpells.enemies(lv, p, c, r + 3)) {
                    double dx = e.getX() - c.x;
                    double dz = e.getZ() - c.z;
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d <= r + 1.5 && wet.add(e.getUUID())) {
                        hit(e, TSUNAMI, true, "tsunami");
                        WaterSpells.soak(p, e, 300);
                        Vec3 kb = d < 0.5 ? new Vec3(1, 0, 0) : new Vec3(dx / d, 0, dz / d);
                        e.setDeltaMovement(kb.x * 1.6, 0.5, kb.z * 1.6);
                        e.hurtMarked = true;
                    }
                }
                if (ticksEven(r)) {
                    WaterCarve.sweep(lv, c, r, 4);
                }
            });
        }
        if (DEBUG) {
            GambitSpells.later(ticks + 6, () -> {
                for (Map.Entry<String, Float> en : dbg.entrySet()) {
                    System.out.println("[HydraDmg] " + en.getKey() + " = " + Math.round(en.getValue() * 10) / 10.0);
                }
                for (Map.Entry<UUID, float[]> en : ledger.entrySet()) {
                    System.out.println("[HydraDmg] total " + en.getKey() + " pre=" + Math.round(en.getValue()[0]) + " fin=" + Math.round(en.getValue()[1]) + " sum=" + Math.round(en.getValue()[0] + en.getValue()[1]));
                }
            });
        }
        // lluvia: moja a los enemigos y cura poco a poco a los aliados
        for (int i = 10; i <= 200; i += 10) {
            GambitSpells.later(i, () -> {
                for (LivingEntity e : GambitSpells.enemies(lv, p, c, DOME_R)) {
                    WaterSpells.soak(p, e, 60);
                }
                for (ServerPlayer a : GambitSpells.allies(lv, p, c, DOME_R)) {
                    a.heal(1.5f);
                }
            });
        }
    }

    private static boolean ticksEven(double r) {
        return ((int) Math.round((r - 8) / 1.9)) % 2 == 0;
    }
}
