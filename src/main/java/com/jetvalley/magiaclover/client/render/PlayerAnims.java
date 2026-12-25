package com.jetvalley.magiaclover.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.event.RenderLivingEvent;

import java.util.HashMap;
import java.util.Map;

/** Animaciones corporales al lanzar hechizos (inclinaciones, giros, saltos y poses de brazos). */
public final class PlayerAnims {
    public static final class Anim {
        final String name;
        final int dur;
        int age;

        Anim(String name, int dur) {
            this.name = name;
            this.dur = dur;
        }

        public float p(float partial) {
            return Mth.clamp((age + partial) / dur, 0, 1);
        }
    }

    private static final Map<Integer, Anim> ACTIVE = new HashMap<>();

    private static int duration(String n) {
        return switch (n) {
            case "canon_flor" -> 14;
            case "latigo_vides" -> 12;
            case "dionea_voraz" -> 18;
            case "poste_flores" -> 20;
            case "cortina_flores" -> 18;
            case "cesta_flores" -> 26;
            case "tunica_princesa" -> 28;
            case "plumas_afiladas" -> 12;
            case "ojo_mark" -> 22;
            case "ojo_dive" -> 26;
            case "bandada_fugaz" -> 12;
            case "peste_negra" -> 16;
            case "remedio_doctor" -> 34;
            case "torbellino_cuervos" -> 22;
            case "doctor_cuervo" -> 26;
            case "noche_mil_alas" -> 44;
            case "girasol" -> 150;
            case "estampida_relampago" -> 12;
            case "rayo_cinetico" -> 14;
            case "gs_flurry" -> 34;
            case "camara_lenta" -> 20;
            case "estela_electrica" -> 16;
            case "gs_grab" -> 12;
            case "gs_wait" -> 40;
            case "gs_slam" -> 10;
            case "fuerza_velocidad" -> 26;
            case "torbellino_godspeed" -> 14;
            case "gs_ult" -> 300;
            case "rey_cut_h", "rey_cut_v", "rey_cut_d", "rey_cut_e" -> 10;
            case "rey_tajo" -> 140;
            case "rey_fuga_aim" -> 14;
            case "rey_fuga_fire" -> 12;
            case "rey_rejilla" -> 16;
            case "rey_web" -> 40;
            case "rey_inversa" -> 120;
            case "rey_heian" -> 70;
            case "rey_ult_s", "rey_ult_c" -> 400;
            case "baraja_dados" -> 12;
            case "baraja_poker" -> 18;
            case "baraja_slot" -> 34;
            case "baraja_ruleta" -> 34;
            case "baraja_truco" -> 10;
            case "baraja_doble" -> 28;
            case "forma_comodin" -> 60;
            case "casa_gana" -> 170;
            case "subir_escoba" -> 12;
            case "bajar_escoba" -> 14;
            default -> 0;
        };
    }

    private static final java.util.Map<Integer, String> HOLD_PA = new java.util.HashMap<>();

