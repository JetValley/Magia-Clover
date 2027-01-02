package com.jetvalley.magiaclover.magic.spells;

import com.jetvalley.magiaclover.magic.DebugTune;
import com.jetvalley.magiaclover.magic.MagicUtil;
import com.jetvalley.magiaclover.magic.king.BlockDestroyer;
import com.jetvalley.magiaclover.network.GambitFxPacket;
import net.minecraft.core.BlockPos;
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
import java.util.Iterator;
import java.util.List;

/**
 * Ultimate de Agua: Dragón de Tormenta Marina. Brota de un círculo de invocación, y durante unos segundos lo diriges con
 * la mirada: quien toca su cabeza es arrastrado por dentro de la corriente y se ahoga un poco. Después sube, ruge y se
 * deja caer de golpe; al chocar revienta en una cúpula de agua que deja un cráter con agua y una lluvia ligera.
 * <p>
 * Daño total calibrado con las ultimates de Rey Maldito (430 a 525) y Godspeed (~477): un enemigo arrastrado recibe
 * unos 460 (arrastre, ahogo, golpe y explosión) y uno que solo queda en la zona de la explosión unos 200 a 290.
 */
final class StormDragon {
    private static final int RISE = 0;
    private static final int STEER = 1;
    private static final int CLIMB = 2;
    private static final int ROAR = 3;
    private static final int DIVE = 4;

    private static final int RISE_TICKS = 32;
    private static final int STEER_TICKS = 80;
    private static final int CLIMB_TICKS = 30;
    private static final int ROAR_TICKS = 14;
    private static final double TOP = 30.0;
    /** Tamaño del dragón en pantalla (cuerpo, cabeza y largo). */
    private static final float SCALE = 1.8f;

    private static final float GRAB_DMG = 6f;
    private static final float DROWN_DMG = 4.5f;
    private static final float SLAM_DMG = 70f;
    private static final float BLAST_DMG = 290f;
    private static final double BLAST_R = 38;
    private static final double DOME_R = 34;

    private static final class Cap {
        final LivingEntity e;
        final int slot;

        Cap(LivingEntity e, int slot) {
            this.e = e;
            this.slot = slot;
        }
    }

    private final ServerPlayer p;
    private final ServerLevel lv;
    private final int id = (int) (System.nanoTime() & 0x3fffffff);
    private final Vec3 c0;
    private final List<Vec3> trail = new ArrayList<>();
    private final List<Cap> caps = new ArrayList<>();
    private int phase = RISE;
    private int t;
    private int pt;
    private Vec3 head;
    private Vec3 dir = new Vec3(0, 1, 0);
    private Vec3 impact;
    private Vec3 climbFrom;

    private StormDragon(ServerPlayer p, Vec3 c0) {
        this.p = p;
        this.lv = p.serverLevel();
        this.c0 = c0;
        this.head = c0.add(0, 0.3, 0);
    }

    static void start(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        Vec3 lk = p.getLookAngle();
        Vec3 flat = new Vec3(lk.x, 0, lk.z);
        flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 c0 = GambitSpells.ground(lv, p.position().add(flat.scale(15)));
        StormDragon d = new StormDragon(p, c0);
        MagicUtil.msg(p, "\u00A79\u00A7l\u00A1DRAG\u00D3N DE TORMENTA MARINA!");
        lv.playSound(null, c0.x, c0.y, c0.z, SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 2.0f, 0.6f);
        lv.playSound(null, c0.x, c0.y, c0.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 3.0f, 0.4f);
        lv.playSound(null, c0.x, c0.y, c0.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 4.0f, 0.5f);
        d.trail.add(d.head);
        d.send();
        GambitSpells.later(1, d::step);
    }

    private void send() {
        GambitSpells.fx(lv, head, GambitFxPacket.WATER_HEAD, head, dir, phase, SCALE, 0, id);
    }

    private boolean casterOk() {
        return p.isAlive() && !p.hasDisconnected() && p.level() == lv;
    }

    private void step() {
        t++;
        switch (phase) {
            case RISE -> rise();
            case STEER -> steer();
            case CLIMB -> climb();
            case ROAR -> roar();
            default -> dive();
        }
        if (phase == -1) {
            return;
        }
        trail.add(head);
        if (trail.size() > 260) {
            trail.remove(0);
        }
        carry();
        send();
        GambitSpells.later(1, this::step);
    }

    private void goTo(int ph) {
        phase = ph;
        pt = 0;
    }

    private void move(Vec3 next) {
        Vec3 d = next.subtract(head);
        if (d.lengthSqr() > 1e-5) {
            dir = d.normalize();
        }
        head = next;
    }

    // ------------------------------------------------------------------ 1. brota del círculo
    private void rise() {
        pt++;
        double q = pt / (double) RISE_TICKS;
        double ang = pt * 0.27;
        move(c0.add(Math.cos(ang) * 3.5, 0.3 + (TOP - 2.0) * WaterEase.ease(q), Math.sin(ang) * 3.5));
        if (pt % 4 == 0) {
            lv.playSound(null, head.x, head.y, head.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 2.5f, 0.6f + (float) Math.random() * 0.3f);
        }
        // la gente cercana al círculo sale despedida
        if (pt == 2) {
            for (LivingEntity e : GambitSpells.enemies(lv, p, c0, 6)) {
                e.setDeltaMovement(e.getDeltaMovement().add(0, 0.8, 0));
                e.hurtMarked = true;
            }
        }
        if (pt >= RISE_TICKS) {
            goTo(STEER);
        }
    }

