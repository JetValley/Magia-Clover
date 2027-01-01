package com.jetvalley.magiaclover.magic;

import com.jetvalley.magiaclover.network.ShinFxPacket;
import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.List;
import java.util.UUID;

/**
 * Ritual de evolución: con Shift pones tu grimorio de 4 hojas sobre el altar (flota y absorbe la magia de las
 * estanterías); al hacer clic derecho con la reliquia del jefe de su mazmorra, la reliquia se mete girando en el libro
 * y este alcanza su máximo poder (requisito para la ultimate).
 */
public final class EvolutionRitual {
    /** Puntos de estantería (la mágica vale 3) necesarios para el ritual. */
    public static final int POINTS_REQUIRED = 60;
    private static final String TAG = "magia_evo";
    private static final int RITUAL_TICKS = 90;

    public static Item relicOf(BookType type) {
        return switch (type) {
            case PLANTAS -> ModItems.YGGRA_SEED.get();
            case CUERVOS -> ModItems.MORVATH_PLUME.get();
            case GODSPEED -> ModItems.KAIROS_SPARK.get();
            case REY_MALDITO -> ModItems.NOXAEL_EYE.get();
            case BARAJA -> ModItems.MAMMON_CHIP.get();
            case AGUA, MAREA -> ModItems.TIDE_PEARL.get();
        };
    }

    private static Entity findDisplay(ServerLevel lv, BlockPos altar) {
        AABB box = new AABB(altar).inflate(1.5, 0, 1.5).expandTowards(0, 3, 0);
        List<Entity> list = lv.getEntitiesOfClass(Entity.class, box, e -> e.getTags().contains(TAG));
        return list.isEmpty() ? null : list.get(0);
    }

    private static Entity spawnDisplay(ServerLevel lv, ItemStack stack, Vec3 pos, String extraTag, boolean smooth) {
        Entity e = EntityType.ITEM_DISPLAY.create(lv);
        if (e == null) {
            return null;
        }
        CompoundTag tag = new CompoundTag();
        e.saveWithoutId(tag);
        tag.put("item", stack.save(new CompoundTag()));
        tag.putString("item_display", "fixed");
        tag.putString("billboard", "fixed");
        tag.putInt("teleport_duration", smooth ? 2 : 0);
        e.load(tag);
        e.moveTo(pos.x, pos.y, pos.z, 0f, 0f);
        if (extraTag != null) {
            e.addTag(extraTag);
        }
        lv.addFreshEntity(e);
        return e;
    }

