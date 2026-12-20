package com.jetvalley.magiaclover.magic;

import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;

/** Efectos que duran varios ticks (campos, torretas, remolinos). Se actualizan una vez por tick del servidor. */
public final class ZoneManager {
    public interface ZoneTick {
        void tick(ServerLevel level, Vec3 pos, int age);
    }

    private static final class Zone {
        final ServerLevel level;
        final Supplier<Vec3> position;
        final int duration;
        final ZoneTick action;
        int age;

        Zone(ServerLevel level, Supplier<Vec3> position, int duration, ZoneTick action) {
            this.level = level;
            this.position = position;
            this.duration = duration;
            this.action = action;
        }
    }

    private static final org.slf4j.Logger LOGGER = LogUtils.getLogger();
    private static final List<Zone> ZONES = new ArrayList<>();
    /** Zonas creadas mientras se recorre la lista (un efecto que lanza otro): entran al siguiente tick. */
    private static final List<Zone> PENDING = new ArrayList<>();

    /** Si la posición devuelve null, la zona termina. */
    public static void add(ServerLevel level, Supplier<Vec3> position, int duration, ZoneTick action) {
        PENDING.add(new Zone(level, position, duration, action));
    }

    public static void tick() {
        if (!PENDING.isEmpty()) {
            ZONES.addAll(PENDING);
            PENDING.clear();
        }
        Iterator<Zone> iterator = ZONES.iterator();
        while (iterator.hasNext()) {
            Zone zone = iterator.next();
            Vec3 pos = zone.position.get();
            if (pos == null || zone.age >= zone.duration) {
                iterator.remove();
                continue;
            }
            try {
                zone.action.tick(zone.level, pos, zone.age);
            } catch (RuntimeException e) {
                LOGGER.error("Error en un efecto de Magia Clover; se cancela ese efecto", e);
                iterator.remove();
                continue;
            }
            zone.age++;
        }
    }

    public static void clear() {
        ZONES.clear();
        PENDING.clear();
    }

    private ZoneManager() {
    }
}
