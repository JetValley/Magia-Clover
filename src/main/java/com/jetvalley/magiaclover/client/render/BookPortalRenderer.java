package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.entity.BookPortalEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Portal de libro: el grimorio gigante baja flotando desde lo alto de la torre, se abre con el efecto de pasar
 * páginas y al final las dos páginas abiertas se llenan de un portal mágico en 2D.
 */
public class BookPortalRenderer extends EntityRenderer<BookPortalEntity> {
    private static final ResourceLocation SWIRL = new ResourceLocation(MagiaClover.MODID, "textures/entity/portal_swirl.png");
    private static final ResourceLocation RUNES = new ResourceLocation(MagiaClover.MODID, "textures/entity/portal_runes.png");
    static float BOOK_YAW = 90f;
    static float BOOK_STAND = -90f;
    private final float[] flips = new float[GrimoireBookModel.SHEETS];

    public BookPortalRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(BookPortalEntity e) {
        return SWIRL;
    }

    @Override
    public boolean shouldRender(BookPortalEntity e, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) {
        return true;
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0f, 1f);
        return x * x * (3 - 2 * x);
    }

    private static void glowQuad(VertexConsumer vc, Matrix4f m, float w, float h, float r, float g, float b, float a) {
        vc.vertex(m, -w, -h, 0).color(r, g, b, a).uv(0, 1).endVertex();
        vc.vertex(m, w, -h, 0).color(r, g, b, a).uv(1, 1).endVertex();
        vc.vertex(m, w, h, 0).color(r, g, b, a).uv(1, 0).endVertex();
        vc.vertex(m, -w, h, 0).color(r, g, b, a).uv(0, 0).endVertex();
    }

    @Override
    public void render(BookPortalEntity e, float yaw, float partial, PoseStack ps, MultiBufferSource buffers, int light) {
        float t = e.tickCount + partial;
        float descend = ease(t / BookPortalEntity.T_DESCEND);
        float open = ease((t - BookPortalEntity.T_OPEN) / 50f);
        float portal = ease((t - BookPortalEntity.T_PORTAL) / 40f);
        float fall = (1f - descend) * BookPortalEntity.DROP;
        ps.pushPose();
        ps.translate(0, 1.9 + fall + 0.12 * Mth.sin(t * 0.09f), 0);
        // gira mientras baja y se encara hacia el centro de la torre al llegar
        float spin = (1f - descend) * 360f * 1.5f;
        ps.mulPose(Axis.YP.rotationDegrees(e.faceYaw + spin));
        // el libro se endereza (de plano a vertical) al abrirse
        float stand = ease((t - BookPortalEntity.T_STAND) / 40f);
        ps.mulPose(Axis.XP.rotationDegrees(12f * (1f - stand) * Mth.sin(t * 0.07f)));
        float s = 4.2f * Mth.clamp(t / 12f, 0f, 1f);

        // hojas: se pasan una tras otra y quedan 4 a la izquierda y 3 a la derecha
        for (int i = 0; i < flips.length; i++) {
            float start = BookPortalEntity.T_FLIP + i * 7f;
            float k = ease((t - start) / 16f);
            float target = i < 4 ? 0f : 1f;
            flips[i] = Mth.lerp(k, 1f, target);
        }
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(BOOK_YAW));
        ps.mulPose(Axis.ZP.rotationDegrees(BOOK_STAND * stand));
        ps.scale(s, s, s);
        BookRenderer.render(ps, buffers, 0xF000F0, 0, 4, open, flips, t * 0.4f, null);
        ps.popPose();

        // el portal ocupa las dos páginas abiertas
        if (portal > 0.01f) {
            ps.pushPose();
            ps.translate(0, -0.9, 0.6);
            float pw = 1.55f * 1.0f * portal;
            float ph = 1.1f * portal;
            ps.scale(s * 0.36f, s * 0.36f, s * 0.36f);
            VertexConsumer sv = buffers.getBuffer(FxRenderTypes.additiveOnTop(SWIRL));
            for (int layer = 0; layer < 3; layer++) {
                ps.pushPose();
                ps.translate(0, 0, 0.02f * layer);
                ps.mulPose(Axis.ZP.rotationDegrees(t * (layer == 0 ? 3.0f : layer == 1 ? -4.5f : 7f)));
                ps.scale(1.0f, 1.0f, 1.0f);
                float sz = (0.62f - layer * 0.12f) * portal * 1.7f;
                // el remolino se estira al ancho del libro abierto
                ps.pushPose();
                glowQuad(sv, ps.last().pose(), sz * 1.5f, sz, 0.8f + layer * 0.1f, 0.55f + layer * 0.15f, 1f, (0.6f - layer * 0.14f) * portal);
                ps.popPose();
                ps.popPose();
            }
            VertexConsumer rv = buffers.getBuffer(FxRenderTypes.additiveOnTop(RUNES));
            ps.pushPose();
            ps.translate(0, 0, 0.06f);
            ps.mulPose(Axis.ZP.rotationDegrees(-t * 1.8f));
            glowQuad(rv, ps.last().pose(), pw * 1.0f * 1.1f, ph * 1.05f * 1.35f, 1f, 0.9f, 1f, 0.8f * portal);
            ps.popPose();
            VertexConsumer gv = buffers.getBuffer(FxRenderTypes.additive(new ResourceLocation(MagiaClover.MODID, "textures/fx/sf_glow.png")));
            ps.pushPose();
            ps.translate(0, 0, 0.1f);
            glowQuad(gv, ps.last().pose(), pw * 1.9f, ph * 1.5f, 0.55f, 0.35f, 1f, 0.16f * portal * (0.8f + 0.2f * Mth.sin(t * 0.25f)));
            ps.popPose();
            ps.popPose();
        }
        // resplandor suave alrededor mientras baja
        VertexConsumer gv2 = buffers.getBuffer(FxRenderTypes.additive(new ResourceLocation(MagiaClover.MODID, "textures/fx/sf_glow.png")));
        ps.pushPose();
        ps.mulPose(net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        glowQuad(gv2, ps.last().pose(), 3.2f, 3.2f, 0.7f, 0.45f, 1f, 0.35f * (1f - portal * 0.5f));
        ps.popPose();
        ps.popPose();
        super.render(e, yaw, partial, ps, buffers, light);
    }
}
