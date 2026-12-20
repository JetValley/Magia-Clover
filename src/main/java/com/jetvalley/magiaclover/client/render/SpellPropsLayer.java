package com.jetvalley.magiaclover.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import com.jetvalley.magiaclover.MagiaClover;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Objetos que aparecen en las animaciones del jugador (por ahora la jeringa del Remedio del Doctor). */
public class SpellPropsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation WHITE = new ResourceLocation(MagiaClover.MODID, "textures/fx/sf_white.png");

    public SpellPropsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        PlayerAnims.Anim a = PlayerAnims.get(player);
        if (a == null || !a.name.equals("remedio_doctor") || player.isInvisible()) {
            return;
        }
        float p = a.p(partialTick);
        float dist;
        float level;
        float alpha = 1;
        if (p < 0.3f) {
            dist = 0.3f * (1 - ease(p / 0.3f));
            level = 1;
            alpha = ease(p / 0.12f);
        } else if (p < 0.45f) {
            dist = -0.04f * ease((p - 0.3f) / 0.15f);
            level = 1;
        } else if (p < 0.8f) {
            dist = -0.04f;
            level = 1 - 0.95f * ease((p - 0.45f) / 0.35f);
        } else {
            dist = -0.04f + 0.34f * ease((p - 0.8f) / 0.2f);
            level = 0.05f;
            alpha = 1 - ease((p - 0.85f) / 0.15f);
        }
        ps.pushPose();
        getParentModel().head.translateAndRotate(ps);
        // la aguja apunta al cuello (lado derecho del jugador); el cuerpo de la jeringa queda hacia afuera y arriba
        Vector3f tip = new Vector3f(-0.09f, 0.08f, -0.13f);
        Vector3f dir = new Vector3f(-0.55f, -0.75f, -0.45f).normalize();
        ps.translate(tip.x + dir.x * dist, tip.y + dir.y * dist, tip.z + dir.z * dist);
        ps.mulPose(new Quaternionf().rotationTo(0, 0, 1, dir.x, dir.y, dir.z));
        ps.scale(1.9f, 1.9f, 1.9f);
        Matrix4f m = ps.last().pose();
        VertexConsumer solid = buffers.getBuffer(FxRenderTypes.solid(WHITE));
        VertexConsumer glass = buffers.getBuffer(FxRenderTypes.translucent(WHITE));
        // aguja
        cyl(solid, m, 0.0f, 0.14f, 0.0045f, 0.0045f, 0.78f, 0.82f, 0.9f, alpha, 0.2f);
        // conector y barril de cristal
        cyl(solid, m, 0.14f, 0.17f, 0.014f, 0.027f, 0.85f, 0.9f, 0.95f, alpha, 0.1f);
        float b0 = 0.17f;
        float b1 = 0.41f;
        cyl(glass, m, b0, b1, 0.028f, 0.028f, 0.75f, 0.95f, 1.0f, alpha * 0.38f, 0.3f);
        // líquido verde brillante
        float lq = b0 + (b1 - b0) * level;
        cyl(solid, m, b0, lq, 0.021f, 0.021f, 0.3f, 1.0f, 0.5f, alpha, 0.75f);
        // émbolo
        cyl(solid, m, lq, b1 + 0.16f * (0.5f + 0.5f * level), 0.007f, 0.007f, 0.85f, 0.88f, 0.92f, alpha, 0.1f);
        cyl(solid, m, b1 + 0.16f * (0.5f + 0.5f * level), b1 + 0.17f + 0.16f * (0.5f * level), 0.034f, 0.034f, 0.9f, 0.9f, 0.95f, alpha, 0.1f);
        // aletas del barril
        cyl(solid, m, b1 - 0.004f, b1 + 0.006f, 0.05f, 0.05f, 0.9f, 0.9f, 0.95f, alpha, 0.1f);
        // graduaciones
        for (int i = 0; i < 5; i++) {
            float z = b0 + 0.04f + i * 0.045f;
            cyl(solid, m, z, z + 0.004f, 0.0295f, 0.0295f, 0.1f, 0.1f, 0.15f, alpha, 0.0f);
        }
        ps.popPose();
    }

    private static void cyl(VertexConsumer vc, Matrix4f m, float z0, float z1, float r0, float r1, float cr, float cg,
                            float cb, float a, float emis) {
        if (z1 - z0 < 0.001f || a < 0.02f) {
            return;
        }
        ParamMesh.surface(vc, m, (th, s, out) -> {
            float r = Mth.lerp(s, r0, r1);
            out.set((float) Math.cos(th) * r, (float) Math.sin(th) * r, Mth.lerp(s, z0, z1));
        }, 10, 2, 0, (float) (Math.PI * 2), 0, 1, 0, 1, 0, 1, cr, cg, cb, a, emis);
        // tapas
        for (int e = 0; e < 2; e++) {
            final float z = e == 0 ? z0 : z1;
            final float rr = e == 0 ? r0 : r1;
            ParamMesh.surface(vc, m, (rho, th, out) -> out.set((float) Math.cos(th) * rho * rr, (float) Math.sin(th) * rho * rr, z),
                    2, 10, 0, 1, 0, (float) (Math.PI * 2), 0, 1, 0, 1, cr, cg, cb, a, emis);
        }
    }
}
