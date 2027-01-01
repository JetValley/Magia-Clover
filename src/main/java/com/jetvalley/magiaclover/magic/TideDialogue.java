package com.jetvalley.magiaclover.magic;

import com.jetvalley.magiaclover.entity.IlharaEntity;
import com.jetvalley.magiaclover.network.DialoguePacket;
import com.jetvalley.magiaclover.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

/** Diálogos de Ilhara. Cada tema tiene un número fijo de líneas (claves de idioma ilhara.tema.N). */
public final class TideDialogue {
    public static final int T_UNWORTHY = 0, T_FIRST = 1, T_REMIND = 2, T_DONE = 3, T_RITE = 4, T_TEARS = 5, T_HORN = 6;
    /** Número de líneas de cada tema. */
    public static final int[] LINES = {4, 9, 4, 4, 5, 3, 3};

    private TideDialogue() {
    }

    public static int pick(ServerPlayer sp) {
        PlayerMagic m = MagicCapability.of(sp);
        boolean agua = m.book == BookType.AGUA.id && m.evolved && m.leaves >= 4;
        if (m.book == BookType.MAREA.id) {
            return T_DONE;
        }
        if (!agua) {
            return T_UNWORTHY;
        }
        int st = TideQuest.stage(sp);
        if (st == 0) {
            return T_FIRST;
        }
        if (st == 3) {
            return T_RITE;
        }
        if (st == 2) {
            return T_HORN;
        }
        return TideQuest.tears(sp) == 7 ? T_TEARS : T_REMIND;
    }

    public static void talk(ServerPlayer sp, IlharaEntity il) {
        int topic = pick(sp);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new DialoguePacket(il.getId(), topic, LINES[topic]));
    }

    /** El jugador terminó de leer el tema. */
    public static void finished(ServerPlayer sp, int topic, IlharaEntity il) {
        if (topic == T_RITE && pick(sp) == T_RITE) {
            TideRite.start(sp, il);
            return;
        }
        if (topic == T_FIRST && pick(sp) == T_FIRST) {
            TideQuest.setStage(sp, 1);
            sp.displayClientMessage(net.minecraft.network.chat.Component.translatable("msg.magiaclover.tide_quest_start"), true);
        }
    }
}
