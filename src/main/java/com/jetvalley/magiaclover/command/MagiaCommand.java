package com.jetvalley.magiaclover.command;

import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.jetvalley.magiaclover.magic.Spells;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Comandos de prueba para operadores: /magiaclover ... */
public final class MagiaCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("magiaclover")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("dar")
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .then(Commands.argument("libro", StringArgumentType.word())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                new String[]{"plantas", "cuervos"}, builder))
                                        .then(Commands.argument("hojas", IntegerArgumentType.integer(3, 4))
                                                .executes(ctx -> give(ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "jugador"),
                                                        StringArgumentType.getString(ctx, "libro"),
                                                        IntegerArgumentType.getInteger(ctx, "hojas")))))))
                .then(Commands.literal("reiniciar")
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .executes(ctx -> reset(ctx.getSource(), EntityArgument.getPlayer(ctx, "jugador")))))
                .then(Commands.literal("nivel")
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .then(Commands.argument("nivel", IntegerArgumentType.integer(1, 50))
                                        .executes(ctx -> setLevel(ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "jugador"),
                                                IntegerArgumentType.getInteger(ctx, "nivel"))))))
                .then(Commands.literal("autotest").executes(ctx -> SelfTest.run(ctx.getSource())))
                .then(Commands.literal("carga")
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .executes(ctx -> fillCharge(ctx.getSource(), EntityArgument.getPlayer(ctx, "jugador")))))
                .then(Commands.literal("secreto")
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .executes(ctx -> unlockSecret(ctx.getSource(), EntityArgument.getPlayer(ctx, "jugador"))))));
    }

    private static int give(CommandSourceStack source, ServerPlayer target, String bookName, int leaves) {
        BookType type = null;
        for (BookType candidate : BookType.values()) {
            if (candidate.key.equals(bookName)) {
                type = candidate;
            }
        }
        if (type == null) {
            source.sendFailure(Component.literal("Libro desconocido. Usa: plantas o cuervos."));
            return 0;
        }
        MagicManager.giveBook(target, type, leaves);
        source.sendSuccess(() -> Component.literal("Grimorio entregado a ").append(target.getDisplayName()), true);
        return 1;
    }

    private static int reset(CommandSourceStack source, ServerPlayer target) {
        MagicCapability.of(target).reset();
        MagicManager.sync(target);
        source.sendSuccess(() -> Component.literal("Grimorio reiniciado para ").append(target.getDisplayName()), true);
        return 1;
    }

    private static int setLevel(CommandSourceStack source, ServerPlayer target, int level) {
        PlayerMagic magic = MagicCapability.of(target);
        magic.level = level;
        magic.xp = 0;
        magic.mana = magic.maxMana();
        MagicManager.sync(target);
        source.sendSuccess(() -> Component.literal("Nivel del grimorio: " + level), true);
        return 1;
    }

    private static int fillCharge(CommandSourceStack source, ServerPlayer target) {
        PlayerMagic magic = MagicCapability.of(target);
        if (!magic.hasBook() || magic.leaves < 4) {
            source.sendFailure(Component.literal("Ese jugador necesita un grimorio de 4 hojas."));
            return 0;
        }
        magic.ultCharge = 100.0f;
        MagicManager.sync(target);
        source.sendSuccess(() -> Component.literal("Ultimate cargado."), true);
        return 1;
    }

    private static int unlockSecret(CommandSourceStack source, ServerPlayer target) {
        PlayerMagic magic = MagicCapability.of(target);
        if (!magic.hasBook()) {
            source.sendFailure(Component.literal("Ese jugador no tiene grimorio."));
            return 0;
        }
        SpellDef secret = Spells.secret(magic.bookType());
        if (secret == null) {
            return 0;
        }
        magic.unlocked.add(secret.id);
        MagicManager.sync(target);
        source.sendSuccess(() -> Component.literal("Hechizo secreto desbloqueado."), true);
        return 1;
    }

    private MagiaCommand() {
    }
}
