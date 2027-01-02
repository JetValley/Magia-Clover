package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.entity.WaterCloneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** El clon de agua: el cuerpo de un jugador con una textura de corriente que se desplaza (como el brillo del creeper cargado). */
public class WaterCloneRenderer extends LivingEntityRenderer<WaterCloneEntity, PlayerModel<WaterCloneEntity>> {
    private static final ResourceLocation TEX = new ResourceLocation(MagiaClover.MODID, "textures/entity/water_clone.png");

    public WaterCloneRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.0f);
        // capa de brillo: la misma figura otra vez, aditiva, con la corriente deslizándose por encima
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack ps, MultiBufferSource buf, int light, WaterCloneEntity e, float limb, float limbAmt,
                               float pt, float age, float yaw, float pitch) {
                float t = e.tickCount + pt;
                float fade = 1f;
                int m = e.melt();
                if (m >= 0) {
                    fade = 1f - Mth.clamp((m + pt) / WaterCloneEntity.MELT_TICKS, 0f, 1f);
                }
                VertexConsumer vc = buf.getBuffer(RenderType.energySwirl(TEX, (t * 0.006f) % 1f, (-t * 0.03f) % 1f));
                getParentModel().renderToBuffer(ps, vc, 15728640, OverlayTexture.NO_OVERLAY, 0.10f * fade, 0.30f * fade, 0.46f * fade, 1f);
            }
        });
    }

    @Override
    protected int getBlockLightLevel(WaterCloneEntity e, BlockPos pos) {
        return 12;
    }

    @Override
    public ResourceLocation getTextureLocation(WaterCloneEntity e) {
        return TEX;
    }

    @Override
    protected RenderType getRenderType(WaterCloneEntity e, boolean visible, boolean invisible, boolean glowing) {
        return RenderType.entityTranslucent(TEX);
    }

    @Override
    protected void scale(WaterCloneEntity e, PoseStack ps, float pt) {
        int m = e.melt();
        if (m >= 0) {
            float k = Mth.clamp((m + pt) / WaterCloneEntity.MELT_TICKS, 0f, 1f);
            ps.scale(1f + 0.7f * k, 1f - 0.96f * k, 1f + 0.7f * k);
        } else {
            float k = Mth.sin((e.tickCount + pt) * 0.12f) * 0.012f;
            ps.scale(0.9375f + k, 0.9375f - k, 0.9375f + k);
        }
    }

    @Override
    protected boolean shouldShowName(WaterCloneEntity e) {
        return false;
    }
}
