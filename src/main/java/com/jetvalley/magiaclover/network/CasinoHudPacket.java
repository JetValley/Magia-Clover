package com.jetvalley.magiaclover.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

/** Servidor a cliente: fichas compartidas, meta de la zona y zona actual (se muestra arriba mientras estás en el casino). */
public class CasinoHudPacket {
    public final int chips, goal, zone, base;

    public CasinoHudPacket(int chips, int goal, int zone, int base) {
        this.chips = chips;
        this.goal = goal;
        this.zone = zone;
        this.base = base;
    }

    public CasinoHudPacket(FriendlyByteBuf buf) {
        chips = buf.readVarInt();
        goal = buf.readVarInt();
        zone = buf.readByte();
        base = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(chips);
        buf.writeVarInt(goal);
        buf.writeByte(zone);
        buf.writeVarInt(base);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.jetvalley.magiaclover.client.ClientHooks.casinoHud(this));
    }

    public void sendTo(ServerPlayer sp) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), this);
    }
}
