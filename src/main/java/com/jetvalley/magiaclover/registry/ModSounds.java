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
    public static final RegistryObject<SoundEvent> CASA_COIN = reg("casa_coin");
    public static final RegistryObject<SoundEvent> CASA_COIN_RAIN = reg("casa_coin_rain");
    public static final RegistryObject<SoundEvent> CASA_SLOT_SPIN = reg("casa_slot_spin");
    public static final RegistryObject<SoundEvent> CASA_SLOT_WIN = reg("casa_slot_win");
    public static final RegistryObject<SoundEvent> CASA_JACKPOT = reg("casa_jackpot");
    public static final RegistryObject<SoundEvent> CASA_TICK = reg("casa_tick");
    public static final RegistryObject<SoundEvent> CASA_BALL = reg("casa_ball");
    public static final RegistryObject<SoundEvent> CASA_RATTLE = reg("casa_rattle");
    public static final RegistryObject<SoundEvent> CASA_THUD = reg("casa_thud");
    public static final RegistryObject<SoundEvent> CASA_WHOOSH = reg("casa_whoosh");
    public static final RegistryObject<SoundEvent> CASA_CANNON = reg("casa_cannon");
    public static final RegistryObject<SoundEvent> CASA_BELL = reg("casa_bell");
    public static final RegistryObject<SoundEvent> CASA_BOOM = reg("casa_boom");
    public static final RegistryObject<SoundEvent> CASA_CARD = reg("casa_card");
    public static final RegistryObject<SoundEvent> CASA_ALARM = reg("casa_alarm");
    public static final RegistryObject<SoundEvent> CASA_DRUMROLL = reg("casa_drumroll");
    public static final RegistryObject<SoundEvent> CASA_STING = reg("casa_sting");
    public static final RegistryObject<SoundEvent> CASA_MUSIC = reg("casa_music");

    private ModSounds() {
    }
}
