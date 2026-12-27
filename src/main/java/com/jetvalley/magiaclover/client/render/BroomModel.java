package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.BookType;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.EnumMap;
import java.util.Map;

/**
 * Modelo BASE de la escoba (mango, paja y atadura) y registro de decoraciones por libro.
 * Cada libro nuevo solo agrega su decoración con {@link #register(BookType, Decorator)}.
 * Marco del modelo: +Z hacia adelante (punta del mango), la paja atrás.
 */
public final class BroomModel {
    private static final ResourceLocation WOOD = new ResourceLocation(MagiaClover.MODID, "textures/entity/broom_wood.png");
    private static final ResourceLocation STRAW = new ResourceLocation(MagiaClover.MODID, "textures/entity/broom_straw.png");
    private static final ResourceLocation ROPE = new ResourceLocation(MagiaClover.MODID, "textures/entity/broom_rope.png");

    /** Detalles propios de un libro sobre la escoba base (hojas, plumas, runas...). */
    public interface Decorator {
        void draw(MultiBufferSource.BufferSource src, Matrix4f m, float time, int seed);
    }

    private static final Map<BookType, Decorator> DECORATORS = new EnumMap<>(BookType.class);

    static {
        register(BookType.PLANTAS, BroomModel::vines);
        register(BookType.GODSPEED, BroomModel::bolts);
        register(BookType.REY_MALDITO, BroomModel::kingCurse);
        register(BookType.BARAJA, BroomModel::jesterTrinkets);
    }

    private static final ResourceLocation KING_SOLID = SpellFx.fxTexture("king_solid");
    private static final ResourceLocation KING_GLOW = SpellFx.fxTexture("king_glow");
    private static final ResourceLocation WHITE = SpellFx.fxTexture("sf_white");

    /** Datos del cuadro actual que el render de la escoba pasa a las decoraciones (velocidad visible y brillo ambiental 0..1). */
    public static float ctxSpeed;
    public static float ctxLum = 1f;

    public static void register(BookType type, Decorator decorator) {
        DECORATORS.put(type, decorator);
    }

    public static void decorate(BookType type, MultiBufferSource buffers, Matrix4f m, float time, int seed) {
        Decorator d = type == null ? null : DECORATORS.get(type);
        if (d != null && buffers instanceof MultiBufferSource.BufferSource src) {
            d.draw(src, m, time, seed);
        }
    }

    /** Dibuja el mango, la paja y la atadura. lum = brillo; cr/cg/cb = color ya multiplicado por el brillo. */
    public static void drawBase(MultiBufferSource buffers, Matrix4f m, float lum, float cr, float cg, float cb, float time, float sv) {
        VertexConsumer wood = buffers.getBuffer(FxRenderTypes.solid(WOOD));
        // mango: z de -0.55 (atado) a +1.0 (punta), radio que se afina
        ParamMesh.surface(wood, m, (u, v, out) -> {
            float r = 0.026f - 0.006f * Mth.clamp((v + 0.55f) / 1.55f, 0, 1);
            float wob = 0.003f * Mth.sin(v * 9f);
            out.set((r + wob) * Mth.cos(u), (r + wob) * Mth.sin(u), v);
        }, 14, 16, 0, Mth.TWO_PI, -0.55f, 1.0f, 0, 2, 0, 1, cr, cg, cb, 1f, 0f);
        // remate redondeado de la punta
        ParamMesh.surface(wood, m, (u, v, out) -> {
            float r = 0.020f * Mth.cos(v * Mth.HALF_PI);
            out.set(r * Mth.cos(u), r * Mth.sin(u), 1.0f + 0.03f * Mth.sin(v * Mth.HALF_PI));
        }, 10, 4, 0, Mth.TWO_PI, 0, 1, 0, 1, 0, 1, cr, cg, cb, 1f, 0f);
        drawStraw(buffers, m, cr, cg, cb, time, sv);
        // atadura de cuerda
        VertexConsumer rope = buffers.getBuffer(FxRenderTypes.solid(ROPE));
        for (int i = 0; i < 3; i++) {
            float z0 = -0.52f - i * 0.045f;
            ParamMesh.surface(rope, m, (u, v, out) -> {
                float r = 0.04f + 0.012f * Mth.sin(u * 3f);
                out.set(r * Mth.cos(u), r * Mth.sin(u), z0 + 0.015f * v);
            }, 14, 1, 0, Mth.TWO_PI, 0, 1, 0, 3, 0, 1, lum, lum, lum, 1f, 0f);
        }
    }

