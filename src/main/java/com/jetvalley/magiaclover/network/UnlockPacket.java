package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.magic.MagicManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente a servidor: desbloquear un nodo del árbol de habilidades. */
public class UnlockPacket {
    private final String spellId;

    public UnlockPacket(String spellId) {
        this.spellId = spellId;
    }

    public UnlockPacket(FriendlyByteBuf buf) {
        this.spellId = buf.readUtf(64);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(spellId, 64);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) {
            MagicManager.tryUnlock(sender, spellId);
        }
    }
}
