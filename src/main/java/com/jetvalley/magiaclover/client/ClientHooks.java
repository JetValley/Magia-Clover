package com.jetvalley.magiaclover.client;

import net.minecraft.client.Minecraft;

public final class ClientHooks {
    public static void startAltarAnimation(com.jetvalley.magiaclover.network.AltarAnimPacket packet) {
        com.jetvalley.magiaclover.client.render.AltarAnimations.start(packet);
    }

    public static void camera(com.jetvalley.magiaclover.network.CameraPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        net.minecraft.world.entity.Entity e = p.entityId < 0 ? mc.player : mc.level.getEntity(p.entityId);
        mc.setCameraEntity(e != null ? e : mc.player);
    }

    public static void dialogue(com.jetvalley.magiaclover.network.DialoguePacket p) {
        Minecraft.getInstance().setScreen(new DialogueScreen(p.topic, p.lines));
    }

    public static void openCompass(int current) {
        Minecraft.getInstance().setScreen(new CompassScreen(current));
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
        if (packet.id.startsWith("gs_")) {
            com.jetvalley.magiaclover.client.render.GodspeedFx.spawn(packet);
            return;
        }
        com.jetvalley.magiaclover.client.render.SpellFx.spawn(packet);
    }

    public static void gambitFx(com.jetvalley.magiaclover.network.GambitFxPacket packet) {
        com.jetvalley.magiaclover.client.render.GambitFx.spawn(packet);
    }

    public static void casinoState(com.jetvalley.magiaclover.network.CasinoStatePacket p) {
        com.jetvalley.magiaclover.client.CasinoScreen.onState(p);
    }

    public static void casinoHud(com.jetvalley.magiaclover.network.CasinoHudPacket p) {
        com.jetvalley.magiaclover.client.CasinoClient.hud(p);
    }

    public static void kingFx(com.jetvalley.magiaclover.network.KingFxPacket packet) {
        com.jetvalley.magiaclover.client.render.KingFx.spawn(packet);
    }

    public static void shinFx(com.jetvalley.magiaclover.network.ShinFxPacket packet) {
        com.jetvalley.magiaclover.client.render.ShinFx.spawn(packet);
    }

    public static void kingForm(com.jetvalley.magiaclover.network.KingFormPacket packet) {
        com.jetvalley.magiaclover.client.render.KingFx.form(packet);
    }

    public static void sunflower(com.jetvalley.magiaclover.network.SunflowerFxPacket packet) {
        com.jetvalley.magiaclover.client.render.SunflowerFx.spawn(packet);
    }

    /** Aliados del grupo del jugador local (se marcan sobre su nombre). */
    public static final java.util.Set<java.util.UUID> ALLIES = new java.util.HashSet<>();

    public static void partySync(com.jetvalley.magiaclover.network.PartySyncPacket packet) {
        ALLIES.clear();
        ALLIES.addAll(packet.members);
    }

    public static void towerSync(com.jetvalley.magiaclover.network.TowerSyncPacket packet) {
        com.jetvalley.magiaclover.client.render.TowerBooks.sync(packet);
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
