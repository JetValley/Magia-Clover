package com.jetvalley.magiaclover.magic;

import com.jetvalley.magiaclover.item.GrimoireItem;
import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;

/** La transformación permanente del grimorio de Agua en el de Marea (se usa al final del rito de Ilhara y en las pruebas). */
public final class TideAscension {
    public static boolean canTransform(PlayerMagic m) {
        return m.hasBook() && m.bookType() == BookType.AGUA && m.leaves >= 4 && m.evolved;
    }

    /** Cambia el libro a Marea conservando nivel, experiencia y puntos (el árbol de hechizos se reparte de nuevo). */
    public static void transform(ServerPlayer p) {
        PlayerMagic m = MagicCapability.of(p);
        m.keptPoints += m.spentPoints();
        m.unlocked.clear();
        m.book = BookType.MAREA.id;
        m.leaves = 4;
        m.evolved = true;
        m.secretProgress = 0;
        m.questStage = 3;
        m.mana = m.maxMana();
        SpellDef starter = Spells.starter(BookType.MAREA);
        if (starter != null) {
            m.unlocked.add(starter.id);
        }
        MagicManager.removeAll(p, ModItems.GRIMOIRE.get());
        ItemStack book = GrimoireItem.make(BookType.MAREA, 4);
        book.getOrCreateTag().putBoolean("evolved", true);
        MagicManager.giveItem(p, book);
        MagicManager.sync(p);
    }

    private TideAscension() {
    }
}
