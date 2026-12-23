package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;
import java.util.function.Supplier;

/** Servidor a cliente: estado de la Forma Heian de un jugador (0 = nada, 1 = transformándose, 2 = forma completa). */
public class KingFormPacket {
    public final UUID id;
    public final int state;

    public KingFormPacket(UUID id, int state) {
        this.id = id;
        this.state = state;
    }

    public KingFormPacket(FriendlyByteBuf buf) {
        this(buf.readUUID(), buf.readByte());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(id);
        buf.writeByte(state);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.kingForm(this));
    }

    public static void send(ServerPlayer p, int state) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new KingFormPacket(p.getUUID(), state));
    }
}
