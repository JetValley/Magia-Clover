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
                                                new String[]{"plantas", "cuervos", "godspeed", "rey_maldito", "baraja", "agua", "marea"}, builder))
                                        .then(Commands.argument("hojas", IntegerArgumentType.integer(3, 4))
                                                .executes(ctx -> give(ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "jugador"),
                                                        StringArgumentType.getString(ctx, "libro"),
                                                        IntegerArgumentType.getInteger(ctx, "hojas")))))))
                .then(Commands.literal("todo")
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer sp = EntityArgument.getPlayer(ctx, "jugador");
                                    PlayerMagic pm = MagicCapability.of(sp);
                                    if (pm.hasBook()) {
                                        pm.level = 50;
                                        for (com.jetvalley.magiaclover.magic.SpellDef d : com.jetvalley.magiaclover.magic.Spells.forBook(pm.bookType())) {
                                            pm.unlocked.add(d.id);
                                        }
                                        pm.mana = pm.maxMana();
                                        pm.ultCharge = 100.0f;
                                        MagicManager.sync(sp);
                                    }
                                    return 1;
                                })))
                .then(Commands.literal("reiniciar")
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .executes(ctx -> reset(ctx.getSource(), EntityArgument.getPlayer(ctx, "jugador")))))
                .then(Commands.literal("nivel")
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .then(Commands.argument("nivel", IntegerArgumentType.integer(1, 50))
                                        .executes(ctx -> setLevel(ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "jugador"),
                                                IntegerArgumentType.getInteger(ctx, "nivel"))))))
                .then(Commands.literal("mision")
                        .then(Commands.argument("etapa", IntegerArgumentType.integer(0, 2))
                                .executes(ctx -> {
                                    var pl = ctx.getSource().getPlayerOrException();
                                    var m = com.jetvalley.magiaclover.magic.MagicCapability.of(pl);
                                    int st = IntegerArgumentType.getInteger(ctx, "etapa");
                                    if (st == 0) {
                                        m.questStage = 0;
                                        m.questA = 0;
                                        m.questB = 0;
                                        com.jetvalley.magiaclover.magic.MagicManager.checkQuestStart(pl);
                                    } else {
                                        m.questStage = st;
                                        m.questA = st == 2 ? MagicManager.goalA(m.bookType()) : 0;
                                        m.questB = st == 2 ? MagicManager.QUEST_B : 0;
                                    }
                                    MagicManager.sync(pl);
                                    return 1;
                                })))
                .then(Commands.literal("mazmorra").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("info").executes(ctx -> {
                            String msg = com.jetvalley.magiaclover.world.DungeonManager.describe(ctx.getSource().getServer());
                            ctx.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(msg), false);
                            return 1;
                        }))
                        .then(Commands.literal("ruina")
                                .then(Commands.literal("plantas").executes(ctx -> buildRuin(ctx.getSource(), 0)))
                                .then(Commands.literal("cuervos").executes(ctx -> buildRuin(ctx.getSource(), 1)))
                                .then(Commands.literal("godspeed").executes(ctx -> buildRuin(ctx.getSource(), 2)))
                                .then(Commands.literal("shinjuku").executes(ctx -> buildRuin(ctx.getSource(), 3)))
                                .then(Commands.literal("casino").executes(ctx -> buildRuin(ctx.getSource(), 4)))
                                .then(Commands.literal("agua").executes(ctx -> buildRuin(ctx.getSource(), 5))))
                        .then(Commands.literal("entrar")
                                .then(Commands.literal("plantas").executes(ctx -> enterDungeon(ctx.getSource(), 0)))
                                .then(Commands.literal("cuervos").executes(ctx -> enterDungeon(ctx.getSource(), 1)))
                                .then(Commands.literal("godspeed").executes(ctx -> enterDungeon(ctx.getSource(), 2)))
                                .then(Commands.literal("shinjuku").executes(ctx -> enterDungeon(ctx.getSource(), 3)))
                                .then(Commands.literal("casino").executes(ctx -> enterDungeon(ctx.getSource(), 4)))
                                .then(Commands.literal("agua").executes(ctx -> enterDungeon(ctx.getSource(), 5))))
                        .then(Commands.literal("casino")
                                .then(Commands.literal("fichas")
                                        .then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 100000)).executes(ctx -> {
                                            var pl = ctx.getSource().getPlayerOrException();
                                            var d = com.jetvalley.magiaclover.world.DungeonData.get(ctx.getSource().getServer());
                                            var in = d.byId(Math.floorDiv(pl.getBlockX(), com.jetvalley.magiaclover.world.DungeonBuilder.SLOT));
                                            if (in == null || in.theme != 4) {
                                                ctx.getSource().sendFailure(net.minecraft.network.chat.Component.literal("No estás en el casino."));
                                                return 0;
                                            }
                                            com.jetvalley.magiaclover.world.CasinoManager.debugChips(in, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "n"));
                                            d.setDirty();
                                            return 1;
                                        })))
                                .then(Commands.literal("etapa")
                                        .then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 7)).executes(ctx -> {
                                            var pl = ctx.getSource().getPlayerOrException();
                                            var d = com.jetvalley.magiaclover.world.DungeonData.get(ctx.getSource().getServer());
                                            var in = d.byId(Math.floorDiv(pl.getBlockX(), com.jetvalley.magiaclover.world.DungeonBuilder.SLOT));
                                            if (in == null || in.theme != 4) {
                                                ctx.getSource().sendFailure(net.minecraft.network.chat.Component.literal("No estás en el casino."));
                                                return 0;
                                            }
                                            com.jetvalley.magiaclover.world.CasinoManager.debugStage(pl.serverLevel(), d, in, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "n"));
                                            return 1;
                                        })))
                                .then(Commands.literal("jefe")
                                        .then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 100)).executes(ctx -> {
                                            var pl = ctx.getSource().getPlayerOrException();
                                            int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "n");
                                            return com.jetvalley.magiaclover.world.CasinoBoss.debug(pl.serverLevel(), Math.floorDiv(pl.getBlockX(), com.jetvalley.magiaclover.world.DungeonBuilder.SLOT), n) ? 1 : 0;
                                        }))))
                        .then(Commands.literal("salir").executes(ctx -> {
                            var pl = ctx.getSource().getPlayerOrException();
                            com.jetvalley.magiaclover.world.DungeonManager.leave(pl, Math.floorDiv(pl.getBlockX(), com.jetvalley.magiaclover.world.DungeonBuilder.SLOT));
                            return 1;
                        }))
                        .then(Commands.literal("sala")
                                .then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 20)).executes(ctx -> {
                                    var pl = ctx.getSource().getPlayerOrException();
                                    int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "n");
                                    var d = com.jetvalley.magiaclover.world.DungeonData.get(ctx.getSource().getServer());
                                    var in = d.byId(Math.floorDiv(pl.getBlockX(), com.jetvalley.magiaclover.world.DungeonBuilder.SLOT));
                                    if (in == null || n >= in.rooms.size()) {
                                        ctx.getSource().sendFailure(net.minecraft.network.chat.Component.literal("Sala inválida o no estás en una mazmorra."));
                                        return 0;
                                    }
                                    var r = in.rooms.get(n);
                                    pl.getPersistentData().putBoolean("magia_dm_bypass", true);
                                    pl.teleportTo(pl.serverLevel(), (r.x1 + r.x2) / 2.0 + 0.5, r.y1 + (r.type == com.jetvalley.magiaclover.world.DungeonData.T_PIT ? 9 : 0), r.z1 + 3.5, 0, 0);
                                    return 1;
                                })))
                        .then(Commands.literal("etapa")
                                .then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 9)).executes(ctx -> {
                                    var pl = ctx.getSource().getPlayerOrException();
                                    return com.jetvalley.magiaclover.world.ShinjukuManager.debugStage(pl, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "n")) ? 1 : 0;
                                })))
                        .then(Commands.literal("libre")
                                .then(Commands.argument("activo", com.mojang.brigadier.arguments.BoolArgumentType.bool()).executes(ctx -> {
                                    var pl = ctx.getSource().getPlayerOrException();
                                    boolean on = com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "activo");
                                    pl.getPersistentData().putBoolean("magia_dm_bypass", on);
                                    ctx.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(on ? "Puedes saltarte salas en las mazmorras." : "Las salas vuelven a bloquear el avance."), false);
                                    return 1;
                                })))
                        .then(Commands.literal("salida").executes(ctx -> {
                            var pl = ctx.getSource().getPlayerOrException();
                            var in = com.jetvalley.magiaclover.world.DungeonData.get(ctx.getSource().getServer()).byId(Math.floorDiv(pl.getBlockX(), com.jetvalley.magiaclover.world.DungeonBuilder.SLOT));
                            if (in == null) {
                                return 0;
                            }
                            com.jetvalley.magiaclover.world.ExitPortals.spawn(pl.serverLevel(), in.arenaCenter, in.floorY, in.theme);
                            return 1;
                        }))
                        .then(Commands.literal("jefe").executes(ctx -> {
                            var pl = ctx.getSource().getPlayerOrException();
                            var d = com.jetvalley.magiaclover.world.DungeonData.get(ctx.getSource().getServer());
                            var in = d.byId(Math.floorDiv(pl.getBlockX(), com.jetvalley.magiaclover.world.DungeonBuilder.SLOT));
                            if (in == null) {
                                ctx.getSource().sendFailure(net.minecraft.network.chat.Component.literal("No estás en una mazmorra."));
                                return 0;
                            }
                            var c = in.arenaCenter;
                            pl.getPersistentData().putBoolean("magia_dm_bypass", true);
                            pl.teleportTo(pl.serverLevel(), c.getX() + 0.5, c.getY(), c.getZ() - 26.5, 0, 0);
                            return 1;
                        })))
                .then(Commands.literal("jefe").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("anim").then(Commands.argument("nombre", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(ctx -> {
                            var pl = ctx.getSource().getPlayerOrException();
                            String nm = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "nombre");
                            var list = pl.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, pl.getBoundingBox().inflate(90),
                                    e -> e instanceof software.bernie.geckolib.animatable.GeoEntity);
                            for (var e : list) {
                                ((software.bernie.geckolib.animatable.GeoEntity) e).triggerAnim("action", nm);
                            }
                            return list.size();
                        })))
                        .then(Commands.literal("congelar").executes(ctx -> {
                            var pl = ctx.getSource().getPlayerOrException();
                            for (var e : pl.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, pl.getBoundingBox().inflate(90))) {
                                e.setNoAi(!e.isNoAi());
                            }
                            return 1;
                        })))
                .then(Commands.literal("torre")
                        .executes(ctx -> {
                            var td = com.jetvalley.magiaclover.world.TowerData.get(ctx.getSource().getServer().overworld());
                            if (!td.built) {
                                ctx.getSource().sendFailure(net.minecraft.network.chat.Component.literal("La Torre del Mago aún no existe."));
                                return 0;
                            }
                            var c = td.center;
                            ctx.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                                    "☘ La Torre del Mago se alza en X " + c.getX() + "  Z " + c.getZ()), false);
                            return 1;
                        })
                        .then(Commands.literal("portal").requires(s -> s.hasPermission(2)).executes(ctx -> {
                            var ow = ctx.getSource().getServer().overworld();
                            var td = com.jetvalley.magiaclover.world.TowerData.get(ow);
                            var portal = com.jetvalley.magiaclover.registry.ModEntities.BOOK_PORTAL.get().create(ow);
                            portal.moveTo(td.center.getX() + 8.5, td.floorY + 0.5, td.center.getZ() + 0.5, 0, 0);
                            ow.addFreshEntity(portal);
                            return 1;
                        }))
                        .then(Commands.literal("construir").requires(s -> s.hasPermission(2)).executes(ctx -> {
                            var ow = ctx.getSource().getServer().overworld();
                            var pl = ctx.getSource().getPlayerOrException();
                            var td = com.jetvalley.magiaclover.world.TowerData.get(ow);
                            com.jetvalley.magiaclover.world.TowerBuilder.build(ow, pl.blockPosition().below(), td);
                            for (var o : ctx.getSource().getServer().getPlayerList().getPlayers()) {
                                com.jetvalley.magiaclover.network.ModNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> o),
                                        new com.jetvalley.magiaclover.network.TowerSyncPacket(td.built, td.center, td.floorY));
                            }
                            return 1;
                        }))
                        .then(Commands.literal("ir").requires(s -> s.hasPermission(2)).executes(ctx -> {
                            var td = com.jetvalley.magiaclover.world.TowerData.get(ctx.getSource().getServer().overworld());
                            var pl = ctx.getSource().getPlayerOrException();
                            pl.teleportTo(ctx.getSource().getServer().overworld(), td.center.getX() + 0.5, td.center.getY() + 4, td.center.getZ() + 8.5, 0, 0);
                            return 1;
                        })))
                .then(Commands.literal("escobaanim").executes(ctx -> {
                    com.jetvalley.magiaclover.client.render.BroomAnims.reload();
                    return 1;
                }))
                .then(Commands.literal("escobafreeze").executes(ctx -> {
                    com.jetvalley.magiaclover.entity.BroomEntity.DEBUG_FREEZE_YAW ^= true;
                    return 1;
                }))
                .then(Commands.literal("escoba")
                        .executes(ctx -> {
                            var pl = ctx.getSource().getPlayerOrException();
                            var m = com.jetvalley.magiaclover.magic.MagicCapability.of(pl);
                            m.broomLearned = true;
                            m.flightPoints += 10;
                            m.broomUpg = 31;
                            m.level = Math.max(m.level, 5);
                            var stack = new net.minecraft.world.item.ItemStack(com.jetvalley.magiaclover.registry.ModItems.BROOM.get());
                            if (!com.jetvalley.magiaclover.magic.GrimoireSlot.equipIn(pl, "broom", stack)) {
                                pl.getInventory().add(stack);
                            }
                            MagicManager.sync(pl);
                            return 1;
                        }))
                .then(Commands.literal("cosmeticos")
                        .then(Commands.literal("todo").executes(ctx -> {
                            var pl = ctx.getSource().getPlayerOrException();
                            var m = com.jetvalley.magiaclover.magic.MagicCapability.of(pl);
                            m.cosStyles = (1 << com.jetvalley.magiaclover.magic.BroomCosmetics.STYLES.length) - 2;
                            m.cosTrails = (1 << com.jetvalley.magiaclover.magic.BroomCosmetics.TRAILS.length) - 2;
                            MagicManager.sync(pl);
                            return 1;
                        }))
                        .then(Commands.literal("reiniciar").executes(ctx -> {
                            var pl = ctx.getSource().getPlayerOrException();
                            var m = com.jetvalley.magiaclover.magic.MagicCapability.of(pl);
                            m.cosStyles = 0;
                            m.cosTrails = 0;
                            m.broomStyle = 0;
                            m.broomTrail = 0;
                            MagicManager.sync(pl);
                            return 1;
                        }))
                        .then(Commands.literal("estilo").then(Commands.argument("n", IntegerArgumentType.integer(0, 9)).executes(ctx -> {
                            var pl = ctx.getSource().getPlayerOrException();
                            com.jetvalley.magiaclover.magic.BroomCosmetics.select(pl, com.jetvalley.magiaclover.magic.BroomCosmetics.STYLE, IntegerArgumentType.getInteger(ctx, "n"));
                            return 1;
                        })))
                        .then(Commands.literal("estela").then(Commands.argument("n", IntegerArgumentType.integer(0, 9)).executes(ctx -> {
                            var pl = ctx.getSource().getPlayerOrException();
                            com.jetvalley.magiaclover.magic.BroomCosmetics.select(pl, com.jetvalley.magiaclover.magic.BroomCosmetics.TRAIL, IntegerArgumentType.getInteger(ctx, "n"));
                            return 1;
                        }))))
                .then(Commands.literal("ultimate").requires(src -> src.hasPermission(2))
                        .executes(ctx -> forceUltimate(ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("jugador", net.minecraft.commands.arguments.EntityArgument.player())
                                .executes(ctx -> forceUltimate(net.minecraft.commands.arguments.EntityArgument.getPlayer(ctx, "jugador")))))
                .then(Commands.literal("lanzar")
                        .then(Commands.argument("id", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .executes(ctx -> {
                                    var pl = ctx.getSource().getPlayerOrException();
                                    var def = com.jetvalley.magiaclover.magic.Spells.get(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "id"));
                                    if (def == null || def.caster == null) {
                                        return 0;
                                    }
                                    def.caster.cast(pl, MagicCapability.of(pl), def);
                                    com.jetvalley.magiaclover.magic.CircleStyles.send(pl, def);
                                    if (def.kind == com.jetvalley.magiaclover.magic.SpellKind.ULTIMATE) {
                                        com.jetvalley.magiaclover.network.SpellAnimPacket.send(pl, "title:" + def.id);
                                    }
                                    return 1;
                                })))
                .then(Commands.literal("casaevento").requires(src -> src.hasPermission(2))
                        .then(Commands.argument("tipo", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 14))
                                .executes(ctx -> {
                                    var pl = ctx.getSource().getPlayerOrException();
                                    int t = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "tipo");
                                    return com.jetvalley.magiaclover.magic.spells.CasaUltimate.debugEvent(pl, t) ? 1 : 0;
                                })))
                .then(Commands.literal("girasolfx")
                        .executes(ctx -> {
                            var pl = ctx.getSource().getPlayerOrException();
                            var def = com.jetvalley.magiaclover.magic.Spells.get("girasol");
                            com.jetvalley.magiaclover.magic.spells.UltimateSpells.girasol(pl, MagicCapability.of(pl), def);
                            return 1;
                        }))
                .then(Commands.literal("sfx")
                        .then(Commands.argument("id", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .executes(ctx -> {
                                    var pl = ctx.getSource().getPlayerOrException();
                                    String id = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "id");
                                    var look = pl.getLookAngle();
                                    var eye = pl.getEyePosition();
                                    var flat = new net.minecraft.world.phys.Vec3(look.x, 0, look.z).normalize();
                                    var a = eye.add(look.scale(1.5)).add(0, -0.3, 0);
                                    var b = a.add(look.scale(id.equals("latigo_vides") ? 8 : 20));
                                    if (id.equals("dionea_voraz")) {
                                        a = pl.position().add(flat.scale(3.0));
                                        b = a.add(flat);
                                    }
                                    com.jetvalley.magiaclover.network.SpellFxPacket.send(pl.serverLevel(), id, a, b,
                                            id.equals("dionea_voraz") ? 160 : 16);
                                    return 1;
                                })))
                .then(Commands.literal("sfxat")
                        .then(Commands.argument("id", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .then(Commands.argument("a", net.minecraft.commands.arguments.coordinates.Vec3Argument.vec3())
                                        .then(Commands.argument("b", net.minecraft.commands.arguments.coordinates.Vec3Argument.vec3())
                                                .executes(ctx -> {
                                                    String id = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "id");
                                                    var a = net.minecraft.commands.arguments.coordinates.Vec3Argument.getVec3(ctx, "a");
                                                    var b = net.minecraft.commands.arguments.coordinates.Vec3Argument.getVec3(ctx, "b");
                                                    com.jetvalley.magiaclover.network.SpellFxPacket.send(ctx.getSource().getLevel(), id, a, b,
                                                            id.equals("dionea_voraz") ? 160 : id.equals("canon_flor") ? 16 : id.equals("ojo_cuervo") ? 160 : id.equals("torbellino_cuervos") ? 100 : id.equals("tunica_princesa") ? 600 : id.equals("cesta_flores") ? 120 : id.equals("bandada_fugaz") ? 16 : id.equals("plumas_afiladas") ? 14 : id.equals("poste_flores") ? 70 : id.equals("gs_tornado") ? 340 : id.equals("gs_crack") ? 100 : 50);
                                                    return 1;
                                                })))))
                .then(Commands.literal("anim")
                        .then(Commands.argument("id", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .executes(ctx -> {
                                    com.jetvalley.magiaclover.network.SpellAnimPacket.send(ctx.getSource().getPlayerOrException(),
                                            com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "id"));
                                    return 1;
                                })))
                .then(Commands.literal("fx")
                        .then(Commands.argument("estilo", IntegerArgumentType.integer(0, 3))
                                .executes(ctx -> {
                                    var pl = ctx.getSource().getPlayerOrException();
                                    var look = pl.getLookAngle();
                                    int book = MagicCapability.of(pl).book;
                                    com.jetvalley.magiaclover.network.ModNetwork.CHANNEL.send(
                                            net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> pl),
                                            new com.jetvalley.magiaclover.network.CircleFxPacket(book,
                                                    IntegerArgumentType.getInteger(ctx, "estilo"), pl.getX(), pl.getY(), pl.getZ(),
                                                    pl.getEyeHeight(), (float) look.x, (float) look.y, (float) look.z));
                                    return 1;
                                })))
                .then(Commands.literal("tune")
                        .then(Commands.argument("i", IntegerArgumentType.integer(0, 14))
                                .then(Commands.argument("v", com.mojang.brigadier.arguments.FloatArgumentType.floatArg())
                                        .executes(ctx -> {
                                            com.jetvalley.magiaclover.magic.DebugTune.V[IntegerArgumentType.getInteger(ctx, "i")] =
                                                    com.mojang.brigadier.arguments.FloatArgumentType.getFloat(ctx, "v");
                                            return 1;
                                        }))))
                .then(Commands.literal("autotest").executes(ctx -> SelfTest.run(ctx.getSource())))
                .then(Commands.literal("carga")
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .executes(ctx -> fillCharge(ctx.getSource(), EntityArgument.getPlayer(ctx, "jugador")))))
                .then(Commands.literal("ilhara").requires(s -> s.hasPermission(2)).executes(ctx -> {
                    ServerPlayer t = ctx.getSource().getPlayerOrException();
                    var il = com.jetvalley.magiaclover.registry.ModEntities.ILHARA.get().create(t.serverLevel());
                    var look = t.getLookAngle();
                    il.moveTo(t.getX() + look.x * 5, t.getY() + 1, t.getZ() + look.z * 5, t.getYRot() + 180f, 0f);
                    il.setPersistenceRequired();
                    t.serverLevel().addFreshEntity(il);
                    return 1;
                }))
                .then(Commands.literal("aura").executes(ctx -> {
                    ServerPlayer t = ctx.getSource().getPlayerOrException();
                    if (!com.jetvalley.magiaclover.magic.TideQuest.flag(t, "aura")) {
                        t.displayClientMessage(Component.literal("§7Aún no posees el Aura de la Primera Marea."), true);
                        return 0;
                    }
                    boolean on = !com.jetvalley.magiaclover.magic.TideQuest.flag(t, "aura_on");
                    com.jetvalley.magiaclover.magic.TideQuest.setFlag(t, "aura_on", on);
                    t.displayClientMessage(Component.literal(on ? "§bAura de la Primera Marea: activada" : "§7Aura de la Primera Marea: desactivada"), true);
                    return 1;
                }))
                .then(Commands.literal("mareaquest").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("etapa", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 4))
                                .then(Commands.argument("lagrimas", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 7))
                                        .executes(ctx -> {
                                            ServerPlayer t = ctx.getSource().getPlayerOrException();
                                            com.jetvalley.magiaclover.magic.TideQuest.setStage(t, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "etapa"));
                                            int b = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "lagrimas");
                                            var pm = com.jetvalley.magiaclover.magic.MagicCapability.of(t);
                                            if (pm.book == BookType.AGUA.id) {
                                                pm.evolved = true;
                                                pm.leaves = 4;
                                                MagicManager.sync(t);
                                            }
                                            for (int bit : new int[]{1, 2, 4}) {
                                                if ((b & bit) != 0) {
                                                    com.jetvalley.magiaclover.magic.TideQuest.addTear(t, bit);
                                                }
                                            }
                                            return 1;
                                        }))))
                .then(Commands.literal("fuentemarea").requires(s -> s.hasPermission(2)).executes(ctx -> {
                    ServerPlayer t = ctx.getSource().getPlayerOrException();
                    com.jetvalley.magiaclover.event.TideQuestEvents.buildFountain(t.serverLevel(), t.getBlockX() + 8, t.getBlockZ());
                    return 1;
                }))
                .then(Commands.literal("marea").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("jugador", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer t = EntityArgument.getPlayer(ctx, "jugador");
                                    com.jetvalley.magiaclover.magic.TideAscension.transform(t);
                                    return 1;
                                })))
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
            source.sendFailure(Component.literal("Libro desconocido. Usa: plantas, cuervos o godspeed."));
            return 0;
        }
        MagicManager.giveBook(target, type, leaves);
        source.sendSuccess(() -> Component.literal("Grimorio entregado a ").append(target.getDisplayName()), true);
        return 1;
    }

    private static int reset(CommandSourceStack source, ServerPlayer target) {
        PlayerMagic wipe = MagicCapability.of(target);
        wipe.reset();
        wipe.dormant.clear();
        wipe.swapUntil = 0;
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

    private static int buildRuin(net.minecraft.commands.CommandSourceStack src, int theme) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var pl = src.getPlayerOrException();
        var ow = src.getServer().overworld();
        com.jetvalley.magiaclover.world.RuinBuilder.buildAt(ow, pl.getBlockX(), pl.getBlockY(), pl.getBlockZ() - 6, theme, true);
        return 1;
    }

    private static int enterDungeon(net.minecraft.commands.CommandSourceStack src, int theme) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var pl = src.getPlayerOrException();
        var in = com.jetvalley.magiaclover.world.DungeonManager.create(src.getServer(), theme, pl.blockPosition());
        com.jetvalley.magiaclover.world.DungeonManager.enter(pl, in);
        return 1;
    }

    /** Fuerza la ultimate del libro equipado sin condiciones (vida, carga, hojas): solo para pruebas. */
    private static int forceUltimate(net.minecraft.server.level.ServerPlayer pl) {
        var m = MagicCapability.of(pl);
        var bt = m.bookType();
        String id = bt == null ? null : switch (bt) {
            case PLANTAS -> "girasol";
            case CUERVOS -> "noche_mil_alas";
            case GODSPEED -> "torbellino_godspeed";
            case REY_MALDITO -> "rey_ultimate";
            case BARAJA -> "casa_gana";
            case AGUA -> "dragon_tormenta";
            case MAREA -> "marea_dragon";
        };
        var def = id == null ? null : com.jetvalley.magiaclover.magic.Spells.get(id);
        if (def == null || def.caster == null) {
            pl.displayClientMessage(net.minecraft.network.chat.Component.literal("No tienes un libro equipado con ultimate."), true);
            return 0;
        }
        def.caster.cast(pl, m, def);
        com.jetvalley.magiaclover.network.SpellAnimPacket.send(pl, "title:" + def.id);
        return 1;
    }
}