    /** Solo la paja (abanico de mechones): los estilos de tienda la reutilizan con otro color. */
    public static void drawStraw(MultiBufferSource buffers, Matrix4f m, float cr, float cg, float cb, float time, float sv) {
        // paja: abanico que se abre hacia atrás con mechones ondulados
        VertexConsumer straw = buffers.getBuffer(FxRenderTypes.solid(STRAW));
        float t = time * 0.2f;
        float flutter = Mth.clamp(sv * 0.8f, 0, 0.35f);
        ParamMesh.surface(straw, m, (u, v, out) -> {
            // v: 0 (atadura) .. 1 (puntas); u: ángulo
            float len = -0.5f - 0.75f * v;
            float rad = 0.03f + 0.16f * (float) Math.pow(v, 0.75f) * (1f - 0.18f * v * v);
            float ang = u + 0.12f * Mth.sin(v * 6f + u * 3f);
            float sway = flutter * v * v * Mth.sin(t * 2f + u * 2f + v * 3f) + 0.03f * v * Mth.sin(t + u);
            out.set(rad * Mth.cos(ang) + sway, rad * Mth.sin(ang) * 0.8f + 0.02f * v, len);
        }, 22, 12, 0, Mth.TWO_PI, 0, 1, 0, 2, 0, 1, cr, cg, cb, 1f, 0f);
        // cierre de la paja en las puntas
        ParamMesh.surface(straw, m, (u, v, out) -> {
            float rad = 0.145f * (1f - v);
            out.set(rad * Mth.cos(u), rad * Mth.sin(u) * 0.8f + 0.02f, -1.25f - 0.03f * v);
        }, 14, 3, 0, Mth.TWO_PI, 0, 1, 0, 1, 0, 1, cr, cg, cb, 1f, 0f);
    }

    /** Enredadera con hojas y florecitas que envuelve el mango de la escoba de Plantas. */
    private static void vines(MultiBufferSource.BufferSource src, Matrix4f m, float t, int seed) {
        VertexConsumer lv = src.getBuffer(FxRenderTypes.solid(SpellFx.fxTexture("sf_leaf")));
        for (int i = 0; i < 7; i++) {
            float z = 0.85f - i * 0.2f;
            float sd = i % 2 == 0 ? 1f : -1f;
            float sway = 0.12f * Mth.sin(t * 0.5f + i);
            SpellFx.drawLeaf(lv, m, new Vector3f(sd * 0.02f, 0.02f, z), new Vector3f(sd * 0.7f, 0.45f + sway, -0.35f).normalize(),
                    new Vector3f(0.2f, 0.9f, 0.3f).normalize(), 0.2f, 0.075f, 0.5f, t, 1f, 0.05f);
        }
        for (int i = 0; i < 3; i++) {
            float z = 0.7f - i * 0.45f;
            SpellFx.drawFlower(src, m, new Vector3f(i % 2 == 0 ? 0.05f : -0.05f, 0.075f, z), new Vector3f(0, 1, 0), 0.055f,
                    1f, t, seed + i * 3.1f, i % 3, 1f, 0.15f);
        }
    }

