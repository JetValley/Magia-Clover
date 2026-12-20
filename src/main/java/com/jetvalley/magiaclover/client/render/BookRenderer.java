package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/** Dibuja el grimorio 3D abierto, con el hechizo actual escrito en la página. */
public final class BookRenderer {
    private static GrimoireBookModel model;
    private static final Map<String, ResourceLocation> TEX = new HashMap<>();
    private static final Map<String, ResourceLocation> ICONS = new HashMap<>();

    private static ResourceLocation texture(int book, int leaves) {
        String kind = book == 1 ? "plantas" : book == 2 ? "cuervos" : "misterioso";
        String name = book == 1 || book == 2 ? "grimorio_" + kind + "_" + (leaves >= 4 ? 4 : 3) : "grimorio_misterioso";
        return TEX.computeIfAbsent(name, k -> new ResourceLocation(MagiaClover.MODID, "textures/entity/" + k + ".png"));
    }

    private static final ResourceLocation BLANK = new ResourceLocation(MagiaClover.MODID, "textures/gui/page_blank.png");

    private static ResourceLocation icon(String id) {
        return ICONS.computeIfAbsent(id, k -> new ResourceLocation(MagiaClover.MODID, "textures/gui/spell/" + k + ".png"));
    }

    /**
     * @param open  0 = cerrado, 1 = abierto
     * @param flips posición de cada hoja (1 = pila derecha, 0 = pila izquierda)
     * La escala base es de 1 bloque de ancho de libro cerrado ~ 0.7 bloques; el llamador aplica su propia escala.
     */
    public static void render(PoseStack ps, MultiBufferSource buffers, int light, int book, int leaves,
                              float open, float[] flips, float time, SpellDef spell) {
        if (model == null) {
            model = new GrimoireBookModel(Minecraft.getInstance().getEntityModels().bakeLayer(GrimoireBookModel.LAYER));
        }
        model.setup(time, flips, open);
        ps.pushPose();
        // unidad del modelo = 1/128 de bloque; convención de entidad (y hacia abajo, x espejado)
        ps.scale(-1.0f / 8.0f, -1.0f / 8.0f, 1.0f / 8.0f);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(texture(book, leaves)));
        model.renderToBuffer(ps, vc, light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        if (spell != null && open > 0.95f) {
            renderSpellPage(ps, buffers, light, time, open, spell);
        }
        ps.popPose();
    }

    private static void renderSpellPage(PoseStack ps, MultiBufferSource buffers, int light, float time, float open,
                                        SpellDef spell) {
        float f = GrimoireBookModel.openAngle(time, open);
        ps.pushPose();
        float o = Math.max(0f, Math.min(1f, open));
        ps.translate(Math.sin(f) * GrimoireBookModel.K / 16.0, 0, 0);
        ps.mulPose(Axis.YP.rotation(f + GrimoireBookModel.DOME * o));
        ps.scale(1.0f / 16.0f, 1.0f / 16.0f, 1.0f / 16.0f);
        ps.translate(0, -32, 0);
        float z = com.jetvalley.magiaclover.magic.DebugTune.V[5];
        float pc = GrimoireBookModel.PAGE_CURL * o;
        Font font = Minecraft.getInstance().font;
        Component name = spell.name();
        final float ix0 = 9.5f;
        final float ix1 = 29.5f;
        // tres pasadas (fondo liso, icono, nombre): un BufferSource cierra el lote anterior al pedir otro tipo de buffer
        for (int pass = 0; pass < 3; pass++) {
            ps.pushPose();
            VertexConsumer vc = pass == 0 ? buffers.getBuffer(RenderType.entityCutoutNoCull(BLANK))
                    : pass == 1 ? buffers.getBuffer(RenderType.entityCutoutNoCull(icon(spell.id))) : null;
            for (int k = 0; k < GrimoireBookModel.CURL; k++) {
                if (k > 0) {
                    ps.translate(10, 0, 0);
                    ps.mulPose(Axis.YP.rotation(-pc));
                }
                if (pass == 0) {
                    // pergamino liso: tapa el falso texto de la página bajo el icono y el nombre
                    quad(vc, ps, light, 0f, 7f, 10f, 31f, z, 0f, 1f);
                    quad(vc, ps, light, 0f, 36.5f, 10f, 44.5f, z, 0f, 1f);
                } else if (pass == 1) {
                    float s0 = Math.max(ix0, 10f * k);
                    float s1 = Math.min(ix1, 10f * k + 10f);
                    if (s1 > s0) {
                        float ua = (s0 - ix0) / (ix1 - ix0);
                        float ub = (s1 - ix0) / (ix1 - ix0);
                        quad(vc, ps, light, s0 - 10f * k, 9.5f, s1 - 10f * k, 29.5f, z + 0.1f, ua, ub);
                    }
                } else if (k == 2) {
                    int w = font.width(name);
                    float s = Math.min(0.55f, 32.0f / Math.max(1, w));
                    ps.pushPose();
                    ps.translate(w * s / 2.0f, 40.5f - 4.0f * s, z + 1.6f);
                    ps.scale(-s, s, s);
                    font.drawInBatch(name, 0, 0, 0xFF3A2410, false, ps.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, light);
                    ps.popPose();
                }
            }
            ps.popPose();
        }
        ps.popPose();
    }

    // Ajustes de orientación de la página (se calibran con la prueba visual)
    

    private static void quad(VertexConsumer vc, PoseStack ps, int light, float x0, float y0, float x1, float y1, float z,
                              float fa, float fb) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        float nz = com.jetvalley.magiaclover.magic.DebugTune.V[6];
        // y hacia abajo en este espacio: (x0,y0) es la esquina superior izquierda de la imagen
        boolean flip = com.jetvalley.magiaclover.magic.DebugTune.V[6] <= 0;
        float ua = flip ? 1 - fa : fa;
        float ub = flip ? 1 - fb : fb;
        v(vc, m, n, x0, y1, z, ua, 1, light, nz);
        v(vc, m, n, x1, y1, z, ub, 1, light, nz);
        v(vc, m, n, x1, y0, z, ub, 0, light, nz);
        v(vc, m, n, x0, y0, z, ua, 0, light, nz);
    }

    private static void v(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float z, float u, float vv,
                          int light, float nz) {
        vc.vertex(m, x, y, z).color(255, 255, 255, 255).uv(u, vv).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light).normal(n, 0, 0, nz).endVertex();
    }

    private BookRenderer() {
    }
}
