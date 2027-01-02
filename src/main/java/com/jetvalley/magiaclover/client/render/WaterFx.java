package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.DebugTune;
import com.jetvalley.magiaclover.network.GambitFxPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Efectos del libro de Agua. Todo el agua es geometría 3D con texturas de corriente que se desplazan (nada de polvo):
 * lanza, esfera, ola, cúpula de rocío, remolino, salpicaduras, aura del secreto y, en {@link WaterDragonFx}, el dragón
 * dirigible de la ultimate con su explosión. También conserva el sprite del Dragón de la Marea (libro de Marea).
 */
public final class WaterFx {
    private static final ResourceLocation DRAGON = new ResourceLocation(MagiaClover.MODID, "textures/fx/dragon_agua.png");
    private static final float ASPECT = 523f / 545f;

    // ------------------------------------------------------------------ base
    abstract static class Fx {
        int age;
        int life;
        Vec3 pos = Vec3.ZERO;

        void tick(ClientLevel lv) {
        }

        abstract void render(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float pt);

        final float time(float pt) {
            float f = DebugTune.V[13];
            return f >= 0 ? f : age + pt;
        }
    }

    private static final List<Fx> FX = new ArrayList<>();

    // ------------------------------------------------------------------ sprite del Dragón de la Marea (libro de Marea)
    private static final class Sprite {
        Vec3 c;
        int age;
        int life;
        boolean big;
    }

    private static final List<Sprite> SPRITES = new ArrayList<>();

    public static void spawn(GambitFxPacket p) {
        switch (p.kind) {
            case GambitFxPacket.DRAGON -> {
                Sprite d = new Sprite();
                d.c = new Vec3(p.x, p.y, p.z);
                d.life = Math.max(20, p.life);
                d.big = p.extra == 1;
                SPRITES.add(d);
            }
            case GambitFxPacket.WATER_LANCE -> FX.add(new Lance(p));
            case GambitFxPacket.WATER_SPHERE -> FX.add(new Sphere(p));
            case GambitFxPacket.WATER_WAVE -> FX.add(new Wave(p));
            case GambitFxPacket.WATER_DOME -> FX.add(new Dome(p));
            case GambitFxPacket.WATER_WHIRL -> FX.add(new Whirl(p));
            case GambitFxPacket.WATER_SPLASH -> FX.add(new Splash(p));
            case GambitFxPacket.WATER_AURA -> FX.add(new Aura(p));
            case GambitFxPacket.WATER_HEAD -> WaterDragonFx.head(p, FX);
            case GambitFxPacket.WATER_BLAST -> FX.add(new WaterDragonFx.Blast(p));
            case GambitFxPacket.TIDE_BREATH -> TideFx.breath(p, FX);
            case GambitFxPacket.TIDE_ORB -> TideFx.orb(p, FX);
            case GambitFxPacket.TIDE_CROWN -> TideFx.crown(p, FX);
            case GambitFxPacket.TIDE_SCALES -> TideFx.scales(p, FX);
            case GambitFxPacket.HYDRA_BODY -> HydraFx.body(p, FX);
            case GambitFxPacket.HYDRA_HEAD -> HydraFx.head(p, FX);
            case GambitFxPacket.HYDRA_BEAM -> TideFx.fixedBeam(p, FX);
            case GambitFxPacket.HYDRA_SHOCK -> HydraFx.shock(p, FX);
            case GambitFxPacket.HYDRA_BLAST -> HydraFx.blast(p, FX);
            default -> {
            }
        }
    }

    public static void clear() {
        SPRITES.clear();
        FX.clear();
    }

    /** Misma trayectoria que el servidor (TideSpells.dragon). */
    static Vec3 head(Sprite d, double k) {
        double prog = Mth.clamp(k / d.life, 0, 1);
        if (d.big) {
            double th = k * 0.07;
            double r = 7 + 11 * Math.sin(prog * Math.PI);
            return new Vec3(d.c.x + Math.cos(th) * r, d.c.y + 8.5 + 3.5 * Math.sin(k * 0.17), d.c.z + Math.sin(th) * r);
        }
        double th = k * 0.085;
        double r = 5 + 8 * Math.sin(prog * Math.PI);
        return new Vec3(d.c.x + Math.cos(th) * r, d.c.y + 6.5 + 3.0 * Math.sin(k * 0.19), d.c.z + Math.sin(th) * r);
    }

    public static void tick() {
        ClientLevel lv = Minecraft.getInstance().level;
        if (lv == null) {
            SPRITES.clear();
            FX.clear();
            return;
        }
        for (var it = SPRITES.iterator(); it.hasNext(); ) {
            Sprite d = it.next();
            d.age++;
            if (d.age > d.life + 16) {
                it.remove();
                continue;
            }
            Vec3 h = head(d, Math.min(d.age, d.life));
            if (d.age % 2 == 0 && d.age < d.life) {
                for (int i = 0; i < 6; i++) {
                    lv.addParticle(ParticleTypes.SPLASH, h.x + (Math.random() - 0.5) * 7, h.y + (Math.random() - 0.5) * 6, h.z + (Math.random() - 0.5) * 7, 0, 0.05, 0);
                }
                lv.addParticle(ParticleTypes.FALLING_WATER, h.x + (Math.random() - 0.5) * 6, h.y - 2, h.z + (Math.random() - 0.5) * 6, 0, 0, 0);
            }
        }
        boolean frozen = DebugTune.V[13] >= 0;
        for (var it = FX.iterator(); it.hasNext(); ) {
            Fx f = it.next();
            if (!frozen) {
                f.age++;
            }
            f.tick(lv);
            if (f.age > f.life && !frozen) {
                it.remove();
            }
        }
    }

    public static void render(PoseStack ps, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        renderSprites(ps, buffers, cam, partial);
        for (Fx f : FX) {
            if (f.pos.distanceToSqr(cam) > 260 * 260) {
                continue;
            }
            f.render(ps, buffers, cam, partial);
        }
    }

