package net.Kyap.KPItemsRarity.client.tooltip.compat;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Barre de maintien : une ligne faite seulement de traits ("||||||||") qui se remplit en changeant de couleur de
 * gauche à droite, pendant qu'on maintient une touche. C'est celle du Ponder de Create.
 */
final class HoldBarRule implements LineRule {
    private static final Pattern BAR = Pattern.compile("^\\s*\\|{6,}\\s*$");

    @Override
    public boolean take(Component line, String text, ForeignTooltips.Found found) {
        if (!BAR.matcher(text).matches()) return false;
        found.hold(progress(line));
        return true;
    }

    /** Les traits d'une autre couleur que le dernier (la partie encore vide), sur le total. */
    private static float progress(Component bar) {
        List<Integer> colors = new ArrayList<>();
        bar.visit((style, content) -> {
            int color = style.getColor() == null ? -1 : style.getColor().getValue();
            content.codePoints().filter(character -> character == '|').forEach(character -> colors.add(color));
            return Optional.empty();
        }, Style.EMPTY);
        if (colors.isEmpty()) return 0;
        int empty = colors.getLast();
        return (float) colors.stream().filter(character -> character != empty).count() / colors.size();
    }
}
