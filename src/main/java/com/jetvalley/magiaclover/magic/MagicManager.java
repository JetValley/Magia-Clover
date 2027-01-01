package com.jetvalley.magiaclover.magic;

import com.jetvalley.magiaclover.item.GrimoireItem;
import com.jetvalley.magiaclover.network.AltarAnimPacket;
import com.jetvalley.magiaclover.network.ModNetwork;
import com.jetvalley.magiaclover.network.SyncPacket;
import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Lógica del lado del servidor: sorteo del libro, lanzar hechizos, desbloquear nodos, XP y maná. */
public final class MagicManager {
    /** Probabilidad de que el altar entregue un grimorio de 4 hojas. */
    public static final float FOUR_LEAF_CHANCE = 0.05f;

    /** HP totales que hay que curar a aliados para descubrir la Túnica de Princesa Sanadora. */
    public static final float HEAL_FOR_SECRET = 300f;
    /** Enemigos que deben morir bajo tu Peste Negra para descubrir al Doctor Cuervo. */
    public static final int PLAGUE_KILLS_FOR_SECRET = 50;
    public static final float HITS_FOR_SECRET = 200f;

    public static final float ULT_MAX = 100f;
    public static final float CHARGE_PER_DAMAGE = 0.15f;
    public static final float CHARGE_PER_HEAL = 0.25f;
    public static final float CHARGE_PER_KILL = 1.0f;

    private static final Map<UUID, Map<String, Long>> COOLDOWNS = new HashMap<>();
    private static int suppressCharge = 0;

    /** Hace daño que no carga la barra del ultimate (para el propio ultimate). */
    public static void hurtNoCharge(LivingEntity target, DamageSource source, float amount) {
        suppressCharge++;
        try {
            target.hurt(source, amount);
        } finally {
            suppressCharge--;
        }
    }

