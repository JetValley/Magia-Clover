package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.network.GambitFxPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;

/**
 * Hidra del Diluvio Primordial (ultimate de Marea). El servidor manda el centro, una posición por tick de cada cabeza y los
 * muros de agua; el cliente dibuja el lago, la masa de agua de la que salen los cuellos, 7 cabezas que se parten en 14 y, al
 * final, la Cabeza Primordial gigante, más el tsunami que se expande.
 */
final class HydraFx {
    static final int PRIMORDIAL = 20;
    static final int MAIN = 7;

    // ------------------------------------------------------------------ altas
    static void body(GambitFxPacket p, List<WaterFx.Fx> list) {
        Hydra h = find(p.extra, list);
        if (h == null) {
            if (p.life < 0) {
                return;
            }
            h = new Hydra(p.extra, new Vec3(p.x, p.y, p.z));
            list.add(h);
            MagicCircles.groundCircle(7, h.c.add(0, 0.06, 0), 29f, 230);
            MagicCircles.groundCircle(7, h.c.add(0, 0.09, 0), 15f, 210, 12);
        }
        if (p.life < 0) {
            h.ending = true;
        }
        h.phase = (int) p.a;
        h.lastBody = h.age;
    }

    static void head(GambitFxPacket p, List<WaterFx.Fx> list) {
        int id = p.extra >> 5;
        int idx = p.extra & 31;
        Hydra h = find(id, list);
        if (h == null || idx >= h.hs.length) {
            return;
        }
        Head hd = h.hs[idx];
        if (p.life < 0) {
            if (hd != null && hd.alive) {
                hd.alive = false;
                hd.retireAge = h.age;
            }
            return;
        }
        if (hd == null || !hd.alive) {
            hd = new Head();
            hd.born = h.age;
            hd.prev = new Vec3(p.x, p.y, p.z);
            hd.cur = hd.prev;
            h.hs[idx] = hd;
        } else {
            hd.prev = hd.cur;
            hd.cur = new Vec3(p.x, p.y, p.z);
        }
        hd.updAge = h.age;
        hd.face.set(p.dx, p.dy, p.dz);
        if (hd.face.lengthSquared() < 1e-6f) {
            hd.face.set(0, 0, 1);
        }
        hd.face.normalize();
        hd.flags = (int) p.a;
        hd.scale = p.b;
    }

    static void shock(GambitFxPacket p, List<WaterFx.Fx> list) {
        list.add(new Shock(p));
    }

    static void blast(GambitFxPacket p, List<WaterFx.Fx> list) {
        Vec3 c = new Vec3(p.x, p.y, p.z);
        list.add(new WaterDragonFx.Blast(new GambitFxPacket(GambitFxPacket.WATER_BLAST, c, Vec3.ZERO, p.a, 0, p.life, 0)));
        float reach = Math.max(30f, p.b);
        float speed = 1.9f;
        int ticks = (int) ((reach - 8f) / speed);
        list.add(new Shock(new GambitFxPacket(GambitFxPacket.HYDRA_SHOCK, c, Vec3.ZERO, speed, 9f, ticks, 80)));
    }

