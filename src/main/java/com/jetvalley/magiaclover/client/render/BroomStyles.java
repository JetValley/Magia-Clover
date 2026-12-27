package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.magic.BroomCosmetics;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Estilos de escoba de tienda: modelos completos (sin los detalles del grimorio) hechos con superficies paramétricas.
 * Marco del modelo (igual que BroomModel): +Z hacia adelante, la paja atrás. Cada estilo dibuja primero lo sólido y al final el brillo
 * (nunca se mezclan dos buffers a la vez).
 */
public final class BroomStyles {
    private static final ResourceLocation WHITE = SpellFx.fxTexture("sf_white");
    private static final ResourceLocation GLOW = SpellFx.fxTexture("king_glow");

    private BroomStyles() {
    }

    public static void draw(int style, MultiBufferSource buffers, Matrix4f m, float lum, float t, float sv, int seed) {
        if (!(buffers instanceof MultiBufferSource.BufferSource src)) {
            return;
        }
        switch (style) {
            case 1 -> rosa(src, m, lum, t, sv, seed);
            case 2 -> moto(src, m, lum, t, sv, seed);
            case 3 -> osario(src, m, lum, t, sv, seed);
            case 4 -> cristal(src, m, lum, t, sv, seed);
            case 5 -> realeza(src, m, lum, t, sv, seed);
            default -> {
            }
        }
    }

    public static int count() {
        return BroomCosmetics.STYLES.length;
    }

    // ------------------------------------------------------------------ geometría básica

