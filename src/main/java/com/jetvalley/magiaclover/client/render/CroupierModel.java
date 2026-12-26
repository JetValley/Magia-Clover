package com.jetvalley.magiaclover.client.render;

import com.google.gson.JsonObject;
import com.jetvalley.magiaclover.entity.CroupierEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/** Modelo de los crupieres (misma fuente JSON que los jefes de Shinjuku) con animaciones de reparto, festejo y lamento. */
public class CroupierModel extends EntityModel<CroupierEntity> {
    private final ModelPart root;
    private final Map<String, ModelPart> parts = new HashMap<>();
    private final Map<String, float[]> rest = new HashMap<>();

    public CroupierModel(ModelPart root, String name) {
        this.root = root;
        Map<String, String> parents = new HashMap<>();
        for (var el : ShinModel.load(name).getAsJsonArray("parts")) {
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

    private void dy(String n, float v) {
        ModelPart p = parts.get(n);
        if (p != null) {
            p.y = rest.get(n)[3] + v;
        }
    }

    @Override
    public void setupAnim(CroupierEntity e, float limb, float amt, float age, float yaw, float pitch) {
        for (String n : parts.keySet()) {
            rot(n, 0, 0, 0);
            dy(n, 0);
        }
        float t = age;
        float ay = Mth.clamp(yaw, -50, 50) * Mth.DEG_TO_RAD, ap = Mth.clamp(pitch, -25, 25) * Mth.DEG_TO_RAD;
        float at = e.animT + (age % 1f);
        int a = e.anim();
        if (e.kind() == CroupierEntity.Kind.MAQUINA) {
            rot("body", 0, 0, Mth.sin(t * 0.05f) * 0.02f);
            if (a == CroupierEntity.A_DEAL) {
                float k = (at % 24f) / 24f;
                rot("lever", k < 0.5f ? 1.3f * (k * 2) : 1.3f * (2 - k * 2), 0, 0);
                rot("body", 0, 0, Mth.sin(at * 1.6f) * 0.05f);
                dy("body", -Math.abs(Mth.sin(at * 0.8f)) * 0.6f);
            } else if (a == CroupierEntity.A_WIN) {
                rot("body", 0, 0, Mth.sin(at * 1.4f) * 0.12f);
                dy("body", -Math.abs(Mth.sin(at * 0.7f)) * 2.5f);
                rot("armL", -2.4f + Mth.sin(at * 0.9f) * 0.4f, 0, 0);
            } else if (a == CroupierEntity.A_LOSE) {
                rot("body", 0.12f, 0, 0);
                rot("armL", 0.2f, 0, 0.1f);
            }
            return;
        }
        rot("head", ap, ay, 0);
        float sway = Mth.sin(t * 0.07f) * 0.05f;
        rot("armR", sway, 0, 0.06f);
        rot("armL", -sway, 0, -0.06f);
        rot("body", 0.02f * Mth.sin(t * 0.07f), 0, 0);
        switch (a) {
            case CroupierEntity.A_DEAL -> {
                float w = Mth.sin(at * 0.45f);
                rot("armR", -1.15f + w * 0.28f, 0, 0.18f);
                rot("armL", -1.05f - w * 0.28f, 0, -0.18f);
                rot("foreR", -0.55f + w * 0.2f, 0, 0);
                rot("foreL", -0.55f - w * 0.2f, 0, 0);
                rot("head", ap + 0.12f, ay, 0);
            }
            case CroupierEntity.A_WIN -> {
                float w = Mth.sin(at * 0.9f);
                rot("armR", -2.7f + w * 0.3f, 0, 0.3f);
                rot("armL", -2.7f - w * 0.3f, 0, -0.3f);
                rot("head", -0.35f + Mth.sin(at * 1.7f) * 0.16f, ay, 0);
                rot("body", -0.12f, 0, 0);
            }
            case CroupierEntity.A_LOSE -> {
                rot("armR", 0.25f, 0, 0.5f);
                rot("armL", 0.25f, 0, -0.5f);
                rot("head", 0.45f, ay * 0.5f, 0);
                rot("body", 0.16f, 0, 0);
            }
            default -> {
            }
        }
        float s = Mth.cos(limb * 0.6f) * amt;
        rot("legR", s, 0, 0);
        rot("legL", -s, 0, 0);
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        root.render(ps, vc, light, overlay, r, g, b, a);
    }
}
