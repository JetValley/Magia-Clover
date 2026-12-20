package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.SunflowerPath;
import com.jetvalley.magiaclover.network.SunflowerAimPacket;
import com.jetvalley.magiaclover.network.SunflowerFxPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * El Girasol gigante: modelo 3D procedural (tallo curvo, hojas, cabeza con pétalos, disco de semillas),
 * carga de luz, rayo de energía y onda de choque. La línea de tiempo coincide con la del servidor.
 */
public final class SunflowerFx {
    private static final class Inst {
        Vec3 base;
        Vec3 aim;
        float fx;
        float fz;
        int age;
        boolean locked;
        Vec3 lockAim;
        /** objetivo actual del rayo (absoluto, suavizado) */
        Vec3 cur;
    }

    private static final float H = (float) SunflowerPath.HEIGHT;
    /** Factor de tamaño respecto al diseño original de 28 bloques. */
    private static final float K = H / 28.0f;
    private static final int LIFE = SunflowerPath.LIFE;
    private static final int B0 = SunflowerPath.BEAM0;
    private static final int B1 = SunflowerPath.BEAM1;
    private static final List<Inst> LIST = new ArrayList<>();
    private static final Map<String, ResourceLocation> TEX = new HashMap<>();

    private static ResourceLocation tex(String n) {
        return TEX.computeIfAbsent(n, k -> new ResourceLocation(MagiaClover.MODID, "textures/fx/" + k + ".png"));
    }

    public static void spawn(SunflowerFxPacket p) {
        Inst i = new Inst();
        i.base = new Vec3(p.bx, p.by, p.bz);
        i.aim = new Vec3(p.ax, p.ay, p.az);
        i.fx = p.fx;
        i.fz = p.fz;
        i.cur = i.aim;
        LIST.add(i);
        MagicCircles.groundCircle(1, i.base.add(0, 0.06, 0), 16f, 140);
    }

    /** El servidor informa hacia dónde apunta el lanzador; al "fijar" el rayo deja de seguir la mirada. */
    public static void aim(SunflowerAimPacket p) {
        for (Inst in : LIST) {
            if (in.base.distanceToSqr(p.bx, p.by, p.bz) < 1.0 && !in.locked) {
                in.aim = new Vec3(p.ax, p.ay, p.az);
                if (p.lock) {
                    in.locked = true;
                    in.lockAim = in.aim;
                }
            }
        }
    }

    /** Intensidad de temblor de cámara (grados) para quien mira desde la posición dada. */
    public static float shake(Vec3 cam) {
        float best = 0;
        for (Inst in : LIST) {
            float t = in.age;
            float beam = beamAmt(t);
            if (beam > 0 && in.cur != null) {
                float d = (float) in.cur.distanceTo(cam);
                best = Math.max(best, beam * Mth.clamp(1.0f - d / 90f, 0, 1) * 1.6f);
            }
            float ch = t < SunflowerPath.CHARGE0 ? 0 : t < B0 ? (t - SunflowerPath.CHARGE0) / (B0 - SunflowerPath.CHARGE0) : 0;
            if (ch > 0) {
                float d = (float) in.base.distanceTo(cam);
                best = Math.max(best, ch * Mth.clamp(1.0f - d / 70f, 0, 1) * 0.35f);
            }
        }
        return best;
    }

    private static float beamAmt(float t) {
        return t < B0 ? 0 : t < B0 + 6 ? (t - B0) / 6f : t < B1 - 15 ? 1 : t < B1 ? (B1 - t) / 15f : 0;
    }

    public static void clear() {
        LIST.clear();
    }

