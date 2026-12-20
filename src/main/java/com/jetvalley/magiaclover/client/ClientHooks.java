package com.jetvalley.magiaclover.client;

import net.minecraft.client.Minecraft;

public final class ClientHooks {
    public static void startAltarAnimation(com.jetvalley.magiaclover.network.AltarAnimPacket packet) {
        com.jetvalley.magiaclover.client.render.AltarAnimations.start(packet);
    }

    public static void setPublicBook(com.jetvalley.magiaclover.network.PublicBookPacket packet) {
        ClientBooks.set(packet);
    }

    public static void circles(com.jetvalley.magiaclover.network.CircleFxPacket packet) {
        com.jetvalley.magiaclover.client.render.MagicCircles.spawn(packet);
    }

    public static void anim(com.jetvalley.magiaclover.network.SpellAnimPacket packet) {
        com.jetvalley.magiaclover.client.render.PlayerAnims.start(packet.entityId, packet.anim);
    }

    public static void spellFx(com.jetvalley.magiaclover.network.SpellFxPacket packet) {
        com.jetvalley.magiaclover.client.render.SpellFx.spawn(packet);
    }

    public static void sunflower(com.jetvalley.magiaclover.network.SunflowerFxPacket packet) {
        com.jetvalley.magiaclover.client.render.SunflowerFx.spawn(packet);
    }

    public static void sunflowerAim(com.jetvalley.magiaclover.network.SunflowerAimPacket packet) {
        com.jetvalley.magiaclover.client.render.SunflowerFx.aim(packet);
    }

    public static void openGrimoire() {
        Minecraft.getInstance().setScreen(new GrimoireScreen());
    }

    private ClientHooks() {
    }
}
