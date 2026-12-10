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
 * et en garde ce qui compte (la touche, la progression, la jauge). Les lignes qu'aucune règle ne prend restent du texte ordinaire.
 * Pour ajouter un mod : une règle de plus dans {@link #RULES}, rien d'autre à toucher.
 *
 * Réglage : {@code groupForeignKeys} dans la config client ; coupé, les lignes passent telles quelles.
 */
public final class ForeignTooltips {
    private ForeignTooltips() {}

    /** Dans l'ordre : la première règle qui prend une ligne la garde. */
    private static final List<LineRule> RULES = List.of(new HoldBarRule(), new KeyHintRule(), new GaugeRule(), new DropChanceRule());

    /**
     * @param remaining les lignes qu'aucune règle n'a prises
     * @param keys      les touches à afficher au bout de la première ligne de la description ("Z", "Maj")
     * @param hold      remplissage d'une barre de maintien en cours, de 0 à 1, ou -1 s'il n'y en a pas
     * @param gauges    les jauges ("Impact sur le stress cinétique" : 1 sur 3, "Faible"), à montrer comme des stats
     * @param dropChance chance de butin en pourcent (Field Guide), ou -1 s'il n'y en a pas
     */
    public record Result(List<Component> remaining, List<String> keys, float hold, List<Gauge> gauges, float dropChance) {
        public boolean holding() {
            return hold >= 0;
        }
    }

    /** Une jauge : son libellé (sans les deux-points, vide s'il n'y en avait pas), combien de cases pleines sur combien, et son mot. */
    public record Gauge(String label, int filled, int total, String word) {}

    /** Ce qu'une règle a trouvé dans les lignes. */
    public static final class Found {
        private final List<String> keys = new ArrayList<>();
        private final List<Component> remaining = new ArrayList<>();
        private final List<Gauge> gauges = new ArrayList<>();
        private float hold = -1;
        private float dropChance = -1;

        /** Une jauge prend avec elle la ligne juste au-dessus si c'est son libellé ("... :"). */
        public void gauge(int filled, int total, String word) {
            String label = "";
            if (!remaining.isEmpty()) {
                String previous = remaining.getLast().getString().trim();
                if (previous.endsWith(":")) {
                    remaining.removeLast();
                    label = previous.substring(0, previous.length() - 1).trim();
                }
            }
            gauges.add(new Gauge(label, filled, total, word));
        }

        public void key(String key) {
            if (!keys.contains(key)) keys.add(key);
        }

        public void dropChance(float percent) {
            dropChance = Math.max(0, Math.min(100, percent));
        }

        public void hold(float progress) {
            hold = Math.max(0, Math.min(1, progress));
        }
    }

    public static Result read(List<Component> lines) {
        if (!ClientConfig.groupForeignKeys()) return new Result(lines, List.of(), -1, List.of(), -1);
        Found found = new Found();
        List<Component> remaining = found.remaining;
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
        return new Result(List.copyOf(remaining), List.copyOf(found.keys), found.hold, List.copyOf(found.gauges), found.dropChance);
    }
}
