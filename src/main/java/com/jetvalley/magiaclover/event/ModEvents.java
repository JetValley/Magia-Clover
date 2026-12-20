package com.jetvalley.magiaclover.event;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Eventos del bus del mod (registro). */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEvents {
    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(PlayerMagic.class);
    }

    private ModEvents() {
    }
}