    // ---------- utilidades ----------
    static float ss(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    static float cl(float x) {
        return Mth.clamp(x, 0, 1);
    }

    private static void lerp3(Vector3f a, Vector3f b, float t, Vector3f out) {
        out.set(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t);
    }

    /** Parámetros de la animación en un instante. */
    private static final class State {
        float t;
        float growth;
        float bloom;
        float headScale;
        float dissolve;
        float charge;
        float beam;
        final Vector3f d = new Vector3f();
        final Vector3f aim = new Vector3f();
        final Vector3f up = new Vector3f(0, 1, 0);
    }

    private static State state(Inst in, float partial) {
        State s = new State();
        s.t = in.age + partial;
        float t = s.t;
        float g = cl(t / SunflowerPath.GROW);
        s.growth = 1 - (1 - g) * (1 - g);
        s.bloom = ss((t - 80) / 50f);
        s.dissolve = t > 385 ? cl(1 - (t - 385) / 35f) : 1;
        s.headScale = (0.3f + 0.7f * ss((t - 78) / 55f));
        s.charge = t < SunflowerPath.CHARGE0 ? 0 : t < B0 ? (t - SunflowerPath.CHARGE0) / (float) (B0 - SunflowerPath.CHARGE0)
                : t < B1 ? 1 : cl(1 - (t - B1) / 25f);
        s.beam = beamAmt(t);
        Vec3 target = curAim(in, t);
        Vec3 a = target.subtract(in.base);
        s.aim.set((float) a.x, (float) a.y, (float) a.z);
        Vector3f hz = new Vector3f(s.aim.x, 0, s.aim.z);
        if (hz.lengthSquared() < 1e-3f) {
            hz.set(in.fx, 0, in.fz);
        }
        hz.normalize();
        // la cabeza se inclina hacia delante (hacia el objetivo) y el rayo sale por la cara, sin cruzar el modelo
        Vector3f dFinal = new Vector3f(hz.x * 0.85f, -0.28f, hz.z * 0.85f).normalize();
        Vector3f dInit = new Vector3f(in.fx * 0.55f, 0.8f, in.fz * 0.55f).normalize();
        lerp3(dInit, dFinal, ss((t - 50) / 60f), s.d);
        s.d.normalize();
        return s;
    }

    /** Objetivo del rayo en el instante t: sigue la mirada hasta fijarse y luego barre en línea. */
    private static Vec3 curAim(Inst in, float t) {
        if (t < B0 || in.lockAim == null) {
            return in.aim;
        }
        Vec3 sw = SunflowerPath.sweep(in.lockAim, in.fx, in.fz, t);
        double y = in.lockAim.y;
        ClientLevel lv = Minecraft.getInstance().level;
        if (lv != null) {
            int hy = lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, Mth.floor(sw.x), Mth.floor(sw.z));
            y = hy;
        }
        if (in.cur != null && t >= B0) {
            y = in.cur.y + (y - in.cur.y) * 0.25;
        }
        return new Vec3(sw.x, y, sw.z);
    }

    private static void bez(State st, float s, Vector3f out) {
        float t = st.t;
        float u = 1 - s;
        float p1y = H * 0.42f;
        float p2x = -st.d.x * 0.24f * H;
        float p2y = H - st.d.y * 0.24f * H;
        float p2z = -st.d.z * 0.24f * H;
        float b1 = 3 * u * u * s;
        float b2 = 3 * u * s * s;
        float b3 = s * s * s;
        out.set(b2 * p2x, b1 * p1y + b2 * p2y + b3 * H, b2 * p2z);
        float sway = (float) Math.sin(t * 0.045f + s * 2.5f) * 0.28f * s * s;
        out.x += sway;
        out.z += sway * 0.6f;
    }

