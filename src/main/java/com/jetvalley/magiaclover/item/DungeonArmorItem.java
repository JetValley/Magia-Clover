package com.jetvalley.magiaclover.item;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.registry.ModItems;

import java.util.List;
import java.util.function.Consumer;

/** Pieza de armadura de mazmorra: modelo 3D propio, textura propia y bonus al llevar las 4 piezas. */
public class DungeonArmorItem extends ArmorItem {
    public static final ArmorMaterial MATERIAL = new ArmorMaterial() {
        private final int[] dur = {13, 15, 16, 11};
        private final int[] def = {5, 10, 8, 5};  // botas, grebas, peto, yelmo
        public int getDurabilityForType(Type t) { return dur[t.ordinal()] * 58; } // mágica ×46, netherita ×37
        public int getDefenseForType(Type t) { return def[t.ordinal()]; }
        public int getEnchantmentValue() { return 30; }
        public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
        public Ingredient getRepairIngredient() { return Ingredient.of(ModItems.ANCIENT_PAGE.get()); }
        public String getName() { return "magiaclover:dungeon"; }
        public float getToughness() { return 8.0f; }
        public float getKnockbackResistance() { return 0.25f; }
    };

    public final DungeonSet set;

    public DungeonArmorItem(DungeonSet set, Type type) {
        super(MATERIAL, type, new Item.Properties().fireResistant().rarity(Rarity.EPIC));
        this.set = set;
    }

    private static final java.util.UUID[] HP_IDS = {
            java.util.UUID.fromString("8f3a1c10-5b7e-4d21-9a60-0b1e7c3d2a01"),
            java.util.UUID.fromString("8f3a1c10-5b7e-4d21-9a60-0b1e7c3d2a02"),
            java.util.UUID.fromString("8f3a1c10-5b7e-4d21-9a60-0b1e7c3d2a03"),
            java.util.UUID.fromString("8f3a1c10-5b7e-4d21-9a60-0b1e7c3d2a04")};

    /** Cada pieza suma 2.5 de vida máxima (+10 con el set, 5 corazones más). */
    @Override
    public com.google.common.collect.Multimap<net.minecraft.world.entity.ai.attributes.Attribute,
            net.minecraft.world.entity.ai.attributes.AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        var base = super.getDefaultAttributeModifiers(slot);
        if (slot != this.type.getSlot()) {
            return base;
        }
        var b = com.google.common.collect.ImmutableMultimap.<net.minecraft.world.entity.ai.attributes.Attribute,
                net.minecraft.world.entity.ai.attributes.AttributeModifier>builder();
        b.putAll(base);
        b.put(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,
                new net.minecraft.world.entity.ai.attributes.AttributeModifier(HP_IDS[slot.getIndex()], "Dungeon armor health", 2.5,
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION));
        return b.build();
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return MagiaClover.MODID + ":textures/models/armor/" + set.id + "_layer_" + (slot == EquipmentSlot.LEGS ? 2 : 1) + ".png";
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("set.magiaclover." + set.id).withStyle(ChatFormatting.GOLD));
        tip.add(Component.translatable("set.magiaclover." + set.id + ".bonus").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(ClientExt.make());
    }

    @OnlyIn(Dist.CLIENT)
    private static final class ClientExt {
        static IClientItemExtensions make() {
            return new IClientItemExtensions() {
                @Override
                public HumanoidModel<?> getHumanoidArmorModel(LivingEntity e, ItemStack stack, EquipmentSlot s, HumanoidModel<?> original) {
                    return com.jetvalley.magiaclover.client.render.DungeonArmorModels.get(((DungeonArmorItem) stack.getItem()).set, s);
                }
            };
        }
    }
}
