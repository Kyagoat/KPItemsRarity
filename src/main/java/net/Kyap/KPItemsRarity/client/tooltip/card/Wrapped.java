package net.Kyap.KPItemsRarity.client.tooltip.card;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Un texte retourné à la ligne à une largeur donnée. Le découpage est gardé tant que la largeur ne change pas :
 * il coûte cher, et une fenêtre se redessine à chaque image avec la même largeur.
 */
final class Wrapped {
    private final Component text;
    private final int minWidth;
    private int width = -1, reserve = -1;
    private List<FormattedCharSequence> lines = List.of();

    /** @param minWidth largeur en dessous de laquelle on ne coupe pas (un mot par ligne serait illisible) */
    Wrapped(Component text, int minWidth) {
        this.text = text;
        this.minWidth = minWidth;
    }

    /** Les lignes à cette largeur ; un texte vide donne une ligne vide (un saut de paragraphe). */
    List<FormattedCharSequence> lines(Font font, int width) {
        return lines(font, width, 0);
    }

    /**
     * Pareil, la première ligne s'arrêtant {@code reserve} pixels plus tôt (une touche est dessinée au bout). Le texte
     * coupé garde le style de son début : c'est le cas du texte du bas, d'une seule couleur.
     */
    List<FormattedCharSequence> lines(Font font, int width, int reserve) {
        if (width != this.width || reserve != this.reserve) {
            this.width = width;
            this.reserve = reserve;
            this.lines = split(font, Math.max(minWidth, width), reserve);
        }
        return lines;
    }

    private List<FormattedCharSequence> split(Font font, int width, int reserve) {
        String plain = text.getString();
        if (plain.isEmpty()) return List.of(FormattedCharSequence.EMPTY);
        if (reserve <= 0) return font.split(text, width);
        Style style = firstStyle(text);
        int cut = font.getSplitter().plainIndexAtWidth(plain, Math.max(minWidth, width - reserve), style);
        if (cut >= plain.length()) return List.of(Component.literal(plain).withStyle(style).getVisualOrderText());
        int space = plain.lastIndexOf(' ', cut);
        if (space > 0) cut = space;
        List<FormattedCharSequence> out = new ArrayList<>();
        out.add(Component.literal(plain.substring(0, cut).stripTrailing()).withStyle(style).getVisualOrderText());
        out.addAll(font.split(Component.literal(plain.substring(cut).stripLeading()).withStyle(style), width));
        return out;
    }

    private static Style firstStyle(Component text) {
        Style[] first = {text.getStyle()};
        text.visit((style, content) -> {
            if (content.isEmpty()) return Optional.empty();
            first[0] = style;
            return Optional.of(Boolean.TRUE);
        }, Style.EMPTY);
        return first[0];
    }
}
