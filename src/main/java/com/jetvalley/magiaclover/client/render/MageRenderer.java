package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.entity.MageEntity;
import com.jetvalley.magiaclover.magic.BookType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Mago errante: modelo de jugador con túnica pintada por libro y nivel, sombrero de pico y capa en 3D,
 * hombreras para los magos fuertes y, si vuela, una escoba bajo él en pose sentada.
 */
public class MageRenderer extends MobRenderer<MageEntity, MageRenderer.MageModel> {
    public static final ModelLayerLocation GEAR_LAYER = new ModelLayerLocation(new ResourceLocation(MagiaClover.MODID, "mage_gear"), "main");
    private static ResourceLocation tex(String kind, BookType b, int tier) {
        return MageTextures.get(kind, b, tier);
    }

    // ------------------------------------------------------------------ modelo
    public static class MageModel extends PlayerModel<MageEntity> {
        public MageModel(ModelPart root) {
            super(root, false);
        }

        @Override
        public void setupAnim(MageEntity e, float limb, float limbAmt, float age, float yaw, float pitch) {
            super.setupAnim(e, limb, limbAmt, age, yaw, pitch);
            float cast = e.castTicks();
            if (cast > 0) {
                // la mano del grimorio se alza y tiembla mientras lanza el hechizo
                float k = Mth.clamp(cast / 12f, 0f, 1f);
                this.rightArm.xRot = Mth.lerp(k, this.rightArm.xRot, -1.55f - 0.18f * Mth.sin(age * 1.4f));
                this.rightArm.yRot = Mth.lerp(k, this.rightArm.yRot, -0.12f);
                this.leftArm.xRot = Mth.lerp(k, this.leftArm.xRot, -0.9f);
                this.leftArm.zRot = Mth.lerp(k, this.leftArm.zRot, -0.25f);
            } else if (e.getTarget() != null) {
                // en guardia: el grimorio al frente
                this.rightArm.xRot = -0.75f + 0.04f * Mth.sin(age * 0.12f);
                this.rightArm.yRot = -0.08f;
            }
            if (e.isBroom()) {
                // sentado de lado sobre la escoba, piernas colgando hacia delante
                this.rightLeg.xRot = -1.25f;
                this.leftLeg.xRot = -1.05f;
                this.rightLeg.yRot = 0.18f;
                this.leftLeg.yRot = -0.1f;
                this.rightLeg.zRot = 0.04f;
                this.leftLeg.zRot = -0.04f;
                if (cast <= 0 && e.getTarget() == null) {
                    this.rightArm.xRot = -0.5f;
                    this.leftArm.xRot = -0.5f;
                }
            }
            this.hat.copyFrom(this.head);
            this.jacket.copyFrom(this.body);
            this.leftPants.copyFrom(this.leftLeg);
            this.rightPants.copyFrom(this.rightLeg);
            this.leftSleeve.copyFrom(this.leftArm);
            this.rightSleeve.copyFrom(this.rightArm);
        }
    }

