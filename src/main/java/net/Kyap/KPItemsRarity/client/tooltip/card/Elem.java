package net.Kyap.KPItemsRarity.client.tooltip.card;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Un élément du corps d'une fenêtre (infobulle d'objet ou carte de panoplie). Chacun sait sa hauteur, la largeur
 * qu'il demande et comment se dessiner : le moteur ({@link CardRenderer}) n'a plus qu'à les empiler.
 *
 *   Line     une ligne de texte, avec un texte grisé aligné à droite (ou l'indice "[Alt]")
 *   Title    un petit titre de section avec son trait ("Enchantements ───")
 *   Gap      un espace vide
 *   Rule     un trait de séparation
 *   Text     un texte libre, retourné à la largeur de la fenêtre (lore, descriptions)
 *   ItemLine une ligne avec un petit objet dans sa case ("+3  [casque] Casque en bois")
 *   Passive  l'encadré d'un passif
 *   Image    une image d'un autre mod (emplacements d'appât de Tide, contenu d'une sacoche...)
 */
public sealed interface Elem permits Elem.Line, Elem.Title, Elem.Gap, Elem.Rule, Elem.Text, Elem.ItemLine, Elem.Passive, Elem.Image {

    /** Hauteur d'une ligne de texte du corps. */
    int LINE_H = 11;

    int height(Font font, int wrapWidth);

    /** Largeur que le contenu demande à la fenêtre (0 : il s'adapte à la largeur). */
    int width(Font font);

    void draw(GuiGraphics graphics, Font font, Area area, int y);

    /**
     * Zone du corps : bords gauche et droit, largeur utile, place gardée à droite pour la barre de défilement
     * (0 sans défilement) et largeur où retourner le texte.
     */
    record Area(int left, int right, int inner, int gutter, int wrapWidth) {
        int textRight() {
            return right - gutter;
        }
    }

    // ---------------------------------------------------------------- Texte

    /** Une ligne : texte à gauche (décalé de {@code indent}), texte à droite, ou l'indice "[Alt]" s'il tient. */
    record Line(Component left, Component right, int indent, boolean hint) implements Elem {
        public Line(Component left) {
            this(left, Component.empty(), 0, false);
        }

        public Line(Component left, Component right) {
            this(left, right, 0, false);
        }

        public Line(Component left, int indent) {
            this(left, Component.empty(), indent, false);
        }

        /** La même ligne avec un indice ("[Alt] pour le détail") à droite, affiché seulement s'il tient. */
        public Line withHint(Component hintText) {
            return new Line(left, hintText, indent, true);
        }

        @Override
        public int height(Font font, int wrapWidth) {
            return LINE_H;
        }

        @Override
        public int width(Font font) {
            int width = indent + font.width(left);
            int rightWidth = hint ? 0 : font.width(right);
            return rightWidth > 0 ? width + 12 + rightWidth : width;
        }

        @Override
        public void draw(GuiGraphics graphics, Font font, Area area, int y) {
            Component rightText = right;
            int room = area.inner() - area.gutter();
            if (hint && font.width(left) + indent + 8 + font.width(rightText) > room) rightText = Component.empty();
            int rightW = font.width(rightText);
            int leftMax = room - indent - (rightW > 0 ? rightW + 6 : 0);
            graphics.drawString(font, RpgFrame.fit(font, left, leftMax), area.left() + indent, y, 0xFFFFFF, true);
            if (rightW > 0) graphics.drawString(font, rightText, area.textRight() - rightW, y, 0xFFFFFF, true);
        }
    }

    /** Petit titre de section, suivi d'un trait jusqu'au bord. */
    record Title(Component title, int color) implements Elem {
        @Override
        public int height(Font font, int wrapWidth) {
            return 12;
        }

        @Override
        public int width(Font font) {
            return font.width(title) + 20;
        }

        @Override
        public void draw(GuiGraphics graphics, Font font, Area area, int y) {
            RpgFrame.sectionTitle(graphics, font, title, area.left(), y, area.inner(), color);
        }
    }

    record Gap(int height) implements Elem {
        /** L'espace habituel entre deux sections. */
        public static final Gap SECTION = new Gap(3);

        @Override
        public int height(Font font, int wrapWidth) {
            return height;
        }

        @Override
        public int width(Font font) {
            return 0;
        }

        @Override
        public void draw(GuiGraphics graphics, Font font, Area area, int y) {}
    }

    /** Trait fin de séparation (avant le texte libre du bas). */
    record Rule() implements Elem {
        @Override
        public int height(Font font, int wrapWidth) {
            return 6;
        }

        @Override
        public int width(Font font) {
            return 0;
        }

        @Override
        public void draw(GuiGraphics graphics, Font font, Area area, int y) {
            RpgFrame.rule(graphics, area.left(), area.right(), y + 1, Palette.TEXT_FAINT, 1f);
        }
    }

    /** Texte libre (lore, descriptions, textes des autres mods), retourné à la largeur ; un paragraphe vide = ligne vide. */
    final class Text implements Elem {
        private static final int LINE_H = 10, MIN_WIDTH = 40;
        private static final int HINT_GAP = 6;
        private final List<Wrapped> paragraphs = new ArrayList<>();
        private final int color;
        /** Touches au bout de la première ligne ("[Z] [Maj]"), la ligne s'arrêtant avant elles ; null s'il n'y en a pas. */
        @Nullable private final Keys keys;

        public Text(List<Component> paragraphs, int color) {
            this(paragraphs, color, null);
        }

        public Text(List<Component> paragraphs, int color, @Nullable Keys keys) {
            for (Component paragraph : paragraphs) this.paragraphs.add(new Wrapped(paragraph, MIN_WIDTH));
            this.color = color;
            this.keys = keys;
        }

        @Override
        public int height(Font font, int wrapWidth) {
            int lines = 0;
            for (int i = 0; i < paragraphs.size(); i++) lines += paragraphs.get(i).lines(font, wrapWidth, reserve(font, i)).size();
            return lines * LINE_H;
        }

        /** Place gardée à droite de la première ligne du premier paragraphe, pour les touches. */
        private int reserve(Font font, int paragraph) {
            return paragraph == 0 && keys != null ? font.width(keys.text()) + HINT_GAP : 0;
        }

        @Override
        public int width(Font font) {
            return 0;
        }

        @Override
        public void draw(GuiGraphics graphics, Font font, Area area, int y) {
            if (keys != null) keys.draw(graphics, font, area.textRight() - font.width(keys.text()), y);
            for (int i = 0; i < paragraphs.size(); i++) {
                for (FormattedCharSequence line : paragraphs.get(i).lines(font, area.wrapWidth(), reserve(font, i))) {
                    graphics.drawString(font, line, area.left(), y, color, true);
                    y += LINE_H;
                }
            }
        }
    }

    /**
     * Des touches à citer ("[Z] [Maj]"), et peut-être un maintien en cours sur la première : un trait sous elle se
     * remplit de gauche à droite. Le texte ne change pas pendant le maintien, la description autour ne bouge donc pas.
     *
     * @param text     les touches
     * @param barWidth largeur de la première touche, sous laquelle le trait se remplit
     * @param progress remplissage, de 0 à 1 ; -1 sans maintien
     */
    public record Keys(Component text, int barWidth, float progress) {
        void draw(GuiGraphics graphics, Font font, int x, int y) {
            graphics.drawString(font, text, x, y, 0xFFFFFF, true);
            if (progress < 0) return;
            int under = y + 9;
            graphics.fill(x, under, x + barWidth, under + 1, 0x60000000 | (Palette.KEY & 0xFFFFFF));
            graphics.fill(x, under, x + Math.round(barWidth * progress), under + 1, 0xFF000000 | Palette.KEY_FILL);
        }
    }

    /**
     * Une ligne avec un petit objet dans sa case, teintée de {@code color} : "+3  [casque] Casque en bois". Plusieurs
     * objets (les pièces portées d'une panoplie) défilent, un par seconde ; sans objet, pas de case.
     */
    record ItemLine(Component value, List<ItemStack> items, Component name, int color) implements Elem {
        private static final int ICON = 10, BOX = 12, HEIGHT_WITH_ICON = 14;
        private static final long CYCLE_MS = 1000;

        @Override
        public int height(Font font, int wrapWidth) {
            return items.isEmpty() ? LINE_H : HEIGHT_WITH_ICON;
        }

        @Override
        public int width(Font font) {
            return font.width(value) + 4 + (items.isEmpty() ? 0 : BOX + 3) + font.width(name);
        }

        @Override
        public void draw(GuiGraphics graphics, Font font, Area area, int y) {
            int x = area.left(), textY = y + (items.isEmpty() ? 0 : 3);
            graphics.drawString(font, value, x, textY, 0xFFFFFF, true);
            x += font.width(value) + 4;
            if (!items.isEmpty()) {
                drawBox(graphics, items.get((int) ((Util.getMillis() / CYCLE_MS) % items.size())), x, y);
                x += BOX + 3;
            }
            graphics.drawString(font, name, x, textY, 0xFFFFFF, true);
        }

        private void drawBox(GuiGraphics graphics, ItemStack item, int x, int y) {
            RpgFrame.box(graphics, x, y, BOX, BOX, color, 1f);
            graphics.pose().pushPose();
            graphics.pose().translate(x + 1, y + 1, 0);
            graphics.pose().scale(ICON / 16f, ICON / 16f, 1f);
            graphics.renderFakeItem(item, 0, 0);
            graphics.pose().popPose();
        }
    }

    // ---------------------------------------------------------------- Encadrés

    /**
     * Encadré d'un passif : nom et voyant d'état sur la première ligne, puis sa description retournée à la largeur.
     * Plus pâle quand le passif n'est pas actif.
     */
    final class Passive implements Elem {
        private static final int PAD = 5, NAME_H = 11, LINE_H = 10, MIN_WIDTH = 60;
        /** Marge au-dessus et en dessous du contenu, espace sous l'encadré. */
        private static final int INSIDE_TOP = 4, INSIDE_BOTTOM = 4, BELOW = 3;
        private final Component name, state;
        private final Wrapped description;
        private final int color;
        private final boolean on;

        /**
         * @param state voyant à droite du nom (actif, en recharge...)
         * @param on    le passif agit en ce moment
         */
        public Passive(Component name, Component state, Component description, int color, boolean on) {
            this.name = name;
            this.state = state;
            this.description = new Wrapped(description, MIN_WIDTH);
            this.color = color;
            this.on = on;
        }

        private List<FormattedCharSequence> descriptionLines(Font font, int wrapWidth) {
            return description.lines(font, wrapWidth - 2 * PAD);
        }

        @Override
        public int height(Font font, int wrapWidth) {
            int lines = descriptionLines(font, wrapWidth).size();
            return INSIDE_TOP + NAME_H + lines * LINE_H + INSIDE_BOTTOM + BELOW;
        }

        @Override
        public int width(Font font) {
            return 0;
        }

        @Override
        public void draw(GuiGraphics graphics, Font font, Area area, int y) {
            int x0 = area.left(), x1 = area.textRight(), y0 = y + 1, y1 = y + height(font, area.wrapWidth()) - BELOW;
            RpgFrame.box(graphics, x0, y0, x1 - x0, y1 - y0, color, on ? 1f : 0.5f);
            int textY = y0 + INSIDE_TOP;
            graphics.drawString(font, name, x0 + PAD, textY, 0xFFFFFF, true);
            graphics.drawString(font, state, x1 - PAD - font.width(state), textY, 0xFFFFFF, true);
            textY += NAME_H;
            for (FormattedCharSequence line : descriptionLines(font, area.wrapWidth())) {
                graphics.drawString(font, line, x0 + PAD, textY, on ? 0xE8E8E8 : Palette.TEXT_DIM, true);
                textY += LINE_H;
            }
        }
    }

    /** Image d'un autre mod, dessinée telle quelle dans le corps. */
    record Image(ClientTooltipComponent component) implements Elem {
        @Override
        public int height(Font font, int wrapWidth) {
            return component.getHeight() + 3;
        }

        @Override
        public int width(Font font) {
            return component.getWidth(font);
        }

        @Override
        public void draw(GuiGraphics graphics, Font font, Area area, int y) {
            component.renderImage(font, area.left(), y + 1, graphics);
        }
    }
}