    // ---------- tick: partículas de polen y de energía ----------
    public static void tick() {
        ClientLevel level = Minecraft.getInstance().level;
        Iterator<Inst> it = LIST.iterator();
        while (it.hasNext()) {
            Inst in = it.next();
            in.age++;
            if (in.age > LIFE) {
                it.remove();
                continue;
            }
            if (level == null) {
                continue;
            }
            State st = state(in, 0);
            in.cur = curAim(in, in.age);
            Vector3f tip = new Vector3f();
            bez(st, Math.min(1, st.growth), tip);
            double hx = in.base.x + tip.x;
            double hy = in.base.y + tip.y;
            double hz = in.base.z + tip.z;
            if (st.bloom > 0.3f && in.age < 385) {
                for (int i = 0; i < 3; i++) {
                    double a = Math.random() * Math.PI * 2;
                    double r = (2 + Math.random() * 5 * st.headScale) * K;
                    level.addParticle(new DustParticleOptions(new Vector3f(1.0f, 0.85f, 0.2f), 1.6f),
                            hx + Math.cos(a) * r, hy + (Math.random() - 0.5) * 3, hz + Math.sin(a) * r,
                            0, -0.06 - Math.random() * 0.06, 0);
                }
                if (in.age % 3 == 0) {
                    level.addParticle(ParticleTypes.END_ROD, hx + (Math.random() - 0.5) * 18, hy + (Math.random() - 0.5) * 18,
                            hz + (Math.random() - 0.5) * 18, 0, -0.03, 0);
                }
            }
            if (st.beam > 0.2f) {
                Vec3 head = new Vec3(hx, hy, hz);
                Vec3 end = in.cur;
                for (int i = 0; i < 24; i++) {
                    double f = Math.random();
                    Vec3 p = head.add(end.subtract(head).scale(f));
                    level.addParticle(ParticleTypes.END_ROD, p.x + (Math.random() - 0.5) * 5, p.y + (Math.random() - 0.5) * 5,
                            p.z + (Math.random() - 0.5) * 5, 0, 0, 0);
                }
                for (int i = 0; i < 22; i++) {
                    double a = Math.random() * Math.PI * 2;
                    double sp = 0.6 + Math.random() * 1.6;
                    level.addParticle(ParticleTypes.FLAME, end.x, end.y + 0.5, end.z, Math.cos(a) * sp, 0.4 + Math.random() * 0.9, Math.sin(a) * sp);
                }
                for (int i = 0; i < 8; i++) {
                    double a = Math.random() * Math.PI * 2;
                    double r = Math.random() * 10;
                    level.addParticle(ParticleTypes.LARGE_SMOKE, end.x + Math.cos(a) * r, end.y + 1, end.z + Math.sin(a) * r, 0, 0.25 + Math.random() * 0.3, 0);
                }
            }
            if (in.age > B1 && in.age < 385 && in.age % 2 == 0) {
                for (int i = 0; i < 2; i++) {
                    level.addParticle(ParticleTypes.CHERRY_LEAVES, hx + (Math.random() - 0.5) * 30, hy - 3, hz + (Math.random() - 0.5) * 30, 0, -0.06, 0);
                }
            }
        }
    }

    // ---------- dibujo ----------
    public static void render(PoseStack ps, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        for (Inst in : LIST) {
            if (in.base.distanceToSqr(cam) > 220 * 220) {
                continue;
            }
            State st = state(in, partial);
            ps.pushPose();
            ps.translate(in.base.x - cam.x, in.base.y - cam.y, in.base.z - cam.z);
            Matrix4f m = ps.last().pose();
            Vector3f camL = new Vector3f((float) (cam.x - in.base.x), (float) (cam.y - in.base.y), (float) (cam.z - in.base.z));
            drawSolid(buffers, m, st);
            drawGlow(buffers, m, st, camL);
            ps.popPose();
        }
    }

