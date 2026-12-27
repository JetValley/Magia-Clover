package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.entity.ArcaneMerchantEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Mercader Arcano: anciano de túnica verde azulada y oro, con sombrero de pico alto y capa, que sostiene las manos al frente al atender. */
public class MerchantRenderer extends MobRenderer<ArcaneMerchantEntity, MerchantRenderer.MerchantModel> {
    private final ResourceLocation skinTex;
    private final ResourceLocation gearTex;
    private final ResourceLocation glowTex;

    public static class MerchantModel extends PlayerModel<ArcaneMerchantEntity> {
        public MerchantModel(ModelPart root) {
            super(root, false);
        }

        @Override
        public void setupAnim(ArcaneMerchantEntity e, float limb, float limbAmt, float age, float yaw, float pitch) {
            super.setupAnim(e, limb, limbAmt, age, yaw, pitch);
            // manos juntas al frente, como quien espera una oferta
            float k = e.isTrading() ? 1f : 0.7f;
            this.rightArm.xRot = Mth.lerp(k, this.rightArm.xRot, -0.95f);
            this.leftArm.xRot = Mth.lerp(k, this.leftArm.xRot, -0.95f);
            this.rightArm.yRot = Mth.lerp(k, this.rightArm.yRot, -0.42f);
            this.leftArm.yRot = Mth.lerp(k, this.leftArm.yRot, 0.42f);
            this.hat.copyFrom(this.head);
            this.jacket.copyFrom(this.body);
            this.leftPants.copyFrom(this.leftLeg);
            this.rightPants.copyFrom(this.rightLeg);
            this.leftSleeve.copyFrom(this.leftArm);
            this.rightSleeve.copyFrom(this.rightArm);
        }
    }

    private final ModelPart gear;

    public MerchantRenderer(EntityRendererProvider.Context ctx) {
        this(ctx, "mercader");
    }

    public MerchantRenderer(EntityRendererProvider.Context ctx, String folder) {
        super(ctx, new MerchantModel(ctx.bakeLayer(ModelLayers.PLAYER)), 0.45f);
        this.skinTex = new ResourceLocation(MagiaClover.MODID, "textures/entity/" + folder + "/skin.png");
        this.gearTex = new ResourceLocation(MagiaClover.MODID, "textures/entity/" + folder + "/gear.png");
        this.glowTex = new ResourceLocation(MagiaClover.MODID, "textures/entity/" + folder + "/glow.png");
        this.gear = ctx.bakeLayer(MageRenderer.GEAR_LAYER);
        this.addLayer(new GearLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(ArcaneMerchantEntity e) {
        return skinTex;
    }

    @Override
    protected boolean shouldShowName(ArcaneMerchantEntity e) {
        return super.shouldShowName(e) && e == this.entityRenderDispatcher.crosshairPickEntity;
    }

    private final class GearLayer extends RenderLayer<ArcaneMerchantEntity, MerchantModel> {
        GearLayer(MerchantRenderer parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack ps, MultiBufferSource buf, int light, ArcaneMerchantEntity e, float limb, float limbAmt, float partial, float age, float yaw, float pitch) {
            if (e.isInvisible()) {
                return;
            }
            VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(gearTex));
            int ov = LivingEntityRenderer.getOverlayCoords(e, 0.0f);
            MerchantModel pm = getParentModel();

            ps.pushPose();
            pm.head.translateAndRotate(ps);
            ps.scale(1.05f, 1.05f, 1.05f);
            ModelPart hat = gear.getChild("hat");
            hat.getChild("c2").visible = true;
            hat.getChild("c3").visible = true;
            hat.getChild("gem").visible = true;
            hat.render(ps, vc, light, ov);
            hat.render(ps, buf.getBuffer(RenderType.eyes(glowTex)), 0xF000F0, OverlayTexture.NO_OVERLAY);
            ps.popPose();

            ps.pushPose();
            pm.body.translateAndRotate(ps);
            ModelPart cape = gear.getChild("cape");
            double speed = e.getDeltaMovement().horizontalDistance();
            cape.xRot = (float) Math.toRadians(6.0 + Math.min(50.0, speed * 150.0) + 2.5 * Math.sin((e.tickCount + partial) * 0.08));
            cape.zRot = (float) Math.toRadians(1.2 * Math.sin((e.tickCount + partial) * 0.06));
            cape.render(ps, vc, light, ov);
            ps.popPose();

            ps.pushPose();
            pm.rightArm.translateAndRotate(ps);
            gear.getChild("padR").render(ps, vc, light, ov);
            ps.popPose();
            ps.pushPose();
            pm.leftArm.translateAndRotate(ps);
            gear.getChild("padL").render(ps, vc, light, ov);
            ps.popPose();
        }
    }
}
