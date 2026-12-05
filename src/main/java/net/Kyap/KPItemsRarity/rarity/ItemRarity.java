package net.Kyap.KPItemsRarity.rarity;

import net.Kyap.KPItemsRarity.component.ItemStats;
import net.Kyap.KPItemsRarity.component.ModDataComponents;
import net.Kyap.KPItemsRarity.data.ItemDefinition;
import net.Kyap.KPItemsRarity.data.RarityData;
import net.Kyap.KPItemsRarity.data.RollRange;
import net.Kyap.KPItemsRarity.data.StatDefinition;
import net.Kyap.KPItemsRarity.stats.ItemRolls;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * La rareté d'un équipement du mod dépend de CE QU'IL A TIRÉ, pas seulement de l'objet :
 *
 *   qualité des jets   < 30 %  Commun
 *                      < 60 %  Peu commun
 *                      < 85 %  Rare
 *                      sinon   Épique (jet presque parfait)
 *   1 cran de forge            Légendaire
 *   2 crans de forge           Mythique
 *
 * Base rarity ("rarity" field of the definition) is separate: how hard the item is to get. It colors the name,
 * never raises the rolled rarity. Other items keep their vanilla rarity, or the kp_rarity one (see RarityOverrides).
 */
public final class ItemRarity {
    private ItemRarity() {}

    /** Qualité des jets (0 à 1) à partir de laquelle l'objet est Peu commun, Rare, Épique. */
    public static final float UNCOMMON_AT = 0.30f, RARE_AT = 0.60f, EPIC_AT = 0.85f;

    /** La rareté de n'importe quel objet, telle qu'affichée. */
    public static ModRarity of(ItemStack stack) {
        ModRarity rolled = stack.get(ModDataComponents.RARITY);
        if (rolled != null) return rolled;
        ItemDefinition definition = RarityData.itemDef(stack);
        if (definition != null) return definition.baseRarity(); // not rolled yet (creative menu, EMI)
        return ModRarity.fromVanilla(stack.getRarity()); // kp_rarity compris : voir ItemStackMixin
    }

    /**
     * Base rarity of any item (name color), or null to keep vanilla's.
     * Called from getRarity: must not call stack.getRarity().
     */
    @Nullable
    public static ModRarity base(ItemStack stack) {
        ItemDefinition definition = RarityData.itemDef(stack);
        return definition != null ? definition.baseRarity() : RarityOverrides.get(stack);
    }

    /** Rarity earned by these rolls and forge upgrades only. */
    public static ModRarity rolled(ItemDefinition definition, ItemStats stats) {
        return switch (stats.upgrades()) {
            case 0 -> byQuality(quality(definition, stats));
            case 1 -> ModRarity.LEGENDARY;
            default -> ModRarity.MYTHIC;
        };
    }

    private static ModRarity byQuality(float quality) {
        if (quality >= EPIC_AT) return ModRarity.EPIC;
        if (quality >= RARE_AT) return ModRarity.RARE;
        if (quality >= UNCOMMON_AT) return ModRarity.UNCOMMON;
        return ModRarity.COMMON;
    }

    /** Qualité des jets de l'objet, de 0 à 1 (1 = jet parfait) ; 0 s'il n'est pas tiré. */
    public static float quality(ItemStack stack) {
        ItemStats stats = ItemRolls.stats(stack);
        ItemDefinition definition = RarityData.itemDef(stack);
        return stats == null || definition == null ? 0f : quality(definition, stats);
    }

    /**
     * La moyenne de la position de chaque ligne dans sa fourchette, sans la ligne de base (Dégâts).
     * Un malus (fourchette négative) compte de la même façon : plus proche de 0 = meilleur.
     */
    public static float quality(ItemDefinition definition, ItemStats stats) {
        float total = 0;
        int count = 0;
        for (String statId : stats.lines().keySet()) {
            StatDefinition stat = RarityData.stat(statId);
            RollRange range = ItemRolls.range(definition, statId, stats.upgrades());
            if (range == null || stat != null && stat.base) continue;
            total += range.position(stats.get(statId));
            count++;
        }
        return count == 0 ? 1f : total / count;
    }
}
