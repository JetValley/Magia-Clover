package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.entity.ShinBossEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Dibuja a los jefes de Shinjuku con sus modelos originales y una capa emisiva (ojos, grietas de brasa, runas). */
public class ShinRenderer extends MobRenderer<ShinBossEntity, ShinModel> {
    private final String name;
    private final ResourceLocation tex, glow;
    private final float scale;
    private final float lift;

    public ShinRenderer(EntityRendererProvider.Context ctx, ShinBossEntity.Kind kind) {
        super(ctx, new ShinModel(ctx.bakeLayer(ShinModel.layer(kind.name().toLowerCase())), kind.name().toLowerCase()), 0.6f);
        this.name = kind.name().toLowerCase();
        this.tex = new ResourceLocation(MagiaClover.MODID, "textures/entity/shin/" + name + ".png");
        this.glow = new ResourceLocation(MagiaClover.MODID, "textures/entity/shin/" + name + "_glow.png");
        this.scale = switch (kind) {
            case SOREN -> 0.92f;
            case UMBRA -> 0.85f;
            case AURELIO -> 0.92f;
            case MAGMOR -> 1.0f;
            case SUMMONER -> 0.95f;
            case NOXAEL -> 2.5f;
        };
        this.lift = kind == ShinBossEntity.Kind.UMBRA ? 1.6f : 0f;
        this.shadowRadius = kind == ShinBossEntity.Kind.UMBRA ? 0f : 0.6f;
        this.addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack ps, MultiBufferSource buf, int light, ShinBossEntity e, float limb, float amt, float partial, float age, float yaw, float pitch) {
                VertexConsumer vc = buf.getBuffer(RenderType.eyes(glow));
                getParentModel().renderToBuffer(ps, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
            }
        });
    }

    @Override
    public void render(ShinBossEntity e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        if (e.hidden()) {
            return;
        }
        super.render(e, yaw, partial, ps, buf, light);
    }

    @Override
    protected float getFlipDegrees(ShinBossEntity e) {
        return e.kind == ShinBossEntity.Kind.NOXAEL ? 0f : 90f;
    }

    @Override
    protected void setupRotations(ShinBossEntity e, PoseStack ps, float age, float yaw, float partial) {
        super.setupRotations(e, ps, age, yaw, partial);
        if (e.kind == ShinBossEntity.Kind.SUMMONER && e.pose() == 2) {
            ps.translate(0, 1.0, 0);
            ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(age * 38f));
            ps.translate(0, -1.0, 0);
        }
    }

    @Override
    protected void scale(ShinBossEntity e, PoseStack ps, float partial) {
        float sc = e.kind == ShinBossEntity.Kind.NOXAEL ? scale * e.sizeFactor() : scale;
        ps.scale(sc, sc, sc);
        float dy = lift;
        if (e.kind == ShinBossEntity.Kind.AURELIO && e.pose() == 1) {
            dy -= 0.5f;
        }
        if (e.kind == ShinBossEntity.Kind.NOXAEL && e.pose() == 4) {
            dy -= Math.min(1f, e.atkT() / 80f) * 2.4f;
        }
        if (dy != 0) {
            ps.translate(0, dy, 0);
        }
    }

    @Override
    protected boolean shouldShowName(ShinBossEntity e) {
        return false;
    }

    @Override
    public ResourceLocation getTextureLocation(ShinBossEntity e) {
        return tex;
    }
}
