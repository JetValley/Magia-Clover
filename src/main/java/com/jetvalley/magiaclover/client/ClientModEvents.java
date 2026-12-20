package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.registry.ModItems;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import com.jetvalley.magiaclover.client.render.GrimoireLayer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Registro del lado cliente: teclas, barra de maná y propiedad visual del grimorio. */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    public static final String CATEGORY = "key.categories.magiaclover";

    public static final KeyMapping OPEN = new KeyMapping("key.magiaclover.open",
            InputConstants.KEY_G, CATEGORY);
    public static final KeyMapping DRAW = new KeyMapping("key.magiaclover.draw",
            InputConstants.KEY_C, CATEGORY);
    public static final KeyMapping CAST = new KeyMapping("key.magiaclover.cast",
            InputConstants.KEY_R, CATEGORY);
    public static final KeyMapping NEXT = new KeyMapping("key.magiaclover.next",
            InputConstants.KEY_X, CATEGORY);
    public static final KeyMapping PREV = new KeyMapping("key.magiaclover.prev",
            InputConstants.KEY_Z, CATEGORY);

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN);
        event.register(DRAW);
        event.register(CAST);
        event.register(NEXT);
        event.register(PREV);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("magia_mana", (gui, graphics, partialTick, width, height) ->
                ManaOverlay.render(graphics, width, height));
        event.registerAboveAll("magia_title", (gui, graphics, partialTick, width, height) ->
                UltimateTitle.render(graphics, partialTick, width, height));
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.GRIMOIRE.get(),
                new ResourceLocation(MagiaClover.MODID, "book"),
                (stack, level, entity, seed) -> {
                    CompoundTag tag = stack.getTag();
                    return tag == null ? 0.0f : (float) tag.getInt("book");
                }));
        event.enqueueWork(() -> ItemProperties.register(ModItems.GRIMOIRE.get(),
                new ResourceLocation(MagiaClover.MODID, "leaves"),
                (stack, level, entity, seed) -> {
                    CompoundTag tag = stack.getTag();
                    return tag == null ? 0.0f : (float) tag.getInt("leaves");
                }));
    }

    @SubscribeEvent
    public static void registerLayerDefs(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(com.jetvalley.magiaclover.client.render.GrimoireBookModel.LAYER,
                com.jetvalley.magiaclover.client.render.GrimoireBookModel::createLayer);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new GrimoireLayer(renderer));
                renderer.addLayer(new com.jetvalley.magiaclover.client.render.SpellPropsLayer(renderer));
            }
        }
    }

    private ClientModEvents() {
    }
}