    /** Rayos azure que recorren la escoba Godspeed. */
    private static void bolts(MultiBufferSource.BufferSource src, Matrix4f m, float t, int seed) {
        VertexConsumer vc = src.getBuffer(FxRenderTypes.additive(new ResourceLocation(MagiaClover.MODID, "textures/fx/gs_bolt.png")));
        for (int k = 0; k < 4; k++) {
            java.util.Random r = new java.util.Random(seed * 31L + k * 7L + (int) (t / 2));
            int n = 7;
            float[] px = new float[n + 1];
            float[] py = new float[n + 1];
            float[] pz = new float[n + 1];
            float ang = k * 1.57f + t * 0.08f;
            for (int i = 0; i <= n; i++) {
                float f = i / (float) n;
                pz[i] = 0.95f - f * 2.1f;
                float rad = 0.05f + 0.14f * f * (0.5f + r.nextFloat());
                px[i] = (float) Math.cos(ang + f * 2f) * rad;
                py[i] = (float) Math.sin(ang + f * 2f) * rad;
            }
            for (int plane = 0; plane < 2; plane++) {
                float w = 0.035f;
                for (int i = 0; i < n; i++) {
                    float ox = plane == 0 ? w : 0;
                    float oy = plane == 0 ? 0 : w;
                    float u0 = i / (float) n;
                    float u1 = (i + 1) / (float) n;
                    float a = 0.9f * (1f - i / (float) n * 0.5f);
                    vc.vertex(m, px[i] - ox, py[i] - oy, pz[i]).color(0.35f, 0.85f, 1f, a).uv(u0, 0).endVertex();
                    vc.vertex(m, px[i] + ox, py[i] + oy, pz[i]).color(0.35f, 0.85f, 1f, a).uv(u0, 1).endVertex();
                    vc.vertex(m, px[i + 1] + ox, py[i + 1] + oy, pz[i + 1]).color(0.35f, 0.85f, 1f, a).uv(u1, 1).endVertex();
                    vc.vertex(m, px[i + 1] - ox, py[i + 1] - oy, pz[i + 1]).color(0.35f, 0.85f, 1f, a).uv(u1, 0).endVertex();
                }
            }
        }
    }


    // ------------------------------------------------------------------ Rey Maldito

