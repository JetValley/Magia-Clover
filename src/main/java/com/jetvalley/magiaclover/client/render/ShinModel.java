package com.jetvalley.magiaclover.client.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.entity.ShinBossEntity;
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

/** Modelos originales de los jefes de Shinjuku: geometría desde assets/magiaclover/shin/<nombre>.json (misma fuente que las texturas HD). */
public class ShinModel extends EntityModel<ShinBossEntity> {
    public static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(new ResourceLocation(MagiaClover.MODID, "shin_" + name), "main");
    }

    private static JsonObject load(String name) {
        try (var in = ShinModel.class.getResourceAsStream("/assets/" + MagiaClover.MODID + "/shin/" + name + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(in)).getAsJsonObject();
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo cargar el modelo " + name, e);
        }
    }

    public static LayerDefinition createLayer(String name) {
        JsonObject js = load(name);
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

    public ShinModel(ModelPart root, String name) {
        this.root = root;
        Map<String, String> parents = new HashMap<>();
        for (var el : load(name).getAsJsonArray("parts")) {
            JsonObject p = el.getAsJsonObject();
            parents.put(p.get("name").getAsString(), p.get("parent").getAsString());
        }
        for (String n : parents.keySet()) {
            java.util.ArrayDeque<String> chain = new java.util.ArrayDeque<>();
            for (String x = n; !x.isEmpty(); x = parents.get(x)) {
                chain.addFirst(x);
            }
            ModelPart mp = root;
            for (String x : chain) {
                mp = mp.getChild(x);
            }
            parts.put(n, mp);
            rest.put(n, new float[]{mp.xRot, mp.yRot, mp.zRot, mp.y});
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

    private static float ss(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    @Override
    public void setupAnim(ShinBossEntity e, float limb, float amt, float age, float yaw, float pitch) {
        for (String n : parts.keySet()) {
            rot(n, 0, 0, 0);
        }
        float ay = yaw * Mth.DEG_TO_RAD, ap = pitch * Mth.DEG_TO_RAD;
        int a = e.atk();
        float t = e.atkT() + (age % 1f);
        float s = Mth.cos(limb * 0.6f) * 1.0f * amt;
        switch (e.kind) {
            case SOREN -> {
                rot("legR", s, 0, 0);
                rot("legL", -s, 0, 0);
                rot("armR", -s * 0.8f, 0, 0.08f);
                rot("armL", s * 0.8f, 0, -0.08f);
                rot("head", ap, ay * 0.7f, 0);
                rot("scarf", 0, 0, Mth.sin(age * 0.1f) * 0.04f);
                rot("sword", 0.0f, 0, 0);
                switch (a) {
                    case 1 -> {
                        float ph = (t % 10f) / 10f;
                        float sw = ph < 0.35f ? -2.6f * ss(ph / 0.35f) : -2.6f + 3.1f * ss((ph - 0.35f) / 0.4f);
                        rot("armR", sw, 0, 0.1f);
                        rot("foreR", -0.4f, 0, 0);
                        rot("body", 0, (ph < 0.5f ? 0.3f : -0.5f), 0);
                        rot("armL", -0.6f, 0, -0.2f);
                    }
                    case 2 -> {
                        rot("body", 0.5f, 0, 0);
                        rot("head", 0.3f, 0, 0);
                        rot("armR", t > 20 ? -2.2f + 3f * ss((t - 20) / 8f) : -1.2f, 0, 0);
                        rot("legR", -0.5f, 0, 0);
                        rot("legL", 0.4f, 0, 0);
                    }
                    case 3 -> {
                        rot("armR", t < 16 ? -3.0f * ss(t / 14f) : -3.0f + 3.4f * ss((t - 16) / 6f), 0, 0.1f);
                        rot("foreR", -0.3f, 0, 0);
                        rot("body", 0, t < 16 ? 0.4f : -0.6f, 0);
                    }
                    case 4 -> {
                        rot("armL", -1.5f, 0, 0.2f);
                        rot("armR", -0.3f, 0, 0);
                    }
                    case 5 -> {
                        rot("armL", -1.5f, 0, 0.1f);
                        rot("armR", -1.2f, 0, -0.2f);
                    }
                    case 6 -> {
                        rot("armL", -1.0f, 0, -0.9f);
                        rot("armR", -1.0f, 0, 0.9f);
                        rot("head", -0.3f, 0, 0);
                    }
                    case 9 -> {
                        rot("armL", -1.57f, 0, 0);
                        rot("armR", -0.2f, 0, 0.2f);
                        rot("head", -0.05f, 0, 0);
                        rot("legR", -0.2f, 0, 0);
                        rot("legL", 0.2f, 0, 0);
                    }
                    default -> {
                    }
                }
            }
            case UMBRA -> {
                rot("head", ap * 0.5f, ay * 0.5f, 0);
                rot("body", 0.05f * Mth.sin(age * 0.1f), 0, 0);
                for (int i = 0; i < 7; i++) {
                    rot("t" + i, Mth.sin(age * 0.12f + i) * 0.25f, 0, Mth.cos(age * 0.1f + i * 1.7f) * 0.25f);
                    rot("u" + i, Mth.sin(age * 0.16f + i * 0.8f) * 0.4f, 0, Mth.cos(age * 0.14f + i) * 0.3f);
                }
                float sway = Mth.sin(age * 0.08f) * 0.05f;
                rot("armR", sway, 0, 0.18f);
                rot("armL", -sway, 0, -0.18f);
                rot("foreR", -0.3f, 0, 0);
                rot("foreL", -0.3f, 0, 0);
                switch (a) {
                    case 4 -> {
                        float up = t < 26 ? -2.8f * ss(t / 20f) : -2.8f + 3.2f * ss((t - 26) / 4f);
                        rot("armR", up, 0, 0.1f);
                        rot("armL", up, 0, -0.1f);
                        rot("head", t < 26 ? -0.3f : 0.3f, 0, 0);
                    }
                    case 5, 9 -> {
                        rot("armR", -1.2f, 0, 0.3f);
                        rot("armL", -1.2f, 0, -0.3f);
                        rot("head", a == 9 ? -0.25f : 0f, 0, 0);
                    }
                    case 1, 2, 3 -> {
                        rot("armR", -0.7f, 0, 0.4f);
                        rot("armL", -0.7f, 0, -0.4f);
                    }
                    case 6 -> {
                        rot("armR", -1.2f, 0, 1.0f);
                        rot("armL", -1.2f, 0, -1.0f);
                    }
                    default -> {
                    }
                }
            }
            case MAGMOR -> {
                rot("legR", s * 0.9f, 0, 0);
                rot("legL", -s * 0.9f, 0, 0);
                rot("armR", -s * 0.6f, 0, 0.12f);
                rot("armL", s * 0.6f, 0, -0.12f);
                rot("body", 0, ay * 0.2f, 0);
                rot("head", ap, ay * 0.7f, 0);
                switch (a) {
                    case 1 -> {
                        rot("armR", t < 12 ? -2.4f * ss(t / 10f) : -2.4f + 1.6f * ss((t - 12) / 4f), 0, 0.2f);
                        rot("foreR", -0.5f, 0, 0);
                    }
                    case 2 -> {
                        rot("armR", 0.6f, 0, 0.5f);
                        rot("armL", 0.6f, 0, -0.5f);
                        rot("body", 0.35f, 0, 0);
                        rot("head", 0.3f, 0, 0);
                    }
                    case 3 -> {
                        rot("armR", -2.6f, 0, 0.7f);
                        rot("armL", -2.6f, 0, -0.7f);
                        rot("head", -0.4f, 0, 0);
                    }
                    case 4 -> {
                        float up = t < 16 ? -2.8f * ss(t / 14f) : -2.8f + 3.4f * ss((t - 16) / 3f);
                        rot("armR", up, 0, 0.15f);
                        rot("armL", up, 0, -0.15f);
                        rot("body", t < 16 ? -0.25f : 0.35f, 0, 0);
                    }
                    case 9 -> {
                        rot("armR", -3.0f, 0, 0.3f);
                        rot("armL", -3.0f, 0, -0.3f);
                        rot("head", -0.6f, 0, 0);
                        rot("legR", 0.1f, 0, 0.12f);
                        rot("legL", 0.1f, 0, -0.12f);
                    }
                    default -> {
                    }
                }
            }
            case SUMMONER -> {
                rot("legR", s, 0, 0);
                rot("legL", -s, 0, 0);
                rot("head", ap, ay * 0.7f, 0);
                rot("cape", 0.1f + Math.abs(s) * 0.2f + Mth.sin(age * 0.08f) * 0.03f, 0, 0);
                switch (e.pose()) {
                    case 1 -> {   // sellos de invocación
                        int v = (int) (e.atkT() / 7) % 4;
                        float w = Mth.sin(age * 0.9f) * 0.05f;
                        float[][] hs = {{-1.35f, 0.55f}, {-1.15f, 0.9f}, {-1.55f, 0.25f}, {-1.25f, 0.75f}};
                        rot("armR", hs[v][0] + w, 0, -hs[v][1]);
                        rot("armL", hs[(v + 1) % 4][0] - w, 0, hs[(v + 1) % 4][1]);
                        rot("foreR", -1.2f, 0, 0);
                        rot("foreL", -1.2f, 0, 0);
                        rot("head", -0.1f + w, 0, 0);
                    }
                    case 3 -> {   // tembloroso
                        float tr = Mth.sin(age * 2.2f) * 0.05f;
                        rot("armR", 0.25f + tr, 0, -0.2f);
                        rot("armL", 0.25f - tr, 0, 0.2f);
                        rot("head", 0.2f, tr, 0);
                        rot("body", 0.08f, 0, tr);
                    }
                    case 2 -> {   // despedido
                        rot("armR", -2.6f, 0, -0.5f);
                        rot("armL", -2.6f, 0, 0.5f);
                        rot("legR", 0.8f, 0, 0.2f);
                        rot("legL", -0.5f, 0, -0.2f);
                        rot("head", -0.5f, 0, 0);
                    }
                    default -> {
                    }
                }
            }
            case NOXAEL -> noxael(e, limb, amt, age, ay, ap, s, a, t);
            case AURELIO -> {
                rot("legR", s * 0.9f, 0, 0);
                rot("legL", -s * 0.9f, 0, 0);
                rot("armR", -s * 0.7f, 0, 0.08f);
                rot("armL", s * 0.7f, 0, -0.08f);
                rot("head", ap, ay * 0.7f, 0);
                rot("cape", 0.12f + Math.abs(s) * 0.3f, 0, 0);
                switch (e.pose()) {
                    case 1 -> {
                        rot("body", 0.35f, 0, 0);
                        rot("head", 0.55f, 0, 0);
                        rot("legR", -1.2f, 0, 0.1f);
                        rot("legL", -1.2f, 0, -0.1f);
                        rot("armR", 0.5f, 0, 0.25f);
                        rot("armL", 0.5f, 0, -0.25f);
                        rot("cape", 0.2f, 0, 0);
                    }
                    case 2 -> {
                        rot("armR", 0, 0, 1.35f);
                        rot("armL", 0, 0, -1.35f);
                        rot("head", -0.45f, 0, 0);
                        rot("body", -0.08f, 0, 0);
                        rot("legR", 0.12f, 0, 0.05f);
                        rot("legL", 0.12f, 0, -0.05f);
                        rot("cape", 0.7f + 0.1f * Mth.sin(age * 0.2f), 0, 0);
                    }
                    case 3 -> {
                        rot("armR", -1.57f, 0, 0);
                        rot("foreR", 0.0f, 0, 0);
                        rot("armL", 0.1f, 0, -0.3f);
                        rot("head", -0.25f, 0, 0);
                        rot("legR", 0.1f, 0, 0.05f);
                        rot("legL", 0.1f, 0, -0.05f);
                        rot("cape", 0.5f, 0, 0);
                    }
                    case 4 -> {
                        rot("armR", -2.9f, 0, 0.35f);
                        rot("armL", -2.9f, 0, -0.35f);
                        rot("head", -0.55f, 0, 0);
                        rot("legR", 0.1f, 0, 0.05f);
                        rot("legL", 0.1f, 0, -0.05f);
                        rot("cape", 0.6f, 0, 0);
                    }
                    default -> {
                        switch (a) {
                            case 1 -> {
                                rot("armR", -1.5f, 0, 0.15f);
                                rot("armL", -1.2f, 0, -0.3f);
                            }
                            case 2 -> {
                                float th = t < 14 ? -2.0f * ss(t / 12f) : -2.0f + 0.5f * ss((t - 14) / 3f);
                                rot("armR", th, 0, 0.1f);
                            }
                            case 3 -> {
                                rot("armR", -1.0f + Mth.sin(t * 0.8f), 0, 0.1f);
                                rot("armL", -1.0f - Mth.sin(t * 0.8f), 0, -0.1f);
                            }
                            default -> {
                            }
                        }
                    }
                }
            }
        }
    }


    private static final String[] WRAPS = {"wr_torso", "wr_chest2", "wr_head", "wr_neck", "wr_armR", "wr_foreR", "wr_armL", "wr_foreL", "wr_legR", "wr_shinR", "wr_legL", "wr_shinL"};
    private static final int[] WRAP_AT = {70, 38, 88, 55, 62, 48, 66, 52, 58, 44, 72, 35};

    private static float sw(float t, float hit) {
        if (t < hit - 12) {
            return 0f;
        }
        if (t < hit - 2) {
            return -2.7f * ss((t - (hit - 12)) / 10f);
        }
        if (t < hit + 3) {
            return -2.7f + 3.3f * ss((t - (hit - 2)) / 5f);
        }
        if (t < hit + 12) {
            return 0.6f * (1f - ss((t - (hit + 3)) / 9f));
        }
        return 0f;
    }

    /** Noxael: caminar, ataques, alas, rueda lunar, vendas y muerte. */
    private void noxael(ShinBossEntity e, float limb, float amt, float age, float ay, float ap, float s, int a, float t) {
        int band = e.band();
        int pose = e.pose();
        for (int i = 0; i < WRAPS.length; i++) {
            ModelPart wp = parts.get(WRAPS[i]);
            if (wp != null) {
                wp.visible = band < WRAP_AT[i];
            }
        }
        // las vendas tiemblan al tensarse
        if (band > 0 && band < 100) {
            float k = band / 100f;
            for (int i = 0; i < WRAPS.length; i++) {
                rot(WRAPS[i], Mth.sin(age * 1.7f + i) * 0.03f * k, Mth.sin(age * 1.3f + i * 2) * 0.03f * k, Mth.sin(age * 1.9f + i * 3) * 0.03f * k);
            }
        }
        float open = ss((band - 55f) / 45f);
        ModelPart wheel = parts.get("wheel");
        if (wheel != null) {
            wheel.visible = band >= 85;
        }
        ModelPart sw = parts.get("sword");
        if (sw != null) {
            sw.visible = band >= 60;
        }
        // rueda: gira entera al adaptarse y deriva despacio
        int wc = e.wheelCount();
        float prog = Mth.clamp((age - e.wheelStart()) / 34f, 0f, 1f);
        float eased = 1f - (1f - prog) * (1f - prog) * (1f - prog);
        float wa = age * 0.012f + (wc > 0 ? (wc - 1) * 0.7854f + eased * (6.2832f + 0.7854f) : 0f);
        rot("wheel", 0, 0, wa);
        // piernas
        float sl = Mth.cos(limb * 0.5f) * 0.8f * amt;
        rot("legR", sl, 0, 0.03f);
        rot("legL", -sl, 0, -0.03f);
        rot("shinR", Math.max(0, -sl) * 0.9f, 0, 0);
        rot("shinL", Math.max(0, sl) * 0.9f, 0, 0);
        rot("skF", -Math.max(sl, -sl) * 0.25f, 0, 0);
        rot("skB", Math.max(sl, -sl) * 0.25f, 0, 0);
        rot("body", 0.04f * Mth.sin(age * 0.07f), ay * 0.15f, 0);
        rot("head", ap * 0.8f + 0.04f * Mth.sin(age * 0.07f + 1), ay * 0.7f, 0);
        rot("armR", -sl * 0.6f, 0, 0.14f);
        rot("armL", sl * 0.6f, 0, -0.14f);
        rot("foreR", -0.25f, 0, 0);
        rot("foreL", -0.25f, 0, 0);
        rot("antR", 0.1f * Mth.sin(age * 0.09f), 0, 0.06f * Mth.sin(age * 0.11f));
        rot("antL", 0.1f * Mth.sin(age * 0.09f + 1), 0, -0.06f * Mth.sin(age * 0.11f + 1));
        rot("ant2R", 0.12f * Mth.sin(age * 0.13f), 0, 0.1f * Mth.sin(age * 0.1f));
        rot("ant2L", 0.12f * Mth.sin(age * 0.13f + 1), 0, -0.1f * Mth.sin(age * 0.1f + 1));
        float flap = Mth.sin(age * (a == 4 ? 0.7f : 0.14f)) * (a == 4 ? 0.5f : 0.22f) * open;
        float fold = 1.45f * (1f - open);
        float raise = 0.5f * open;
        float spread = 0.25f * open;
        rot("wingFR", 0, -spread * 0.4f - fold * 0.2f, raise + flap + fold);
        rot("wingFL", 0, spread * 0.4f + fold * 0.2f, -(raise + flap + fold));
        rot("wingHR", 0, -spread * 0.2f - fold * 0.2f, raise * 0.5f + flap * 0.8f + fold);
        rot("wingHL", 0, spread * 0.2f + fold * 0.2f, -(raise * 0.5f + flap * 0.8f + fold));
        switch (pose) {
            case 1 -> {
                rot("head", 0.25f, 0, 0);
                rot("armR", 0.1f, 0, 0.12f);
                rot("armL", 0.1f, 0, -0.12f);
            }
            case 2 -> {
                float k = Mth.clamp(e.atkT() / 20f, 0, 1);
                rot("head", -0.6f, 0, 0);
                rot("body", -0.12f, 0, 0);
                rot("armR", -0.4f, 0, 1.0f);
                rot("armL", -0.4f, 0, -1.0f);
                rot("foreR", -0.5f, 0, 0);
                rot("foreL", -0.5f, 0, 0);
            }
            case 5 -> {   // revés contra el invocador
                float k = e.atkT();
                float sweep = k < 8 ? -ss(k / 8f) * 1.2f : -1.2f + 2.6f * ss((k - 8) / 3f);
                rot("body", 0, sweep * 0.6f, 0);
                rot("armR", 0, sweep, 1.3f);
                rot("armL", -0.4f, 0, -0.4f);
                rot("head", 0.1f, sweep * 0.3f, 0);
            }
            case 4 -> {   // muerte: cae de rodillas y las alas se pliegan
                float k = Mth.clamp(e.atkT() / 40f, 0, 1);
                rot("legR", -1.35f * k, 0, 0.1f);
                rot("legL", -1.35f * k, 0, -0.1f);
                rot("shinR", 1.5f * k, 0, 0);
                rot("shinL", 1.5f * k, 0, 0);
                rot("body", 0.35f * k, 0, 0);
                rot("head", 0.7f * k, 0, 0);
                rot("armR", 0.4f * k, 0, 0.2f);
                rot("armL", 0.4f * k, 0, -0.2f);
                float f2 = 1.4f * k;
                rot("wingFR", 0, 0, raise + f2);
                rot("wingFL", 0, 0, -(raise + f2));
                rot("wingHR", 0, 0, raise * 0.5f + f2);
                rot("wingHL", 0, 0, -(raise * 0.5f + f2));
            }
            default -> {
                switch (a) {
                    case 1 -> {
                        rot("armR", sw(t, t < 19 ? 14 : t < 30 ? 24 : 36), 0, 0.1f);
                        rot("foreR", -0.5f, 0, 0);
                        rot("body", 0, t < 19 ? 0.3f : t < 30 ? -0.4f : 0.5f, 0);
                        rot("armL", -0.7f, 0, -0.3f);
                    }
                    case 2 -> {
                        float up = t < 22 ? -2.8f * ss(t / 20f) : -2.8f + 3.4f * ss((t - 22) / 4f);
                        rot("armL", up, 0, -0.1f);
                        rot("armR", -0.6f, 0, 0.3f);
                        rot("body", t < 22 ? -0.2f : 0.4f, 0, 0);
                        rot("head", t < 22 ? -0.3f : 0.3f, 0, 0);
                    }
                    case 3 -> {
                        float lean = t < 16 ? -0.2f * ss(t / 14f) : 0.6f;
                        rot("body", lean, 0, 0);
                        rot("head", -lean * 0.5f, 0, 0);
                        rot("armR", t < 16 ? -0.2f : 0.9f, 0, 0.5f);
                        rot("armL", t < 16 ? -0.2f : 0.9f, 0, -0.5f);
                        rot("wingFR", 0, 0, raise + (t < 16 ? 0.4f : -0.5f));
                        rot("wingFL", 0, 0, -(raise + (t < 16 ? 0.4f : -0.5f)));
                    }
                    case 4 -> {
                        rot("armR", -0.2f, 0, 1.2f);
                        rot("armL", -0.2f, 0, -1.2f);
                        rot("head", -0.35f, 0, 0);
                    }
                    case 5 -> {
                        rot("armR", -1.3f, 0, 0.2f);
                        rot("armL", -1.3f, 0, -0.2f);
                        rot("head", -0.1f, 0, 0);
                    }
                    case 6 -> {
                        float up = -2.6f * ss(t / 18f);
                        rot("armR", up, 0, 0.5f);
                        rot("armL", up, 0, -0.5f);
                        rot("head", -0.5f * ss(t / 20f), 0, 0);
                    }
                    case 7 -> {
                        rot("armR", -2.2f, 0, 0.7f);
                        rot("armL", -2.2f, 0, -0.7f);
                        rot("head", -0.5f, 0, 0);
                        rot("body", -0.1f, 0, 0);
                    }
                    case 9 -> {
                        float up = t < 28 ? -2.9f * ss(t / 26f) : t < 72 ? -2.9f + 0.04f * Mth.sin(t * 1.6f) : -2.9f + 3.5f * ss((t - 72f) / 5f);
                        if (t > 80) {
                            up = 0.6f * (1f - ss((t - 80f) / 8f));
                        }
                        rot("armR", up, 0, 0.1f);
                        rot("foreR", t < 72 ? -0.3f : -0.1f, 0, 0);
                        rot("armL", t < 72 ? -1.0f : -0.3f, 0, -0.5f);
                        rot("body", t < 72 ? -0.15f : 0.3f, 0, 0);
                        rot("head", t < 72 ? -0.2f : 0.2f, 0, 0);
                    }
                    default -> {
                    }
                }
            }
        }
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        root.render(ps, vc, light, overlay, r, g, b, a);
    }
}
