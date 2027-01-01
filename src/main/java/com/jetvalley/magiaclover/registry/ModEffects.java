package com.jetvalley.magiaclover.registry;

import com.jetvalley.magiaclover.MagiaClover;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Efectos de estado de Marea. Sirven sobre todo para que todos los clientes vean las alas y la armadura de cristal. */
public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, MagiaClover.MODID);

    public static final RegistryObject<MobEffect> ALAS = EFFECTS.register("alas_marea", () -> new Tide(0x4DE8FF));
    public static final RegistryObject<MobEffect> ESCAMAS = EFFECTS.register("escamas_cristal", () -> new Tide(0xBFF6FF));

    private static final class Tide extends MobEffect {
        Tide(int color) {
            super(MobEffectCategory.BENEFICIAL, color);
        }
    }

    private ModEffects() {
    }
}