    /** Rey Maldito: vendas con sellos atadas a la cuerda, un dedo momificado colgando, vetas rojas en el mango y tajos en la estela. */
    private static void kingCurse(MultiBufferSource.BufferSource src, Matrix4f m, float t, int seed) {
        float lum = Math.max(0.5f, ctxLum);
        float sv = ctxSpeed;
        float stream = Mth.clamp(sv * 1.4f, 0f, 0.5f);
        float pulse = 0.65f + 0.35f * Mth.sin(t * 0.12f + seed);
        // 1) vendas que ondean desde la atadura (unas manchadas de sangre)
        VertexConsumer cloth = src.getBuffer(FxRenderTypes.solid(KING_SOLID));
        for (int i = 0; i < 6; i++) {
            final float ang0 = i * Mth.TWO_PI / 6f + 0.35f;
            final float len = 0.55f + 0.12f * (i % 3);
            final float wid = 0.062f + 0.016f * (i % 2);
            final float ph = i * 1.9f + seed;
            final boolean blood = i % 3 == 0;
            final float cr = (blood ? 0.62f : 0.9f) * lum;
            final float cg = (blood ? 0.10f : 0.84f) * lum;
            final float cb = (blood ? 0.10f : 0.72f) * lum;
            ParamMesh.surface(cloth, m, (u, v, out) -> {
                float spread = 0.34f * (float) Math.pow(v, 0.8f) * (1f - stream * 0.5f);
                float flap = (0.045f + 0.06f * stream) * v * Mth.sin(t * (0.35f + stream) + ph + v * 6f);
                float a = ang0 + 0.5f * v * Mth.sin(ph + t * 0.05f) + flap * 3f;
                float rr = 0.05f + spread;
                float x = rr * Mth.cos(a);
                float y = rr * Mth.sin(a) - 0.12f * v * v * (1f - stream);
                float z = -0.52f - len * v;
                float w = (u - 0.5f) * wid * (1f - 0.55f * v);
                out.set(x - Mth.sin(a) * w, y + Mth.cos(a) * w, z);
            }, 2, 9, 0f, 1f, 0f, 1f, 0f, 1f, 0f, 1f, cr, cg, cb, 1f, 0f);
        }
        // 2) dedo momificado colgando de la punta del mango, atado con una cuerda
        float tilt = 0.28f * Mth.sin(t * 0.11f + seed) - Mth.clamp(sv * 0.9f, 0f, 0.7f);
        final float ct = Mth.cos(tilt);
        final float st = Mth.sin(tilt);
        final float bx = 0f;
        final float by = -0.07f;
        final float bz = 0.74f;
        ParamMesh.surface(cloth, m, (u, v, out) -> {
            float rr = 0.0045f;
            out.set(rr * Mth.cos(u), 0.022f - (0.022f + 0.07f) * v + rr * Mth.sin(u), bz);
        }, 5, 1, 0f, Mth.TWO_PI, 0f, 1f, 0f, 1f, 0f, 1f, 0.2f * lum, 0.1f * lum, 0.1f * lum, 1f, 0f);
        ParamMesh.surface(cloth, m, (u, v, out) -> {
            float s = v * 0.21f;
            float rr = 0.028f * (1f - 0.28f * v) * (1f + 0.12f * Mth.sin(v * 16f));
            // eje = (0, -cos, +sin); e1 = X; e2 = (0, sin, cos)
            out.set(bx + rr * Mth.cos(u), by - ct * s + rr * Mth.sin(u) * st, bz + st * s + rr * Mth.sin(u) * ct);
        }, 10, 6, 0f, Mth.TWO_PI, 0f, 1f, 0f, 1f, 0f, 1f, 0.82f * lum, 0.74f * lum, 0.6f * lum, 1f, 0f);
        ParamMesh.surface(cloth, m, (u, v, out) -> {
            float rr = 0.021f * Mth.cos(v * Mth.HALF_PI);
            float s = 0.21f + 0.018f * Mth.sin(v * Mth.HALF_PI);
            out.set(bx + rr * Mth.cos(u), by - ct * s + rr * Mth.sin(u) * st, bz + st * s + rr * Mth.sin(u) * ct);
        }, 8, 3, 0f, Mth.TWO_PI, 0f, 1f, 0f, 1f, 0f, 1f, 0.55f * lum, 0.06f * lum, 0.08f * lum, 1f, 0f);
        // 3) luz maldita: vetas rojas que laten en el mango, aura tras la paja, brasa en el dedo y tajos en la estela
        VertexConsumer glow = src.getBuffer(FxRenderTypes.additive(KING_GLOW));
        for (int i = 0; i < 4; i++) {
            final float z0 = 0.84f - i * 0.30f;
            final float flick = 0.55f + 0.45f * Mth.sin(t * 0.2f + i * 1.7f + seed);
            ParamMesh.surface(glow, m, (u, v, out) -> {
                float rr = 0.034f - 0.004f * Mth.clamp((0.55f - z0) / 1.5f, 0f, 1f);
                out.set(rr * Mth.cos(u), rr * Mth.sin(u), z0 + (v - 0.5f) * 0.05f);
            }, 12, 1, 0f, Mth.TWO_PI, 0f, 1f, (u, v, out) -> {
                out[0] = 0.5f;
                out[1] = v;
            }, 1f, 0.12f, 0.14f, 0.9f * flick, 0f);
        }
        glowCross(glow, m, 0f, 0f, -1.2f, 0.5f * pulse, 0.9f, 0.05f, 0.1f, 0.34f);
        glowCross(glow, m, 0f, 0f, -1.2f, 0.26f * pulse, 1f, 0.4f, 0.4f, 0.28f);
        glowCross(glow, m, bx, by - ct * 0.22f, bz + st * 0.22f, 0.2f + 0.05f * pulse, 1f, 0.1f, 0.12f, 0.75f);
        float k = Mth.clamp((sv - 0.45f) / 0.45f, 0f, 1f);
        if (k > 0.02f) {
            slashWake(glow, m, t, seed, sv, k, 1);
            // el cuerpo oscuro del tajo se ve también contra el cielo claro (el brillo aditivo se pierde de día)
            slashWake(src.getBuffer(FxRenderTypes.translucent(KING_GLOW)), m, t, seed, sv, k, 0);
        }
    }

