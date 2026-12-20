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

    public static final float ULT_MAX = 100f;
    public static final float CHARGE_PER_DAMAGE = 0.5f;
    public static final float CHARGE_PER_HEAL = 0.8f;
    public static final float CHARGE_PER_KILL = 3.0f;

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
        float needed = required == BookType.PLANTAS ? HEAL_FOR_SECRET : PLAGUE_KILLS_FOR_SECRET;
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
        sync(player);
    }

    private static void giveItem(ServerPlayer player, ItemStack stack) {
        if (stack.is(ModItems.GRIMOIRE.get()) && GrimoireSlot.equip(player, stack)) {
            return;
        }
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static final java.util.Set<UUID> ALTAR_BUSY = new java.util.HashSet<>();
    /** Duración total de la animación del altar en ticks (la entrega ocurre al final). */
    public static final int ALTAR_ANIM_TICKS = 170;

    private static java.util.List<BlockPos> findShelves(ServerLevel level, BlockPos altar) {
        java.util.List<BlockPos> found = new java.util.ArrayList<>();
        int r = 7;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -3; dy <= 6; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos p = altar.offset(dx, dy, dz);
                    var block = level.getBlockState(p).getBlock();
                    if (block == Blocks.BOOKSHELF || block == Blocks.CHISELED_BOOKSHELF) {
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

        if (magic.hasBook()) {
            if (!hasGrimoire(player)) {
                giveItem(player, GrimoireItem.make(magic.bookType(), magic.leaves));
                player.displayClientMessage(Component.literal("El altar te devuelve tu grimorio."), true);
            } else {
                player.displayClientMessage(Component.literal("Ya tienes un grimorio. El libro te eligió una vez."), true);
            }
            return;
        }
        if (!ALTAR_BUSY.add(player.getUUID())) {
            player.displayClientMessage(Component.literal("Los libros todavía te están eligiendo..."), true);
            return;
        }

        BookType type = BookType.values()[level.random.nextInt(BookType.values().length)];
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
            case "canon_flor", "latigo_vides", "plumas_afiladas", "bandada_fugaz" -> true;
            default -> false;
        };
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
            if (magic.ultCharge < ULT_MAX) {
                player.displayClientMessage(Component.literal("Ultimate al " + (int) magic.ultCharge + " %. Daña, cura o derrota enemigos para cargarlo."), true);
                return;
            }
        }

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
