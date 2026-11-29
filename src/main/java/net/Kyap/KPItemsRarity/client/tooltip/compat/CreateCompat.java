package net.Kyap.KPItemsRarity.client.tooltip.compat;

import net.Kyap.KPItemsRarity.client.tooltip.card.Palette;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Create, côté infobulle. Pas une dépendance de compilation : on ne lit que ce que le jeu expose à tous les mods.
 *
 *   - Ponder : "Maintenir [Z] pour y réfléchir" puis une barre qui se remplit ({@link KeyHintRule}, {@link HoldBarRule}) ;
 *     sa touche se règle dans Options > Commandes, d'où {@link #ponderKey()}.
 *   - Résumé : Create le cache derrière "Maintenir [Maj] pour un sommaire". On le montre directement, comme notre
 *     propre description ({@link #description}), et l'aide [Maj] disparaît ({@link #isSummaryKey}).
 */
public final class CreateCompat {
    private CreateCompat() {}

    /** Le nom de l'action Ponder dans les touches du jeu contient ce mot ("key.ponder.ponder" selon les versions). */
    private static final String PONDER_KEY = "ponder";

    /** Create écrit "Maj" avec sa propre traduction ; "Shift" sans elle. */
    private static final String SHIFT_LANG_KEY = "create.tooltip.keyShift";
    /** Create souligne ses mots importants entre "_" ("_Presse_ les objets...") : on garde les mots, pas les traits. */
    private static final String HIGHLIGHT = "_";

    /** La touche Ponder telle qu'affichée ("Z"), ou null sans Create. */
    @Nullable
    public static String ponderKey() {
        return GameKeys.keyOf(PONDER_KEY);
    }

    /** La touche citée par l'aide du résumé ("Maj"), qui n'a plus lieu d'être puisque le résumé est déjà affiché. */
    public static boolean isSummaryKey(String key) {
        String name = GameKeys.normalize(key);
        return name.equals("shift") || name.equals(GameKeys.normalize(Language.getInstance().getOrDefault(SHIFT_LANG_KEY, "shift")));
    }

    /**
     * Le résumé que Create montre avec [Maj], lu directement dans ses traductions : "&lt;objet&gt;.tooltip.summary",
     * puis chaque "Quand ... : ..." ("condition1" / "behaviour1", "condition2"...). Vide si l'objet n'en a pas
     * (ou sans Create). Les commandes ([Ctrl], "control1" / "action1") restent derrière leur touche.
     */
    public static List<Component> description(ItemStack stack) {
        Language language = Language.getInstance();
        String base = stack.getDescriptionId() + ".tooltip.";
        if (!language.has(base + "summary")) return List.of();
        List<Component> paragraphs = new ArrayList<>();
        paragraphs.add(Component.literal(plain(language.getOrDefault(base + "summary"))));
        for (int i = 1; language.has(base + "condition" + i); i++) {
            String behaviour = language.getOrDefault(base + "behaviour" + i, "");
            paragraphs.add(Component.literal(plain(language.getOrDefault(base + "condition" + i)) + " : ")
                    .withStyle(style -> style.withColor(Palette.TEXT_SOFT))
                    .append(Component.literal(plain(behaviour)).withStyle(style -> style.withColor(Palette.TEXT_DIM))));
        }
        return paragraphs;
    }

    private static String plain(String text) {
        return text.replace(HIGHLIGHT, "").trim();
    }
}
