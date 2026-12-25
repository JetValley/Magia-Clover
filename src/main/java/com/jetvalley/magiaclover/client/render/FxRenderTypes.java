package com.jetvalley.magiaclover.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/** RenderTypes de efectos: brillo aditivo y translúcido, sin escribir profundidad y sin culling. */
public final class FxRenderTypes extends RenderType {
    /** Cada RenderType de efectos tiene su propio BufferBuilder fijo: así pedir otro buffer no cierra (y pierde) los anteriores. */
    private static final Map<RenderType, BufferBuilder> FIXED = new java.util.LinkedHashMap<>();
    public static final MultiBufferSource.BufferSource SOURCE = MultiBufferSource.immediateWithBuffers(FIXED, new BufferBuilder(256));
    private static final Map<ResourceLocation, RenderType> ADD = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> TRANS = new HashMap<>();

    private FxRenderTypes(String n, VertexFormat f, VertexFormat.Mode m, int b, boolean a, boolean s, Runnable x, Runnable y) {
        super(n, f, m, b, a, s, x, y);
    }

    private static final Map<ResourceLocation, RenderType> ADD_TOP = new HashMap<>();

    /** Brillo aditivo que se dibuja siempre por encima (sin prueba de profundidad), p. ej. el portal sobre las páginas. */
    public static RenderType additiveOnTop(ResourceLocation tex) {
        return ADD_TOP.computeIfAbsent(tex, t -> {
            RenderType rt = RenderType.create("magia_fx_add_top", DefaultVertexFormat.POSITION_COLOR_TEX, VertexFormat.Mode.QUADS, 1536, false, true,
                    RenderType.CompositeState.builder()
                            .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorTexShader))
                            .setTextureState(new RenderStateShard.TextureStateShard(t, true, false))
                            .setTransparencyState(ADDITIVE_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setDepthTestState(NO_DEPTH_TEST)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false));
            FIXED.put(rt, new BufferBuilder(262144));
            return rt;
        });
    }

    private static final Map<ResourceLocation, RenderType> TRANS_TOP = new HashMap<>();

    /** Translúcido sin prueba de profundidad: sirve para oscurecer toda la vista (velo negro alrededor de la cámara). */
    public static RenderType translucentOnTop(ResourceLocation tex) {
        return TRANS_TOP.computeIfAbsent(tex, t -> {
            RenderType rt = RenderType.create("magia_fx_trans_top", DefaultVertexFormat.POSITION_COLOR_TEX, VertexFormat.Mode.QUADS, 1536, false, true,
                    RenderType.CompositeState.builder()
                            .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorTexShader))
                            .setTextureState(new RenderStateShard.TextureStateShard(t, true, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setDepthTestState(NO_DEPTH_TEST)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false));
            FIXED.put(rt, new BufferBuilder(4096));
            return rt;
        });
    }

    private static RenderType make(String name, ResourceLocation tex, RenderStateShard.TransparencyStateShard transparency, boolean depth) {
        RenderType rt = RenderType.create(name, DefaultVertexFormat.POSITION_COLOR_TEX, VertexFormat.Mode.QUADS, 1536, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorTexShader))
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, true, false))
                        .setTransparencyState(transparency)
                        .setCullState(NO_CULL)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(depth ? COLOR_DEPTH_WRITE : COLOR_WRITE)
                        .createCompositeState(false));
        FIXED.put(rt, new BufferBuilder(262144));
        return rt;
    }

    public static RenderType additive(ResourceLocation tex) {
        return ADD.computeIfAbsent(tex, t -> make("magia_fx_add", t, ADDITIVE_TRANSPARENCY, false));
    }

    private static final Map<ResourceLocation, RenderType> SOLID = new HashMap<>();

    /** Geometría con textura y profundidad (flor, hojas, tallo). */
    public static RenderType solid(ResourceLocation tex) {
        return SOLID.computeIfAbsent(tex, t -> make("magia_fx_solid", t, TRANSLUCENT_TRANSPARENCY, true));
    }

    public static RenderType translucent(ResourceLocation tex) {
        return TRANS.computeIfAbsent(tex, t -> make("magia_fx_trans", t, TRANSLUCENT_TRANSPARENCY, false));
    }
}
