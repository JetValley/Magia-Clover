package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.entity.CardSoldierEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Soldado de naipe: carta con cara, piernas rayadas y guantes blancos que bambolea al caminar. */
public class CardSoldierRenderer extends EntityRenderer<CardSoldierEntity> {
    private static final ResourceLocation CARDS = new ResourceLocation(MagiaClover.MODID, "textures/fx/gb_cards.png");
    private static final ResourceLocation WHITE = new ResourceLocation(MagiaClover.MODID, "textures/fx/gb_glove.png");

    public CardSoldierRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = 0.4f;
    }

    @Override
    public ResourceLocation getTextureLocation(CardSoldierEntity e) {
        return CARDS;
    }

    @Override
    public void render(CardSoldierEntity e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        float t = e.tickCount + partial;
        float total = e.totalLife();
        float grow = Mth.clamp(t / 6f, 0f, 1f);
        float shrink = Mth.clamp((total - t) / 8f, 0f, 1f);
        float s = grow * shrink * (0.85f + 0.15f * grow);
        if (s <= 0.01f) {
            return;
        }
        boolean flash = total - t < 24 && ((int) (t / 2)) % 2 == 0;
        float body = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
        float speed = Math.min(1f, e.walkAnimation.speed(partial) * 3.2f);
        float pos = e.walkAnimation.position(partial);
        float swing = Mth.sin(pos * 0.9f) * speed;
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(180f - body));
        ps.scale(s, s, s);
        float bob = Math.abs(Mth.sin(pos * 0.9f)) * 0.1f * speed + (e.isDecoy() ? Mth.sin(t * 0.2f) * 0.05f : 0f);
        ps.translate(0, bob, 0);
        ps.mulPose(Axis.ZP.rotationDegrees(Mth.sin(pos * 0.9f) * 9f * speed));

        int suit = e.suit();
        boolean gold = e.gold();
        int col = suit == 4 ? 4 : suit;
        int row = gold ? 1 : 0;
        int tone = flash ? 255 : 255;
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(CARDS));
        float u0 = col / 5f, u1 = u0 + 0.2f, v0 = row / 2f, v1 = v0 + 0.5f;
        float hw = 0.45f, y0 = 0.38f, y1 = 1.72f;
        // cara
        quad(ps, vc, light, hw, y0, -0.035f, -hw, y1, -0.035f, u0, v1, u1, v0, tone, tone, tone);
        // dorso (la carta de atrás: fila dorada, columna 4)
        quad(ps, vc, light, -hw, y0, 0.035f, hw, y1, 0.035f, 0.8f, 1f, 1f, 0.5f, tone, tone, tone);
        // canto
        VertexConsumer wc = buf.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        box(ps, wc, light, -hw, y0, -0.035f, hw, y0 + 0.025f, 0.035f, 235, 225, 200);
        box(ps, wc, light, -hw, y1 - 0.025f, -0.035f, hw, y1, 0.035f, 235, 225, 200);
        box(ps, wc, light, -hw - 0.015f, y0, -0.035f, -hw, y1, 0.035f, 235, 225, 200);
        box(ps, wc, light, hw, y0, -0.035f, hw + 0.015f, y1, 0.035f, 235, 225, 200);
        // piernas rayadas (rojo y crema) con zapatos dorados
        for (int side = -1; side <= 1; side += 2) {
            ps.pushPose();
            ps.translate(side * 0.16f, 0.4f, 0);
            ps.mulPose(Axis.XP.rotationDegrees(side * swing * 38f));
            box(ps, wc, light, -0.06f, -0.14f, -0.06f, 0.06f, 0f, 0.06f, 225, 40, 60);
            box(ps, wc, light, -0.062f, -0.28f, -0.062f, 0.062f, -0.14f, 0.062f, 245, 238, 220);
            box(ps, wc, light, -0.075f, -0.4f, -0.075f, 0.075f, -0.28f, 0.115f, gold ? 255 : 80, gold ? 205 : 60, gold ? 60 : 90);
            ps.popPose();
        }
        // brazos con guantes blancos
        for (int side = -1; side <= 1; side += 2) {
            ps.pushPose();
            ps.translate(side * 0.58f, 1.22f, 0);
            ps.mulPose(Axis.XP.rotationDegrees(-side * swing * 45f + (e.isDecoy() ? 0 : -10f)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * (14f + 6f * Mth.sin(t * 0.3f + side))));
            box(ps, wc, light, -0.04f, -0.34f, -0.04f, 0.04f, 0f, 0.04f, 225, 40, 60);
            // guante: palma, cuatro dedos y pulgar
            box(ps, wc, light, -0.11f, -0.55f, -0.1f, 0.11f, -0.34f, 0.1f, 255, 255, 255);
            for (int i = 0; i < 4; i++) {
                box(ps, wc, light, -0.1f + i * 0.05f, -0.7f, -0.075f, -0.055f + i * 0.05f, -0.55f, 0.075f, 250, 250, 255);
            }
            box(ps, wc, light, side * 0.1f, -0.58f, -0.05f, side * 0.17f, -0.46f, 0.05f, 255, 255, 255);
            ps.popPose();
        }
        // adorno: moño o corona
        if (gold) {
            box(ps, wc, light, -0.22f, y1, -0.03f, 0.22f, y1 + 0.1f, 0.03f, 255, 205, 60);
            for (int i = 0; i < 3; i++) {
                box(ps, wc, light, -0.2f + i * 0.17f, y1 + 0.1f, -0.03f, -0.12f + i * 0.17f, y1 + 0.22f, 0.03f, 255, 225, 90);
            }
        } else {
            box(ps, wc, light, -0.16f, y1 - 0.02f, -0.04f, -0.02f, y1 + 0.12f, 0.04f, 70, 150, 240);
            box(ps, wc, light, 0.02f, y1 - 0.02f, -0.04f, 0.16f, y1 + 0.12f, 0.04f, 70, 150, 240);
            box(ps, wc, light, -0.03f, y1, -0.05f, 0.03f, y1 + 0.08f, 0.05f, 255, 215, 70);
        }
        ps.popPose();
    }

    private static void quad(PoseStack ps, VertexConsumer vc, int light, float xa, float ya, float za, float xb, float yb, float zb,
                             float u0, float v1, float u1, float v0, int r, int g, int b) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        vert(vc, m, n, xa, ya, za, u0, v1, r, g, b, light);
        vert(vc, m, n, xb, ya, zb, u1, v1, r, g, b, light);
        vert(vc, m, n, xb, yb, zb, u1, v0, r, g, b, light);
        vert(vc, m, n, xa, yb, za, u0, v0, r, g, b, light);
    }

    private static void vert(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float z, float u, float v, int r, int g, int b, int light) {
        vc.vertex(m, x, y, z).color(r, g, b, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 1, 0).endVertex();
    }

    private static void box(PoseStack ps, VertexConsumer vc, int light, float x0, float y0, float z0, float x1, float y1, float z1, int r, int g, int b) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        float[][][] f = {
                {{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}},
                {{x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {x0, y0, z0}},
                {{x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}, {x0, y0, z0}},
                {{x0, y0, z1}, {x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}},
                {{x1, y0, z1}, {x1, y1, z1}, {x1, y1, z0}, {x1, y0, z0}},
                {{x0, y0, z0}, {x0, y1, z0}, {x0, y1, z1}, {x0, y0, z1}}};
        float[] sh = {1f, 0.6f, 0.85f, 0.85f, 0.75f, 0.75f};
        float[][] uv = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
        for (int i = 0; i < 6; i++) {
            int rr = (int) (r * sh[i]), gg = (int) (g * sh[i]), bb = (int) (b * sh[i]);
            for (int k = 0; k < 4; k++) {
                vert(vc, m, n, f[i][k][0], f[i][k][1], f[i][k][2], uv[k][0], uv[k][1], rr, gg, bb, light);
            }
        }
    }
}
