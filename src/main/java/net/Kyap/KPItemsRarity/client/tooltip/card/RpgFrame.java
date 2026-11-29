package net.Kyap.KPItemsRarity.client.tooltip.card;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

/**
 * Les dessins communs des fenêtres RPG : le cadre (ombre, fond, en-tête, bordure, ornements), les séparateurs,
 * les titres de section, la barre de défilement, et le texte coupé avec "…".
 *
 * Tout est fait d'images ({@link GuiSprites}) qu'un resource pack peut remplacer ; ici on ne décide que de leur place,
 * de leur teinte et de leur opacité. Les blanches prennent la couleur du cadre.
 */
public final class RpgFrame {
    private RpgFrame() {}

    private static final int OPAQUE = 0xFFFFFFFF, SCROLL_BAR_W = 3;

    /**
     * Le cadre complet : ombre, fond en dégradé, en-tête éventuel, contour sombre, bordure à la couleur du style,
     * reflet, puis ses ornements.
     * @param headerHeight hauteur de l'en-tête (plus clair, avec une lueur de la couleur du cadre), 0 = aucun
     */
    public static void draw(GuiGraphics g, int x, int y, int w, int h, int headerHeight, FrameStyle style) {
        float glow = style.pulse() ? breathing() : 1.0f;
        String variant = style.variant();
        GuiSprites.draw(g, GuiSprites.SHADOW, x + 2, y + 2, w + 1, h + 1, OPAQUE);
        GuiSprites.draw(g, GuiSprites.BACKGROUND_FILL, variant, x, y, w, h, OPAQUE);
        if (headerHeight > 0) drawHeader(g, x, y, w, headerHeight, style, glow);
        GuiSprites.draw(g, GuiSprites.OUTLINE, x - 1, y - 1, w + 2, h + 2, OPAQUE);
        GuiSprites.draw(g, GuiSprites.BORDER, variant, x, y, w, h, tint(style.accent(), glow));
        GuiSprites.draw(g, GuiSprites.SHEEN, x + 1, y + 1, w - 2, 1, OPAQUE);
        drawOrnaments(g, x, y, w, h, style.accent(), style.ornaments());
    }

    /** Entre 0.4 et 1, au rythme d'une respiration lente. */
    private static float breathing() {
        return 0.7f + 0.3f * (float) Math.sin(Util.getMillis() / 380.0);
    }

    /** La couleur en teinte d'image, avec une opacité de 0 à 1. */
    private static int tint(int rgb, float opacity) {
        return Palette.argb(rgb, Math.round(255 * opacity));
    }

    private static void drawHeader(GuiGraphics g, int x, int y, int w, int headerHeight, FrameStyle style, float glow) {
        GuiSprites.draw(g, GuiSprites.HEADER, style.variant(), x, y, w, headerHeight, OPAQUE);
        GuiSprites.draw(g, GuiSprites.HEADER_GLOW, x + 1, y + 1, w - 2, Math.min(headerHeight, 26) - 1, tint(style.accent(), glow));
        separator(g, x + 6, x + w - 6, y + headerHeight, style.accent());
    }

    private static void drawOrnaments(GuiGraphics g, int x, int y, int w, int h, int accent, int ornaments) {
        int bright = tint(Palette.mix(accent, 0xFFFFFF, 0.35f), 1f);
        GuiSprites.draw(g, GuiSprites.CORNERS, x - 1, y - 1, w + 2, h + 2, bright);
        if (ornaments >= 1) {
            GuiSprites.draw(g, GuiSprites.GEM, x - 3, y + h / 2 - 3, 7, 7, bright);
            GuiSprites.draw(g, GuiSprites.GEM, x + w - 4, y + h / 2 - 3, 7, 7, bright);
            GuiSprites.draw(g, GuiSprites.CORNERS_INNER, x + 2, y + 2, w - 4, h - 4, tint(accent, 0.56f)); // deuxième équerre, plus discrète
        }
        if (ornaments >= 2) {
            int cx = x + w / 2;
            crest(g, cx, y, bright, accent);
            crest(g, cx, y + h - 1, bright, accent);
        }
    }

