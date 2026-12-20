package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.client.ClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor a cliente: dónde está la Torre del Mago (para dibujar los libros flotantes y la brújula). */
public class TowerSyncPacket {
    public final boolean built;
    public final BlockPos center;
    public final int floorY;

    public TowerSyncPacket(boolean built, BlockPos center, int floorY) {
        this.built = built;
        this.center = center;
        this.floorY = floorY;
    }

    public TowerSyncPacket(FriendlyByteBuf b) {
        this.built = b.readBoolean();
        this.center = b.readBlockPos();
        this.floorY = b.readVarInt();
    }

    public void encode(FriendlyByteBuf b) {
        b.writeBoolean(built);
        b.writeBlockPos(center);
        b.writeVarInt(floorY);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.towerSync(this));
    }
}
