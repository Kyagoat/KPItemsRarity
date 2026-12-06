package net.Kyap.KPItemsRarity.events;

import net.Kyap.KPItemsRarity.KPItemsRarity;
import net.Kyap.KPItemsRarity.stats.ItemRolls;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Rolls gear the moment it lands in a slot (creative menu, /give, trades, machines, chests...).
 * Server only. The inventory scan stays as a rare fallback.
 */
@EventBusSubscriber(modid = KPItemsRarity.MOD_ID)
public final class SlotRollListener implements ContainerListener {
    private static final Set<AbstractContainerMenu> WATCHED = Collections.newSetFromMap(new WeakHashMap<>());

    private final ServerPlayer player;

    private SlotRollListener(ServerPlayer player) {
        this.player = player;
    }

    @Override
    public void slotChanged(AbstractContainerMenu menu, int slotIndex, ItemStack copy) {
        if (copy.isEmpty()) return;
        // The given stack is a copy: roll the real one in the slot
        ItemRolls.ensureRolled(menu.getSlot(slotIndex).getItem(), player.getRandom());
    }

    @Override
    public void dataChanged(AbstractContainerMenu menu, int dataSlot, int value) {}

    private static void watch(ServerPlayer player, AbstractContainerMenu menu) {
        if (WATCHED.add(menu)) menu.addSlotListener(new SlotRollListener(player));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) watch(player, player.inventoryMenu);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) watch(player, player.inventoryMenu);
    }

    @SubscribeEvent
    public static void onContainerOpen(PlayerContainerEvent.Open event) {
        if (event.getEntity() instanceof ServerPlayer player) watch(player, event.getContainer());
    }
}
