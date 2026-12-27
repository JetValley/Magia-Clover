package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.item.RuinCompassItem;
import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente a servidor: la ruina que se eligió en el menú de la brújula (-1 cualquiera, 0..4). */
public class CompassPacket {
    private final int theme;

    public CompassPacket(int theme) {
        this.theme = theme;
    }

    public CompassPacket(FriendlyByteBuf buf) {
        this.theme = buf.readVarInt() - 1;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(theme + 1);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) {
            return;
        }
        ctx.get().enqueueWork(() -> {
            if (theme < -1 || theme > 4) {
                return;
            }
            ItemStack st = sp.getMainHandItem().is(ModItems.RUIN_COMPASS.get()) ? sp.getMainHandItem()
                    : sp.getOffhandItem().is(ModItems.RUIN_COMPASS.get()) ? sp.getOffhandItem() : ItemStack.EMPTY;
            if (!st.isEmpty()) {
                RuinCompassItem.search(sp, st, theme);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
