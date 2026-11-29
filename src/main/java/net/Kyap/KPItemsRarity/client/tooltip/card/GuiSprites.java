package net.Kyap.KPItemsRarity.client.tooltip.card;

import com.mojang.blaze3d.systems.RenderSystem;
import net.Kyap.KPItemsRarity.KPItemsRarity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Les images des fenêtres RPG, dans assets/kpitemsrarity/textures/gui/sprites/frame/ : un resource pack les remplace
 * en mettant les siennes au même chemin. Leur découpage (étirées, ou en 9 cases dont les coins restent fixes) est dans
 * le .mcmeta à côté de chaque image.
 *
 * Les images blanches sont teintées en dessinant (couleur de la rareté, du palier) : un seul jeu suffit pour toutes.
 * Un pack peut aussi donner une image propre à une variante, dessinée telle quelle sans teinte : frame/border_epic,
 * frame/background_fill_tier_5... (variantes : common ... mythic, tier_1 ... tier_5 ; voir {@link FrameStyle#variant}).
 */
public final class GuiSprites {
    private GuiSprites() {}

    // Cadre (dans l'ordre du dessin)
    public static final ResourceLocation SHADOW = frame("shadow");
    public static final ResourceLocation BACKGROUND_FILL = frame("background_fill");
    public static final ResourceLocation HEADER = frame("header");
    public static final ResourceLocation HEADER_GLOW = frame("header_glow");
    public static final ResourceLocation OUTLINE = frame("outline");
    public static final ResourceLocation BORDER = frame("border");
    public static final ResourceLocation SHEEN = frame("sheen");
    public static final ResourceLocation CORNERS = frame("corners");
    public static final ResourceLocation CORNERS_INNER = frame("corners_inner");
    public static final ResourceLocation GEM = frame("gem");
    public static final ResourceLocation CREST = frame("crest");
    public static final ResourceLocation CREST_GEM = frame("crest_gem");
    // Traits et encadrés
    public static final ResourceLocation SEPARATOR = frame("separator");
    public static final ResourceLocation SEPARATOR_GEM = frame("separator_gem");
    public static final ResourceLocation RULE = frame("rule");
    public static final ResourceLocation SECTION_LINE = frame("section_line");
    public static final ResourceLocation BOX = frame("box");
    public static final ResourceLocation PEDESTAL = frame("pedestal");
    public static final ResourceLocation SCROLL_TRACK = frame("scroll_track");
    public static final ResourceLocation SCROLL_THUMB = frame("scroll_thumb");

    private static ResourceLocation frame(String name) {
        return KPItemsRarity.id("frame/" + name);
    }

    /** L'image teintée de {@code argb} (0xFFFFFFFF = telle quelle). */
    public static void draw(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int width, int height, int argb) {
        if (width <= 0 || height <= 0) return;
        RenderSystem.enableBlend(); // les images ont de la transparence ; blitSprite ne l'active pas de lui-même
        graphics.setColor(((argb >> 16) & 0xFF) / 255f, ((argb >> 8) & 0xFF) / 255f, (argb & 0xFF) / 255f, ((argb >>> 24) & 0xFF) / 255f);
        graphics.blitSprite(sprite, x, y, width, height);
        graphics.setColor(1f, 1f, 1f, 1f);
    }

    /**
     * L'image d'une variante si un pack la fournit (dessinée sans teinte, avec seulement l'opacité de {@code argb}),
     * sinon l'image commune teintée.
     */
    public static void draw(GuiGraphics graphics, ResourceLocation sprite, @Nullable String variant, int x, int y, int width, int height, int argb) {
        if (variant != null) {
            ResourceLocation own = sprite.withSuffix("_" + variant);
            if (exists(own)) {
                draw(graphics, own, x, y, width, height, (argb & 0xFF000000) | 0xFFFFFF);
                return;
            }
        }
        draw(graphics, sprite, x, y, width, height, argb);
    }

    private static boolean exists(ResourceLocation sprite) {
        return !Minecraft.getInstance().getGuiSprites().getSprite(sprite).contents().name().equals(MissingTextureAtlasSprite.getLocation());
    }
}
