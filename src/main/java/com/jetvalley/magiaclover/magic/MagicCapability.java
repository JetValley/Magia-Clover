package com.jetvalley.magiaclover.magic;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

public final class MagicCapability {
    public static final Capability<PlayerMagic> CAP = CapabilityManager.get(new CapabilityToken<>() {
    });

    public static PlayerMagic of(Player player) {
        return player.getCapability(CAP).resolve().orElseGet(PlayerMagic::new);
    }

    public static class Provider implements ICapabilitySerializable<CompoundTag> {
        private final PlayerMagic magic = new PlayerMagic();
        private final LazyOptional<PlayerMagic> optional = LazyOptional.of(() -> magic);

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
            return cap == CAP ? optional.cast() : LazyOptional.empty();
        }

        @Override
        public CompoundTag serializeNBT() {
            return magic.save();
        }

        @Override
        public void deserializeNBT(CompoundTag tag) {
            magic.load(tag);
        }
    }

    private MagicCapability() {
    }
}
