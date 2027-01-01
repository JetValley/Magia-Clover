package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor a cliente: abre el diálogo largo de un personaje (tema y número de líneas). */
public class DialoguePacket {
    public final int entityId;
    public final int topic;
    public final int lines;

    public DialoguePacket(int entityId, int topic, int lines) {
        this.entityId = entityId;
        this.topic = topic;
        this.lines = lines;
    }

    public DialoguePacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(topic);
        buf.writeVarInt(lines);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.dialogue(this));
    }
}
