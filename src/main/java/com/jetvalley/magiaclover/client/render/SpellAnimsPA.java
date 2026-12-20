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

    private SpellAnimsPA() {
    }
}
