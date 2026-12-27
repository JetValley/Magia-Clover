package com.jetvalley.magiaclover.entity;

import com.jetvalley.magiaclover.magic.BroomCosmetics;
import com.jetvalley.magiaclover.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;

/**
 * La Escobera: artesana del taller de la Aldea Arcana. Es la ÚNICA fuente de estilos y estelas de escoba
 * (ni los magos, ni los jefes, ni las mazmorras los sueltan). Cobra en páginas antiguas.
 */
public class BroomwrightEntity extends ArcaneMerchantEntity {
    public BroomwrightEntity(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
    }

    @Override
    protected void updateTrades() {
        MerchantOffers offers = getOffers();
        Item page = ModItems.ANCIENT_PAGE.get();
        for (int kind = 0; kind <= 1; kind++) {
            BroomCosmetics.Entry[] list = BroomCosmetics.list(kind);
            for (int id = 1; id < list.length; id++) {
                String key = (kind == BroomCosmetics.STYLE ? "escoba_estilo_" : "escoba_estela_") + list[id].key();
                offers.add(offer(page, list[id].price(), ModItems.BROOM_COSMETICS.get(key).get(), 1, 6, 6));
            }
        }
    }
}
