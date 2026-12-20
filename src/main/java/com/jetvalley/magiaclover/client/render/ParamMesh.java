package com.jetvalley.magiaclover.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Superficies paramétricas suaves con normales calculadas, para modelos orgánicos (tallos, hojas, pétalos). */
public final class ParamMesh {
    public interface Fn {
        void at(float u, float v, Vector3f out);
    }

    public interface UvFn {
        void at(float u, float v, float[] out);
    }

    private static final Vector3f LIGHT = new Vector3f(0.35f, 0.85f, 0.4f).normalize();

    /** Textura lineal sobre el rectángulo (tu0..tu1, tv0..tv1). */
    public static void surface(VertexConsumer vc, Matrix4f m, Fn fn, int nu, int nv,
                               float u0, float u1, float v0, float v1,
                               float tu0, float tu1, float tv0, float tv1,
                               float r, float g, float b, float a, float emissive) {
        surface(vc, m, fn, nu, nv, u0, u1, v0, v1,
                (u, v, out) -> {
                    out[0] = tu0 + (tu1 - tu0) * (u - u0) / (u1 - u0 == 0 ? 1 : u1 - u0);
                    out[1] = tv0 + (tv1 - tv0) * (v - v0) / (v1 - v0 == 0 ? 1 : v1 - v0);
                }, r, g, b, a, emissive);
    }

    public static void surface(VertexConsumer vc, Matrix4f m, Fn fn, int nu, int nv,
                               float u0, float u1, float v0, float v1, UvFn uv,
                               float r, float g, float b, float a, float emissive) {
        int w = nu + 1;
        int h = nv + 1;
        float[] pos = new float[w * h * 3];
        float[] col = new float[w * h * 4];
        float[] tex = new float[w * h * 2];
        Vector3f p = new Vector3f();
        Vector3f p1 = new Vector3f();
        Vector3f p2 = new Vector3f();
        Vector3f q1 = new Vector3f();
        Vector3f q2 = new Vector3f();
        float[] t = new float[2];
        float du = (u1 - u0) / nu;
        float dv = (v1 - v0) / nv;
        float eu = Math.abs(du) * 0.4f + 1e-4f;
        float ev = Math.abs(dv) * 0.4f + 1e-4f;
        for (int i = 0; i < w; i++) {
            float u = u0 + du * i;
            for (int j = 0; j < h; j++) {
                float v = v0 + dv * j;
                fn.at(u, v, p);
                fn.at(u + eu, v, p1);
                fn.at(u - eu, v, p2);
                fn.at(u, v + ev, q1);
                fn.at(u, v - ev, q2);
                p1.sub(p2);
                q1.sub(q2);
                p1.cross(q1);
                if (p1.lengthSquared() > 1e-12f) {
                    p1.normalize();
                } else {
                    p1.set(0, 1, 0);
                }
                float shade = 0.42f + 0.58f * Math.abs(p1.dot(LIGHT));
                shade = Math.min(1.25f, shade + emissive);
                int k = i * h + j;
                pos[k * 3] = p.x;
                pos[k * 3 + 1] = p.y;
                pos[k * 3 + 2] = p.z;
                col[k * 4] = r * shade;
                col[k * 4 + 1] = g * shade;
                col[k * 4 + 2] = b * shade;
                col[k * 4 + 3] = a;
                uv.at(u, v, t);
                tex[k * 2] = t[0];
                tex[k * 2 + 1] = t[1];
            }
        }
        for (int i = 0; i < nu; i++) {
            for (int j = 0; j < nv; j++) {
                put(vc, m, pos, col, tex, i * h + j);
                put(vc, m, pos, col, tex, (i + 1) * h + j);
                put(vc, m, pos, col, tex, (i + 1) * h + j + 1);
                put(vc, m, pos, col, tex, i * h + j + 1);
            }
        }
    }

    private static int c(float v) {
        return Math.max(0, Math.min(255, (int) (v * 255)));
    }

    private static void put(VertexConsumer vc, Matrix4f m, float[] pos, float[] col, float[] tex, int k) {
        vc.vertex(m, pos[k * 3], pos[k * 3 + 1], pos[k * 3 + 2])
                .color(c(col[k * 4]), c(col[k * 4 + 1]), c(col[k * 4 + 2]), c(col[k * 4 + 3]))
                .uv(tex[k * 2], tex[k * 2 + 1]).endVertex();
    }

    private ParamMesh() {
    }
}
