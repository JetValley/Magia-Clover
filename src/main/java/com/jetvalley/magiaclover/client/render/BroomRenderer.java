package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.entity.BroomEntity;
import com.jetvalley.magiaclover.magic.BookType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Escoba 3D: mango de madera que se afina hacia adelante y un manojo de paja amarrado atrás. */
public class BroomRenderer extends EntityRenderer<BroomEntity> {
    private static final ResourceLocation WOOD = new ResourceLocation(MagiaClover.MODID, "textures/entity/broom_wood.png");
    private static final ResourceLocation STRAW = new ResourceLocation(MagiaClover.MODID, "textures/entity/broom_straw.png");
    private static final ResourceLocation ROPE = new ResourceLocation(MagiaClover.MODID, "textures/entity/broom_rope.png");

    public BroomRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.3f;
    }

    @Override
    public ResourceLocation getTextureLocation(BroomEntity entity) {
        return WOOD;
    }

    @Override
    public void render(BroomEntity e, float yaw, float partial, PoseStack ps, MultiBufferSource buffers, int light) {
        ps.pushPose();
        float y = Mth.rotLerp(partial, e.yRotO, e.getYRot());
        float x = Mth.lerp(partial, e.xRotO, e.getXRot());
        ps.mulPose(Axis.YP.rotationDegrees(180f - y));
        ps.mulPose(Axis.XP.rotationDegrees(-x));
        ps.translate(0, 0.2, 0);
        float roll = 3.0f * Mth.sin((e.tickCount + partial) * 0.15f);
        ps.mulPose(Axis.ZP.rotationDegrees(roll));
        // la malla se dibuja con +Z hacia adelante en su propio marco; el marco del render mira a -Z, así que giramos 180
        ps.mulPose(Axis.YP.rotationDegrees(180f));
        float lum = Math.max(LightTexture.block(light), LightTexture.sky(light)) / 15f;
        float b = 0.35f + 0.65f * lum;
        BookType kind = e.getBookType();
        float tr = 1f, tg = 1f, tb = 1f;
        if (kind == BookType.PLANTAS) {
            tr = 0.9f;
            tg = 1.0f;
            tb = 0.85f;
        } else if (kind == BookType.CUERVOS) {
            tr = 0.62f;
            tg = 0.55f;
            tb = 0.75f;
        } else if (kind == BookType.GODSPEED) {
            tr = 0.75f;
            tg = 0.9f;
            tb = 1.15f;
        } else if (kind == BookType.REY_MALDITO) {
            // madera ennegrecida y paja chamuscada, con un tinte carmesí
            tr = 0.66f;
            tg = 0.46f;
            tb = 0.5f;
        } else if (kind == BookType.BARAJA) {
            // mango y paja de bufón: carmesí y crema
            tr = 1.08f;
            tg = 0.8f;
            tb = 0.78f;
        }
        Matrix4f m = ps.last().pose();
        if (kind == BookType.CUERVOS) {
            renderCrows(e, partial, ps, buffers, m, light);
            ps.popPose();
            super.render(e, yaw, partial, ps, buffers, light);
            return;
        }
        float svis = e.speedVisO + (e.speedVis - e.speedVisO) * partial;
        if (e.getStyle() > 0) {
            // estilo de tienda: modelo completo propio en lugar de la escoba del grimorio
            BroomStyles.draw(e.getStyle(), buffers, m, b, e.tickCount + partial, svis, e.getId());
            ps.popPose();
            super.render(e, yaw, partial, ps, buffers, light);
            return;
        }
        if (kind == BookType.AGUA || kind == BookType.MAREA) {
            WaterBroom.draw(buffers, m, b, e.tickCount + partial, svis, e.getId());
            ps.popPose();
            super.render(e, yaw, partial, ps, buffers, light);
            return;
        }
        BroomModel.drawBase(buffers, m, b, b * tr, b * tg, b * tb, e.tickCount + partial, svis);
        BroomModel.ctxSpeed = svis;
        BroomModel.ctxLum = b;
        BroomModel.decorate(kind, buffers, m, e.tickCount + partial, e.getId());
        ps.popPose();
        super.render(e, yaw, partial, ps, buffers, light);
    }

    /** Escoba de Cuervos: el jugador se vuelve un cuervo gigante; el pasajero va rodeado y cargado por cuervos. */
    private void renderCrows(BroomEntity e, float partial, PoseStack ps, MultiBufferSource buffers, Matrix4f m, int light) {
        float t = e.tickCount + partial;
        float sv = e.speedVisO + (e.speedVis - e.speedVisO) * partial;
        Entity pilot = e.pilot();
        float age = pilot == null ? 20f : e.mountAge(pilot) + partial;
        float grow = Mth.clamp((age - 3f) / 9f, 0f, 1f);
        grow = grow * grow * (3 - 2 * grow);
        VertexConsumer fv = buffers.getBuffer(FxRenderTypes.solid(SpellFx.fxTexture("sf_feather")));
        Vector3f f = new Vector3f(0, 0, 1);
        Vector3f up = new Vector3f(0, 1, 0);
        Vector3f sd = new Vector3f(1, 0, 0);
        float amp = 0.62f - 0.38f * Mth.clamp(sv / 0.9f, 0f, 1f);
        float flap = 0.25f + amp * Mth.sin(t * (0.45f + sv * 0.5f));
        if (grow > 0.01f) {
            SpellFx.drawCrow(fv, m, new Vector3f(0, -0.05f, 0), f, up, sd, 1.25f * grow, flap, 1f, 0f);
        }
        // bandada que converge sobre el jugador al transformarse
        if (age < 16f) {
            float k = Mth.clamp(age / 16f, 0f, 1f);
            for (int i = 0; i < 9; i++) {
                float a = i * 0.7f + k * 5f;
                float r = (1f - k) * (3.2f - 0.15f * i);
                SpellFx.drawCrow(fv, m, new Vector3f(Mth.cos(a) * r, -0.9f + k * 0.8f + 0.12f * i * (1f - k), Mth.sin(a) * r),
                        new Vector3f(-Mth.sin(a), 0, Mth.cos(a)).normalize(), up, new Vector3f(Mth.cos(a), 0, Mth.sin(a)),
                        0.32f, 0.3f * Mth.sin(t * 0.8f + i), 1f - k * 0.6f, 0f);
            }
        }
        if (e.getPassengers().size() > 1) {
            Vector3f pc = new Vector3f(0, -0.65f, -1.05f);
            for (int i = 0; i < 6; i++) {
                float a = t * 0.09f + i * Mth.TWO_PI / 6f;
                Vector3f pos = new Vector3f(pc).add(Mth.cos(a) * 0.95f, 0.25f * Mth.sin(a * 2f + i), Mth.sin(a) * 0.95f);
                SpellFx.drawCrow(fv, m, pos, f, up, sd, 0.34f, 0.35f * Mth.sin(t * 0.7f + i * 1.3f) + 0.15f, 1f, 0f);
            }
            for (int s = -1; s <= 1; s += 2) {
                SpellFx.drawCrow(fv, m, new Vector3f(s * 0.40f, -0.02f, -1.0f + 0.1f * Mth.sin(t * 0.3f + s)), f, up, sd, 0.52f,
                        0.3f * Mth.sin(t * 0.55f + s) + 0.15f, 1f, 0f);
            }
        }
    }
}
