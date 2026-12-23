package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.king.KingForm;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Forma Heian: segundo par de brazos (geometría real con las mismas articulaciones) y las marcas negras sobre la piel. */
public class KingFormLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation MARKS = new ResourceLocation(MagiaClover.MODID, "textures/entity/king_marks.png");

    public KingFormLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (!KingForm.any(player.getUUID()) || player.isInvisible()) {
            return;
        }
        float g = KingFx.growthOf(player, partialTick);
        if (g <= 0.02f) {
            return;
        }
        PlayerModel<AbstractClientPlayer> model = getParentModel();
        int alpha = Math.min(255, (int) (g * 255));
        // marcas sobre el cuerpo
        VertexConsumer marks = buffers.getBuffer(RenderType.entityTranslucent(MARKS));
        model.renderToBuffer(ps, marks, light, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, g);
        // segundo par de brazos (piel + marcas)
        VertexConsumer skin = buffers.getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation()));
        extraArm(ps, skin, model.rightArm, model.rightSleeve, light, -1, g);
        extraArm(ps, skin, model.leftArm, model.leftSleeve, light, 1, g);
        extraArm(ps, marks, model.rightArm, model.rightSleeve, light, -1, g);
        extraArm(ps, marks, model.leftArm, model.leftSleeve, light, 1, g);
    }

    private static void extraArm(PoseStack ps, VertexConsumer vc, ModelPart arm, ModelPart sleeve, int light, int side, float g) {
        float x = arm.x;
        float y = arm.y;
        float z = arm.z;
        float rx = arm.xRot;
        float ry = arm.yRot;
        float rz = arm.zRot;
        // baja el brazo al torso y lo cruza un poco al frente
        arm.y = y + 4.6f;
        arm.x = x + side * -0.6f;
        arm.xRot = rx * 0.55f - 0.55f;
        arm.yRot = ry + side * -0.35f;
        arm.zRot = rz * 0.5f + side * -0.12f;
        sleeve.copyFrom(arm);
        arm.render(ps, vc, light, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, g);
        sleeve.render(ps, vc, light, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, g);
        arm.x = x;
        arm.y = y;
        arm.z = z;
        arm.xRot = rx;
        arm.yRot = ry;
        arm.zRot = rz;
        sleeve.copyFrom(arm);
    }
}
