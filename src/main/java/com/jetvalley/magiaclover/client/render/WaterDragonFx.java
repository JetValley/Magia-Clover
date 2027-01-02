package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.network.GambitFxPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Dragón de Tormenta Marina (ultimate del libro de Agua) y su explosión. El servidor manda una posición de cabeza por tick;
 * el cliente guarda ese historial y dibuja el cuerpo como un tubo de agua que sigue el recorrido, con escamas de espuma
 * que fluyen hacia la cabeza, aletas dorsales, cuernos, bigotes y mandíbula que se abre al rugir.
 */
final class WaterDragonFx {
    private static final float STEP = 0.9f;

    // ------------------------------------------------------------------ alta de la cabeza
    static void head(GambitFxPacket p, List<WaterFx.Fx> list) {
        Dragon d = null;
        for (WaterFx.Fx f : list) {
            if (f instanceof Dragon dd && dd.id == p.extra) {
                d = dd;
                break;
            }
        }
        if (d == null) {
            if (p.life < 0) {
                return;
            }
            d = new Dragon(p.extra);
            list.add(d);
        }
        d.push(new Vec3(p.x, p.y, p.z), (int) p.a, p.b, p.life < 0);
    }

    // ------------------------------------------------------------------ marco de la cabeza
    private static final class Bas {
        final Vector3f o = new Vector3f();
        final Vector3f f = new Vector3f();
        final Vector3f u = new Vector3f();
        final Vector3f r = new Vector3f();

        void w(float a, float b, float c, Vector3f out) {
            out.set(o.x + f.x * a + u.x * b + r.x * c, o.y + f.y * a + u.y * b + r.y * c, o.z + f.z * a + u.z * b + r.z * c);
        }
    }

    static void tri(VertexConsumer vc, Matrix4f m, Vector3f a, Vector3f b, Vector3f c, float r, float g, float bl, float al) {
        vc.vertex(m, a.x, a.y, a.z).color(r, g, bl, al).uv(0f, 1f).endVertex();
        vc.vertex(m, b.x, b.y, b.z).color(r, g, bl, al).uv(1f, 1f).endVertex();
        vc.vertex(m, c.x, c.y, c.z).color(r, g, bl, al).uv(0.5f, 0f).endVertex();
        vc.vertex(m, c.x, c.y, c.z).color(r, g, bl, al).uv(0.5f, 0f).endVertex();
    }

