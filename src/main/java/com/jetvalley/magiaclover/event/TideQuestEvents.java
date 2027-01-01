package com.jetvalley.magiaclover.event;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.magic.TideQuest;
import com.jetvalley.magiaclover.magic.TideRite;
import com.jetvalley.magiaclover.registry.ModItems;
import com.jetvalley.magiaclover.world.ArcaneForest;
import com.jetvalley.magiaclover.world.DungeonData;
import com.jetvalley.magiaclover.world.DungeonManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Misión de Marea: pedestales de las Lágrimas, la fuente del Bosque Arcano, el aura del rito y el rito mismo. */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID)
public final class TideQuestEvents {
    private static final long FOREST_KEY = 0x5A00000000000000L;

    private TideQuestEvents() {
    }

    // ------------------------------------------------------------ pedestales
    public static boolean isPedestalTop(Level lv, BlockPos p) {
        return lv.getBlockState(p).is(Blocks.SEA_LANTERN) && lv.getBlockState(p.below()).is(Blocks.CRYING_OBSIDIAN)
                && lv.getBlockState(p.below(2)).is(Blocks.CHISELED_QUARTZ_BLOCK);
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel().isClientSide || e.getHand() != InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer sp)) {
            return;
        }
        ServerLevel lv = (ServerLevel) e.getLevel();
        BlockPos top = null;
        for (int i = 0; i < 3; i++) {
            BlockPos c = e.getPos().above(i);
            if (isPedestalTop(lv, c)) {
                top = c;
                break;
            }
        }
        if (top == null) {
            return;
        }
        int bit;
        if (lv.dimension().equals(DungeonManager.DIM_ABISMO)) {
            bit = TideQuest.TEAR_TEMPLE;
        } else if (lv.dimension().equals(Level.OVERWORLD)) {
            bit = lv.getBiome(top).is(ArcaneForest.BIOME) ? TideQuest.TEAR_FOREST : TideQuest.TEAR_SEA;
        } else {
            return;
        }
        e.setCanceled(true);
        if (TideQuest.stage(sp) < 1) {
            sp.displayClientMessage(Component.translatable("msg.magiaclover.tide_tear_need_quest"), true);
            return;
        }
        if (TideQuest.hasTear(sp, bit)) {
            sp.displayClientMessage(Component.translatable("msg.magiaclover.tide_tear_have"), true);
            return;
        }
        if (bit == TideQuest.TEAR_FOREST) {
            long dt = lv.getDayTime() % 24000;
            boolean night = dt >= 13000 && dt <= 23000;
            if (!night || !lv.isRaining()) {
                sp.displayClientMessage(Component.translatable("msg.magiaclover.tide_tear_night"), true);
                lv.sendParticles(ParticleTypes.FALLING_WATER, top.getX() + 0.5, top.getY() + 1.2, top.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0);
                return;
            }
        }
        TideQuest.addTear(sp, bit);
        ItemStack t = new ItemStack(ModItems.TIDE_TEAR.get());
        if (!sp.getInventory().add(t)) {
            sp.drop(t, false);
        }
        int n = Integer.bitCount(TideQuest.tears(sp));
        lv.playSound(null, top, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 3.0f, 0.6f);
        lv.playSound(null, top, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 0.5f);
        lv.sendParticles(ParticleTypes.SPLASH, top.getX() + 0.5, top.getY() + 1.4, top.getZ() + 0.5, 60, 0.3, 0.5, 0.3, 0.3);
        lv.sendParticles(ParticleTypes.END_ROD, top.getX() + 0.5, top.getY() + 1.4, top.getZ() + 0.5, 20, 0.2, 0.4, 0.2, 0.05);
        sp.displayClientMessage(Component.translatable("msg.magiaclover.tide_tear_got", n), false);
    }

    // ------------------------------------------------------------ bucle del servidor
    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        var server = e.getServer();
        TideRite.tick(server);
        long t = server.overworld().getGameTime();
        if (t % 100 == 7) {
            ServerLevel ow = server.overworld();
            for (ServerPlayer sp : ow.players()) {
                if (sp.isSpectator() || TideQuest.stage(sp) < 1 || TideQuest.hasTear(sp, TideQuest.TEAR_FOREST)) {
                    continue;
                }
                if (ow.getBiome(sp.blockPosition()).is(ArcaneForest.BIOME)) {
                    ensureFountain(ow, sp);
                }
            }
        }
        if (t % 6 == 0) {
            for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                if (TideQuest.flag(sp, "aura_on") && MagicCapability.of(sp).book == BookType.MAREA.id && !sp.isSpectator()) {
                    aura(sp, t);
                }
            }
        }
        if (t % 20 == 3) {
            // brillo de los pedestales cercanos (solo pistas visuales)
            for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                if (TideQuest.stage(sp) < 1 || TideQuest.tears(sp) == 7) {
                    continue;
                }
                ServerLevel lv = sp.serverLevel();
                BlockPos c = sp.blockPosition();
                for (int dx = -8; dx <= 8; dx += 1) {
                    for (int dz = -8; dz <= 8; dz += 1) {
                        for (int dy = -4; dy <= 4; dy++) {
                            BlockPos p = c.offset(dx, dy, dz);
                            if (lv.getBlockState(p).is(Blocks.SEA_LANTERN) && isPedestalTop(lv, p)) {
                                lv.sendParticles(ParticleTypes.GLOW, p.getX() + 0.5, p.getY() + 1.2, p.getZ() + 0.5, 1, 0.25, 0.3, 0.25, 0.01);
                            }
                        }
                    }
                }
            }
        }
    }

    private static void aura(ServerPlayer sp, long t) {
        ServerLevel lv = sp.serverLevel();
        double a = t * 0.18;
        for (int i = 0; i < 3; i++) {
            double ang = a + i * Math.PI * 2 / 3;
            lv.sendParticles(ParticleTypes.BUBBLE_POP, sp.getX() + Math.cos(ang) * 0.9, sp.getY() + 0.9 + Math.sin(a * 1.3 + i) * 0.5, sp.getZ() + Math.sin(ang) * 0.9, 1, 0, 0, 0, 0);
        }
        lv.sendParticles(ParticleTypes.DRIPPING_WATER, sp.getX(), sp.getY() + 1.9, sp.getZ(), 1, 0.35, 0.05, 0.35, 0);
        if (t % 24 == 0) {
            lv.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 1, 0.5, 0.7, 0.5, 0.01);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            TideRite.restoreBook(sp);
        }
    }

    // ------------------------------------------------------------ fuente del bosque
    private static void ensureFountain(ServerLevel ow, ServerPlayer sp) {
        DungeonData d = DungeonData.get(ow.getServer());
        long cx = Math.floorDiv(sp.getBlockX(), 320), cz = Math.floorDiv(sp.getBlockZ(), 320);
        long key = FOREST_KEY | ((cx & 0xFFFFFFL) << 24) | (cz & 0xFFFFFFL);
        if (d.processedRegions.contains(key)) {
            return;
        }
        RandomSource r = ow.random;
        for (int tries = 0; tries < 6; tries++) {
            double a = r.nextDouble() * Math.PI * 2;
            double dist = 24 + r.nextDouble() * 26;
            int x = (int) Math.round(sp.getX() + Math.cos(a) * dist), z = (int) Math.round(sp.getZ() + Math.sin(a) * dist);
            if (!ow.hasChunksAt(x - 6, z - 6, x + 6, z + 6)) {
                continue;
            }
            int y = ow.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            BlockPos ground = new BlockPos(x, y - 1, z);
            if (!ow.getBiome(ground).is(ArcaneForest.BIOME) || !ow.getBlockState(ground).getFluidState().isEmpty()) {
                continue;
            }
            buildFountain(ow, x, z);
            d.processedRegions.add(key);
            d.setDirty();
            return;
        }
    }

    /** Fuente de la Lágrima del Bosque Arcano: anillo de cuarzo, cuatro varas de luz y el pedestal con la firma. */
    public static void buildFountain(ServerLevel lv, int x, int z) {
        int y0 = lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 5.2) {
                    continue;
                }
                for (int dy = 0; dy <= 8; dy++) {
                    BlockPos p = new BlockPos(x + dx, y0 + dy, z + dz);
                    if (!lv.getBlockState(p).isAir()) {
                        lv.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                    }
                }
                for (int dy = 1; dy <= 3; dy++) {
                    BlockPos p = new BlockPos(x + dx, y0 - dy, z + dz);
                    if (lv.getBlockState(p).isAir() || !lv.getBlockState(p).getFluidState().isEmpty()) {
                        lv.setBlock(p, Blocks.STONE_BRICKS.defaultBlockState(), 2 | 16);
                    }
                }
                boolean ring = d >= 2.4 && d <= 3.6;
                boolean pool = d >= 1.3 && d < 2.4;
                lv.setBlock(new BlockPos(x + dx, y0 - 1, z + dz), pool ? Blocks.WATER.defaultBlockState()
                        : ring ? Blocks.QUARTZ_BRICKS.defaultBlockState() : (d < 5 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.MOSS_BLOCK.defaultBlockState()), 2 | 16);
                if (pool) {
                    lv.setBlock(new BlockPos(x + dx, y0 - 2, z + dz), Blocks.PRISMARINE_BRICKS.defaultBlockState(), 2 | 16);
                }
            }
        }
        lv.setBlock(new BlockPos(x, y0 - 1, z), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState(), 2 | 16);
        lv.setBlock(new BlockPos(x, y0, z), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState(), 2 | 16);
        lv.setBlock(new BlockPos(x, y0 + 1, z), Blocks.CRYING_OBSIDIAN.defaultBlockState(), 2 | 16);
        lv.setBlock(new BlockPos(x, y0 + 2, z), Blocks.SEA_LANTERN.defaultBlockState(), 2 | 16);
        for (int[] c : new int[][]{{4, 0}, {-4, 0}, {0, 4}, {0, -4}}) {
            for (int dy = 0; dy < 4; dy++) {
                lv.setBlock(new BlockPos(x + c[0], y0 + dy, z + c[1]), dy == 3 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.QUARTZ_PILLAR.defaultBlockState(), 2 | 16);
            }
        }
        lv.sendParticles(ParticleTypes.GLOW, x + 0.5, y0 + 3, z + 0.5, 20, 1.5, 1, 1.5, 0.02);
    }
}
