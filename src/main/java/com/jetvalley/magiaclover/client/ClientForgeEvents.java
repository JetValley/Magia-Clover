package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.ClientMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.jetvalley.magiaclover.network.CastPacket;
import com.jetvalley.magiaclover.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import com.jetvalley.magiaclover.client.render.AltarAnimations;
import com.jetvalley.magiaclover.client.render.FirstPersonBook;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Teclas del jugador durante el juego. */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID, value = Dist.CLIENT)
public final class ClientForgeEvents {
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        AltarAnimations.tick();
        ClientBooks.tick();
        com.jetvalley.magiaclover.client.render.MagicCircles.tick();
        com.jetvalley.magiaclover.client.render.SunflowerFx.tick();
        com.jetvalley.magiaclover.client.render.SpellFx.tick();
        com.jetvalley.magiaclover.client.render.PlayerAnims.tick();
        if (mc.player == null) {
            return;
        }

        while (ClientModEvents.OPEN.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(new GrimoireScreen());
            }
        }
        while (ClientModEvents.NEXT.consumeClick()) {
            SpellDef before = ClientMagic.selected();
            ClientMagic.selectedIndex++;
            ClientBooks.startFlip(mc.player.getUUID(), before == null ? null : before.id);
            announceSelected(mc);
        }
        while (ClientModEvents.PREV.consumeClick()) {
            SpellDef before = ClientMagic.selected();
            ClientMagic.selectedIndex--;
            ClientBooks.startFlip(mc.player.getUUID(), before == null ? null : before.id);
            announceSelected(mc);
        }
        while (ClientModEvents.CAST.consumeClick()) {
            if (mc.screen == null) {
                SpellDef selected = ClientMagic.selected();
                if (selected != null) {
                    ModNetwork.CHANNEL.sendToServer(new CastPacket(selected.id));
                } else {
                    mc.player.displayClientMessage(
                            Component.literal("No tienes hechizos listos. Abre tu grimorio con G."), true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            AltarAnimations.render(event.getPoseStack(),
                    Minecraft.getInstance().renderBuffers().bufferSource(),
                    event.getCamera().getPosition(), event.getPartialTick());
        }
    }

    @SubscribeEvent
    public static void onRenderFx(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            com.jetvalley.magiaclover.client.render.MagicCircles.render(event.getPoseStack(),
                    Minecraft.getInstance().renderBuffers().bufferSource(),
                    event.getCamera().getPosition(), event.getPartialTick());
            com.jetvalley.magiaclover.client.render.SpellFx.render(event.getPoseStack(),
                    Minecraft.getInstance().renderBuffers().bufferSource(),
                    event.getCamera().getPosition(), event.getPartialTick());
            com.jetvalley.magiaclover.client.render.SunflowerFx.render(event.getPoseStack(),
                    Minecraft.getInstance().renderBuffers().bufferSource(),
                    event.getCamera().getPosition(), event.getPartialTick());
        }
    }

    @SubscribeEvent
    public static void onLivingPre(net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> event) {
        com.jetvalley.magiaclover.client.render.PlayerAnims.pre(event);
    }

    @SubscribeEvent
    public static void onLivingPost(net.minecraftforge.client.event.RenderLivingEvent.Post<?, ?> event) {
        com.jetvalley.magiaclover.client.render.PlayerAnims.post(event);
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        FirstPersonBook.render(event);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientBooks.clear();
        AltarAnimations.clear();
        com.jetvalley.magiaclover.client.render.MagicCircles.clear();
        com.jetvalley.magiaclover.client.render.SunflowerFx.clear();
        com.jetvalley.magiaclover.client.render.SpellFx.clear();
    }

    private static void announceSelected(Minecraft mc) {
        SpellDef selected = ClientMagic.selected();
        if (selected != null && mc.player != null) {
            mc.player.displayClientMessage(selected.name(), true);
        }
    }

    private ClientForgeEvents() {
    }
}