    private static ItemStack takeGrimoire(ServerPlayer p) {
        var inv = CuriosApi.getCuriosInventory(p).resolve();
        if (inv.isPresent()) {
            var found = inv.get().findFirstCurio(ModItems.GRIMOIRE.get());
            if (found.isPresent()) {
                var r = found.get();
                ItemStack s = r.stack().copy();
                inv.get().getStacksHandler(r.slotContext().identifier()).ifPresent(h -> h.getStacks().setStackInSlot(r.slotContext().index(), ItemStack.EMPTY));
                return s;
            }
        }
        for (var list : List.of(p.getInventory().items, p.getInventory().offhand)) {
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).is(ModItems.GRIMOIRE.get())) {
                    ItemStack s = list.get(i).copy();
                    list.set(i, ItemStack.EMPTY);
                    return s;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean eligible(PlayerMagic m) {
        return m.hasBook() && m.leaves == 4 && !m.evolved;
    }

    /** Devuelve true si el ritual se ocupó del clic. */
    public static boolean interact(ServerPlayer player, BlockPos altar, PlayerMagic magic) {
        ServerLevel lv = player.serverLevel();
        Entity disp = findDisplay(lv, altar);
        ItemStack held = player.getMainHandItem();
        if (disp != null && disp.getTags().contains("evo_gear")) {
            return gearInteract(player, altar, disp, held);
        }
        if (disp == null && isMagicPiece(held)) {
            return placeGear(player, altar, held);
        }
        if (disp != null && disp.getTags().contains("evo_" + player.getUUID())) {
            if (disp.getTags().contains("evo_busy")) {
                return true;
            }
            if (!held.isEmpty() && held.getItem() == relicOf(magic.bookType())) {
                held.shrink(1);
                begin(player, altar, disp, new ItemStack(relicOf(magic.bookType())), EvolutionRitual::finish);
            } else if (!held.isEmpty() && isRelic(held)) {
                player.displayClientMessage(Component.literal("Esa reliquia no pertenece a tu grimorio.").withStyle(ChatFormatting.RED), true);
            } else if (player.isShiftKeyDown()) {
                ItemStack back = ItemStack.of(disp.saveWithoutId(new CompoundTag()).getCompound("item"));
                disp.discard();
                MagicManager.giveItem(player, back);
                player.displayClientMessage(Component.literal("Recoges tu grimorio del altar."), true);
            } else {
                absorb(lv, altar, disp);
                player.displayClientMessage(Component.literal("El libro absorbe la magia... Ofrece la reliquia de " + bossName(magic.bookType())
                        + " con clic derecho (Shift: recuperar el libro).").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
            return true;
        }
        if (disp != null) {
            player.displayClientMessage(Component.literal("Otro grimorio reposa sobre este altar."), true);
            return true;
        }
        if (!eligible(magic)) {
            return false;
        }
        if (!held.isEmpty() && held.getItem() == relicOf(magic.bookType())) {
            player.displayClientMessage(Component.literal("Primero pon tu grimorio en el altar (Shift + clic derecho).").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return true;
        }
        if (!player.isShiftKeyDown() || !MagicManager.hasGrimoire(player)) {
            return false;
        }
        int pts = MagicManager.countShelfPoints(lv, altar);
        if (pts < POINTS_REQUIRED) {
            player.displayClientMessage(Component.literal("El libro necesita más magia para evolucionar: estanterías " + pts + "/" + POINTS_REQUIRED
                    + ". La estantería mágica vale el triple.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            lv.playSound(null, altar, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.6f, 0.5f);
            return true;
        }
        ItemStack book = takeGrimoire(player);
        if (book.isEmpty()) {
            return false;
        }
        Entity e = spawnDisplay(lv, book, Vec3.atBottomCenterOf(altar).add(0, 1.9, 0), TAG, false);
        if (e == null) {
            MagicManager.giveItem(player, book);
            return true;
        }
        e.addTag("evo_" + player.getUUID());
        lv.playSound(null, altar, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.4f, 0.7f);
        lv.playSound(null, altar, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8f, 1.6f);
        absorb(lv, altar, e);
        player.displayClientMessage(Component.literal("Tu grimorio flota sobre el altar y absorbe la magia. Ofrece la reliquia de "
                + bossName(magic.bookType()) + " con clic derecho.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    // ------------------------------------------------------------------ forja de armadura de mazmorra
    private static int pieceIdx(ItemStack s) {
        Item[] m = {ModItems.MAGIC_HELMET.get(), ModItems.MAGIC_CHESTPLATE.get(), ModItems.MAGIC_LEGGINGS.get(), ModItems.MAGIC_BOOTS.get()};
        for (int i = 0; i < 4; i++) {
            if (s.getItem() == m[i]) {
                return i;
            }
        }
        return -1;
    }

    private static boolean isMagicPiece(ItemStack s) {
        return !s.isEmpty() && pieceIdx(s) >= 0;
    }

    private static com.jetvalley.magiaclover.item.DungeonSet catalystSet(ItemStack s) {
        for (var set : com.jetvalley.magiaclover.item.DungeonSet.values()) {
            if (!s.isEmpty() && s.getItem() == ModItems.CATALYSTS.get(set.id).get()) {
                return set;
            }
        }
        return null;
    }

    private static boolean placeGear(ServerPlayer player, BlockPos altar, ItemStack held) {
        ServerLevel lv = player.serverLevel();
        int pts = MagicManager.countShelfPoints(lv, altar);
        if (pts < POINTS_REQUIRED) {
            player.displayClientMessage(Component.literal("El altar necesita más magia para forjar: estanterías " + pts + "/" + POINTS_REQUIRED
                    + ". La estantería mágica vale el triple.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            lv.playSound(null, altar, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.6f, 0.5f);
            return true;
        }
        ItemStack one = held.copy();
        one.setCount(1);
        Entity e = spawnDisplay(lv, one, Vec3.atBottomCenterOf(altar).add(0, 1.7, 0), TAG, false);
        if (e == null) {
            return true;
        }
        held.shrink(1);
        e.addTag("evo_gear");
        e.addTag("evo_" + player.getUUID());
        lv.playSound(null, altar, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.4f, 0.7f);
        lv.playSound(null, altar, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8f, 1.8f);
        absorb(lv, altar, e);
        player.displayClientMessage(Component.literal("La pieza flota y absorbe la magia. Ofrece el catalizador de una mazmorra con clic derecho.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    private static boolean gearInteract(ServerPlayer player, BlockPos altar, Entity disp, ItemStack held) {
        ServerLevel lv = player.serverLevel();
        if (!disp.getTags().contains("evo_" + player.getUUID())) {
            player.displayClientMessage(Component.literal("Otra pieza reposa sobre este altar."), true);
            return true;
        }
        if (disp.getTags().contains("evo_busy")) {
            return true;
        }
        var set = catalystSet(held);
        if (set != null) {
            ItemStack orig = ItemStack.of(disp.saveWithoutId(new CompoundTag()).getCompound("item"));
            int idx = pieceIdx(orig);
            if (idx < 0) {
                return true;
            }
            held.shrink(1);
            final ItemStack result = new ItemStack(ModItems.DUNGEON_ARMOR.get(set.id + "_" + com.jetvalley.magiaclover.item.DungeonSet.PIECES[idx]).get());
            begin(player, altar, disp, new ItemStack(ModItems.CATALYSTS.get(set.id).get()), (p, l, a, d, c) -> finishGear(p, l, a, d, c, result));
        } else if (player.isShiftKeyDown()) {
            ItemStack back = ItemStack.of(disp.saveWithoutId(new CompoundTag()).getCompound("item"));
            disp.discard();
            MagicManager.giveItem(player, back);
            player.displayClientMessage(Component.literal("Recoges la pieza del altar."), true);
        } else {
            absorb(lv, altar, disp);
            player.displayClientMessage(Component.literal("Ofrece el catalizador de una mazmorra (Shift: recuperar la pieza).").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        return true;
    }

    private static void finishGear(ServerPlayer player, ServerLevel lv, BlockPos altar, Entity disp, Vec3 center, ItemStack result) {
        ItemStack orig = ItemStack.of(disp.saveWithoutId(new CompoundTag()).getCompound("item"));
        disp.discard();
        if (orig.getTag() != null) {
            CompoundTag t = orig.getTag().copy();
            t.remove("Damage");
            result.setTag(t);
        }
        final net.minecraft.network.chat.MutableComponent resultName = result.getHoverName().copy();
        MagicManager.giveItem(player, result);
        lv.sendParticles(ParticleTypes.FLASH, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        lv.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 90, 0.3, 0.3, 0.3, 0.35);
        lv.sendParticles(ParticleTypes.ENCHANT, center.x, center.y, center.z, 60, 1.0, 1.0, 1.0, 1.0);
        lv.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, center.x, center.y, center.z, 40, 0.4, 0.4, 0.4, 0.5);
        lv.playSound(null, altar, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.6f, 0.7f);
        lv.playSound(null, altar, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 2.0f, 1.2f);
        lv.playSound(null, altar, SoundEvents.TOTEM_USE, SoundSource.BLOCKS, 1.4f, 1.0f);
        ShinFxPacket.send(lv, center, new ShinFxPacket(ShinFxPacket.SHAKE, Vec3.ZERO, Vec3.ZERO, 0.8f, 0, 40, 0));
        player.connection.send(new ClientboundSetTitlesAnimationPacket(6, 50, 20));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.literal("✦ FORJA ✦").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        player.connection.send(new ClientboundSetSubtitleTextPacket(resultName.withStyle(ChatFormatting.LIGHT_PURPLE)));
    }

    private static boolean isRelic(ItemStack s) {
        for (BookType t : BookType.values()) {
            if (s.getItem() == relicOf(t)) {
                return true;
            }
        }
        return false;
    }

    static String bossName(BookType t) {
        return switch (t) {
            case PLANTAS -> "Yggra";
            case CUERVOS -> "Morvath";
            case GODSPEED -> "Kairós";
            case REY_MALDITO -> "Noxael";
            case BARAJA -> "Mammón";
            case AGUA -> "el Leviatán";
            case MAREA -> "Ilhara";
        };
    }

    /** Lluvia continua de partículas desde las estanterías hacia el libro (10 minutos o hasta que se retire). */
    private static void absorb(ServerLevel lv, BlockPos altar, Entity disp) {
        final List<BlockPos> shelves = MagicManager.findShelves(lv, altar);
        final UUID id = disp.getUUID();
        ZoneManager.add(lv, () -> Vec3.atCenterOf(altar), 12000, (l, pos, age) -> {
            Entity d = l.getEntity(id);
            if (d == null || d.isRemoved()) {
                return;
            }
            if (age % 3 != 0) {
                return;
            }
            Vec3 t = d.position().add(0, 0.2, 0);
            for (BlockPos s : shelves) {
                if (l.random.nextInt(3) == 0) {
                    Vec3 from = Vec3.atCenterOf(s);
                    Vec3 dv = t.subtract(from);
                    l.sendParticles(ParticleTypes.ENCHANT, from.x, from.y, from.z, 0, dv.x, dv.y, dv.z, 1.0);
                }
            }
            double a = age * 0.2;
            l.sendParticles(ParticleTypes.END_ROD, t.x + Math.cos(a) * 0.5, t.y + Math.sin(age * 0.07) * 0.2, t.z + Math.sin(a) * 0.5, 0, 0, 0.02, 0, 1.0);
            d.setYRot(d.getYRot() + 6f);
        });
    }

    private interface Fin {
        void run(ServerPlayer p, ServerLevel l, BlockPos altar, Entity disp, Vec3 center);
    }

    private static void begin(ServerPlayer player, BlockPos altar, Entity disp, ItemStack relic, Fin fin) {
        ServerLevel lv = player.serverLevel();
        disp.addTag("evo_busy");
        final UUID bookId = disp.getUUID();
        final Vec3 center = disp.position();
        Entity rel = spawnDisplay(lv, relic, Vec3.atCenterOf(player.blockPosition()).add(0, 1.2, 0).with(net.minecraft.core.Direction.Axis.Y, center.y), "magia_evo_relic", true);
        if (rel == null) {
            disp.removeTag("evo_busy");
            return;
        }
        final UUID relId = rel.getUUID();
        final Vec3 start = rel.position();
        lv.playSound(null, altar, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.5f, 0.6f);
        ZoneManager.add(lv, () -> center, RITUAL_TICKS + 2, (l, pos, age) -> {
            Entity r = l.getEntity(relId);
            Entity b = l.getEntity(bookId);
            if (b == null || b.isRemoved()) {
                if (r != null) {
                    r.discard();
                }
                return;
            }
            if (age < RITUAL_TICKS && r != null) {
                double k = Math.min(1.0, age / (double) (RITUAL_TICKS - 8));
                double ease = k * k * (3 - 2 * k);
                double rad = (1.0 - ease) * 2.4;
                double ang = age * 0.45 + ease * 6.0;
                Vec3 target = new Vec3(center.x + Math.cos(ang) * rad, center.y + 0.1 + Math.sin(age * 0.2) * 0.15 * (1 - ease), center.z + Math.sin(ang) * rad);
                Vec3 p = start.lerp(target, Math.min(1.0, age / 14.0));
                r.setPos(p.x, p.y, p.z);
                r.setYRot((float) (age * 28));
                l.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.01);
                if (age % 4 == 0) {
                    l.sendParticles(ParticleTypes.ENCHANT, p.x, p.y, p.z, 4, 0.3, 0.3, 0.3, 0.5);
                    l.playSound(null, BlockPos.containing(p), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.9f, 0.6f + (float) ease * 1.4f);
                }
                b.setYRot(b.getYRot() + 6f + (float) ease * 24f);
                return;
            }
            if (age >= RITUAL_TICKS) {
                if (r != null) {
                    r.discard();
                }
                fin.run(player, l, altar, b, center);
            }
        });
    }

    private static void finish(ServerPlayer player, ServerLevel lv, BlockPos altar, Entity disp, Vec3 center) {
        ItemStack book = ItemStack.of(disp.saveWithoutId(new CompoundTag()).getCompound("item"));
        disp.discard();
        book.getOrCreateTag().putBoolean("evolved", true);
        PlayerMagic magic = MagicCapability.of(player);
        magic.evolved = true;
        MagicManager.giveItem(player, book);
        MagicManager.sync(player);
        lv.sendParticles(ParticleTypes.FLASH, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        lv.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 120, 0.3, 0.3, 0.3, 0.45);
        lv.sendParticles(ParticleTypes.ENCHANT, center.x, center.y, center.z, 80, 1.0, 1.0, 1.0, 1.2);
        lv.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, center.x, center.y, center.z, 60, 0.4, 0.4, 0.4, 0.6);
        lv.playSound(null, altar, SoundEvents.WITHER_SPAWN, SoundSource.BLOCKS, 3.0f, 0.55f);
        lv.playSound(null, altar, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 6.0f, 0.5f);
        lv.playSound(null, altar, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 2.0f, 1.0f);
        lv.playSound(null, altar, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 2.5f, 0.5f);
        ShinFxPacket.send(lv, center, new ShinFxPacket(ShinFxPacket.SHAKE, Vec3.ZERO, Vec3.ZERO, 1.6f, 0, 70, 0));
        for (ServerPlayer sp : lv.getPlayers(p -> p.distanceToSqr(center) < 48 * 48)) {
            sp.connection.send(new ClientboundSetTitlesAnimationPacket(8, 70, 30));
            sp.connection.send(new ClientboundSetTitleTextPacket(Component.literal("✦ DESPERTAR ✦").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
            sp.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sp == player ? "El grimorio despertó: alcanzó su máximo poder" : player.getName().getString() + " ha despertado su grimorio").withStyle(ChatFormatting.LIGHT_PURPLE)));
        }
    }

    private EvolutionRitual() {
    }
}
