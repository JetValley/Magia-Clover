package com.jetvalley.magiaclover.event;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.world.DungeonManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** En la dimensión de mazmorras no se rompe ni se coloca nada (salvo creativo) y no hay escapes con perlas. */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID)
public final class DungeonEvents {
    private static boolean inDungeon(Object level) {
        return level instanceof ServerLevel sl && DungeonManager.isDungeonDim(sl.dimension());
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (inDungeon(event.getLevel()) && !event.getPlayer().isCreative()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (inDungeon(event.getLevel()) && !(event.getEntity() instanceof net.minecraft.world.entity.player.Player p && p.isCreative())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (inDungeon(event.getLevel())) {
            event.getAffectedBlocks().clear();
        }
    }

    @SubscribeEvent
    public static void onPearl(EntityTeleportEvent.EnderPearl event) {
        if (inDungeon(event.getEntity().level())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onChorus(EntityTeleportEvent.ChorusFruit event) {
        if (inDungeon(event.getEntity().level())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onNaturalSpawn(net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn event) {
        var t = event.getSpawnType();
        if (inDungeon(event.getLevel().getLevel()) && (t == net.minecraft.world.entity.MobSpawnType.NATURAL || t == net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION || t == net.minecraft.world.entity.MobSpawnType.REINFORCEMENT || t == net.minecraft.world.entity.MobSpawnType.PATROL)) {
            event.setSpawnCancelled(true);
        }
    }

    private DungeonEvents() {
    }
}