    /** Cono con la base en {@code base}, apuntando a {@code axis} (unitario). */
    private static void cone(VertexConsumer vc, Matrix4f m, Vector3f base, Vector3f axis, float len, float rad,
                             float r, float g, float b, float a) {
        Vector3f e1 = new Vector3f();
        axis.cross(Math.abs(axis.y) > 0.9f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0), e1);
        e1.normalize();
        Vector3f e2 = new Vector3f();
        axis.cross(e1, e2);
        ParamMesh.surface(vc, m, (u, v, out) -> {
            float rr = rad * (1f - v);
            float c = Mth.cos(u) * rr;
            float s = Mth.sin(u) * rr;
            out.set(base.x + axis.x * v * len + e1.x * c + e2.x * s, base.y + axis.y * v * len + e1.y * c + e2.y * s, base.z + axis.z * v * len + e1.z * c + e2.z * s);
        }, 6, 2, 0f, WaterMesh.TAU, 0f, 1f, (u, v, o) -> {
            o[0] = u / WaterMesh.TAU;
            o[1] = v;
        }, r, g, b, a, 0.3f);
    }

    // ================================================================== EL DRAGÓN
    static final class Dragon extends WaterFx.Fx {
        final int id;
        final ArrayList<Vec3> pts = new ArrayList<>();
        int cur;
        int phase;
        float scale = 1f;
        boolean ending;
        int endAge;
        int sinceLast;
        float jaw = 0.2f;
        float jawPrev = 0.2f;

        Dragon(int id) {
            this.id = id;
            this.life = 100000;
        }

        void push(Vec3 p, int ph, float sc, boolean end) {
            if (end) {
                ending = true;
            } else {
                pts.add(p);
            }
            phase = ph;
            scale = Math.max(0.5f, sc);
            sinceLast = 0;
            if (pts.size() == 1) {
                pos = p;
            }
        }

        @Override
        void tick(ClientLevel lv) {
            if (pts.isEmpty()) {
                return;
            }
            boolean frozen = com.jetvalley.magiaclover.magic.DebugTune.V[13] >= 0;
            if (!frozen) {
                cur = Math.min(cur + 1, pts.size() - 1);
                sinceLast++;
                if (sinceLast > 50) {
                    ending = true;
                }
                if (ending) {
                    endAge++;
                    if (endAge > 12) {
                        life = -1;
                    }
                }
            }
            Vec3 h = pts.get(cur);
            pos = h;
            jawPrev = jaw;
            float target = phase == 3 ? 0.9f : phase == 2 ? 0.4f : 0.22f;
            jaw += (target - jaw) * 0.18f;
            if (!ending) {
                for (int i = 0; i < 3; i++) {
                    lv.addParticle(ParticleTypes.SPLASH, h.x + (Math.random() - 0.5) * 3.0 * scale, h.y + (Math.random() - 0.5) * 2.4 * scale, h.z + (Math.random() - 0.5) * 3.0 * scale, 0, 0.05, 0);
                }
                if (phase == 3) {
                    for (int i = 0; i < 6; i++) {
                        lv.addParticle(ParticleTypes.SPLASH, h.x + (Math.random() - 0.5) * 2.0, h.y + 1.0 + Math.random() * 1.5, h.z + (Math.random() - 0.5) * 2.0,
                                (Math.random() - 0.5) * 0.4, 0.3 + Math.random() * 0.3, (Math.random() - 0.5) * 0.4);
                    }
                }
            }
        }

        @Override
        void render(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
            if (pts.size() < 2) {
                return;
            }
            float t = time(pt);
            int c = cur;
            Vec3 cpos = pts.get(c);
            Vec3 h0 = c > 0 ? pts.get(c - 1) : cpos;
            Vec3 H = h0.lerp(cpos, pt);
            float fade = ending ? 1f - WaterMesh.smooth((endAge + pt) / 10f) : WaterMesh.ease((c + pt) / 6f);
            if (fade <= 0.02f) {
                return;
            }
            final Vec3 org = pts.get(0);
            // cuerpo: se remuestrea el historial cada STEP bloques desde la cabeza
            final float LB = 30f * scale;
            final float step = STEP * scale;
            ArrayList<Vector3f> body = new ArrayList<>();
            body.add(new Vector3f((float) (H.x - org.x), (float) (H.y - org.y), (float) (H.z - org.z)));
            Vec3 prev = H;
            double acc = 0;
            double next = step;
            boolean pinned = true;
            outer:
            for (int i = c - 1; i >= 0; i--) {
                Vec3 q = pts.get(i);
                double seg = q.distanceTo(prev);
                while (seg > 1e-6 && acc + seg >= next) {
                    if (next > LB) {
                        pinned = false;
                        break outer;
                    }
                    double f = (next - acc) / seg;
                    Vec3 s = prev.lerp(q, f);
                    body.add(new Vector3f((float) (s.x - org.x), (float) (s.y - org.y), (float) (s.z - org.z)));
                    next += step;
                }
                acc += seg;
                prev = q;
            }
            if (pinned) {
                Vec3 q = pts.get(0);
                Vector3f last = body.get(body.size() - 1);
                Vector3f qq = new Vector3f((float) (q.x - org.x), (float) (q.y - org.y), (float) (q.z - org.z));
                if (last.distance(qq) > 0.4f) {
                    body.add(qq);
                }
            }
            int n = body.size();
            if (n < 4) {
                return;
            }
            for (int pass = 0; pass < 3; pass++) {
                for (int i = 1; i < n - 1; i++) {
                    Vector3f a = body.get(i - 1);
                    Vector3f b = body.get(i);
                    Vector3f d = body.get(i + 1);
                    b.set((a.x + 2f * b.x + d.x) * 0.25f, (a.y + 2f * b.y + d.y) * 0.25f, (a.z + 2f * b.z + d.z) * 0.25f);
                }
            }
            final int nn = n;
            WaterMesh.PathFn path = (s, out) -> {
                float f = Mth.clamp(s, 0f, 1f) * (nn - 1);
                int i = Math.min(nn - 2, (int) f);
                float w = f - i;
                Vector3f a = body.get(i);
                Vector3f b = body.get(i + 1);
                out.set(a.x + (b.x - a.x) * w, a.y + (b.y - a.y) * w, a.z + (b.z - a.z) * w);
            };
            WaterMesh.Frames fr = new WaterMesh.Frames(path, n);
            final float Rmax = 1.7f * scale;
            final boolean pin = pinned;
            final float f0 = fade;
            WaterMesh.RadFn rad = s -> {
                float neck = 0.6f + 0.4f * WaterMesh.smooth(s / 0.14f);
                float taper = s < 0.5f ? 1f : 1f - 0.9f * WaterMesh.smooth((s - 0.5f) / 0.5f);
                float r = Rmax * neck * taper;
                if (pin) {
                    r = Mth.lerp(WaterMesh.smooth((s - 0.85f) / 0.15f), r, Rmax * 0.95f);
                }
                return Math.max(0.07f, r) * (0.3f + 0.7f * f0);
            };
            float len = (n - 1) * step;
            ps.pushPose();
            ps.translate(org.x - cam.x, org.y - cam.y, org.z - cam.z);
            Matrix4f m = ps.last().pose();
            // corazón oscuro, placas de espuma, corriente y resplandor
            WaterMesh.tube(WaterMesh.trans(buf, WaterMesh.FLOW), m, fr, s -> rad.at(s) * 0.78f, 14, n, 3, len / 3.4f, -t * 1.5f, 1.2f, 0.10f, 0.34f, 0.85f, 0.93f * fade, 0.06f);
            WaterMesh.tube(WaterMesh.trans(buf, WaterMesh.CELLS), m, fr, rad, 24, n, 6, len / 2.5f, -t * 0.55f, 0f, 0.55f, 0.82f, 1f, 0.80f * fade, 0.16f);
            WaterMesh.tube(WaterMesh.trans(buf, WaterMesh.FLOW), m, fr, s -> rad.at(s) * 1.05f, 18, n, 3, len / 3f, -t * 2.3f, 2f, 0.85f, 0.97f, 1f, 0.42f * fade, 0.18f);
            WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, fr, s -> rad.at(s) * 1.3f, 12, n, 2, len / 4f, -t * 1.7f, -1.4f, 0.3f, 0.6f, 1f, 0.15f * fade, 0.2f);
            // cintas de espuma que giran por el cuerpo
            for (int j = 0; j < 2; j++) {
                final float ph = j * 3.14159f;
                WaterMesh.PathFn rib = (s, out) -> {
                    path.at(s, out);
                    Vector3f nv = new Vector3f();
                    Vector3f bv = new Vector3f();
                    fr.nrm(s, nv);
                    fr.bin(s, bv);
                    float ang = s * 18f + t * 0.35f + ph;
                    float rr = rad.at(s) * 1.08f;
                    out.add((nv.x * Mth.cos(ang) + bv.x * Mth.sin(ang)) * rr, (nv.y * Mth.cos(ang) + bv.y * Mth.sin(ang)) * rr, (nv.z * Mth.cos(ang) + bv.z * Mth.sin(ang)) * rr);
                };
                WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, new WaterMesh.Frames(rib, n * 2), s -> 0.13f * scale * (1f - 0.6f * s), 5, n * 2, 1, len / 3f, -t * 2.6f, 0f, 0.92f, 0.98f, 1f, 0.7f * fade, 0.3f);
            }
            // aletas dorsales
            VertexConsumer fins = WaterMesh.trans(buf, WaterMesh.CELLS);
            Vector3f P = new Vector3f();
            Vector3f N = new Vector3f();
            Vector3f T = new Vector3f();
            Vector3f A = new Vector3f();
            Vector3f B = new Vector3f();
            Vector3f C = new Vector3f();
            for (float s = 0.04f; s < 0.94f; s += s < 0.5f ? 0.021f : 0.04f) {
                fr.pos(s, P);
                fr.nrm(s, N);
                fr.tan(s, T);
                float rr = rad.at(s) * 0.92f;
                float hgt = scale * (0.55f + 1.55f * (1f - WaterMesh.smooth(s / 0.45f))) * (s > 0.7f ? 0.6f : 1f);
                float sway = 0.18f * Mth.sin(s * 9f - t * 0.25f);
                A.set(P.x + N.x * rr - T.x * 0.25f * scale, P.y + N.y * rr - T.y * 0.25f * scale, P.z + N.z * rr - T.z * 0.25f * scale);
                B.set(P.x + N.x * rr + T.x * 0.95f * scale, P.y + N.y * rr + T.y * 0.95f * scale, P.z + N.z * rr + T.z * 0.95f * scale);
                C.set(P.x + N.x * (rr + hgt) + T.x * (0.8f + sway) * scale, P.y + N.y * (rr + hgt) + T.y * (0.8f + sway) * scale, P.z + N.z * (rr + hgt) + T.z * (0.8f + sway) * scale);
                tri(fins, m, A, B, C, 0.85f, 0.96f, 1f, 0.78f * fade);
            }
            // cabeza
            renderHead(buf, m, fr, rad, path, t, fade, body);
            // géiser en el círculo de invocación
            if (c < 46) {
                float k = c / 46f;
                ps.pushPose();
                ps.translate(0, 0, 0);
                WaterMesh.crown(WaterMesh.trans(buf, WaterMesh.FLOW), ps.last().pose(), 6.5f * scale, 3.6f * scale, k, t, 0.85f, 0.96f, 1f, 0.8f);
                ps.popPose();
                WaterMesh.ring(WaterMesh.trans(buf, WaterMesh.FLOW), m, 0.1f, 0f, 5.2f * scale * WaterMesh.ease(c / 8f), 0.08f, 8, 3f, t * 0.5f, 0.65f, 0.9f, 1f, 0.5f * (1f - WaterMesh.smooth((c - 20f) / 26f)) * fade, 0.1f);
            }
            ps.popPose();
        }

        private void renderHead(MultiBufferSource.BufferSource buf, Matrix4f m, WaterMesh.Frames fr, WaterMesh.RadFn rad,
                                WaterMesh.PathFn path, float t, float fade, ArrayList<Vector3f> body) {
            Vector3f o = new Vector3f();
            path.at(0f, o);
            Vector3f T = new Vector3f();
            Vector3f N = new Vector3f();
            fr.tan(0.05f, T);
            fr.nrm(0.05f, N);
            Vector3f f = new Vector3f(-T.x, -T.y, -T.z);
            final float jw = Mth.lerp(0.5f, jawPrev, jaw) + (phase == 3 ? 0.05f * Mth.sin(t * 1.2f) : 0.04f * Mth.sin(t * 0.3f));
            drawHead(buf, m, o, f, N, scale, t, fade, jw, 2);
        }
    }

    /**
     * Cabeza de dragón de agua: cráneo, hocico, mandíbula articulada ({@code jw} en radianes), colmillos, cuernos, bigotes y
     * ojos rojos. {@code o} es la base del cráneo, {@code fwd} hacia donde mira y {@code upHint} una pista de "arriba".
     * {@code detail} 2 = completa, 1 = reducida (menos polígonos y sin bigotes) para cabezas pequeñas o lejanas.
     */
    static void drawHead(MultiBufferSource.BufferSource buf, Matrix4f m, Vector3f o, Vector3f fwd, Vector3f upHint,
                         float sc, float t, float fade, float jw, int detail) {
        final Bas bs = new Bas();
        bs.o.set(o);
        bs.f.set(fwd).normalize();
        float dd = upHint.dot(bs.f);
        bs.u.set(upHint.x - bs.f.x * dd, upHint.y - bs.f.y * dd, upHint.z - bs.f.z * dd);
        if (bs.u.lengthSquared() < 1e-6f) {
            bs.u.set(0, 0, 1);
            dd = bs.u.dot(bs.f);
            bs.u.set(-bs.f.x * dd, -bs.f.y * dd, 1f - bs.f.z * dd);
        }
        bs.u.normalize();
        bs.f.cross(bs.u, bs.r);
        bs.r.normalize();
        drawHeadBas(buf, m, bs, sc, t, fade, jw, detail);
    }

    private static void drawHeadBas(MultiBufferSource.BufferSource buf, Matrix4f m, final Bas bs, final float sc, final float t,
                                    final float fade, final float jw, final int detail) {
        final int dv = detail >= 2 ? 1 : 2;
        {
            VertexConsumer fl = WaterMesh.trans(buf, WaterMesh.FLOW);
            VertexConsumer cl = WaterMesh.trans(buf, WaterMesh.CELLS);
            VertexConsumer ad = WaterMesh.add(buf, WaterMesh.FLOW);
            final Vector3f q = new Vector3f();
            // cráneo
            ParamMesh.surface(fl, m, (u, v, out) -> {
                float th = v * 3.14159f;
                bs.w((-0.15f + 1.35f * Mth.cos(th)) * sc, (0.1f + 0.95f * Mth.sin(th) * Mth.sin(u)) * sc, 1.0f * Mth.sin(th) * Mth.cos(u) * sc, out);
            }, 20 / dv, 12 / dv, 0f, WaterMesh.TAU, 0f, 1f, (u, v, o) -> {
                o[0] = u / WaterMesh.TAU * 2f;
                o[1] = v * 2f - t * 0.6f;
            }, 0.5f, 0.78f, 1f, 0.88f * fade, 0.12f);
            // hocico
            ParamMesh.surface(fl, m, (u, v, out) -> {
                float cf = 0.8f + 2.1f * v;
                float cu = 0.05f - 0.22f * v + 0.15f * v * v * v;
                float rr = 0.64f - 0.3f * v;
                float ru = 0.52f - 0.26f * v;
                bs.w(cf * sc, (cu + ru * Mth.sin(u)) * sc, rr * Mth.cos(u) * sc, out);
            }, 16 / dv, 8 / dv, 0f, WaterMesh.TAU, 0f, 1f, (u, v, o) -> {
                o[0] = u / WaterMesh.TAU * 2f;
                o[1] = v * 1.5f - t * 0.6f;
            }, 0.55f, 0.82f, 1f, 0.9f * fade, 0.1f);
            ParamMesh.surface(fl, m, (u, v, out) -> {
                float th = v * 3.14159f;
                bs.w((2.95f + 0.3f * Mth.cos(th)) * sc, (-0.14f + 0.26f * Mth.sin(th) * Mth.sin(u)) * sc, 0.3f * Mth.sin(th) * Mth.cos(u) * sc, out);
            }, 10 / dv, 6 / dv, 0f, WaterMesh.TAU, 0f, 1f, (u, v, o) -> {
                o[0] = u / WaterMesh.TAU;
                o[1] = v;
            }, 0.55f, 0.82f, 1f, 0.9f * fade, 0.1f);
            // mandíbula inferior (gira alrededor de la bisagra)
            final float cj = Mth.cos(jw);
            final float sj = Mth.sin(jw);
            ParamMesh.surface(fl, m, (u, v, out) -> {
                float cf = 0.55f + 1.95f * v;
                float cu = -0.42f - 0.08f * v;
                float rr = 0.52f - 0.26f * v;
                float ru = 0.3f - 0.15f * v;
                float lf = cf;
                float lu = cu + ru * Mth.sin(u);
                float hf = lf - 0.45f;
                float hu = lu + 0.3f;
                float nf = 0.45f + hf * cj + hu * sj;
                float nu2 = -0.3f - hf * sj + hu * cj;
                bs.w(nf * sc, nu2 * sc, rr * Mth.cos(u) * sc, out);
            }, 14 / dv, 7 / dv, 0f, WaterMesh.TAU, 0f, 1f, (u, v, o) -> {
                o[0] = u / WaterMesh.TAU * 2f;
                o[1] = v * 1.5f - t * 0.6f;
            }, 0.45f, 0.74f, 1f, 0.9f * fade, 0.1f);
            // colmillos
            Vector3f axDown = new Vector3f(-bs.u.x, -bs.u.y, -bs.u.z);
            for (int k = 0; k < (detail >= 2 ? 5 : 3); k++) {
                float v = 0.3f + 0.16f * k;
                float cf = 0.8f + 2.1f * v;
                float cu = 0.05f - 0.22f * v + 0.15f * v * v * v;
                float rr = 0.64f - 0.3f * v;
                float ru = 0.52f - 0.26f * v;
                float len = (k == 0 ? 0.62f : 0.34f) * sc;
                for (int sd = -1; sd <= 1; sd += 2) {
                    bs.w(cf * sc, (cu - ru * 0.85f) * sc, sd * rr * 0.78f * sc, q);
                    cone(ad, m, new Vector3f(q), axDown, len, 0.08f * sc, 1f, 1f, 1f, 0.95f * fade);
                    // colmillos de abajo, siguen a la mandíbula
                    float lf = 0.55f + 1.95f * (v * 0.85f);
                    float lu = -0.42f - 0.08f * v + 0.3f * 0.5f;
                    float hf = lf - 0.45f;
                    float hu = lu + 0.3f;
                    float nf = 0.45f + hf * cj + hu * sj;
                    float nu2 = -0.3f - hf * sj + hu * cj;
                    bs.w(nf * sc, nu2 * sc, sd * rr * 0.7f * sc, q);
                    Vector3f axUp = new Vector3f(bs.u.x * cj + bs.f.x * -sj, bs.u.y * cj + bs.f.y * -sj, bs.u.z * cj + bs.f.z * -sj);
                    cone(ad, m, new Vector3f(q), axUp, len * 0.8f, 0.07f * sc, 1f, 1f, 1f, 0.9f * fade);
                }
            }
            // cuernos
            for (int sd = -1; sd <= 1; sd += 2) {
                final int sgn = sd;
                WaterMesh.PathFn horn = (s, out) -> bs.w((-0.3f - 2.0f * s + 0.3f * s * s) * sc, (0.78f + 1.3f * s - 0.9f * s * s) * sc, sgn * (0.5f + 0.9f * s) * sc, out);
                WaterMesh.tube(cl, m, new WaterMesh.Frames(horn, 12), s -> (0.24f * (float) Math.pow(1f - s, 0.9) + 0.02f) * sc, 8 / dv, 12, 1, 2f, 0f, 0f, 0.93f, 0.98f, 1f, 0.95f * fade, 0.3f);
            }
            // bigotes largos que ondulan
            for (int sd = -1; sd <= 1 && detail >= 2; sd += 2) {
                final int sgn = sd;
                final float ph = sd * 1.3f;
                WaterMesh.PathFn whisk = (s, out) -> bs.w((2.3f - 5.2f * s) * sc, (-0.1f + 0.6f * Mth.sin(s * 3.14159f) + 0.4f * s * Mth.sin(s * 7f - t * 0.5f + ph)) * sc,
                        sgn * (0.4f + 1.8f * s + 0.35f * s * Mth.cos(s * 6f - t * 0.45f + ph)) * sc, out);
                WaterMesh.tube(ad, m, new WaterMesh.Frames(whisk, 20), s -> (0.075f * (1f - s) + 0.015f) * sc, 5, 20, 1, 4f, t * 2f, 0f, 0.75f, 0.93f, 1f, 0.8f * fade, 0.3f);
            }
            // ojos
            for (int sd = -1; sd <= 1; sd += 2) {
                bs.w(1.05f * sc, 0.45f * sc, sd * 0.6f * sc, q);
                WaterMesh.sphere(fl, m, q.x, q.y, q.z, 0.2f * sc, 0.02f, t, 1, 0, 0, 8, 6, 1f, 0.08f, 0.05f, 1f * fade, 1f);
                WaterMesh.sphere(ad, m, q.x, q.y, q.z, 0.38f * sc, 0.02f, t, 1, 0, 0, 8, 6, 1f, 0.12f, 0.06f, 0.4f * fade, 0.8f);
            }
        }
    }

    // ================================================================== EXPLOSIÓN
    static final class Blast extends WaterFx.Fx {
        final float R;
        final int rain;
        final float[] gAng = new float[14];
        final float[] gRad = new float[14];
        final float[] gT0 = new float[14];
        final float[] gH = new float[14];

        Blast(GambitFxPacket p) {
            pos = new Vec3(p.x, p.y, p.z);
            R = Math.max(10f, p.a);
            rain = Math.max(40, p.life);
            life = rain + 4;
            Random rng = new Random((long) (p.x * 31 + p.z * 17));
            for (int i = 0; i < gAng.length; i++) {
                gAng[i] = rng.nextFloat() * WaterMesh.TAU;
                gRad[i] = R * (0.15f + 0.75f * rng.nextFloat());
                gT0[i] = 2f + 14f * rng.nextFloat();
                gH[i] = 8f + 14f * rng.nextFloat();
            }
        }

        @Override
        void tick(ClientLevel lv) {
            if (age == 1) {
                for (int i = 0; i < 260; i++) {
                    double a = Math.random() * Math.PI * 2;
                    double sp = 0.3 + Math.random() * 1.4;
                    lv.addParticle(ParticleTypes.SPLASH, pos.x + Math.cos(a) * 3, pos.y + 0.5 + Math.random() * 2, pos.z + Math.sin(a) * 3, Math.cos(a) * sp, 0.3 + Math.random() * 0.9, Math.sin(a) * sp);
                }
                for (int i = 0; i < 70; i++) {
                    double a = Math.random() * Math.PI * 2;
                    double sp = 0.4 + Math.random() * 0.9;
                    lv.addParticle(ParticleTypes.CLOUD, pos.x, pos.y + 1, pos.z, Math.cos(a) * sp, 0.15 + Math.random() * 0.5, Math.sin(a) * sp);
                }
            }
            if (age < 16 && age % 2 == 0) {
                float rw = R * 1.2f * WaterMesh.ease(age / 16f);
                for (int i = 0; i < 40; i++) {
                    double a = Math.random() * Math.PI * 2;
                    lv.addParticle(ParticleTypes.SPLASH, pos.x + Math.cos(a) * rw, pos.y + 0.6, pos.z + Math.sin(a) * rw, Math.cos(a) * 0.4, 0.35, Math.sin(a) * 0.4);
                }
            }
            if (age >= 6 && age <= rain) {
                float k = 1f - (age - 6f) / Math.max(1f, rain - 6f);
                int n = 5 + (int) (30 * k);
                for (int i = 0; i < n; i++) {
                    double a = Math.random() * Math.PI * 2;
                    double r = Math.sqrt(Math.random()) * R;
                    lv.addParticle(ParticleTypes.RAIN, pos.x + Math.cos(a) * r, pos.y + 16 + Math.random() * 10, pos.z + Math.sin(a) * r, 0, -0.5, 0);
                }
                if (age % 2 == 0) {
                    for (int i = 0; i < 4; i++) {
                        double a = Math.random() * Math.PI * 2;
                        double r = Math.sqrt(Math.random()) * R * 0.85;
                        lv.addParticle(ParticleTypes.SPLASH, pos.x + Math.cos(a) * r, pos.y + 0.4, pos.z + Math.sin(a) * r, 0, 0.1, 0);
                    }
                }
            }
        }

        @Override
        void render(PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
            float t = time(pt);
            if (t > 110f) {
                return;
            }
            ps.pushPose();
            ps.translate(pos.x - cam.x, pos.y - cam.y, pos.z - cam.z);
            Matrix4f m = ps.last().pose();
            // columna de agua que cae desde lo alto
            if (t < 10f) {
                float top = 32f * (1f - WaterMesh.smooth(t / 9f));
                float rc = 3.5f + 1.6f * t / 9f;
                if (top > 0.6f) {
                    final float ft = top;
                    WaterMesh.PathFn col = (s, out) -> out.set(0.3f * Mth.sin(s * 5f + t), s * ft, 0.3f * Mth.cos(s * 4f + t));
                    WaterMesh.Frames cf = new WaterMesh.Frames(col, 12);
                    WaterMesh.tube(WaterMesh.trans(buf, WaterMesh.FLOW), m, cf, s -> rc * (1f + 0.12f * Mth.sin(s * 9f - t)), 24, 14, 3, ft / 3f, -t * 3.2f, 0f, 0.8f, 0.94f, 1f, 0.85f, 0.15f);
                    WaterMesh.tube(WaterMesh.trans(buf, WaterMesh.CELLS), m, cf, s -> rc * 1.12f, 20, 14, 5, ft / 3f, -t * 2.2f, 0f, 0.75f, 0.92f, 1f, 0.5f, 0.2f);
                    WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, cf, s -> rc * 1.4f, 16, 12, 2, ft / 4f, -t * 2.8f, 0f, 0.4f, 0.7f, 1f, 0.22f, 0.3f);
                }
            }
            // cúpula de agua que estalla y se deshace
            float dk = WaterMesh.ease(t / 11f);
            float dalpha = t < 26f ? 1f : 1f - WaterMesh.smooth((t - 26f) / 22f);
            if (dk > 0.01f && dalpha > 0.02f) {
                final float Rd = R * dk;
                final float sink = t < 24f ? 0f : (t - 24f) * 0.08f;
                for (int layer = 0; layer < 2; layer++) {
                    final int ly = layer;
                    ParamMesh.surface(WaterMesh.trans(buf, ly == 0 ? WaterMesh.CELLS : WaterMesh.FLOW), m, (u, v, out) -> {
                        float el = v * 1.5708f;
                        float rr = Rd * (ly == 0 ? 1f : 0.985f) * (1f + 0.02f * Mth.sin(u * 7f + el * 5f + t * 0.4f));
                        out.set(Mth.cos(el) * Mth.cos(u) * rr, Mth.sin(el) * rr * 0.85f - sink, Mth.cos(el) * Mth.sin(u) * rr);
                    }, 56, 20, 0f, WaterMesh.TAU, 0f, 1f, (u, v, o) -> {
                        if (ly == 0) {
                            o[0] = u / WaterMesh.TAU * 18f;
                            o[1] = v * 7f - t * 0.05f;
                        } else {
                            o[0] = u / WaterMesh.TAU * 9f;
                            o[1] = v * 4f - t * 0.3f;
                        }
                    }, ly == 0 ? 0.7f : 0.65f, ly == 0 ? 0.92f : 0.9f, 1f, (ly == 0 ? 0.5f : 0.3f) * dalpha, 0.16f);
                }
                final float rim = Rd;
                WaterMesh.PathFn edge = (s, out) -> out.set(Mth.cos(s * WaterMesh.TAU) * rim, 0.4f, Mth.sin(s * WaterMesh.TAU) * rim);
                WaterMesh.tube(WaterMesh.add(buf, WaterMesh.FLOW), m, new WaterMesh.Frames(edge, 90), s -> 1.3f * dalpha + 0.05f, 6, 90, 1, 40f, t * 1.5f, 0f, 0.9f, 0.98f, 1f, 0.7f * dalpha, 0.3f);
            }
            // ola que barre el suelo hacia fuera
            float wk = t / 18f;
            if (wk < 1.4f) {
                float rw = R * 1.25f * WaterMesh.ease(wk);
                float wd = Math.max(1.2f, 5f * (1f - 0.7f * Mth.clamp(wk, 0f, 1f)));
                float wh = 3.2f * (1f - WaterMesh.smooth(wk / 1.2f));
                float al = 1f - WaterMesh.smooth((wk - 0.7f) / 0.7f);
                WaterMesh.ring(WaterMesh.trans(buf, WaterMesh.FLOW), m, 0.15f, Math.max(0f, rw - wd), rw, wh, 24, 3f, t * 0.8f, 0.85f, 0.96f, 1f, 0.85f * al, 0.16f);
                WaterMesh.ring(WaterMesh.add(buf, WaterMesh.FLOW), m, 0.3f, Math.max(0f, rw - wd * 0.5f), rw, wh * 1.1f, 20, 2f, t * 1.2f, 0.6f, 0.85f, 1f, 0.35f * al, 0.3f);
                WaterMesh.ring(WaterMesh.trans(buf, WaterMesh.CELLS), m, 0.2f, 0f, rw * 0.98f, 0.05f, 24, 12f, t * 0.15f, 0.7f, 0.92f, 1f, 0.4f * al, 0.1f);
            }
            // géiseres
            for (int i = 0; i < gAng.length; i++) {
                float k = (t - gT0[i]) / 26f;
                if (k <= 0f || k >= 1f) {
                    continue;
                }
                float h = gH[i] * (float) Math.pow(Math.sin(k * 3.14159f), 0.7);
                if (h < 0.5f) {
                    continue;
                }
                final float gx = Mth.cos(gAng[i]) * gRad[i];
                final float gz = Mth.sin(gAng[i]) * gRad[i];
                final float hh = h;
                final int ii = i;
                WaterMesh.PathFn jet = (s, out) -> out.set(gx + 0.25f * Mth.sin(s * 5f + t * 0.4f + ii), s * hh, gz + 0.25f * Mth.cos(s * 4f + t * 0.4f));
                WaterMesh.tube(WaterMesh.trans(buf, WaterMesh.FLOW), m, new WaterMesh.Frames(jet, 10), s -> (1.0f - 0.45f * s) * (0.55f + 0.45f * Mth.sin(k * 3.14159f)), 10, 10, 2, hh / 3f, -t * 3f, 1f, 0.8f, 0.94f, 1f, 0.8f, 0.15f);
                ps.pushPose();
                ps.translate(gx, 0, gz);
                WaterMesh.crown(WaterMesh.trans(buf, WaterMesh.FLOW), ps.last().pose(), 2.6f, 1.2f, Mth.clamp(k * 2f, 0f, 1f), t, 0.85f, 0.96f, 1f, 0.7f);
                ps.popPose();
            }
            // cortina de lluvia que cae después
            float rk = Mth.clamp((t - 16f) / 10f, 0f, 1f) * (1f - WaterMesh.smooth((t - 60f) / 40f));
            if (rk > 0.02f) {
                final float Rr = R * 0.92f;
                ParamMesh.surface(WaterMesh.trans(buf, WaterMesh.FLOW), m, (u, v, out) -> out.set(Mth.cos(u) * Rr, v * 24f, Mth.sin(u) * Rr),
                        60, 3, 0f, WaterMesh.TAU, 0f, 1f, (u, v, o) -> {
                            o[0] = u / WaterMesh.TAU * 60f;
                            o[1] = v * 2f + t * 0.7f;
                        }, 0.8f, 0.93f, 1f, 0.2f * rk, 0.2f);
                final float Rr2 = R * 0.55f;
                ParamMesh.surface(WaterMesh.trans(buf, WaterMesh.FLOW), m, (u, v, out) -> out.set(Mth.cos(u) * Rr2, v * 24f, Mth.sin(u) * Rr2),
                        48, 3, 0f, WaterMesh.TAU, 0f, 1f, (u, v, o) -> {
                            o[0] = u / WaterMesh.TAU * 36f;
                            o[1] = v * 2f + t * 0.85f;
                        }, 0.8f, 0.93f, 1f, 0.17f * rk, 0.2f);
            }
            ps.popPose();
        }
    }

    private WaterDragonFx() {
    }
}
