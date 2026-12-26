package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.entity.CasinoBossEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Dibuja a Mammón: modelo colosal (escala 2.8) con capa emisiva para el halo, los ojos y los adornos dorados. */
public class MammonRenderer extends MobRenderer<CasinoBossEntity, MammonModel> {
    public static final float SCALE = 2.8f;
    private static final ResourceLocation TEX = new ResourceLocation(MagiaClover.MODID, "textures/entity/shin/mammon.png");
    private static final ResourceLocation GLOW = new ResourceLocation(MagiaClover.MODID, "textures/entity/shin/mammon_glow.png");

    public MammonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MammonModel(ctx.bakeLayer(ShinModel.layer("mammon"))), 3.2f);
        this.addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack ps, MultiBufferSource buf, int light, CasinoBossEntity e, float limb, float amt, float partial, float age, float yaw, float pitch) {
                VertexConsumer vc = buf.getBuffer(RenderType.eyes(GLOW));
                getParentModel().renderToBuffer(ps, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
            }
        });
    }

    /** Sentado, el modelo baja 3 bloques respecto al punto de la entidad (la entidad queda en una sección de chunk dibujable). */
    @Override
    public void render(CasinoBossEntity e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        ps.translate(0, -3.0 * e.seat() / 100.0, 0);
        super.render(e, yaw, partial, ps, buf, light);
        ps.popPose();
    }

    @Override
    protected void scale(CasinoBossEntity e, PoseStack ps, float partial) {
        ps.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected boolean shouldShowName(CasinoBossEntity e) {
        return false;
    }

    @Override
    public ResourceLocation getTextureLocation(CasinoBossEntity e) {
        return TEX;
    }
}