    // ------------------------------------------------------------------ 2. lo diriges con la mirada
    private void steer() {
        pt++;
        if (!casterOk() || pt > STEER_TICKS) {
            enterClimb();
            return;
        }
        Vec3 aim;
        if (DebugTune.V[14] >= 1.5f) {
            double a = pt * 0.07;
            aim = c0.add(Math.cos(a) * 20, 0, Math.sin(a) * 20);
        } else if (DebugTune.V[14] >= 0.5f) {
            aim = p.position().add(0, 1, 0);
        } else {
            aim = MagicUtil.trace(p, p.getLookAngle(), 64).end();
        }
        Vec3 want = aim.add(0, 1.4, 0);
        Vec3 off = want.subtract(p.position());
        if (off.length() > 58) {
            want = p.position().add(off.normalize().scale(58));
        }
        double minY = GambitSpells.ground(lv, want).y + 3.0;
        if (want.y < minY) {
            want = new Vec3(want.x, minY, want.z);
        }
        Vec3 to = want.subtract(head);
        if (to.lengthSqr() > 0.01) {
            dir = dir.add(to.normalize().subtract(dir).scale(0.16)).normalize();
        }
        Vec3 next = head.add(dir.scale(1.2));
        if (lv.getBlockState(BlockPos.containing(next)).isSolid()) {
            next = next.add(0, 1.0, 0);
            dir = new Vec3(dir.x, Math.max(dir.y, 0.3), dir.z).normalize();
        }
        move(next);
        if (pt % 5 == 0) {
            lv.playSound(null, head.x, head.y, head.z, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.PLAYERS, 3.0f, 0.7f);
        }
        // quien toca la cabeza queda dentro de la corriente
        if (caps.size() < 30) {
            for (LivingEntity e : GambitSpells.enemies(lv, p, head, 6.5)) {
                boolean has = false;
                for (Cap c : caps) {
                    if (c.e == e) {
                        has = true;
                        break;
                    }
                }
                if (!has) {
                    caps.add(new Cap(e, caps.size()));
                    GambitSpells.hurt(p, e, GRAB_DMG);
                    WaterSpells.soak(p, e, 200);
                    lv.sendParticles(ParticleTypes.SPLASH, e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(), 30, 0.5, 0.6, 0.5, 0.3);
                    lv.playSound(null, e.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1.2f, 0.7f);
                }
            }
        }
    }

    // ------------------------------------------------------------------ 3. sube con lo que atrapó
    private void enterClimb() {
        Vec3 g = GambitSpells.ground(lv, head);
        if (g.y >= head.y - 0.5 && g.y > head.y + 3) {
            g = new Vec3(head.x, head.y - 2, head.z);
        }
        impact = new Vec3(head.x, g.y, head.z);
        climbFrom = head;
        goTo(CLIMB);
    }

    private void climb() {
        pt++;
        double q = Math.min(1.0, pt / (double) CLIMB_TICKS);
        double e = q * q * (3 - 2 * q);
        double a = q * 7.0;
        Vec3 spiral = impact.add(Math.cos(a) * 4.5 * (1 - q), TOP * WaterEase.ease(q), Math.sin(a) * 4.5 * (1 - q));
        move(climbFrom.scale(1 - e).add(spiral.scale(e)));
        if (pt >= CLIMB_TICKS) {
            goTo(ROAR);
            lv.playSound(null, impact.x, impact.y + TOP, impact.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 10.0f, 0.5f);
            lv.playSound(null, impact.x, impact.y + TOP, impact.z, SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 5.0f, 0.5f);
            lv.playSound(null, impact.x, impact.y + TOP, impact.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 6.0f, 0.7f);
        }
    }

    // ------------------------------------------------------------------ 4. ruge
    private void roar() {
        pt++;
        head = impact.add(0, TOP + 0.6 * Math.sin(pt * 0.5), 0);
        dir = new Vec3(0.25 * Math.cos(pt * 0.3), 0.95, 0.25 * Math.sin(pt * 0.3)).normalize();
        if (pt % 3 == 0) {
            lv.sendParticles(ParticleTypes.CLOUD, head.x, head.y + 1, head.z, 10, 1.2, 0.6, 1.2, 0.05);
        }
        if (pt >= ROAR_TICKS) {
            goTo(DIVE);
        }
    }

