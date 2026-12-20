package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** Servidor a cliente: quiénes son tus aliados (para marcarlos con un símbolo sobre su nombre). */
public class PartySyncPacket {
    public final List<UUID> members;

    public PartySyncPacket(List<UUID> members) {
        this.members = members;
    }

    public PartySyncPacket(FriendlyByteBuf b) {
        int n = b.readVarInt();
        this.members = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            members.add(b.readUUID());
        }
    }

    public void encode(FriendlyByteBuf b) {
        b.writeVarInt(members.size());
        for (UUID id : members) {
            b.writeUUID(id);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.partySync(this));
    }
}
