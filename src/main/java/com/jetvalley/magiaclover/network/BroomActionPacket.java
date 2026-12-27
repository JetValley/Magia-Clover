package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.entity.BroomEntity;
import com.jetvalley.magiaclover.item.BroomItem;
import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.magic.MagicManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente a servidor: 0 montar/bajar, 1 cambiar pose, 2+n comprar la mejora n, 100+n elegir el estilo n, 200+n elegir la estela n. */
public class BroomActionPacket {
    private final int action;

    public BroomActionPacket(int action) {
        this.action = action;
    }

    public BroomActionPacket(FriendlyByteBuf buf) {
        this.action = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(action);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) {
            return;
        }
        ctx.get().enqueueWork(() -> {
            if (action == 0) {
                BroomItem.toggle(sp);
            } else if (action == 1) {
                var magic = MagicCapability.of(sp);
                magic.broomPose = (magic.broomPose + 1) % 3;
                if (sp.getVehicle() instanceof BroomEntity b && b.pilot() == sp) {
                    b.setPoseMode(magic.broomPose);
                }
                String[] names = {"sentado", "de lado", "de pie"};
                sp.displayClientMessage(net.minecraft.network.chat.Component.literal("Pose de vuelo: " + names[magic.broomPose]), true);
            } else if (action >= 100 && action < 200) {
                com.jetvalley.magiaclover.magic.BroomCosmetics.select(sp, com.jetvalley.magiaclover.magic.BroomCosmetics.STYLE, action - 100);
            } else if (action >= 200 && action < 300) {
                com.jetvalley.magiaclover.magic.BroomCosmetics.select(sp, com.jetvalley.magiaclover.magic.BroomCosmetics.TRAIL, action - 200);
            } else if (action >= 2 && action < 100) {
                MagicManager.buyBroomUpgrade(sp, action - 2);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
