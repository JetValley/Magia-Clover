package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.world.TowerBuilder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/** Portal de salida: un libro gigante abierto que aparece al vencer al Guardián y lleva a la puerta de la torre. */
public class BookPortalEntity extends Entity {
    public static final int LIFETIME = 6000;
    /** Si es >= 0, este libro es la salida de esa mazmorra (en vez de la salida de la torre). */
    public int exitInstance = -1;
    /** Tiempo de juego (no de carga) en que apareció: el portal caduca aunque nadie esté cerca. */
    public long bornGameTime = -1;
    /** Línea de tiempo (ticks): baja, se endereza y abre, pasa las hojas y forma el portal. */
    public static final int T_DESCEND = 110;
    public static final int T_STAND = 105;
    public static final int T_OPEN = 125;
    public static final int T_FLIP = 170;
    public static final int T_PORTAL = 235;
    public static final int T_ACTIVE = 275;
    public static final float DROP = 50f;
    /** Giro (grados) con el que el libro se encara hacia el centro de la torre. */
    public float faceYaw = 90f;

    public BookPortalEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        tickCount = tag.getInt("age");
        bornGameTime = tag.contains("born") ? tag.getLong("born") : -1;
        exitInstance = tag.contains("exitInstance") ? tag.getInt("exitInstance") : -1;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("age", tickCount);
        tag.putLong("born", bornGameTime);
        tag.putInt("exitInstance", exitInstance);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (tickCount < T_DESCEND && tickCount % 2 == 0) {
                double h = getY() + 1.9 + (1 - Math.min(1.0, tickCount / (double) T_DESCEND)) * DROP;
                level().addParticle(ParticleTypes.END_ROD, getX() + (random.nextDouble() - 0.5), h, getZ() + (random.nextDouble() - 0.5), 0, -0.05, 0);
                level().addParticle(ParticleTypes.ENCHANT, getX() + (random.nextDouble() - 0.5) * 3, h + random.nextDouble() * 2, getZ() + (random.nextDouble() - 0.5) * 3, 0, 0.3, 0);
            }
            if (tickCount < T_ACTIVE) {
                return;
            }
            double a = tickCount * 0.25;
            for (int i = 0; i < 2; i++) {
                double ang = a + i * Math.PI;
                level().addParticle(ParticleTypes.ENCHANT, getX() + Math.cos(ang) * 2.2, getY() + 0.3, getZ() + Math.sin(ang) * 2.2,
                        -Math.cos(ang) * 0.3, 0.8, -Math.sin(ang) * 0.3);
            }
            if (tickCount % 2 == 0) {
                level().addParticle(ParticleTypes.END_ROD, getX() + (random.nextDouble() - 0.5) * 2.4, getY() + 0.5, getZ() + (random.nextDouble() - 0.5) * 2.4,
                        0, 0.12, 0);
            }
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        if (bornGameTime < 0) {
            bornGameTime = sl.getGameTime() - tickCount;
        }
        if (tickCount >= LIFETIME || sl.getGameTime() - bornGameTime >= LIFETIME) {
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 40, 1.2, 1.0, 1.2, 0.05);
            sl.playSound(null, blockPosition(), SoundEvents.BOOK_PUT, SoundSource.BLOCKS, 2.0f, 0.6f);
            discard();
            return;
        }
        if (tickCount == T_DESCEND) {
            sl.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.BLOCKS, 2.0f, 0.6f);
        }
        if (tickCount == T_FLIP) {
            sl.playSound(null, blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 2.0f, 0.7f);
        }
        if (tickCount > T_FLIP && tickCount < T_PORTAL && tickCount % 7 == 0) {
            sl.playSound(null, blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 2.0f, 0.8f + random.nextFloat() * 0.4f);
        }
        if (tickCount == T_PORTAL) {
            sl.playSound(null, blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.2f, 1.4f);
        }
        if (tickCount < T_ACTIVE) {
            return;
        }
        for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(1.4, 1.6, 1.4))) {
            if (p instanceof ServerPlayer sp && !sp.isSpectator() && exitInstance >= 0) {
                com.jetvalley.magiaclover.world.DungeonManager.leave(sp, exitInstance);
                sl.playSound(null, sp.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.5f, 1.2f);
            } else if (p instanceof ServerPlayer sp && !sp.isSpectator()) {
                TowerBuilder.unseal(sl.getServer().overworld());
                var td = com.jetvalley.magiaclover.world.TowerData.get(sl.getServer().overworld());
                var c = td.center;
                sp.teleportTo(sl.getServer().overworld(), c.getX() + 0.5, td.floorY + 1, c.getZ() + 19.5, 0, 0);
                sp.displayClientMessage(Component.literal("☘ El libro te devuelve al exterior."), true);
                sl.playSound(null, sp.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.5f, 1.2f);
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && level() instanceof ServerLevel sl && exitInstance < 0) {
            TowerBuilder.unseal(sl.getServer().overworld());
        }
        super.remove(reason);
    }
}
