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

    public static final KeyMapping BROOM = new KeyMapping("key.magiaclover.broom",
            InputConstants.KEY_V, CATEGORY);
    public static final KeyMapping BROOM_POSE = new KeyMapping("key.magiaclover.broom_pose",
            InputConstants.KEY_B, CATEGORY);
    public static final KeyMapping BROOM_MENU = new KeyMapping("key.magiaclover.broom_menu",
            InputConstants.KEY_N, CATEGORY);

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.CARD_SOLDIER.get(),
                com.jetvalley.magiaclover.client.render.CardSoldierRenderer::new);
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.BOOK_PORTAL.get(),
                com.jetvalley.magiaclover.client.render.BookPortalRenderer::new);
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.ILHARA.get(),
                com.jetvalley.magiaclover.client.render.IlharaRenderer::new);
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.GUARDIAN.get(),
                com.jetvalley.magiaclover.client.render.GuardianRenderer::new);
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.YGGRA.get(), ctx -> new com.jetvalley.magiaclover.client.render.GeoMobRenderer<>(ctx, "yggra", 1.25f, 4.0f));
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.MORVATH.get(), ctx -> new com.jetvalley.magiaclover.client.render.GeoMobRenderer<>(ctx, "morvath", 1.35f, 3.5f));
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.BROTE.get(), ctx -> new com.jetvalley.magiaclover.client.render.GeoMobRenderer<>(ctx, "brote", 1.0f, 0.5f));
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.ESPORA.get(), ctx -> new com.jetvalley.magiaclover.client.render.GeoMobRenderer<>(ctx, "espora", 1.0f, 0.4f));
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.ENT_MENOR.get(), ctx -> new com.jetvalley.magiaclover.client.render.GeoMobRenderer<>(ctx, "ent_menor", 1.0f, 1.0f));
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.CUERVO.get(), ctx -> new com.jetvalley.magiaclover.client.render.GeoMobRenderer<>(ctx, "cuervo", 1.0f, 0.3f));
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.CULTISTA.get(), ctx -> new com.jetvalley.magiaclover.client.render.GeoMobRenderer<>(ctx, "cultista", 1.0f, 0.5f));
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.KAIROS.get(), ctx -> new com.jetvalley.magiaclover.client.render.GeoMobRenderer<>(ctx, "kairos", 1.15f, 2.0f));
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.CHISPA.get(), ctx -> new com.jetvalley.magiaclover.client.render.GeoMobRenderer<>(ctx, "chispa", 1.0f, 0.4f));
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.CORREDOR.get(), ctx -> new com.jetvalley.magiaclover.client.render.GeoMobRenderer<>(ctx, "corredor", 1.0f, 0.5f));
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.CANGREJO.get(), ctx -> new com.jetvalley.magiaclover.client.render.GeoMobRenderer<>(ctx, "cangrejo", 1.0f, 0.6f));
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.MEDUSA.get(), ctx -> new com.jetvalley.magiaclover.client.render.GeoMobRenderer<>(ctx, "medusa", 1.0f, 0.4f));
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.TRITON.get(), ctx -> new com.jetvalley.magiaclover.client.render.GeoMobRenderer<>(ctx, "triton", 1.0f, 0.8f));
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.LEVIATAN.get(), ctx -> new com.jetvalley.magiaclover.client.render.GeoMobRenderer<>(ctx, "leviatan", 1.2f, 4.0f));
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.WATER_CLONE.get(), com.jetvalley.magiaclover.client.render.WaterCloneRenderer::new);
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.DRAGON_MAREA.get(), ctx -> new com.jetvalley.magiaclover.client.render.GeoMobRenderer<>(ctx, "dragon_marea", 2.0f, 8.0f));
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.CENTINELA.get(), ctx -> new com.jetvalley.magiaclover.client.render.GeoMobRenderer<>(ctx, "centinela", 1.0f, 0.8f));
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.CABALLERO.get(), ctx -> new com.jetvalley.magiaclover.client.render.GeoMobRenderer<>(ctx, "caballero", 1.0f, 0.8f));
        for (var sp : com.jetvalley.magiaclover.entity.CurseEntity.Species.values()) {
            for (var tr : com.jetvalley.magiaclover.entity.CurseEntity.Tier.values()) {
                event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.CURSES.get(
                        com.jetvalley.magiaclover.registry.ModEntities.curseName(sp, tr)).get(),
                        ctx -> new com.jetvalley.magiaclover.client.render.CurseRenderer(ctx, sp));
            }
        }
        for (var k : com.jetvalley.magiaclover.entity.ShinBossEntity.Kind.values()) {
            event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.SHIN.get(k).get(),
                    ctx -> new com.jetvalley.magiaclover.client.render.ShinRenderer(ctx, k));
        }
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.MAMMON.get(), com.jetvalley.magiaclover.client.render.MammonRenderer::new);
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.CROUPIER.get(),
                com.jetvalley.magiaclover.client.render.CroupierRenderer::new);
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.MAGE.get(),
                com.jetvalley.magiaclover.client.render.MageRenderer::new);
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.MERCHANT.get(),
                com.jetvalley.magiaclover.client.render.MerchantRenderer::new);
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.BROOMWRIGHT.get(),
                ctx -> new com.jetvalley.magiaclover.client.render.MerchantRenderer(ctx, "escobera"));
        event.registerEntityRenderer(com.jetvalley.magiaclover.registry.ModEntities.BROOM.get(),
                com.jetvalley.magiaclover.client.render.BroomRenderer::new);
    }

    @SubscribeEvent
    public static void registerCurseLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(com.jetvalley.magiaclover.client.render.MageRenderer.GEAR_LAYER,
                com.jetvalley.magiaclover.client.render.MageRenderer::createGearLayer);
        for (var k : com.jetvalley.magiaclover.entity.ShinBossEntity.Kind.values()) {
            String n = k.name().toLowerCase();
            event.registerLayerDefinition(com.jetvalley.magiaclover.client.render.ShinModel.layer(n),
                    () -> com.jetvalley.magiaclover.client.render.ShinModel.createLayer(n));
        }
        event.registerLayerDefinition(com.jetvalley.magiaclover.client.render.ShinModel.layer("mammon"),
                () -> com.jetvalley.magiaclover.client.render.ShinModel.createLayer("mammon"));
        for (var ck : com.jetvalley.magiaclover.entity.CroupierEntity.Kind.values()) {
            event.registerLayerDefinition(com.jetvalley.magiaclover.client.render.CroupierRenderer.layer(ck),
                    () -> com.jetvalley.magiaclover.client.render.ShinModel.createLayer(ck.model));
        }
        for (var sp : com.jetvalley.magiaclover.entity.CurseEntity.Species.values()) {
            String n = sp.name().toLowerCase();
            event.registerLayerDefinition(com.jetvalley.magiaclover.client.render.CurseModel.layer(n),
                    () -> com.jetvalley.magiaclover.client.render.CurseModel.createLayer(n));
        }
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN);
        event.register(DRAW);
        event.register(CAST);
        event.register(NEXT);
        event.register(PREV);
        event.register(BROOM);
        event.register(BROOM_POSE);
        event.register(BROOM_MENU);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("magia_mana", (gui, graphics, partialTick, width, height) ->
                ManaOverlay.render(graphics, width, height));
        event.registerAboveAll("magia_casino", (gui, graphics, partialTick, width, height) ->
                CasinoClient.render(graphics, width, height));
        event.registerAboveAll("magia_boss", (gui, graphics, partialTick, width, height) ->
                BossBarOverlay.render(graphics, width, height));
        event.registerAboveAll("magia_stamina", (gui, graphics, partialTick, width, height) -> {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player != null && mc.player.getVehicle() instanceof com.jetvalley.magiaclover.entity.BroomEntity b && b.pilot() == mc.player) {
                float r = Math.max(0f, Math.min(1f, b.getStamina() / b.maxStamina()));
                int w = 90;
                int x = width / 2 - w / 2;
                int y = height - 56;
                graphics.fill(x - 1, y - 1, x + w + 1, y + 5, 0xCC000000);
                int col = r > 0.3f ? 0xFF7BD66B : 0xFFE0643C;
                graphics.fill(x, y, x + (int) (w * r), y + 4, col);
                graphics.drawCenteredString(mc.font, "Aguante de vuelo", width / 2, y - 10, 0xFFE8DCC0);
            }
        });
        event.registerAboveAll("magia_casa", (gui, graphics, partialTick, width, height) ->
                CasaHud.render(graphics, width, height, partialTick));
        event.registerAboveAll("magia_title", (gui, graphics, partialTick, width, height) ->
                UltimateTitle.render(graphics, partialTick, width, height));
        event.registerAboveAll("magia_shin", (gui, graphics, partialTick, width, height) ->
                com.jetvalley.magiaclover.client.render.ShinFx.overlay(graphics, partialTick, width, height));
        event.registerAbove(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.VIGNETTE.id(), "magia_slowmo",
                (gui, graphics, partialTick, width, height) ->
                        com.jetvalley.magiaclover.client.render.GodspeedFx.overlay(graphics, partialTick, width, height));
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(com.jetvalley.magiaclover.client.render.BroomAnims::register);
        event.enqueueWork(com.jetvalley.magiaclover.client.render.SpellAnimsPA::register);
        event.enqueueWork(() -> {
            net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(com.jetvalley.magiaclover.registry.ModFluids.ACID.get(), net.minecraft.client.renderer.RenderType.translucent());
            net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(com.jetvalley.magiaclover.registry.ModFluids.ACID_FLOWING.get(), net.minecraft.client.renderer.RenderType.translucent());
        });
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
                renderer.addLayer(new com.jetvalley.magiaclover.client.render.KingFormLayer(renderer));
                renderer.addLayer(new com.jetvalley.magiaclover.client.render.SpellPropsLayer(renderer));
                renderer.addLayer(new com.jetvalley.magiaclover.client.render.MareaLayer(renderer));
            }
        }
    }

    private ClientModEvents() {
    }
}