    /** Tajos de maldición que se quedan atrás cuando la escoba del Rey Maldito va a toda velocidad. */
    private static void slashWake(VertexConsumer vc, Matrix4f m, float t, int seed, float sv, float k, int core) {
        for (int j = 0; j < 4; j++) {
            float ph = (t * 0.11f * (0.6f + sv) + j * 0.25f) % 1f;
            float z = -1.3f - ph * 2.6f;
            float rad = 0.34f + 0.7f * ph;
            float rot = j * 1.9f + seed;
            float al = k * (1f - ph) * (1f - ph);
            float span = 2.4f;
            int n = 12;
            float wd = (core == 1 ? 0.045f : 0.12f) * (1f - 0.5f * ph);
            float cr = core == 1 ? 1f : 0.62f;
            float cg = core == 1 ? 0.9f : 0.02f;
            float cb = core == 1 ? 0.9f : 0.07f;
            float aa = (core == 1 ? 0.95f : 0.75f) * al;
            for (int s = 0; s < n; s++) {
                float f0 = s / (float) n;
                float f1 = (s + 1) / (float) n;
                float a0 = rot - span / 2 + span * f0;
                float a1 = rot - span / 2 + span * f1;
                float tp0 = Mth.sin(Mth.PI * f0) * wd;
                float tp1 = Mth.sin(Mth.PI * f1) * wd;
                float z0 = z - 0.4f * (float) Math.pow(Math.abs(f0 - 0.5f) * 2f, 2);
                float z1 = z - 0.4f * (float) Math.pow(Math.abs(f1 - 0.5f) * 2f, 2);
                vc.vertex(m, (rad - tp0) * Mth.cos(a0), (rad - tp0) * Mth.sin(a0), z0).color(cr, cg, cb, aa).uv(0.5f, 0f).endVertex();
                vc.vertex(m, (rad + tp0) * Mth.cos(a0), (rad + tp0) * Mth.sin(a0), z0).color(cr, cg, cb, aa).uv(0.5f, 1f).endVertex();
                vc.vertex(m, (rad + tp1) * Mth.cos(a1), (rad + tp1) * Mth.sin(a1), z1).color(cr, cg, cb, aa).uv(0.5f, 1f).endVertex();
                vc.vertex(m, (rad - tp1) * Mth.cos(a1), (rad - tp1) * Mth.sin(a1), z1).color(cr, cg, cb, aa).uv(0.5f, 0f).endVertex();
            }
        }
    }

    // ------------------------------------------------------------------ Baraja del Bufón

