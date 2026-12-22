package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.BookType;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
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
    }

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

    private BroomModel() {
    }
}
