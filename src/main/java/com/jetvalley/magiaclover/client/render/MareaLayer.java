package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.client.ClientBooks;
import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.magic.BookVisuals;
import com.jetvalley.magiaclover.registry.ModEffects;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Marea sobre el jugador: alas de agua con plumas (efecto Alas de Marea), armadura translúcida de escamas de cristal
 * (efecto Escamas de Cristal) y, con el grimorio en la mano, corona líquida y gotas que orbitan.
 */
public class MareaLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation WHITE = SpellFx.fxTexture("sf_white");
    private static final ResourceLocation GLOW = SpellFx.fxTexture("king_glow");
    private static final ResourceLocation SCALES = new ResourceLocation(MagiaClover.MODID, "textures/entity/marea_scales.png");
    private static final int FULL = 0xF000F0;

    public MareaLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partial, float age,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible()) {
            return;
        }
        float t = player.tickCount + partial;
        if (player.hasEffect(ModEffects.ESCAMAS.get())) {
            scales(ps, buffers, player, t);
        }
        if (player.hasEffect(ModEffects.ALAS.get())) {
            float speed = (float) player.getDeltaMovement().length();
            boolean flying = player.getAbilities().flying && !player.onGround();
            wings(ps, buffers, player, t, Mth.clamp(speed * 3f, 0f, 1f), flying);
        }
        ClientBooks.Entry e = ClientBooks.get(player.getUUID());
        if (e != null && e.book == BookType.MAREA.id && e.state == BookVisuals.DRAWN) {
            crown(ps, buffers, t);
            drops(ps, buffers, t, player.getId());
        }
    }

    // ------------------------------------------------------------------ armadura de escamas de cristal
    private void scales(PoseStack ps, MultiBufferSource buffers, AbstractClientPlayer pl, float t) {
        PlayerModel<AbstractClientPlayer> model = getParentModel();
        float pulse = 0.85f + 0.15f * Mth.sin(t * 0.2f);
        ps.pushPose();
        ps.translate(0, 0.75, 0);
        ps.scale(1.09f, 1.05f, 1.09f);
        ps.translate(0, -0.75, 0);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(SCALES));
        model.renderToBuffer(ps, vc, FULL, OverlayTexture.NO_OVERLAY, 0.85f * pulse, 1f * pulse, 1f * pulse, 0.78f);
        ps.popPose();
    }

    // ------------------------------------------------------------------ alas
    private void wings(PoseStack ps, MultiBufferSource buffers, AbstractClientPlayer pl, float t, float speed, boolean flying) {
        ps.pushPose();
        getParentModel().body.translateAndRotate(ps);
        Matrix4f m = ps.last().pose();
        float flap = flying ? Mth.sin(t * (0.22f + 0.1f * speed)) * (0.32f - 0.12f * speed) : Mth.sin(t * 0.08f) * 0.09f;
        float open = flying ? 1f : 0.78f;
        VertexConsumer glass = buffers.getBuffer(FxRenderTypes.translucent(WHITE));
        VertexConsumer glow = buffers.getBuffer(FxRenderTypes.additive(GLOW));
        for (int s = -1; s <= 1; s += 2) {
            final float side = s;
            for (int i = 0; i < 7; i++) {
                float k = i / 6f;
                // ángulo del pluma en el plano del ala: arriba (k=0) a abajo (k=1)
                float ang = (1.15f - 1.75f * k) + flap * (0.6f + 0.6f * (1f - k)) * open;
                float len = (1.55f - 0.55f * Math.abs(k - 0.25f) - 0.2f * k) * (0.7f + 0.3f * open);
                float wid = 0.17f - 0.03f * k;
                float dx = side * Mth.cos(ang);
                float dy = -Mth.sin(ang);
                float dz = 0.22f + 0.1f * k + 0.08f * Mth.sin(t * 0.1f + i);
                float px = -dy;
                float py = dx;
                float pl2 = (float) Math.sqrt(px * px + py * py);
                final float nx = px / pl2;
                final float ny = py / pl2;
                final float fdx = dx, fdy = dy, fdz = dz, fl = len, fw = wid, fk = k;
                for (int layer = 0; layer < 2; layer++) {
                    final boolean inner = layer == 1;
                    ParamMesh.surface(glass, m, (u, v, out) -> {
                        float w = fw * (float) Math.sin(Math.PI * Math.pow(v, 0.55)) * (inner ? 0.55f : 1f);
                        float curve = 0.07f * v * v;
                        out.set(side * 0.12f + fdx * fl * v + nx * (u - 0.5f) * 2f * w,
                                0.15f + fdy * fl * v + ny * (u - 0.5f) * 2f * w,
                                0.17f + fdz * fl * v * 0.5f + curve);
                    }, 2, 10, 0f, 1f, 0f, 1f, 0f, 1f, 0f, 1f,
                            inner ? 0.75f : 0.05f, inner ? 0.98f : 0.45f, 1f, inner ? 0.9f : 0.85f - 0.1f * fk, 0.6f);
                }
                // punta brillante
                BroomModel.glowCross(glow, m, side * 0.12f + dx * len, 0.15f + dy * len, 0.17f + dz * len * 0.5f + 0.07f,
                        0.12f, 0.5f, 0.95f, 1f, 0.55f);
                if (i % 2 == 0) {
                    BroomModel.glowCross(glow, m, side * 0.12f + dx * len * 0.55f, 0.15f + dy * len * 0.55f, 0.17f + dz * len * 0.3f,
                            0.07f, 1f, 0.95f, 0.7f, 0.45f);
                }
            }
            // hueso del ala
            BroomModel.glowCross(glow, m, side * 0.14f, 0.15f, 0.18f, 0.2f, 0.6f, 0.95f, 1f, 0.5f);
        }
        ps.popPose();
    }

    // ------------------------------------------------------------------ corona líquida
    private void crown(PoseStack ps, MultiBufferSource buffers, float t) {
        ps.pushPose();
        getParentModel().head.translateAndRotate(ps);
        Matrix4f m = ps.last().pose();
        VertexConsumer glass = buffers.getBuffer(FxRenderTypes.translucent(WHITE));
        VertexConsumer glow = buffers.getBuffer(FxRenderTypes.additive(GLOW));
        float y0 = -0.5f;
        // aro
        ParamMesh.surface(glass, m, (u, v, out) -> out.set(0.3f * Mth.cos(u), y0 - 0.06f * v, 0.3f * Mth.sin(u)),
                24, 1, 0f, (float) (Math.PI * 2), 0f, 1f, 0f, 1f, 0f, 1f, 0.55f, 0.95f, 1f, 0.7f, 0.7f);
        // espigas de agua
        for (int i = 0; i < 9; i++) {
            final float a = (float) (Math.PI * 2 * i / 9);
            final float h = (i % 2 == 0 ? 0.3f : 0.18f) + 0.02f * Mth.sin(t * 0.15f + i);
            final float cx = 0.3f * Mth.cos(a);
            final float cz = 0.3f * Mth.sin(a);
            ParamMesh.surface(glass, m, (u, v, out) -> {
                float r = 0.05f * (1f - v);
                out.set(cx + r * Mth.cos(u) - 0.03f * Mth.cos(a) * v, y0 - 0.05f - h * v, cz + r * Mth.sin(u) - 0.03f * Mth.sin(a) * v);
            }, 6, 4, 0f, (float) (Math.PI * 2), 0f, 1f, 0f, 1f, 0f, 1f, 0.7f, 1f, 1f, 0.85f, 0.7f);
            BroomModel.glowCross(glow, m, cx, y0 - 0.05f - h, cz, 0.09f, 0.6f, 0.95f, 1f, 0.7f);
        }
        BroomModel.glowCross(glow, m, 0f, y0 - 0.12f, 0f, 0.7f, 0.3f, 0.8f, 1f, 0.14f);
        ps.popPose();
    }

    // ------------------------------------------------------------------ gotas orbitando
    private void drops(PoseStack ps, MultiBufferSource buffers, float t, int seed) {
        ps.pushPose();
        getParentModel().body.translateAndRotate(ps);
        Matrix4f m = ps.last().pose();
        VertexConsumer glow = buffers.getBuffer(FxRenderTypes.additive(GLOW));
        for (int i = 0; i < 6; i++) {
            float a = t * 0.05f + i * 1.0472f + seed;
            float r = 0.85f + 0.08f * Mth.sin(t * 0.07f + i);
            float y = 0.35f + 0.35f * Mth.sin(t * 0.04f + i * 1.7f);
            BroomModel.glowCross(glow, m, r * Mth.cos(a), y, r * Mth.sin(a), 0.11f, 0.45f, 0.9f, 1f, 0.8f);
            BroomModel.glowCross(glow, m, r * Mth.cos(a), y, r * Mth.sin(a), 0.05f, 1f, 1f, 1f, 0.9f);
        }
        ps.popPose();
    }
}
