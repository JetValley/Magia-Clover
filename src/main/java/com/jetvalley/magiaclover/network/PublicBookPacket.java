package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** Servidor a cliente: qué grimorio muestra un jugador (para dibujarlo flotando o en su funda). state: 0 nada, 1 funda, 2 desenfundado. */
public class PublicBookPacket {
    public final UUID player;
    public final int book;
    public final int leaves;
    public final int state;

    public PublicBookPacket(UUID player, int book, int leaves, int state) {
        this.player = player;
        this.book = book;
        this.leaves = leaves;
        this.state = state;
    }

    public PublicBookPacket(FriendlyByteBuf buf) {
        this.player = buf.readUUID();
        this.book = buf.readVarInt();
        this.leaves = buf.readVarInt();
        this.state = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(player);
        buf.writeVarInt(book);
        buf.writeVarInt(leaves);
        buf.writeVarInt(state);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.setPublicBook(this));
    }
}
