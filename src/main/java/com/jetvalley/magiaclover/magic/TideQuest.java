package com.jetvalley.magiaclover.magic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/**
 * Estado de la misión de Marea de cada jugador (guardado en los datos persistentes del jugador: sobrevive a la muerte).
 * etapa: 0 sin empezar, 1 conoce a Ilhara (busca las Lágrimas), 2 Cuerno forjado, 3 dragón vencido, 4 rito completado.
 * lágrimas: máscara de bits (1 Templo Sumergido, 2 Bosque Arcano, 4 santuario marino).
 */
public final class TideQuest {
    private static final String ROOT = "magiaclover_tide";

    public static final int TEAR_TEMPLE = 1, TEAR_FOREST = 2, TEAR_SEA = 4;

    private TideQuest() {
    }

    private static CompoundTag tag(Player p, boolean create) {
        CompoundTag data = p.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG)) {
            if (!create) {
                return new CompoundTag();
            }
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        CompoundTag persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (!persisted.contains(ROOT)) {
            if (!create) {
                return new CompoundTag();
            }
            persisted.put(ROOT, new CompoundTag());
        }
        return persisted.getCompound(ROOT);
    }

    public static int stage(Player p) {
        return tag(p, false).getInt("stage");
    }

    public static void setStage(Player p, int v) {
        tag(p, true).putInt("stage", v);
    }

    public static int tears(Player p) {
        return tag(p, false).getInt("tears");
    }

    public static void addTear(Player p, int bit) {
        CompoundTag t = tag(p, true);
        t.putInt("tears", t.getInt("tears") | bit);
    }

    public static boolean hasTear(Player p, int bit) {
        return (tears(p) & bit) != 0;
    }

    public static void setFlag(Player p, String key, boolean v) {
        tag(p, true).putBoolean(key, v);
    }

    public static boolean flag(Player p, String key) {
        return tag(p, false).getBoolean(key);
    }

    public static void reset(Player p) {
        CompoundTag t = tag(p, true);
        for (String k : new java.util.ArrayList<>(t.getAllKeys())) {
            t.remove(k);
        }
    }
}
