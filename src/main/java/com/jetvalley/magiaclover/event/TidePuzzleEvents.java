package com.jetvalley.magiaclover.event;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.world.DungeonData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Acertijo de las mareas del Templo Sumergido: tres fuentes que hay que activar en el orden del mural. */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID)
public final class TidePuzzleEvents {
    private static final String[] COLOR_KEYS = {"tide.white", "tide.light_blue", "tide.blue"};

    private TidePuzzleEvents() {
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel().isClientSide || e.getHand() != InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer sp)) {
            return;
        }
        ServerLevel lv = (ServerLevel) e.getLevel();
        DungeonData d = DungeonData.get(lv.getServer());
        BlockPos pos = e.getPos();
        for (DungeonData.Instance in : d.instances) {
            if (in.theme != 5 || in.tide.isEmpty()) {
                continue;
            }
            for (int[] f : in.tide) {
                if (f[0] == 0 && f[1] == pos.getX() && f[3] == pos.getZ() && pos.getY() >= f[2] && pos.getY() <= f[2] + 2) {
                    e.setCanceled(true);
                    press(lv, d, in, f, sp);
                    return;
                }
            }
        }
    }

    private static int[] order(DungeonData.Instance in) {
        for (int[] t : in.tide) {
            if (t[0] == 2) {
                return t;
            }
        }
        return null;
    }

    private static void press(ServerLevel lv, DungeonData d, DungeonData.Instance in, int[] f, ServerPlayer sp) {
        int[] ord = order(in);
        if (ord == null) {
            return;
        }
        double x = f[1] + 0.5, y = f[2] + 3.2, z = f[3] + 0.5;
        if (ord[4] == 1) {
            sp.displayClientMessage(Component.translatable("msg.magiaclover.tide_open"), true);
            return;
        }
        int color = f[4];
        if (ord[1 + in.tideProgress] == color) {
            in.tideProgress++;
            lv.playSound(null, x, y, z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 2.0f, 0.7f + 0.3f * in.tideProgress);
            lv.sendParticles(ParticleTypes.SPLASH, x, y - 0.5, z, 60, 0.4, 0.6, 0.4, 0.3);
            lv.sendParticles(ParticleTypes.GLOW, x, y - 0.5, z, 25, 0.5, 0.8, 0.5, 0.05);
            sp.displayClientMessage(Component.translatable("msg.magiaclover.tide_ok_" + in.tideProgress), true);
            if (in.tideProgress >= 3) {
                in.tideProgress = 0;
                ord[4] = 1;
                d.setDirty();
                openSeal(lv, in, sp);
            }
        } else {
            boolean had = in.tideProgress > 0;
            in.tideProgress = 0;
            lv.playSound(null, x, y, z, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, SoundSource.BLOCKS, 1.5f, 0.6f);
            lv.sendParticles(ParticleTypes.SMOKE, x, y - 0.5, z, 20, 0.3, 0.4, 0.3, 0.02);
            sp.displayClientMessage(Component.translatable(had ? "msg.magiaclover.tide_wrong_reset" : "msg.magiaclover.tide_wrong", Component.translatable(COLOR_KEYS[color])), true);
        }
    }

    private static void openSeal(ServerLevel lv, DungeonData.Instance in, ServerPlayer sp) {
        for (int[] s : in.tide) {
            if (s[0] == 1) {
                for (int x = s[1]; x <= s[4]; x++) {
                    for (int y = s[2]; y <= s[5]; y++) {
                        for (int z = s[3]; z <= s[6]; z++) {
                            lv.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
                double cx = (s[1] + s[4]) / 2.0 + 0.5, cz = (s[3] + s[6]) / 2.0 + 0.5;
                lv.playSound(null, cx, s[2], cz, SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.BLOCKS, 1.2f, 0.7f);
                lv.playSound(null, cx, s[2], cz, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2f, 0.6f);
                lv.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, cx, s[2] + 0.2, cz, 120, 1.2, 0.3, 1.2, 0.4);
                lv.sendParticles(ParticleTypes.END_ROD, cx, s[2] + 0.5, cz, 60, 1.2, 1.0, 1.2, 0.1);
            }
        }
        for (ServerPlayer p : lv.players()) {
            if (p.distanceToSqr(sp) < 900) {
                p.displayClientMessage(Component.translatable("msg.magiaclover.tide_seal"), false);
            }
        }
    }

    /** Las fuentes gotean agua y brillan mientras hay alguien cerca. */
    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.getServer().getTickCount() % 10 != 0) {
            return;
        }
        DungeonData d = DungeonData.get(e.getServer());
        for (DungeonData.Instance in : d.instances) {
            if (in.theme != 5 || in.tide.isEmpty()) {
                continue;
            }
            for (int[] f : in.tide) {
                if (f[0] != 0) {
                    continue;
                }
                for (ServerLevel lv : e.getServer().getAllLevels()) {
                    if (lv.players().isEmpty()) {
                        continue;
                    }
                    BlockPos p = new BlockPos(f[1], f[2], f[3]);
                    boolean near = false;
                    for (ServerPlayer sp : lv.players()) {
                        if (sp.blockPosition().distSqr(p) < 400) {
                            near = true;
                            break;
                        }
                    }
                    if (near) {
                        lv.sendParticles(ParticleTypes.FALLING_WATER, f[1] + 0.5, f[2] + 3.0, f[3] + 0.5, 3, 0.15, 0.05, 0.15, 0);
                        lv.sendParticles(ParticleTypes.DRIPPING_WATER, f[1] + 0.5, f[2] + 2.6, f[3] + 0.5, 1, 0.3, 0.1, 0.3, 0);
                    }
                }
            }
        }
    }
}
