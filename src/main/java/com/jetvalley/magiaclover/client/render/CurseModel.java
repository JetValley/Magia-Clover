package com.jetvalley.magiaclover.client.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.entity.CurseEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

/** Modelos originales de las maldiciones: la geometría sale de assets/magiaclover/curse/<especie>.json (misma fuente que las texturas). */
public class CurseModel extends EntityModel<CurseEntity> {
    public static ModelLayerLocation layer(String species) {
        return new ModelLayerLocation(new ResourceLocation(MagiaClover.MODID, "curse_" + species), "main");
    }

    private static JsonObject load(String species) {
        try (var in = CurseModel.class.getResourceAsStream("/assets/" + MagiaClover.MODID + "/curse/" + species + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(in)).getAsJsonObject();
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo cargar el modelo de la maldición " + species, e);
        }
    }

    public static LayerDefinition createLayer(String species) {
        JsonObject js = load(species);
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> defs = new HashMap<>();
        for (var el : js.getAsJsonArray("parts")) {
            JsonObject p = el.getAsJsonObject();
            CubeListBuilder cubes = CubeListBuilder.create();
            for (var ce : p.getAsJsonArray("cubes")) {
                JsonObject c = ce.getAsJsonObject();
                JsonArray o = c.getAsJsonArray("o"), s = c.getAsJsonArray("s"), uv = c.getAsJsonArray("uv");
                cubes.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt()).addBox(o.get(0).getAsFloat(), o.get(1).getAsFloat(), o.get(2).getAsFloat(),
                        s.get(0).getAsFloat(), s.get(1).getAsFloat(), s.get(2).getAsFloat());
            }
            JsonArray off = p.getAsJsonArray("off"), rot = p.getAsJsonArray("rot");
            PartDefinition parent = p.get("parent").getAsString().isEmpty() ? mesh.getRoot() : defs.get(p.get("parent").getAsString());
            defs.put(p.get("name").getAsString(), parent.addOrReplaceChild(p.get("name").getAsString(), cubes,
                    PartPose.offsetAndRotation(off.get(0).getAsFloat(), off.get(1).getAsFloat(), off.get(2).getAsFloat(),
                            rot.get(0).getAsFloat(), rot.get(1).getAsFloat(), rot.get(2).getAsFloat())));
        }
        return LayerDefinition.create(mesh, js.get("texW").getAsInt(), js.get("texH").getAsInt());
    }

    private final ModelPart root;
    private final Map<String, ModelPart> parts = new HashMap<>();
    private final Map<String, float[]> rest = new HashMap<>();

    public CurseModel(ModelPart root, String species) {
        this.root = root;
        Map<String, String> parents = new HashMap<>();
        for (var el : load(species).getAsJsonArray("parts")) {
            JsonObject p = el.getAsJsonObject();
            parents.put(p.get("name").getAsString(), p.get("parent").getAsString());
        }
        for (String name : parents.keySet()) {
            java.util.ArrayDeque<String> chain = new java.util.ArrayDeque<>();
            for (String n = name; !n.isEmpty(); n = parents.get(n)) {
                chain.addFirst(n);
            }
            ModelPart mp = root;
            for (String n : chain) {
                mp = mp.getChild(n);
            }
            parts.put(name, mp);
            rest.put(name, new float[]{mp.xRot, mp.yRot, mp.zRot, mp.y});
        }
    }

    private void rot(String n, float x, float y, float z) {
        ModelPart p = parts.get(n);
        if (p != null) {
            float[] r = rest.get(n);
            p.xRot = r[0] + x;
            p.yRot = r[1] + y;
            p.zRot = r[2] + z;
        }
    }

    @Override
    public void setupAnim(CurseEntity e, float limb, float amt, float age, float yaw, float pitch) {
        float ay = yaw * Mth.DEG_TO_RAD, ap = pitch * Mth.DEG_TO_RAD;
        switch (e.species) {
            case ENCORVADO -> {
                float s = Mth.cos(limb * 0.7f) * 1.1f * amt;
                rot("legR", s, 0, 0);
                rot("legL", -s, 0, 0);
                rot("armR", -s * 0.9f, 0, 0);
                rot("armL", s * 0.9f, 0, 0);
                rot("foreR", -0.5f - Math.abs(s) * 0.4f, 0, 0);
                rot("foreL", -0.5f - Math.abs(s) * 0.4f, 0, 0);
                rot("tail", 0, Mth.sin(age * 0.2f) * 0.3f, 0);
                rot("head", ap * 0.6f, ay * 0.6f, 0);
                rot("jaw", 0.25f + 0.2f * Mth.sin(age * 0.25f) + (e.isAggressive() ? 0.35f : 0), 0, 0);
                rot("body", 0, Mth.sin(limb * 0.35f) * 0.1f * amt, 0);
            }
            case PELUDO -> {
                float s = Mth.cos(limb * 0.6f) * 0.9f * amt;
                rot("legR", s, 0, 0);
                rot("legL", -s, 0, 0);
                rot("armR", -s * 0.8f, 0, Mth.sin(age * 0.1f) * 0.05f);
                rot("armL", s * 0.8f, 0, -Mth.sin(age * 0.1f) * 0.05f);
                rot("foreR", -0.4f, 0, 0);
                rot("foreL", -0.4f, 0, 0);
                rot("body", ap * 0.3f, ay * 0.4f, Mth.sin(limb * 0.5f) * 0.12f * amt);
                rot("eye", 0, 0, Mth.sin(age * 0.15f) * 0.12f);
            }
            case PULPO -> {
                rot("head", ap * 0.5f, ay * 0.5f, 0);
                for (int i = 0; i < 8; i++) {
                    rot("t" + i, Mth.sin(age * 0.15f + i) * 0.3f + 0.1f, 0, Mth.cos(age * 0.13f + i * 1.7f) * 0.3f);
                    rot("u" + i, Mth.sin(age * 0.2f + i * 0.8f) * 0.45f, 0, Mth.cos(age * 0.17f + i) * 0.35f);
                }
                ModelPart head = parts.get("head");
                if (head != null) {
                    head.y = rest.get("head")[3] + Mth.sin(age * 0.1f) * 0.8f;
                }
            }
        }
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        root.render(ps, vc, light, overlay, r, g, b, a);
    }
}