    /** Un tallo del haz: hélice alrededor del eje; cerca de la punta se separan y abajo ya están fundidos. */
    private static void stemTube(VertexConsumer vc, Matrix4f m, State st, float gi, float end, int idx, int n,
                                 float alpha, float emis) {
        final Vector3f p0 = new Vector3f();
        final Vector3f p1 = new Vector3f();
        final float t = st.t;
        final boolean core = idx < 0;
        final float phase0 = core ? 0 : idx * (float) Math.PI * 2 / n;
        ParamMesh.surface(vc, m, (th, s, out) -> {
            bez(st, s, p0);
            bez(st, Math.min(1, s + 0.004f), p1);
            Vector3f tg = new Vector3f(p1).sub(p0);
            if (tg.lengthSquared() < 1e-9f) {
                tg.set(0, 1, 0);
            }
            tg.normalize();
            Vector3f ref = Math.abs(tg.x) > 0.9f ? new Vector3f(0, 0, 1) : new Vector3f(1, 0, 0);
            Vector3f n1 = new Vector3f(tg).cross(ref).normalize();
            Vector3f n2 = new Vector3f(tg).cross(n1);
            float thick = K * (2.3f * (1 - 0.30f * s) + 0.7f * ss((s - 0.86f) / 0.14f));
            float r;
            float cx = 0;
            float cy = 0;
            if (core) {
                r = thick * 0.62f;
            } else {
                float front = (1 - ss((gi - s) / 0.30f)) * (1 - ss((st.t - 66f) / 22f));
                float roots = (float) Math.pow(Math.max(0, 1 - s / 0.09f), 2);
                float rh = thick * 0.72f * (1 + 2.2f * front) + 5.0f * K * roots;
                float ph = phase0 + s * 4.0f * (float) Math.PI * 2 + (1 - st.growth) * 1.5f
                        + 0.25f * front * (float) Math.sin(t * 0.08f + idx);
                cx = (float) Math.cos(ph) * rh;
                cy = (float) Math.sin(ph) * rh;
                float tip = (float) Math.sqrt(Math.min(1, Math.max(0.0f, (gi - s) / 0.05f)));
                r = thick * 0.55f * (0.45f + 0.55f * tip) * (1 + 0.5f * roots);
            }
            out.set(p0).add(n1.mul(cx + (float) Math.cos(th) * r)).add(n2.mul(cy + (float) Math.sin(th) * r));
            if (!core && s < 0.09f) {
                out.y -= 0.2f * (1 - s / 0.09f) * (1 - s / 0.09f) * 0 + 0;
            }
        }, 10, core ? 40 : 90, 0, (float) (Math.PI * 2), 0, end, 0, 2, 0, end * 9 * K, 1, 1, 1, alpha, emis);
    }

