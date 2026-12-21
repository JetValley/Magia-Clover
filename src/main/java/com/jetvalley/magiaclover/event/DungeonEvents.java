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

    /** En las mazmorras no se muere: el golpe mortal activa la expulsión "No eres digno". */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onLethal(net.minecraftforge.event.entity.living.LivingDamageEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp && inDungeon(sp.level()) && !sp.isCreative() && !sp.isSpectator()) {
            if (DungeonManager.isExpelling(sp)) {
                event.setCanceled(true);
            } else if (sp.getHealth() + sp.getAbsorptionAmount() - event.getAmount() <= 0) {
                event.setCanceled(true);
                DungeonManager.beginExpel(sp);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(net.minecraftforge.event.TickEvent.PlayerTickEvent event) {
        if (event.phase == net.minecraftforge.event.TickEvent.Phase.END && event.player instanceof net.minecraft.server.level.ServerPlayer sp) {
            DungeonManager.tickExpel(sp);
            if (sp.getVehicle() instanceof com.jetvalley.magiaclover.entity.BroomEntity && !DungeonManager.broomsAllowed(sp)) {
                sp.stopRiding();
                sp.displayClientMessage(net.minecraft.network.chat.Component.literal("Las escobas no vuelan en este lugar."), true);
            }
        }
    }

    private DungeonEvents() {
    }
}
