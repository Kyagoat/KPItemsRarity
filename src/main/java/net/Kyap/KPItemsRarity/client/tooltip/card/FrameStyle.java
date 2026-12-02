package net.Kyap.KPItemsRarity.client.tooltip.card;

import net.Kyap.KPItemsRarity.rarity.ModRarity;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * L'allure du cadre d'une fenêtre.
 *
 * @param accent    couleur du cadre (rareté, palier de panoplie)
 * @param pulse     le cadre "respire" doucement
 * @param ornaments 0 : équerres d'angle ; 1 : + losanges sur les côtés et deuxième équerre ; 2 : + blasons
 * @param variant   nom des images propres à ce cadre qu'un resource pack peut fournir ("epic" : frame/border_epic...),
 *                  null pour un cadre sans variante
 */
public record FrameStyle(int accent, boolean pulse, int ornaments, @Nullable String variant) {

    public FrameStyle(int accent, boolean pulse, int ornaments) {
        this(accent, pulse, ornaments, null);
    }

    /** Un cadre simple, sans ornement ni respiration (petites fenêtres d'aide). */
    public static FrameStyle plain(int accent) {
        return new FrameStyle(accent, false, 0);
    }

    /** Selon la rareté de l'objet : Rare et Épique ornés, Légendaire et Mythique ornés et vivants. */
    public static FrameStyle of(ModRarity rarity) {
        int accent = Palette.rarity(rarity);
        String variant = rarity.name().toLowerCase(Locale.ROOT);
        return switch (rarity) {
            case COMMON, UNCOMMON -> new FrameStyle(accent, false, 0, variant);
            case RARE, EPIC -> new FrameStyle(accent, false, 1, variant);
            case LEGENDARY, MYTHIC -> new FrameStyle(accent, true, 2, variant);
        };
    }

    /** Selon le palier d'une panoplie : ornée à partir du palier 3, vivante au dernier palier. */
    public static FrameStyle ofTier(int tier) {
        int ornaments = tier >= Palette.MAX_TIER ? 2 : tier >= 3 ? 1 : 0;
        return new FrameStyle(Palette.tier(tier), tier >= Palette.MAX_TIER, ornaments, "tier_" + tier);
    }
}