    private static void drawSolid(MultiBufferSource.BufferSource buffers, Matrix4f m, State st) {
        float t = st.t;
        float a = st.dissolve;
        float emis = 0.22f * st.charge + 0.35f * st.beam;
        // ---- tallo ----
        float g = st.growth;
        if (g > 0.01f) {
            VertexConsumer vc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_stem")));
            final int N = 5;
            // núcleo macizo que rellena los huecos entre los tallos
            stemTube(vc, m, st, 0, Math.max(0.02f, g - 0.03f), -1, 0, a, emis);
            for (int i = 0; i < N; i++) {
                float gi = cl(g * 1.14f - 0.14f * i / (N - 1));
                if (gi > 0.01f) {
                    stemTube(vc, m, st, gi, gi, i, N, a, emis);
                }
            }
        }
        // ---- hojas ----
        VertexConsumer lvc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_leaf")));
        for (int k = 0; k < 9; k++) {
            final float sA = 0.08f + 0.09f * k;
            float appear = ss((g - sA) * 6f);
            if (appear < 0.02f) {
                continue;
            }
            final float ll = (8.4f - 0.45f * k) * K * appear;
            final float lw = 0.42f * ll;
            final float yaw = k * 2.399f;
            final Vector3f at = new Vector3f();
            bez(st, sA, at);
            final float dx = (float) Math.cos(yaw);
            final float dz = (float) Math.sin(yaw);
            final int kk = k;
            ParamMesh.surface(lvc, m, (u, v, out) -> {
                float along = ll * u;
                float w = (float) (Math.sin(Math.PI * Math.pow(u, 0.7)) * (1 - 0.25 * u));
                float lift = ll * (0.5f * u - 0.8f * u * u) + Math.abs(v) * w * lw * 0.22f
                        + (float) Math.sin(t * 0.05f + kk + u * 2) * 0.05f * ll * u;
                out.set(at.x + dx * along - dz * v * w * lw, at.y + lift, at.z + dz * along + dx * v * w * lw);
            }, 10, 8, 0, 1, -1, 1, (u, v, out) -> {
                out[0] = v * 0.5f + 0.5f;
                out[1] = u;
            }, 1, 1, 1, a, emis);
        }
        // ---- cabeza ----
        if (g < 0.08f) {
            return;
        }
        Vector3f tip = new Vector3f();
        bez(st, Math.min(1, g), tip);
        float hs = K * st.headScale * (1 + 0.05f * (float) Math.sin(t * 0.5f) * st.charge) * (1 + 0.06f * st.beam);
        final Vector3f d = new Vector3f(st.d);
        final Vector3f c = new Vector3f(tip).add(new Vector3f(d).mul(1.2f * hs));
        final Vector3f u = new Vector3f(d).cross(new Vector3f(0, 1, 0));
        if (u.lengthSquared() < 1e-4f) {
            u.set(1, 0, 0);
        }
        u.normalize();
        final Vector3f v = new Vector3f(u).cross(d).normalize();
        final float rd = 4.5f;

        // receptáculo (parte trasera verde)
        VertexConsumer bvc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_bract")));
        ParamMesh.surface(bvc, m, (tt, phi, out) -> {
            float ring = rd * (float) Math.cos(tt * Math.PI / 2) * 1.02f;
            float back = 0.9f * rd * (float) Math.sin(tt * Math.PI / 2);
            out.set(c).add(rd * 0, 0, 0)
                    .add(new Vector3f(u).mul((float) Math.cos(phi) * ring * hs))
                    .add(new Vector3f(v).mul((float) Math.sin(phi) * ring * hs))
                    .sub(new Vector3f(d).mul(back * hs));
        }, 8, 36, 0, 1, 0, (float) (Math.PI * 2), 0, 1, 0, 1, 1, 1, 1, a, emis);
        // sépalos
        for (int i = 0; i < 22; i++) {
            petal(bvc, m, c, u, v, d, i * (float) Math.PI * 2 / 22, 4.1f, 3.7f, 0.55f, -0.9f, 0.5f, 1f, t, hs,
                    1, 1, 1, a, emis * 0.5f, i * 0.7f, "bract");
        }
        // disco de semillas
        VertexConsumer dvc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_disc")));
        ParamMesh.surface(dvc, m, (rho, phi, out) -> {
            out.set(c)
                    .add(new Vector3f(u).mul((float) Math.cos(phi) * rho * rd * hs))
                    .add(new Vector3f(v).mul((float) Math.sin(phi) * rho * rd * hs))
                    .add(new Vector3f(d).mul(0.34f * rd * (1 - rho * rho) * hs));
        }, 10, 48, 0, 1, 0, (float) (Math.PI * 2), (rho, phi, out) -> {
            out[0] = 0.5f + 0.5f * rho * (float) Math.cos(phi);
            out[1] = 0.5f + 0.5f * rho * (float) Math.sin(phi);
        }, 1, 1, 1, a, emis + 0.1f * st.charge);
        // pétalos: tres capas
        VertexConsumer pvc = buffers.getBuffer(FxRenderTypes.solid(tex("sf_petal")));
        VertexConsumer pvc2 = buffers.getBuffer(FxRenderTypes.solid(tex("sf_petal2")));
        float bl = st.bloom;
        float glowBoost = emis + 0.12f * st.charge;
        for (int i = 0; i < 26; i++) {
            petal(pvc, m, c, u, v, d, i * (float) Math.PI * 2 / 26, 4.1f, 6.6f, 0.66f, (1 - bl) * 1.35f, 0.6f, bl, t, hs,
                    1, 1, 1, a, glowBoost, i * 1.3f, "p");
        }
        for (int i = 0; i < 26; i++) {
            petal(pvc2, m, c, u, v, d, (i + 0.5f) * (float) Math.PI * 2 / 26, 3.9f, 5.3f, 0.58f, (1 - bl) * 1.35f + 0.18f,
                    0.8f, bl, t, hs, 1, 1, 1, a, glowBoost, i * 2.1f, "p");
        }
        for (int i = 0; i < 20; i++) {
            petal(pvc, m, c, u, v, d, i * (float) Math.PI * 2 / 20 + 0.1f, 3.6f, 3.3f, 0.45f, (1 - bl) * 1.2f + 0.45f,
                    1.0f, bl, t, hs, 1, 1, 1, a, glowBoost, i * 0.9f, "p");
        }
    }

