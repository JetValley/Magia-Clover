package com.jetvalley.magiaclover;

import com.jetvalley.magiaclover.network.ModNetwork;
import com.jetvalley.magiaclover.registry.ModBlocks;
import com.jetvalley.magiaclover.registry.ModItems;
import com.jetvalley.magiaclover.registry.ModSounds;
import com.jetvalley.magiaclover.registry.ModTabs;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(MagiaClover.MODID)
public class MagiaClover {
    public static final String MODID = "magiaclover";

    public MagiaClover() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        com.jetvalley.magiaclover.registry.ModFluids.init();
        ModBlocks.BLOCKS.register(bus);
        com.jetvalley.magiaclover.registry.ModFluids.FLUID_TYPES.register(bus);
        com.jetvalley.magiaclover.registry.ModFluids.FLUIDS.register(bus);
        ModItems.ITEMS.register(bus);
        com.jetvalley.magiaclover.registry.ModEntities.ENTITIES.register(bus);
        ModTabs.TABS.register(bus);
        com.jetvalley.magiaclover.registry.ModStructures.TYPES.register(bus);
        com.jetvalley.magiaclover.registry.ModStructures.PIECES.register(bus);
        com.jetvalley.magiaclover.registry.ModStructures.MODIFIERS.register(bus);
        ModSounds.SOUNDS.register(bus);
        com.jetvalley.magiaclover.registry.ModEffects.EFFECTS.register(bus);
        bus.addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
        event.enqueueWork(() -> {
            // El Bosque Arcano sustituye a una parte de los bosques normales (peso 4 frente a 10 del mundo normal)
            terrablender.api.Regions.register(new com.jetvalley.magiaclover.world.ArcaneRegion(4));
        });
    }
}
