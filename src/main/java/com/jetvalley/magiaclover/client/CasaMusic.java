package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.registry.ModSounds;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import org.slf4j.Logger;

/**
 * Música de fondo de "La Casa Siempre Gana": un tema de jazz en bucle desde que se lanza la ultimate hasta el 777.
 * Se maneja solo en el cliente (entra y sale con fundido) y suena a volumen completo.
 * Usa la fuente MASTER para que se oiga aunque el control de música del juego esté en cero (solo depende del volumen general).
 * Música de uso privado: quitar el archivo casa_music.ogg si el mod llega a publicarse.
 */
public final class CasaMusic {
    private static final Logger LOG = LogUtils.getLogger();
    /** Volumen completo. */
    private static final float VOLUME = 1.0f;
    private static final int FADE_IN = 24;
    private static final int FADE_OUT = 50;
    /** Ticks que se sigue sonando si la ultimate desaparece un momento (cambio de dimensión al teletransportar). */
    private static final int BRIDGE = 70;

    private static Inst cur;
    private static int bridge;

    private static final class Inst extends AbstractTickableSoundInstance {
        private boolean fading;
        int age;

        Inst() {
            super(ModSounds.CASA_MUSIC.get(), SoundSource.MASTER, RandomSource.create());
            this.looping = true;
            this.delay = 0;
            this.volume = 0.01f;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
        }

        void fadeOut() {
            fading = true;
        }

        boolean fading() {
            return fading;
        }

        @Override
        public void tick() {
            age++;
            if (fading) {
                volume -= VOLUME / FADE_OUT;
                if (volume <= 0.012f) {
                    stop();
                }
            } else if (volume < VOLUME) {
                volume = Math.min(VOLUME, volume + VOLUME / FADE_IN);
            }
        }
    }

    private static void start(Minecraft mc) {
        mc.getMusicManager().stopPlaying();
        cur = new Inst();
        mc.getSoundManager().play(cur);
        LOG.info("[Magia Clover] La Casa Siempre Gana: empieza la música");
    }

    /** want: la ultimate está activa; ending: ya se está acabando (empieza el fundido de salida de inmediato). */
    public static void tick(boolean want, boolean ending) {
        Minecraft mc = Minecraft.getInstance();
        if (cur != null && cur.isStopped()) {
            cur = null;
        }
        if (want && !ending) {
            bridge = BRIDGE;
            if (cur == null) {
                start(mc);
            } else if (!cur.fading() && cur.age > 30 && !mc.getSoundManager().isActive(cur)) {
                // el motor de sonido soltó la pista (cambio de mundo, canal perdido...): se vuelve a lanzar
                LOG.info("[Magia Clover] La Casa Siempre Gana: la música se había cortado, se reinicia");
                mc.getSoundManager().stop(cur);
                start(mc);
            }
            return;
        }
        if (ending) {
            bridge = 0;
        } else if (bridge > 0) {
            bridge--;
            return;
        }
        if (cur != null) {
            cur.fadeOut();
        }
    }

    public static void stopNow() {
        bridge = 0;
        if (cur != null) {
            Minecraft.getInstance().getSoundManager().stop(cur);
            cur = null;
        }
    }

    private CasaMusic() {
    }
}
