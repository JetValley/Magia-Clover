package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.client.ClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** Servidor a cliente: arranca la animación del altar (libros que salen de los estantes y bajan hacia el jugador). */
public class AltarAnimPacket {
    public final BlockPos altar;
    public final UUID player;
    public final int book;
    public final int leaves;
    public final long seed;
    public final List<BlockPos> shelves;

    public AltarAnimPacket(BlockPos altar, UUID player, int book, int leaves, long seed, List<BlockPos> shelves) {
        this.altar = altar;
        this.player = player;
        this.book = book;
        this.leaves = leaves;
        this.seed = seed;
        this.shelves = shelves;
    }

    public AltarAnimPacket(FriendlyByteBuf buf) {
        this.altar = buf.readBlockPos();
        this.player = buf.readUUID();
        this.book = buf.readVarInt();
        this.leaves = buf.readVarInt();
        this.seed = buf.readLong();
        int n = buf.readVarInt();
        this.shelves = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            shelves.add(buf.readBlockPos());
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(altar);
        buf.writeUUID(player);
        buf.writeVarInt(book);
        buf.writeVarInt(leaves);
        buf.writeLong(seed);
        buf.writeVarInt(shelves.size());
        for (BlockPos pos : shelves) {
            buf.writeBlockPos(pos);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.startAltarAnimation(this));
    }
}
