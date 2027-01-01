package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.entity.IlharaEntity;
import com.jetvalley.magiaclover.magic.TideDialogue;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente a servidor: el jugador terminó de leer un diálogo. */
public class DialogueDonePacket {
    private final int topic;

    public DialogueDonePacket(int topic) {
        this.topic = topic;
    }

    public DialogueDonePacket(FriendlyByteBuf buf) {
        this.topic = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(topic);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) {
            return;
        }
        ctx.get().enqueueWork(() -> {
            if (topic < 0 || topic >= TideDialogue.LINES.length) {
                return;
            }
            var near = sp.serverLevel().getEntitiesOfClass(IlharaEntity.class, new AABB(sp.blockPosition()).inflate(16));
            if (!near.isEmpty()) {
                TideDialogue.finished(sp, topic, near.get(0));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
