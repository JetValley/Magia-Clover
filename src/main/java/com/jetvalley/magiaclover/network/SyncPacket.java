package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.magic.ClientMagic;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor a cliente: copia completa de los datos mágicos del jugador. */
public class SyncPacket {
    private final CompoundTag tag;

    public SyncPacket(PlayerMagic magic) {
        this.tag = magic.save();
    }

    public SyncPacket(FriendlyByteBuf buf) {
        this.tag = buf.readNbt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeNbt(tag);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (tag != null) {
            ClientMagic.DATA.load(tag);
        }
    }
}
