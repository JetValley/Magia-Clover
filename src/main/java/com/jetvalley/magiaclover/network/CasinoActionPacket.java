package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.world.CasinoManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente a servidor: acción en una mesa del casino (apostar, pedir, plantarse, doblar, girar, cerrar). */
public class CasinoActionPacket {
    public static final int BET = 0, HIT = 1, STAND = 2, DOUBLE = 3, NEXT = 4, SPIN = 5, CLOSE = 6;

    public final int dealer, action, arg;
    public final int[] list;

    public CasinoActionPacket(int dealer, int action, int arg, int[] list) {
        this.dealer = dealer;
        this.action = action;
        this.arg = arg;
        this.list = list;
    }

    public CasinoActionPacket(FriendlyByteBuf buf) {
        dealer = buf.readVarInt();
        action = buf.readByte();
        arg = buf.readVarInt();
        list = buf.readVarIntArray(64);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(dealer);
        buf.writeByte(action);
        buf.writeVarInt(arg);
        buf.writeVarIntArray(list);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp != null) {
            CasinoManager.onAction(sp, this);
        }
    }
}
