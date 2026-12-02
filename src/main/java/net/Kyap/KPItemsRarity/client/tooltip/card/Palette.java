package net.Kyap.KPItemsRarity.client.tooltip.card;

import net.Kyap.KPItemsRarity.rarity.ModRarity;

/**
 * Les couleurs des fenêtres RPG (infobulles, carte de panoplie, fiche de personnage, forge), en 0xRRGGBB.
 * Une seule palette pour que tout le mod parle la même langue : vert = bonus, rouge = malus, or = au-dessus du
 * maximum, etc.
 *
 * Les valeurs ci-dessous sont celles par défaut : un resource pack peut les changer avec
 * assets/kpitemsrarity/theme.json (voir {@link ThemeLoader}), d'où des champs modifiables. Les lire au moment de
 * dessiner, jamais les recopier dans une constante : sinon le thème d'un pack ne s'appliquerait pas.
 */
public final class Palette {
    private Palette() {}

    // ---------------------------------------------------------------- Texte, du plus clair au plus discret

    public static int TEXT, TEXT_SOFT, TEXT_DIM, TEXT_FAINT;

    // ---------------------------------------------------------------- Valeurs

    public static int POSITIVE, NEGATIVE;
    /** Jet au-dessus du maximum de sa fourchette (forgemagie). */
    public static int OVERMAX;
    /** Ligne exotique (forgemagie) : rose vif, qu'aucune rareté ni palier n'utilise. */
    public static int EXO;
    /** Enchantements. */
    public static int MAGIC;
    public static int DURABILITY;
    /** Les touches à maintenir ("[Alt]", "[Z]") : discrètes. */
    public static int KEY;
    /** Partie remplie d'une barre de maintien (Ponder de Create). */
    public static int KEY_FILL;

    // ---------------------------------------------------------------- Raretés et paliers

    /** Le plus haut palier de panoplie ; les paliers vont de 1 à MAX_TIER. */
    public static final int MAX_TIER = 5;

    private static final int[] RARITY = new int[ModRarity.values().length];
    private static final int[] TIER = new int[MAX_TIER + 1];

    static {
        reset();
    }

    /** Les couleurs par défaut, celles du mod sans resource pack. */
    static void reset() {
        TEXT = 0xE9ECF2;
        TEXT_SOFT = 0xC3C9D4;
        TEXT_DIM = 0x8790A3;
        TEXT_FAINT = 0x5C6477;
        POSITIVE = 0x46E39A;
        NEGATIVE = 0xE85A5A;
        OVERMAX = 0xFFC94A;
        EXO = 0xFF5FB8;
        MAGIC = 0xC79BFF;
        DURABILITY = 0xC8A878;
        KEY = TEXT_FAINT;
        KEY_FILL = TEXT_SOFT;
        RARITY[ModRarity.COMMON.ordinal()] = 0xA9AFBA;
        RARITY[ModRarity.UNCOMMON.ordinal()] = 0x5FD35F;
        RARITY[ModRarity.RARE.ordinal()] = 0x4F8EFF;
        RARITY[ModRarity.EPIC.ordinal()] = 0xB65CFF;
        RARITY[ModRarity.LEGENDARY.ordinal()] = 0xFFA62B;
        RARITY[ModRarity.MYTHIC.ordinal()] = 0xFF4A5A;
        TIER[1] = 0xC8804F; // cuivre
        TIER[2] = 0xD2D8E0; // argent
        TIER[3] = 0xEAD9A0; // or pâle (loin de l'orange légendaire)
        TIER[4] = 0x7FD0D6; // mithril (bleu-vert glacé, loin du bleu rare)
        TIER[5] = 0xB7A3B3; // netherite (cendre)
    }

    /**
     * Applique un thème par-dessus les couleurs par défaut. Clés reconnues : text, text_soft, text_dim, text_faint,
     * positive, negative, overmax, exo, magic, durability, key, key_fill, rarity.common ... rarity.mythic, tier.1 ... tier.5.
     * Une clé inconnue est ignorée (et signalée par le chargeur).
     * @return vrai si la clé est connue
     */
    static boolean set(String key, int rgb) {
        switch (key) {
            case "text" -> TEXT = rgb;
            case "text_soft" -> TEXT_SOFT = rgb;
            case "text_dim" -> TEXT_DIM = rgb;
            case "text_faint" -> TEXT_FAINT = rgb;
            case "positive" -> POSITIVE = rgb;
            case "negative" -> NEGATIVE = rgb;
            case "overmax" -> OVERMAX = rgb;
            case "exo" -> EXO = rgb;
            case "magic" -> MAGIC = rgb;
            case "durability" -> DURABILITY = rgb;
            case "key" -> KEY = rgb;
            case "key_fill" -> KEY_FILL = rgb;
            default -> {
                if (key.startsWith("rarity.")) {
                    for (ModRarity rarity : ModRarity.values()) {
                        if (rarity.name().equalsIgnoreCase(key.substring(7))) {
                            RARITY[rarity.ordinal()] = rgb;
                            return true;
                        }
                    }
                    return false;
                }
                if (key.startsWith("tier.")) {
                    try {
                        int tier = Integer.parseInt(key.substring(5));
                        if (tier < 1 || tier > MAX_TIER) return false;
                        TIER[tier] = rgb;
                        return true;
                    } catch (NumberFormatException exception) {
                        return false;
                    }
                }
                return false;
            }
        }
        return true;
    }

    /** La couleur d'une rareté : cadre, nom, lueur. */
    public static int rarity(ModRarity rarity) {
        return RARITY[rarity.ordinal()];
    }

    /**
     * La couleur d'un PALIER de panoplie : une famille de métaux, volontairement loin des couleurs de rareté pour
     * qu'on ne confonde jamais "palier de la panoplie" et "qualité du jet".
     */
    public static int tier(int tier) {
        return TIER[Math.max(1, Math.min(MAX_TIER, tier))];
    }

    // ---------------------------------------------------------------- Calculs

    /** La couleur avec une opacité (0 transparent, 255 opaque), pour GuiGraphics. */
    public static int argb(int rgb, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0xFFFFFF);
    }

    /** Mélange de from vers to : progress = 0 donne from, progress = 1 donne to. */
    public static int mix(int from, int to, float progress) {
        int fromRed = (from >> 16) & 0xFF, fromGreen = (from >> 8) & 0xFF, fromBlue = from & 0xFF;
        int toRed = (to >> 16) & 0xFF, toGreen = (to >> 8) & 0xFF, toBlue = to & 0xFF;
        return ((int) (fromRed + (toRed - fromRed) * progress) << 16) | ((int) (fromGreen + (toGreen - fromGreen) * progress) << 8)
                | (int) (fromBlue + (toBlue - fromBlue) * progress);
    }
}