    // ------------------------------------------------------------------ equipo 3D (sombrero, capa, hombreras, gema)
    public static LayerDefinition createGearLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition hat = root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        hat.addOrReplaceChild("brim", CubeListBuilder.create().texOffs(0, 0).addBox(-7f, -9f, -7f, 14, 1, 14), PartPose.ZERO);
        hat.addOrReplaceChild("c0", CubeListBuilder.create().texOffs(0, 16).addBox(-4.5f, -12f, -4.5f, 9, 3, 9), PartPose.ZERO);
        hat.addOrReplaceChild("c1", CubeListBuilder.create().texOffs(0, 28).addBox(-3f, -15f, -2.5f, 6, 3, 6), PartPose.rotation(0.08f, 0, 0));
        hat.addOrReplaceChild("c2", CubeListBuilder.create().texOffs(0, 37).addBox(-2f, -18f, -1.2f, 4, 3, 4), PartPose.rotation(0.22f, 0, 0));
        hat.addOrReplaceChild("c3", CubeListBuilder.create().texOffs(0, 44).addBox(-1f, -21f, 0.3f, 2, 3, 2), PartPose.rotation(0.5f, 0, 0));
        hat.addOrReplaceChild("gem", CubeListBuilder.create().texOffs(64, 36).addBox(-1.5f, -11.5f, -5.4f, 3, 2, 1), PartPose.ZERO);
        root.addOrReplaceChild("cape", CubeListBuilder.create().texOffs(64, 0).addBox(-4.5f, 0f, 0f, 9, 17, 1), PartPose.offset(0, 0, 2.3f));
        root.addOrReplaceChild("padR", CubeListBuilder.create().texOffs(64, 20).addBox(-3.5f, -3f, -2.5f, 5, 2, 5), PartPose.ZERO);
        root.addOrReplaceChild("padL", CubeListBuilder.create().texOffs(64, 28).addBox(-1.5f, -3f, -2.5f, 5, 2, 5), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    private final ModelPart gear;

    public MageRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MageModel(ctx.bakeLayer(ModelLayers.PLAYER)), 0.45f);
        this.gear = ctx.bakeLayer(GEAR_LAYER);
        this.addLayer(new ItemInHandLayer<>(this, ctx.getItemInHandRenderer()));
        this.addLayer(new GearLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(MageEntity e) {
        return tex("skin", e.bookType(), e.tier().ordinal());
    }

    @Override
    protected boolean shouldShowName(MageEntity e) {
        return super.shouldShowName(e) && (e == this.entityRenderDispatcher.crosshairPickEntity || e.tier() == MageEntity.Tier.ARCHIMAGO)
                && net.minecraft.client.Minecraft.getInstance().screen == null;
    }

    @Override
    protected void scale(MageEntity e, PoseStack ps, float partial) {
        float s = switch (e.tier()) {
            case APRENDIZ -> 0.92f;
            case MAGO -> 1.0f;
            case AVANZADO -> 1.05f;
            default -> 1.12f;
        };
        ps.scale(s, s, s);
    }

    @Override
    public void render(MageEntity e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        if (e.isBroom() && e.isAlive()) {
            drawBroom(e, partial, ps, buf, light);
        }
        super.render(e, yaw, partial, ps, buf, light);
    }

    private void drawBroom(MageEntity e, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        float body = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
        ps.mulPose(Axis.YP.rotationDegrees(180f - body));
        // la escoba cabecea un poco con el movimiento vertical y se inclina al girar
        float sway = 2.5f * Mth.sin((e.tickCount + partial) * 0.13f);
        ps.translate(0, 0.62, 0.0);
        ps.mulPose(Axis.ZP.rotationDegrees(sway));
        ps.mulPose(Axis.XP.rotationDegrees((float) Mth.clamp(e.getDeltaMovement().y * -40.0, -18, 18)));
        ps.mulPose(Axis.YP.rotationDegrees(180f));
        float lum = Math.max(LightTexture.block(light), LightTexture.sky(light)) / 15f;
        float b = 0.35f + 0.65f * lum;
        BookType kind = e.bookType();
        float tr = 1f, tg = 1f, tb = 1f;
        switch (kind) {
            case PLANTAS -> { tr = 0.9f; tg = 1.0f; tb = 0.85f; }
            case CUERVOS -> { tr = 0.62f; tg = 0.55f; tb = 0.75f; }
            case GODSPEED -> { tr = 0.75f; tg = 0.9f; tb = 1.15f; }
            case REY_MALDITO -> { tr = 0.66f; tg = 0.46f; tb = 0.5f; }
            case BARAJA -> { tr = 1.08f; tg = 0.8f; tb = 0.78f; }
        }
        Matrix4f m = ps.last().pose();
        float sv = (float) Mth.clamp(e.getDeltaMovement().horizontalDistance() * 1.6, 0.0, 1.0);
        BroomModel.drawBase(buf, m, b, b * tr, b * tg, b * tb, e.tickCount + partial, sv);
        BroomModel.ctxSpeed = sv;
        BroomModel.ctxLum = b;
        BroomModel.decorate(kind, buf, m, e.tickCount + partial, e.getId());
        ps.popPose();
    }

    // ------------------------------------------------------------------ capa de equipo
    private final class GearLayer extends RenderLayer<MageEntity, MageModel> {
        GearLayer(MageRenderer parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack ps, MultiBufferSource buf, int light, MageEntity e, float limb, float limbAmt, float partial, float age, float yaw, float pitch) {
            if (e.isInvisible()) {
                return;
            }
            int tier = e.tier().ordinal();
            BookType book = e.bookType();
            ResourceLocation gearTex = tex("gear", book, tier);
            VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(gearTex));
            int ov = LivingEntityOverlay(e);
            MageModel pm = getParentModel();

            // sombrero: crece con el nivel (aprendiz con puntas bajas, archimago con la punta curva)
            ps.pushPose();
            pm.head.translateAndRotate(ps);
            float hs = tier == 3 ? 1.12f : tier == 0 ? 0.9f : 1.0f;
            ps.scale(hs, hs, hs);
            ModelPart hat = gear.getChild("hat");
            hat.getChild("c2").visible = tier >= 1;
            hat.getChild("c3").visible = tier >= 2;
            hat.getChild("gem").visible = tier >= 1;
            hat.render(ps, vc, light, ov);
            if (tier >= 1) {
                VertexConsumer gv = buf.getBuffer(RenderType.eyes(tex("glow", book, tier)));
                hat.render(ps, gv, 0xF000F0, OverlayTexture.NO_OVERLAY);
            }
            ps.popPose();

            // capa: se abre hacia atrás con la velocidad (más si vuela) y ondea en reposo
            ps.pushPose();
            pm.body.translateAndRotate(ps);
            ModelPart cape = gear.getChild("cape");
            double speed = Math.sqrt(Mth.lerp(partial, e.xo, e.getX()) * 0 + e.getDeltaMovement().horizontalDistanceSqr());
            float open = (float) Math.min(70.0, speed * 150.0) + (e.isBroom() ? 24f : 0f);
            cape.xRot = (float) Math.toRadians(6.0 + open + 3.0 * Math.sin((e.tickCount + partial) * 0.09));
            cape.zRot = (float) Math.toRadians(1.5 * Math.sin((e.tickCount + partial) * 0.07));
            float cs = tier == 0 ? 0.72f : tier == 3 ? 1.12f : 1.0f;
            ps.scale(1.0f, cs, 1.0f);
            cape.render(ps, vc, light, ov);
            ps.popPose();

            // hombreras de los magos avanzados
            if (tier >= 2) {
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

        private int LivingEntityOverlay(MageEntity e) {
            return net.minecraft.client.renderer.entity.LivingEntityRenderer.getOverlayCoords(e, 0.0f);
        }
    }
}
