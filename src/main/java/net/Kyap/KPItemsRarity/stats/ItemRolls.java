package net.Kyap.KPItemsRarity.stats;

import net.Kyap.KPItemsRarity.component.ItemStats;
import net.Kyap.KPItemsRarity.component.ModDataComponents;
import net.Kyap.KPItemsRarity.data.ItemDefinition;
import net.Kyap.KPItemsRarity.data.RarityData;
import net.Kyap.KPItemsRarity.data.RollRange;
import net.Kyap.KPItemsRarity.data.StatDefinition;
import net.Kyap.KPItemsRarity.rarity.ItemRarity;
import net.Kyap.KPItemsRarity.rarity.ModRarity;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;

/**
 * Les jets d'un objet (composant kpitemsrarity:stats) : les tirer dans leurs fourchettes, les retirer quand
 * la définition change, les monter d'un cran de rareté. Chaque écriture recalcule la rareté de l'objet.
 */
public final class ItemRolls {
    private ItemRolls() {}

    /** Nombre maximum de crans de rareté gagnés à la forge. */
    public static final int MAX_UPGRADES = 2;

    /** L'objet a-t-il une définition (donc des stats possibles) ? */
    public static boolean hasDefinition(ItemStack stack) {
        return RarityData.itemDef(stack) != null;
    }

    @Nullable
    public static ItemStats stats(ItemStack stack) {
        return stack.get(ModDataComponents.STATS);
    }

    public static int upgrades(ItemStack stack) {
        ItemStats stats = stats(stack);
        return stats == null ? 0 : stats.upgrades();
    }

    /**
     * Fourchette d'une ligne en tenant compte des crans de rareté gagnés :
     * à chaque cran, le minimum devient l'ancien maximum et le maximum monte de 10 % (au moins +1).
     * Les lignes de base (Dégâts) et les malus ne bougent pas.
     */
    @Nullable
    public static RollRange range(ItemDefinition definition, String statId, int upgrades) {
        RollRange range = definition.range(statId);
        if (range == null || upgrades <= 0) return range;
        StatDefinition stat = RarityData.stat(statId);
        if ((stat != null && stat.base) || range.max() <= 0) return range;
        for (int i = 0; i < upgrades; i++) range = range.upgraded();
        return range;
    }

    @Nullable
    public static RollRange range(ItemStack stack, String statId) {
        ItemDefinition definition = RarityData.itemDef(stack);
        return definition == null ? null : range(definition, statId, upgrades(stack));
    }

    /** Donne ses jets à un objet qui n'en a pas encore (craft, drop, coffre, échange...). */
    public static void ensureRolled(ItemStack stack, RandomSource random) {
        if (stack.isEmpty()) return;
        ItemDefinition definition = RarityData.itemDef(stack);
        if (definition == null) return;
        ItemStats stats = stats(stack);
        // Déjà tiré ET à jour : rien à faire. Si la définition a changé de lignes (rééquilibrage, nouvelle
        // ligne Dégâts...), l'objet est retiré automatiquement, en gardant son exo et ses crans de rareté.
        if (stats != null && stats.lines().keySet().equals(expectedLines(definition))) {
            // Objets d'avant la rareté dynamique (ou définition rééquilibrée) : on recalcule la rareté.
            ModRarity expected = ItemRarity.rolled(definition, stats);
            if (stack.get(ModDataComponents.RARITY) != expected) stack.set(ModDataComponents.RARITY, expected);
            return;
        }
        roll(stack, definition, random);
    }

    private static Set<String> expectedLines(ItemDefinition definition) {
        Set<String> keys = new HashSet<>();
        for (String stat : definition.stats.keySet()) if (RarityData.stat(stat) != null && definition.range(stat) != null) keys.add(stat);
        return keys;
    }

    /** (Re)tire toutes les lignes dans leurs fourchettes. Garde l'exo et les crans de rareté. */
    public static void roll(ItemStack stack, ItemDefinition definition, RandomSource random) {
        int upgrades = upgrades(stack);
        store(stack, definition, lines(definition, upgrades, rollRange -> rollRange.roll(random)), upgrades);
    }

    /** Met toutes les lignes au maximum (commande de test). */
    public static void maxOut(ItemStack stack, ItemDefinition definition) {
        int upgrades = upgrades(stack);
        store(stack, definition, lines(definition, upgrades, RollRange::max), upgrades);
    }

    /** Une valeur par ligne de la définition, choisie dans sa fourchette. Stat d'un mod absent : pas de ligne. */
    private static Map<String, Integer> lines(ItemDefinition definition, int upgrades, ToIntFunction<RollRange> pick) {
        Map<String, Integer> lines = new LinkedHashMap<>();
        definition.stats.keySet().forEach(stat -> {
            RollRange rollRange = range(definition, stat, upgrades);
            if (rollRange != null && RarityData.stat(stat) != null) lines.put(stat, pick.applyAsInt(rollRange));
        });
        return lines;
    }

    /**
     * Monte la rareté d'un cran : chaque ligne passe au maximum de sa fourchette actuelle (sauf si elle
     * le dépasse déjà grâce à la forgemagie), puis la fourchette s'élargit vers le haut.
     * @return false si l'objet est déjà au plafond (2 crans = Mythique).
     */
    public static boolean upgradeRarity(ItemStack stack, RandomSource random) {
        ItemDefinition definition = RarityData.itemDef(stack);
        if (definition == null) return false;
        ensureRolled(stack, random);
        ItemStats stats = stats(stack);
        int upgrades = stats.upgrades();
        if (upgrades >= MAX_UPGRADES) return false;
        Map<String, Integer> lines = new LinkedHashMap<>(stats.lines());
        for (String stat : definition.stats.keySet()) {
            RollRange rollRange = range(definition, stat, upgrades);
            if (rollRange == null || !lines.containsKey(stat)) continue;
            StatDefinition statDefinition = RarityData.stat(stat);
            if (statDefinition != null && statDefinition.base) continue;
            lines.put(stat, Math.max(lines.get(stat), rollRange.max()));
        }
        store(stack, definition, lines, upgrades + 1);
        return true;
    }

    /** Remplace les jets d'un objet (forgemagie) et recalcule sa rareté. */
    public static void setStats(ItemStack stack, ItemDefinition definition, ItemStats stats) {
        stack.set(ModDataComponents.STATS, stats);
        stack.set(ModDataComponents.RARITY, ItemRarity.rolled(definition, stats));
    }

    private static void store(ItemStack stack, ItemDefinition definition, Map<String, Integer> lines, int upgrades) {
        ItemStats old = stack.get(ModDataComponents.STATS);
        ItemStats stats = new ItemStats(lines,
                old != null ? old.exoStat() : "",
                old != null ? old.exoValue() : 0,
                upgrades,
                old != null ? old.well() : 0);
        stack.set(ModDataComponents.STATS, stats);
        stack.set(ModDataComponents.RARITY, ItemRarity.rolled(definition, stats));
        stack.remove(ModDataComponents.LEGACY_EFFECTS);
    }
}
