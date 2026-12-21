package com.jetvalley.magiaclover.event;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.world.TowerBuilder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Mientras el Guardián pelea, la torre es indestructible y no se puede escapar de ella con teletransportes. */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID)
public final class TowerEvents {
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel sl && TowerBuilder.protectedAt(sl, event.getPos().getX(), event.getPos().getY(), event.getPos().getZ())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel sl && TowerBuilder.protectedAt(sl, event.getPos().getX(), event.getPos().getY(), event.getPos().getZ())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel sl) {
            event.getAffectedBlocks().removeIf(p -> TowerBuilder.protectedAt(sl, p.getX(), p.getY(), p.getZ()));
        }
    }

    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent event) {
        if (event.getEntity() instanceof Player p && p.level() instanceof ServerLevel sl
                && TowerBuilder.protectedAt(sl, p.getX(), p.getY(), p.getZ())
                && !TowerBuilder.protectedAt(sl, event.getTargetX(), event.getTargetY(), event.getTargetZ())) {
            event.setCanceled(true);
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("Un sello mágico te impide huir."), true);
        }
    }

    private TowerEvents() {
    }
}
