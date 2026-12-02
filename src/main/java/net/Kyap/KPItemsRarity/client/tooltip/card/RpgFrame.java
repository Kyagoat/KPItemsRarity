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
    public static void draw(GuiGraphics graphics, int x, int y, int width, int height, int headerHeight, FrameStyle style) {
        float glow = style.pulse() ? breathing() : 1.0f;
        String variant = style.variant();
        GuiSprites.draw(graphics, GuiSprites.SHADOW, x + 2, y + 2, width + 1, height + 1, OPAQUE);
        GuiSprites.draw(graphics, GuiSprites.BACKGROUND_FILL, variant, x, y, width, height, OPAQUE);
        if (headerHeight > 0) drawHeader(graphics, x, y, width, headerHeight, style, glow);
        GuiSprites.draw(graphics, GuiSprites.OUTLINE, x - 1, y - 1, width + 2, height + 2, OPAQUE);
        GuiSprites.draw(graphics, GuiSprites.BORDER, variant, x, y, width, height, tint(style.accent(), glow));
        GuiSprites.draw(graphics, GuiSprites.SHEEN, x + 1, y + 1, width - 2, 1, OPAQUE);
        drawOrnaments(graphics, x, y, width, height, style.accent(), style.ornaments());
    }

    /** Entre 0.4 et 1, au rythme d'une respiration lente. */
    private static float breathing() {
        return 0.7f + 0.3f * (float) Math.sin(Util.getMillis() / 380.0);
    }

    /** La couleur en teinte d'image, avec une opacité de 0 à 1. */
    private static int tint(int rgb, float opacity) {
        return Palette.argb(rgb, Math.round(255 * opacity));
    }

    private static void drawHeader(GuiGraphics graphics, int x, int y, int width, int headerHeight, FrameStyle style, float glow) {
        GuiSprites.draw(graphics, GuiSprites.HEADER, style.variant(), x, y, width, headerHeight, OPAQUE);
        GuiSprites.draw(graphics, GuiSprites.HEADER_GLOW, x + 1, y + 1, width - 2, Math.min(headerHeight, 26) - 1, tint(style.accent(), glow));
        separator(graphics, x + 6, x + width - 6, y + headerHeight, style.accent());
    }

    private static void drawOrnaments(GuiGraphics graphics, int x, int y, int width, int height, int accent, int ornaments) {
        int bright = tint(Palette.mix(accent, 0xFFFFFF, 0.35f), 1f);
        GuiSprites.draw(graphics, GuiSprites.CORNERS, x - 1, y - 1, width + 2, height + 2, bright);
        if (ornaments >= 1) {
            GuiSprites.draw(graphics, GuiSprites.GEM, x - 3, y + height / 2 - 3, 7, 7, bright);
            GuiSprites.draw(graphics, GuiSprites.GEM, x + width - 4, y + height / 2 - 3, 7, 7, bright);
            GuiSprites.draw(graphics, GuiSprites.CORNERS_INNER, x + 2, y + 2, width - 4, height - 4, tint(accent, 0.56f)); // deuxième équerre, plus discrète
        }
        if (ornaments >= 2) {
            int centerX = x + width / 2;
            crest(graphics, centerX, y, bright, accent);
            crest(graphics, centerX, y + height - 1, bright, accent);
        }
    }

    /** Blason : une barre et un losange, centrés sur (cx, cy). */
    private static void crest(GuiGraphics graphics, int centerX, int centerY, int bright, int accent) {
        GuiSprites.draw(graphics, GuiSprites.CREST, centerX - 7, centerY - 1, 15, 3, tint(accent, 1f));
        GuiSprites.draw(graphics, GuiSprites.CREST_GEM, centerX - 1, centerY - 3, 3, 7, bright);
    }

    /** Un contour d'un pixel à l'intérieur du rectangle (x, y, w, h), d'une couleur unie (sans image). */
    public static void outline(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y + 1, x + 1, y + height - 1, color);
        graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    /** Encadré (fond léger et contour) à la couleur donnée ; {@code opacity} de 0 à 1 l'atténue (passif inactif...). */
    public static void box(GuiGraphics graphics, int x, int y, int width, int height, int color, float opacity) {
        GuiSprites.draw(graphics, GuiSprites.BOX, x, y, width, height, tint(color, opacity));
    }

    /** Trait fin avec un petit losange au centre. */
    public static void separator(GuiGraphics graphics, int x1, int x2, int y, int accent) {
        GuiSprites.draw(graphics, GuiSprites.SEPARATOR, x1, y, x2 - x1, 1, tint(accent, 1f));
        int centerX = (x1 + x2) / 2;
        GuiSprites.draw(graphics, GuiSprites.SEPARATOR_GEM, centerX - 2, y - 1, 4, 3, tint(Palette.mix(accent, 0xFFFFFF, 0.2f), 1f));
    }

    /** Trait plein largeur d'une couleur donnée (séparation de sections, pied). */
    public static void rule(GuiGraphics graphics, int x1, int x2, int y, int color, float opacity) {
        GuiSprites.draw(graphics, GuiSprites.RULE, x1, y, x2 - x1, 1, tint(color, opacity));
    }

    /** Petit titre de section : "Enchantements ─────────". */
    public static void sectionTitle(GuiGraphics graphics, Font font, Component title, int x, int y, int width, int color) {
        graphics.drawString(font, title, x, y, color, true);
        int lineX = x + font.width(title) + 5;
        if (lineX < x + width) GuiSprites.draw(graphics, GuiSprites.SECTION_LINE, lineX, y + 4, x + width - lineX, 1, tint(color, 1f));
    }

    /** Socle sous l'aperçu d'un objet, à la couleur du cadre. */
    public static void pedestal(GuiGraphics graphics, int x, int y, int width, int height, int accent) {
        GuiSprites.draw(graphics, GuiSprites.PEDESTAL, x, y, width, height, tint(accent, 1f));
    }

    /** Barre de défilement et flèches ▴ / ▾ d'une zone qui défile, à dessiner APRÈS son contenu (découpe levée). */
    public static void scrollChrome(GuiGraphics graphics, Font font, int x, int width, int barRight, int top, int view,
                                    int contentH, int offset, int max, int accent) {
        int bottom = top + view;
        int barX = barRight - SCROLL_BAR_W;
        int thumbH = Math.max(12, view * view / Math.max(1, contentH));
        int thumbY = top + (int) ((view - thumbH) * (max > 0 ? offset / (float) max : 0f));
        GuiSprites.draw(graphics, GuiSprites.SCROLL_TRACK, barX, top, SCROLL_BAR_W, view, OPAQUE);
        GuiSprites.draw(graphics, GuiSprites.SCROLL_THUMB, barX, thumbY, SCROLL_BAR_W, thumbH, tint(accent, 1f));
        int arrowX = x + (width - font.width("▾")) / 2;
        int arrowColor = Palette.argb(Palette.mix(accent, 0xFFFFFF, 0.25f), 0xFF);
        if (offset < max) graphics.drawString(font, "▾", arrowX, bottom - 1, arrowColor, true);
        if (offset > 0) graphics.drawString(font, "▴", arrowX, top - 4, arrowColor, true);
    }

    /** Le texte tel quel s'il tient dans maxWidth, sinon coupé avec "…". */
    public static FormattedCharSequence fit(Font font, Component text, int maxWidth) {
        if (font.width(text) <= maxWidth) return text.getVisualOrderText();
        var cut = font.substrByWidth(text, Math.max(0, maxWidth - font.width("…")));
        return Language.getInstance().getVisualOrder(
                FormattedText.composite(cut, FormattedText.of("…")));
    }
}
