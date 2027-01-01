package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.data.AnimationFormat;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Animaciones articuladas de hechizos y acciones con Player Animator: brazos, piernas y cabeza por separado.
 * Cada pista es una lista de [fracción de la duración, pitch, yaw, roll] en grados (pitch negativo = hacia adelante/arriba).
 */
public final class SpellAnimsPA {
    private static final ResourceLocation LAYER = new ResourceLocation(MagiaClover.MODID, "spell");
    private static final Map<String, KeyframeAnimation> CACHE = new HashMap<>();

    public static void register() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 44, player -> new ModifierLayer<>());
    }

    private static final class Track {
        final String part;
        final float[] k;

        Track(String part, float... k) {
            this.part = part;
            this.k = k;
        }
    }

    private static Track t(String part, float... k) {
        return new Track(part, k);
    }

    private static Track[] def(String name) {
        switch (name) {
            case "canon_flor":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.2f, -80, -8, 0, 0.45f, -88, -4, 0, 0.55f, -70, -4, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.2f, -78, 14, 0, 0.45f, -86, 10, 0, 0.55f, -68, 10, 0, 1, 0, 0, 0),
                        t("rightLeg", 0, 0, 0, 0, 0.3f, -18, 0, 0, 0.7f, -18, 0, 0, 1, 0, 0, 0),
                        t("leftLeg", 0, 0, 0, 0, 0.3f, 16, 0, 0, 0.7f, 16, 0, 0, 1, 0, 0, 0)};
            case "latigo_vides":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.25f, 55, 18, 6, 0.5f, -105, -12, 0, 0.75f, -90, -6, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.3f, 25, 0, -20, 0.6f, -30, 0, -35, 1, 0, 0, 0),
                        t("rightLeg", 0, 0, 0, 0, 0.5f, -25, 0, 0, 1, 0, 0, 0),
                        t("leftLeg", 0, 0, 0, 0, 0.5f, 22, 0, 0, 1, 0, 0, 0)};
            case "dionea_voraz":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.3f, -40, 0, 0, 0.6f, -70, -6, 0, 0.85f, -70, -6, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.3f, -40, 0, 0, 0.6f, -70, 6, 0, 0.85f, -70, 6, 0, 1, 0, 0, 0),
                        t("rightLeg", 0, 0, 0, 0, 0.4f, -32, 0, 0, 0.85f, -32, 0, 0, 1, 0, 0, 0),
                        t("leftLeg", 0, 0, 0, 0, 0.4f, 28, 0, 0, 0.85f, 28, 0, 0, 1, 0, 0, 0)};
            case "poste_flores":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.35f, -172, 0, 8, 0.75f, -172, 0, 8, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.4f, -20, 0, -14, 1, 0, 0, 0)};
            case "cortina_flores":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.3f, -88, 22, 0, 0.6f, -88, -48, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.3f, -88, -22, 0, 0.6f, -88, 48, 0, 1, 0, 0, 0)};
            case "cesta_flores":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.35f, -135, -30, 0, 0.7f, -150, -18, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.35f, -135, 30, 0, 0.7f, -150, 18, 0, 1, 0, 0, 0)};
            case "tunica_princesa":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.3f, -90, -75, 0, 0.7f, -170, -20, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.3f, -90, 75, 0, 0.7f, -170, 20, 0, 1, 0, 0, 0)};
            case "plumas_afiladas":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.3f, 50, 10, 0, 0.55f, -100, -10, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.4f, -60, 18, 0, 1, 0, 0, 0)};
            case "ojo_mark":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.35f, -118, -12, 0, 0.8f, -118, -12, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.35f, -40, 12, -10, 0.8f, -40, 12, -10, 1, 0, 0, 0)};
            case "ojo_dive":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.3f, -170, -10, 0, 0.5f, -178, 0, 0, 0.75f, 30, 0, -40, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.3f, -170, 10, 0, 0.5f, -178, 0, 0, 0.75f, 30, 0, 40, 1, 0, 0, 0),
                        t("rightLeg", 0, 0, 0, 0, 0.75f, -20, 0, 0, 1, 0, 0, 0),
                        t("leftLeg", 0, 0, 0, 0, 0.75f, 20, 0, 0, 1, 0, 0, 0)};
            case "bandada_fugaz":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.3f, 65, 0, -12, 0.8f, 65, 0, -12, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.3f, 65, 0, 12, 0.8f, 65, 0, 12, 1, 0, 0, 0),
                        t("rightLeg", 0, 0, 0, 0, 0.3f, 30, 0, 0, 0.8f, 30, 0, 0, 1, 0, 0, 0),
                        t("leftLeg", 0, 0, 0, 0, 0.3f, -20, 0, 0, 0.8f, -20, 0, 0, 1, 0, 0, 0)};
            case "peste_negra":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.35f, -92, -6, 0, 0.7f, -95, -6, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.35f, -150, 0, -14, 0.7f, -150, 0, -14, 1, 0, 0, 0)};
            case "remedio_doctor":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.3f, -75, -14, 0, 0.5f, -66, -20, 0, 0.7f, -78, -14, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.3f, -75, 14, 0, 0.5f, -66, 20, 0, 0.7f, -78, 14, 0, 1, 0, 0, 0)};
            case "torbellino_cuervos":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.3f, -10, 0, -85, 0.8f, -10, 0, -85, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.3f, -10, 0, 85, 0.8f, -10, 0, 85, 1, 0, 0, 0)};
            case "doctor_cuervo":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.35f, -115, -45, -20, 0.75f, -125, -40, -25, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.35f, -115, 45, 20, 0.75f, -125, 40, 25, 1, 0, 0, 0)};
            case "noche_mil_alas":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.2f, -20, 0, -95, 0.4f, -60, 0, -125, 0.6f, -20, 0, -95, 0.8f, -60, 0, -125, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.2f, -20, 0, 95, 0.4f, -60, 0, 125, 0.6f, -20, 0, 95, 0.8f, -60, 0, 125, 1, 0, 0, 0)};
            case "girasol":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.1f, -175, -6, 8, 0.55f, -178, 0, 8, 0.65f, -95, 0, 0, 0.78f, -92, 0, 0, 0.92f, -40, 0, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.1f, -175, 6, -8, 0.55f, -178, 0, -8, 0.65f, -95, 0, 0, 0.78f, -92, 0, 0, 0.92f, -40, 0, 0, 1, 0, 0, 0),
                        t("rightLeg", 0, 0, 0, 0, 0.55f, 0, 0, 3, 0.65f, -20, 0, 3, 0.9f, -20, 0, 3, 1, 0, 0, 0),
                        t("leftLeg", 0, 0, 0, 0, 0.55f, 0, 0, -3, 0.65f, 24, 0, -3, 0.9f, 24, 0, -3, 1, 0, 0, 0)};
            case "estampida_relampago":
                return new Track[]{
                        t("body", 0, 0, 0, 0, 0.25f, 42, 0, 0, 0.7f, 42, 0, 0, 1, 0, 0, 0),
                        t("head", 0, 0, 0, 0, 0.25f, -38, 0, 0, 0.7f, -38, 0, 0, 1, 0, 0, 0),
                        t("rightArm", 0, 0, 0, 0, 0.25f, 75, 0, 0, 0.7f, 75, 0, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.25f, 75, 0, 0, 0.7f, 75, 0, 0, 1, 0, 0, 0),
                        t("rightLeg", 0, 0, 0, 0, 0.25f, -60, 0, 0, 0.7f, -60, 0, 0, 1, 0, 0, 0),
                        t("leftLeg", 0, 0, 0, 0, 0.25f, 45, 0, 0, 0.7f, 45, 0, 0, 1, 0, 0, 0)};
            case "hold_estampida_relampago":
                // salida de carrera: el cuerpo entero se inclina desde el render (GodspeedFx.pre); aquí van las extremidades
                // relativas a ese cuerpo inclinado: manos hacia el suelo, una pierna adelante flexionada y la otra atrás
                return new Track[]{
                        t("head", 0, 0, 0, 0, 0.12f, -52, 0, 0, 1, -52, 0, 0),
                        t("rightArm", 0, 0, 0, 0, 0.12f, 60, 0, -9, 0.5f, 62, 0, -10, 1, 60, 0, -9),
                        t("leftArm", 0, 0, 0, 0, 0.12f, 60, 0, 9, 0.5f, 62, 0, 10, 1, 60, 0, 9),
                        t("rightLeg", 0, 0, 0, 0, 0.12f, -108, 0, 2, 1, -108, 0, 2),
                        t("leftLeg", 0, 0, 0, 0, 0.12f, -18, 0, -2, 1, -18, 0, -2)};
            case "rayo_cinetico":
                return new Track[]{
                        t("rightArm", 0, -92, 0, 0, 0.2f, -100, 0, 0, 0.45f, -86, 0, 0, 1, 0, 0, 0),
                        t("leftArm", 0, -25, 0, 14, 0.4f, -30, 0, 16, 1, 0, 0, 0),
                        t("body", 0, 0, 0, 0, 0.2f, -8, 0, 0, 1, 0, 0, 0)};
            case "hold_rayo_cinetico": {
                float[] rb = new float[0];
                float[] bd = new float[0];
                float[] lg = new float[0];
                int n = 40;
                rb = new float[(n + 1) * 4];
                bd = new float[(n + 1) * 4];
                lg = new float[(n + 1) * 4];
                for (int i = 0; i <= n; i++) {
                    float f = i / (float) n;
                    float sw = (i % 2 == 0 ? 1 : -1);
                    rb[i * 4] = f; rb[i * 4 + 1] = -92; rb[i * 4 + 2] = 0; rb[i * 4 + 3] = 0;
                    bd[i * 4] = f; bd[i * 4 + 1] = 6; bd[i * 4 + 2] = 0; bd[i * 4 + 3] = 16 * sw;
                    lg[i * 4] = f; lg[i * 4 + 1] = 28 * sw; lg[i * 4 + 2] = 0; lg[i * 4 + 3] = 8 * sw;
                }
                float[] rl = lg.clone();
                for (int i = 0; i <= n; i++) {
                    rl[i * 4 + 1] = -rl[i * 4 + 1];
                }
                return new Track[]{new Track("rightArm", rb), new Track("body", bd), new Track("rightLeg", lg), new Track("leftLeg", rl),
                        t("leftArm", 0, -25, 0, 12, 1, -25, 0, 12)};
            }
            case "gs_flurry": {
                int n = 16;
                float[] ra = new float[(n + 1) * 4];
                float[] la = new float[(n + 1) * 4];
                float[] bd = new float[(n + 1) * 4];
                for (int i = 0; i <= n; i++) {
                    float f = i / (float) n;
                    boolean r = i % 2 == 0;
                    ra[i * 4] = f; ra[i * 4 + 1] = r ? -95 : 20; ra[i * 4 + 2] = r ? -10 : 0; ra[i * 4 + 3] = 0;
                    la[i * 4] = f; la[i * 4 + 1] = r ? 20 : -95; la[i * 4 + 2] = r ? 0 : 10; la[i * 4 + 3] = 0;
                    bd[i * 4] = f; bd[i * 4 + 1] = 18; bd[i * 4 + 2] = r ? -22 : 22; bd[i * 4 + 3] = 0;
                }
                ra[n * 4 + 1] = 0; la[n * 4 + 1] = 0; bd[n * 4 + 1] = 0; bd[n * 4 + 2] = 0;
                return new Track[]{new Track("rightArm", ra), new Track("leftArm", la), new Track("body", bd),
                        t("rightLeg", 0, 0, 0, 0, 0.1f, -25, 0, 0, 0.9f, -25, 0, 0, 1, 0, 0, 0),
                        t("leftLeg", 0, 0, 0, 0, 0.1f, 22, 0, 0, 0.9f, 22, 0, 0, 1, 0, 0, 0)};
            }
            case "camara_lenta":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.5f, -12, 0, -78, 0.85f, -12, 0, -78, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.5f, -12, 0, 78, 0.85f, -12, 0, 78, 1, 0, 0, 0),
                        t("head", 0, 0, 0, 0, 0.5f, -12, 0, 0, 0.85f, -12, 0, 0, 1, 0, 0, 0)};
            case "estela_electrica":
                return new Track[]{
                        t("body", 0, 0, 0, 0, 0.3f, 34, 0, 0, 0.85f, 34, 0, 0, 1, 0, 0, 0),
                        t("rightArm", 0, 0, 0, 0, 0.3f, 70, 0, 0, 0.85f, 70, 0, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.3f, 62, 0, 0, 0.85f, 62, 0, 0, 1, 0, 0, 0),
                        t("rightLeg", 0, 0, 0, 0, 0.3f, -55, 0, 0, 0.85f, -55, 0, 0, 1, 0, 0, 0),
                        t("leftLeg", 0, 0, 0, 0, 0.3f, 40, 0, 0, 0.85f, 40, 0, 0, 1, 0, 0, 0)};
            case "gs_grab":
                return new Track[]{
                        t("body", 0, 0, 0, 0, 0.35f, 30, 0, 0, 1, 0, 0, 0),
                        t("rightArm", 0, 40, 0, 0, 0.35f, -105, -6, 0, 0.7f, -100, 0, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 40, 0, 0, 0.35f, 40, 0, 0, 1, 0, 0, 0),
                        t("rightLeg", 0, 0, 0, 0, 0.4f, -40, 0, 0, 1, 0, 0, 0),
                        t("leftLeg", 0, 0, 0, 0, 0.4f, 32, 0, 0, 1, 0, 0, 0)};
            case "gs_wait":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.12f, -172, -6, 6, 0.9f, -176, -6, 6, 1, -176, -6, 6),
                        t("leftArm", 0, 0, 0, 0, 0.12f, -172, 6, -6, 0.9f, -176, 6, -6, 1, -176, 6, -6),
                        t("body", 0, 0, 0, 0, 0.12f, -8, 0, 0, 1, -8, 0, 0),
                        t("rightLeg", 0, 0, 0, 0, 0.12f, -10, 0, 0, 1, -10, 0, 0),
                        t("leftLeg", 0, 0, 0, 0, 0.12f, 12, 0, 0, 1, 12, 0, 0)};
            case "gs_slam":
                return new Track[]{
                        t("rightArm", 0, -176, -6, 6, 0.35f, -176, -6, 6, 0.7f, 55, 0, 0, 1, 20, 0, 0),
                        t("leftArm", 0, -176, 6, -6, 0.35f, -176, 6, -6, 0.7f, 55, 0, 0, 1, 20, 0, 0),
                        t("body", 0, -8, 0, 0, 0.35f, -12, 0, 0, 0.7f, 38, 0, 0, 1, 20, 0, 0),
                        t("head", 0, 0, 0, 0, 0.7f, -25, 0, 0, 1, 0, 0, 0),
                        t("rightLeg", 0, -10, 0, 0, 0.7f, -30, 0, 0, 1, -10, 0, 0),
                        t("leftLeg", 0, 12, 0, 0, 0.7f, 28, 0, 0, 1, 12, 0, 0)};
            case "fuerza_velocidad":
                return new Track[]{
                        t("body", 0, 0, 0, 0, 0.35f, 28, 0, 0, 0.55f, -14, 0, 0, 1, 0, 0, 0),
                        t("rightArm", 0, 0, 0, 0, 0.35f, 60, 0, -10, 0.55f, -20, 0, -105, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.35f, 60, 0, 10, 0.55f, -20, 0, 105, 1, 0, 0, 0),
                        t("rightLeg", 0, 0, 0, 0, 0.35f, -30, 0, 8, 1, 0, 0, 0),
                        t("leftLeg", 0, 0, 0, 0, 0.35f, 30, 0, -8, 1, 0, 0, 0),
                        t("head", 0, 0, 0, 0, 0.55f, -22, 0, 0, 1, 0, 0, 0)};
            case "torbellino_godspeed":
                return new Track[]{
                        t("body", 0, 0, 0, 0, 0.4f, 36, 0, 0, 1, 36, 0, 0),
                        t("rightArm", 0, 0, 0, 0, 0.4f, 72, 0, 0, 1, 72, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.4f, 72, 0, 0, 1, 72, 0, 0),
                        t("rightLeg", 0, 0, 0, 0, 0.4f, -58, 0, 0, 1, -58, 0, 0),
                        t("leftLeg", 0, 0, 0, 0, 0.4f, 44, 0, 0, 1, 44, 0, 0)};
            case "gs_ult": {
                int n = 50;
                float[] ra = new float[(n + 1) * 4];
                float[] la = new float[(n + 1) * 4];
                float[] rl = new float[(n + 1) * 4];
                float[] ll = new float[(n + 1) * 4];
                float[] bd = new float[(n + 1) * 4];
                for (int i = 0; i <= n; i++) {
                    float f = i / (float) n;
                    float sw = i % 2 == 0 ? 1 : -1;
                    ra[i * 4] = la[i * 4] = rl[i * 4] = ll[i * 4] = bd[i * 4] = f;
                    ra[i * 4 + 1] = 60 * sw; la[i * 4 + 1] = -60 * sw;
                    rl[i * 4 + 1] = -62 * sw; ll[i * 4 + 1] = 62 * sw;
                    bd[i * 4 + 1] = 36; bd[i * 4 + 3] = 10;
                }
                return new Track[]{new Track("rightArm", ra), new Track("leftArm", la), new Track("rightLeg", rl), new Track("leftLeg", ll), new Track("body", bd)};
            }
            case "rey_cut_h":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.2f, -90, 55, 0, 0.5f, -90, -55, 0, 1, 0, 0, 0),
                        t("body", 0, 0, 0, 0, 0.2f, 0, -20, 0, 0.5f, 0, 25, 0, 1, 0, 0, 0)};
            case "rey_cut_v":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.2f, -170, 0, 0, 0.5f, -20, 0, 0, 1, 0, 0, 0),
                        t("body", 0, 0, 0, 0, 0.2f, -8, 0, 0, 0.5f, 18, 0, 0, 1, 0, 0, 0)};
            case "rey_cut_d":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.2f, -150, 20, 40, 0.5f, -35, -20, -25, 1, 0, 0, 0),
                        t("body", 0, 0, 0, 0, 0.2f, -6, -15, 0, 0.5f, 12, 15, 0, 1, 0, 0, 0)};
            case "rey_cut_e":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.2f, -150, -20, -40, 0.5f, -35, 20, 25, 1, 0, 0, 0),
                        t("body", 0, 0, 0, 0, 0.2f, -6, 15, 0, 0.5f, 12, -15, 0, 1, 0, 0, 0)};
            case "rey_tajo":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.05f, -92, -4, 0, 0.95f, -92, -4, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.05f, -20, 0, 12, 0.95f, -20, 0, 12, 1, 0, 0, 0)};
            case "rey_fuga_aim":
                return new Track[]{
                        t("rightArm", 0, -40, 0, 0, 0.15f, -92, 0, 0, 1, -92, 0, 0),
                        t("leftArm", 0, -20, 0, 8, 0.15f, -75, 12, 0, 1, -75, 12, 0)};
            case "rey_fuga_fire":
                return new Track[]{
                        t("rightArm", 0, -92, 0, 0, 0.25f, -112, 0, 0, 1, 0, 0, 0),
                        t("body", 0, 0, 0, 0, 0.25f, -10, 0, 0, 1, 0, 0, 0)};
            case "rey_rejilla":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.3f, -170, 0, 0, 0.55f, -80, 0, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.3f, -170, 0, 0, 0.55f, -80, 0, 0, 1, 0, 0, 0)};
            case "rey_web":
                return new Track[]{
                        t("body", 0, 0, 0, 0, 0.15f, 38, 0, 0, 0.8f, 38, 0, 0, 1, 0, 0, 0),
                        t("head", 0, 0, 0, 0, 0.15f, -30, 0, 0, 0.8f, -30, 0, 0, 1, 0, 0, 0),
                        t("rightArm", 0, 0, 0, 0, 0.15f, -10, 0, 0, 0.5f, -20, 0, 0, 0.85f, -20, 0, 0, 1, 0, 0, 0),
                        t("rightLeg", 0, 0, 0, 0, 0.15f, -40, 0, 0, 0.8f, -40, 0, 0, 1, 0, 0, 0),
                        t("leftLeg", 0, 0, 0, 0, 0.15f, 30, 0, 0, 0.8f, 30, 0, 0, 1, 0, 0, 0)};
            case "rey_inversa":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.06f, -70, -62, 0, 0.94f, -70, -62, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.06f, -35, 0, 12, 0.94f, -35, 0, 12, 1, 0, 0, 0),
                        t("head", 0, 0, 0, 0, 0.06f, 10, 0, 0, 0.94f, 10, 0, 0, 1, 0, 0, 0)};
            case "rey_ult_s":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.02f, -55, -42, 0, 0.9f, -55, -42, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.02f, -55, 42, 0, 0.9f, -55, 42, 0, 1, 0, 0, 0),
                        t("head", 0, 0, 0, 0, 0.02f, 12, 0, 0, 0.9f, 12, 0, 0, 1, 0, 0, 0)};
            case "rey_ult_c":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.02f, -178, 0, 8, 0.9f, -178, 0, 8, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.02f, 8, 0, -14, 0.9f, 8, 0, -14, 1, 0, 0, 0),
                        t("head", 0, 0, 0, 0, 0.02f, -20, 0, 0, 0.9f, -20, 0, 0, 1, 0, 0, 0)};
            case "rey_heian":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.3f, -172, 0, 18, 0.8f, -176, 0, 20, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.3f, -172, 0, -18, 0.8f, -176, 0, -20, 1, 0, 0, 0),
                        t("head", 0, 0, 0, 0, 0.3f, -25, 0, 0, 0.8f, -30, 0, 0, 1, 0, 0, 0),
                        t("body", 0, 0, 0, 0, 0.3f, -6, 0, 0, 0.8f, -8, 0, 0, 1, 0, 0, 0)};
            case "baraja_dados":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.3f, 38, -6, 0, 0.6f, -96, 0, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.5f, -22, 14, 0, 1, 0, 0, 0),
                        t("rightLeg", 0, 0, 0, 0, 0.5f, -18, 0, 0, 1, 0, 0, 0),
                        t("leftLeg", 0, 0, 0, 0, 0.5f, 14, 0, 0, 1, 0, 0, 0)};
            case "baraja_poker":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.25f, -40, -10, 0, 0.55f, -100, -42, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.25f, -40, 10, 0, 0.55f, -100, 42, 0, 1, 0, 0, 0),
                        t("head", 0, 0, 0, 0, 0.5f, 8, 0, 0, 1, 0, 0, 0)};
            case "baraja_slot":
                return new Track[]{
                        t("leftArm", 0, 0, 0, 0, 0.15f, -80, 10, 0, 0.85f, -80, 10, 0, 1, 0, 0, 0),
                        t("rightArm", 0, 0, 0, 0, 0.2f, -120, -14, 0, 0.45f, 24, -10, 0, 0.7f, -86, -10, 0, 1, 0, 0, 0),
                        t("head", 0, 0, 0, 0, 0.4f, 6, 0, 0, 1, 0, 0, 0)};
            case "baraja_ruleta":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.2f, -55, -30, 0, 0.4f, -55, 30, 0, 0.6f, -55, -30, 0, 0.8f, -55, 30, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.2f, -40, 20, 10, 0.8f, -40, 20, 10, 1, 0, 0, 0),
                        t("head", 0, 0, 0, 0, 0.3f, 14, 0, 0, 0.8f, 14, 0, 0, 1, 0, 0, 0)};
            case "baraja_truco":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.2f, -50, -22, 0, 0.45f, -116, 4, 14, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.3f, 10, 0, -10, 1, 0, 0, 0),
                        t("body", 0, 0, 0, 0, 0.4f, -4, 0, 0, 1, 0, 0, 0)};
            case "baraja_doble":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.3f, -58, -44, 0, 0.6f, -58, -44, 0, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.3f, -58, 44, 0, 0.6f, -58, 44, 0, 1, 0, 0, 0),
                        t("head", 0, 0, 0, 0, 0.3f, 10, 0, 0, 0.7f, 10, 0, 0, 1, 0, 0, 0)};
            case "forma_comodin":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.3f, -150, 0, 26, 0.8f, -154, 0, 30, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.3f, -150, 0, -26, 0.8f, -154, 0, -30, 1, 0, 0, 0),
                        t("head", 0, 0, 0, 0, 0.3f, -18, 0, 0, 0.8f, -22, 0, 0, 1, 0, 0, 0),
                        t("body", 0, 0, 0, 0, 0.3f, -8, 0, 0, 0.8f, -10, 0, 0, 1, 0, 0, 0)};
            case "casa_gana":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.04f, -172, 0, 28, 0.92f, -172, 0, 28, 1, 0, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.04f, -172, 0, -28, 0.92f, -172, 0, -28, 1, 0, 0, 0),
                        t("head", 0, 0, 0, 0, 0.04f, -24, 0, 0, 0.92f, -24, 0, 0, 1, 0, 0, 0),
                        t("body", 0, 0, 0, 0, 0.04f, -7, 0, 0, 0.92f, -7, 0, 0, 1, 0, 0, 0)};
            case "subir_escoba":
                return new Track[]{
                        t("rightArm", 0, 0, 0, 0, 0.4f, -80, -6, 0, 1, -60, 0, 0),
                        t("leftArm", 0, 0, 0, 0, 0.4f, -80, 6, 0, 1, -60, 0, 0),
                        t("rightLeg", 0, 0, 0, 0, 0.4f, -50, 0, 0, 1, -22, 0, 0),
                        t("leftLeg", 0, 0, 0, 0, 0.4f, -50, 0, 0, 1, -22, 0, 0)};
            case "bajar_escoba":
                return new Track[]{
                        t("rightArm", 0, -60, 0, 0, 0.4f, -20, 0, -70, 1, 0, 0, 0),
                        t("leftArm", 0, -60, 0, 0, 0.4f, -20, 0, 70, 1, 0, 0, 0),
                        t("rightLeg", 0, -22, 0, 0, 0.5f, -35, 0, 0, 1, 0, 0, 0),
                        t("leftLeg", 0, -22, 0, 0, 0.5f, 18, 0, 0, 1, 0, 0, 0)};
            default:
                return null;
        }
    }

    private static KeyframeAnimation build(String name, int dur) {
        Track[] tracks = def(name);
        if (tracks == null) {
            return null;
        }
        var b = new KeyframeAnimation.AnimationBuilder(AnimationFormat.JSON_EMOTECRAFT);
        b.endTick = dur;
        b.stopTick = dur + 3;
        b.isLooped = false;
        for (Track tr : tracks) {
            var sc = b.getPart(tr.part);
            for (int i = 0; i + 3 < tr.k.length; i += 4) {
                int tick = Math.round(tr.k[i] * dur);
                sc.pitch.addKeyFrame(tick, (float) Math.toRadians(tr.k[i + 1]), Ease.INOUTSINE);
                sc.yaw.addKeyFrame(tick, (float) Math.toRadians(tr.k[i + 2]), Ease.INOUTSINE);
                sc.roll.addKeyFrame(tick, (float) Math.toRadians(tr.k[i + 3]), Ease.INOUTSINE);
            }
            sc.fullyEnablePart(true);
        }
        return b.build();
    }

    @SuppressWarnings("unchecked")
    public static void start(AbstractClientPlayer p, String name, int dur) {
        if (p.getVehicle() instanceof com.jetvalley.magiaclover.entity.BroomEntity && !name.endsWith("_escoba")) {
            return;
        }
        KeyframeAnimation anim = CACHE.computeIfAbsent(name + dur, k -> build(name, dur));
        if (anim == null) {
            return;
        }
        IAnimation layer = PlayerAnimationAccess.getPlayerAssociatedData(p).get(LAYER);
        if (layer instanceof ModifierLayer<?> ml) {
            ((ModifierLayer<IAnimation>) ml).replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(3, Ease.OUTSINE),
                    new KeyframeAnimationPlayer(anim));
        }
    }

    @SuppressWarnings("unchecked")
    public static void stop(AbstractClientPlayer p) {
        IAnimation layer = PlayerAnimationAccess.getPlayerAssociatedData(p).get(LAYER);
        if (layer instanceof ModifierLayer<?> ml) {
            ((ModifierLayer<IAnimation>) ml).replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, Ease.OUTSINE), null);
        }
    }

    private SpellAnimsPA() {
    }
}
