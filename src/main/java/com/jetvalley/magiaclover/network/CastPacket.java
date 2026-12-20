package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.magic.MagicManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente a servidor: lanzar un hechizo (con la carga mantenida de R, 0..100). */
public class CastPacket {
    private final String spellId;
    private final int charge;

    public CastPacket(String spellId) {
        this(spellId, 0);
    }

    public CastPacket(String spellId, int charge) {
        this.spellId = spellId;
        this.charge = charge;
    }

    public CastPacket(FriendlyByteBuf buf) {
        this.spellId = buf.readUtf(64);
        this.charge = buf.readByte();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(spellId, 64);
        buf.writeByte(charge);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) {
            MagicManager.tryCast(sender, spellId, Math.max(0, Math.min(100, charge)) / 100f);
        }
    }
}
