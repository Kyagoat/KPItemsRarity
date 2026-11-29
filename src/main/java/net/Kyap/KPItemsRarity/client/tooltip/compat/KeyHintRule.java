package net.Kyap.KPItemsRarity.client.tooltip.compat;

import net.minecraft.network.chat.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ligne d'aide : une phrase courte autour d'une touche entre crochets ("Maintenir [Z] pour y réfléchir",
 * "Maintenir [Maj] pour un résumé"). Seulement si le mot entre crochets est vraiment une touche du jeu :
 * "[Créatif]" ou "[Rare]" restent du texte.
 */
final class KeyHintRule implements LineRule {
    private static final Pattern BRACKETS = Pattern.compile("\\[([^\\[\\]]{1,14})]");
    /** Au-delà, c'est une vraie phrase de description, même si elle cite une touche. */
    private static final int MAX_LENGTH = 48;

    @Override
    public boolean take(Component line, String text, ForeignTooltips.Found found) {
        if (text.length() > MAX_LENGTH) return false;
        Matcher matcher = BRACKETS.matcher(text);
        while (matcher.find()) {
            if (GameKeys.isKeyName(matcher.group(1))) {
                found.key(matcher.group(1));
                return true;
            }
        }
        return false;
    }
}
