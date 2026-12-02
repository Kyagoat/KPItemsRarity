package net.Kyap.KPItemsRarity.client.tooltip.compat;

import net.Kyap.KPItemsRarity.KPItemsRarity;
import net.minecraft.Util;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Retrouver l'objet d'une infobulle quand le mod qui la dessine ne le donne pas.
 *
 * Certains mods préparent eux-mêmes le texte d'un objet (ItemStack.getTooltipLines) puis demandent une infobulle
 * "texte seul" : c'est le cas des stations de Cinematic Interactions (four, table...). Le jeu ne sait alors plus de
 * quel objet il s'agit. Mais préparer ce texte passe toujours par {@link ItemTooltipEvent} : on retient le dernier
 * objet préparé, et une infobulle sans objet qui suit de près et commence par SON nom est la sienne.
 */
@EventBusSubscriber(modid = KPItemsRarity.MOD_ID, value = Dist.CLIENT)
public final class TooltipStacks {
    private TooltipStacks() {}

    /** Au-delà, ce texte d'objet n'est plus celui de l'infobulle (une image dure ~16 ms ; marge large). */
    private static final long FRESH_MS = 100;

    private static ItemStack lastStack = ItemStack.EMPTY;
    private static String lastName = "";
    private static long lastAt;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onItemTooltip(ItemTooltipEvent event) {
        if (event.getItemStack().isEmpty() || event.getToolTip().isEmpty()) return;
        lastStack = event.getItemStack();
        lastName = event.getToolTip().getFirst().getString();
        lastAt = Util.getMillis();
    }

    /** L'objet dont l'infobulle porte ce titre (sa première ligne), s'il vient d'être préparé ; vide sinon. */
    public static ItemStack recent(String title) {
        if (lastStack.isEmpty() || Util.getMillis() - lastAt > FRESH_MS) return ItemStack.EMPTY;
        return title.equals(lastName) ? lastStack : ItemStack.EMPTY;
    }
}
