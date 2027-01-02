package com.jetvalley.magiaclover.event;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Eventos del bus del mod (registro). */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEvents {
    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(PlayerMagic.class);
    }

    @SubscribeEvent
    public static void spawnPlacements(net.minecraftforge.event.entity.SpawnPlacementRegisterEvent event) {
        // los magos errantes salen de día o de noche en la superficie del mundo exterior, y de forma rara
        event.register(com.jetvalley.magiaclover.registry.ModEntities.MAGE.get(), net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (ty, lv, reason, pos, rnd) -> lv.getLevel().dimension() == net.minecraft.world.level.Level.OVERWORLD
                        && lv.canSeeSky(pos) && rnd.nextInt(3) == 0,
                net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE);
        for (var s : com.jetvalley.magiaclover.entity.CurseEntity.Species.values()) {
            for (var t : com.jetvalley.magiaclover.entity.CurseEntity.Tier.values()) {
                var type = com.jetvalley.magiaclover.registry.ModEntities.CURSES.get(com.jetvalley.magiaclover.registry.ModEntities.curseName(s, t)).get();
                event.register(type, net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
                        net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        (ty, lv, reason, pos, rnd) -> net.minecraft.world.entity.monster.Monster.checkMonsterSpawnRules(
                                (net.minecraft.world.entity.EntityType) ty, lv, reason, pos, rnd),
                        net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.OR);
            }
        }
    }

    @SubscribeEvent
    public static void attributes(net.minecraftforge.event.entity.EntityAttributeCreationEvent event) {
        for (var s : com.jetvalley.magiaclover.entity.CurseEntity.Species.values()) {
            for (var t : com.jetvalley.magiaclover.entity.CurseEntity.Tier.values()) {
                event.put(com.jetvalley.magiaclover.registry.ModEntities.CURSES.get(com.jetvalley.magiaclover.registry.ModEntities.curseName(s, t)).get(),
                        com.jetvalley.magiaclover.entity.CurseEntity.attributes(s, t).build());
            }
        }
        for (var k : com.jetvalley.magiaclover.entity.ShinBossEntity.Kind.values()) {
            event.put(com.jetvalley.magiaclover.registry.ModEntities.SHIN.get(k).get(), com.jetvalley.magiaclover.entity.ShinBossEntity.attributes(k).build());
        }
        event.put(com.jetvalley.magiaclover.registry.ModEntities.MAMMON.get(), com.jetvalley.magiaclover.entity.CasinoBossEntity.attributes().build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.ILHARA.get(), com.jetvalley.magiaclover.entity.IlharaEntity.attributes().build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.MERCHANT.get(), com.jetvalley.magiaclover.entity.ArcaneMerchantEntity.attributes().build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.BROOMWRIGHT.get(), com.jetvalley.magiaclover.entity.ArcaneMerchantEntity.attributes().build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.MAGE.get(), com.jetvalley.magiaclover.entity.MageEntity.attributes().build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.CROUPIER.get(), com.jetvalley.magiaclover.entity.CroupierEntity.attributes().build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.CARD_SOLDIER.get(),
                com.jetvalley.magiaclover.entity.CardSoldierEntity.attributes().build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.GUARDIAN.get(),
                com.jetvalley.magiaclover.entity.GuardianEntity.attributes().build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.YGGRA.get(), com.jetvalley.magiaclover.entity.YggraEntity.attributes().build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.LEVIATAN.get(), com.jetvalley.magiaclover.entity.LeviatanEntity.attributes().build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.WATER_CLONE.get(), com.jetvalley.magiaclover.entity.WaterCloneEntity.attributes().build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.DRAGON_MAREA.get(), com.jetvalley.magiaclover.entity.DragonEntity.attributes().build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.MORVATH.get(), com.jetvalley.magiaclover.entity.MorvathEntity.attributes().build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.BROTE.get(), com.jetvalley.magiaclover.entity.DungeonMobEntity.attributes(com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.BROTE).build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.ESPORA.get(), com.jetvalley.magiaclover.entity.DungeonMobEntity.attributes(com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.ESPORA).build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.ENT_MENOR.get(), com.jetvalley.magiaclover.entity.DungeonMobEntity.attributes(com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.ENT_MENOR).build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.CUERVO.get(), com.jetvalley.magiaclover.entity.DungeonMobEntity.attributes(com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.CUERVO).build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.CULTISTA.get(), com.jetvalley.magiaclover.entity.DungeonMobEntity.attributes(com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.CULTISTA).build());
        event.put(com.jetvalley.magiaclover.registry.ModEntities.KAIROS.get(), com.jetvalley.magiaclover.entity.KairosEntity.attributes().build());
        for (var pair : new Object[][]{{com.jetvalley.magiaclover.registry.ModEntities.CHISPA, com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.CHISPA},
                {com.jetvalley.magiaclover.registry.ModEntities.CORREDOR, com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.CORREDOR},
                {com.jetvalley.magiaclover.registry.ModEntities.CENTINELA, com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.CENTINELA},
                {com.jetvalley.magiaclover.registry.ModEntities.CANGREJO, com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.CANGREJO},
                {com.jetvalley.magiaclover.registry.ModEntities.MEDUSA, com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.MEDUSA},
                {com.jetvalley.magiaclover.registry.ModEntities.TRITON, com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.TRITON}}) {
            @SuppressWarnings("unchecked")
            var reg = (net.minecraftforge.registries.RegistryObject<net.minecraft.world.entity.EntityType<com.jetvalley.magiaclover.entity.DungeonMobEntity>>) pair[0];
            event.put(reg.get(), com.jetvalley.magiaclover.entity.DungeonMobEntity.attributes((com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind) pair[1]).build());
        }
        event.put(com.jetvalley.magiaclover.registry.ModEntities.CABALLERO.get(), com.jetvalley.magiaclover.entity.DungeonMobEntity.attributes(com.jetvalley.magiaclover.entity.DungeonMobEntity.Kind.CABALLERO).build());
    }

    private ModEvents() {
    }
}
