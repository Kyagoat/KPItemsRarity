package net.Kyap.KPItemsRarity.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.Kyap.KPItemsRarity.KPItemsRarity;
import net.Kyap.KPItemsRarity.client.panel.InventoryStatsPanel;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * JEI. Trouvé par JEI grâce à {@link JeiPlugin} ; sans JEI, cette classe n'est jamais chargée.
 *
 * La fiche de personnage s'ouvre à droite de l'inventaire, là où JEI met sa liste d'objets : on lui déclare la place
 * prise par la fiche, et JEI range sa liste à côté au lieu de la poser dessus.
 */
@JeiPlugin
public class KPJeiPlugin implements IModPlugin {
    private static final ResourceLocation ID = KPItemsRarity.id("jei");

    @Override
    public ResourceLocation getPluginUid() {
        return ID;
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGenericGuiContainerHandler(AbstractContainerScreen.class, new IGuiContainerHandler<AbstractContainerScreen<?>>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(AbstractContainerScreen<?> screen) {
                return InventoryStatsPanel.area(screen).map(List::of).orElse(List.of());
            }
        });
    }
}
