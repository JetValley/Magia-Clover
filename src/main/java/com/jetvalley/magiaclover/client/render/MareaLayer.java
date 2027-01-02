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
import org.joml.Vector3f;

/**
 * Marea sobre el jugador, todo con agua que corre (las mismas mallas del libro de Agua): alas de plumas de agua con
 * corriente y chorros que cuelgan de las puntas (efecto Alas de Marea), armadura de escamas de cristal con una segunda
 * pasada de corriente (efecto Escamas de Cristal) y, con el grimorio en la mano, corona de espigas de agua y gotas en
 * forma de lágrima que orbitan dejando estela.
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
        // segunda pasada: la corriente de agua resbala por encima de las escamas
        ps.pushPose();
        ps.translate(0, 0.75, 0);
        ps.scale(1.13f, 1.09f, 1.13f);
        ps.translate(0, -0.75, 0);
        VertexConsumer flow = buffers.getBuffer(RenderType.energySwirl(WaterMesh.FLOW, (t * 0.004f) % 1f, (-t * 0.028f) % 1f));
        model.renderToBuffer(ps, flow, FULL, OverlayTexture.NO_OVERLAY, 0.16f * pulse, 0.46f * pulse, 0.62f * pulse, 1f);
        ps.popPose();
    }

    // ------------------------------------------------------------------ alas de agua
    private void wings(PoseStack ps, MultiBufferSource buffers, AbstractClientPlayer pl, float t, float speed, boolean flying) {
        ps.pushPose();
        getParentModel().body.translateAndRotate(ps);
        Matrix4f m = ps.last().pose();
        float flap = flying ? Mth.sin(t * (0.22f + 0.1f * speed)) * (0.32f - 0.12f * speed) : Mth.sin(t * 0.08f) * 0.09f;
        float open = flying ? 1f : 0.78f;
        final float flow = t * (flying ? 0.16f : 0.07f);
        VertexConsumer core = buffers.getBuffer(FxRenderTypes.translucent(WaterMesh.FLOW));
        VertexConsumer cells = buffers.getBuffer(FxRenderTypes.translucent(WaterMesh.CELLS));
        VertexConsumer glow = buffers.getBuffer(FxRenderTypes.additive(GLOW));
        VertexConsumer addFlow = buffers.getBuffer(FxRenderTypes.additive(WaterMesh.FLOW));
        for (int s = -1; s <= 1; s += 2) {
            final float side = s;
            for (int i = 0; i < 7; i++) {
                float k = i / 6f;
                // ángulo de la pluma en el plano del ala: arriba (k=0) a abajo (k=1)
                float ang = (1.15f - 1.75f * k) + flap * (0.6f + 0.6f * (1f - k)) * open;
                float len = (1.55f - 0.55f * Math.abs(k - 0.25f) - 0.2f * k) * (0.7f + 0.3f * open);
                float wid = 0.2f - 0.03f * k;
                float dx = side * Mth.cos(ang);
                float dy = -Mth.sin(ang);
                float dz = 0.22f + 0.1f * k + 0.08f * Mth.sin(t * 0.1f + i);
                float px = -dy;
                float py = dx;
                float pl2 = (float) Math.sqrt(px * px + py * py);
                final float nx = px / pl2;
                final float ny = py / pl2;
                final float fdx = dx, fdy = dy, fdz = dz, fl = len, fw = wid, fk = k;
                final int fi = i;
                for (int layer = 0; layer < 2; layer++) {
                    final boolean inner = layer == 1;
                    // la pluma ondula un poco a lo largo, como una cinta de agua
                    ParamMesh.surface(inner ? cells : core, m, (u, v, out) -> {
                        float w = fw * (float) Math.sin(Math.PI * Math.pow(v, 0.55)) * (inner ? 0.6f : 1f);
                        float curve = 0.07f * v * v;
                        float ripple = 0.025f * Mth.sin(v * 9f - t * 0.35f + fi) * v;
                        out.set(side * 0.12f + fdx * fl * v + nx * ((u - 0.5f) * 2f * w + ripple),
                                0.15f + fdy * fl * v + ny * ((u - 0.5f) * 2f * w + ripple),
                                0.17f + fdz * fl * v * 0.5f + curve);
                    }, 3, 12, 0f, 1f, 0f, 1f, (u, v, o) -> {
                        o[0] = u * 0.7f + fi * 0.13f;
                        o[1] = v * 1.6f - flow * (inner ? 0.6f : 1.5f);
                    }, inner ? 0.62f : 0.14f, inner ? 0.9f : 0.5f, 1f, (inner ? 0.78f : 0.85f) - 0.1f * fk, 0.6f);
                }
                // canto brillante que recorre la pluma
                final float tipx = side * 0.12f + dx * len;
                final float tipy = 0.15f + dy * len;
                final float tipz = 0.17f + dz * len * 0.5f + 0.07f;
                final float bx = side * 0.12f;
                WaterMesh.PathFn edge = (q, out) -> out.set(bx + fdx * fl * q + nx * fw * 0.95f * (float) Math.sin(Math.PI * Math.pow(q, 0.55)),
                        0.15f + fdy * fl * q + ny * fw * 0.95f * (float) Math.sin(Math.PI * Math.pow(q, 0.55)),
                        0.17f + fdz * fl * q * 0.5f + 0.07f * q * q);
                WaterMesh.tube(addFlow, m, new WaterMesh.Frames(edge, 8), q -> 0.014f + 0.01f * (1f - q), 4, 8, 1, 2f, t * 0.22f, 0f, 0.85f, 0.97f, 1f, 0.7f, 0.4f);
                // gota en la punta
                WaterMesh.sphere(core, m, tipx, tipy, tipz, 0.06f + 0.012f * Mth.sin(t * 0.3f + i), 0.05f, t + i, 1, t * 0.2f, 0f, 8, 6, 0.6f, 0.92f, 1f, 0.95f, 0.5f);
                BroomModel.glowCross(glow, m, tipx, tipy, tipz, 0.12f, 0.5f, 0.95f, 1f, 0.5f);
                // chorros de agua que cuelgan de las puntas de las plumas grandes
                if (i % 2 == 0) {
                    final float ph = i * 1.7f + (side > 0 ? 0.8f : 0f);
                    final float dl = 0.6f + 0.25f * (1f - k);
                    WaterMesh.PathFn streak = (q, out) -> out.set(tipx + side * 0.04f * q + 0.03f * Mth.sin(q * 6f - t * 0.4f + ph),
                            tipy - dl * q * (1f + 0.15f * Mth.sin(t * 0.2f + ph)),
                            tipz + 0.12f * q + 0.04f * Mth.cos(q * 5f - t * 0.35f + ph));
                    WaterMesh.tube(addFlow, m, new WaterMesh.Frames(streak, 10), q -> 0.035f * (1f - q) + 0.004f, 5, 10, 1, 2.5f, t * 0.16f, 0f, 0.55f, 0.88f, 1f, 0.75f, 0.35f);
                    float dropY = (t * 0.028f + ph * 0.3f) % 1f;
                    WaterMesh.sphere(core, m, tipx + 0.02f, tipy - dl * (0.9f + 0.7f * dropY), tipz + 0.12f, 0.028f * (1f - 0.5f * dropY), 0.02f, t, 1, 0, 0, 6, 4, 0.7f, 0.95f, 1f, 0.9f * (1f - dropY), 0.5f);
                }
            }
            // hueso del ala
            WaterMesh.sphere(core, m, side * 0.14f, 0.15f, 0.18f, 0.1f, 0.05f, t, 1, t * 0.15f, 0f, 10, 6, 0.4f, 0.8f, 1f, 0.9f, 0.5f);
            BroomModel.glowCross(glow, m, side * 0.14f, 0.15f, 0.18f, 0.22f, 0.6f, 0.95f, 1f, 0.5f);
        }
        ps.popPose();
    }

    // ------------------------------------------------------------------ corona de espigas de agua
    private void crown(PoseStack ps, MultiBufferSource buffers, float t) {
        ps.pushPose();
        getParentModel().head.translateAndRotate(ps);
        Matrix4f m = ps.last().pose();
        VertexConsumer core = buffers.getBuffer(FxRenderTypes.translucent(WaterMesh.FLOW));
        VertexConsumer addFlow = buffers.getBuffer(FxRenderTypes.additive(WaterMesh.FLOW));
        VertexConsumer glow = buffers.getBuffer(FxRenderTypes.additive(GLOW));
        final float y0 = -0.5f;
        // aro de agua que corre alrededor de la cabeza
        WaterMesh.PathFn hoop = (q, out) -> {
            float a = q * WaterMesh.TAU;
            out.set(0.31f * Mth.cos(a), y0 + 0.012f * Mth.sin(a * 6f + t * 0.3f), 0.31f * Mth.sin(a));
        };
        WaterMesh.Frames fr = new WaterMesh.Frames(hoop, 36);
        WaterMesh.tube(core, m, fr, q -> 0.034f, 6, 36, 1, 6f, -t * 0.09f, 0f, 0.3f, 0.75f, 1f, 0.9f, 0.5f);
        WaterMesh.tube(addFlow, m, fr, q -> 0.05f, 6, 36, 1, 6f, -t * 0.11f, 0f, 0.6f, 0.92f, 1f, 0.35f, 0.4f);
        // espigas: conos de agua con la corriente subiendo por dentro
        for (int i = 0; i < 9; i++) {
            final float a = (float) (Math.PI * 2 * i / 9);
            final float h = (i % 2 == 0 ? 0.32f : 0.2f) + 0.025f * Mth.sin(t * 0.15f + i);
            final float cx = 0.31f * Mth.cos(a);
            final float cz = 0.31f * Mth.sin(a);
            final int fi = i;
            ParamMesh.surface(core, m, (u, v, out) -> {
                float r = 0.055f * (1f - v) + 0.004f;
                float lean = 0.05f * Mth.sin(t * 0.12f + fi) * v;
                out.set(cx + r * Mth.cos(u) - 0.04f * Mth.cos(a) * v + lean * Mth.cos(a), y0 - 0.03f - h * v, cz + r * Mth.sin(u) - 0.04f * Mth.sin(a) * v + lean * Mth.sin(a));
            }, 6, 5, 0f, WaterMesh.TAU, 0f, 1f, (u, v, o) -> {
                o[0] = u / WaterMesh.TAU * 1.5f + fi * 0.2f;
                o[1] = v * 1.2f + t * 0.05f;
            }, 0.35f, 0.82f, 1f, 0.9f, 0.55f);
            BroomModel.glowCross(glow, m, cx - 0.04f * Mth.cos(a), y0 - 0.03f - h, cz - 0.04f * Mth.sin(a), 0.08f, 0.7f, 0.97f, 1f, 0.7f);
        }
        BroomModel.glowCross(glow, m, 0f, y0 - 0.12f, 0f, 0.7f, 0.3f, 0.8f, 1f, 0.12f);
        ps.popPose();
    }

    // ------------------------------------------------------------------ gotas en forma de lágrima, con estela
    private void drops(PoseStack ps, MultiBufferSource buffers, float t, int seed) {
        ps.pushPose();
        getParentModel().body.translateAndRotate(ps);
        Matrix4f m = ps.last().pose();
        VertexConsumer core = buffers.getBuffer(FxRenderTypes.translucent(WaterMesh.FLOW));
        VertexConsumer addFlow = buffers.getBuffer(FxRenderTypes.additive(WaterMesh.FLOW));
        for (int i = 0; i < 6; i++) {
            final float a = t * 0.05f + i * 1.0472f + seed;
            final float r = 0.85f + 0.08f * Mth.sin(t * 0.07f + i);
            final float y = 0.35f + 0.35f * Mth.sin(t * 0.04f + i * 1.7f);
            final float px = r * Mth.cos(a);
            final float pz = r * Mth.sin(a);
            WaterMesh.sphere(core, m, px, y, pz, 0.075f, 0.05f, t + i, 1, t * 0.2f, 0f, 10, 6, 0.55f, 0.9f, 1f, 0.95f, 0.5f);
            WaterMesh.sphere(addFlow, m, px, y, pz, 0.13f, 0.04f, t + i, 1, t * 0.2f, 0f, 8, 5, 0.4f, 0.8f, 1f, 0.3f, 0.4f);
            // estela: sigue la órbita hacia atrás y se afina
            final float tx = Mth.sin(a);
            final float tz = -Mth.cos(a);
            final int fi = i;
            WaterMesh.PathFn tail = (q, out) -> out.set(px + tx * 0.42f * q, y + 0.03f * Mth.sin(q * 6f - t * 0.4f + fi), pz + tz * 0.42f * q);
            WaterMesh.tube(addFlow, m, new WaterMesh.Frames(tail, 8), q -> 0.06f * (1f - q) + 0.004f, 5, 8, 1, 1.5f, t * 0.2f, 0f, 0.7f, 0.93f, 1f, 0.7f, 0.35f);
        }
        ps.popPose();
    }
}
