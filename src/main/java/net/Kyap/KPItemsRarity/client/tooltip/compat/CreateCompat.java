package net.Kyap.KPItemsRarity.client.tooltip.compat;

import org.jetbrains.annotations.Nullable;

/**
 * Create, côté infobulle. Pas une dépendance de compilation : on ne lit que ce que le jeu expose à tous les mods.
 *
 *   - Ponder : "Maintenir [Z] pour y réfléchir" puis une barre qui se remplit ({@link KeyHintRule}, {@link HoldBarRule}) ;
 *     sa touche se règle dans Options > Commandes, d'où {@link #ponderKey()}.
 *   - Résumé : "Maintenir [Maj] pour un résumé" ({@link KeyHintRule}).
 */
public final class CreateCompat {
    private CreateCompat() {}

    /** Le nom de l'action Ponder dans les touches du jeu contient ce mot ("key.ponder.ponder" selon les versions). */
    private static final String PONDER_KEY = "ponder";

    /** La touche Ponder telle qu'affichée ("Z"), ou null sans Create. */
    @Nullable
    public static String ponderKey() {
        return GameKeys.keyOf(PONDER_KEY);
    }
}