    private static Hydra find(int id, List<WaterFx.Fx> list) {
        for (WaterFx.Fx f : list) {
            if (f instanceof Hydra h && h.id == id) {
                return h;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ cabeza
    static final class Head {
        boolean alive = true;
        Vec3 prev = Vec3.ZERO;
        Vec3 cur = Vec3.ZERO;
        int updAge;
        int born;
        int retireAge;
        final Vector3f face = new Vector3f(0, 0, 1);
        float scale = 1f;
        int flags;
        float jaw = 0.25f;
        float jawPrev = 0.25f;
    }

    // ================================================================== LA HIDRA
    static final class Hydra extends WaterFx.Fx {
        static final int RINGS = 6;
        static final int ANGS = 24;
        static final float LAKE = 27f;
        final int id;
        final Vec3 c;
        final Head[] hs = new Head[24];
        final float[][] gy = new float[RINGS + 1][ANGS + 1];
        int phase;
        int lastBody;
        float vortK;
        boolean ending;
        int endAge;

        Hydra(int id, Vec3 c) {
            this.id = id;
            this.c = c;
            this.pos = c;
            this.life = 100000;
        }

        @Override
        void tick(ClientLevel lv) {
            if (ending && ++endAge > 12) {
                life = -1;
                return;
            }
            if (!ending && age - lastBody > 120) {
                ending = true;
            }
            vortK += ((phase >= 3 ? 1f : 0f) - vortK) * 0.06f;
            if (age % 5 == 0) {
                for (int k = 0; k <= RINGS; k++) {
                    for (int a = 0; a <= ANGS; a++) {
                        float r = LAKE * k / RINGS;
                        double ang = a * Math.PI * 2 / ANGS;
                        float g = WaterFx.groundY(lv, c.x + Math.cos(ang) * r, c.y, c.z + Math.sin(ang) * r) - (float) c.y;
                        gy[k][a] = Mth.clamp(g, -3.5f, 1.4f) + 0.08f;
                    }
                }
            }
            for (int i = 0; i < hs.length; i++) {
                Head h = hs[i];
                if (h == null) {
                    continue;
                }
                if (!h.alive && age - h.retireAge > 6) {
                    hs[i] = null;
                    continue;
                }
                h.jawPrev = h.jaw;
                float target = (h.flags & 1) != 0 ? 0.95f : (h.flags & 8) != 0 ? 0.9f : (h.flags & 4) != 0 ? 0.8f : 0.24f;
                h.jaw += (target - h.jaw) * 0.3f;
                if ((h.flags & 1) != 0 && age % 2 == 0) {
                    Vec3 mouth = h.cur.add(h.face.x * 2.6f * h.scale, h.face.y * 2.6f * h.scale, h.face.z * 2.6f * h.scale);
                    for (int k = 0; k < 4; k++) {
                        lv.addParticle(ParticleTypes.SPLASH, mouth.x + (Math.random() - 0.5) * 1.5, mouth.y + (Math.random() - 0.5) * 1.5, mouth.z + (Math.random() - 0.5) * 1.5,
                                h.face.x * 0.5, h.face.y * 0.5 + 0.1, h.face.z * 0.5);
                    }
                }
            }
            if (!ending) {
                for (int i = 0; i < 6; i++) {
                    double a = Math.random() * Math.PI * 2;
                    double r = LAKE * (0.2 + 0.8 * Math.random());
                    lv.addParticle(ParticleTypes.SPLASH, c.x + Math.cos(a) * r, c.y + 0.3, c.z + Math.sin(a) * r, 0, 0.12, 0);
                }
                if (age < 30) {
                    for (int i = 0; i < 14; i++) {
                        double a = Math.random() * Math.PI * 2;
                        double r = Math.random() * 9;
                        lv.addParticle(ParticleTypes.SPLASH, c.x + Math.cos(a) * r, c.y + 0.5, c.z + Math.sin(a) * r, Math.cos(a) * 0.3, 0.5 + Math.random() * 0.5, Math.sin(a) * 0.3);
                    }
                }
            }
        }

        private float lakeY(float u, float v) {
            float fa = Mth.clamp(u / WaterMesh.TAU, 0f, 1f) * ANGS;
            float fr = Mth.clamp(v, 0f, 1f) * RINGS;
            int a0 = Math.min(ANGS - 1, (int) fa);
            int r0 = Math.min(RINGS - 1, (int) fr);
            float wa = fa - a0;
            float wr = fr - r0;
            float y0 = Mth.lerp(wa, gy[r0][a0], gy[r0][a0 + 1]);
            float y1 = Mth.lerp(wa, gy[r0 + 1][a0], gy[r0 + 1][a0 + 1]);
            return Mth.lerp(wr, y0, y1);
        }

        private static Vector3f bez(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float s, Vector3f out) {
            float q = 1f - s;
            float w0 = q * q * q;
            float w1 = 3f * q * q * s;
            float w2 = 3f * q * s * s;
            float w3 = s * s * s;
            return out.set(a.x * w0 + b.x * w1 + c.x * w2 + d.x * w3, a.y * w0 + b.y * w1 + c.y * w2 + d.y * w3, a.z * w0 + b.z * w1 + c.z * w2 + d.z * w3);
        }

        @Override
        void render(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
            final float t = time(pt);
            final float fadeAll = ending ? 1f - WaterMesh.smooth((endAge + pt) / 12f) : 1f;
            if (fadeAll <= 0.02f) {
                return;
            }
            final float grow = WaterMesh.ease(t / 38f);
            final float vort = vortK;
            WaterFx.pop(ps, c, cam);
            Matrix4f m = ps.last().pose();
            lake(buf, m, t, grow, vort, fadeAll);
            body(buf, m, t, grow, fadeAll);
            ps.popPose();
            // cuellos y cabezas (en coordenadas relativas a la cámara)
            Vector3f[] hp = new Vector3f[hs.length];
            Vector3f[] bp = new Vector3f[hs.length];
            float[] sc = new float[hs.length];
            float[] fd = new float[hs.length];
            for (int i = 0; i < hs.length; i++) {
                Head h = hs[i];
                if (h == null) {
                    continue;
                }
                float f = Mth.clamp(age - h.updAge + pt, 0f, 1f);
                Vec3 p = h.prev.lerp(h.cur, f);
                hp[i] = new Vector3f((float) (p.x - c.x), (float) (p.y - c.y), (float) (p.z - c.z));
                sc[i] = h.scale;
                float fi = WaterMesh.ease((age - h.born + pt) / 7f);
                float fo = h.alive ? 1f : 1f - WaterMesh.smooth((age - h.retireAge + pt) / 6f);
                fd[i] = fi * fo * fadeAll;
            }
            for (int pass = 0; pass < 3; pass++) {
                for (int i = 0; i < hs.length; i++) {
                    boolean main = i < MAIN;
                    boolean child = i >= MAIN && i < 2 * MAIN;
                    boolean prim = i == PRIMORDIAL;
                    if (hs[i] == null || hp[i] == null || fd[i] <= 0.02f) {
                        continue;
                    }
                    if ((pass == 0 && !main) || (pass == 1 && !prim) || (pass == 2 && !child)) {
                        continue;
                    }
                    Vector3f base = new Vector3f();
                    if (main) {
                        float a = i * WaterMesh.TAU / MAIN + 0.3f;
                        base.set(Mth.cos(a) * 4.4f, 10.5f * grow, Mth.sin(a) * 4.4f);
                    } else if (prim) {
                        base.set(0, 11.5f * grow, 0);
                    } else {
                        int par = i - MAIN;
                        if (par >= 0 && par < MAIN && hp[par] != null && bp[par] != null) {
                            neckPoint(bp[par], hp[par], hs[par], par, 0.58f, t, sc[par], base);
                        } else {
                            base.set(0, 10.5f * grow, 0);
                        }
                    }
                    bp[i] = base;
                    drawNeckAndHead(ps, buf, cam, i, base, hp[i], hs[i], sc[i], fd[i], t, pt);
                }
            }
        }

        /** Punto del cuello de una cabeza (para que de ahí salga la cabeza hija). */
        private void neckPoint(Vector3f base, Vector3f head, Head h, int idx, float s, float t, float sc, Vector3f out) {
            Vector3f[] cp = ctrl(base, head, h, idx);
            bez(cp[0], cp[1], cp[2], cp[3], s, out);
        }

        private Vector3f[] ctrl(Vector3f base, Vector3f head, Head h, int idx) {
            float d = base.distance(head);
            float l1 = Math.max(3f, 0.45f * d);
            float l2 = Math.max(2f, 0.38f * d);
            Vector3f p1 = new Vector3f(base.x, base.y + l1, base.z);
            if (idx < MAIN) {
                float a = idx * WaterMesh.TAU / MAIN + 0.3f;
                p1.add(Mth.cos(a) * 0.22f * d, 0, Mth.sin(a) * 0.22f * d);
            }
            Vector3f p2 = new Vector3f(head.x - h.face.x * l2, head.y - h.face.y * l2, head.z - h.face.z * l2);
            return new Vector3f[]{base, p1, p2, head};
        }

        private void drawNeckAndHead(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, int idx, Vector3f base, Vector3f head,
                                     Head h, float sc, float fade, float t, float pt) {
            final boolean prim = idx == PRIMORDIAL;
            final boolean child = idx >= MAIN && idx < 2 * MAIN;
            final Vector3f[] cp = ctrl(base, head, h, idx);
            Vector3f side = new Vector3f();
            new Vector3f(head).sub(base).cross(new Vector3f(0, 1, 0), side);
            if (side.lengthSquared() < 1e-4f) {
                side.set(1, 0, 0);
            }
            side.normalize();
            final Vector3f sd = side;
            final float ph = idx * 1.3f;
            final float wob = 0.5f * sc;
            final Vector3f tmp = new Vector3f();
            WaterMesh.PathFn neck = (s, out) -> {
                bez(cp[0], cp[1], cp[2], cp[3], s, tmp);
                float w = wob * Mth.sin(s * 5.5f - t * 0.16f + ph) * Mth.sin(s * 3.14159f);
                out.set(tmp.x + sd.x * w, tmp.y + sd.y * w, tmp.z + sd.z * w);
            };
            final int segs = child ? 12 : 18;
            WaterMesh.Frames fr = new WaterMesh.Frames(neck, segs);
            WaterMesh.RadFn rad = s -> sc * (prim ? 0.42f : 0.56f) * (0.98f - 0.14f * s + 0.05f * Mth.sin(s * 9f - t * 0.3f + ph)) * (0.3f + 0.7f * fade);
            float len = base.distance(head) * 1.1f;
            ps.pushPose();
            ps.translate(c.x - cam.x, c.y - cam.y, c.z - cam.z);
            Matrix4f m = ps.last().pose();
            WaterMesh.tube(WaterMesh.trans(buf, WaterMesh.FLOW), m, fr, s -> rad.at(s) * 0.8f, child ? 8 : 12, segs, 3, len / 3.4f, -t * 1.5f, 1.2f, 0.10f, 0.34f, 0.85f, 0.93f * fade, 0.06f);
            WaterMesh.tube(WaterMesh.trans(buf, WaterMesh.CELLS), m, fr, rad, child ? 12 : 18, segs, 5, len / 2.6f, -t * 0.55f, 0f, 0.55f, 0.82f, 1f, 0.8f * fade, 0.16f);
            if (!child) {
                WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, fr, s -> rad.at(s) * 1.22f, 10, segs, 2, len / 3.4f, -t * 2.6f, -1.2f, 0.3f, 0.62f, 1f, 0.16f * fade, 0.2f);
                Vector3f P = new Vector3f();
                Vector3f N = new Vector3f();
                Vector3f T = new Vector3f();
                Vector3f A = new Vector3f();
                Vector3f B = new Vector3f();
                Vector3f C = new Vector3f();
                int nf = prim ? 10 : 7;
                for (int k = 0; k < nf; k++) {
                    float s = 0.08f + 0.78f * k / (nf - 1f);
                    fr.pos(s, P);
                    fr.nrm(s, N);
                    fr.tan(s, T);
                    float rr = rad.at(s) * 0.92f;
                    float hgt = sc * (0.55f + 0.55f * (1f - s));
                    A.set(P.x + N.x * rr - T.x * 0.25f * sc, P.y + N.y * rr - T.y * 0.25f * sc, P.z + N.z * rr - T.z * 0.25f * sc);
                    B.set(P.x + N.x * rr + T.x * 0.9f * sc, P.y + N.y * rr + T.y * 0.9f * sc, P.z + N.z * rr + T.z * 0.9f * sc);
                    C.set(P.x + N.x * (rr + hgt) + T.x * 0.75f * sc, P.y + N.y * (rr + hgt) + T.y * 0.75f * sc, P.z + N.z * (rr + hgt) + T.z * 0.75f * sc);
                    WaterDragonFx.tri(WaterMesh.trans(buf, WaterMesh.CELLS), m, A, B, C, 0.85f, 0.96f, 1f, 0.78f * fade);
                }
            }
            // cabeza
            float jw = Mth.lerp(pt, h.jawPrev, h.jaw) + 0.03f * Mth.sin(t * 0.3f + idx);
            Vec3 cp2 = new Vec3(c.x + head.x, c.y + head.y, c.z + head.z);
            double dist = cp2.distanceTo(cam);
            int detail = (prim || (!child && dist < 90)) ? 2 : 1;
            WaterDragonFx.drawHead(buf, m, head, h.face, new Vector3f(0, 1, 0), sc, t + idx * 7f, fade, jw, detail);
            if ((h.flags & 2) != 0) {
                float pulse = 0.5f + 0.5f * Mth.sin(t * 0.3f);
                WaterMesh.sphere(WaterMesh.add(buf, WaterMesh.FLOW), m, head.x, head.y, head.z, 2.4f * sc * (0.9f + 0.15f * pulse), 0.05f, t, 1, t * 0.2f, 0f, 16, 10, 0.55f, 1f, 0.85f, 0.3f * fade, 0.5f);
            }
            ps.popPose();
        }

        // ------------------------------------------------------------------ lago
        private void lake(MultiBufferSource.BufferSource buf, Matrix4f m, float t, float grow, float vort, float fade) {
            final float rl = LAKE * WaterMesh.ease(t / 26f);
            if (rl < 0.5f) {
                return;
            }
            final float tw = vort * 7f;
            for (int layer = 0; layer < 2; layer++) {
                final int ly = layer;
                ParamMesh.surface(WaterMesh.trans(buf, ly == 0 ? WaterMesh.FLOW : WaterMesh.CELLS), m, (u, v, out) -> {
                    float r = rl * v;
                    float wave = 0.10f * Mth.sin(u * 7f + v * 12f - t * 0.35f) * v;
                    out.set(Mth.cos(u) * r, lakeY(u, v * rl / LAKE) + (ly == 0 ? 0f : 0.05f) + wave, Mth.sin(u) * r);
                }, 48, 12, 0f, WaterMesh.TAU, 0f, 1f, (u, v, o) -> {
                    if (ly == 0) {
                        o[0] = u / WaterMesh.TAU * 6f + v * tw + t * 0.012f * vort;
                        o[1] = v * 5f - t * (0.4f - 0.2f * vort);
                    } else {
                        o[0] = u / WaterMesh.TAU * 10f + v * tw * 0.7f;
                        o[1] = v * 8f - t * 0.12f;
                    }
                }, ly == 0 ? 0.28f : 0.6f, ly == 0 ? 0.6f : 0.85f, ly == 0 ? 0.96f : 1f, (ly == 0 ? 0.8f : 0.32f) * fade, ly == 0 ? 0.1f : 0.16f);
            }
            final float rr2 = rl;
            WaterMesh.PathFn edge = (s, out) -> {
                float a = s * WaterMesh.TAU;
                out.set(Mth.cos(a) * rr2, lakeY(a, rr2 / LAKE) + 0.22f, Mth.sin(a) * rr2);
            };
            WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, new WaterMesh.Frames(edge, 72), s -> 0.36f * fade, 6, 72, 1, 22f, t * 1.4f, 0f, 0.9f, 0.98f, 1f, 0.75f * fade, 0.3f);
            // ondas que salen del cuerpo
            for (int k = 0; k < 3; k++) {
                float ph = ((t * 0.018f) + k / 3f) % 1f;
                float rw = 5f + (rl - 5f) * ph;
                WaterMesh.ring(WaterMesh.add(buf, WaterMesh.FLOW), m, 0.25f, Math.max(0f, rw - 0.8f), rw, 0.1f, 8, 1f, t * 1.2f, 0.75f, 0.95f, 1f, 0.5f * (1f - ph) * fade, 0.3f);
            }
        }

        // ------------------------------------------------------------------ masa de agua central
        private void body(MultiBufferSource.BufferSource buf, Matrix4f m, float t, float grow, float fade) {
            final float Rb = 9.6f;
            final float Hb = 12.5f * grow;
            if (Hb < 0.2f) {
                return;
            }
            for (int layer = 0; layer < 2; layer++) {
                final int ly = layer;
                ParamMesh.surface(WaterMesh.trans(buf, ly == 0 ? WaterMesh.FLOW : WaterMesh.CELLS), m, (u, v, out) -> {
                    float el = v * 1.5708f * 0.985f;
                    float rr = Rb * (float) Math.pow(Mth.cos(el), 0.8) * (ly == 0 ? 1f : 1.03f) * (1f + 0.05f * Mth.sin(u * 6f + el * 7f - t * 0.25f));
                    float y = Mth.sin(el) * Hb * (1f + 0.02f * Mth.sin(u * 3f + t * 0.2f)) + (ly == 0 ? 0f : 0.05f);
                    out.set(Mth.cos(u) * rr, y, Mth.sin(u) * rr);
                }, 36, 14, 0f, WaterMesh.TAU, 0f, 1f, (u, v, o) -> {
                    o[0] = u / WaterMesh.TAU * (ly == 0 ? 3f : 3f);
                    o[1] = v * (ly == 0 ? 2.5f : 2f) - t * (ly == 0 ? 0.4f : 0.1f);
                }, ly == 0 ? 0.18f : 0.4f, ly == 0 ? 0.5f : 0.72f, ly == 0 ? 0.95f : 1f, (ly == 0 ? 0.93f : 0.3f) * fade, 0.1f);
            }
            // cascadas que bajan por los costados
            for (int k0 = 0; k0 < 10; k0++) {
                final int k = k0;
                final float a = k * WaterMesh.TAU / 10f + 0.2f;
                final float ca = Mth.cos(a);
                final float sa = Mth.sin(a);
                final float hb = Hb;
                WaterMesh.PathFn fall = (s, out) -> {
                    float r = 4.2f + 5.4f * (float) Math.pow(s, 0.8);
                    out.set(ca * r + 0.15f * Mth.sin(s * 8f - t * 0.3f + k), hb * 0.9f * (1f - s) * (1f - 0.1f * s) + 0.15f, sa * r);
                };
                WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, new WaterMesh.Frames(fall, 14), s -> 0.32f * (0.7f + 0.3f * s) * fade, 6, 14, 1, 3f, t * 3f, 0f, 0.85f, 0.97f, 1f, 0.7f * fade, 0.3f);
            }
            if (t < 34f) {
                WaterMesh.crown(WaterMesh.trans(buf, WaterMesh.FLOW), m, 16f, 9f, t / 34f, t, 0.85f, 0.96f, 1f, 0.8f);
            }
        }
    }

