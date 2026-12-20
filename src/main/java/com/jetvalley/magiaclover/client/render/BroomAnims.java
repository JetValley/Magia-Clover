package com.jetvalley.magiaclover.client.render;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.entity.BroomEntity;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.data.AnimationFormat;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

import java.io.File;
import java.io.FileInputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Poses articuladas sobre la escoba con Player Animator: cada brazo y pierna se mueve por separado.
 * Los ángulos están en grados; en desarrollo se pueden sobrescribir con run/broomanim.properties.
 */
public final class BroomAnims {
    private static final ResourceLocation LAYER = new ResourceLocation(MagiaClover.MODID, "broom");
    private static final Map<Integer, String> CURRENT = new HashMap<>();
    private static final Map<String, KeyframeAnimation> CACHE = new HashMap<>();
    private static Properties overrides = new Properties();

    public static void register() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 42, player -> new ModifierLayer<>());
    }

    /** Vuelve a leer el archivo de ajustes (solo desarrollo). */
    public static void reload() {
        overrides = new Properties();
        File f = new File("broomanim.properties");
        if (f.exists()) {
            try (FileInputStream in = new FileInputStream(f)) {
                overrides.load(in);
            } catch (Exception ignored) {
            }
        }
        CACHE.clear();
        CURRENT.clear();
    }

    private static float v(String key, float def) {
        String s = overrides.getProperty(key);
        if (s == null) {
            return def;
        }
        try {
            return Float.parseFloat(s.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static float rad(String key, float defDeg) {
        return (float) Math.toRadians(v(key, defDeg));
    }

    /** Clave de pose del jugador, o null si no hay animación propia. */
    private static String keyFor(AbstractClientPlayer p) {
        if (!(p.getVehicle() instanceof BroomEntity b)) {
            return null;
        }
        int idx = b.getPassengers().indexOf(p);
        if (b.isCrow()) {
            return idx == 0 ? null : "carried";
        }
        if (idx == 1) {
            return b.getPoseMode() == BroomEntity.POSE_STAND ? null : "pass";
        }
        return switch (b.getPoseMode()) {
            case BroomEntity.POSE_SIT -> "sit";
            case BroomEntity.POSE_SIDE -> "side";
            default -> null;
        };
    }

    @SuppressWarnings("unchecked")
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            CURRENT.clear();
            return;
        }
        for (AbstractClientPlayer p : mc.level.players()) {
            String key = keyFor(p);
            String cur = CURRENT.get(p.getId());
            if ((key == null && cur == null) || (key != null && key.equals(cur))) {
                continue;
            }
            var data = PlayerAnimationAccess.getPlayerAssociatedData(p);
            IAnimation layer = data.get(LAYER);
            if (!(layer instanceof ModifierLayer<?> ml)) {
                continue;
            }
            ModifierLayer<IAnimation> l = (ModifierLayer<IAnimation>) ml;
            if (key == null) {
                l.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(6, Ease.INOUTSINE), null);
                CURRENT.remove(p.getId());
            } else {
                KeyframeAnimation anim = CACHE.computeIfAbsent(key, BroomAnims::build);
                l.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(8, Ease.INOUTSINE), new KeyframeAnimationPlayer(anim));
                CURRENT.put(p.getId(), key);
            }
        }
    }

    private static void part(KeyframeAnimation.AnimationBuilder b, String pose, String name, float pitch, float yaw, float roll,
                             float swing, int period, float phase) {
        var sc = b.getPart(name);
        float p = rad(pose + "." + name + ".pitch", pitch);
        float y = rad(pose + "." + name + ".yaw", yaw);
        float r = rad(pose + "." + name + ".roll", roll);
        float sw = rad(pose + "." + name + ".swing", swing);
        int per = Math.max(8, Math.round(v(pose + ".period", period)));
        int steps = 4;
        for (int i = 0; i <= steps; i++) {
            int t = per * i / steps;
            float s = (float) Math.sin(Math.PI * 2 * i / steps + phase);
            sc.pitch.addKeyFrame(t, p + sw * s, Ease.INOUTSINE);
            sc.yaw.addKeyFrame(t, y, Ease.INOUTSINE);
            sc.roll.addKeyFrame(t, r, Ease.INOUTSINE);
        }
        sc.fullyEnablePart(true);
    }

    private static KeyframeAnimation build(String pose) {
        int period = 48;
        var b = new KeyframeAnimation.AnimationBuilder(AnimationFormat.JSON_EMOTECRAFT);
        b.endTick = period;
        b.stopTick = period;
        b.isLooped = true;
        b.returnTick = 0;
        switch (pose) {
            case "sit" -> {
                // Asta: inclinado hacia adelante, ambas manos en el mango delante de él, piernas colgando a los lados
                part(b, pose, "torso", 24, 0, 0, 2, period, 0);
                part(b, pose, "rightArm", -62, -6, 4, 2, period, 0.5f);
                part(b, pose, "leftArm", -62, 6, -4, 2, period, 0.5f);
                part(b, pose, "rightLeg", -22, -4, 6, 5, period, 0f);
                part(b, pose, "leftLeg", -22, 4, -6, 5, period, 0f);
            }
            case "side" -> {
                // Vanessa: sentada de lado, manos en el mango a ambos costados, pies colgando que se columpian en paralelo
                part(b, pose, "torso", 4, 0, 0, 1.5f, period, 0);
                part(b, pose, "rightArm", 14, 0, 18, 1.5f, period, 0f);
                part(b, pose, "leftArm", -24, 0, -18, 1.5f, period, 0f);
                part(b, pose, "rightLeg", -10, 0, 2, 24, period, 0f);
                part(b, pose, "leftLeg", -10, 0, -2, 24, period, (float) Math.PI);
            }
            case "pass" -> {
                // Pasajero: sentado detrás, abrazado a la cintura del piloto
                part(b, pose, "torso", 10, 0, 0, 1.5f, period, 0);
                part(b, pose, "rightArm", -72, -18, 8, 2, period, 0.3f);
                part(b, pose, "leftArm", -72, 18, -8, 2, period, 0.3f);
                part(b, pose, "rightLeg", -22, -4, 6, 5, period, 0f);
                part(b, pose, "leftLeg", -22, 4, -6, 5, period, 0f);
            }
            default -> {
                // "carried": colgado de los cuervos con los brazos en alto y las piernas meciéndose
                part(b, pose, "torso", 0, 0, 0, 1.5f, period, 0);
                part(b, pose, "rightArm", -168, 0, 14, 6, period, 0f);
                part(b, pose, "leftArm", -168, 0, -14, 6, period, 0.8f);
                part(b, pose, "rightLeg", 4, 0, 3, 10, period, 0.5f);
                part(b, pose, "leftLeg", 4, 0, -3, 10, period, 2.0f);
            }
        }
        return b.build();
    }

    private BroomAnims() {
    }
}
