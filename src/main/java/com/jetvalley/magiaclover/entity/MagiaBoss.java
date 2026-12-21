package com.jetvalley.magiaclover.entity;

/** Cualquier jefe que muestra la barra épica de arriba. Tema 0 = Guardián, 1 = Plantas (Yggra), 2 = Cuervos (Morvath). */
public interface MagiaBoss {
    boolean bossActive();

    String bossTitle();

    int bossTheme();

    int bossPhase();

    /** Posiciones (0..1) donde cambia de fase, para dibujar las muescas. */
    default float[] bossMarks() {
        return new float[]{0.6f, 0.3f};
    }

    String bossSubtitle();

    /** Jefes grandes (colosos) dibujan una barra más ancha. */
    default boolean bossColossal() {
        return false;
    }
}
