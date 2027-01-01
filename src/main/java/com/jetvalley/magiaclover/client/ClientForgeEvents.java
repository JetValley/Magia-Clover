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
        com.jetvalley.magiaclover.client.render.TowerBooks.tick();
        ClientBooks.tick();
        com.jetvalley.magiaclover.client.render.MagicCircles.tick();
        com.jetvalley.magiaclover.client.render.KingFx.tick();
        com.jetvalley.magiaclover.client.render.GambitFx.tick();
        com.jetvalley.magiaclover.client.render.ShinFx.tick();
        com.jetvalley.magiaclover.client.render.SunflowerFx.tick();
        com.jetvalley.magiaclover.client.render.SpellFx.tick();
        com.jetvalley.magiaclover.client.render.PlayerAnims.tick();
        com.jetvalley.magiaclover.client.render.GodspeedFx.tick();
        com.jetvalley.magiaclover.client.render.BroomAnims.tick();
        com.jetvalley.magiaclover.client.UltimateTitle.tick();
        if (mc.player == null) {
            return;
        }

        while (ClientModEvents.OPEN.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(new GrimoireScreen());
            }
        }
        while (ClientModEvents.BROOM.consumeClick()) {
            if (mc.screen == null) {
                ModNetwork.CHANNEL.sendToServer(new com.jetvalley.magiaclover.network.BroomActionPacket(0));
            }
        }
        while (ClientModEvents.BROOM_POSE.consumeClick()) {
            if (mc.screen == null) {
                ModNetwork.CHANNEL.sendToServer(new com.jetvalley.magiaclover.network.BroomActionPacket(1));
            }
        }
        while (ClientModEvents.BROOM_MENU.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(new BroomScreen());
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
        while (ClientModEvents.DRAW.consumeClick()) {
            if (mc.screen == null) {
                ModNetwork.CHANNEL.sendToServer(new com.jetvalley.magiaclover.network.DrawPacket());
            }
        }
        SpellDef sel = ClientMagic.selected();
        boolean chargeable = sel != null && com.jetvalley.magiaclover.magic.MagicManager.holdable(sel.id);
        boolean aimOnly = sel != null && ("dionea_voraz".equals(sel.id) || "rey_fuga".equals(sel.id));
        if (chargeable && mc.screen == null) {
            // R mantenida: carga hasta 30 ticks; al soltar se lanza con esa carga
            while (ClientModEvents.CAST.consumeClick()) {
                holdTicks = Math.max(holdTicks, 1);
            }
            if (ClientModEvents.CAST.isDown() && holdTicks > 0) {
                int holdMax = holdMax(sel.id);
                holdTicks = Math.min(holdMax, holdTicks + 1);
                if (holdTicks == 2 || holdTicks % 10 == 0) {
                    ModNetwork.CHANNEL.sendToServer(new com.jetvalley.magiaclover.network.HoldPacket(sel.id, true));
                }
                net.minecraft.world.phys.Vec3 aim = null;
                if (aimOnly) {
                    var hr = mc.player.pick(14.0, 1.0f, false);
                    aim = "rey_fuga".equals(sel.id) ? null : hr.getLocation();
                    mc.player.displayClientMessage(Component.literal("rey_fuga".equals(sel.id) ? "Apunta y suelta R para disparar" : "Apunta donde brotará la planta y suelta R"), true);
                } else {
                    int n = Math.round(10f * holdTicks / holdMax);
                    mc.player.displayClientMessage(Component.literal("Carga  " + "\u25AE".repeat(n) + "\u25AF".repeat(10 - n)
                            + (holdTicks >= holdMax ? "  \u00A1MAX!" : "")), true);
                }
                if (sel.book != com.jetvalley.magiaclover.magic.BookType.REY_MALDITO) {
                    com.jetvalley.magiaclover.client.render.MagicCircles.setHold(sel.book.id, holdTicks <= 3 ? 0f : holdTicks / (float) holdMax, aim);
                }
            } else if (holdTicks > 0) {
                com.jetvalley.magiaclover.client.render.MagicCircles.clearHold();
                int charge = holdTicks <= 4 ? 0 : Math.round(100f * holdTicks / holdMax(sel.id));
                ModNetwork.CHANNEL.sendToServer(new com.jetvalley.magiaclover.network.HoldPacket(sel.id, false));
                ModNetwork.CHANNEL.sendToServer(new CastPacket(sel.id, charge));
                holdTicks = 0;
            }
        } else {
            if (holdTicks > 0) {
                ModNetwork.CHANNEL.sendToServer(new com.jetvalley.magiaclover.network.HoldPacket("x", false));
            }
            holdTicks = 0;
            com.jetvalley.magiaclover.client.render.MagicCircles.clearHold();
            while (ClientModEvents.CAST.consumeClick()) {
                if (mc.screen == null) {
                    if (sel != null) {
                        ModNetwork.CHANNEL.sendToServer(new CastPacket(sel.id));
                    } else {
                        mc.player.displayClientMessage(
                                Component.literal("No tienes hechizos listos. Abre tu grimorio con G."), true);
                    }
                }
            }
        }
    }

    private static int holdTicks;
    private static final int HOLD_MAX = 30;

    private static int holdMax(String id) {
        return switch (id) {
            case "estampida_relampago" -> 70;
            case "rayo_cinetico" -> 55;
            case "rey_desmantelar" -> 20;
            case "rey_fuga" -> 600;
            default -> HOLD_MAX;
        };
    }

    /** Marca pequeña (trébol verde) delante del nombre de los aliados del grupo. */
    @SubscribeEvent
    public static void onNameTag(net.minecraftforge.client.event.RenderNameTagEvent event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.player.Player p
                && ClientHooks.ALLIES.contains(p.getUUID())) {
            event.setContent(Component.literal("\u2618 ").withStyle(net.minecraft.ChatFormatting.GREEN)
                    .append(event.getContent()));
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            AltarAnimations.render(event.getPoseStack(),
                    Minecraft.getInstance().renderBuffers().bufferSource(),
                    event.getCamera().getPosition(), event.getPartialTick());
            com.jetvalley.magiaclover.client.render.TowerBooks.render(event.getPoseStack(),
                    Minecraft.getInstance().renderBuffers().bufferSource(),
                    event.getCamera().getPosition(), event.getPartialTick());
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles event) {
        float sh = com.jetvalley.magiaclover.client.render.SunflowerFx.shake(event.getCamera().getPosition())
                + com.jetvalley.magiaclover.client.render.GodspeedFx.shake(event.getCamera().getPosition())
                + com.jetvalley.magiaclover.client.render.ShinFx.shake(event.getCamera().getPosition());
        if (sh > 0.01f) {
            java.util.Random r = new java.util.Random();
            event.setYaw(event.getYaw() + (r.nextFloat() - 0.5f) * sh * 2f);
            event.setPitch(event.getPitch() + (r.nextFloat() - 0.5f) * sh * 2f);
            event.setRoll(event.getRoll() + (r.nextFloat() - 0.5f) * sh * 1.5f);
        }
    }

    @SubscribeEvent
    public static void onRenderFx(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            com.jetvalley.magiaclover.client.render.MagicCircles.render(event.getPoseStack(),
                    com.jetvalley.magiaclover.client.render.FxRenderTypes.SOURCE,
                    event.getCamera().getPosition(), event.getPartialTick());
            com.jetvalley.magiaclover.client.render.SpellFx.render(event.getPoseStack(),
                    com.jetvalley.magiaclover.client.render.FxRenderTypes.SOURCE,
                    event.getCamera().getPosition(), event.getPartialTick());
            com.jetvalley.magiaclover.client.render.GodspeedFx.render(event.getPoseStack(),
                    com.jetvalley.magiaclover.client.render.FxRenderTypes.SOURCE,
                    event.getCamera().getPosition(), event.getPartialTick());
            com.jetvalley.magiaclover.client.render.KingFx.render(event.getPoseStack(),
                    com.jetvalley.magiaclover.client.render.FxRenderTypes.SOURCE,
                    event.getCamera().getPosition(), event.getPartialTick());
            com.jetvalley.magiaclover.client.render.GambitFx.render(event.getPoseStack(),
                    com.jetvalley.magiaclover.client.render.FxRenderTypes.SOURCE,
                    event.getCamera().getPosition(), event.getPartialTick());
            com.jetvalley.magiaclover.client.render.ShinFx.render(event.getPoseStack(),
                    com.jetvalley.magiaclover.client.render.FxRenderTypes.SOURCE,
                    event.getCamera().getPosition(), event.getPartialTick());
            com.jetvalley.magiaclover.client.render.WaterFx.render(event.getPoseStack(),
                    com.jetvalley.magiaclover.client.render.FxRenderTypes.SOURCE,
                    event.getCamera().getPosition(), event.getPartialTick());
            com.jetvalley.magiaclover.client.render.SunflowerFx.render(event.getPoseStack(),
                    com.jetvalley.magiaclover.client.render.FxRenderTypes.SOURCE,
                    event.getCamera().getPosition(), event.getPartialTick());
            com.jetvalley.magiaclover.client.render.FxRenderTypes.SOURCE.endBatch();
        }
    }

    @SubscribeEvent
    public static void onLivingPre(net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> event) {
        com.jetvalley.magiaclover.client.render.PlayerAnims.pre(event);
        com.jetvalley.magiaclover.client.render.KingFx.pre(event);
        com.jetvalley.magiaclover.client.render.GodspeedFx.pre(event);
    }

    @SubscribeEvent
    public static void onLivingPost(net.minecraftforge.client.event.RenderLivingEvent.Post<?, ?> event) {
        com.jetvalley.magiaclover.client.render.GodspeedFx.post(event);
        com.jetvalley.magiaclover.client.render.GambitFx.post(event);
        com.jetvalley.magiaclover.client.render.PlayerAnims.post(event);
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        var pl = Minecraft.getInstance().player;
        if (pl != null && pl.getVehicle() instanceof com.jetvalley.magiaclover.entity.BroomEntity b && b.isCrow() && b.mountAge(pl) >= 6) {
            event.setCanceled(true);
            return;
        }
        FirstPersonBook.render(event);
    }

    /** Al reaparecer (p. ej. tras morir dentro de la carpa) el cliente nunca recibe el aviso de fin: se descarta lo que quedó de la ultimate. */
    @SubscribeEvent
    public static void onClientRespawn(ClientPlayerNetworkEvent.Clone event) {
        com.jetvalley.magiaclover.client.render.CasaFx.onRespawn(event.getNewPlayer());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        com.jetvalley.magiaclover.client.CasaMusic.stopNow();
        ClientBooks.clear();
        com.jetvalley.magiaclover.client.render.KingFx.clear();
        com.jetvalley.magiaclover.client.render.GambitFx.clear();
        com.jetvalley.magiaclover.client.render.ShinFx.clear();
        AltarAnimations.clear();
        com.jetvalley.magiaclover.client.render.TowerBooks.clear();
        com.jetvalley.magiaclover.client.render.MagicCircles.clear();
        com.jetvalley.magiaclover.client.render.SunflowerFx.clear();
        com.jetvalley.magiaclover.client.render.SpellFx.clear();
        com.jetvalley.magiaclover.client.render.GodspeedFx.clear();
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