    /** Blason : une barre et un losange, centrés sur (cx, cy). */
    private static void crest(GuiGraphics g, int cx, int cy, int bright, int accent) {
        GuiSprites.draw(g, GuiSprites.CREST, cx - 7, cy - 1, 15, 3, tint(accent, 1f));
        GuiSprites.draw(g, GuiSprites.CREST_GEM, cx - 1, cy - 3, 3, 7, bright);
    }

    /** Un contour d'un pixel à l'intérieur du rectangle (x, y, w, h), d'une couleur unie (sans image). */
    public static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    /** Encadré (fond léger et contour) à la couleur donnée ; {@code opacity} de 0 à 1 l'atténue (passif inactif...). */
    public static void box(GuiGraphics g, int x, int y, int w, int h, int color, float opacity) {
        GuiSprites.draw(g, GuiSprites.BOX, x, y, w, h, tint(color, opacity));
    }

    /** Trait fin avec un petit losange au centre. */
    public static void separator(GuiGraphics g, int x1, int x2, int y, int accent) {
        GuiSprites.draw(g, GuiSprites.SEPARATOR, x1, y, x2 - x1, 1, tint(accent, 1f));
        int cx = (x1 + x2) / 2;
        GuiSprites.draw(g, GuiSprites.SEPARATOR_GEM, cx - 2, y - 1, 4, 3, tint(Palette.mix(accent, 0xFFFFFF, 0.2f), 1f));
    }

    /** Trait plein largeur d'une couleur donnée (séparation de sections, pied). */
    public static void rule(GuiGraphics g, int x1, int x2, int y, int color, float opacity) {
        GuiSprites.draw(g, GuiSprites.RULE, x1, y, x2 - x1, 1, tint(color, opacity));
    }

    /** Petit titre de section : "Enchantements ─────────". */
    public static void sectionTitle(GuiGraphics g, Font font, Component title, int x, int y, int width, int color) {
        g.drawString(font, title, x, y, color, true);
        int lineX = x + font.width(title) + 5;
        if (lineX < x + width) GuiSprites.draw(g, GuiSprites.SECTION_LINE, lineX, y + 4, x + width - lineX, 1, tint(color, 1f));
    }

    /** Socle sous l'aperçu d'un objet, à la couleur du cadre. */
    public static void pedestal(GuiGraphics g, int x, int y, int w, int h, int accent) {
        GuiSprites.draw(g, GuiSprites.PEDESTAL, x, y, w, h, tint(accent, 1f));
    }

    /** Barre de défilement et flèches ▴ / ▾ d'une zone qui défile, à dessiner APRÈS son contenu (découpe levée). */
    public static void scrollChrome(GuiGraphics g, Font font, int x, int width, int barRight, int top, int view,
                                    int contentH, int offset, int max, int accent) {
        int bottom = top + view;
        int barX = barRight - SCROLL_BAR_W;
        int thumbH = Math.max(12, view * view / Math.max(1, contentH));
        int thumbY = top + (int) ((view - thumbH) * (max > 0 ? offset / (float) max : 0f));
        GuiSprites.draw(g, GuiSprites.SCROLL_TRACK, barX, top, SCROLL_BAR_W, view, OPAQUE);
        GuiSprites.draw(g, GuiSprites.SCROLL_THUMB, barX, thumbY, SCROLL_BAR_W, thumbH, tint(accent, 1f));
        int arrowX = x + (width - font.width("▾")) / 2;
        int arrowColor = Palette.argb(Palette.mix(accent, 0xFFFFFF, 0.25f), 0xFF);
        if (offset < max) g.drawString(font, "▾", arrowX, bottom - 1, arrowColor, true);
        if (offset > 0) g.drawString(font, "▴", arrowX, top - 4, arrowColor, true);
    }

    /** Le texte tel quel s'il tient dans maxWidth, sinon coupé avec "…". */
    public static FormattedCharSequence fit(Font font, Component text, int maxWidth) {
        if (font.width(text) <= maxWidth) return text.getVisualOrderText();
        var cut = font.substrByWidth(text, Math.max(0, maxWidth - font.width("…")));
        return Language.getInstance().getVisualOrder(
                FormattedText.composite(cut, FormattedText.of("…")));
    }
}
