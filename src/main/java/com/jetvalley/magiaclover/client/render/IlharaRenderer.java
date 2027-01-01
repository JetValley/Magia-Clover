package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.entity.IlharaEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Ilhara, la Primera Marea: espíritu de agua gigante dibujado con superficies paramétricas translúcidas (sin modelo de archivo). */
public class IlharaRenderer extends EntityRenderer<IlharaEntity> {
    private static final ResourceLocation WHITE = SpellFx.fxTexture("sf_white");
    private static final ResourceLocation GLOW = SpellFx.fxTexture("king_glow");
    private static final float PI2 = (float) (Math.PI * 2);

    public IlharaRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(IlharaEntity e) {
        return WHITE;
    }

    @Override
    public boolean shouldRender(IlharaEntity e, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(IlharaEntity e, float yaw, float partial, PoseStack ps, MultiBufferSource buffers, int light) {
        float t = e.tickCount + partial;
        float bob = 0.12f * Mth.sin(t * 0.05f);
        ps.pushPose();
        float body = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
        ps.mulPose(Axis.YP.rotationDegrees(180f - body));
        ps.translate(0, 0.55f + bob, 0);
        ps.scale(1.25f, 1.25f, 1.25f);
        Matrix4f m = ps.last().pose();
        VertexConsumer glass = buffers.getBuffer(FxRenderTypes.translucent(WHITE));
        VertexConsumer glow = buffers.getBuffer(FxRenderTypes.additive(GLOW));

        // --- túnica / cola de agua
        for (int layer = 0; layer < 2; layer++) {
            final float lay = layer;
            final float rs = 1f - 0.16f * layer;
            ParamMesh.surface(glass, m, (u, v, out) -> {
                float r = (0.3f + 0.75f * v * v + 0.12f * v) * rs + 0.05f * Mth.sin(u * 5f + t * 0.08f + v * 6f) * v;
                float tw = u + v * 0.9f * Mth.sin(t * 0.03f);
                out.set(r * Mth.cos(tw), 1.55f - 2.45f * v - 0.05f * lay, r * Mth.sin(tw) * 0.85f + 0.2f * v * v);
            }, 28, 14, 0f, PI2, 0f, 1f, 0f, 1f, 0f, 1f,
                    layer == 0 ? 0.04f : 0.02f, layer == 0 ? 0.42f : 0.2f, layer == 0 ? 0.95f : 0.75f, layer == 0 ? 0.6f : 0.8f, 0.08f);
        }
        // --- torso
        ParamMesh.surface(glass, m, (u, v, out) -> {
            float a = Mth.lerp(v, -1.5708f, 1.5708f);
            out.set(0.3f * Mth.cos(a) * Mth.cos(u), 1.95f + 0.42f * Mth.sin(a), 0.2f * Mth.cos(a) * Mth.sin(u));
        }, 14, 8, 0f, PI2, 0f, 1f, 0f, 1f, 0f, 1f, 0.08f, 0.45f, 0.95f, 0.92f, 0.08f);
        // --- cabeza
        ParamMesh.surface(glass, m, (u, v, out) -> {
            float a = Mth.lerp(v, -1.5708f, 1.5708f);
            out.set(0.23f * Mth.cos(a) * Mth.cos(u), 2.58f + 0.27f * Mth.sin(a), 0.22f * Mth.cos(a) * Mth.sin(u));
        }, 14, 8, 0f, PI2, 0f, 1f, 0f, 1f, 0f, 1f, 0.3f, 0.65f, 0.95f, 0.97f, 0.08f);
        BroomModel.glowCross(glow, m, -0.09f, 2.6f, -0.2f, 0.09f, 1f, 0.95f, 0.6f, 0.95f);
        BroomModel.glowCross(glow, m, 0.09f, 2.6f, -0.2f, 0.09f, 1f, 0.95f, 0.6f, 0.95f);
        // --- cabello largo
        for (int i = 0; i < 9; i++) {
            final float off = (i - 4) * 0.075f;
            final int ii = i;
            ParamMesh.surface(glass, m, (u, v, out) -> {
                float w = 0.04f * (1f - v * 0.6f);
                float sway = 0.14f * Mth.sin(t * 0.05f + ii * 0.7f + v * 4f) * v;
                out.set(off * (1f + 1.2f * v) + (u - 0.5f) * 2f * w + sway, 2.75f - 1.9f * v, 0.18f + 0.22f * v + 0.05f * Mth.sin(t * 0.04f + v * 3f + ii));
            }, 1, 10, 0f, 1f, 0f, 1f, 0f, 1f, 0f, 1f, 0.05f, 0.5f, 1f, 0.75f, 0.3f);
        }
        // --- corona de agua y halo
        for (int i = 0; i < 9; i++) {
            final float a = PI2 * i / 9f;
            final float hgt = (i % 2 == 0 ? 0.42f : 0.26f) + 0.03f * Mth.sin(t * 0.12f + i);
            final float cx = 0.27f * Mth.cos(a), cz = 0.27f * Mth.sin(a);
            ParamMesh.surface(glass, m, (u, v, out) -> {
                float r = 0.06f * (1f - v);
                out.set(cx + r * Mth.cos(u), 2.78f + hgt * v, cz + r * Mth.sin(u));
            }, 6, 4, 0f, PI2, 0f, 1f, 0f, 1f, 0f, 1f, 0.3f, 0.8f, 1f, 0.9f, 0.5f);
            BroomModel.glowCross(glow, m, cx, 2.78f + hgt, cz, 0.12f, 0.7f, 1f, 1f, 0.55f);
        }
        BroomModel.glowCross(glow, m, 0f, 2.7f, 0.25f, 1.6f, 0.3f, 0.85f, 1f, 0.12f + 0.04f * Mth.sin(t * 0.08f));
        // --- brazos extendidos con mangas fluidas
        for (int s = -1; s <= 1; s += 2) {
            final float side = s;
            final float lift = 0.15f * Mth.sin(t * 0.06f + side);
            ParamMesh.surface(glass, m, (u, v, out) -> {
                float r = 0.07f + 0.2f * v * v;
                float px = side * (0.3f + 0.55f * v), py = 2.2f - 0.5f * v + lift * v, pz = -0.55f * v;
                out.set(px + r * Mth.cos(u), py + r * Mth.sin(u) * 0.8f, pz + r * Mth.sin(u) * 0.3f + 0.08f * v * Mth.sin(t * 0.07f + v * 5f));
            }, 10, 8, 0f, PI2, 0f, 1f, 0f, 1f, 0f, 1f, 0.1f, 0.55f, 1f, 0.8f, 0.3f);
            BroomModel.glowCross(glow, m, side * 0.85f, 1.7f + lift, -0.55f, 0.24f, 0.7f, 1f, 1f, 0.55f);
        }
        // esfera de agua entre las manos
        float pulse = 0.85f + 0.15f * Mth.sin(t * 0.13f);
        BroomModel.glowCross(glow, m, 0f, 1.75f, -0.62f, 0.38f * pulse, 0.4f, 0.9f, 1f, 0.3f);
        BroomModel.glowCross(glow, m, 0f, 1.75f, -0.62f, 0.14f * pulse, 1f, 1f, 1f, 0.55f);
        // --- alas de plumas de agua
        for (int s = -1; s <= 1; s += 2) {
            final float side = s;
            float flap = Mth.sin(t * 0.05f) * 0.14f;
            for (int i = 0; i < 8; i++) {
                float k = i / 7f;
                float ang = (1.2f - 1.9f * k) + flap * (1f - 0.4f * k);
                float len = (2.3f - 0.9f * Math.abs(k - 0.25f) - 0.3f * k);
                float wid = 0.22f - 0.04f * k;
                float dx = side * Mth.cos(ang), dy = Mth.sin(ang), dz = 0.25f + 0.12f * k;
                float px = -dy, py = dx;
                float pl = (float) Math.sqrt(px * px + py * py);
                final float nx = px / pl, ny = py / pl;
                final float fdx = dx, fdy = dy, fdz = dz, fl = len, fw = wid;
                for (int layer = 0; layer < 2; layer++) {
                    final boolean inner = layer == 1;
                    ParamMesh.surface(glass, m, (u, v, out) -> {
                        float w = fw * (float) Math.sin(Math.PI * Math.pow(v, 0.55)) * (inner ? 0.55f : 1f);
                        out.set(side * 0.2f + fdx * fl * v + nx * (u - 0.5f) * 2f * w, 2.05f + fdy * fl * v + ny * (u - 0.5f) * 2f * w, 0.2f + fdz * fl * v * 0.5f + 0.1f * v * v);
                    }, 2, 10, 0f, 1f, 0f, 1f, 0f, 1f, 0f, 1f,
                            inner ? 0.2f : 0.03f, inner ? 0.7f : 0.35f, 1f, inner ? 0.8f : 0.8f, 0.3f);
                }
                BroomModel.glowCross(glow, m, side * 0.2f + dx * len, 2.05f + dy * len, 0.2f + dz * len * 0.5f + 0.1f, 0.2f, 0.5f, 0.95f, 1f, 0.6f);
            }
        }
        // --- gotas orbitando
        for (int i = 0; i < 12; i++) {
            float a = t * 0.025f + i * PI2 / 12f;
            float r = 1.5f + 0.15f * Mth.sin(t * 0.04f + i);
            float y = 1.9f + 0.7f * Mth.sin(t * 0.03f + i * 1.3f);
            BroomModel.glowCross(glow, m, r * Mth.cos(a), y, r * Mth.sin(a), 0.09f, 0.5f, 0.92f, 1f, 0.7f);
            BroomModel.glowCross(glow, m, r * Mth.cos(a), y, r * Mth.sin(a), 0.04f, 1f, 1f, 1f, 0.7f);
        }
        ps.popPose();
    }
}
