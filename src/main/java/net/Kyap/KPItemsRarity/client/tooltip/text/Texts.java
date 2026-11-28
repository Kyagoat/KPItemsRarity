package net.Kyap.KPItemsRarity.client.tooltip.text;

import net.Kyap.KPItemsRarity.client.tooltip.card.Palette;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Petites mises en forme de texte communes aux fenêtres : nombres, noms de touches, palier de panoplie. */
public final class Texts {
    private Texts() {}

    private static final Pattern KEY_SIDE = Pattern.compile("(?i)\\b(left|right|gauche|droite?)\\b");

    private static final Pattern KEY_TOKEN = Pattern.compile("\\[[^\\[\\]]{1,14}\\]");

    /**
     * Le texte d'un autre mod aux couleurs des fenêtres RPG : ses gris prennent les nôtres (sa couleur propre reste),
     * le reste prend {@code base}, et chaque touche entre crochets ("[Z]", "[Maj]") la couleur des touches.
     * Les styles d'origine sont gardés : une barre de chargement faite de couleurs (Ponder de Create) reste lisible.
     */
    public static MutableComponent harmonized(Component text, int base) {
        MutableComponent out = Component.empty();
        text.visit((style, content) -> {
            Style mapped = style.withColor(TextColor.fromRgb(mapColor(style.getColor(), base)));
            Matcher m = KEY_TOKEN.matcher(content);
            int from = 0;
            while (m.find()) {
                if (m.start() > from) out.append(Component.literal(content.substring(from, m.start())).withStyle(mapped));
                out.append(Component.literal(m.group()).withStyle(mapped.withColor(Palette.KEY)));
                from = m.end();
            }
            if (from < content.length()) out.append(Component.literal(content.substring(from)).withStyle(mapped));
            return Optional.empty();
        }, Style.EMPTY);
        return out;
    }

    private static int mapColor(@Nullable TextColor color, int base) {
        if (color == null) return base;
        int rgb = color.getValue();
        if (rgb == 0xAAAAAA) return Palette.TEXT_DIM;   // §7 gris
        if (rgb == 0x555555) return Palette.TEXT_FAINT; // §8 gris foncé
        if (rgb == 0xFFFFFF) return Palette.TEXT;       // §f blanc
        return rgb;
    }

    /** "3" pour 3.0, "1.5" sinon (une décimale au plus). */
    public static String number(double v) {
        return Math.abs(v - Math.rint(v)) < 0.05 ? String.valueOf((long) Math.rint(v)) : String.format(Locale.ROOT, "%.1f", v);
    }

    /** "Left Alt" -> "Alt", "Alt gauche" -> "Alt" : plus court dans une fenêtre. */
    public static Component shortKey(Component key) {
        String text = KEY_SIDE.matcher(key.getString()).replaceAll("").trim();
        return Component.literal(text.isEmpty() ? key.getString() : text);
    }

    /** Le palier d'une panoplie en pastilles "◆◆◆◇◇" : lisible sans dépendre de la couleur. */
    public static Component tierPips(int tier) {
        int shown = Math.max(1, Math.min(Palette.MAX_TIER, tier));
        return Component.literal("◆".repeat(shown)).withStyle(style -> style.withColor(Palette.tier(shown)))
                .append(Component.literal("◇".repeat(Palette.MAX_TIER - shown)).withStyle(style -> style.withColor(Palette.TEXT_FAINT)));
    }
}
