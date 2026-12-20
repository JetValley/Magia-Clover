package com.jetvalley.magiaclover.network;

import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente a servidor: sacar o guardar el grimorio equipado. */
public class DrawPacket {
    public DrawPacket() {
    }

    public DrawPacket(FriendlyByteBuf buf) {
    }

    public void encode(FriendlyByteBuf buf) {
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) {
            return;
        }
        PlayerMagic magic = MagicCapability.of(sp);
        if (!magic.hasBook() || !com.jetvalley.magiaclover.magic.GrimoireSlot.isEquipped(sp)) {
            sp.displayClientMessage(Component.literal("Equipa tu grimorio en su ranura de Curios primero."), true);
            return;
        }
        magic.drawn = !magic.drawn;
        sp.displayClientMessage(Component.literal(magic.drawn ? "Grimorio abierto: ya puedes lanzar hechizos." : "Grimorio guardado en tu costado."), true);
    }
}
