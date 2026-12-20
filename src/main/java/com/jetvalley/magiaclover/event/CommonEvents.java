package com.jetvalley.magiaclover.event;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.command.MagiaCommand;
import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.ZoneManager;
import com.jetvalley.magiaclover.magic.spells.CrowSpells;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

/** Eventos del bus de Forge (juego). */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID)
public final class CommonEvents {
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
        if (event.isWasDeath()) {
            fresh.mana = fresh.maxMana();
        }
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MagicManager.sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MagicManager.sync(player);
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
        if (!(event.player instanceof ServerPlayer player) || player.tickCount % 10 != 0) {
            return;
        }
        PlayerMagic magic = MagicCapability.of(player);
        if (!magic.hasBook()) {
            return;
        }
        float max = magic.maxMana();
        if (magic.mana < max) {
            magic.mana = Math.min(max, magic.mana + max * 0.012f);
            MagicManager.sync(player);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ZoneManager.tick();
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ZoneManager.clear();
        CrowSpells.clearRuntimeData();
        MagicManager.clearRuntimeData();
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        MagiaCommand.register(event.getDispatcher());
    }

    private CommonEvents() {
    }
}
