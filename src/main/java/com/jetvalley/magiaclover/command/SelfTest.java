package com.jetvalley.magiaclover.command;

import com.jetvalley.magiaclover.magic.BookType;
import com.jetvalley.magiaclover.magic.MagicCapability;
import com.jetvalley.magiaclover.magic.MagicManager;
import com.jetvalley.magiaclover.magic.PlayerMagic;
import com.jetvalley.magiaclover.magic.SpellDef;
import com.jetvalley.magiaclover.magic.Spells;
import com.jetvalley.magiaclover.magic.ZoneManager;
import com.jetvalley.magiaclover.magic.spells.CrowSpells;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Prueba automática para desarrollo (/magiaclover autotest): ejercita secretos, carga y ultimates con jugadores falsos. */
public final class SelfTest {
    private static final org.slf4j.Logger LOGGER = LogUtils.getLogger();

    private static FakePlayer fake(ServerLevel level, String name, double x, double z) {
        FakePlayer p = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) x, (int) z);
        p.moveTo(x + 0.5, y, z + 0.5, 0.0f, 0.0f);
        p.setHealth(p.getMaxHealth());
        return p;
    }

    private static Husk husk(ServerLevel level, double x, double z) {
        Husk h = EntityType.HUSK.create(level);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) x, (int) z);
        h.moveTo(x + 0.5, y, z + 0.5, 0.0f, 0.0f);
        h.setPersistenceRequired();
        level.addFreshEntity(h);
        return h;
    }

    private static void unlockAll(PlayerMagic magic) {
        for (SpellDef def : Spells.forBook(magic.bookType())) {
            magic.unlocked.add(def.id);
        }
    }

    public static int run(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        int sx = level.getSharedSpawnPos().getX();
        int sz = level.getSharedSpawnPos().getZ();
        List<String> log = new ArrayList<>();

        // ----- Plantas -----
        FakePlayer a = fake(level, "TestPlantas", sx, sz);
        FakePlayer ally = fake(level, "TestAliado", sx + 3, sz);
        MagicManager.giveBook(a, BookType.PLANTAS, 4);
        PlayerMagic ma = MagicCapability.of(a);
        Husk dummy = husk(level, sx + 8, sz);
        ma.ultCharge = 0;
        dummy.hurt(level.damageSources().playerAttack(a), 10.0f);
        log.add("Plantas: carga tras golpear 10 de daño = " + ma.ultCharge + " (esperado 5.0)");
        for (int i = 0; i < 31; i++) {
            ally.setHealth(1.0f);
            MagicManager.healAlly(a, ally, 10.0f, true);
        }
        log.add("Plantas: secreto desbloqueado tras curar 300 HP = " + ma.unlocked.contains("tunica_princesa")
                + ", carga = " + ma.ultCharge + " (esperado 100.0)");
        unlockAll(ma);
        ma.mana = ma.maxMana();
        MagicManager.tryCast(a, "tunica_princesa");
        log.add("Plantas: Túnica aplicó regeneración = " + a.hasEffect(MobEffects.REGENERATION));
        Husk target = husk(level, sx, sz + 14);
        int solidBefore = 0;
        int ty = level.getHeight(Heightmap.Types.MOTION_BLOCKING, sx, sz + 14);
        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = -6; dy <= 0; dy++) {
                for (int dz = -6; dz <= 6; dz++) {
                    var st = level.getBlockState(new net.minecraft.core.BlockPos(sx + dx, ty + dy, sz + 14 + dz));
                    if (!st.isAir() && st.getFluidState().isEmpty()) {
                        solidBefore++;
                    }
                }
            }
        }
        double aimDy = (target.getY() + 1.0) - a.getEyeY();
        a.setXRot((float) -Math.toDegrees(Math.atan2(aimDy, 14.0)));
        MagicManager.tryCast(a, "girasol");
        log.add("Plantas: tras lanzar Girasol la carga es " + ma.ultCharge + " (esperado 0.0)");

        // ----- Cuervos -----
        FakePlayer c = fake(level, "TestCuervos", sx + 40, sz);
        MagicManager.giveBook(c, BookType.CUERVOS, 4);
        PlayerMagic mc = MagicCapability.of(c);
        for (int i = 0; i < 50; i++) {
            Husk h = husk(level, sx + 40 + (i % 10), sz + 6 + i / 10);
            CrowSpells.infect(level, h, c);
            h.kill();
        }
        log.add("Cuervos: secreto desbloqueado tras 50 muertes bajo peste = " + mc.unlocked.contains("doctor_cuervo"));
        mc.ultCharge = 0;
        Husk tracked = husk(level, sx + 40, sz + 5);
        CrowSpells.infect(level, tracked, c);
        tracked.hurt(level.damageSources().playerAttack(c), 10.0f);
        log.add("Cuervos: carga al dañar enemigo bajo peste = " + mc.ultCharge + " (esperado 10.0)");
        unlockAll(mc);
        mc.mana = mc.maxMana();
        mc.ultCharge = 100;
        List<Husk> prey = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            prey.add(husk(level, sx + 40 + 4 + i, sz + 4));
        }
        MagicManager.tryCast(c, "noche_mil_alas");
        log.add("Cuervos: tras Noche de Mil Alas la carga es " + mc.ultCharge + " (esperado 0.0)");
        MagicManager.tryCast(c, "doctor_cuervo");
        log.add("Cuervos: Doctor Cuervo aplicó velocidad = " + c.hasEffect(MobEffects.MOVEMENT_SPEED));

        final int fsolid = solidBefore;
        final int tyF = ty;
        ZoneManager.add(level, () -> new Vec3(sx, 0, sz), 270, (lv, pos, age) -> {
            if (age != 269) {
                return;
            }
            int solidAfter = 0;
            for (int dx = -6; dx <= 6; dx++) {
                for (int dy = -6; dy <= 0; dy++) {
                    for (int dz = -6; dz <= 6; dz++) {
                        var st = lv.getBlockState(new net.minecraft.core.BlockPos(sx + dx, tyF + dy, sz + 14 + dz));
                        if (!st.isAir() && st.getFluidState().isEmpty()) {
                            solidAfter++;
                        }
                    }
                }
            }
            log.add("Girasol: objetivo derrotado = " + !target.isAlive() + ", bloques sólidos " + fsolid + " -> " + solidAfter
                    + " (debe bajar si mobGriefing está activo)");
            int dead = 0;
            for (LivingEntity e : prey) {
                if (!e.isAlive()) {
                    dead++;
                }
            }
            log.add("Noche de Mil Alas: presas derrotadas " + dead + "/3");
            for (String line : log) {
                LOGGER.info("[autotest] {}", line);
            }
            LOGGER.info("[autotest] FIN");
        });
        source.sendSuccess(() -> Component.literal("Autotest iniciado; el resultado sale en el registro en ~14 s."), false);
        for (String line : log) {
            LOGGER.info("[autotest] {}", line);
        }
        return 1;
    }

    private SelfTest() {
    }
}
