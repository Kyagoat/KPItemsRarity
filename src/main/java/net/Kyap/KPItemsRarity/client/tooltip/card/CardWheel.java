package net.Kyap.KPItemsRarity.client.tooltip.card;

import net.Kyap.KPItemsRarity.KPItemsRarity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Gives the mouse wheel to the scrolling card under the cursor (item tooltip, text tooltip, stat details, set card)
 * before the screen or any other mod; at the card's end, the wheel goes back to the screen.
 */
@EventBusSubscriber(modid = KPItemsRarity.MOD_ID, value = Dist.CLIENT)
public final class CardWheel {
    private CardWheel() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScroll(ScreenEvent.MouseScrolled.Pre event) {
        if (LiveCard.wheelLatestScrolling(event.getScrollDeltaY())) event.setCanceled(true);
    }
}
