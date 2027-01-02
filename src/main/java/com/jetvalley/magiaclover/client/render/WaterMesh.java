package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Herramientas de malla para los efectos de agua: tubos que siguen una trayectoria con marco sin torsión,
 * coronas de salpicadura y anillos planos. Todo usa las texturas de corriente ({@link #FLOW}) y celdas de espuma
 * ({@link #CELLS}) con el desplazamiento de UV animado, para que el agua se vea fluir y no quieta.
 */
final class WaterMesh {
    static final ResourceLocation FLOW = new ResourceLocation(MagiaClover.MODID, "textures/fx/water_flow.png");
    static final ResourceLocation CELLS = new ResourceLocation(MagiaClover.MODID, "textures/fx/water_cells.png");
    static final float TAU = (float) (Math.PI * 2);

    interface PathFn {
        void at(float s, Vector3f out);
    }

    interface RadFn {
        float at(float s);
    }

    static VertexConsumer trans(MultiBufferSource.BufferSource b, ResourceLocation tex) {
        return b.getBuffer(FxRenderTypes.translucent(tex));
    }

    static VertexConsumer add(MultiBufferSource.BufferSource b, ResourceLocation tex) {
        return b.getBuffer(FxRenderTypes.additive(tex));
    }

    static float ease(float x) {
        x = Mth.clamp(x, 0f, 1f);
        return 1f - (1f - x) * (1f - x) * (1f - x);
    }

    static float smooth(float x) {
        x = Mth.clamp(x, 0f, 1f);
        return x * x * (3f - 2f * x);
    }

    // ------------------------------------------------------------------ marcos sin torsión
    /** Muestras de una trayectoria con un marco (tangente, normal, binormal) que no gira bruscamente. */
    static final class Frames {
        final int k;
        final float[] p;
        final float[] t;
        final float[] n;
        final float[] b;

        Frames(PathFn path, int k) {
            this.k = k;
            p = new float[k * 3];
            t = new float[k * 3];
            n = new float[k * 3];
            b = new float[k * 3];
            Vector3f v = new Vector3f();
            for (int i = 0; i < k; i++) {
                path.at(i / (float) (k - 1), v);
                p[i * 3] = v.x;
                p[i * 3 + 1] = v.y;
                p[i * 3 + 2] = v.z;
            }
            for (int i = 0; i < k; i++) {
                int a = Math.max(0, i - 1);
                int c = Math.min(k - 1, i + 1);
                float dx = p[c * 3] - p[a * 3];
                float dy = p[c * 3 + 1] - p[a * 3 + 1];
                float dz = p[c * 3 + 2] - p[a * 3 + 2];
                float l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (l < 1e-6f) {
                    dx = i > 0 ? t[(i - 1) * 3] : 0;
                    dy = i > 0 ? t[(i - 1) * 3 + 1] : 1;
                    dz = i > 0 ? t[(i - 1) * 3 + 2] : 0;
                    l = 1;
                }
                t[i * 3] = dx / l;
                t[i * 3 + 1] = dy / l;
                t[i * 3 + 2] = dz / l;
            }
            // normal inicial: perpendicular a la tangente, lo más cercana a la vertical
            float tx = t[0];
            float ty = t[1];
            float tz = t[2];
            float rx = 0;
            float ry = 1;
            float rz = 0;
            if (Math.abs(ty) > 0.95f) {
                rx = 1;
                ry = 0;
            }
            float d = rx * tx + ry * ty + rz * tz;
            float nx = rx - d * tx;
            float ny = ry - d * ty;
            float nz = rz - d * tz;
            float nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            n[0] = nx / nl;
            n[1] = ny / nl;
            n[2] = nz / nl;
            for (int i = 0; i < k - 1; i++) {
                float v1x = p[(i + 1) * 3] - p[i * 3];
                float v1y = p[(i + 1) * 3 + 1] - p[i * 3 + 1];
                float v1z = p[(i + 1) * 3 + 2] - p[i * 3 + 2];
                float c1 = v1x * v1x + v1y * v1y + v1z * v1z;
                float rlx = n[i * 3];
                float rly = n[i * 3 + 1];
                float rlz = n[i * 3 + 2];
                float tlx = t[i * 3];
                float tly = t[i * 3 + 1];
                float tlz = t[i * 3 + 2];
                if (c1 > 1e-10f) {
                    float f1 = 2f / c1 * (v1x * rlx + v1y * rly + v1z * rlz);
                    rlx -= f1 * v1x;
                    rly -= f1 * v1y;
                    rlz -= f1 * v1z;
                    float f2 = 2f / c1 * (v1x * tlx + v1y * tly + v1z * tlz);
                    tlx -= f2 * v1x;
                    tly -= f2 * v1y;
                    tlz -= f2 * v1z;
                }
                float v2x = t[(i + 1) * 3] - tlx;
                float v2y = t[(i + 1) * 3 + 1] - tly;
                float v2z = t[(i + 1) * 3 + 2] - tlz;
                float c2 = v2x * v2x + v2y * v2y + v2z * v2z;
                if (c2 > 1e-10f) {
                    float f3 = 2f / c2 * (v2x * rlx + v2y * rly + v2z * rlz);
                    rlx -= f3 * v2x;
                    rly -= f3 * v2y;
                    rlz -= f3 * v2z;
                }
                n[(i + 1) * 3] = rlx;
                n[(i + 1) * 3 + 1] = rly;
                n[(i + 1) * 3 + 2] = rlz;
            }
            for (int i = 0; i < k; i++) {
                // binormal = t x n
                float bx = t[i * 3 + 1] * n[i * 3 + 2] - t[i * 3 + 2] * n[i * 3 + 1];
                float by = t[i * 3 + 2] * n[i * 3] - t[i * 3] * n[i * 3 + 2];
                float bz = t[i * 3] * n[i * 3 + 1] - t[i * 3 + 1] * n[i * 3];
                b[i * 3] = bx;
                b[i * 3 + 1] = by;
                b[i * 3 + 2] = bz;
            }
        }

        private void lerp(float[] a, float s, Vector3f out) {
            float f = Mth.clamp(s, 0f, 1f) * (k - 1);
            int i = Math.min(k - 2, (int) f);
            float w = f - i;
            out.set(a[i * 3] + (a[(i + 1) * 3] - a[i * 3]) * w,
                    a[i * 3 + 1] + (a[(i + 1) * 3 + 1] - a[i * 3 + 1]) * w,
                    a[i * 3 + 2] + (a[(i + 1) * 3 + 2] - a[i * 3 + 2]) * w);
        }

        void pos(float s, Vector3f o) {
            lerp(p, s, o);
        }

        void tan(float s, Vector3f o) {
            lerp(t, s, o);
            o.normalize();
        }

        void nrm(float s, Vector3f o) {
            lerp(n, s, o);
            o.normalize();
        }

        void bin(float s, Vector3f o) {
            lerp(b, s, o);
            o.normalize();
        }
    }

    private static final Vector3f P = new Vector3f();
    private static final Vector3f N = new Vector3f();
    private static final Vector3f B = new Vector3f();

    /**
     * Tubo de sección circular alrededor de la trayectoria. La textura da {@code turns} vueltas alrededor y {@code repeat}
     * repeticiones a lo largo; {@code scroll} la desplaza a lo largo (corriente) y {@code twist} la enrosca (en vueltas).
     */
    static void tube(VertexConsumer vc, Matrix4f m, Frames f, RadFn rad, int nu, int nv,
                     float turns, float repeat, float scroll, float twist,
                     float r, float g, float b, float a, float emissive) {
        ParamMesh.surface(vc, m, (u, v, out) -> {
            f.pos(v, P);
            f.nrm(v, N);
            f.bin(v, B);
            float rr = rad.at(Mth.clamp(v, 0f, 1f));
            float c = Mth.cos(u) * rr;
            float s = Mth.sin(u) * rr;
            out.set(P.x + N.x * c + B.x * s, P.y + N.y * c + B.y * s, P.z + N.z * c + B.z * s);
        }, nu, nv, 0f, TAU, 0f, 1f, (u, v, o) -> {
            o[0] = u / TAU * turns + twist * v;
            o[1] = v * repeat - scroll;
        }, r, g, b, a, emissive);
    }

    /** Anillo plano sobre un disco horizontal, centrado en el origen local. */
    static void ring(VertexConsumer vc, Matrix4f m, float y, float r0, float r1, float wave, float turns, float repeat, float scroll,
                     float r, float g, float b, float a, float emissive) {
        ParamMesh.surface(vc, m, (u, v, out) -> {
            float rr = Mth.lerp(v, r0, r1);
            float h = wave * Mth.sin(v * 3.14159f) * (0.6f + 0.4f * Mth.sin(u * 7f));
            out.set(Mth.cos(u) * rr, y + h, Mth.sin(u) * rr);
        }, 40, 3, 0f, TAU, 0f, 1f, (u, v, o) -> {
            o[0] = u / TAU * turns;
            o[1] = v * repeat - scroll;
        }, r, g, b, a, emissive);
    }

    /** Corona de salpicadura: lámina que sube y se abre en puntas. t01 = 0 al inicio, 1 al final. */
    static void crown(VertexConsumer vc, Matrix4f m, float radius, float height, float t01, float time,
                      float r, float g, float b, float a) {
        float e = ease(t01 * 1.4f);
        float fall = 1f - 0.75f * smooth(t01);
        ParamMesh.surface(vc, m, (u, v, out) -> {
            float rho = radius * e * (0.35f + 0.65f * v);
            float spike = 1f + 0.9f * v * v * v * Math.abs(Mth.sin(u * 6f + 0.7f));
            float y = height * Mth.sin(3.14159f * (float) Math.pow(v, 0.7)) * fall * spike;
            out.set(Mth.cos(u) * rho, y, Mth.sin(u) * rho);
        }, 36, 6, 0f, TAU, 0f, 1f, (u, v, o) -> {
            o[0] = u / TAU * 3f;
            o[1] = v * 1.4f - time * 0.5f;
        }, r, g, b, a * (1f - smooth(t01)), 0.25f);
    }

    /** Esfera (u = acimut, v = 0..1 de polo a polo) con ondulación de la superficie. */
    static void sphere(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float rad, float wob, float time,
                       float turns, float scroll, float spin, int nu, int nv,
                       float r, float g, float b, float a, float emissive) {
        ParamMesh.surface(vc, m, (u, v, out) -> {
            float th = v * 3.14159f;
            float rr = rad * (1f + wob * Mth.sin(th * 5f + u * 3f + time * 0.5f) * Mth.sin(u * 2f - time * 0.33f + th));
            out.set(cx + Mth.sin(th) * Mth.cos(u) * rr, cy + Mth.cos(th) * rr, cz + Mth.sin(th) * Mth.sin(u) * rr);
        }, nu, nv, 0f, TAU, 0f, 1f, (u, v, o) -> {
            o[0] = u / TAU * turns + spin;
            o[1] = v * 2f - scroll;
        }, r, g, b, a, emissive);
    }

    private WaterMesh() {
    }
}
