package com.jetvalley.magiaclover.command;

import com.jetvalley.magiaclover.magic.Party;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;

/** /grupo (o /party): grupos de aliados para dungeons; al salir puedes pelear contra tus amigos. */
public final class PartyCommand {
    public static void register(CommandDispatcher<CommandSourceStack> d) {
        for (String name : new String[]{"grupo", "party"}) {
            d.register(Commands.literal(name)
                    .then(Commands.literal("crear").executes(c -> run(c.getSource(), () -> Party.create(c.getSource().getPlayerOrException()))))
                    .then(Commands.literal("invitar").then(Commands.argument("jugador", EntityArgument.player())
                            .executes(c -> run(c.getSource(), () -> Party.invite(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "jugador"))))))
                    .then(Commands.literal("aceptar").executes(c -> run(c.getSource(), () -> Party.accept(c.getSource().getPlayerOrException()))))
                    .then(Commands.literal("rechazar").executes(c -> run(c.getSource(), () -> Party.reject(c.getSource().getPlayerOrException()))))
                    .then(Commands.literal("salir").executes(c -> run(c.getSource(), () -> Party.leave(c.getSource().getPlayerOrException()))))
                    .then(Commands.literal("expulsar").then(Commands.argument("jugador", EntityArgument.player())
                            .executes(c -> run(c.getSource(), () -> Party.kick(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "jugador"))))))
                    .then(Commands.literal("lista").executes(c -> run(c.getSource(), () -> Party.list(c.getSource().getPlayerOrException()))))
                    .executes(c -> run(c.getSource(), () -> Party.list(c.getSource().getPlayerOrException()))));
        }
    }

    private interface Action {
        void run() throws com.mojang.brigadier.exceptions.CommandSyntaxException;
    }

    private static int run(CommandSourceStack src, Action a) {
        try {
            a.run();
            return 1;
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            src.sendFailure(net.minecraft.network.chat.Component.literal("Solo un jugador puede usar este comando."));
            return 0;
        }
    }

    private PartyCommand() {
    }
}