    // ------------------------------------------------------------------ 5. se deja caer
    private void dive() {
        pt++;
        double v = Math.min(3.6, 0.7 + 0.36 * pt);
        double a = pt * 0.5;
        Vec3 next = new Vec3(impact.x + Math.cos(a) * 0.4, head.y - v, impact.z + Math.sin(a) * 0.4);
        if (next.y <= impact.y + 1.5 || pt > 26) {
            head = new Vec3(impact.x, impact.y + 1.0, impact.z);
            dir = new Vec3(0, -1, 0);
            trail.add(head);
            carry();
            GambitSpells.fx(lv, head, GambitFxPacket.WATER_HEAD, head, dir, DIVE, SCALE, -1, id);
            phase = -1;
            blast();
            return;
        }
        move(next);
        if (pt % 2 == 0) {
            lv.playSound(null, head.x, head.y, head.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 3.0f, 0.5f);
        }
    }

    // ------------------------------------------------------------------ los atrapados van por dentro de la corriente
    private void carry() {
        int n = trail.size();
        for (Iterator<Cap> it = caps.iterator(); it.hasNext(); ) {
            Cap c = it.next();
            LivingEntity e = c.e;
            if (!e.isAlive() || e.level() != lv) {
                it.remove();
                continue;
            }
            int idx = Math.max(0, n - 1 - (4 + c.slot * 2));
            Vec3 q = trail.get(idx);
            double a = t * 0.55 + c.slot * 1.9;
            Vec3 target = q.add(Math.cos(a) * 1.5, -e.getBbHeight() * 0.5 + Math.sin(a * 0.7) * 0.6, Math.sin(a) * 1.5);
            e.setDeltaMovement(target.subtract(e.position()).scale(0.75));
            e.hurtMarked = true;
            e.fallDistance = 0;
            if (t % 8 == 0) {
                GambitSpells.hurt(p, e, DROWN_DMG);
                WaterSpells.soak(p, e, 100);
                e.setAirSupply(Math.max(-20, e.getAirSupply() - 40));
                lv.sendParticles(ParticleTypes.BUBBLE, e.getX(), e.getY() + e.getBbHeight() * 0.6, e.getZ(), 6, 0.3, 0.4, 0.3, 0.05);
            }
        }
    }

    // ------------------------------------------------------------------ 6. el golpe
    private void blast() {
        Vec3 c = impact;
        lv.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 8.0f, 0.5f);
        lv.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 8.0f, 0.8f);
        lv.playSound(null, c.x, c.y, c.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 8.0f, 0.5f);
        lv.playSound(null, c.x, c.y, c.z, SoundEvents.ELDER_GUARDIAN_DEATH, SoundSource.PLAYERS, 4.0f, 0.5f);
        lv.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 8.0f, 0.4f);
        GambitSpells.fx(lv, c, GambitFxPacket.WATER_BLAST, c, Vec3.ZERO, (float) DOME_R, 0, 190, 0);
        lv.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 2, c.z, 3, 2.5, 0.5, 2.5, 0);
        lv.sendParticles(ParticleTypes.SPLASH, c.x, c.y + 1, c.z, 600, 9, 2.5, 9, 0.7);
        lv.sendParticles(ParticleTypes.BUBBLE_POP, c.x, c.y + 1, c.z, 200, 10, 3, 10, 0.3);

        java.util.Set<LivingEntity> grabbed = new java.util.HashSet<>();
        for (Cap cp : caps) {
            grabbed.add(cp.e);
        }
        for (LivingEntity e : GambitSpells.enemies(lv, p, c, BLAST_R)) {
            double dx = e.getX() - c.x;
            double dz = e.getZ() - c.z;
            double d = Math.sqrt(dx * dx + dz * dz);
            float dmg = BLAST_DMG * (float) (1.0 - 0.3 * Math.min(1.0, d / BLAST_R));
            boolean held = grabbed.contains(e);
            if (held) {
                dmg += SLAM_DMG;
            }
            GambitSpells.hurt(p, e, dmg);
            WaterSpells.soak(p, e, WaterSpells.SOAK_TICKS * 3);
            Vec3 kb = d < 0.5 ? new Vec3(Math.random() - 0.5, 0, Math.random() - 0.5).normalize() : new Vec3(dx / d, 0, dz / d);
            double force = held ? 1.0 : 2.4 * (1.0 - 0.6 * Math.min(1.0, d / BLAST_R));
            e.setDeltaMovement(kb.x * force, held ? 0.7 : 0.9, kb.z * force);
            e.hurtMarked = true;
        }
        caps.clear();
        for (ServerPlayer a : GambitSpells.allies(lv, p, c, BLAST_R)) {
            a.heal(20f);
            a.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1, true, false, true));
            a.clearFire();
            WaterSpells.soak(p, a, 200);
        }
        carve();
        // lluvia: sigue mojando a los enemigos y curando poco a poco a los aliados
        for (int i = 10; i <= 190; i += 10) {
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

    /** Cráter con agua en el fondo: ver {@link WaterCarve#carve}. */
    private void carve() {
        WaterCarve.carve(lv, impact, 22, 10, 26, 30, 14);
    }

    /** Aceleración suave 0..1 (como WaterMesh.ease en el cliente). */
    private static final class WaterEase {
        static double ease(double x) {
            x = Mth.clamp(x, 0.0, 1.0);
            return 1.0 - (1.0 - x) * (1.0 - x) * (1.0 - x);
        }
    }
}
