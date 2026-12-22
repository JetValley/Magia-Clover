package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.magic.spells.GodspeedSpells;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente a servidor: el jugador empieza o sigue/termina de mantener R (para que todos vean la animación de carga). */
public class HoldPacket {
    private final String spellId;
    private final boolean on;

    public HoldPacket(String spellId, boolean on) {
        this.spellId = spellId;
        this.on = on;
    }

    public HoldPacket(FriendlyByteBuf buf) {
        this.spellId = buf.readUtf(64);
        this.on = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(spellId, 64);
        buf.writeBoolean(on);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) {
            GodspeedSpells.hold(sender, spellId, on);
        }
    }
}
