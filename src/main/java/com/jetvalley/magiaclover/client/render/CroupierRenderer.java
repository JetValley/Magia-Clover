package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.entity.CroupierEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/** Dibuja a los crupieres: modelo propio por tipo, capa emisiva y escala por tipo. */
public class CroupierRenderer extends MobRenderer<CroupierEntity, CroupierModel> {
    private final Map<CroupierEntity.Kind, CroupierModel> models = new HashMap<>();
    private final Map<CroupierEntity.Kind, ResourceLocation> tex = new HashMap<>(), glow = new HashMap<>();

    public static ModelLayerLocation layer(CroupierEntity.Kind k) {
        return ShinModel.layer(k.model);
    }

    public CroupierRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new CroupierModel(ctx.bakeLayer(layer(CroupierEntity.Kind.NAIPE)), CroupierEntity.Kind.NAIPE.model), 0.6f);
        for (var k : CroupierEntity.Kind.values()) {
            models.put(k, new CroupierModel(ctx.bakeLayer(layer(k)), k.model));
            tex.put(k, new ResourceLocation(MagiaClover.MODID, "textures/entity/shin/" + k.model + ".png"));
            glow.put(k, new ResourceLocation(MagiaClover.MODID, "textures/entity/shin/" + k.model + "_glow.png"));
        }
        this.addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack ps, MultiBufferSource buf, int light, CroupierEntity e, float limb, float amt, float partial, float age, float yaw, float pitch) {
                VertexConsumer vc = buf.getBuffer(RenderType.eyes(glow.get(e.kind())));
                getParentModel().renderToBuffer(ps, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
            }
        });
    }

    @Override
    public void render(CroupierEntity e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        this.model = models.get(e.kind());
        super.render(e, yaw, partial, ps, buf, light);
    }

    @Override
    protected void scale(CroupierEntity e, PoseStack ps, float partial) {
        float s = e.kind().scale;
        ps.scale(s, s, s);
    }

    @Override
    protected boolean shouldShowName(CroupierEntity e) {
        return super.shouldShowName(e) && e == this.entityRenderDispatcher.crosshairPickEntity && net.minecraft.client.Minecraft.getInstance().screen == null;
    }

    @Override
    public ResourceLocation getTextureLocation(CroupierEntity e) {
        return tex.get(e.kind());
    }
}
