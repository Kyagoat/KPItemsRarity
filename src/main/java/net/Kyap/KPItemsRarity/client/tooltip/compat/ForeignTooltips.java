package net.Kyap.KPItemsRarity.client.tooltip.compat;

import net.Kyap.KPItemsRarity.ClientConfig;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Compatibilité avec le texte que les autres mods mettent dans les infobulles : le seul endroit où l'infobulle RPG
 * reconnaît des formes de texte qui ne sont pas les siennes.
 *
 * Chaque {@link LineRule} prend les lignes qu'elle reconnaît (une aide "Maintenir [Z] pour...", une barre de maintien)
 * et en garde ce qui compte (la touche, la progression). Les lignes qu'aucune règle ne prend restent du texte ordinaire.
 * Pour ajouter un mod : une règle de plus dans {@link #RULES}, rien d'autre à toucher.
 *
 * Réglage : {@code groupForeignKeys} dans la config client ; coupé, les lignes passent telles quelles.
 */
public final class ForeignTooltips {
    private ForeignTooltips() {}

    /** Dans l'ordre : la première règle qui prend une ligne la garde. */
    private static final List<LineRule> RULES = List.of(new HoldBarRule(), new KeyHintRule());

    /**
     * @param remaining les lignes qu'aucune règle n'a prises
     * @param keys      les touches à afficher au bout de la première ligne de la description ("Z", "Maj")
     * @param hold      remplissage d'une barre de maintien en cours, de 0 à 1, ou -1 s'il n'y en a pas
     */
    public record Result(List<Component> remaining, List<String> keys, float hold) {
        public boolean holding() {
            return hold >= 0;
        }
    }

    /** Ce qu'une règle a trouvé dans les lignes. */
    public static final class Found {
        private final List<String> keys = new ArrayList<>();
        private float hold = -1;

        public void key(String key) {
            if (!keys.contains(key)) keys.add(key);
        }

        public void hold(float progress) {
            hold = Math.max(0, Math.min(1, progress));
        }
    }

    public static Result read(List<Component> lines) {
        if (!ClientConfig.groupForeignKeys()) return new Result(lines, List.of(), -1);
        Found found = new Found();
        List<Component> remaining = new ArrayList<>();
        for (Component line : lines) {
            String text = line.getString();
            boolean taken = false;
            for (LineRule rule : RULES) {
                if (rule.take(line, text, found)) {
                    taken = true;
                    break;
                }
            }
            if (!taken) remaining.add(line);
        }
        return new Result(remaining, List.copyOf(found.keys), found.hold);
    }
}
