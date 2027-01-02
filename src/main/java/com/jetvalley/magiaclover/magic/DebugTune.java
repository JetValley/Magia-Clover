package com.jetvalley.magiaclover.magic;

/** Valores de ajuste visual en vivo (solo para desarrollo): /magiaclover tune <indice> <valor>. */
public final class DebugTune {
    // 13 = congelar el tiempo de los efectos de agua (-1 = normal), 15 = multiplicador de daño de la Hidra (1 = normal). 0 yaw, 1 x, 2 y, 3 z, 4 escala, 5 pageZ, 6 pageSign, 7 pitch, 8 roll
    public static final float[] V = {90f, 0.55f, -0.15f, -1.1f, 0.75f, 0.12f, -1f, -20f, 0f, 0f, 90f, 10f, 0.9f, -1f, 0f, 1f};

    private DebugTune() {
    }
}
