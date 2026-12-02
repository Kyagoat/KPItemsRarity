package net.Kyap.KPItemsRarity.client.tooltip.compat;

import net.minecraft.network.chat.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Jauge en blocs : "█▒▒ Faible", sous un libellé qui finit par deux-points ("Impact sur le stress cinétique :").
 * C'est celle de Create (stress, vitesse). Le libellé et la jauge deviennent une seule ligne de stat :
 * le libellé à gauche, la jauge à droite.
 */
final class GaugeRule implements LineRule {
    private static final char FULL = '█', EMPTY = '▒';
    private static final Pattern GAUGE = Pattern.compile("^\\s*([" + FULL + EMPTY + "]{2,})\\s*(.*)$");

    @Override
    public boolean take(Component line, String text, ForeignTooltips.Found found) {
        Matcher matcher = GAUGE.matcher(text);
        if (!matcher.matches()) return false;
        String blocks = matcher.group(1);
        int filled = (int) blocks.chars().filter(character -> character == FULL).count();
        found.gauge(filled, blocks.length(), matcher.group(2).trim());
        return true;
    }
}