    /** Tubo (o cono) entre dos puntos. */
    static void tube(VertexConsumer vc, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz, float r0, float r1,
                     float cr, float cg, float cb, int seg, float emis) {
        final Vector3f d = new Vector3f(bx - ax, by - ay, bz - az);
        if (d.lengthSquared() < 1e-8f) {
            return;
        }
        final Vector3f e1 = new Vector3f();
        d.normalize(new Vector3f()).cross(Math.abs(d.y) < 0.9f * d.length() ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0), e1).normalize();
        final Vector3f e2 = d.normalize(new Vector3f()).cross(e1, new Vector3f()).normalize();
        ParamMesh.surface(vc, m, (u, v, out) -> {
            float rad = r0 + (r1 - r0) * v;
            float c = Mth.cos(u) * rad;
            float s = Mth.sin(u) * rad;
            out.set(ax + d.x * v + e1.x * c + e2.x * s, ay + d.y * v + e1.y * c + e2.y * s, az + d.z * v + e1.z * c + e2.z * s);
        }, seg, 1, 0, Mth.TWO_PI, 0, 1, 0, 1, 0, 1, cr, cg, cb, 1f, emis);
    }

    /** Tubo cuyo radio sigue una curva (pico en el medio): cristales y espinas. */
    static void spindle(VertexConsumer vc, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz, float rmax, float pow,
                        float cr, float cg, float cb, int seg, float emis) {
        final Vector3f d = new Vector3f(bx - ax, by - ay, bz - az);
        if (d.lengthSquared() < 1e-8f) {
            return;
        }
        final Vector3f e1 = new Vector3f();
        d.normalize(new Vector3f()).cross(Math.abs(d.y) < 0.9f * d.length() ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0), e1).normalize();
        final Vector3f e2 = d.normalize(new Vector3f()).cross(e1, new Vector3f()).normalize();
        ParamMesh.surface(vc, m, (u, v, out) -> {
            float rad = rmax * (1f - (float) Math.pow(Math.abs(2f * v - 1f), pow));
            float c = Mth.cos(u) * rad;
            float s = Mth.sin(u) * rad;
            out.set(ax + d.x * v + e1.x * c + e2.x * s, ay + d.y * v + e1.y * c + e2.y * s, az + d.z * v + e1.z * c + e2.z * s);
        }, seg, 8, 0, Mth.TWO_PI, 0, 1, 0, 1, 0, 1, cr, cg, cb, 1f, emis);
    }

    /** Elipsoide. */
    static void ball(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float rx, float ry, float rz, float cr, float cg, float cb, float emis) {
        ParamMesh.surface(vc, m, (u, v, out) -> out.set(cx + rx * Mth.sin(v) * Mth.cos(u), cy + ry * Mth.cos(v), cz + rz * Mth.sin(v) * Mth.sin(u)),
                12, 7, 0, Mth.TWO_PI, 0, Mth.PI, 0, 1, 0, 1, cr, cg, cb, 1f, emis);
    }

    /** Toro (o un arco de él) con eje (nx,ny,nz). */
    static void ring(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float nx, float ny, float nz, float big, float small,
                     float a0, float a1, float cr, float cg, float cb, int nu, float emis) {
        final Vector3f n = new Vector3f(nx, ny, nz).normalize();
        final Vector3f e1 = new Vector3f();
        n.cross(Math.abs(n.y) < 0.9f ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0), e1).normalize();
        final Vector3f e2 = n.cross(e1, new Vector3f()).normalize();
        ParamMesh.surface(vc, m, (u, v, out) -> {
            float rc = Mth.cos(u);
            float rs = Mth.sin(u);
            float dx = e1.x * rc + e2.x * rs;
            float dy = e1.y * rc + e2.y * rs;
            float dz = e1.z * rc + e2.z * rs;
            float cv = Mth.cos(v) * small;
            float sv = Mth.sin(v) * small;
            out.set(cx + dx * (big + cv) + n.x * sv, cy + dy * (big + cv) + n.y * sv, cz + dz * (big + cv) + n.z * sv);
        }, nu, 6, a0, a1, 0, Mth.TWO_PI, 0, 1, 0, 1, cr, cg, cb, 1f, emis);
    }

    /** Corazón hinchado (en el plano XY, girando sobre Y). */
    static void heart(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz, float scale, float thick, float spin,
                      float cr, float cg, float cb, float emis) {
        final float cs = Mth.cos(spin);
        final float sn = Mth.sin(spin);
        for (int side = -1; side <= 1; side += 2) {
            final float sd = side;
            ParamMesh.surface(vc, m, (u, v, out) -> {
                float s3 = Mth.sin(u);
                float hx = 16f * s3 * s3 * s3 / 16f;
                float hy = (13f * Mth.cos(u) - 5f * Mth.cos(2f * u) - 2f * Mth.cos(3f * u) - Mth.cos(4f * u)) / 16f + 0.08f;
                float px = hx * scale * v;
                float py = hy * scale * v;
                float pz = sd * thick * (float) Math.sqrt(Math.max(0f, 1f - v * v));
                out.set(cx + px * cs + pz * sn, cy + py, cz - px * sn + pz * cs);
            }, 32, 5, 0, Mth.TWO_PI, 0, 1, 0, 1, 0, 1, cr, cg, cb, 1f, emis);
        }
    }


    /** Pluma o tira de tela: cinta plana de a a b con ancho que cambia (mode 0 = pluma con punta, 1 = jirón) y vaivén. */
    static void feather(VertexConsumer vc, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz,
                        float sx, float sy, float sz, float width, float curl, float wave, float t, float ph,
                        float cr, float cg, float cb, float emis, int mode) {
        ParamMesh.surface(vc, m, (u, v, out) -> {
            float prof = mode == 0 ? Mth.sin(Mth.PI * (float) Math.pow(v, 0.6f)) : (1f - 0.55f * v) * (0.85f + 0.15f * Mth.sin(v * 17f + ph));
            float w = (u - 0.5f) * width * prof + curl * v * v + wave * v * Mth.sin(t * 0.3f + v * 4f + ph);
            out.set(ax + (bx - ax) * v + sx * w, ay + (by - ay) * v + sy * w, az + (bz - az) * v + sz * w);
        }, 2, 9, 0, 1, 0, 1, 0, 1, 0, 1, cr, cg, cb, 1f, emis);
    }

    // ------------------------------------------------------------------ 1. Algodón de Azúcar

    private static void rosa(MultiBufferSource.BufferSource src, Matrix4f m, float L, float t, float sv, int seed) {
        float flap = Mth.clamp(sv * 0.9f, 0f, 0.5f);
        VertexConsumer s = src.getBuffer(FxRenderTypes.solid(WHITE));
        // mango de bastón de caramelo
        int segs = 14;
        float z0 = -0.55f;
        float z1 = 1.0f;
        for (int i = 0; i < segs; i++) {
            float za = z0 + (z1 - z0) * i / segs;
            float zb = z0 + (z1 - z0) * (i + 1) / segs;
            float ra = 0.03f - 0.007f * (za - z0) / (z1 - z0);
            float rb = 0.03f - 0.007f * (zb - z0) / (z1 - z0);
            boolean pink = i % 2 == 0;
            tube(s, m, 0, 0, za, 0, 0, zb + 0.004f, ra, rb, (pink ? 1f : 1f) * L, (pink ? 0.4f : 0.93f) * L, (pink ? 0.66f : 0.96f) * L, 10, 0.05f);
        }
        ball(s, m, 0, 0, 1.0f, 0.026f, 0.026f, 0.03f, 1f * L, 0.82f * L, 0.9f * L, 0.1f);
        // corazón girando en la punta
        heart(s, m, 0, 0.1f, 1.04f, 0.11f, 0.05f, t * 0.07f + seed, 1f, 0.28f * 1f, 0.55f, 0.28f);
        // lazo
        float sw = 0.1f * Mth.sin(t * 0.25f) + flap * 0.5f;
        ball(s, m, 0, 0.0f, -0.53f, 0.04f, 0.04f, 0.04f, 0.95f * L, 0.2f * L, 0.52f * L, 0.08f);
        for (int sd = -1; sd <= 1; sd += 2) {
            ball(s, m, sd * 0.075f, 0.018f, -0.5f, 0.06f, 0.035f, 0.022f, 1f * L, 0.3f * L, 0.62f * L, 0.1f);
            tube(s, m, sd * 0.02f, -0.01f, -0.55f, sd * (0.075f + sw * 0.4f), -0.15f, -0.68f - sw * 0.5f, 0.016f, 0.012f, 1f * L, 0.3f * L, 0.62f * L, 6, 0.08f);
        }
        // nube de algodón de azúcar
        for (int i = 0; i < 12; i++) {
            float ang = i * 2.399f + seed;
            float rr = 0.04f + 0.075f * ((i * 5) % 7) / 6f;
            float zc = -0.7f - 0.11f * (i % 5) - 0.04f * (i / 5);
            float rad = 0.1f + 0.018f * (i % 3) - 0.004f * (i / 4);
            float k = Mth.clamp((-zc - 0.65f) / 0.7f, 0f, 1f);
            float breathe = 1f + 0.05f * Mth.sin(t * 0.3f + i * 1.3f);
            float px = rr * Mth.cos(ang) + 0.015f * Mth.sin(t * 0.2f + i) + flap * 0.1f * k * Mth.sin(t * 0.5f + i);
            float py = rr * Mth.sin(ang) * 0.8f + 0.02f;
            ball(s, m, px, py, zc, rad * breathe, rad * breathe, rad * 1.05f * breathe,
                    (1f) * L, (0.58f + 0.3f * k + 0.1f * (i % 2)) * L, (0.78f + 0.18f * k) * L, 0.08f);
        }
        ball(s, m, 0f, 0.015f, -1.2f, 0.11f, 0.1f, 0.1f, 1f * L, 0.9f * L, 0.95f * L, 0.12f);
        VertexConsumer g = src.getBuffer(FxRenderTypes.additive(GLOW));
        float pulse = 0.7f + 0.3f * Mth.sin(t * 0.13f + seed);
        BroomModel.glowCross(g, m, 0f, 0.1f, 1.04f, 0.28f * pulse, 1f, 0.4f, 0.7f, 0.35f);
        BroomModel.glowCross(g, m, 0f, 0.01f, -0.95f, 0.65f, 1f, 0.55f, 0.8f, 0.16f);
        for (int i = 0; i < 6; i++) {
            float a = t * (0.06f + 0.01f * i) + i * 1.05f;
            float rr = 0.17f + 0.07f * Mth.sin(t * 0.05f + i);
            float tw = 0.5f + 0.5f * Mth.sin(t * 0.3f + i * 2f);
            BroomModel.glowCross(g, m, rr * Mth.cos(a), rr * Mth.sin(a) * 0.8f, -0.85f - 0.3f * ((i * 0.37f + t * 0.01f) % 1f), 0.06f * tw + 0.02f, 1f, i % 2 == 0 ? 0.7f : 0.95f, 0.9f, 0.9f);
        }
    }

    // ------------------------------------------------------------------ 2. Corcel de Maná (escoba motera)

    private static void wheel(VertexConsumer s, Matrix4f m, float cx, float cy, float cz, float R, float r, float spin, float L, float pulse) {
        // llanta de goma oscura + aro de maná brillante + rayos de rúnas giratorios
        ring(s, m, cx, cy, cz, 1, 0, 0, R, r, 0, Mth.TWO_PI, 0.06f * L, 0.07f * L, 0.09f * L, 28, 0f);
        ring(s, m, cx, cy, cz, 1, 0, 0, R - r * 0.55f, r * 0.42f, 0, Mth.TWO_PI, 0.15f, 0.9f * pulse, 1f, 28, 0.55f);
        ball(s, m, cx, cy, cz, 0.035f, 0.035f, 0.035f, 0.14f * L, 0.16f * L, 0.22f * L, 0.05f);
        for (int i = 0; i < 6; i++) {
            float a = spin + i * Mth.TWO_PI / 6f;
            tube(s, m, cx, cy, cz, cx, cy + (R - r * 0.9f) * Mth.cos(a), cz + (R - r * 0.9f) * Mth.sin(a), 0.008f, 0.006f, 0.2f, 0.85f * pulse, 1f, 5, 0.5f);
        }
        ring(s, m, cx, cy, cz, 1, 0, 0, 0.7f * R, 0.008f, 0, Mth.TWO_PI, 0.2f, 0.8f, 1f, 24, 0.5f);
    }

    private static void moto(MultiBufferSource.BufferSource src, Matrix4f m, float L, float t, float sv, int seed) {
        float spin = -t * (0.3f + sv * 1.6f);
        float pulse = 0.78f + 0.22f * Mth.sin(t * 0.2f + seed);
        VertexConsumer s = src.getBuffer(FxRenderTypes.solid(WHITE));
        float bodyR = 0.07f * L;
        float bodyG = 0.11f * L;
        float bodyB = 0.24f * L;
        // chasis: viga central que une las dos ruedas
        tube(s, m, 0, -0.02f, -0.55f, 0, 0.0f, 0.74f, 0.026f, 0.022f, bodyR + 0.03f, bodyG + 0.03f, bodyB + 0.04f, 10, 0.02f);
        // depósito carenado (azul medianoche con franja de maná)
        ball(s, m, 0, 0.055f, 0.42f, 0.085f, 0.07f, 0.2f, bodyR, bodyG + 0.02f * L, bodyB + 0.06f * L, 0.08f);
        ball(s, m, 0, 0.098f, 0.42f, 0.014f, 0.02f, 0.19f, 0.15f, 0.88f, 1f, 0.5f);
        // asiento
        ball(s, m, 0, 0.05f, -0.03f, 0.075f, 0.03f, 0.23f, 0.05f * L, 0.05f * L, 0.07f * L, 0.02f);
        ball(s, m, 0, 0.04f, -0.34f, 0.065f, 0.045f, 0.12f, bodyR, bodyG, bodyB, 0.05f);
        // tijera delantera (dos barras) y manubrio
        for (int sd = -1; sd <= 1; sd += 2) {
            tube(s, m, sd * 0.045f, 0.19f, 0.6f, sd * 0.045f, 0.0f, 0.78f, 0.012f, 0.012f, 0.62f * L, 0.66f * L, 0.74f * L, 8, 0.1f);
            tube(s, m, sd * 0.015f, 0.17f, 0.6f, sd * 0.2f, 0.2f, 0.62f, 0.011f, 0.011f, 0.62f * L, 0.66f * L, 0.74f * L, 8, 0.1f);
            tube(s, m, sd * 0.19f, 0.2f, 0.62f, sd * 0.25f, 0.2f, 0.58f, 0.019f, 0.019f, 0.04f * L, 0.04f * L, 0.05f * L, 8, 0f);
            ball(s, m, sd * 0.2f, 0.235f, 0.635f, 0.026f, 0.014f, 0.018f, 0.7f * L, 0.75f * L, 0.85f * L, 0.1f);
        }
        // faro
        ball(s, m, 0, 0.12f, 0.88f, 0.05f, 0.05f, 0.04f, 0.8f * L, 0.85f * L, 0.9f * L, 0.1f);
        ball(s, m, 0, 0.12f, 0.915f, 0.034f, 0.034f, 0.02f, 1f, 1f, 0.85f, 1f);
        tube(s, m, 0, 0.17f, 0.6f, 0, 0.13f, 0.86f, 0.012f, 0.012f, 0.62f * L, 0.66f * L, 0.74f * L, 8, 0.1f);
        // guardabarros trasero y farola roja
        ball(s, m, 0, 0.07f, -0.62f, 0.07f, 0.02f, 0.2f, bodyR, bodyG, bodyB, 0.06f);
        ball(s, m, 0, 0.05f, -0.84f, 0.03f, 0.022f, 0.025f, 1f, 0.15f, 0.18f, 1f);
        // ruedas de maná
        wheel(s, m, 0f, -0.01f, 0.8f, 0.2f, 0.034f, spin, L, pulse);
        wheel(s, m, 0f, 0.0f, -0.58f, 0.25f, 0.045f, spin * 0.85f, L, pulse);
        // escapes cromados (a cada lado) con la boca ensanchada
        float ex = 0.1f;
        for (int sd = -1; sd <= 1; sd += 2) {
            tube(s, m, sd * 0.06f, -0.02f, 0.1f, sd * ex, -0.04f, -0.5f, 0.02f, 0.028f, 0.72f * L, 0.75f * L, 0.82f * L, 10, 0.12f);
            tube(s, m, sd * ex, -0.04f, -0.5f, sd * (ex + 0.01f), -0.045f, -0.93f, 0.028f, 0.042f, 0.62f * L, 0.66f * L, 0.76f * L, 12, 0.12f);
            tube(s, m, sd * (ex + 0.01f), -0.045f, -0.93f, sd * (ex + 0.01f), -0.045f, -0.94f, 0.034f, 0.026f, 0.05f, 0.05f, 0.06f, 10, 0f);
        }
        // un penacho de plumas de recuerdo atado a la farola trasera
        for (int i = 0; i < 6; i++) {
            float a = (i - 2.5f) * 0.32f;
            float wv = 0.4f * Mth.sin(t * 0.3f + i) * Mth.clamp(sv * 1.5f + 0.3f, 0f, 1f);
            feather(s, m, 0, 0.05f, -0.84f, 0.1f * Mth.sin(a), 0.05f + 0.03f * Mth.cos(a * 2f), -1.12f - 0.06f * Mth.cos(a), Mth.cos(a), 0, Mth.sin(a), 0.05f, 0.02f * (i - 2.5f), wv * 0.06f, t, i,
                    (i % 2 == 0 ? 0.95f : 0.75f) * L, (i % 2 == 0 ? 0.8f : 0.95f) * L, (i % 2 == 0 ? 0.35f : 1f) * L, 0.1f, 0);
        }
        VertexConsumer g = src.getBuffer(FxRenderTypes.additive(GLOW));
        // llamas de los escapes: crecen con la velocidad
        float fl = 0.5f + Mth.clamp(sv * 1.5f, 0f, 1f);
        for (int sd = -1; sd <= 1; sd += 2) {
            float flick = 0.75f + 0.25f * Mth.sin(t * 0.9f + sd * 2f);
            for (int i = 0; i < 4; i++) {
                float k = i / 3f;
                BroomModel.glowCross(g, m, sd * (ex + 0.01f), -0.045f, -0.98f - k * 0.38f * fl, (0.17f - 0.07f * k) * flick, 0.25f + 0.5f * k, 0.8f - 0.3f * k, 1f, 0.7f * (1f - 0.55f * k));
            }
        }
        BroomModel.glowCross(g, m, 0, 0.12f, 0.93f, 0.3f * pulse, 1f, 0.97f, 0.8f, 0.55f);
        BroomModel.glowCross(g, m, 0, 0.05f, -0.86f, 0.12f, 1f, 0.2f, 0.25f, 0.6f);
        BroomModel.glowCross(g, m, 0f, 0f, 0.8f, 0.52f * pulse, 0.2f, 0.8f, 1f, 0.2f);
        BroomModel.glowCross(g, m, 0f, 0f, -0.58f, 0.62f * pulse, 0.2f, 0.8f, 1f, 0.2f);
    }

    // ------------------------------------------------------------------ 3. Osario

    private static void skull(VertexConsumer s, Matrix4f m, float cx, float cy, float cz, float k, float L, float jawOpen) {
        float br = 0.92f * L;
        float bg = 0.89f * L;
        float bb = 0.78f * L;
        // cráneo y mandíbula (la cara mira hacia +Z)
        ball(s, m, cx, cy + 0.01f * k, cz, 0.075f * k, 0.07f * k, 0.082f * k, br, bg, bb, 0.06f);
        ball(s, m, cx, cy - 0.052f * k - jawOpen * 0.01f, cz + 0.022f * k, 0.05f * k, 0.03f * k, 0.052f * k, br * 0.93f, bg * 0.93f, bb * 0.93f, 0.04f);
        // cuencas y nariz
        for (int sd = -1; sd <= 1; sd += 2) {
            ball(s, m, cx + sd * 0.03f * k, cy + 0.012f * k, cz + 0.066f * k, 0.022f * k, 0.026f * k, 0.014f * k, 0.03f, 0.03f, 0.035f, 0f);
        }
        ball(s, m, cx, cy - 0.022f * k, cz + 0.076f * k, 0.01f * k, 0.016f * k, 0.01f * k, 0.04f, 0.035f, 0.04f, 0f);
        // dientes
        for (int i = -2; i <= 2; i++) {
            ball(s, m, cx + i * 0.0095f * k, cy - 0.037f * k - jawOpen * 0.005f, cz + 0.07f * k, 0.0058f * k, 0.011f * k, 0.006f * k, br, bg, bb * 0.9f, 0.05f);
        }
    }

    private static void osario(MultiBufferSource.BufferSource src, Matrix4f m, float L, float t, float sv, int seed) {
        VertexConsumer s = src.getBuffer(FxRenderTypes.solid(WHITE));
        float br = 0.9f * L;
        float bg = 0.87f * L;
        float bb = 0.76f * L;
        float flow = Mth.clamp(sv * 1.2f, 0f, 0.8f);
        // jirones de tela negra que ondean con una veta violeta (en lugar de la paja)
        for (int i = 0; i < 14; i++) {
            float ang = i * 2.399f + seed;
            float rr = 0.1f + 0.05f * (i % 3);
            float tx = rr * Mth.cos(ang);
            float ty = rr * Mth.sin(ang) * 0.85f;
            float tz = -1.15f - 0.16f * ((i * 5) % 4) / 3f - flow * 0.12f;
            float k = (i % 2 == 0) ? 1f : 0.55f;
            feather(s, m, 0.01f * Mth.cos(ang), 0.01f * Mth.sin(ang), -0.55f, tx, ty, tz, -Mth.sin(ang), Mth.cos(ang), 0f, 0.075f, 0.02f * Mth.sin(i * 1.7f), 0.05f + flow * 0.05f, t, i * 1.3f,
                    (0.1f + 0.05f * k) * L, (0.1f + 0.03f * k) * L, (0.14f + 0.08f * k) * L, 0.02f, 1);
        }
        // mango de huesos: tres tramos con nudos
        float[] zs = {-0.55f, -0.05f, 0.45f, 0.95f};
        for (int i = 0; i < 3; i++) {
            tube(s, m, 0, 0, zs[i] + 0.02f, 0, 0, zs[i + 1] - 0.02f, 0.022f, 0.022f, br, bg, bb, 10, 0.05f);
            ball(s, m, 0.012f, 0, zs[i + 1], 0.038f, 0.03f, 0.032f, br, bg, bb, 0.05f);
            ball(s, m, -0.012f, 0, zs[i + 1] + 0.015f, 0.032f, 0.028f, 0.03f, br * 0.95f, bg * 0.95f, bb * 0.95f, 0.05f);
        }
        ball(s, m, 0, 0, -0.55f, 0.033f, 0.033f, 0.033f, br, bg, bb, 0.05f);
        // atadura de cuerda negra
        for (int i = 0; i < 3; i++) {
            ring(s, m, 0, 0, -0.52f - i * 0.04f, 0, 0, 1, 0.045f, 0.012f, 0, Mth.TWO_PI, 0.08f * L, 0.07f * L, 0.08f * L, 14, 0f);
        }
        // caja torácica: costillas alrededor del manojo
        for (int i = 0; i < 4; i++) {
            float zr = -0.64f - i * 0.1f;
            float rr = 0.095f - 0.012f * Math.abs(i - 1.3f);
            ring(s, m, 0, 0.01f, zr, 0, 0, 1, rr, 0.012f, 0.35f, Mth.TWO_PI - 0.35f, br * 0.95f, bg * 0.95f, bb * 0.95f, 16, 0.04f);
        }
        // calaveras pequeñas ensartadas como cuentas a lo largo del mango
        for (int i = 0; i < 3; i++) {
            skull(s, m, 0, 0.052f, 0.62f - i * 0.5f, 0.48f, L, 0f);
        }
        // calavera grande en la punta
        float jaw = 0.5f + 0.5f * Mth.sin(t * 0.17f + seed) + sv * 1.2f;
        float K = 1.55f;
        skull(s, m, 0, 0.0f, 1.0f + 0.1f * K, K, L, jaw);
        // calaveritas colgando de cordones
        for (int i = 0; i < 2; i++) {
            float ang = 0.32f * Mth.sin(t * 0.21f + i * 2.4f + seed) + Mth.clamp(sv * 0.9f, 0f, 0.7f);
            float len = 0.2f + 0.04f * i;
            float hz = 0.35f - i * 0.55f;
            float py = -0.025f - len * Mth.cos(ang);
            float pz = hz - len * Mth.sin(ang);
            tube(s, m, 0, -0.018f, hz, 0, py + 0.04f, pz, 0.004f, 0.004f, 0.07f, 0.07f, 0.08f, 5, 0f);
            skull(s, m, 0, py, pz, 0.8f, L, 0f);
        }
        VertexConsumer g = src.getBuffer(FxRenderTypes.additive(GLOW));
        float pulse = 0.7f + 0.3f * Mth.sin(t * 0.18f + seed);
        // ojos y llama espectral verde
        float cz = 1.0f + 0.1f * K;
        for (int sd = -1; sd <= 1; sd += 2) {
            BroomModel.glowCross(g, m, sd * 0.03f * K, 0.012f * K, cz + 0.06f * K, 0.1f * pulse, 0.45f, 1f, 0.55f, 0.95f);
        }
        BroomModel.glowCross(g, m, 0, 0.0f, cz, 0.3f, 0.35f, 1f, 0.5f, 0.16f);
        for (int i = 0; i < 8; i++) {
            float k = ((i * 0.31f + t * 0.014f) % 1f);
            float a = i * 2.1f + t * 0.03f;
            BroomModel.glowCross(g, m, 0.06f * Mth.cos(a) * (1f + k), 0.04f + 0.2f * k, -0.9f - 0.2f * (i % 3) - 0.1f * k, 0.17f * (1f - k) + 0.03f, 0.35f, 1f, 0.5f, 0.6f * (1f - k) + 0.1f);
        }
        BroomModel.glowCross(g, m, 0, 0.0f, -1.05f, 0.6f, 0.3f, 1f, 0.45f, 0.14f);
    }

    // ------------------------------------------------------------------ 4. Escarcha de Cristal

    private static void cristal(MultiBufferSource.BufferSource src, Matrix4f m, float L, float t, float sv, int seed) {
        VertexConsumer s = src.getBuffer(FxRenderTypes.solid(WHITE));
        float fr = Mth.clamp(sv * 0.8f, 0f, 0.4f);
        // mango facetado de zafiro con anillos de plata
        tube(s, m, 0, 0, -0.55f, 0, 0, 1.0f, 0.03f, 0.02f, 0.28f * L + 0.1f, 0.58f * L + 0.12f, 1f * L, 6, 0.35f);
        for (int i = 0; i < 4; i++) {
            float z = -0.45f + i * 0.4f;
            ring(s, m, 0, 0, z, 0, 0, 1, 0.034f - i * 0.003f, 0.007f, 0, Mth.TWO_PI, 0.85f * L, 0.92f * L, 1f * L, 12, 0.2f);
        }
        // cristal grande en la punta, apuntando hacia adelante
        spindle(s, m, 0, 0, 0.95f, 0, 0, 1.45f, 0.1f, 1.1f, 0.5f * L + 0.1f, 0.8f * L + 0.06f, 1f, 6, 0.3f);
        spindle(s, m, 0.05f, 0.03f, 0.95f, 0.16f, 0.12f, 1.25f, 0.045f, 1.1f, 0.6f * L + 0.1f, 0.86f * L + 0.05f, 1f, 6, 0.3f);
        spindle(s, m, 0.0f, 0.05f, 0.95f, 0.0f, 0.2f, 1.22f, 0.04f, 1.1f, 0.6f * L + 0.1f, 0.86f * L + 0.05f, 1f, 6, 0.3f);
        spindle(s, m, -0.05f, 0.02f, 0.95f, -0.16f, 0.1f, 1.22f, 0.042f, 1.1f, 0.6f * L + 0.1f, 0.86f * L + 0.05f, 1f, 6, 0.3f);
        // abanico de carámbanos en lugar de la paja
        for (int i = 0; i < 16; i++) {
            float ang = i * 2.399f + seed;
            float ring = (i % 4) / 3f;
            float len = 0.55f + 0.2f * ((i * 7) % 5) / 4f;
            float spread = 0.07f + 0.1f * ring;
            float bx = (spread + 0.06f * ring) * Mth.cos(ang) + fr * 0.15f * Mth.sin(t * 0.4f + i);
            float by = (spread + 0.06f * ring) * Mth.sin(ang) * 0.85f;
            float bz = -0.55f - len;
            float w = 0.024f + 0.012f * (i % 3);
            float k = 0.25f + 0.75f * ((i % 5) / 4f);
            spindle(s, m, 0.01f * Mth.cos(ang), 0.01f * Mth.sin(ang), -0.55f, bx, by, bz, w, 0.9f,
                    (0.5f + 0.4f * k) * L + 0.1f, (0.78f + 0.2f * k) * L + 0.05f, 1f, 6, 0.4f);
        }
        // fragmentos que flotan en órbita lenta
        for (int i = 0; i < 5; i++) {
            float a = t * (0.05f + 0.01f * i) + i * 1.26f;
            float rr = 0.17f + 0.06f * (i % 2);
            float zc = 0.6f - i * 0.28f + 0.05f * Mth.sin(t * 0.1f + i);
            float cx = rr * Mth.cos(a);
            float cy = rr * Mth.sin(a);
            float sz = 0.045f + 0.014f * (i % 3);
            spindle(s, m, cx - sz * 0.5f * Mth.cos(a * 2f), cy - sz * 0.5f, zc - sz, cx + sz * 0.5f * Mth.cos(a * 2f), cy + sz * 0.5f, zc + sz, 0.022f, 1f,
                    0.7f * L + 0.1f, 0.92f * L + 0.05f, 1f, 6, 0.5f);
        }
        VertexConsumer g = src.getBuffer(FxRenderTypes.additive(GLOW));
        float pulse = 0.7f + 0.3f * Mth.sin(t * 0.15f + seed);
        BroomModel.glowCross(g, m, 0, 0, 1.25f, 0.3f * pulse, 0.55f, 0.85f, 1f, 0.16f);
        BroomModel.glowCross(g, m, 0, 0, -0.95f, 0.8f, 0.6f, 0.88f, 1f, 0.16f);
        for (int i = 0; i < 6; i++) {
            float tw = Mth.clamp(Mth.sin(t * 0.22f + i * 1.9f), 0f, 1f);
            float a = i * 1.1f + t * 0.02f;
            BroomModel.glowCross(g, m, 0.2f * Mth.cos(a), 0.17f * Mth.sin(a), 0.7f - i * 0.4f, 0.1f * tw, 0.9f, 0.97f, 1f, 0.9f * tw);
        }
    }

    // ------------------------------------------------------------------ 5. Realeza Dorada

    private static void gem(VertexConsumer s, Matrix4f m, float x, float y, float z, float rad, float r, float g, float b) {
        ball(s, m, x, y, z, rad, rad, rad * 0.8f, r, g, b, 0.7f);
    }

    private static void realeza(MultiBufferSource.BufferSource src, Matrix4f m, float L, float t, float sv, int seed) {
        VertexConsumer s = src.getBuffer(FxRenderTypes.solid(WHITE));
        float flowR = Mth.clamp(sv * 1.2f, 0f, 0.7f);
        // penacho real: dos coronas de plumas (doradas, crema y alguna roja) que se abren detrás de la atadura
        for (int ringI = 0; ringI < 2; ringI++) {
            int n = ringI == 0 ? 10 : 8;
            for (int i = 0; i < n; i++) {
                float ang = i * Mth.TWO_PI / n + ringI * 0.4f + seed * 0.1f;
                float rr = ringI == 0 ? 0.19f : 0.1f;
                float tz = (ringI == 0 ? -1.3f : -1.08f) - flowR * 0.12f - 0.04f * (i % 3);
                float tx = rr * Mth.cos(ang);
                float ty = rr * Mth.sin(ang) * 0.9f;
                int kind = (i + ringI) % 4;
                float cr = (kind == 0 ? 1f : kind == 1 ? 1f : kind == 2 ? 0.95f : 0.85f) * L;
                float cg = (kind == 0 ? 0.78f : kind == 1 ? 0.95f : kind == 2 ? 0.55f : 0.15f) * L;
                float cb = (kind == 0 ? 0.25f : kind == 1 ? 0.82f : kind == 2 ? 0.2f : 0.2f) * L;
                feather(s, m, 0.01f * Mth.cos(ang), 0.01f * Mth.sin(ang), -0.55f, tx, ty, tz, -Mth.sin(ang), Mth.cos(ang), 0f, 0.15f, 0.025f * Mth.sin(i * 1.9f), 0.04f + flowR * 0.04f, t, i * 0.9f + ringI,
                        cr, cg, cb, 0.14f, 0);
            }
        }
        float gr = 1f * L;
        float gg = 0.8f * L;
        float gb = 0.26f * L;
        // mango de oro con cintas de gemas
        tube(s, m, 0, 0, -0.55f, 0, 0, 1.0f, 0.03f, 0.021f, gr, gg, gb, 12, 0.18f);
        for (int i = 0; i < 4; i++) {
            float z = 0.78f - i * 0.4f;
            ring(s, m, 0, 0, z, 0, 0, 1, 0.034f - 0.002f * i, 0.011f, 0, Mth.TWO_PI, gr, gg, gb, 16, 0.25f);
            float[][] col = {{1f, 0.1f, 0.2f}, {0.2f, 0.9f, 0.5f}, {0.2f, 0.5f, 1f}, {0.8f, 0.3f, 1f}};
            gem(s, m, 0, 0.042f, z, 0.016f, col[i][0], col[i][1], col[i][2]);
        }
        // espiral de alambre dorado
        for (int k = 0; k < 2; k++) {
            final int kk = k;
            ParamMesh.surface(s, m, (u, v, out) -> {
                float z = 0.95f - v * 1.4f;
                float ang = v * 20f + kk * Mth.PI + (u - 0.5f) * 0.4f;
                float rr = 0.035f - 0.006f * Mth.clamp((z + 0.55f) / 1.55f, 0f, 1f) + 0.003f;
                out.set(rr * Mth.cos(ang), rr * Mth.sin(ang), z);
            }, 2, 70, 0, 1, 0, 1, 0, 1, 0, 1, gr, gg, gb, 1f, 0.3f);
        }
        // corona en la punta: aro + cinco picos con gema
        ring(s, m, 0, 0, 0.99f, 0, 0, 1, 0.05f, 0.012f, 0, Mth.TWO_PI, gr, gg, gb, 20, 0.3f);
        for (int i = 0; i < 5; i++) {
            float a = i * Mth.TWO_PI / 5f + t * 0.01f;
            float cx = 0.05f * Mth.cos(a);
            float cy = 0.05f * Mth.sin(a);
            tube(s, m, cx, cy, 0.99f, cx * 1.15f, cy * 1.15f, 1.15f, 0.014f, 0.004f, gr, gg, gb, 6, 0.3f);
            gem(s, m, cx * 1.15f, cy * 1.15f, 1.16f, 0.012f, 1f, 0.2f, 0.3f);
        }
        gem(s, m, 0, 0, 1.06f, 0.035f, 0.9f, 0.05f, 0.2f);
        // borlas colgando de cordones
        for (int i = 0; i < 2; i++) {
            float ang = 0.3f * Mth.sin(t * 0.2f + i * 2f + seed) + Mth.clamp(sv * 0.9f, 0f, 0.7f);
            float hz = 0.5f - i * 0.55f;
            float len = 0.14f;
            float py = -0.03f - len * Mth.cos(ang);
            float pz = hz - len * Mth.sin(ang);
            tube(s, m, 0, -0.03f, hz, 0, py + 0.02f, pz, 0.005f, 0.005f, 0.8f * L, 0.12f * L, 0.2f * L, 5, 0.1f);
            ball(s, m, 0, py, pz, 0.026f, 0.03f, 0.026f, gr, gg, gb, 0.3f);
            tube(s, m, 0, py - 0.02f, pz, 0, py - 0.1f, pz - 0.04f * Mth.sin(ang), 0.018f, 0.006f, 0.85f * L, 0.12f * L, 0.2f * L, 8, 0.1f);
        }
        VertexConsumer g = src.getBuffer(FxRenderTypes.additive(GLOW));
        float pulse = 0.7f + 0.3f * Mth.sin(t * 0.14f + seed);
        BroomModel.glowCross(g, m, 0, 0, 1.08f, 0.3f * pulse, 1f, 0.82f, 0.3f, 0.4f);
        BroomModel.glowCross(g, m, 0, 0, -1.0f, 0.7f, 1f, 0.78f, 0.3f, 0.14f);
        for (int i = 0; i < 6; i++) {
            float tw = Mth.clamp(Mth.sin(t * 0.25f + i * 2.2f), 0f, 1f);
            float a = i * 1.05f + t * 0.025f;
            BroomModel.glowCross(g, m, 0.14f * Mth.cos(a), 0.12f * Mth.sin(a), 0.85f - i * 0.38f, 0.08f * tw, 1f, 0.9f, 0.5f, 0.9f * tw);
        }
    }
}