    static void petal(VertexConsumer vc, Matrix4f m, Vector3f c, Vector3f u, Vector3f v, Vector3f d, float ang,
                              float r0, float lp, float wp, float theta0, float curl, float bloom, float t, float hs,
                              float cr, float cg, float cb, float ca, float emis, float seed, String kind) {
        final float cs = (float) Math.cos(ang);
        final float sn = (float) Math.sin(ang);
        final Vector3f rv = new Vector3f(u).mul(cs).add(new Vector3f(v).mul(sn));
        final Vector3f tg = new Vector3f(u).mul(-sn).add(new Vector3f(v).mul(cs));
        ParamMesh.surface(vc, m, (s, q, out) -> {
            float x = 0;
            float h = 0;
            for (int i = 0; i < 6; i++) {
                float ss2 = s * (i + 0.5f) / 6;
                float th = theta0 + curl * ss2 * ss2;
                x += (float) Math.cos(th) * s / 6;
                h += (float) Math.sin(th) * s / 6;
            }
            x *= lp;
            h *= lp;
            float w = wp * (0.35f + 0.65f * (float) Math.sin(Math.PI * Math.pow(s, 0.8))) * (float) Math.sqrt(Math.max(0, 1 - Math.pow(s, 4)));
            float cup = q * q * 0.2f * lp * s * 0.4f;
            float flutter = (float) Math.sin(t * 0.13f + seed + s * 3.2f) * 0.10f * s * lp * 0.3f * bloom;
            out.set(c)
                    .add(new Vector3f(rv).mul((r0 + x) * hs))
                    .add(new Vector3f(d).mul((h + cup + flutter) * hs))
                    .add(new Vector3f(tg).mul(q * w * hs));
        }, 7, 4, 0, 1, -1, 1, (s, q, out) -> {
            out[0] = q * 0.5f + 0.5f;
            out[1] = s;
        }, cr, cg, cb, ca, emis);
    }