    // ================================================================== MURO DE AGUA EN EXPANSIÓN
    static final class Shock extends WaterFx.Fx {
        static final int N = 72;
        final Vec3 c;
        final float r0;
        final float speed;
        final float H;
        final int run;
        final float[] gy = new float[N + 1];

        Shock(GambitFxPacket p) {
            c = new Vec3(p.x, p.y, p.z);
            speed = p.a;
            H = p.b;
            run = Math.max(10, p.life);
            r0 = p.extra / 10f;
            life = run + 12;
            pos = c;
        }

        float radius(float t) {
            return r0 + speed * Math.min(t, run);
        }

        @Override
        void tick(ClientLevel lv) {
            float r = radius(age);
            for (int i = 0; i <= N; i++) {
                double a = i * Math.PI * 2 / N;
                gy[i] = WaterFx.groundY(lv, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r) - (float) c.y + 0.02f;
            }
            if (age <= run) {
                for (int k = 0; k < 16; k++) {
                    double a = Math.random() * Math.PI * 2;
                    int gi = (int) (a / (Math.PI * 2) * N);
                    lv.addParticle(ParticleTypes.SPLASH, c.x + Math.cos(a) * r, c.y + gy[gi] + H * 0.4 * Math.random(), c.z + Math.sin(a) * r, Math.cos(a) * 0.3, 0.2 + Math.random() * 0.2, Math.sin(a) * 0.3);
                }
            }
        }