    private static void renderSprites(PoseStack ps, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        if (SPRITES.isEmpty()) {
            return;
        }
        Matrix4f m = ps.last().pose();
        for (Sprite d : SPRITES) {
            float t = d.age + partial;
            float fade = Mth.clamp(t / 12f, 0f, 1f) * Mth.clamp((d.life + 16 - t) / 16f, 0f, 1f);
            // tres copias: la principal y dos ecos que la siguen
            for (int e = 2; e >= 0; e--) {
                double k = Math.max(0, Math.min(t, d.life) - e * 7);
                Vec3 p = head(d, k);
                Vec3 v = head(d, k + 1).subtract(head(d, k - 1));
                Vec3 look = p.subtract(cam).normalize();
                Vec3 right = look.cross(new Vec3(0, 1, 0));
                if (right.lengthSqr() < 1e-4) {
                    continue;
                }
                right = right.normalize();
                Vec3 up = right.cross(look).normalize();
                boolean flip = v.dot(right) < 0;
                float w = (e == 0 ? 9.5f : 8.2f - e * 0.6f) * (d.big ? 1.55f : 1f);
                float h = w * ASPECT;
                double dist = p.distanceTo(cam);
                float near = (float) Mth.clamp((dist - w * 0.55) / (w * 0.6), 0, 1);
                int a = (int) (255 * fade * near * (e == 0 ? 0.95f : 0.30f - e * 0.07f));
                if (a <= 2) {
                    continue;
                }
                float u0 = flip ? 1f : 0f;
                float u1 = flip ? 0f : 1f;
                Vec3 r = right.scale(w);
                Vec3 u = up.scale(h);
                Vec3 c = p.add(up.scale(-h * 0.05));
                VertexConsumer vc = buffers.getBuffer(FxRenderTypes.translucent(DRAGON));
                GambitFx.quad(vc, m, cam, c.subtract(r).subtract(u), c.add(r).subtract(u), c.add(r).add(u), c.subtract(r).add(u), u0, 0f, u1, 1f, d.big ? 190 : 255, d.big ? 255 : 255, 255, a);
                if (e == 0) {
                    VertexConsumer vg = buffers.getBuffer(FxRenderTypes.additive(DRAGON));
                    Vec3 r2 = r.scale(1.05);
                    Vec3 u2 = u.scale(1.05);
                    GambitFx.quad(vg, m, cam, c.subtract(r2).subtract(u2), c.add(r2).subtract(u2), c.add(r2).add(u2), c.subtract(r2).add(u2), u0, 0f, u1, 1f, d.big ? 90 : 120, d.big ? 255 : 200, 255, (int) (a * (d.big ? 0.7f : 0.45f)));
                }
            }
        }
    }

    // ------------------------------------------------------------------ utilidades
    static void basis(Vec3 d, Vector3f n, Vector3f b) {
        Vector3f dd = new Vector3f((float) d.x, (float) d.y, (float) d.z);
        Vector3f ref = Math.abs(dd.y) > 0.95f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        dd.cross(ref, n);
        n.normalize();
        dd.cross(n, b);
        b.normalize();
    }

    static float groundY(ClientLevel lv, double x, double yRef, double z) {
        int bx = Mth.floor(x);
        int bz = Mth.floor(z);
        int top = Mth.floor(yRef) + 3;
        for (int y = top; y >= top - 11; y--) {
            BlockPos bp = new BlockPos(bx, y, bz);
            if (!lv.getBlockState(bp).getCollisionShape(lv, bp).isEmpty()) {
                return y + 1.0f;
            }
        }
        return (float) yRef;
    }

    static void pop(PoseStack ps, Vec3 o, Vec3 cam) {
        ps.pushPose();
        ps.translate(o.x - cam.x, o.y - cam.y, o.z - cam.z);
    }

    // ================================================================== 1. LANZA DE AGUA
    private static final class Lance extends Fx {
        static final float SPEED = 2.6f;
        static final float L = 4.8f;
        final Vec3 from;
        final Vec3 dir;
        final Vec3 end;
        final float len;
        final float tEnd;
        final float sc;

        Lance(GambitFxPacket p) {
            sc = p.a > 0 ? p.a : 1f;
            from = new Vec3(p.x, p.y, p.z);
            Vec3 d = new Vec3(p.dx, p.dy, p.dz);
            len = (float) Math.max(0.5, d.length());
            dir = d.scale(1.0 / Math.max(1e-4, d.length()));
            end = from.add(dir.scale(len));
            tEnd = len / SPEED;
            life = (int) tEnd + 10;
            pos = from.add(dir.scale(len * 0.5));
        }

        @Override
        void tick(ClientLevel lv) {
            float h = Math.min(age * SPEED, len);
            if (age * SPEED <= len + 1) {
                Vec3 q = from.add(dir.scale(h));
                for (int i = 0; i < 2; i++) {
                    lv.addParticle(ParticleTypes.SPLASH, q.x + (Math.random() - 0.5) * 0.5, q.y + (Math.random() - 0.5) * 0.5, q.z + (Math.random() - 0.5) * 0.5, 0, 0.05, 0);
                }
                lv.addParticle(ParticleTypes.BUBBLE_POP, q.x, q.y, q.z, 0, 0, 0);
            }
            if (age == (int) tEnd + 1) {
                for (int i = 0; i < 16; i++) {
                    lv.addParticle(ParticleTypes.SPLASH, end.x + (Math.random() - 0.5) * 1.4, end.y + Math.random() * 0.8, end.z + (Math.random() - 0.5) * 1.4,
                            (Math.random() - 0.5) * 0.3, 0.25 + Math.random() * 0.2, (Math.random() - 0.5) * 0.3);
                }
            }
        }

