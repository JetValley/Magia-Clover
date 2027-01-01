package com.jetvalley.magiaclover.event;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.command.MagiaCommand;
import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.magic.BookVisuals;
import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.ZoneManager;
import com.jetvalley.magiaclover.magic.spells.CrowSpells;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

/** Eventos del bus de Forge (juego). */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID)
public final class CommonEvents {
    /** Un grimorio de 4 hojas potencia los hechizos normales (las ultimates tienen su propio daño). */
    @SubscribeEvent
    public static void fourLeafBoost(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        var src = event.getSource();
        if (src.is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC) && src.getEntity() instanceof ServerPlayer sp
                && event.getAmount() <= 25.0f && MagicCapability.of(sp).leaves >= 4) {
            event.setAmount(event.getAmount() * 1.2f);
        }
    }

    @SubscribeEvent
    public static void fingerEaten(net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer sp && event.getItem().is(com.jetvalley.magiaclover.registry.ModItems.RULER_FINGER.get())) {
            com.jetvalley.magiaclover.magic.MagicManager.eatFinger(sp);
        }
    }

    @SubscribeEvent
    public static void attachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            if (!event.getObject().getCapability(MagicCapability.CAP).isPresent()) {
                event.addCapability(new ResourceLocation(MagiaClover.MODID, "magic"), new MagicCapability.Provider());
            }
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        PlayerMagic old = MagicCapability.of(event.getOriginal());
        PlayerMagic fresh = MagicCapability.of(event.getEntity());
        fresh.copyFrom(old);
        // el grupo se guarda en los datos persistentes del jugador: sin esto se perdía al morir y los aliados volvían a hacerse daño
        for (String k : new String[]{"magiaclover_party", "magiaclover_party_leader"}) {
            net.minecraft.nbt.CompoundTag from = event.getOriginal().getPersistentData();
            if (from.contains(k)) {
                net.minecraft.nbt.Tag t = from.get(k);
                if (t != null) {
                    event.getEntity().getPersistentData().put(k, t.copy());
                }
            }
        }
        if (event.isWasDeath()) {
            fresh.mana = fresh.maxMana();
        }
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MagicManager.checkQuestStart(player);
            MagicManager.sync(player);
            com.jetvalley.magiaclover.magic.Party.sync(player);
            var ow = player.server.overworld();
            var td = com.jetvalley.magiaclover.world.TowerData.get(ow);
            com.jetvalley.magiaclover.network.ModNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player),
                    new com.jetvalley.magiaclover.network.TowerSyncPacket(td.built, td.center, td.floorY));
        }
    }

    @SubscribeEvent
    public static void onServerStarted(net.minecraftforge.event.server.ServerStartedEvent event) {
        var ow = event.getServer().overworld();
        var td = com.jetvalley.magiaclover.world.TowerData.get(ow);
        if (!td.built) {
            com.jetvalley.magiaclover.world.TowerBuilder.buildNearSpawn(ow, td);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BookVisuals.forget(player);
            if (com.jetvalley.magiaclover.magic.Party.idOf(player) != null) {
                // los demás miembros dejan de ver a quien se desconecta como aliado conectado (se vuelve a enviar al volver)
                for (ServerPlayer m : com.jetvalley.magiaclover.magic.Party.onlineMembers(player)) {
                    if (m != player) {
                        com.jetvalley.magiaclover.magic.Party.sync(m);
                        break;
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            BookVisuals.sendCurrent(target, viewer);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MagicManager.sync(player);
            com.jetvalley.magiaclover.magic.Party.sync(player);
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MagicManager.sync(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (player.tickCount % 5 == 0) {
            BookVisuals.tick(player);
        }
        if (player.tickCount % 10 != 0) {
            return;
        }
        if (player.tickCount % 40 == 0) {
            var inv = player.getInventory();
            for (com.jetvalley.magiaclover.item.DungeonSet ds : com.jetvalley.magiaclover.item.DungeonSet.values()) {
                boolean full = true;
                for (int i = 0; i < 4; i++) {
                    net.minecraft.world.item.ItemStack worn = player.getItemBySlot(com.jetvalley.magiaclover.item.DungeonSet.SLOTS[i]);
                    if (!(worn.getItem() instanceof com.jetvalley.magiaclover.item.DungeonArmorItem da) || da.set != ds) {
                        full = false;
                        break;
                    }
                }
                if (full) {
                    for (var b : ds.bonus) {
                        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(b.effect(), b.effect() == net.minecraft.world.effect.MobEffects.NIGHT_VISION ? 260 : 100, b.amp(), true, false, true));
                    }
                }
            }
            if (inv.contains(new net.minecraft.world.item.ItemStack(com.jetvalley.magiaclover.registry.ModItems.YGGRA_SEED.get()))) {
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 100, 0, true, false, true));
            }
            if (inv.contains(new net.minecraft.world.item.ItemStack(com.jetvalley.magiaclover.registry.ModItems.KAIROS_SPARK.get()))) {
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 100, 1, true, false, true));
            }
            if (inv.contains(new net.minecraft.world.item.ItemStack(com.jetvalley.magiaclover.registry.ModItems.NOXAEL_EYE.get()))) {
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 260, 0, true, false, true));
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 100, 0, true, false, true));
            }
            if (inv.contains(new net.minecraft.world.item.ItemStack(com.jetvalley.magiaclover.registry.ModItems.MAMMON_CHIP.get()))) {
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.LUCK, 100, 1, true, false, true));
            }
            if (inv.contains(new net.minecraft.world.item.ItemStack(com.jetvalley.magiaclover.registry.ModItems.MORVATH_PLUME.get()))) {
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 100, 0, true, false, true));
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 100, 0, true, false, true));
            }
        }
        PlayerMagic magic = MagicCapability.of(player);
        if (!magic.hasBook()) {
            return;
        }
        float max = magic.maxMana();
        if (magic.mana < max) {
            float rate = 0.012f;
            if (player.getInventory().contains(new net.minecraft.world.item.ItemStack(com.jetvalley.magiaclover.registry.ModItems.BOOKMARK.get()))) {
                rate *= 1.25f;
            }
            if (com.jetvalley.magiaclover.magic.king.KingForm.has(player.getUUID())) {
                rate *= 0.5f;
            }
            if (player.level().getBiome(player.blockPosition()).is(com.jetvalley.magiaclover.world.ArcaneForest.BIOME)) {
                rate *= 1.5f;   // el Bosque Arcano rebosa de maná
            }
            magic.mana = Math.min(max, magic.mana + max * rate);
            MagicManager.sync(player);
        }
    }

    /** Con un hacha, el tronco arcano se desbasta. */
    @SubscribeEvent
    public static void onToolUse(net.minecraftforge.event.level.BlockEvent.BlockToolModificationEvent event) {
        if (event.getToolAction() == net.minecraftforge.common.ToolActions.AXE_STRIP
                && event.getState().is(com.jetvalley.magiaclover.registry.ModBlocks.ARCANE_LOG.get())) {
            event.setFinalState(com.jetvalley.magiaclover.registry.ModBlocks.ARCANE_LOG_STRIPPED.get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, event.getState().getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS)));
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (target instanceof Player || target == player) {
            return;
        }
        float amount = Math.min(event.getAmount(), target.getHealth());
        PlayerMagic magic = MagicCapability.of(player);
        if (magic.book == BookType.CUERVOS.id && CrowSpells.isTracked(target, target.level().getGameTime())) {
            amount *= 2.0f;
        }
        MagicManager.addCharge(player, amount * MagicManager.CHARGE_PER_DAMAGE);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level() instanceof ServerLevel level) {
            CrowSpells.onDeath(dead, level);
        }
        if (event.getSource().getEntity() instanceof ServerPlayer killer && !(dead instanceof Player)) {
            MagicManager.addCharge(killer, MagicManager.CHARGE_PER_KILL);
            var km = MagicCapability.of(killer);
            if (km.questStage == 1 && dead instanceof com.jetvalley.magiaclover.entity.CurseEntity
                    && km.book == com.jetvalley.magiaclover.magic.BookType.REY_MALDITO.id) {
                MagicManager.questProgress(killer, 0);
            }
            if (km.questStage == 1 && km.drawn) {
                MagicManager.questProgress(killer, 1);
                if (km.book == com.jetvalley.magiaclover.magic.BookType.CUERVOS.id && killer.level().isNight()) {
                    MagicManager.questProgress(killer, 0);
                }
            }
        }
    }

    /** Misión de Plantas: sembrar flores a mano. */
    @SubscribeEvent
    public static void onFlowerPlaced(net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp && event.getPlacedBlock().is(net.minecraft.tags.BlockTags.FLOWERS)) {
            var m = MagicCapability.of(sp);
            if (m.questStage == 1 && m.book == com.jetvalley.magiaclover.magic.BookType.PLANTAS.id) {
                MagicManager.questProgress(sp, 0);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ZoneManager.tick();
            com.jetvalley.magiaclover.world.TowerBuilder.guardianTick(event.getServer());
            com.jetvalley.magiaclover.world.DungeonManager.tick(event.getServer());
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        try {
            com.jetvalley.magiaclover.magic.spells.CasaUltimate.abortAll();
        } catch (RuntimeException ignored) {
            // si algo falla al cerrar, el regreso se resuelve al volver a entrar (onLogin)
        }
        ZoneManager.clear();
        CrowSpells.clearRuntimeData();
        MagicManager.clearRuntimeData();
    }

    /** Los miembros de un mismo grupo no se hacen daño (golpes, flechas ni hechizos). */
    @SubscribeEvent
    public static void onPartyFriendlyFire(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.player.Player victim
                && event.getSource().getEntity() instanceof net.minecraft.world.entity.player.Player attacker
                && attacker != victim && com.jetvalley.magiaclover.magic.Party.friendly(attacker, victim)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        MagiaCommand.register(event.getDispatcher());
        com.jetvalley.magiaclover.command.PartyCommand.register(event.getDispatcher());
    }

    private CommonEvents() {
    }
}
