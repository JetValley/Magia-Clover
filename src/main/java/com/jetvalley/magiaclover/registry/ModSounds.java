package com.jetvalley.magiaclover.registry;

import com.jetvalley.magiaclover.MagiaClover;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MagiaClover.MODID);

    private static RegistryObject<SoundEvent> reg(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MagiaClover.MODID, name)));
    }

    public static final RegistryObject<SoundEvent> CROW_CAW = reg("crow_caw");
    public static final RegistryObject<SoundEvent> CROW_WINGS = reg("crow_wings");
    public static final RegistryObject<SoundEvent> CROW_FLOCK = reg("crow_flock");
    public static final RegistryObject<SoundEvent> CROW_OMEN = reg("crow_omen");

    private ModSounds() {
    }
}
