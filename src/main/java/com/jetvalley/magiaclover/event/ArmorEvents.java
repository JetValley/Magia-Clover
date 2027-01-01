package com.jetvalley.magiaclover.event;

import com.jetvalley.magiaclover.MagiaClover;
import com.jetvalley.magiaclover.item.DungeonArmorItem;
import com.jetvalley.magiaclover.item.DungeonSet;
import com.jetvalley.magiaclover.item.MagicGear;
import com.jetvalley.magiaclover.magic.spells.GodspeedSpells;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Efectos de las armaduras mágicas y de los sets de mazmorra:
 * caída casi nula, reducción del daño de hechizos (que ignora la armadura normal), "último aliento" con el set completo
 * y un bonus propio por grimorio.
 */
@Mod.EventBusSubscriber(modid = MagiaClover.MODID)
public final class ArmorEvents {
    /** Reducción del daño de caída por pieza (4 piezas = 90 %). */
    private static final float MAGIC_FALL = 0.225f;
    /** Reducción del daño de hechizos por pieza mágica (4 piezas = 40 %). */
    private static final float MAGIC_SPELL = 0.10f;
    /** Mismos valores para piezas de set de mazmorra (4 piezas = 95 % caída, 75 % hechizos). */
    private static final float SET_FALL = 0.2375f;
    private static final float SET_SPELL = 0.1875f;
    /** Recarga del último aliento (ticks). */
    public static final int LAST_BREATH_CD = 20 * 60;

    private static final Map<UUID, Long> LAST_BREATH = new HashMap<>();

    // ------------------------------------------------------------------ utilidades

    private static int magicPieces(Player p) {
        int n = 0;
        for (EquipmentSlot s : DungeonSet.SLOTS) {
            ItemStack st = p.getItemBySlot(s);
            if (st.getItem() instanceof ArmorItem ai && ai.getMaterial() == MagicGear.ARMOR) {
                n++;
            }
        }
        return n;
    }

    private static int setPieces(Player p) {
        int n = 0;
        for (EquipmentSlot s : DungeonSet.SLOTS) {
            if (p.getItemBySlot(s).getItem() instanceof DungeonArmorItem) {
                n++;
            }
        }
        return n;
    }

    /** El set de mazmorra completo que lleva puesto (las 4 piezas del mismo), o null. */
    public static DungeonSet fullSet(Player p) {
        DungeonSet found = null;
        for (EquipmentSlot s : DungeonSet.SLOTS) {
            if (!(p.getItemBySlot(s).getItem() instanceof DungeonArmorItem da)) {
                return null;
            }
            if (found == null) {
                found = da.set;
            } else if (found != da.set) {
                return null;
            }
        }
        return found;
    }

    private static boolean isSpell(DamageSource src) {
        return (src.is(DamageTypes.INDIRECT_MAGIC) || src.is(DamageTypes.MAGIC)) && src.getEntity() != null;
    }

    // ------------------------------------------------------------------ reducción de daño

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player p)) {
            return;
        }
        int mag = magicPieces(p);
        int set = setPieces(p);
        if (mag + set == 0) {
            return;
        }
        DamageSource src = event.getSource();
        float amount = event.getAmount();
        if (src.is(DamageTypeTags.IS_FALL)) {
            amount *= 1.0f - Math.min(0.95f, mag * MAGIC_FALL + set * SET_FALL);
        } else if (isSpell(src)) {
            amount *= 1.0f - Math.min(0.8f, mag * MAGIC_SPELL + set * SET_SPELL);
        }
        DungeonSet full = fullSet(p);
        if (full == DungeonSet.TRUENO && src.is(DamageTypeTags.IS_EXPLOSION)) {
            amount *= 0.2f;
        }
        event.setAmount(amount);
    }

    /** Golpe mortal con el set completo: te deja a medio corazón, con un breve respiro. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            if (fullSet(p) != null && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                float hp = p.getHealth() + p.getAbsorptionAmount();
                long now = p.level().getGameTime();
                if (event.getAmount() >= hp && LAST_BREATH.getOrDefault(p.getUUID(), 0L) <= now) {
                    LAST_BREATH.put(p.getUUID(), now + LAST_BREATH_CD);
                    event.setAmount(Math.max(0.0f, hp - 1.0f));
                    GodspeedSpells.protect(p, 60);
                    p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 2));
                    p.setRemainingFireTicks(0);
                    ServerLevel lv = p.serverLevel();
                    lv.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8f, 1.4f);
                    lv.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.5, 0.8, 0.5, 0.4);
                    p.displayClientMessage(Component.literal("\u00a1\u00daltimo aliento! La armadura resiste el golpe (recarga 60 s).")
                            .withStyle(ChatFormatting.GOLD), true);
                }
            }
        }
        // Maldito: devora parte del daño que inflige
        if (event.getSource().getEntity() instanceof ServerPlayer a && fullSet(a) == DungeonSet.MALDITO && a != event.getEntity()) {
            a.heal(Math.min(6.0f, event.getAmount() * 0.2f));
        }
    }

    @SubscribeEvent
    public static void onDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            LAST_BREATH.remove(p.getUUID());
        }
    }

    // ------------------------------------------------------------------ bonus propios

    /** Agua: regenera con lluvia, en el agua o Empapado. */
    @SubscribeEvent
    public static void onAguaTick(net.minecraftforge.event.TickEvent.PlayerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p.tickCount % 40 != 0) {
            return;
        }
        if (fullSet(p) == DungeonSet.AGUA && p.getHealth() < p.getMaxHealth()
                && (p.isInWaterOrRain() || com.jetvalley.magiaclover.magic.spells.WaterSpells.isWet(p))) {
            p.heal(1.5f);
            p.serverLevel().sendParticles(ParticleTypes.FALLING_WATER, p.getX(), p.getY() + 1.6, p.getZ(), 6, 0.3, 0.3, 0.3, 0.0);
        }
    }

    /** Baraja: la suerte de la casa anula el 15 % de los golpes. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && fullSet(p) == DungeonSet.BARAJA
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && p.getRandom().nextFloat() < 0.15f) {
            event.setCanceled(true);
            p.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1.0, p.getZ(), 8, 0.4, 0.6, 0.4, 0.0);
        }
    }

    /** Cuervos: 40 % de los proyectiles pasan de largo. */
    @SubscribeEvent
    public static void onProjectile(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult hit
                && hit.getEntity() instanceof ServerPlayer p && fullSet(p) == DungeonSet.CUERVOS
                && p.getRandom().nextFloat() < 0.4f) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
        }
    }

    /** Bosque: inmune a veneno, descomposición, hambre, debilidad y ceguera. */
    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        if (event.getEntity() instanceof Player p && fullSet(p) == DungeonSet.BOSQUE) {
            MobEffect e = event.getEffectInstance().getEffect();
            if (e == MobEffects.POISON || e == MobEffects.WITHER || e == MobEffects.HUNGER
                    || e == MobEffects.WEAKNESS || e == MobEffects.BLINDNESS) {
                event.setResult(Event.Result.DENY);
            }
        }
    }

    /** Trueno: inmune al rayo. Cuervos: invisible al agacharse. */
    @SubscribeEvent
    public static void onLightning(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player p && event.getSource().is(DamageTypes.LIGHTNING_BOLT) && fullSet(p) == DungeonSet.TRUENO) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer p && p.tickCount % 10 == 0
                && p.isShiftKeyDown() && fullSet(p) == DungeonSet.CUERVOS) {
            p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, true, false, true));
        }
    }

    private ArmorEvents() {
    }
}
