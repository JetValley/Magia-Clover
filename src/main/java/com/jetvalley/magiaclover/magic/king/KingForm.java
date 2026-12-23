package com.jetvalley.magiaclover.magic.king;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Estado de la Forma Heian (lo comparten servidor y cliente; en cada lado se rellena por separado). */
public final class KingForm {
    /** Jugadores con la forma completa (hitbox grande). */
    public static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();
    /** Jugadores en plena transformación (invulnerables); valor: tick de inicio (reloj de cada lado). */
    public static final Map<UUID, Integer> CHANGING = new ConcurrentHashMap<>();
    /** Edad en ticks desde que empezó la transformación o la forma (solo cliente, para animar el crecimiento). */
    public static final Map<UUID, Integer> AGE = new ConcurrentHashMap<>();

    public static final float WIDTH = 4.0f * 0.6f / 1.8f;
    public static final float HEIGHT = 4.0f;

    public static boolean has(UUID id) {
        return ACTIVE.contains(id);
    }

    public static boolean any(UUID id) {
        return ACTIVE.contains(id) || CHANGING.containsKey(id);
    }

    private KingForm() {
    }
}
