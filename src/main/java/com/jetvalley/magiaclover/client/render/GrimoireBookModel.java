package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Libro 3D detallado (tapas con grosor, lomo, bloque de páginas y dos hojas que pasan).
 * Misma mecánica que el libro de la mesa de encantamientos, pero a 8x de resolución:
 * 1 unidad del modelo = 1/128 de bloque, y la textura es de 512x256.
 */
public class GrimoireBookModel extends Model {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(MagiaClover.MODID, "grimoire_book"), "main");
    /** Unidades de modelo por unidad vanilla (1/16 de bloque). */
    public static final float K = 8.0f;

    private final ModelPart root;
    private final ModelPart leftLid;
    private final ModelPart rightLid;
    private final ModelPart leftPages;
    private final ModelPart rightPages;
    /** Tiras encadenadas de tapas y páginas: cada una gira un poco más para curvar el libro. */
    public static final int CURL = 4;
    public static final float DOME = 0.07f;
    public static final float PAGE_CURL = 0.075f;
    private final ModelPart[] lidL = new ModelPart[CURL];
    private final ModelPart[] lidR = new ModelPart[CURL];
    private final ModelPart[] pagL = new ModelPart[CURL];
    private final ModelPart[] pagR = new ModelPart[CURL];
    public static final int SHEETS = 7;
    public static final int STRIPS = 4;
    private final ModelPart[][] sheets = new ModelPart[SHEETS][STRIPS];

    public GrimoireBookModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.leftLid = root.getChild("left_lid");
        this.rightLid = root.getChild("right_lid");
        this.leftPages = root.getChild("left_pages");
        this.rightPages = root.getChild("right_pages");
        chain(leftLid, "ll", lidL);
        chain(rightLid, "rl", lidR);
        chain(leftPages, "lp", pagL);
        chain(rightPages, "rp", pagR);
        for (int i = 0; i < SHEETS; i++) {
            ModelPart part = root.getChild("s" + i + "_0");
            sheets[i][0] = part;
            for (int k = 1; k < STRIPS; k++) {
                part = part.getChild("s" + i + "_" + k);
                sheets[i][k] = part;
            }
        }
    }

    private static void chain(ModelPart head, String prefix, ModelPart[] out) {
        ModelPart part = head;
        out[0] = head;
        for (int k = 1; k < CURL; k++) {
            part = part.getChild(prefix + k);
            out[k] = part;
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        // tapas: 4 tiras de 12 unidades que se encadenan
        PartDefinition ll = r.addOrReplaceChild("left_lid", CubeListBuilder.create().texOffs(36, 0).addBox(-12, -40, 0, 12, 80, 3),
                PartPose.offset(0, 0, -8));
        PartDefinition rl = r.addOrReplaceChild("right_lid", CubeListBuilder.create().texOffs(102, 0).addBox(0, -40, 0, 12, 80, 3),
                PartPose.offset(0, 0, 8));
        for (int k = 1; k < CURL; k++) {
            ll = ll.addOrReplaceChild("ll" + k, CubeListBuilder.create().texOffs(36 - 12 * k, 0).addBox(-12, -40, 0, 12, 80, 3),
                    PartPose.offset(-12, 0, 0));
            rl = rl.addOrReplaceChild("rl" + k, CubeListBuilder.create().texOffs(102 + 12 * k, 0).addBox(0, -40, 0, 12, 80, 3),
                    PartPose.offset(12, 0, 0));
        }
        r.addOrReplaceChild("seam", CubeListBuilder.create().texOffs(204, 0).addBox(-11, -40, -2, 22, 80, 2),
                PartPose.rotation(0, Mth.HALF_PI, 0));
        PartDefinition lp = r.addOrReplaceChild("left_pages", CubeListBuilder.create().texOffs(0, 86).addBox(0, -32, -7.92f, 10, 64, 8),
                PartPose.ZERO);
        PartDefinition rp = r.addOrReplaceChild("right_pages", CubeListBuilder.create().texOffs(96, 86).addBox(0, -32, -0.08f, 10, 64, 8),
                PartPose.ZERO);
        for (int k = 1; k < CURL; k++) {
            lp = lp.addOrReplaceChild("lp" + k, CubeListBuilder.create().texOffs(10 * k, 86).addBox(0, -32, -7.92f, 10, 64, 8),
                    PartPose.offset(10, 0, 0));
            rp = rp.addOrReplaceChild("rp" + k, CubeListBuilder.create().texOffs(96 + 10 * k, 86).addBox(0, -32, -0.08f, 10, 64, 8),
                    PartPose.offset(10, 0, 0));
        }
        for (int i = 0; i < SHEETS; i++) {
            int u = i % 2 == 0 ? 192 : 272;
            PartDefinition part = r.addOrReplaceChild("s" + i + "_0",
                    CubeListBuilder.create().texOffs(u, 86).addBox(0, -32, 0, 10, 64, 0.04f), PartPose.ZERO);
            for (int k = 1; k < STRIPS; k++) {
                part = part.addOrReplaceChild("s" + i + "_" + k,
                        CubeListBuilder.create().texOffs(u + 20 * k, 86).addBox(0, -32, 0, 10, 64, 0.04f),
                        PartPose.offset(10, 0, 0));
            }
        }
        return LayerDefinition.create(mesh, 512, 256);
    }

    /** Ángulo de apertura (radianes) de cada mitad, con una respiración suave. */
    public static float openAngle(float time, float open) {
        return (Mth.sin(time * 0.02f) * 0.1f + 1.25f) * open;
    }

    /** @param flips posición de cada hoja: 1 = pila derecha, 0 = pila izquierda. */
    public void setup(float time, float[] flips, float open) {
        float f = openAngle(time, open);
        leftLid.yRot = (float) Math.PI + f;
        rightLid.yRot = -f;
        // las páginas forman una cúpula suave: el centro (lomo) sube y los bordes bajan
        float dome = DOME * Mth.clamp(open, 0, 1);
        leftPages.yRot = f + dome;
        rightPages.yRot = -f - dome;
        // curvatura real: cada tira gira un poco más, así las páginas se arquean desde el lomo y los bordes caen
        float o = Mth.clamp(open, 0, 1);
        float pc = PAGE_CURL * o;
        float lc = 0.05f * o;
        for (int k = 1; k < CURL; k++) {
            pagL[k].yRot = pc;
            pagR[k].yRot = -pc;
            lidL[k].yRot = -lc;
            lidR[k].yRot = lc;
        }
        float x = Mth.sin(f) * K;
        leftPages.x = x;
        rightPages.x = x;
        for (int i = 0; i < SHEETS; i++) {
            float fl = i < flips.length ? flips[i] : 0.0f;
            float bend = -0.30f * Mth.sin((float) Math.PI * fl) * Mth.clamp(open, 0, 1);
            ModelPart base = sheets[i][0];
            float side = fl < 0.5f ? -1f : 1f;
            base.yRot = f - f * 2.0f * fl + bend * 0.5f + (fl < 0.5f ? 1f : -1f) * 0.07f * Mth.clamp(open, 0, 1) * (1 - 2 * Math.abs(fl - 0.5f) * 0f);
            base.x = x;
            // la hoja se arquea: la punta se queda atrás
            for (int k = 1; k < STRIPS; k++) {
                sheets[i][k].yRot = bend;
            }
            // una hoja que no se mueve queda escondida dentro de su pila
            base.visible = true;
        }
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay,
                               float r, float g, float b, float a) {
        root.render(ps, vc, light, overlay, r, g, b, a);
    }
}