    // ---------- brillos aditivos ----------
    private static void drawGlow(MultiBufferSource.BufferSource buffers, Matrix4f m, State st, Vector3f camL) {
        float t = st.t;
        float g = st.growth;
        Vector3f tip = new Vector3f();
        bez(st, Math.min(1, g), tip);
        Vector3f c = new Vector3f(tip).add(new Vector3f(st.d).mul(1.2f * st.headScale * K));
        if (g < 0.08f) {
            return;
        }
        // resplandor de carga
        float pulse = 1 + 0.08f * (float) Math.sin(t * 0.55f);
        float cg = st.charge;
        float glowA = Math.max(cg * 0.9f, st.beam);
        VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_glow")));
        if (glowA > 0.01f) {
            billboard(gv, m, c, camL, K * ((1.5f + 5.5f * cg) * pulse + 4 * st.beam), 0, 255, 215, 110, (int) (190 * glowA));
            billboard(gv, m, c, camL, K * ((3.0f + 11.0f * cg) * pulse + 7 * st.beam), 0, 255, 160, 50, (int) (70 * glowA));
        }
        // aura suave de la flor abierta
        float aura = st.bloom * st.dissolve * 0.35f;
        if (aura > 0.01f) {
            billboard(gv, m, c, camL, 11f * K * st.headScale, 0, 255, 190, 70, (int) (160 * aura));
        }
        // rayos de luz que giran
        if (cg > 0.02f) {
            VertexConsumer rv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_ray")));
            Vector3f f = new Vector3f(c).sub(camL).normalize();
            Vector3f right = new Vector3f(0, 1, 0).cross(f);
            if (right.lengthSquared() < 1e-5f) {
                right.set(1, 0, 0);
            }
            right.normalize();
            Vector3f up2 = new Vector3f(f).cross(right).normalize();
            for (int i = 0; i < 14; i++) {
                float ang = (float) (i * Math.PI * 2 / 14 + t * 0.013f * (i % 2 == 0 ? 1 : -1));
                float len = K * (8 + 22 * cg) * (0.75f + 0.25f * (float) Math.sin(t * 0.2f + i * 2.1f));
                Vector3f dir = new Vector3f(right).mul((float) Math.cos(ang)).add(new Vector3f(up2).mul((float) Math.sin(ang)));
                Vector3f perp = new Vector3f(right).mul(-(float) Math.sin(ang)).add(new Vector3f(up2).mul((float) Math.cos(ang)));
                quad(rv, m, c, new Vector3f(dir).mul(len), perp.mul(0.55f + 0.35f * cg), 255, 220, 120, (int) (120 * cg * st.dissolve));
            }
        }
        // ---- círculo mágico de apuntado: sigue tu mirada mientras cargas y se queda fijo al disparar ----
        {
            float ca = t < 100 ? 0 : t < SunflowerPath.CHARGE0 ? (t - 100) / (SunflowerPath.CHARGE0 - 100f) : t < B1 ? 1 : cl(1 - (t - B1) / 25f);
            if (ca > 0.01f) {
                Vector3f ctr = new Vector3f(st.aim).add(0, 0.2f, 0);
                float rot = t * 0.02f;
                float rr = 13f * (0.85f + 0.15f * ss((t - 100) / 40f));
                Vector3f ax = new Vector3f((float) Math.cos(rot) * rr, 0, (float) Math.sin(rot) * rr);
                Vector3f az = new Vector3f(-(float) Math.sin(rot) * rr, 0, (float) Math.cos(rot) * rr);
                VertexConsumer cv = buffers.getBuffer(FxRenderTypes.additive(tex("circle_plantas_star")));
                quadCentered(cv, m, ctr, ax, az, 255, 225, 120, (int) (230 * ca));
                VertexConsumer cr2 = buffers.getBuffer(FxRenderTypes.additive(tex("sf_ring")));
                quadCentered(cr2, m, ctr.add(0, 0.05f, 0, new Vector3f()), new Vector3f(ax).mul(1.25f), new Vector3f(az).mul(1.25f), 255, 200, 90, (int) (150 * ca));
            }
        }
        // ---- rayo ----
        if (st.beam > 0.01f) {
            Vector3f cb = new Vector3f(c).add(new Vector3f(st.d).mul(2.4f * K * st.headScale + 1.0f));
            Vector3f dir = new Vector3f(st.aim).sub(cb);
            float len = dir.length();
            dir.normalize();
            VertexConsumer bv = buffers.getBuffer(FxRenderTypes.additive(tex("sf_beam")));
            float flick = 1 + 0.08f * (float) Math.sin(t * 1.9f) + 0.05f * (float) Math.sin(t * 4.3f);
            float[][] layers = {{3.2f, 0.60f, 1f, 0.95f, 0.75f}, {6.0f, 0.42f, 1f, 0.78f, 0.30f}, {9.5f, 0.26f, 1f, 0.55f, 0.12f}, {14.0f, 0.12f, 1f, 0.40f, 0.06f}};
            for (float[] l : layers) {
                prism(bv, m, cb, dir, len, l[0] * st.beam * flick, l[1] * st.beam, l[2], l[3], l[4], t);
            }
            // pilar de luz y brillo en el impacto
            Vector3f aimP = new Vector3f(st.aim);
            for (float[] l : new float[][]{{5.0f, 0.30f, 1f, 0.75f, 0.3f}, {10.0f, 0.12f, 1f, 0.5f, 0.12f}}) {
                prism(bv, m, aimP, new Vector3f(0, 1, 0), 90, l[0] * st.beam, l[1] * st.beam, l[2], l[3], l[4], t);
            }
            billboard(gv, m, aimP.add(0, 1.5f, 0, new Vector3f()), camL, 14 * st.beam, 0, 255, 170, 70, (int) (90 * st.beam));
            billboard(gv, m, aimP.add(0, 3.0f, 0, new Vector3f()), camL, 26 * st.beam, 0, 255, 140, 50, (int) (40 * st.beam));
            // ondas de choque continuas sobre el terreno
            VertexConsumer rg = buffers.getBuffer(FxRenderTypes.additive(tex("sf_ring")));
            for (int k = 0; k < 3; k++) {
                float ph = (((t - B0) / 54f) + k / 3f) % 1f;
                float rr = 4 + 30 * ss(ph);
                int al = (int) (255 * (1 - ph) * st.beam);
                Vector3f ctr = new Vector3f(st.aim).add(0, 0.3f, 0);
                quadCentered(rg, m, ctr, new Vector3f(rr, 0, 0), new Vector3f(0, 0, rr), 255, 225, 130, al);
            }
        }
    }