    public static void start(int entityId, String name) {
        if (name.startsWith("title:")) {
            var pl = net.minecraft.client.Minecraft.getInstance().player;
            if (pl != null && pl.getId() == entityId) {
                com.jetvalley.magiaclover.client.UltimateTitle.show(name.substring(6));
            }
            return;
        }
        if (name.startsWith("hold_")) {
            String hid = name.startsWith("hold_on:") ? name.substring(8) : null;
            GodspeedFx.hold(entityId, hid);
            var mc2 = net.minecraft.client.Minecraft.getInstance();
            if (mc2.level != null && mc2.level.getEntity(entityId) instanceof AbstractClientPlayer ap2) {
                if (hid == null) {
                    if (HOLD_PA.remove(entityId) != null) {
                        SpellAnimsPA.stop(ap2);
                    }
                } else if (HOLD_PA.put(entityId, hid) == null) {
                    SpellAnimsPA.start(ap2, "hold_" + hid, "rayo_cinetico".equals(hid) ? 80 : 75);
                }
            }
            return;
        }
        int d = duration(name);
        if (d > 0) {
            ACTIVE.put(entityId, new Anim(name, d));
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.level != null && mc.level.getEntity(entityId) instanceof AbstractClientPlayer ap) {
                SpellAnimsPA.start(ap, name, d);
            }
        }
    }

    public static Anim get(Entity e) {
        return ACTIVE.get(e.getId());
    }

    public static void tick() {
        ACTIVE.values().removeIf(a -> ++a.age > a.dur);
    }

    public static void clear() {
        ACTIVE.clear();
    }

    private static float bump(float p, float a, float b) {
        return Mth.sin((float) Math.PI * Mth.clamp((p - a) / (b - a), 0, 1));
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    // [lean, twist, spin, lift, crouch]
    private static float[] pose(Anim a, float p, PlayerModel<?> model) {
        float lean = 0;
        float twist = 0;
        float spin = 0;
        float lift = 0;
        float crouch = 0;
        ArmPose r = null;
        ArmPose l = null;
        switch (a.name) {
            case "canon_flor" -> {
                r = ArmPose.CROSSBOW_HOLD;
                l = ArmPose.CROSSBOW_HOLD;
                lean = -14 * bump(p, 0.25f, 0.8f);
            }
            case "latigo_vides" -> {
                r = ArmPose.THROW_SPEAR;
                twist = Mth.lerp(ease((p - 0.2f) / 0.3f), -35, 45) * (1 - ease((p - 0.7f) / 0.3f));
                lean = 18 * bump(p, 0.3f, 0.8f);
            }
            case "dionea_voraz" -> {
                r = ArmPose.BOW_AND_ARROW;
                l = ArmPose.BOW_AND_ARROW;
                crouch = 0.4f * bump(p, 0.0f, 0.9f);
                lean = 28 * bump(p, 0.0f, 0.9f);
            }
            case "poste_flores" -> {
                r = ArmPose.TOOT_HORN;
                l = ArmPose.TOOT_HORN;
                lift = 0.18f * bump(p, 0.1f, 0.7f);
            }
            case "cortina_flores" -> {
                r = ArmPose.BLOCK;
                l = ArmPose.BLOCK;
                lift = 0.1f * bump(p, 0.1f, 0.8f);
                lean = -6 * bump(p, 0.0f, 0.6f);
            }
            case "cesta_flores" -> {
                r = ArmPose.TOOT_HORN;
                l = ArmPose.TOOT_HORN;
                spin = 180 * ease(p);
                lift = 0.25f * bump(p, 0.1f, 0.9f);
            }
            case "tunica_princesa" -> {
                r = ArmPose.BLOCK;
                l = ArmPose.BLOCK;
                spin = 360 * ease(p);
                lift = 0.25f * bump(p, 0.0f, 1.0f);
            }
            case "plumas_afiladas" -> {
                r = ArmPose.THROW_SPEAR;
                lean = 20 * bump(p, 0.25f, 0.75f);
                twist = -20 * (1 - ease(p * 2));
            }
            case "ojo_mark" -> {
                r = ArmPose.SPYGLASS;
                lean = -5 * bump(p, 0f, 1f);
            }
            case "ojo_dive" -> {
                // sube con los brazos en alto, cae de pie y aterriza en cuclillas
                r = ArmPose.THROW_SPEAR;
                l = ArmPose.THROW_SPEAR;
                lean = -10 * bump(p, 0f, 0.45f) + 12 * bump(p, 0.45f, 0.9f);
                crouch = 0.8f * bump(p, 0.4f, 1.0f);
            }
            case "bandada_fugaz" -> {
                lean = 65 * bump(p, 0f, 0.95f);
                lift = 0.3f * bump(p, 0f, 1f);
            }
            case "peste_negra" -> {
                r = ArmPose.THROW_SPEAR;
                twist = 25 * bump(p, 0.1f, 0.9f);
                lean = 10 * bump(p, 0.2f, 0.8f);
            }
            case "remedio_doctor" -> {
                r = ArmPose.SPYGLASS;
                lean = 10 * bump(p, 0.0f, 1.0f);
            }
            case "torbellino_cuervos" -> {
                r = ArmPose.BLOCK;
                l = ArmPose.BLOCK;
                spin = 720 * ease(p);
                lift = 0.15f * bump(p, 0f, 1f);
            }
            case "doctor_cuervo" -> {
                r = ArmPose.BLOCK;
                l = ArmPose.BLOCK;
                lift = 0.2f * bump(p, 0.1f, 0.9f);
                lean = -10 * bump(p, 0f, 0.7f);
            }
            case "noche_mil_alas" -> {
                r = ArmPose.TOOT_HORN;
                l = ArmPose.TOOT_HORN;
                spin = 360 * ease(p);
                lift = 0.45f * bump(p, 0f, 1f);
            }
            case "estampida_relampago" -> {
                r = ArmPose.THROW_SPEAR;
                lean = 55 * bump(p, 0f, 0.9f);
                lift = 0.05f * bump(p, 0f, 1f);
            }
            case "rayo_cinetico" -> {
                r = ArmPose.SPYGLASS;
                lean = -8 * bump(p, 0f, 0.7f);
                twist = -12 * bump(p, 0.1f, 0.9f);
            }
            case "gs_flurry" -> {
                r = ArmPose.THROW_SPEAR;
                l = ArmPose.THROW_SPEAR;
                lean = 22 * bump(p, 0f, 1f);
                twist = 40 * Mth.sin(p * 60f);
            }
            case "camara_lenta" -> {
                r = ArmPose.BLOCK;
                l = ArmPose.BLOCK;
                lift = 0.06f * bump(p, 0f, 1f);
            }
            case "estela_electrica" -> {
                lean = 40 * bump(p, 0f, 1f);
                crouch = 0.15f * bump(p, 0f, 0.7f);
            }
            case "gs_grab" -> {
                r = ArmPose.THROW_SPEAR;
                lean = 45 * bump(p, 0f, 0.8f);
            }
            case "gs_wait" -> {
                r = ArmPose.TOOT_HORN;
                l = ArmPose.TOOT_HORN;
                lean = -6 * bump(p, 0f, 1f);
            }
            case "gs_slam" -> {
                r = ArmPose.THROW_SPEAR;
                l = ArmPose.THROW_SPEAR;
                lean = 40 * ease(p);
                crouch = 0.4f * bump(p, 0.5f, 1f);
            }
            case "fuerza_velocidad", "torbellino_godspeed" -> {
                r = ArmPose.TOOT_HORN;
                l = ArmPose.TOOT_HORN;
                lift = 0.25f * bump(p, 0f, 1f);
                spin = 360 * ease(p);
            }
            case "gs_ult" -> {
                r = ArmPose.THROW_SPEAR;
                l = ArmPose.THROW_SPEAR;
                lean = 62;
                crouch = 0.1f;
            }
            case "subir_escoba" -> {
                r = ArmPose.THROW_SPEAR;
                l = ArmPose.THROW_SPEAR;
                lean = -22 * bump(p, 0f, 0.6f);
                twist = 25 * (1 - ease(p * 1.6f));
            }
            case "bajar_escoba" -> {
                r = ArmPose.BLOCK;
                l = ArmPose.BLOCK;
                lean = 18 * bump(p, 0f, 0.7f);
                spin = 180 * ease(p);
                crouch = 0.3f * bump(p, 0.6f, 1f);
            }
            case "girasol" -> {
                r = ArmPose.TOOT_HORN;
                l = ArmPose.TOOT_HORN;
                lift = 0.35f * bump(p, 0.0f, 0.5f) * 1.0f + 0.35f * (p > 0.5f ? 1 - ease((p - 0.5f) / 0.5f) : 0);
                lean = p > 0.62f && p < 0.78f ? -18 * bump(p, 0.62f, 0.78f) : 0;
            }
            default -> {
            }
        }
        if (r != null) {
            model.rightArmPose = r;
        }
        if (l != null) {
            model.leftArmPose = l;
        }
        return new float[]{lean, twist, spin, lift, crouch};
    }

    private static boolean pushed;

    public static void pre(RenderLivingEvent.Pre<?, ?> event) {
        pushed = false;
        if (!(event.getEntity() instanceof AbstractClientPlayer pl)) {
            return;
        }
        if (pl.getVehicle() instanceof com.jetvalley.magiaclover.entity.BroomEntity broom) {
            BroomRider.pre(event, pl, broom);
            return;
        }
        Anim a = ACTIVE.get(pl.getId());
        if (a == null || !(event.getRenderer().getModel() instanceof PlayerModel<?> model)) {
            return;
        }
        float partial = event.getPartialTick();
        float[] pz = pose(a, a.p(partial), model);
        float yaw = Mth.rotLerp(partial, pl.yBodyRotO, pl.yBodyRot);
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        pushed = true;
        ps.translate(0, pz[3] - pz[4], 0);
        ps.translate(0, 0.9f, 0);
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        ps.mulPose(Axis.XP.rotationDegrees(pz[0]));
        ps.mulPose(Axis.YP.rotationDegrees(yaw + pz[1] + pz[2]));
        ps.translate(0, -0.9f, 0);
    }

    public static void post(RenderLivingEvent.Post<?, ?> event) {
        BroomRider.post(event);
        if (event.getEntity() instanceof AbstractClientPlayer pl && ACTIVE.containsKey(pl.getId())
                && event.getRenderer().getModel() instanceof PlayerModel<?> && pushed) {
            event.getPoseStack().popPose();
            pushed = false;
        }
    }

    private PlayerAnims() {
    }
}
