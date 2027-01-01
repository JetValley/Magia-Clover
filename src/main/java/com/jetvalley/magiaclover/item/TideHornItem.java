package com.jetvalley.magiaclover.item;

import com.jetvalley.magiaclover.magic.TideQuest;
import com.jetvalley.magiaclover.world.DungeonData;
import com.jetvalley.magiaclover.world.DungeonManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/** Cuerno de la Marea Primera: al tocarlo el grupo cercano es llamado al Santuario del Dragón. */
public class TideHornItem extends Item {
    public TideHornItem(Properties p) {
        super(p);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.TOOT_HORN;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 50;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level lv, Player p, InteractionHand hand) {
        ItemStack st = p.getItemInHand(hand);
        if (!(p instanceof ServerPlayer sp)) {
            p.startUsingItem(hand);
            return InteractionResultHolder.consume(st);
        }
        if (TideQuest.stage(sp) < 1) {
            sp.displayClientMessage(Component.translatable("msg.magiaclover.tide_horn_silent"), true);
            return InteractionResultHolder.fail(st);
        }
        if (!lv.dimension().equals(Level.OVERWORLD)) {
            sp.displayClientMessage(Component.translatable("msg.magiaclover.tide_horn_world"), true);
            return InteractionResultHolder.fail(st);
        }
        p.startUsingItem(hand);
        lv.playSound(null, p.blockPosition(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(2).get(), SoundSource.PLAYERS, 6.0f, 0.7f);
        return InteractionResultHolder.consume(st);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack st, Level lv, LivingEntity user) {
        if (lv.isClientSide || !(user instanceof ServerPlayer sp)) {
            return st;
        }
        ServerLevel sl = (ServerLevel) lv;
        sp.getCooldowns().addCooldown(this, 200);
        List<ServerPlayer> group = new ArrayList<>();
        for (ServerPlayer o : sl.players()) {
            if (o.isAlive() && !o.isSpectator() && o.distanceToSqr(sp) < 16 * 16) {
                group.add(o);
            }
        }
        var server = sl.getServer();
        DungeonData d = DungeonData.get(server);
        DungeonData.Instance inst = null;
        for (DungeonData.Instance in : d.instances) {
            if (in.theme == 6 && !in.bossDead) {
                inst = in;
                break;
            }
        }
        if (inst == null) {
            inst = DungeonManager.create(server, 6, sp.blockPosition());
        }
        sl.playSound(null, sp.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 3.0f, 0.5f);
        for (ServerPlayer o : group) {
            if (TideQuest.stage(o) == 1) {
                TideQuest.setStage(o, 2);
            }
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, o.getX(), o.getY() + 1, o.getZ(), 80, 0.8, 1.2, 0.8, 0.4);
            o.displayClientMessage(Component.translatable("msg.magiaclover.tide_horn_summon"), true);
            DungeonManager.enter(o, inst);
        }
        return st;
    }
}
