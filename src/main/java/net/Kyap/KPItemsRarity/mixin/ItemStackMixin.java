package net.Kyap.KPItemsRarity.mixin;

import net.Kyap.KPItemsRarity.rarity.ItemRarity;
import net.Kyap.KPItemsRarity.rarity.ModRarity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Base rarity replaces vanilla's (name color everywhere, Obscure Tooltips styles): the name keeps the color
 * of how hard the item is to get, whatever its rolls.
 * On n'utilise pas le composant vanilla minecraft:rarity car le jeu "monte" la rareté des objets
 * enchantés (commun -> rare), ce qui fausserait l'affichage.
 * Appelé très souvent (à chaque rendu de tooltip) : pas de log ici !
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {

    @Inject(method = "getRarity", at = @At("HEAD"), cancellable = true)
    private void kpitemsrarity$getRarity(CallbackInfoReturnable<Rarity> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        ModRarity rarity = ItemRarity.base(stack);
        if (rarity != null) {
            cir.setReturnValue(rarity.vanilla());
        }
    }
}
