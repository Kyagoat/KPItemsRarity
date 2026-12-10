package net.Kyap.KPItemsRarity.client.tooltip.compat;

import net.minecraft.network.chat.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Chance de butin : une ligne faite d'un seul pourcentage ("25.00%"), celle que Field Guide ajoute sous les objets
 * qu'un monstre lâche. Elle quitte le texte et s'affiche en grand dans l'en-tête.
 */
final class DropChanceRule implements LineRule {
    private static final Pattern PERCENT = Pattern.compile("^\\s*(\\d+(?:[.,]\\d+)?)\\s*%\\s*$");

    @Override
    public boolean take(Component line, String text, ForeignTooltips.Found found) {
        Matcher matcher = PERCENT.matcher(text);
        if (!matcher.matches()) return false;
        found.dropChance(Float.parseFloat(matcher.group(1).replace(',', '.')));
        return true;
    }
}