    static void billboard(VertexConsumer vc, Matrix4f m, Vector3f c, Vector3f camL, float r, float rot,
                                  int cr, int cg, int cb, int ca) {
        Vector3f f = new Vector3f(c).sub(camL).normalize();
        Vector3f right = new Vector3f(0, 1, 0).cross(f);
        if (right.lengthSquared() < 1e-5f) {
            right.set(1, 0, 0);
        }
        right.normalize();
        Vector3f up2 = new Vector3f(f).cross(right).normalize();
        quadCentered(vc, m, c, right.mul(r), up2.mul(r), cr, cg, cb, ca);
    }

    private static void quadCentered(VertexConsumer vc, Matrix4f m, Vector3f c, Vector3f ax, Vector3f ay,
                                     int r, int g, int b, int a) {
        a = Mth.clamp(a, 0, 255);
        v(vc, m, c.x - ax.x - ay.x, c.y - ax.y - ay.y, c.z - ax.z - ay.z, 0, 1, r, g, b, a);
        v(vc, m, c.x + ax.x - ay.x, c.y + ax.y - ay.y, c.z + ax.z - ay.z, 1, 1, r, g, b, a);
        v(vc, m, c.x + ax.x + ay.x, c.y + ax.y + ay.y, c.z + ax.z + ay.z, 1, 0, r, g, b, a);
        v(vc, m, c.x - ax.x + ay.x, c.y - ax.y + ay.y, c.z - ax.z + ay.z, 0, 0, r, g, b, a);
    }

    /** Rayo que parte de c: along = largo y dirección, across = semiancho. */
    static void quad(VertexConsumer vc, Matrix4f m, Vector3f c, Vector3f along, Vector3f across,
                             int r, int g, int b, int a) {
        a = Mth.clamp(a, 0, 255);
        v(vc, m, c.x - across.x, c.y - across.y, c.z - across.z, 0, 0, r, g, b, a);
        v(vc, m, c.x + across.x, c.y + across.y, c.z + across.z, 1, 0, r, g, b, a);
        v(vc, m, c.x + across.x + along.x, c.y + across.y + along.y, c.z + across.z + along.z, 1, 1, r, g, b, a);
        v(vc, m, c.x - across.x + along.x, c.y - across.y + along.y, c.z - across.z + along.z, 0, 1, r, g, b, a);
    }

    private static void v(VertexConsumer vc, Matrix4f m, float x, float y, float z, float u, float vv,
                          int r, int g, int b, int a) {
        vc.vertex(m, x, y, z).color(r, g, b, a).uv(u, vv).endVertex();
    }

    private static void prism(VertexConsumer vc, Matrix4f m, Vector3f start, Vector3f dir, float len, float radius,
                              float alpha, float r, float g, float b, float t) {
        if (radius < 0.02f || alpha < 0.01f) {
            return;
        }
        Vector3f ref = Math.abs(dir.y) > 0.95f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f e1 = new Vector3f(dir).cross(ref).normalize();
        Vector3f e2 = new Vector3f(dir).cross(e1).normalize();
        ParamMesh.surface(vc, m, (th, s, out) -> {
            float rr = radius * (0.92f + 0.08f * (float) Math.sin(s * 40 - t * 3)) * (s < 0.03f ? 0.5f + s / 0.06f : 1f);
            out.set(start).add(new Vector3f(dir).mul(len * s))
                    .add(new Vector3f(e1).mul((float) Math.cos(th + s * 3) * rr))
                    .add(new Vector3f(e2).mul((float) Math.sin(th + s * 3) * rr));
        }, 12, 28, 0, (float) (Math.PI * 2), 0, 1, (th, s, out) -> {
            out[0] = th / (float) Math.PI;
            out[1] = s * len / 9f - t * 0.35f;
        }, r * alpha, g * alpha, b * alpha, 1.0f, 0.3f);
    }

    private SunflowerFx() {
    }
}
