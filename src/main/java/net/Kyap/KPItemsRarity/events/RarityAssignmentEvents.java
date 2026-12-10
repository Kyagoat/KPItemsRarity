package net.Kyap.KPItemsRarity.events;

import net.Kyap.KPItemsRarity.Config;
import net.Kyap.KPItemsRarity.KPItemsRarity;
import net.Kyap.KPItemsRarity.stats.ItemRolls;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Donne leurs jets aux équipements qui n'en ont pas encore :
 *  - craft, drop de mob, coffres/pêche (loot/ApplyRarityLootModifier)
 *  - tout le reste dès l'arrivée dans un emplacement (SlotRollListener), avec un scan espacé en filet de sécurité.
 * La rareté vient de la définition de l'objet (kp_items), elle n'est plus tirée au hasard.
 * Côté serveur uniquement : le client reçoit le résultat via les data components.
 */
@EventBusSubscriber(modid = KPItemsRarity.MOD_ID)
public final class RarityAssignmentEvents {
    private RarityAssignmentEvents() {}

    @SubscribeEvent
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemRolls.ensureRolled(event.getCrafting(), player.getRandom());
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        for (ItemEntity itemEntity : event.getDrops()) {
            ItemRolls.ensureRolled(itemEntity.getItem(), event.getEntity().getRandom());
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int interval = Config.INVENTORY_SCAN_INTERVAL.get();
        if (interval <= 0 || player.tickCount % interval != 0) return;

        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemRolls.ensureRolled(inventory.getItem(i), player.getRandom());
        }
    }
}