    /** Baraja del Bufón: cinta carmesí y oro, cascabeles, dados colgando, cartas clavadas en la paja y una ficha dorada que gira. */
    private static void jesterTrinkets(MultiBufferSource.BufferSource src, Matrix4f m, float t, int seed) {
        float lum = Math.max(0.55f, ctxLum);
        float sv = ctxSpeed;
        float back = Mth.clamp(sv * 1.2f, 0f, 0.7f);
        // posiciones de lo que cuelga (péndulos que el viento echa hacia atrás)
        float[] dsx = {1f, -1f};
        Vec3[] dicePos = new Vec3[2];
        float[] dsw = new float[2];
        for (int i = 0; i < 2; i++) {
            float sw = 0.35f * Mth.sin(t * 0.22f + i * 2.1f + seed) + back;
            dsw[i] = sw;
            float L = 0.17f;
            dicePos[i] = new Vec3(0.035f * dsx[i] + 0.02f * dsx[i], -0.04f - L * Mth.cos(sw), -0.53f - 0.05f * i - L * Mth.sin(sw));
        }
        float[][] bellA = {{0.04f, -0.035f, -0.58f}, {-0.035f, -0.04f, -0.64f}, {0.0f, 0.045f, -0.55f}};
        Vec3[] bellPos = new Vec3[3];
        for (int i = 0; i < 3; i++) {
            float sw = 0.4f * Mth.sin(t * 0.3f + i * 1.3f + seed * 0.7f) + back;
            float L = 0.075f;
            float dir = bellA[i][1] > 0 ? 1f : -1f;
            bellPos[i] = new Vec3(bellA[i][0] * 1.3f, bellA[i][1] + dir * L * Mth.cos(sw), bellA[i][2] - L * Mth.sin(sw));
        }
        // 1) cinta en espiral y cuerdas y cascabeles (textura blanca teñida)
        VertexConsumer white = src.getBuffer(FxRenderTypes.solid(WHITE));
        for (int band = 0; band < 2; band++) {
            final int bd = band;
            float cr = band == 0 ? 0.88f : 1f;
            float cg = band == 0 ? 0.10f : 0.78f;
            float cb = band == 0 ? 0.20f : 0.22f;
            ParamMesh.surface(white, m, (u, v, out) -> {
                float z = 0.97f - v * 1.45f;
                float ang = v * 22f + bd * Mth.PI + (u - 0.5f) * 0.55f;
                float rr = 0.026f - 0.006f * Mth.clamp((z + 0.55f) / 1.55f, 0f, 1f) + 0.003f * Mth.sin(z * 9f) + 0.0045f;
                out.set(rr * Mth.cos(ang), rr * Mth.sin(ang), z);
            }, 2, 90, 0f, 1f, 0f, 1f, 0f, 1f, 0f, 1f, cr * lum, cg * lum, cb * lum, 1f, 0f);
        }
        for (int i = 0; i < 2; i++) {
            cord(white, m, 0.035f * dsx[i], -0.035f, -0.52f - 0.05f * i, (float) dicePos[i].x, (float) dicePos[i].y + 0.03f, (float) dicePos[i].z, 0.004f, 0.22f * lum, 0.05f * lum, 0.08f * lum);
        }
        for (int i = 0; i < 3; i++) {
            cord(white, m, bellA[i][0], bellA[i][1], bellA[i][2], (float) bellPos[i].x, (float) bellPos[i].y, (float) bellPos[i].z, 0.0035f, 0.9f * lum, 0.72f * lum, 0.2f * lum);
        }
        for (int i = 0; i < 3; i++) {
            final Vec3 c = bellPos[i];
            final float rs = 0.026f;
            // campana: esfera dorada con una franja oscura (la ranura)
            ParamMesh.surface(white, m, (u, v, out) -> out.set((float) c.x + rs * Mth.sin(v) * Mth.cos(u), (float) c.y + rs * Mth.cos(v) * 0.95f,
                    (float) c.z + rs * Mth.sin(v) * Mth.sin(u)), 10, 6, 0f, Mth.TWO_PI, 0.15f, Mth.PI, 0f, 1f, 0f, 1f,
                    1f * lum, 0.80f * lum, 0.24f * lum, 1f, 0.05f);
            ParamMesh.surface(white, m, (u, v, out) -> out.set((float) c.x + (rs + 0.002f) * Mth.sin(2.2f) * Mth.cos(u), (float) c.y + (rs + 0.002f) * Mth.cos(2.2f) * 0.95f + (v - 0.5f) * 0.004f,
                    (float) c.z + (rs + 0.002f) * Mth.sin(2.2f) * Mth.sin(u)), 10, 1, 0f, Mth.TWO_PI, 0f, 1f, 0f, 1f, 0f, 1f,
                    0.25f * lum, 0.16f * lum, 0.05f * lum, 1f, 0f);
        }
        // 2) dados colgando
        int faceA = 1 + Math.floorMod(seed, 6);
        for (int i = 0; i < 2; i++) {
            Quaternionf q = new Quaternionf().rotationYXZ(t * 0.04f + i * 1.7f + dsw[i], 0.5f + 0.25f * Mth.sin(t * 0.13f + i), 0.3f * i + 0.1f * Mth.sin(t * 0.17f));
            GambitFx.cube(src, m, Vec3.ZERO, dicePos[i], 0.085f, q, i == 0 ? faceA : 1 + (faceA + 2) % 6, (int) (255 * lum), (int) (255 * lum), (int) (255 * lum), 255);
        }
        // 3) cartas clavadas en la paja, aleteando
        VertexConsumer cards = src.getBuffer(FxRenderTypes.solid(GambitFx.CARDS));
        for (int i = 0; i < 4; i++) {
            float fl = 0.12f * Mth.sin(t * 0.3f + i * 1.7f) + back * 0.6f * (i % 2 == 0 ? 1f : -1f);
            float a = i * Mth.HALF_PI + 0.45f;
            float ca = Mth.cos(a);
            float sa = Mth.sin(a);
            float cz = -0.98f - 0.07f * (i % 2);
            float rc = 0.19f;
            Vec3 cen = new Vec3(ca * rc, sa * rc, cz);
            Vec3 h = new Vec3(ca * 0.11f, sa * 0.11f, 0);
            Vec3 w = new Vec3(-sa * Mth.sin(fl) * 0.075f, ca * Mth.sin(fl) * 0.075f, 0.075f * Mth.cos(fl));
            float u0 = (i % 5) / 5f;
            int c = (int) (255 * lum);
            GambitFx.quad(cards, m, Vec3.ZERO, cen.subtract(w).subtract(h), cen.add(w).subtract(h), cen.add(w).add(h), cen.subtract(w).add(h), u0, 0f, u0 + 0.2f, 0.5f, c, c, c, 255);
        }
        // 4) ficha dorada que gira colgando de la punta del mango
        float spin = t * 0.22f + seed;
        final Vector3f nrm = new Vector3f(Mth.cos(spin), 0f, Mth.sin(spin));
        final Vector3f e1 = new Vector3f(-Mth.sin(spin), 0f, Mth.cos(spin));
        final Vector3f cc = new Vector3f(0f, -0.115f + 0.01f * Mth.sin(t * 0.2f), 0.9f);
        final float cr0 = 0.075f;
        final float hh = 0.007f;
        VertexConsumer top = src.getBuffer(FxRenderTypes.solid(GambitFx.CHIP));
        for (int face = -1; face <= 1; face += 2) {
            final float fs = face;
            ParamMesh.surface(top, m, (u, v, out) -> {
                float rr = cr0 * v;
                out.set(cc.x + rr * Mth.cos(u) * e1.x + nrm.x * hh * fs, cc.y + rr * Mth.sin(u) + nrm.y * hh * fs, cc.z + rr * Mth.cos(u) * e1.z + nrm.z * hh * fs);
            }, 14, 1, 0f, Mth.TWO_PI, 0f, 1f, (u, v, out) -> {
                out[0] = 0.5f + 0.5f * v * Mth.cos(u);
                out[1] = 0.5f + 0.5f * v * Mth.sin(u);
            }, lum, lum, lum, 1f, 0.1f);
        }
        VertexConsumer edge = src.getBuffer(FxRenderTypes.solid(GambitFx.CHIP_SIDE));
        ParamMesh.surface(edge, m, (u, v, out) -> out.set(cc.x + cr0 * Mth.cos(u) * e1.x + nrm.x * hh * (2f * v - 1f), cc.y + cr0 * Mth.sin(u) + nrm.y * hh * (2f * v - 1f),
                cc.z + cr0 * Mth.cos(u) * e1.z + nrm.z * hh * (2f * v - 1f)), 14, 1, 0f, Mth.TWO_PI, 0f, 1f, 0f, 3f, 0f, 1f, lum, lum, lum, 1f, 0.1f);
        cord(src.getBuffer(FxRenderTypes.solid(WHITE)), m, 0f, 0.0f, 0.9f, 0f, cc.y + cr0, 0.9f, 0.0035f, 0.25f * lum, 0.05f * lum, 0.08f * lum);
        // 5) brillos: halo rosado tras la paja, destellos dorados en los cascabeles y confeti orbitando
        VertexConsumer glow = src.getBuffer(FxRenderTypes.additive(KING_GLOW));
        float pulse = 0.7f + 0.3f * Mth.sin(t * 0.14f + seed);
        glowCross(glow, m, 0f, 0f, -1.15f, 0.42f * pulse, 1f, 0.35f, 0.5f, 0.22f);
        glowCross(glow, m, (float) cc.x, cc.y, cc.z, 0.16f, 1f, 0.8f, 0.25f, 0.3f * pulse);
        for (int i = 0; i < 3; i++) {
            float tw = Mth.clamp(Mth.sin(t * 0.25f + i * 2.4f), 0f, 1f);
            glowCross(glow, m, (float) bellPos[i].x, (float) bellPos[i].y, (float) bellPos[i].z, 0.1f * tw, 1f, 0.9f, 0.5f, 0.7f * tw);
        }
        float[][] pal = {{0.95f, 0.15f, 0.3f}, {1f, 0.82f, 0.25f}, {1f, 0.95f, 0.85f}, {0.2f, 0.8f, 0.8f}};
        for (int i = 0; i < 6; i++) {
            float a = t * (0.07f + 0.01f * i) + i * 1.05f;
            float rr = 0.14f + 0.07f * Mth.sin(t * 0.05f + i);
            float[] c = pal[i % 4];
            glowCross(glow, m, rr * Mth.cos(a), rr * Mth.sin(a), -0.95f - 0.28f * ((i * 0.37f + t * 0.012f) % 1f), 0.045f, c[0], c[1], c[2], 0.85f);
        }
    }

