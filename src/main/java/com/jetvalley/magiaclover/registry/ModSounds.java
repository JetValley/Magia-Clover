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

    public static final RegistryObject<SoundEvent> GIRASOL_GROW = reg("girasol_grow");
    public static final RegistryObject<SoundEvent> GIRASOL_CHARGE = reg("girasol_charge");
    public static final RegistryObject<SoundEvent> GIRASOL_BEAM = reg("girasol_beam");
    public static final RegistryObject<SoundEvent> GIRASOL_POWERDOWN = reg("girasol_powerdown");
    public static final RegistryObject<SoundEvent> NOCHE_WINGS = reg("noche_wings");
    public static final RegistryObject<SoundEvent> NOCHE_IMPACT = reg("noche_impact");
    public static final RegistryObject<SoundEvent> CANON_SHOT = reg("canon_shot");
    public static final RegistryObject<SoundEvent> LATIGO_WHIP = reg("latigo_whip");
    public static final RegistryObject<SoundEvent> DIONEA_BITE = reg("dionea_bite");
    public static final RegistryObject<SoundEvent> OJO_DIVE = reg("ojo_dive");
    public static final RegistryObject<SoundEvent> CESTA_BLOOM = reg("cesta_bloom");
    public static final RegistryObject<SoundEvent> GS_BOOM = reg("gs_boom");
    public static final RegistryObject<SoundEvent> GS_ZAP = reg("gs_zap");
    public static final RegistryObject<SoundEvent> GS_CHARGE = reg("gs_charge");
    public static final RegistryObject<SoundEvent> GS_CHARGE_LOOP = reg("gs_charge_loop");
    public static final RegistryObject<SoundEvent> GS_THEME = reg("gs_theme");
    public static final RegistryObject<SoundEvent> AURELIO_RISE = reg("aurelio_rise");

    private ModSounds() {
    }
}
