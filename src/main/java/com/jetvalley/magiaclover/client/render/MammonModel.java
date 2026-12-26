package com.jetvalley.magiaclover.client.render;

import com.google.gson.JsonObject;
import com.jetvalley.magiaclover.entity.CasinoBossEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/** Modelo de Mammón (mismo formato JSON que los jefes de Shinjuku) con animación de trono, ataques y alas de naipes. */
public class MammonModel extends EntityModel<CasinoBossEntity> {
    private static final String NAME = "mammon";
    private final ModelPart root;
    private final Map<String, ModelPart> parts = new HashMap<>();
    private final Map<String, float[]> rest = new HashMap<>();

    public MammonModel(ModelPart root) {
        this.root = root;
        Map<String, String> parents = new HashMap<>();
        for (var el : ShinModel.load(NAME).getAsJsonArray("parts")) {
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

    private void add(String n, float x, float y, float z) {
        ModelPart p = parts.get(n);
        if (p != null) {
            p.xRot += x;
            p.yRot += y;
            p.zRot += z;
        }
    }

    private static float ss(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    private static float ramp(float t, float a, float b) {
        return ss((t - a) / (b - a));
    }

    @Override
    public void setupAnim(CasinoBossEntity e, float limb, float amt, float age, float yaw, float pitch) {
        for (String n : parts.keySet()) {
            rot(n, 0, 0, 0);
        }
        float t = age;
        int pose = e.pose();
        int atk = e.atk();
        float at = e.atkT() + (age % 1f);
        float seat = e.seat() / 100f;
        float ay = Mth.clamp(yaw, -60, 60) * Mth.DEG_TO_RAD, ap = Mth.clamp(pitch, -30, 30) * Mth.DEG_TO_RAD;

        // ---- reposo: respiración, ruleta del halo, alas y colas
        float breathe = Mth.sin(t * 0.07f);
        float spin = t * (e.phase3() ? 0.09f : e.phase2() ? 0.06f : 0.035f);
        float flap = Mth.sin(t * 0.11f);
        float flapAmp = 0.07f + (e.flag(CasinoBossEntity.F_RAGE) ? 0.04f : 0f) + (e.phase3() ? 0.05f : 0f);
        float armR = breathe * 0.04f, armL = -breathe * 0.04f;
        float armRz = 0.07f, armLz = -0.07f, armRy = 0, armLy = 0;
        float foreR = -0.1f, foreL = -0.1f;
        float body = breathe * 0.015f, head = ap, headY = ay, headZ = 0;
        float legs = Mth.cos(limb * 0.35f) * amt * 0.55f;
        float legSpread = 0;

        switch (atk) {
            case CasinoBossEntity.A_CARDS -> {
                float k = ramp(at, 0, 16) * (1 - ramp(at, 84, 100));
                armR = -2.5f * k + Mth.sin(at * 0.5f) * 0.12f * k;
                armL = -2.5f * k - Mth.sin(at * 0.5f) * 0.12f * k;
                armRz = 0.35f * k;
                armLz = -0.35f * k;
                head = -0.35f * k;
                flapAmp += 0.1f * k;
            }
            case CasinoBossEntity.A_SLAM -> {
                float up = ramp(at, 2, 24) * (1 - ramp(at, 28, 33));
                float down = ramp(at, 28, 34) * (1 - ramp(at, 40, 62));
                armR = -3.0f * up + 0.1f * down;
                armRz = 0.2f * up;
                armL = -0.4f * up - 0.3f * down;
                body = 0.32f * ramp(at, 26, 34) * (1 - ramp(at, 38, 60)) - 0.18f * up;
                head = ap + 0.2f * down;
                foreR = -0.2f * up - 1.0f * down;
            }
            case CasinoBossEntity.A_SWEEP -> {
                float wind = ramp(at, 2, 30) * (1 - ramp(at, 36, 38));
                float swing = ramp(at, 34, 42) * (1 - ramp(at, 46, 64));
                armR = -1.45f * Math.max(wind, swing);
                armRy = 1.5f * wind - 2.8f * swing;
                armRz = 0.05f;
                armL = -0.25f;
                body = -0.1f * wind;
                headY = ay;
            }
            case CasinoBossEntity.A_CHIPS -> {
                float k = ramp(at, 0, 10) * (1 - ramp(at, 76, 86));
                float rec = 0;
                for (int s = 12; s <= 54; s += 14) {
                    float d = at - s;
                    if (d >= 0 && d < 10) {
                        rec = Math.max(rec, 1 - d / 10f);
                    }
                }
                armL = -1.55f * k - rec * 0.35f;
                armR = -0.5f * k;
                armRz = 0.6f * k;
                foreL = -0.35f * rec;
                body = -0.08f * rec;
                head = ap - 0.1f * rec;
            }
            case CasinoBossEntity.A_ROUL -> {
                float k = ramp(at, 0, 14) * (1 - ramp(at, 68, 76));
                float sl = ramp(at, 68, 74) * (1 - ramp(at, 84, 104));
                armR = -2.3f * k + 2.0f * sl;
                armL = -2.3f * k + 2.0f * sl;
                armRz = 0.55f * k;
                armLz = -0.55f * k;
                body = -0.12f * k + 0.35f * sl;
                head = -0.25f * k;
                flapAmp += 0.1f * k;
            }
            case CasinoBossEntity.A_DICE -> {
                float k = ramp(at, 0, 8) * (1 - ramp(at, 66, 76));
                float th = Mth.sin(at * 0.45f);
                armR = -2.0f * k + th * 0.7f * k;
                armL = -2.0f * k - th * 0.7f * k;
                armRz = 0.25f * k;
                armLz = -0.25f * k;
                body = th * 0.06f * k;
            }
            case CasinoBossEntity.A_TILES -> {
                float k = ramp(at, 0, 14) * (1 - ramp(at, 128, 134));
                float sl = Math.max(ramp(at, 40, 46) * (1 - ramp(at, 50, 66)), ramp(at, 106, 112) * (1 - ramp(at, 116, 130)));
                armRz = 1.35f * k;
                armLz = -1.35f * k;
                armR = -0.15f * k + 0.5f * sl;
                armL = -0.15f * k + 0.5f * sl;
                body = 0.22f * sl;
                head = -0.15f * k;
            }
            case CasinoBossEntity.A_JACK -> {
                float k = ramp(at, 0, 12) * (1 - ramp(at, 92, 100));
                float lever = Mth.sin(at * 0.35f);
                armR = -3.1f * k + lever * 0.35f * k;
                armRz = 0.15f * k;
                armL = -0.6f * k;
                armLz = -0.5f * k;
                head = -0.3f * k;
            }
            default -> {
            }
        }

        // ---- poses de escena
        switch (pose) {
            case CasinoBossEntity.P_SEAT, CasinoBossEntity.P_RISE, CasinoBossEntity.P_LAUGH, CasinoBossEntity.P_FURY -> {
                float s = seat;
                // sentado en el trono: piernas hacia delante, brazos en los reposabrazos
                legs = Mth.lerp(s, legs, -1.38f);
                legSpread = s * 0.12f;
                armR = Mth.lerp(s, armR, -0.45f + Mth.sin(t * 0.09f) * 0.03f);
                armL = Mth.lerp(s, armL, -0.45f);
                armRz = Mth.lerp(s, armRz, 0.28f);
                armLz = Mth.lerp(s, armLz, -0.28f);
                foreR = Mth.lerp(s, foreR, -0.9f);
                foreL = Mth.lerp(s, foreL, -0.9f);
                body = Mth.lerp(s, body, 0.07f);
                if (pose == CasinoBossEntity.P_LAUGH) {
                    float sh = Mth.sin(t * 1.7f);
                    head = -0.55f + sh * 0.07f;
                    body = -0.12f + sh * 0.04f;
                    armR = Mth.lerp(s, armR, -0.9f + sh * 0.05f);
                    armL = Mth.lerp(s, armL, -0.9f - sh * 0.05f);
                    flapAmp += 0.12f;
                } else if (pose == CasinoBossEntity.P_FURY) {
                    float sh = Mth.sin(t * 2.3f);
                    head = 0.28f + sh * 0.04f;
                    headZ = sh * 0.05f;
                    armRz = Mth.lerp(0.85f, armRz, 0.95f);
                    armLz = Mth.lerp(0.85f, armLz, -0.95f);
                    armR = -0.3f;
                    armL = -0.3f;
                    flapAmp += 0.2f;
                    body = 0.14f;
                }
            }
            case CasinoBossEntity.P_BET -> {
                armR = -1.1f + breathe * 0.04f;
                armL = -1.1f + breathe * 0.04f;
                armRz = 0.55f;
                armLz = -0.55f;
                foreR = -0.4f;
                foreL = -0.4f;
                head = -0.12f;
                flapAmp += 0.08f;
            }
            case CasinoBossEntity.P_STUN -> {
                float w = Mth.sin(t * 0.3f);
                body = 0.5f + w * 0.02f;
                head = 0.55f;
                headZ = w * 0.12f;
                armR = 0.35f;
                armL = 0.35f;
                armRz = 0.15f;
                armLz = -0.15f;
                legs = 0f;
                flapAmp = 0.02f;
            }
            case CasinoBossEntity.P_DEAD -> {
                float d = Math.min(1f, at / 60f);
                body = 0.6f * d;
                head = 0.7f * d;
                armR = 0.5f * d;
                armL = 0.5f * d;
                armRz = 0.2f;
                armLz = -0.2f;
                legs = 0;
                flapAmp = 0.02f;
                spin *= 1 - 0.9f * d;
            }
            default -> {
            }
        }

        rot("body", body, 0, 0);
        rot("head", head, headY, headZ);
        rot("armR", armR, armRy, armRz);
        rot("armL", armL, armLy, armLz);
        rot("foreR", foreR, 0, 0);
        rot("foreL", foreL, 0, 0);
        rot("legR", legs, 0, legSpread);
        rot("legL", -legs * (pose == CasinoBossEntity.P_SEAT || pose == CasinoBossEntity.P_RISE ? -1 : 1), 0, -legSpread);
        rot("halo", 0, 0, spin);
        rot("tailR", 0.08f + Mth.sin(t * 0.09f) * 0.07f + Math.abs(legs) * 0.4f, 0, 0.04f);
        rot("tailL", 0.08f + Mth.sin(t * 0.09f + 0.8f) * 0.07f + Math.abs(legs) * 0.4f, 0, -0.04f);
        for (int i = 0; i < 7; i++) {
            float ph = flap * flapAmp * (1f + i * 0.12f);
            add("wingR" + i, 0, 0, ph);
            add("wingL" + i, 0, 0, -ph);
        }
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        root.render(ps, vc, light, overlay, r, g, b, a);
    }
}
