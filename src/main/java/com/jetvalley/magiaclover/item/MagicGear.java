package com.jetvalley.magiaclover.item;

import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

/** Equipo mágico: supera a la netherita en durabilidad, defensa, dureza y daño. Se forja con una pieza de netherita + páginas. */
public final class MagicGear {
    public static final Tier TIER = new Tier() {
        public int getUses() { return 2800; }              // netherita 2031
        public float getSpeed() { return 10.0f; }          // netherita 9
        public float getAttackDamageBonus() { return 5.0f; } // netherita 4
        public int getLevel() { return 4; }
        public int getEnchantmentValue() { return 25; }    // netherita 15
        public Ingredient getRepairIngredient() { return Ingredient.of(ModItems.ANCIENT_PAGE.get()); }
    };

    public static final ArmorMaterial ARMOR = new ArmorMaterial() {
        private final int[] dur = {13, 15, 16, 11};
        private final int[] def = {4, 9, 7, 4}; // botas, pantalón, peto, casco (netherita 3/6/8/3)
        public int getDurabilityForType(ArmorItem.Type t) { return dur[t.ordinal()] * 46; } // netherita ×37
        public int getDefenseForType(ArmorItem.Type t) { return def[t.ordinal()]; }
        public int getEnchantmentValue() { return 25; }
        public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
        public Ingredient getRepairIngredient() { return Ingredient.of(ModItems.ANCIENT_PAGE.get()); }
        public String getName() { return "magiaclover:magico"; }
        public float getToughness() { return 4.0f; }       // netherita 3
        public float getKnockbackResistance() { return 0.15f; } // netherita 0.1
    };

    private MagicGear() {
    }
}
