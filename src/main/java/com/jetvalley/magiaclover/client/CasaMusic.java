package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/**
 * Música de fondo de "La Casa Siempre Gana": un tema de jazz en bucle, suave, desde que se lanza la ultimate hasta el 777.
 * Se maneja solo en el cliente (volumen propio, entra y sale con fundido) y respeta el control de música del juego.
 * Música de uso privado: quitar el archivo casa_music.ogg si el mod llega a publicarse.
 */
public final class CasaMusic {
    /** Volumen de fondo (un poco por debajo de los efectos). */
    private static final float VOLUME = 0.4f;
    private static final int FADE_IN = 30;
    private static final int FADE_OUT = 50;
    /** Ticks que se sigue sonando si la ultimate desaparece un momento (cambio de dimensión al teletransportar). */
    private static final int BRIDGE = 70;

    private static Inst cur;
    private static int bridge;

    private static final class Inst extends AbstractTickableSoundInstance {
        private boolean fading;
        private int age;

        Inst() {
            super(ModSounds.CASA_MUSIC.get(), SoundSource.MUSIC, RandomSource.create());
            this.looping = true;
            this.delay = 0;
            this.volume = 0.001f;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
        }

        void fadeOut() {
            fading = true;
        }

        @Override
        public void tick() {
            age++;
            if (fading) {
                volume -= VOLUME / FADE_OUT;
                if (volume <= 0.002f) {
                    stop();
                }
            } else if (volume < VOLUME) {
                volume = Math.min(VOLUME, volume + VOLUME / FADE_IN);
            }
        }
    }

    /** want: la ultimate está activa; ending: ya se está acabando (empieza el fundido de salida de inmediato). */
    public static void tick(boolean want, boolean ending) {
        if (cur != null && cur.isStopped()) {
            cur = null;
        }
        if (want && !ending) {
            bridge = BRIDGE;
            if (cur == null) {
                Minecraft mc = Minecraft.getInstance();
                mc.getMusicManager().stopPlaying();
                cur = new Inst();
                mc.getSoundManager().play(cur);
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