    // ------------------------------------------------------------------ utilidades de dibujo

    /** Resplandor omnidireccional: tres planos cruzados con la textura de brillo. */
    static void glowCross(VertexConsumer vc, Matrix4f m, float x, float y, float z, float size, float r, float g, float b, float a) {
        float h = size * 0.5f;
        quadGlow(vc, m, x - h, y - h, z, x + h, y - h, z, x + h, y + h, z, x - h, y + h, z, r, g, b, a);
        quadGlow(vc, m, x, y - h, z - h, x, y - h, z + h, x, y + h, z + h, x, y + h, z - h, r, g, b, a);
        quadGlow(vc, m, x - h, y, z - h, x + h, y, z - h, x + h, y, z + h, x - h, y, z + h, r, g, b, a);
    }

    private static void quadGlow(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1,
                                 float x2, float y2, float z2, float x3, float y3, float z3, float r, float g, float b, float a) {
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(0f, 1f).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(1f, 1f).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(1f, 0f).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(0f, 0f).endVertex();
    }

    /** Cuerda fina entre dos puntos (dos cintas cruzadas con la textura blanca). */
    static void cord(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float w, float r, float g, float b) {
        int cr = (int) Mth.clamp(r * 255f, 0f, 255f);
        int cg = (int) Mth.clamp(g * 255f, 0f, 255f);
        int cb = (int) Mth.clamp(b * 255f, 0f, 255f);
        for (int p = 0; p < 2; p++) {
            float ox = p == 0 ? w : 0f;
            float oy = p == 0 ? 0f : w;
            vc.vertex(m, x0 - ox, y0 - oy, z0).color(cr, cg, cb, 255).uv(0.5f, 0.5f).endVertex();
            vc.vertex(m, x0 + ox, y0 + oy, z0).color(cr, cg, cb, 255).uv(0.5f, 0.5f).endVertex();
            vc.vertex(m, x1 + ox, y1 + oy, z1).color(cr, cg, cb, 255).uv(0.5f, 0.5f).endVertex();
            vc.vertex(m, x1 - ox, y1 - oy, z1).color(cr, cg, cb, 255).uv(0.5f, 0.5f).endVertex();
        }
    }

    private BroomModel() {
    }
}
