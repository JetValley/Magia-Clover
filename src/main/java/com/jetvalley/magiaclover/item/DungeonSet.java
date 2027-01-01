package com.jetvalley.magiaclover.item;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;

/** Los cinco sets de armadura de mazmorra (todos con los mismos números, el mejor equipo del mod) y su bonus de set completo. */
public enum DungeonSet {
    BOSQUE("bosque", new Bonus[]{new Bonus(MobEffects.REGENERATION, 0), new Bonus(MobEffects.DAMAGE_RESISTANCE, 0)}),
    CUERVOS("cuervos", new Bonus[]{new Bonus(MobEffects.MOVEMENT_SPEED, 0), new Bonus(MobEffects.SLOW_FALLING, 0), new Bonus(MobEffects.NIGHT_VISION, 0)}),
    TRUENO("trueno", new Bonus[]{new Bonus(MobEffects.MOVEMENT_SPEED, 1), new Bonus(MobEffects.DIG_SPEED, 0)}),
    MALDITO("maldito", new Bonus[]{new Bonus(MobEffects.DAMAGE_BOOST, 0), new Bonus(MobEffects.FIRE_RESISTANCE, 0)}),
    BARAJA("baraja", new Bonus[]{new Bonus(MobEffects.LUCK, 2), new Bonus(MobEffects.JUMP, 0)}),
    AGUA("agua", new Bonus[]{new Bonus(MobEffects.WATER_BREATHING, 0), new Bonus(MobEffects.DOLPHINS_GRACE, 0)});

    public record Bonus(MobEffect effect, int amp) {
    }

    public final String id;
    public final Bonus[] bonus;

    DungeonSet(String id, Bonus[] bonus) {
        this.id = id;
        this.bonus = bonus;
    }

    public static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
    public static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public static DungeonSet byId(String id) {
        for (DungeonSet s : values()) {
            if (s.id.equals(id)) {
                return s;
            }
        }
        return null;
    }
}
