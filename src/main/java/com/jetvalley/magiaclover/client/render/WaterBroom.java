package com.jetvalley.magiaclover.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Escoba del Libro 6: una tabla de surf de agua viva con espuma, ondas y gotas en órbita. +Z hacia adelante. */
public final class WaterBroom {
    private static final ResourceLocation WHITE = SpellFx.fxTexture("sf_white");
    private static final ResourceLocation GLOW = SpellFx.fxTexture("king_glow");

    private WaterBroom() {
    }

    /** Medio ancho de la tabla en el punto v (0 cola .. 1 punta). */
    private static float halfW(float v) {
        return 0.27f * (float) Math.pow(Math.sin(Math.PI * Mth.clamp(v, 0f, 1f)), 0.55) + 0.012f;
    }

    public static void draw(MultiBufferSource buffers, Matrix4f m, float lum, float t, float sv, int seed) {
        float L = Math.max(0.6f, lum);
        float speed = Mth.clamp(sv, 0f, 1f);
        VertexConsumer glass = buffers.getBuffer(FxRenderTypes.translucent(WHITE));
        // cuerpo: dos capas de agua (cara inferior más oscura, cara superior clara)
        for (int layer = 0; layer < 2; layer++) {
            final boolean top = layer == 1;
            ParamMesh.surface(glass, m, (u, v, out) -> {
                float z = -0.95f + 1.9f * v;
                float w = halfW(v);
                float x = (u - 0.5f) * 2f * w;
                float tip = (float) Math.pow(Math.abs(2f * v - 1f), 3f);
                float wave = 0.012f * Mth.sin(v * 14f - t * 0.25f + u * 6f) * (top ? 1f : 0.4f);
                float y = (top ? 0.025f : -0.03f) + 0.14f * tip * (v > 0.5f ? 1f : 0.45f) - 0.05f * (1f - 4f * (u - 0.5f) * (u - 0.5f)) * (top ? 0f : 1f) + wave;
                out.set(x, y, z);
            }, 8, 24, 0f, 1f, 0f, 1f, 0f, 1f, 0f, 1f,
                    (top ? 0.45f : 0.12f) * L, (top ? 0.8f : 0.5f) * L, (top ? 1f : 0.9f) * L, top ? 0.78f : 0.9f, 0.25f);
        }
        // espuma en el borde y remolinos en la cubierta
        VertexConsumer foam = buffers.getBuffer(FxRenderTypes.additive(GLOW));
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 14; i++) {
                float v = i / 13f;
                float z = -0.95f + 1.9f * v;
                float w = halfW(v);
                float tip = (float) Math.pow(Math.abs(2f * v - 1f), 3f);
                float y = 0.03f + 0.14f * tip * (v > 0.5f ? 1f : 0.45f);
                BroomModel.glowCross(foam, m, side * w, y, z, 0.07f + 0.02f * Mth.sin(t * 0.3f + i), 0.7f, 0.95f, 1f, 0.5f);
            }
        }
        for (int i = 0; i < 5; i++) {
            float v = 0.15f + i * 0.17f;
            float z = -0.95f + 1.9f * v;
            float ox = 0.12f * Mth.sin(t * 0.12f + i * 1.7f + seed);
            BroomModel.glowCross(foam, m, ox, 0.05f, z, 0.1f, 0.5f, 0.9f, 1f, 0.22f);
        }
        BroomModel.glowCross(foam, m, 0f, 0.16f, 0.93f, 0.26f, 0.5f, 0.95f, 1f, 0.5f);
        BroomModel.glowCross(foam, m, 0f, -0.02f, 0f, 0.95f, 0.2f, 0.6f, 1f, 0.12f);
        // estela de espuma que se estira con la velocidad
        VertexConsumer wake = buffers.getBuffer(FxRenderTypes.translucent(WHITE));
        float wl = 0.7f + 1.1f * speed;
        ParamMesh.surface(wake, m, (u, v, out) -> {
            float z = -0.92f - wl * v;
            float w = (0.22f + 0.12f * v) * (1f - 0.5f * v);
            float x = (u - 0.5f) * 2f * w + 0.05f * Mth.sin(v * 9f - t * 0.35f);
            out.set(x, 0.0f + 0.01f * Mth.sin(v * 12f - t * 0.4f), z);
        }, 6, 16, 0f, 1f, 0f, 1f, 0f, 1f, 0f, 1f, 0.85f * L, 0.97f * L, 1f * L, 0.55f, 0.3f);
        // gotas que orbitan la tabla
        for (int i = 0; i < 9; i++) {
            float a = t * 0.08f + i * 0.7f + seed;
            float r = 0.34f + 0.08f * Mth.sin(t * 0.05f + i);
            float z = 0.7f * Mth.sin(a * 0.7f + i);
            BroomModel.glowCross(foam, m, r * Mth.cos(a), 0.12f + 0.12f * Mth.sin(a * 1.3f + i), z, 0.045f, 0.6f, 0.9f, 1f, 0.7f);
        }
    }
}
