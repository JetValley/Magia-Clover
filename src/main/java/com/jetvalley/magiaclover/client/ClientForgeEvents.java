package com.jetvalley.magiaclover.client;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.ClientMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.jetvalley.magiaclover.network.CastPacket;
import com.jetvalley.magiaclover.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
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
        if (mc.player == null) {
            return;
        }

        while (ClientModEvents.OPEN.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(new GrimoireScreen());
            }
        }
        while (ClientModEvents.NEXT.consumeClick()) {
            ClientMagic.selectedIndex++;
            announceSelected(mc);
        }
        while (ClientModEvents.PREV.consumeClick()) {
            ClientMagic.selectedIndex--;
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

    private static void announceSelected(Minecraft mc) {
        SpellDef selected = ClientMagic.selected();
        if (selected != null && mc.player != null) {
            mc.player.displayClientMessage(selected.name(), true);
        }
    }

    private ClientForgeEvents() {
    }
}