        @Override
        void render(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
            float t = time(pt);
            float gr = WaterMesh.ease(t / 4f) * (1f - WaterMesh.smooth((t - run) / 10f));
            if (gr < 0.03f) {
                return;
            }
            final float h = H * gr;
            final float R = radius(t);
            final float[] pr = new float[2];
            WaterFx.pop(ps, c, cam);
            Matrix4f m = ps.last().pose();
            for (int layer = 0; layer < 2; layer++) {
                final float k = layer == 0 ? 1f : 0.88f;
                final float shift = layer == 0 ? 0f : -0.18f;
                ParamMesh.surface(WaterMesh.trans(buf, WaterMesh.FLOW), m, (u, q, out) -> {
                    WaterFx.profile(q, pr);
                    float env = 1f + 0.16f * Mth.sin(u * 13f + t * 0.3f) + 0.08f * Mth.sin(u * 31f - t * 0.5f);
                    float gi = Mth.clamp(u / WaterMesh.TAU, 0f, 1f) * N;
                    int i0 = Math.min(N - 1, (int) gi);
                    float g = Mth.lerp(gi - i0, gy[i0], gy[i0 + 1]);
                    float rr = R + pr[0] * h * 1.25f + shift * h + 0.1f * h * Mth.sin(u * 9f - t * 0.5f + q * 3f);
                    out.set(Mth.cos(u) * rr, g + pr[1] * h * env * k, Mth.sin(u) * rr);
                }, 96, 26, 0f, WaterMesh.TAU, 0f, 1f, (u, q, o) -> {
                    o[0] = u / WaterMesh.TAU * Math.max(8f, R * 0.7f);
                    o[1] = q * 2.2f - t * 0.4f;
                }, layer == 0 ? 0.72f : 0.3f, layer == 0 ? 0.9f : 0.55f, 1f, layer == 0 ? 0.72f : 0.5f, 0.12f);
            }
            final float[] pc = new float[2];
            WaterMesh.PathFn crest = (s, out) -> {
                float u = s * WaterMesh.TAU;
                WaterFx.profile(0.5f, pc);
                float env = 1f + 0.16f * Mth.sin(u * 13f + t * 0.3f) + 0.08f * Mth.sin(u * 31f - t * 0.5f);
                float gi = Mth.clamp(s, 0f, 1f) * N;
                int i0 = Math.min(N - 1, (int) gi);
                float g = Mth.lerp(gi - i0, gy[i0], gy[i0 + 1]);
                float rr = R + pc[0] * h * 1.25f + 0.1f * h * Mth.sin(u * 9f - t * 0.5f + 1.5f);
                out.set(Mth.cos(u) * rr, g + pc[1] * h * env, Mth.sin(u) * rr);
            };
            WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, new WaterMesh.Frames(crest, 96), s -> 0.34f * gr * (h / 5f) + 0.05f, 7, 96, 1, Math.max(12f, R * 0.5f), t * 2.2f, 0f, 0.95f, 1f, 1f, 0.85f, 0.3f);
            ParamMesh.surface(WaterMesh.trans(buf, WaterMesh.CELLS), m, (u, q, out) -> {
                float gi = Mth.clamp(u / WaterMesh.TAU, 0f, 1f) * N;
                int i0 = Math.min(N - 1, (int) gi);
                float g = Mth.lerp(gi - i0, gy[i0], gy[i0 + 1]);
                float rr = R + h * (0.1f + q * 1.3f) + 0.15f * Mth.sin(u * 6f + t * 0.3f);
                out.set(Mth.cos(u) * rr, g + 0.08f, Mth.sin(u) * rr);
            }, 96, 4, 0f, WaterMesh.TAU, 0f, 1f, (u, q, o) -> {
                o[0] = u / WaterMesh.TAU * Math.max(10f, R * 0.9f);
                o[1] = q * 1.5f - t * 0.1f;
            }, 0.9f, 0.97f, 1f, 0.5f * gr, 0.3f);
            ps.popPose();
        }
    }

    private HydraFx() {
    }
}