        @Override
        void render(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
            float t = time(pt);
            float head = Math.min(t * SPEED, len);
            float tail = t * SPEED <= len ? Math.max(0, head - L * sc) : head - L * sc * (1f - Mth.clamp((t - tEnd) / 5f, 0f, 1f));
            float cur = head - tail;
            Vector3f n = new Vector3f();
            Vector3f b = new Vector3f();
            basis(dir, n, b);
            Vector3f d = new Vector3f((float) dir.x, (float) dir.y, (float) dir.z);
            pop(ps, from, cam);
            Matrix4f m = ps.last().pose();
            if (cur > 0.15f) {
                final float fcur = cur;
                final float ftail = tail;
                WaterMesh.PathFn center = (s, out) -> {
                    float sway = (float) Math.pow(1f - s, 1.6);
                    float sx = 0.17f * sway * Mth.sin(s * 7f - t * 0.7f);
                    float sy = 0.13f * sway * Mth.cos(s * 6f - t * 0.6f);
                    float dd = ftail + s * fcur;
                    out.set(d.x * dd + n.x * sx + b.x * sy, d.y * dd + n.y * sx + b.y * sy, d.z * dd + n.z * sx + b.z * sy);
                };
                final float grow = Mth.clamp(fcur / (3.0f * sc), 0.25f, 1f);
                WaterMesh.RadFn rad = s -> {
                    float g = (float) Math.pow(WaterMesh.smooth(Mth.clamp(s / 0.5f, 0f, 1f)), 0.8);
                    float tip = s > 0.62f ? (float) Math.pow(Math.max(0.0, 1.0 - Math.pow((s - 0.62f) / 0.38f, 1.25)), 0.85) : 1f;
                    return 0.26f * sc * grow * g * tip * (1f + 0.12f * Mth.sin(s * 9f - t * 0.6f));
                };
                WaterMesh.Frames fr = new WaterMesh.Frames(center, 30);
                WaterMesh.tube(WaterMesh.trans(buf, WaterMesh.FLOW), m, fr, rad, 16, 30, 2, 2.2f, t * 1.7f, 1.2f, 0.78f, 0.93f, 1f, 0.9f, 0.18f);
                WaterMesh.tube(WaterMesh.trans(buf, WaterMesh.FLOW), m, fr, s -> rad.at(s) * 0.62f, 10, 20, 2, 1.6f, t * 2.6f, -1.6f, 0.25f, 0.5f, 0.95f, 0.55f, 0.0f);
                WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, fr, s -> rad.at(s) * 1.6f + 0.02f, 12, 20, 2, 1.4f, t * 2.2f, 1.6f, 0.35f, 0.65f, 1f, 0.24f, 0.2f);
                // cintas de espuma en hélice
                for (int j = 0; j < 3; j++) {
                    final float ph = j * WaterMesh.TAU / 3f;
                    WaterMesh.PathFn helix = (s, out) -> {
                        center.at(s, out);
                        float rr = rad.at(s) * 1.22f + 0.02f;
                        float ang = s * WaterMesh.TAU * 2.2f + t * 0.95f + ph;
                        float c = Mth.cos(ang) * rr;
                        float sn = Mth.sin(ang) * rr;
                        out.add(n.x * c + b.x * sn, n.y * c + b.y * sn, n.z * c + b.z * sn);
                    };
                    WaterMesh.Frames hf = new WaterMesh.Frames(helix, 44);
                    WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, hf, s -> 0.05f * grow * (0.4f + 0.6f * Mth.sin(s * 3.14159f)), 5, 44, 1, 6f, t * 3f, 0f, 0.9f, 0.97f, 1f, 0.95f, 0.3f);
                }
            }
            // estela que deja en el aire
            if (tail > 0.6f) {
                final float ft = tail;
                float wakeFade = 1f - Mth.clamp((t - tEnd) / 8f, 0f, 1f);
                WaterMesh.PathFn wake = (s, out) -> {
                    float dd = s * ft;
                    float w = 0.14f * Mth.sin(s * 11f - t * 0.5f) * s;
                    out.set(d.x * dd + n.x * w, d.y * dd + n.y * w, d.z * dd + n.z * w);
                };
                WaterMesh.Frames wf = new WaterMesh.Frames(wake, 24);
                WaterMesh.tube(WaterMesh.trans(buf, WaterMesh.FLOW), m, wf, s -> 0.045f + 0.11f * s, 6, 24, 1, Math.max(1f, ft / 2.5f), t * 2.4f, 0f, 0.75f, 0.92f, 1f, 0.55f * wakeFade, 0.1f);
            }
            ps.popPose();
            if (t > tEnd) {
                float k = (t - tEnd) / 9f;
                if (k < 1f) {
                    pop(ps, end, cam);
                    Matrix4f m2 = ps.last().pose();
                    WaterMesh.crown(WaterMesh.trans(buf, WaterMesh.FLOW), m2, 2.3f, 1.7f, k, t, 0.85f, 0.96f, 1f, 0.85f);
                    WaterMesh.crown(WaterMesh.add(buf, WaterMesh.FLOW), m2, 1.4f, 1.1f, Mth.clamp(k * 1.3f, 0f, 1f), t + 5f, 0.6f, 0.85f, 1f, 0.4f);
                    ps.popPose();
                }
            }
        }
    }

    // ================================================================== 2. ESFERA ACUÁTICA
    private static final class Sphere extends Fx {
        final int id;
        final float rad;
        Vec3 last;

        Sphere(GambitFxPacket p) {
            id = p.extra;
            rad = p.a;
            life = Math.max(10, p.life);
            last = new Vec3(p.x, p.y, p.z);
            pos = last;
        }

        @Override
        void tick(ClientLevel lv) {
            Entity e = lv.getEntity(id);
            if (e != null) {
                last = new Vec3(e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ());
                pos = last;
            }
            if (age % 4 == 0 && age < life - 4) {
                lv.addParticle(ParticleTypes.BUBBLE, last.x + (Math.random() - 0.5) * rad, last.y + (Math.random() - 0.5) * rad, last.z + (Math.random() - 0.5) * rad, 0, 0.05, 0);
            }
            if (age == life - 4) {
                for (int i = 0; i < 24; i++) {
                    lv.addParticle(ParticleTypes.SPLASH, last.x + (Math.random() - 0.5) * rad * 1.6, last.y + (Math.random() - 0.5) * rad * 1.6, last.z + (Math.random() - 0.5) * rad * 1.6,
                            (Math.random() - 0.5) * 0.4, 0.2, (Math.random() - 0.5) * 0.4);
                }
            }
        }

        @Override
        void render(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
            ClientLevel lv = Minecraft.getInstance().level;
            Entity e = lv == null ? null : lv.getEntity(id);
            Vec3 c = last;
            if (e != null) {
                c = new Vec3(Mth.lerp(pt, e.xo, e.getX()), Mth.lerp(pt, e.yo, e.getY()) + e.getBbHeight() * 0.5, Mth.lerp(pt, e.zo, e.getZ()));
            }
            float t = time(pt);
            float popK = Mth.clamp((t - (life - 5)) / 5f, 0f, 1f);
            float gr = WaterMesh.ease(t / 6f) * (1f + 0.05f * Mth.sin(t * 0.5f));
            float R = rad * gr * (1f + 0.3f * popK);
            float al = 1f - popK;
            if (R < 0.05f || al <= 0.02f) {
                return;
            }
            pop(ps, c, cam);
            Matrix4f m = ps.last().pose();
            WaterMesh.sphere(WaterMesh.trans(buf, WaterMesh.FLOW), m, 0, 0, 0, R, 0.04f, t, 2, t * 0.14f, t * 0.012f, 30, 18, 0.62f, 0.88f, 1f, 0.5f * al, 0.12f);
            WaterMesh.sphere(WaterMesh.trans(buf, WaterMesh.CELLS), m, 0, 0, 0, R * 0.9f, 0.05f, t + 20f, 3, -t * 0.06f, -t * 0.014f, 24, 14, 0.7f, 0.92f, 1f, 0.32f * al, 0.1f);
            WaterMesh.sphere(WaterMesh.add(buf, WaterMesh.FLOW), m, 0, 0, 0, R * 1.05f, 0.03f, t + 9f, 1, t * 0.2f, t * 0.02f, 20, 12, 0.3f, 0.6f, 1f, 0.16f * al, 0.15f);
            // corrientes que giran por dentro
            for (int j = 0; j < 3; j++) {
                float a = 0.55f + 0.95f * j;
                float bb = j * 2.1f + t * 0.04f;
                Vector3f nn = new Vector3f(Mth.sin(a) * Mth.cos(bb), Mth.cos(a), Mth.sin(a) * Mth.sin(bb)).normalize();
                Vector3f e1 = new Vector3f();
                nn.cross(new Vector3f(0, 1, 0), e1);
                if (e1.lengthSquared() < 1e-4f) {
                    e1.set(1, 0, 0);
                }
                e1.normalize();
                Vector3f e2 = new Vector3f();
                nn.cross(e1, e2);
                final float dirn = (j & 1) == 0 ? 1f : -1f;
                final float rr = R * 1.02f;
                WaterMesh.PathFn ring = (s, out) -> {
                    float ang = s * WaterMesh.TAU + t * 0.11f * dirn;
                    out.set((e1.x * Mth.cos(ang) + e2.x * Mth.sin(ang)) * rr, (e1.y * Mth.cos(ang) + e2.y * Mth.sin(ang)) * rr, (e1.z * Mth.cos(ang) + e2.z * Mth.sin(ang)) * rr);
                };
                WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, new WaterMesh.Frames(ring, 40), s -> 0.09f * R * 0.5f, 6, 40, 1, 6f, t * 3f * dirn, 0f, 0.85f, 0.95f, 1f, 0.85f * al, 0.3f);
            }
            // burbujas
            for (int i = 0; i < 8; i++) {
                float ph = (t * 0.022f + i * 0.137f) % 1f;
                float y = (-0.8f + 1.6f * ph) * R;
                float ang = i * 2.4f + t * 0.05f;
                float rr = R * 0.6f * (0.4f + 0.6f * ((i * 0.37f) % 1f));
                float br = 0.07f + 0.07f * ((i * 0.61f) % 1f);
                WaterMesh.sphere(WaterMesh.add(buf, WaterMesh.FLOW), m, Mth.cos(ang) * rr, y, Mth.sin(ang) * rr, br, 0.02f, t, 1, 0, 0, 8, 6, 0.85f, 0.95f, 1f, 0.7f * al, 0.35f);
            }
            if (popK > 0f) {
                VertexConsumer vc = WaterMesh.trans(buf, WaterMesh.FLOW);
                ps.pushPose();
                ps.translate(0, -rad * 0.9f, 0);
                WaterMesh.crown(vc, ps.last().pose(), rad * 1.5f, rad * 1.1f, popK, t, 0.85f, 0.96f, 1f, 0.8f);
                ps.popPose();
            }
            ps.popPose();
        }
    }

    // ================================================================== 3. OLA ROMPIENTE
    private static final float[] PS = {-1.5f, -1.15f, -0.85f, -0.6f, -0.38f, -0.2f, -0.06f, 0.1f, 0.24f, 0.32f, 0.3f, 0.22f, 0.15f, 0.11f, 0.1f};
    private static final float[] PY = {0f, 0.05f, 0.14f, 0.3f, 0.52f, 0.76f, 0.93f, 1.0f, 0.95f, 0.82f, 0.68f, 0.54f, 0.38f, 0.2f, 0f};

    /** Perfil de la ola (lomo, cresta que se curva hacia delante y cara que vuelve hacia atrás), normalizado por la altura. */
    static void profile(float q, float[] o) {
        int nn = PS.length;
        float f = Mth.clamp(q, 0f, 1f) * (nn - 1);
        int i = Math.min(nn - 2, (int) f);
        float w = f - i;
        int i0 = Math.max(0, i - 1);
        int i3 = Math.min(nn - 1, i + 2);
        o[0] = hermite(PS[i0], PS[i], PS[i + 1], PS[i3], w);
        o[1] = hermite(PY[i0], PY[i], PY[i + 1], PY[i3], w);
    }

    private static float hermite(float p0, float p1, float p2, float p3, float t) {
        float m1 = (p2 - p0) * 0.5f;
        float m2 = (p3 - p1) * 0.5f;
        float t2 = t * t;
        float t3 = t2 * t;
        return (2 * t3 - 3 * t2 + 1) * p1 + (t3 - 2 * t2 + t) * m1 + (-2 * t3 + 3 * t2) * p2 + (t3 - t2) * m2;
    }

    private static final class Wave extends Fx {
        final Vec3 start;
        final Vec3 dir;
        final Vec3 side;
        final float half;
        final float speed;
        final float hgt;
        final boolean crestHead;
        final float[] gy = new float[23];

        Wave(GambitFxPacket p) {
            hgt = p.extra > 0 ? p.extra / 10f : 2.5f;
            crestHead = p.extra > 0;
            start = new Vec3(p.x, p.y, p.z);
            dir = new Vec3(p.dx, 0, p.dz).normalize();
            side = new Vec3(-dir.z, 0, dir.x);
            half = p.a;
            speed = p.b;
            life = Math.max(8, p.life) + 6;
            pos = start.add(dir.scale(speed * life * 0.5));
        }

        private float front(float t) {
            return Math.min(t, life - 6) * speed;
        }

        @Override
        void tick(ClientLevel lv) {
            if (age > life - 6) {
                return;
            }
            float fr = front(age);
            for (int i = 0; i < 9; i++) {
                double w = (Math.random() * 2 - 1) * half;
                double hx = start.x + dir.x * fr + side.x * w;
                double hz = start.z + dir.z * fr + side.z * w;
                float g = groundY(lv, hx, start.y, hz);
                float env = (float) Math.pow(Math.cos(w / half * Math.PI / 2), 0.6);
                lv.addParticle(ParticleTypes.SPLASH, hx + dir.x * 0.3, g + 2.2 * env * grow(age + 0.5f), hz + dir.z * 0.3, dir.x * 0.15, 0.12, dir.z * 0.15);
            }
        }

        private float grow(float t) {
            return WaterMesh.ease(t / 3f) * (1f - WaterMesh.smooth((t - (life - 9)) / 5f));
        }

        @Override
        void render(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
            ClientLevel lv = Minecraft.getInstance().level;
            if (lv == null) {
                return;
            }
            float t = time(pt);
            float gr = grow(t);
            if (gr < 0.03f) {
                return;
            }
            final float H = hgt * gr;
            final float fr = front(t);
            for (int i = 0; i < gy.length; i++) {
                float w = -1f + 2f * i / (gy.length - 1);
                gy[i] = groundY(lv, start.x + dir.x * fr + side.x * w * half, start.y, start.z + dir.z * fr + side.z * w * half) - (float) start.y + 0.02f;
            }
            final float dx = (float) dir.x;
            final float dz = (float) dir.z;
            final float sx = (float) side.x;
            final float sz = (float) side.z;
            pop(ps, start, cam);
            Matrix4f m = ps.last().pose();
            float[] pr = new float[2];
            final float[] prs = pr;
            for (int layer = 0; layer < 2; layer++) {
                final float k = layer == 0 ? 1f : 0.88f;
                final float shift = layer == 0 ? 0f : -0.18f;
                ParamMesh.surface(WaterMesh.trans(buf, WaterMesh.FLOW), m, (w, q, out) -> {
                    profile(q, prs);
                    float env = (float) Math.pow(Math.max(0.0, Mth.cos(w * 1.5708f)), 0.6) * (1f + 0.08f * Mth.sin(w * 9f + t * 0.4f));
                    float gi = Mth.clamp((w + 1f) * 0.5f, 0f, 1f) * (gy.length - 1);
                    int i0 = Math.min(gy.length - 2, (int) gi);
                    float g = Mth.lerp(gi - i0, gy[i0], gy[i0 + 1]);
                    float ripple = 0.10f * H * Mth.sin(w * 8f - t * 0.5f + q * 3f);
                    float fw = fr + (prs[0] * H * 1.25f + ripple) + shift * H;
                    float lat = w * half;
                    out.set(dx * fw + sx * lat, g + prs[1] * H * env * k, dz * fw + sz * lat);
                }, 22, 28, -1f, 1f, 0f, 1f, (w, q, o) -> {
                    o[0] = w * 2.5f;
                    o[1] = q * 2.2f - t * 0.38f;
                }, layer == 0 ? 0.72f : 0.3f, layer == 0 ? 0.9f : 0.55f, 1f, layer == 0 ? 0.7f : 0.5f, 0.12f);
            }
            // espuma en la cresta
            final float[] pc = new float[2];
            WaterMesh.PathFn crest = (s, out) -> {
                float w = -1f + 2f * s;
                profile(0.5f, pc);
                float env = (float) Math.pow(Math.max(0.0, Mth.cos(w * 1.5708f)), 0.6) * (1f + 0.08f * Mth.sin(w * 9f + t * 0.4f));
                float gi = s * (gy.length - 1);
                int i0 = Math.min(gy.length - 2, (int) gi);
                float g = Mth.lerp(gi - i0, gy[i0], gy[i0 + 1]);
                float fw = fr + pc[0] * H * 1.25f + 0.10f * H * Mth.sin(w * 8f - t * 0.5f + 1.5f);
                out.set(dx * fw + sx * w * half, g + pc[1] * H * env, dz * fw + sz * w * half);
            };
            WaterMesh.Frames cf = new WaterMesh.Frames(crest, 30);
            WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, cf, s -> 0.3f * gr * (float) Math.pow(Math.sin(Math.min(1f, s) * 3.14159f), 0.5) + 0.02f, 7, 30, 1, 10f, t * 2.2f, 0f, 0.95f, 1f, 1f, 0.85f, 0.3f);
            if (crestHead && gr > 0.3f) {
                profile(0.5f, pc);
                float gc = gy[gy.length / 2];
                float fwc = fr + pc[0] * H * 1.25f + 0.12f * H;
                Vector3f ho = new Vector3f(dx * fwc, gc + pc[1] * H + 0.12f * H, dz * fwc);
                Vector3f hf = new Vector3f(dx, 0.22f, dz).normalize();
                WaterDragonFx.drawHead(buf, m, ho, hf, new Vector3f(0, 1, 0), H * 0.4f, t, gr, 0.85f + 0.08f * Mth.sin(t * 0.7f), 2);
            }
            // franja de espuma en el suelo, por delante
            ParamMesh.surface(WaterMesh.trans(buf, WaterMesh.CELLS), m, (w, q, out) -> {
                float gi = Mth.clamp((w + 1f) * 0.5f, 0f, 1f) * (gy.length - 1);
                int i0 = Math.min(gy.length - 2, (int) gi);
                float g = Mth.lerp(gi - i0, gy[i0], gy[i0 + 1]);
                float env = (float) Math.pow(Math.max(0.0, Mth.cos(w * 1.5708f)), 0.5);
                float fw = fr + H * (0.1f + q * 1.3f) + 0.15f * Mth.sin(w * 6f + t * 0.3f);
                out.set(dx * fw + sx * w * half * (0.96f + 0.04f * q), g + 0.08f, dz * fw + sz * w * half * (0.96f + 0.04f * q));
            }, 22, 4, -1f, 1f, 0f, 1f, (w, q, o) -> {
                o[0] = w * 4f;
                o[1] = q * 1.5f - t * 0.1f;
            }, 0.9f, 0.97f, 1f, 0.5f * gr * (float) (1 - 0.0), 0.3f);
            ps.popPose();
        }
    }

    // ================================================================== 4. ESCUDO DE ROCÍO
    private static final class Dome extends Fx {
        final float rad;

        Dome(GambitFxPacket p) {
            pos = new Vec3(p.x, p.y, p.z);
            rad = p.a;
            life = Math.max(20, p.life) + 10;
        }

        @Override
        void tick(ClientLevel lv) {
            if (age < life - 12 && age % 3 == 0) {
                double a = Math.random() * Math.PI * 2;
                lv.addParticle(ParticleTypes.SPLASH, pos.x + Math.cos(a) * rad * 0.97, pos.y + 0.1, pos.z + Math.sin(a) * rad * 0.97, 0, 0.08, 0);
            }
            if ((age - 10) % 20 == 0 && age >= 10 && age < life - 12) {
                for (int i = 0; i < 18; i++) {
                    double a = i * Math.PI * 2 / 18;
                    lv.addParticle(ParticleTypes.END_ROD, pos.x + Math.cos(a) * rad * 0.9, pos.y + 0.3, pos.z + Math.sin(a) * rad * 0.9, Math.cos(a) * 0.04, 0.07, Math.sin(a) * 0.04);
                }
            }
        }

        @Override
        void render(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
            float t = time(pt);
            float fadeOut = 1f - WaterMesh.smooth((t - (life - 12)) / 12f);
            float rise = WaterMesh.ease(t / 10f);
            if (fadeOut <= 0.01f || rise <= 0.01f) {
                return;
            }
            float pulse = Math.max(0f, 1f - ((t - 10f) % 20f) / 5f);
            if (t < 10f) {
                pulse = 0f;
            }
            final float R = rad;
            final float vmax = rise * 1.5708f;
            pop(ps, pos, cam);
            Matrix4f m = ps.last().pose();
            for (int layer = 0; layer < 2; layer++) {
                final int ly = layer;
                ParamMesh.surface(WaterMesh.trans(buf, ly == 0 ? WaterMesh.CELLS : WaterMesh.FLOW), m, (u, v, out) -> {
                    float el = v * vmax;
                    float rr = R * (ly == 0 ? 1f : 1.015f) * (1f + 0.014f * Mth.sin(u * 5f + el * 6f + t * 0.3f));
                    out.set(Mth.cos(el) * Mth.cos(u) * rr, Mth.sin(el) * rr * 0.98f, Mth.cos(el) * Mth.sin(u) * rr);
                }, 44, 16, 0f, WaterMesh.TAU, 0f, 1f, (u, v, o) -> {
                    if (ly == 0) {
                        o[0] = u / WaterMesh.TAU * 10f + t * 0.004f;
                        o[1] = v * 4f - t * 0.012f;
                    } else {
                        o[0] = u / WaterMesh.TAU * 7f;
                        o[1] = v * 3f - t * 0.25f;
                    }
                }, ly == 0 ? 0.72f : 0.6f, ly == 0 ? 0.92f : 0.88f, 1f, (ly == 0 ? 0.42f : 0.24f) * fadeOut + pulse * 0.16f, 0.14f + pulse * 0.25f);
            }
            // disco de agua en el suelo con corriente hacia fuera y aro de espuma
            WaterMesh.ring(WaterMesh.trans(buf, WaterMesh.FLOW), m, 0.05f, 0f, R, 0.02f, 6, 3f, t * 0.3f, 0.6f, 0.88f, 1f, 0.42f * fadeOut * rise, 0.08f);
            final float rr2 = R * rise;
            WaterMesh.PathFn edge = (s, out) -> out.set(Mth.cos(s * WaterMesh.TAU) * rr2, 0.12f, Mth.sin(s * WaterMesh.TAU) * rr2);
            WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, new WaterMesh.Frames(edge, 60), s -> 0.2f, 6, 60, 1, 14f, t * 1.4f, 0f, 0.85f, 0.97f, 1f, 0.8f * fadeOut, 0.3f);
            // ondas de curación
            if (t >= 10f) {
                float pk = ((t - 10f) % 20f) / 20f;
                float rw = R * (0.2f + 0.8f * WaterMesh.ease(pk));
                WaterMesh.ring(WaterMesh.add(buf, WaterMesh.FLOW), m, 0.14f, Math.max(0f, rw - 0.5f), rw, 0.1f, 6, 1f, t * 1.2f, 0.7f, 1f, 0.95f, 0.7f * (1f - pk) * fadeOut, 0.3f);
            }
            ps.popPose();
        }
    }

    // ================================================================== 5. REMOLINO
    private static final class Whirl extends Fx {
        final float r0;
        final float hMax;
        final int run;

        Whirl(GambitFxPacket p) {
            pos = new Vec3(p.x, p.y, p.z);
            r0 = Math.max(0.6f, p.a);
            hMax = p.b;
            run = Math.max(30, p.life);
            life = run + 14;
            MagicCircles.groundCircle(6, pos.add(0, 0.06, 0), 5.6f, run + 8);
        }

        private float radiusAt(float h) {
            return r0 + 0.75f * h;
        }

        @Override
        void tick(ClientLevel lv) {
            if (age > run) {
                return;
            }
            float hh = hMax * WaterMesh.ease(age / 16f);
            for (int i = 0; i < 5; i++) {
                double a = Math.random() * Math.PI * 2;
                double h = Math.random() * hh;
                double r = radiusAt((float) h) * 1.08;
                lv.addParticle(ParticleTypes.SPLASH, pos.x + Math.cos(a) * r, pos.y + h, pos.z + Math.sin(a) * r, -Math.sin(a) * 0.3, 0.05, Math.cos(a) * 0.3);
            }
            if (age < 16) {
                for (int i = 0; i < 6; i++) {
                    double a = Math.random() * Math.PI * 2;
                    lv.addParticle(ParticleTypes.SPLASH, pos.x + Math.cos(a) * 4.6, pos.y + 0.2, pos.z + Math.sin(a) * 4.6, -Math.cos(a) * 0.05, 0.35, -Math.sin(a) * 0.05);
                }
            }
        }

        @Override
        void render(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
            float t = time(pt);
            float gr = WaterMesh.ease(t / 16f);
            float col = WaterMesh.smooth((t - run) / 12f);
            float hh = hMax * gr * (1f - col);
            float alpha = 1f - col;
            if (hh < 0.05f || alpha <= 0.02f) {
                if (t > run + 1f) {
                    pop(ps, pos, cam);
                    WaterMesh.crown(WaterMesh.trans(buf, WaterMesh.FLOW), ps.last().pose(), 6f, 2.6f, Mth.clamp((t - run - 3f) / 10f, 0f, 1f), t, 0.85f, 0.96f, 1f, 0.8f);
                    ps.popPose();
                }
                return;
            }
            final float wob = (1f - col) * 0.3f;
            pop(ps, pos, cam);
            Matrix4f m = ps.last().pose();
            final float[] sc = {1.0f, 0.74f, 0.46f};
            final float[] tw = {1.9f, -2.5f, 3.2f};
            final float[] sp = {0.42f, -0.63f, 0.85f};
            final float[] al = {0.55f, 0.42f, 0.6f};
            final float hfin = hh;
            for (int i = 0; i < 3; i++) {
                final int ii = i;
                ParamMesh.surface(WaterMesh.trans(buf, WaterMesh.FLOW), m, (u, v, out) -> {
                    float h = v * hfin;
                    float r = radiusAt(h) * sc[ii] * (1f + 0.04f * Mth.sin(u * 3f + h * 2f + t * 0.3f));
                    float ang = u + tw[ii] * v + sp[ii] * t * 0.3f;
                    float ax = wob * Mth.sin(t * 0.16f + h * 0.7f) * (h / hMax);
                    float az = wob * Mth.cos(t * 0.13f + h * 0.6f) * (h / hMax);
                    out.set(Mth.cos(ang) * r + ax, h, Mth.sin(ang) * r + az);
                }, 36, 26, 0f, WaterMesh.TAU, 0f, 1f, (u, v, o) -> {
                    o[0] = u / WaterMesh.TAU * 3f;
                    o[1] = v * 2.2f - t * (0.42f + 0.12f * ii);
                }, 0.62f + 0.1f * i, 0.88f, 1f, al[i] * alpha, 0.1f + 0.05f * i);
            }
            // bandas de espuma girando
            for (int k = 0; k < 5; k++) {
                final float hk = hfin * (k + 0.5f) / 5f;
                final float rk = radiusAt(hk) * 1.03f;
                final float dirn = (k & 1) == 0 ? 1f : -1f;
                WaterMesh.PathFn ring = (s, out) -> out.set(Mth.cos(s * WaterMesh.TAU) * rk + wob * 0.3f * Mth.sin(t * 0.16f + hk * 0.7f), hk + 0.15f * Mth.sin(s * 9f + t * 0.4f), Mth.sin(s * WaterMesh.TAU) * rk);
                WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, new WaterMesh.Frames(ring, 48), s -> 0.2f, 5, 48, 1, 12f, t * 2.6f * dirn, 0f, 0.9f, 0.98f, 1f, 0.55f * alpha, 0.3f);
            }
            // chorros que brotan del círculo y se unen al remolino
            if (t < 22f) {
                float jk = 1f - WaterMesh.smooth((t - 6f) / 16f);
                float jg = WaterMesh.ease(t / 8f);
                for (int j = 0; j < 10; j++) {
                    final float aj = j * 0.628f + 0.2f;
                    final float tipH = Math.max(0.8f, hfin * 0.55f);
                    final float rot = t * 0.05f;
                    WaterMesh.PathFn jet = (s, out) -> {
                        float r = Mth.lerp(s, 4.6f, radiusAt(tipH) * 0.9f);
                        float a = aj + rot + s * 0.9f;
                        out.set(Mth.cos(a) * r, tipH * (1f - (1f - s) * (1f - s)) * jg, Mth.sin(a) * r);
                    };
                    WaterMesh.tube(WaterMesh.trans(buf, WaterMesh.FLOW), m, new WaterMesh.Frames(jet, 16), s -> 0.3f * (1f - 0.6f * s) * jg, 6, 16, 1, 2f, t * 3f, 0f, 0.75f, 0.93f, 1f, 0.85f * jk * alpha, 0.2f);
                }
            }
            // charco con olas en la base
            WaterMesh.ring(WaterMesh.trans(buf, WaterMesh.FLOW), m, 0.08f, 0f, 4.8f * gr, 0.06f, 6, 2f, t * 0.5f, 0.6f, 0.88f, 1f, 0.4f * alpha, 0.1f);
            ps.popPose();
        }
    }

    // ================================================================== 6. SALPICADURAS (corona y reaparición)
    private static final class Splash extends Fx {
        final float rad;
        final int mode;

        Splash(GambitFxPacket p) {
            pos = new Vec3(p.x, p.y, p.z);
            rad = Math.max(0.5f, p.a);
            mode = p.extra;
            life = Math.max(8, p.life) + 2;
        }

        @Override
        void tick(ClientLevel lv) {
            if (age == 1) {
                int n = mode == 1 ? 40 : 24;
                for (int i = 0; i < n; i++) {
                    double a = Math.random() * Math.PI * 2;
                    double sp = 0.1 + Math.random() * 0.25;
                    lv.addParticle(ParticleTypes.SPLASH, pos.x + Math.cos(a) * 0.3, pos.y + 0.2 + (mode == 1 ? Math.random() * 1.8 : 0), pos.z + Math.sin(a) * 0.3, Math.cos(a) * sp, 0.2 + Math.random() * 0.25, Math.sin(a) * sp);
                }
            }
        }

        @Override
        void render(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
            float t = time(pt);
            float k = t / life;
            if (k >= 1f) {
                return;
            }
            pop(ps, pos, cam);
            Matrix4f m = ps.last().pose();
            WaterMesh.crown(WaterMesh.trans(buf, WaterMesh.FLOW), m, rad * 1.6f, rad * 1.2f, k, t, 0.85f, 0.96f, 1f, 0.85f);
            WaterMesh.crown(WaterMesh.add(buf, WaterMesh.FLOW), m, rad, rad * 0.8f, Mth.clamp(k * 1.3f, 0f, 1f), t + 4f, 0.6f, 0.85f, 1f, 0.35f);
            if (mode == 1) {
                // columna de agua que se deshace y deja a la persona en su lugar
                float cf = 1f - WaterMesh.smooth(k * 1.2f);
                final float hgt = 2.6f * (0.4f + 0.6f * WaterMesh.ease(k * 3f));
                WaterMesh.PathFn col = (s, out) -> out.set(0.12f * Mth.sin(s * 6f + t * 0.4f), s * hgt, 0.12f * Mth.cos(s * 5f + t * 0.4f));
                WaterMesh.tube(WaterMesh.trans(buf, WaterMesh.FLOW), m, new WaterMesh.Frames(col, 12), s -> 0.62f * (0.8f + 0.4f * s) * cf + 0.02f, 16, 12, 2, 1.6f, t * 2.2f, 1.6f, 0.75f, 0.93f, 1f, 0.75f * cf, 0.15f);
                WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, new WaterMesh.Frames(col, 12), s -> 0.85f * cf + 0.02f, 12, 12, 2, 1.2f, -t * 2f, -1.6f, 0.4f, 0.7f, 1f, 0.3f * cf, 0.2f);
            }
            ps.popPose();
        }
    }

    // ================================================================== 7. AURA DE CORRIENTES (secreto)
    private static final class Aura extends Fx {
        final int id;
        Vec3 last;

        Aura(GambitFxPacket p) {
            id = p.extra;
            life = Math.max(20, p.life);
            last = new Vec3(p.x, p.y, p.z);
            pos = last;
        }

        @Override
        void tick(ClientLevel lv) {
            Entity e = lv.getEntity(id);
            if (e != null) {
                last = e.position();
                pos = last;
            }
            if (age % 2 == 0 && age < life - 8) {
                lv.addParticle(ParticleTypes.BUBBLE, last.x + (Math.random() - 0.5) * 1.2, last.y + Math.random() * 1.8, last.z + (Math.random() - 0.5) * 1.2, 0, 0.08, 0);
            }
        }

        @Override
        void render(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
            ClientLevel lv = Minecraft.getInstance().level;
            Entity e = lv == null ? null : lv.getEntity(id);
            Vec3 c = last;
            if (e != null) {
                c = new Vec3(Mth.lerp(pt, e.xo, e.getX()), Mth.lerp(pt, e.yo, e.getY()), Mth.lerp(pt, e.zo, e.getZ()));
            }
            float t = time(pt);
            float fade = WaterMesh.ease(t / 8f) * (1f - WaterMesh.smooth((t - (life - 10)) / 10f));
            if (fade <= 0.02f) {
                return;
            }
            pop(ps, c, cam);
            Matrix4f m = ps.last().pose();
            for (int j = 0; j < 3; j++) {
                final float ph = j * WaterMesh.TAU / 3f;
                final float dirn = (j & 1) == 0 ? 1f : -1f;
                WaterMesh.PathFn helix = (s, out) -> {
                    float ang = s * WaterMesh.TAU * 1.6f * dirn + t * 0.22f * dirn + ph;
                    float rr = 0.75f + 0.18f * Mth.sin(s * 7f - t * 0.3f);
                    out.set(Mth.cos(ang) * rr, 0.05f + s * 2.1f, Mth.sin(ang) * rr);
                };
                WaterMesh.tube(WaterMesh.trans(buf, WaterMesh.FLOW), m, new WaterMesh.Frames(helix, 36), s -> 0.13f * Mth.sin(Math.min(1f, s) * 3.14159f) + 0.02f, 6, 36, 1, 5f, t * 2.4f, 0f, 0.75f, 0.93f, 1f, 0.8f * fade, 0.2f);
            }
            WaterMesh.ring(WaterMesh.trans(buf, WaterMesh.FLOW), m, 0.06f, 0.4f, 1.3f, 0.05f, 4, 1f, t * 0.6f, 0.7f, 0.92f, 1f, 0.45f * fade, 0.1f);
            if (t < 12f) {
                WaterMesh.crown(WaterMesh.trans(buf, WaterMesh.FLOW), m, 1.6f, 1.1f, t / 12f, t, 0.85f, 0.96f, 1f, 0.8f);
            }
            ps.popPose();
        }
    }

    private WaterFx() {
    }
}
