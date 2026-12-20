package com.jetvalley.magiaclover.magic;

import com.jetvalley.magiaclover.item.GrimoireItem;
import com.jetvalley.magiaclover.network.ModNetwork;
import com.jetvalley.magiaclover.network.SyncPacket;
import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Lógica del lado del servidor: sorteo del libro, lanzar hechizos, desbloquear nodos, XP y maná. */
public final class MagicManager {
    /** Probabilidad de que el altar entregue un grimorio de 4 hojas. */
    public static final float FOUR_LEAF_CHANCE = 0.05f;

    private static final Map<UUID, Map<String, Long>> COOLDOWNS = new HashMap<>();

    public static void sync(ServerPlayer player) {
        PlayerMagic magic = MagicCapability.of(player);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncPacket(magic));
    }

    public static void clearRuntimeData() {
        COOLDOWNS.clear();
    }

    public static boolean hasGrimoire(ServerPlayer player) {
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
        sync(player);
    }

    private static void giveItem(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    public static void altarInteract(ServerPlayer player) {
        PlayerMagic magic = MagicCapability.of(player);
        ServerLevel level = player.serverLevel();

        if (magic.hasBook()) {
            if (!hasGrimoire(player)) {
                giveItem(player, GrimoireItem.make(magic.bookType(), magic.leaves));
                player.displayClientMessage(Component.literal("El altar te devuelve tu grimorio."), true);
            } else {
                player.displayClientMessage(Component.literal("Ya tienes un grimorio. El libro te eligió una vez."), true);
            }
            return;
        }

        BookType type = BookType.values()[level.random.nextInt(BookType.values().length)];
        int leaves = level.random.nextFloat() < FOUR_LEAF_CHANCE ? 4 : 3;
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

        if (leaves == 4) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(player.getX(), player.getY(), player.getZ());
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
        }
    }

    public static void tryCast(ServerPlayer player, String spellId) {
        PlayerMagic magic = MagicCapability.of(player);
        SpellDef def = Spells.get(spellId);
        if (def == null || !magic.hasBook() || def.book.id != magic.book || !magic.unlocked.contains(def.id)) {
            return;
        }
        if (!def.implemented()) {
            player.displayClientMessage(Component.literal("Este hechizo todavía está en desarrollo."), true);
            return;
        }
        if (!hasGrimoire(player)) {
            player.displayClientMessage(Component.literal("Necesitas tu grimorio en el inventario."), true);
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

        int cost = def.costFor(player, magic);
        if (magic.mana < cost) {
            player.displayClientMessage(Component.literal("No tienes suficiente maná."), true);
            return;
        }

        int cooldown = def.caster.cast(player, magic, def);
        if (cooldown < 0) {
            return;
        }
        magic.mana -= cost;
        cooldowns.put(def.id, now + cooldown);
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
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS, 0.8f, 1.0f);
        }
    }

    private MagicManager() {
    }
}