    public static void addCharge(ServerPlayer player, float amount) {
        if (suppressCharge > 0 || amount <= 0) {
            return;
        }
        PlayerMagic magic = MagicCapability.of(player);
        if (!magic.hasBook() || magic.leaves < 4 || magic.ultCharge >= ULT_MAX) {
            return;
        }
        int before = (int) magic.ultCharge;
        magic.ultCharge = Math.min(ULT_MAX, magic.ultCharge + amount);
        if ((int) magic.ultCharge != before) {
            sync(player);
            if (magic.ultCharge >= ULT_MAX) {
                player.displayClientMessage(Component.literal("¡Tu ultimate está listo!").withStyle(ChatFormatting.GOLD), true);
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT,
                        SoundSource.PLAYERS, 1.0f, 1.2f);
            }
        }
    }

    /** Cura a un aliado. Cuenta para el secreto y la carga del libro de Plantas. */
    public static void healAlly(ServerPlayer caster, LivingEntity ally, float amount, boolean givesCharge) {
        float before = ally.getHealth();
        ally.heal(amount);
        float healed = ally.getHealth() - before;
        if (healed <= 0 || ally == caster) {
            return;
        }
        PlayerMagic magic = MagicCapability.of(caster);
        if (magic.book != BookType.PLANTAS.id) {
            return;
        }
        if (givesCharge) {
            addCharge(caster, healed * CHARGE_PER_HEAL);
        }
        addSecretProgress(caster, BookType.PLANTAS, healed);
    }

    /** Suma progreso hacia el hechizo secreto de tu libro y lo desbloquea al llegar al requisito. */
    public static void addSecretProgress(ServerPlayer player, BookType required, float amount) {
        PlayerMagic magic = MagicCapability.of(player);
        if (!magic.hasBook() || magic.book != required.id) {
            return;
        }
        SpellDef secret = Spells.secret(required);
        if (secret == null || magic.unlocked.contains(secret.id)) {
            return;
        }
        magic.secretProgress += amount;
        float needed = required == BookType.PLANTAS ? HEAL_FOR_SECRET : required == BookType.GODSPEED ? HITS_FOR_SECRET : required == BookType.BARAJA ? com.jetvalley.magiaclover.magic.gambit.Gambit.JACKPOTS_FOR_SECRET : required == BookType.AGUA ? com.jetvalley.magiaclover.magic.spells.WaterSpells.SECRET_SOAKED : PLAGUE_KILLS_FOR_SECRET;
        if (magic.secretProgress >= needed) {
            magic.unlocked.add(secret.id);
            player.displayClientMessage(Component.literal("¡Descubriste un hechizo secreto: ")
                    .append(secret.name()).append(Component.literal("!")).withStyle(ChatFormatting.LIGHT_PURPLE), false);
            ServerLevel level = player.serverLevel();
            level.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                    SoundSource.PLAYERS, 1.0f, 1.0f);
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(),
                    40, 0.5, 0.8, 0.5, 0.4);
            sync(player);
        }
    }

    // ---------------- Dedos del Rey Maldito ----------------
    public static final int FINGERS_FOR_SECRET = 20;

    /** Se llama al comer un Dedo del Rey Maldito: cuenta para la misión de la Forma Heian (20 en total). */
    public static void eatFinger(ServerPlayer player) {
        PlayerMagic magic = MagicCapability.of(player);
        magic.fingers++;
        checkFingerSecret(player);
        if (magic.fingers < FINGERS_FOR_SECRET) {
            player.displayClientMessage(Component.literal("Dedos consumidos: " + magic.fingers + "/" + FINGERS_FOR_SECRET)
                    .withStyle(ChatFormatting.DARK_RED), true);
        }
        sync(player);
    }

    public static void checkFingerSecret(ServerPlayer player) {
        PlayerMagic magic = MagicCapability.of(player);
        if (!magic.hasBook() || magic.book != BookType.REY_MALDITO.id || magic.fingers < FINGERS_FOR_SECRET) {
            return;
        }
        SpellDef secret = Spells.secret(BookType.REY_MALDITO);
        if (secret == null || magic.unlocked.contains(secret.id)) {
            return;
        }
        magic.unlocked.add(secret.id);
        player.displayClientMessage(Component.literal("¡Veinte dedos devorados! Descubriste un hechizo secreto: ")
                .append(secret.name()).append(Component.literal("!")).withStyle(ChatFormatting.DARK_RED), false);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.8f, 1.4f);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 50, 0.5, 0.8, 0.5, 0.1);
        sync(player);
    }

    // ---------------- Escoba ----------------
    public static final int BROOM_LEVEL = 5;
    public static final float FLIGHT_DIST_PER_POINT = 400f;
    public static final int[] BROOM_COSTS = {1, 1, 2, 2, 3};
    public static final String[] BROOM_NAMES = {"Velocidad", "Aguante", "Despegue", "Aterrizaje suave", "Pasajero"};

    private static int count(ServerPlayer player, net.minecraft.world.item.Item item) {
        int n = 0;
        for (ItemStack st : player.getInventory().items) {
            if (st.is(item)) {
                n += st.getCount();
            }
        }
        return n;
    }

    private static void take(ServerPlayer player, net.minecraft.world.item.Item item, int amount) {
        for (ItemStack st : player.getInventory().items) {
            if (amount <= 0) {
                return;
            }
            if (st.is(item)) {
                int t = Math.min(amount, st.getCount());
                st.shrink(t);
                amount -= t;
            }
        }
    }

    /** Ritual del altar: con nivel 5 y los materiales, el grimorio te enseña a volar y recibes tu escoba. */
    private static void broomRitual(ServerPlayer player, BlockPos altar) {
        var wheat = net.minecraft.world.item.Items.WHEAT;
        var stick = net.minecraft.world.item.Items.STICK;
        var feather = net.minecraft.world.item.Items.FEATHER;
        var string = net.minecraft.world.item.Items.STRING;
        if (count(player, wheat) < 8 || count(player, stick) < 4 || count(player, feather) < 4 || count(player, string) < 2) {
            player.sendSystemMessage(Component.literal("☘ El grimorio quiere enseñarte a volar. Trae al altar: 8 de trigo, 4 palos, 4 plumas y 2 hilos.")
                    .withStyle(ChatFormatting.AQUA));
            return;
        }
        if (!ALTAR_BUSY.add(player.getUUID())) {
            return;
        }
        take(player, wheat, 8);
        take(player, stick, 4);
        take(player, feather, 4);
        take(player, string, 2);
        ServerLevel level = player.serverLevel();
        final Vec3 center = Vec3.atCenterOf(altar);
        level.playSound(null, altar, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.5f, 1.2f);
        player.sendSystemMessage(Component.literal("El altar teje paja y madera en el aire...").withStyle(ChatFormatting.AQUA));
        ZoneManager.add(level, () -> center, 75, (lv, pos, age) -> {
            double t = age / 70.0;
            for (int i = 0; i < 4; i++) {
                double a = age * 0.4 + i * Math.PI / 2;
                lv.sendParticles(ParticleTypes.CLOUD, pos.x + Math.cos(a) * (1.4 - t), pos.y + 0.5 + t * 1.8, pos.z + Math.sin(a) * (1.4 - t), 1, 0, 0, 0, 0);
            }
            if (age == 70) {
                ALTAR_BUSY.remove(player.getUUID());
                if (!player.isRemoved()) {
                    PlayerMagic m = MagicCapability.of(player);
                    m.broomLearned = true;
                    giveItem(player, new ItemStack(com.jetvalley.magiaclover.registry.ModItems.BROOM.get()));
                    lv.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.2, player.getZ(), 50, 0.5, 0.8, 0.5, 0.4);
                    lv.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.6f);
                    player.sendSystemMessage(Component.literal("☘ ¡Aprendiste a volar en escoba! Equípala en su ranura de Curios y pulsa V.")
                            .withStyle(ChatFormatting.GOLD));
                    sync(player);
                }
            }
        });
    }

    public static void buyBroomUpgrade(ServerPlayer player, int idx) {
        PlayerMagic m = MagicCapability.of(player);
        if (idx < 0 || idx >= BROOM_COSTS.length || (m.broomUpg & (1 << idx)) != 0) {
            return;
        }
        if (m.flightPoints < BROOM_COSTS[idx]) {
            player.displayClientMessage(Component.literal("Puntos de vuelo insuficientes (necesitas " + BROOM_COSTS[idx] + ")."), true);
            return;
        }
        m.flightPoints -= BROOM_COSTS[idx];
        m.broomUpg |= 1 << idx;
        player.displayClientMessage(Component.literal("Mejora de escoba: " + BROOM_NAMES[idx]).withStyle(ChatFormatting.AQUA), true);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.6f);
        sync(player);
    }

    // ---------------- Misión de ascenso 3 -> 4 hojas ----------------
    public static final int QUEST_A = 40;

    /** Meta del objetivo A según el libro: los Jackpots son raros y las maldiciones solo salen en ciertos lugares. */
    public static int goalA(BookType type) {
        return type == BookType.BARAJA ? 8 : type == BookType.REY_MALDITO ? 25 : QUEST_A;
    }
    public static final int QUEST_B = 30;

    public static String questNameA(BookType type) {
        return type == BookType.AGUA ? "Enemigos empapados" : type == BookType.BARAJA ? "Jackpots obtenidos" : type == BookType.REY_MALDITO ? "Maldiciones exorcizadas" : type == BookType.PLANTAS ? "Flores sembradas" : type == BookType.GODSPEED ? "Golpes veloces conectados" : "Presas cazadas de noche";
    }

    public static String questNameB(BookType type) {
        return "Enemigos vencidos con el grimorio en mano";
    }

    /** Si el árbol normal está completo y el libro es de 3 hojas, empieza la misión de ascenso. */
    public static void checkQuestStart(ServerPlayer player) {
        PlayerMagic magic = MagicCapability.of(player);
        if (!magic.hasBook() || magic.leaves != 3 || magic.questStage != 0) {
            return;
        }
        for (SpellDef def : Spells.forBook(magic.bookType())) {
            if (def.kind == SpellKind.NORMAL && !magic.unlocked.contains(def.id)) {
                return;
            }
        }
        magic.questStage = 1;
        magic.questA = 0;
        magic.questB = 0;
        BookType type = magic.bookType();
        player.sendSystemMessage(Component.literal("☘ Tu grimorio vibra: has dominado todo su árbol. Misión de ascenso:")
                .withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(Component.literal(" · " + questNameA(type) + ": 0/" + goalA(type)).withStyle(ChatFormatting.YELLOW));
        player.sendSystemMessage(Component.literal(" · " + questNameB(type) + ": 0/" + QUEST_B).withStyle(ChatFormatting.YELLOW));
        player.sendSystemMessage(Component.literal(" Al terminar, vuelve al altar.").withStyle(ChatFormatting.GRAY));
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundSource.PLAYERS, 1.0f, 0.8f);
        sync(player);
    }

    /** Suma progreso al objetivo A (0) o B (1) de la misión y avisa al llegar a la meta. */
    public static void questProgress(ServerPlayer player, int which) {
        PlayerMagic magic = MagicCapability.of(player);
        if (magic.questStage != 1) {
            return;
        }
        if (which == 0 && magic.questA < goalA(magic.bookType())) {
            magic.questA++;
        } else if (which == 1 && magic.questB < QUEST_B) {
            magic.questB++;
        } else {
            return;
        }
        BookType type = magic.bookType();
        int cur = which == 0 ? magic.questA : magic.questB;
        int max = which == 0 ? goalA(type) : QUEST_B;
        String name = which == 0 ? questNameA(type) : questNameB(type);
        player.displayClientMessage(Component.literal("☘ " + name + ": " + cur + "/" + max).withStyle(ChatFormatting.YELLOW), true);
        if (magic.questA >= goalA(type) && magic.questB >= QUEST_B) {
            magic.questStage = 2;
            player.sendSystemMessage(Component.literal("☘ ¡Misión cumplida! Vuelve al altar para ascender tu grimorio.")
                    .withStyle(ChatFormatting.GOLD));
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                    SoundSource.PLAYERS, 1.0f, 1.0f);
        }
        sync(player);
    }

    /** Ritual en el altar: el libro pasa a 4 hojas, vuelve a nivel 1 y conserva sus hechizos y +20 de maná. */
    private static void startAscension(ServerPlayer player, BlockPos altar) {
        if (!ALTAR_BUSY.add(player.getUUID())) {
            return;
        }
        ServerLevel level = player.serverLevel();
        final Vec3 center = Vec3.atCenterOf(altar);
        level.playSound(null, altar, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.5f, 0.6f);
        player.sendSystemMessage(Component.literal("El altar despierta... el trébol busca su cuarta hoja.").withStyle(ChatFormatting.GREEN));
        ZoneManager.add(level, () -> center, 105, (lv, pos, age) -> {
            double t = age / 100.0;
            for (int i = 0; i < 6; i++) {
                double a = age * 0.35 + i * Math.PI / 3;
                double r = 2.2 * (1 - t) + 0.3;
                lv.sendParticles(ParticleTypes.ENCHANT, pos.x + Math.cos(a) * r, pos.y + 0.4 + t * 3.2, pos.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
                lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.x + Math.cos(a + 1) * r * 0.7, pos.y + 0.2 + t * 2.5, pos.z + Math.sin(a + 1) * r * 0.7, 1, 0, 0, 0, 0);
            }
            if (age == 70 && !player.isRemoved()) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(lv);
                if (bolt != null) {
                    bolt.moveTo(player.getX(), player.getY(), player.getZ());
                    bolt.setVisualOnly(true);
                    lv.addFreshEntity(bolt);
                }
            }
            if (age == 100) {
                ALTAR_BUSY.remove(player.getUUID());
                if (!player.isRemoved()) {
                    finishAscension(player);
                }
            }
        });
    }

    private static void finishAscension(ServerPlayer player) {
        PlayerMagic magic = MagicCapability.of(player);
        if (!magic.hasBook() || magic.questStage != 2) {
            return;
        }
        magic.keptPoints += magic.spentPoints();
        magic.leaves = 4;
        magic.level = 1;
        magic.xp = 0;
        magic.questStage = 3;
        magic.mana = magic.maxMana();
        GrimoireSlot.setLeaves(player, 4);
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.2, player.getZ(), 80, 0.6, 0.9, 0.6, 0.5);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 0.7f);
        player.server.getPlayerList().broadcastSystemMessage(Component.literal("☘ ")
                .append(player.getDisplayName())
                .append(Component.literal(" ascendió su grimorio de " + magic.bookType().key + " a un trébol de 4 hojas."))
                .withStyle(ChatFormatting.GOLD), false);
        player.sendSystemMessage(Component.literal("Conservas tus hechizos, ganas +20 de maná máximo y ya puedes desbloquear tu ultimate.")
                .withStyle(ChatFormatting.YELLOW));
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        PlayerMagic magic = MagicCapability.of(player);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncPacket(magic));
    }

    public static void clearRuntimeData() {
        COOLDOWNS.clear();
        ALTAR_BUSY.clear();
        BookVisuals.clear();
    }

    public static boolean hasGrimoire(ServerPlayer player) {
        if (GrimoireSlot.isEquipped(player)) {
            return true;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(ModItems.GRIMOIRE.get())) {
                return true;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.is(ModItems.GRIMOIRE.get())) {
                return true;
            }
        }
        return false;
    }

    public static void giveBook(ServerPlayer player, BookType type, int leaves) {
        PlayerMagic magic = MagicCapability.of(player);
        magic.reset();
        magic.book = type.id;
        magic.leaves = leaves;
        magic.mana = magic.maxMana();
        SpellDef starter = Spells.starter(type);
        if (starter != null) {
            magic.unlocked.add(starter.id);
        }
        giveItem(player, GrimoireItem.make(type, leaves));
        checkFingerSecret(player);
        sync(player);
    }

    static void giveItem(ServerPlayer player, ItemStack stack) {
        if (stack.is(ModItems.GRIMOIRE.get()) && GrimoireSlot.equip(player, stack)) {
            return;
        }
        if (stack.is(ModItems.BROOM.get()) && GrimoireSlot.equipIn(player, "broom", stack)) {
            return;
        }
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static final java.util.Set<UUID> ALTAR_BUSY = new java.util.HashSet<>();
    /** Duración total de la animación del altar en ticks (la entrega ocurre al final). */
    public static final int ALTAR_ANIM_TICKS = 170;

    /** Puntos mínimos de estanterías cerca del altar para que un libro te elija. */
    public static final int SHELF_POINTS_REQUIRED = 24;

    private static int shelfPoints(net.minecraft.world.level.block.Block block) {
        if (block == com.jetvalley.magiaclover.registry.ModBlocks.MAGIC_SHELF.get()) {
            return 3;
        }
        return block == Blocks.BOOKSHELF || block == Blocks.CHISELED_BOOKSHELF ? 1 : 0;
    }

    static int countShelfPoints(ServerLevel level, BlockPos altar) {
        int total = 0;
        int r = 7;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -3; dy <= 6; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    total += shelfPoints(level.getBlockState(altar.offset(dx, dy, dz)).getBlock());
                }
            }
        }
        return total;
    }

    static java.util.List<BlockPos> findShelves(ServerLevel level, BlockPos altar) {
        java.util.List<BlockPos> found = new java.util.ArrayList<>();
        int r = 7;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -3; dy <= 6; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos p = altar.offset(dx, dy, dz);
                    var block = level.getBlockState(p).getBlock();
                    if (shelfPoints(block) > 0) {
                        found.add(p);
                    }
                }
            }
        }
        java.util.Collections.shuffle(found, new java.util.Random(level.random.nextLong()));
        return found.size() > 12 ? new java.util.ArrayList<>(found.subList(0, 12)) : found;
    }

    public static void altarInteract(ServerPlayer player, BlockPos altar) {
        PlayerMagic magic = MagicCapability.of(player);
        ServerLevel level = player.serverLevel();

        if (player.getMainHandItem().is(ModItems.FORGET_INK.get())) {
            inkUse(player, altar, magic);
            return;
        }

        if (EvolutionRitual.interact(player, altar, magic)) {
            return;
        }
        if (magic.hasBook() && magic.leaves == 3 && magic.questStage >= 1 && magic.questStage < 3) {
            if (magic.questStage == 2) {
                startAscension(player, altar);
            } else {
                player.displayClientMessage(Component.literal("☘ Misión: " + questNameA(magic.bookType()) + " " + magic.questA + "/" + goalA(magic.bookType())
                        + " · " + questNameB(magic.bookType()) + " " + magic.questB + "/" + QUEST_B), true);
            }
            return;
        }
        if (magic.hasBook() && hasGrimoire(player) && magic.level >= BROOM_LEVEL && !magic.broomLearned) {
            broomRitual(player, altar);
            return;
        }
        if (magic.hasBook() && magic.broomLearned && !com.jetvalley.magiaclover.item.BroomItem.has(player)) {
            giveItem(player, new ItemStack(com.jetvalley.magiaclover.registry.ModItems.BROOM.get()));
            player.displayClientMessage(Component.literal("El altar te devuelve tu escoba."), true);
            return;
        }
        if (magic.hasBook()) {
            if (!hasGrimoire(player)) {
                giveItem(player, GrimoireItem.make(magic.bookType(), magic.leaves));
                player.displayClientMessage(Component.literal("El altar te devuelve tu grimorio."), true);
            } else {
                player.displayClientMessage(Component.literal(magic.leaves == 4 && !magic.evolved ? "Ya tienes un grimorio. Agáchate (Shift) y clic derecho para ofrecerlo y evolucionarlo." : "Ya tienes un grimorio. El libro te eligió una vez."), true);
            }
            return;
        }
        int shelves = countShelfPoints(level, altar);
        if (shelves < SHELF_POINTS_REQUIRED) {
            player.displayClientMessage(Component.literal("Los libros no despiertan: faltan estanterías (" + shelves + "/"
                    + SHELF_POINTS_REQUIRED + "). La estantería mágica vale el triple."), true);
            level.playSound(null, altar, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.6f, 0.5f);
            return;
        }
        if (!ALTAR_BUSY.add(player.getUUID())) {
            player.displayClientMessage(Component.literal("Los libros todavía te están eligiendo..."), true);
            return;
        }

        BookType[] pool = java.util.Arrays.stream(BookType.values()).filter(BookType::atAltar).toArray(BookType[]::new);
        BookType type = pool[level.random.nextInt(pool.length)];
        int leaves = level.random.nextFloat() < FOUR_LEAF_CHANCE ? 4 : 3;
        ModNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                        altar.getX() + 0.5, altar.getY() + 0.5, altar.getZ() + 0.5, 96.0, level.dimension())),
                new AltarAnimPacket(altar, player.getUUID(), type.id, leaves, level.random.nextLong(), findShelves(level, altar)));
        level.playSound(null, altar, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.5f, 0.8f);

        final Vec3 center = Vec3.atCenterOf(altar);
        ZoneManager.add(level, () -> center, ALTAR_ANIM_TICKS + 5, (lv, pos, age) -> {
            if (age == 138 && leaves == 4 && !player.isRemoved()) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(lv);
                if (bolt != null) {
                    bolt.moveTo(player.getX(), player.getY(), player.getZ());
                    bolt.setVisualOnly(true);
                    lv.addFreshEntity(bolt);
                }
            }
            if (age == ALTAR_ANIM_TICKS) {
                ALTAR_BUSY.remove(player.getUUID());
                if (!player.isRemoved() && !MagicCapability.of(player).hasBook()) {
                    finishAltar(player, type, leaves);
                }
            }
        });
    }


    // ---- v0.25: Tinta del Olvido (cambiar de libro; el anterior queda dormido con su progreso) ----
    private static final java.util.Map<UUID, Integer> INK_SEL = new HashMap<>();
    /** Espera entre cambios de libro: 10 minutos de juego. */
    public static final int INK_COOLDOWN_TICKS = 12000;

    private static java.util.List<Integer> dormantIds(PlayerMagic magic) {
        return new java.util.ArrayList<>(magic.dormant.keySet());
    }

    private static String dormantLabel(PlayerMagic magic, int bookId) {
        net.minecraft.nbt.CompoundTag t = magic.dormant.get(bookId);
        BookType bt = BookType.byId(bookId);
        if (t == null || bt == null) {
            return "?";
        }
        return bt.key + " · nivel " + Math.max(1, t.getInt("level")) + " · " + t.getInt("leaves") + " hojas"
                + (t.getBoolean("evolved") ? " · evolucionado" : "");
    }

    static void removeAll(ServerPlayer p, net.minecraft.world.item.Item item) {
        top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(p).resolve().ifPresent(h -> h.getCurios().values().forEach(sh -> {
            var st = sh.getStacks();
            for (int i = 0; i < st.getSlots(); i++) {
                if (st.getStackInSlot(i).is(item)) {
                    st.setStackInSlot(i, ItemStack.EMPTY);
                }
            }
        }));
        for (var list : java.util.List.of(p.getInventory().items, p.getInventory().offhand)) {
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).is(item)) {
                    list.set(i, ItemStack.EMPTY);
                }
            }
        }
    }

    /** Shift + clic con la tinta en el altar: recorre las opciones (0 = libro nuevo al azar, luego los dormidos). */
    public static void inkCycle(ServerPlayer player) {
        PlayerMagic magic = MagicCapability.of(player);
        java.util.List<Integer> ids = dormantIds(magic);
        if (ids.isEmpty()) {
            player.displayClientMessage(Component.literal("✦ No tienes libros dormidos. Clic derecho: un libro nuevo al azar.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return;
        }
        int sel = (INK_SEL.getOrDefault(player.getUUID(), 0) + 1) % (ids.size() + 1);
        INK_SEL.put(player.getUUID(), sel);
        if (sel == 0) {
            player.displayClientMessage(Component.literal("✦ Libro nuevo al azar · clic derecho para usar la tinta").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        } else {
            player.displayClientMessage(Component.literal("✦ Libro dormido " + sel + "/" + ids.size() + ": " + dormantLabel(magic, ids.get(sel - 1))
                    + " · clic derecho para despertarlo").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 1.2f);
    }

    private static void inkUse(ServerPlayer player, BlockPos altar, PlayerMagic magic) {
        ServerLevel level = player.serverLevel();
        if (!magic.hasBook()) {
            player.displayClientMessage(Component.literal("Todavía no tienes libro: el altar te elegirá a ti, sin tinta."), true);
            return;
        }
        if (!hasGrimoire(player)) {
            player.displayClientMessage(Component.literal("Lleva tu grimorio contigo para dormirlo."), true);
            return;
        }
        long now = player.server.overworld().getGameTime();
        if (now < magic.swapUntil && !player.getAbilities().instabuild) {
            long secs = (magic.swapUntil - now + 19) / 20;
            player.displayClientMessage(Component.literal("Tu libro aún está asentándose: espera " + (secs / 60) + " min " + (secs % 60) + " s.").withStyle(ChatFormatting.RED), true);
            return;
        }
        int shelves = countShelfPoints(level, altar);
        if (shelves < SHELF_POINTS_REQUIRED) {
            player.displayClientMessage(Component.literal("Los libros no despiertan: faltan estanterías (" + shelves + "/" + SHELF_POINTS_REQUIRED + ")."), true);
            return;
        }
        if (!ALTAR_BUSY.add(player.getUUID())) {
            player.displayClientMessage(Component.literal("Los libros todavía te están eligiendo..."), true);
            return;
        }
        java.util.List<Integer> ids = dormantIds(magic);
        int sel = INK_SEL.getOrDefault(player.getUUID(), 0);
        final int wakeId = sel >= 1 && sel <= ids.size() ? ids.get(sel - 1) : -1;
        final BookType type;
        final int leaves;
        if (wakeId >= 0) {
            type = BookType.byId(wakeId);
            leaves = Math.max(3, magic.dormant.get(wakeId).getInt("leaves"));
        } else {
            BookType[] pool = java.util.Arrays.stream(BookType.values())
                    .filter(BookType::atAltar)
                    .filter(b -> b.id != magic.book && !magic.dormant.containsKey(b.id))
                    .toArray(BookType[]::new);
            if (pool.length == 0) {
                ALTAR_BUSY.remove(player.getUUID());
                player.displayClientMessage(Component.literal("Ya conoces todos los libros del altar. Shift + clic con la tinta para despertar uno dormido."), true);
                return;
            }
            type = pool[level.random.nextInt(pool.length)];
            leaves = 3;
        }
        final int fromBook = magic.book;
        ModNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                        altar.getX() + 0.5, altar.getY() + 0.5, altar.getZ() + 0.5, 96.0, level.dimension())),
                new AltarAnimPacket(altar, player.getUUID(), type.id, leaves, level.random.nextLong(), findShelves(level, altar)));
        level.playSound(null, altar, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.5f, 0.5f);
        player.sendSystemMessage(Component.literal("✦ La tinta se derrama sobre el grimorio... tu libro se duerme.").withStyle(ChatFormatting.LIGHT_PURPLE));

        final Vec3 center = Vec3.atCenterOf(altar);
        ZoneManager.add(level, () -> center, ALTAR_ANIM_TICKS + 5, (lv, pos, age) -> {
            if (age == 138 && leaves == 4 && !player.isRemoved()) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(lv);
                if (bolt != null) {
                    bolt.moveTo(player.getX(), player.getY(), player.getZ());
                    bolt.setVisualOnly(true);
                    lv.addFreshEntity(bolt);
                }
            }
            if (age == ALTAR_ANIM_TICKS) {
                ALTAR_BUSY.remove(player.getUUID());
                finishInk(player, type, leaves, wakeId, fromBook);
            }
        });
    }

    private static void finishInk(ServerPlayer player, BookType type, int leaves, int wakeId, int fromBook) {
        PlayerMagic magic = MagicCapability.of(player);
        ItemStack ink = player.getMainHandItem();
        if (player.isRemoved() || !magic.hasBook() || magic.book != fromBook || !ink.is(ModItems.FORGET_INK.get())) {
            return;
        }
        if (!player.getAbilities().instabuild) {
            ink.shrink(1);
        }
        ServerLevel level = player.serverLevel();
        removeAll(player, ModItems.GRIMOIRE.get());
        removeAll(player, ModItems.BROOM.get());
        magic.drawn = false;
        if (wakeId >= 0) {
            magic.swapToDormant(wakeId);
            ItemStack book = GrimoireItem.make(type, magic.leaves);
            if (magic.evolved) {
                book.getOrCreateTag().putBoolean("evolved", true);
            }
            giveItem(player, book);
            if (magic.broomLearned) {
                giveItem(player, new ItemStack(ModItems.BROOM.get()));
            }
        } else {
            magic.dormant.put(fromBook, magic.sleepSnapshot());
            giveBook(player, type, leaves);
        }
        magic.swapUntil = player.server.overworld().getGameTime() + INK_COOLDOWN_TICKS;
        INK_SEL.remove(player.getUUID());
        level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
        level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.5, player.getZ(), 60, 0.6, 0.8, 0.6, 0.5);
        level.sendParticles(ParticleTypes.WITCH, player.getX(), player.getY() + 1.2, player.getZ(), 40, 0.5, 0.7, 0.5, 0.1);
        player.server.getPlayerList().broadcastSystemMessage(Component.literal("✦ ")
                .append(player.getDisplayName())
                .append(Component.literal(wakeId >= 0 ? " despertó su grimorio dormido: " : " dejó dormir su grimorio y recibió: "))
                .append(type.displayName())
                .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        player.sendSystemMessage(Component.literal(wakeId >= 0
                ? "Tu libro despierta con todo su progreso. El anterior queda dormido en el altar."
                : "Tu grimorio anterior queda dormido con todo su progreso. Puedes despertarlo con otra tinta.").withStyle(ChatFormatting.YELLOW));
        sync(player);
    }

    private static void finishAltar(ServerPlayer player, BookType type, int leaves) {
        ServerLevel level = player.serverLevel();
        giveBook(player, type, leaves);
        level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
        level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.5, player.getZ(),
                60, 0.6, 0.8, 0.6, 0.5);
        Component message = Component.literal("El grimorio eligió a ")
                .append(player.getDisplayName())
                .append(Component.literal(": " + leaves + " hojas, "))
                .append(type.displayName())
                .withStyle(leaves == 4 ? ChatFormatting.GOLD : ChatFormatting.GREEN);
        player.server.getPlayerList().broadcastSystemMessage(message, false);
    }

    /** Hechizos que se pueden cargar manteniendo R: más daño y alcance a cambio de más maná. */
    public static boolean chargeable(String id) {
        return switch (id) {
            case "canon_flor", "latigo_vides", "plumas_afiladas", "bandada_fugaz", "estampida_relampago", "rayo_cinetico" -> true;
            default -> false;
        };
    }

    /** Hechizos que se mantienen con R: los cargables y los que se apuntan antes de soltarlos. */
    public static boolean holdable(String id) {
        return chargeable(id) || "dionea_voraz".equals(id) || com.jetvalley.magiaclover.magic.spells.KingSpells.holdable(id);
    }

    /** Multiplicador de poder: 4 hojas hacen los hechizos más grandes y fuertes; la carga de R suma. */
    public static float power(PlayerMagic magic) {
        return (magic.leaves >= 4 ? 1.35f : 1.0f) * (1.0f + 0.8f * magic.charge);
    }

    public static void tryCast(ServerPlayer player, String spellId) {
        tryCast(player, spellId, 0f);
    }

    public static void tryCast(ServerPlayer player, String spellId, float charge) {
        PlayerMagic magic = MagicCapability.of(player);
        SpellDef def = Spells.get(spellId);
        if (def == null || !magic.hasBook() || def.book.id != magic.book || !magic.unlocked.contains(def.id)) {
            return;
        }
        if (!def.implemented()) {
            player.displayClientMessage(Component.literal("Este hechizo todavía está en desarrollo."), true);
            return;
        }
        if (!GrimoireSlot.isEquipped(player)) {
            player.displayClientMessage(Component.literal("Equipa tu grimorio en su ranura (inventario, pestaña de Curios)."), true);
            return;
        }

        if (!magic.drawn) {
            player.displayClientMessage(Component.literal("Saca tu grimorio primero (tecla C)."), true);
            return;
        }

        long now = player.serverLevel().getGameTime();
        Map<String, Long> cooldowns = COOLDOWNS.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
        long until = cooldowns.getOrDefault(def.id, 0L);
        if (now < until) {
            long seconds = (until - now + 19) / 20;
            player.displayClientMessage(Component.literal("Recarga: " + seconds + " s"), true);
            return;
        }

        boolean ultimate = def.kind == SpellKind.ULTIMATE;
        if (ultimate) {
            if (magic.leaves < 4) {
                player.displayClientMessage(Component.literal("Solo los grimorios de 4 hojas tienen ultimate."), true);
                return;
            }
            if (!magic.evolved) {
                player.displayClientMessage(Component.literal("Tu grimorio debe evolucionar en el altar (ofrenda del jefe de tu mazmorra).").withStyle(ChatFormatting.LIGHT_PURPLE), true);
                return;
            }
            if (player.getHealth() > player.getMaxHealth() * 0.5f && magic.ultCharge >= ULT_MAX) {
                player.displayClientMessage(Component.literal("Tu ultimate solo se libera con la mitad de tu vida o menos.").withStyle(ChatFormatting.RED), true);
                return;
            }
            if (magic.ultCharge < ULT_MAX) {
                player.displayClientMessage(Component.literal("Ultimate al " + (int) magic.ultCharge + " %. Daña, cura o derrota enemigos para cargarlo."), true);
                return;
            }
        }

        com.jetvalley.magiaclover.magic.spells.KingSpells.noteCharge(player, charge);
        magic.charge = (!ultimate && chargeable(def.id)) ? charge : 0f;
        int cost = ultimate ? 0 : Math.round(def.costFor(player, magic) * (1f + 0.6f * magic.charge));
        if (magic.mana < cost) {
            player.displayClientMessage(Component.literal("No tienes suficiente maná."), true);
            return;
        }

        int cooldown = def.caster.cast(player, magic, def);
        magic.charge = 0f;
        if (cooldown < 0) {
            return;
        }
        magic.mana -= cost;
        if (ultimate) {
            magic.ultCharge = 0;
        }
        cooldowns.put(def.id, now + cooldown);
        BookVisuals.markCast(player);
        CircleStyles.send(player, def);
        com.jetvalley.magiaclover.network.SpellAnimPacket.send(player, def.id);
        if (ultimate) {
            com.jetvalley.magiaclover.network.SpellAnimPacket.send(player, "title:" + def.id);
        }
        addXp(player, magic, 4);
        sync(player);
    }

    public static void tryUnlock(ServerPlayer player, String spellId) {
        PlayerMagic magic = MagicCapability.of(player);
        SpellDef def = Spells.get(spellId);
        if (def == null) {
            return;
        }
        String error = Spells.unlockError(magic, def);
        if (error != null) {
            player.displayClientMessage(Component.literal(error), true);
            return;
        }
        magic.unlocked.add(def.id);
        checkQuestStart(player);
        player.displayClientMessage(Component.literal("Desbloqueaste: ").append(def.name()), true);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS, 0.6f, 1.4f);
        sync(player);
    }

    public static void addXp(ServerPlayer player, PlayerMagic magic, int amount) {
        magic.xp += amount;
        boolean leveled = false;
        while (magic.xp >= magic.xpNeeded()) {
            magic.xp -= magic.xpNeeded();
            magic.level++;
            leveled = true;
        }
        if (leveled) {
            player.displayClientMessage(Component.literal("Tu grimorio subió al nivel " + magic.level + "."), false);
            if (magic.level >= BROOM_LEVEL && !magic.broomLearned) {
                player.sendSystemMessage(Component.literal("☘ Tu grimorio puede enseñarte a volar. Ve al altar con 8 de trigo, 4 palos, 4 plumas y 2 hilos.")
                        .withStyle(ChatFormatting.AQUA));
            }
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS, 0.8f, 1.0f);
        }
    }

    private MagicManager() {
    }
}
