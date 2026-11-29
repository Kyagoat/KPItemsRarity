package net.Kyap.KPItemsRarity.client.tooltip.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.Kyap.KPItemsRarity.client.tooltip.text.Texts;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Les touches du jeu telles qu'elles s'affichent ("Z", "Maj", "Alt"), pour reconnaître une touche citée dans un texte. */
public final class GameKeys {
    private GameKeys() {}

    /** Les touches de modification, citées par les mods sans être liées à une action ("Maintenir [Maj]..."). */
    private static final int[] MODIFIERS = {GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_LEFT_ALT};

    /**
     * Les noms que les mods écrivent pour les touches de modification, en plus de ceux du jeu : Create écrit "Maj"
     * (sa propre traduction) quand le jeu, lui, dit "Maj. gauche". Les clés de langue de Create sont lues si elles existent.
     */
    private static final List<String> MODIFIER_NAMES = List.of("shift", "maj", "ctrl", "control", "alt");
    private static final List<String> MODIFIER_LANG_KEYS = List.of("create.tooltip.keyShift", "create.tooltip.keyCtrl");

    public static boolean isKeyName(String name) {
        return names().contains(normalize(name));
    }

    /** "Maj." , " MAJ " -> "maj" : sans casse, espaces ni ponctuation, pour comparer ce que le jeu et les mods écrivent. */
    private static String normalize(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
    }

    /** La touche d'une action du jeu dont le nom contient {@code fragment} ("ponder"), telle qu'affichée ; null sinon. */
    @Nullable
    public static String keyOf(String fragment) {
        for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) {
            if (mapping.getName().toLowerCase(Locale.ROOT).contains(fragment)) return display(mapping);
        }
        return null;
    }

    /** Relu à chaque fois : le joueur peut changer ses touches à tout moment (une centaine d'entrées, c'est léger). */
    private static Set<String> names() {
        Set<String> names = new HashSet<>(MODIFIER_NAMES);
        for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) names.add(normalize(display(mapping)));
        for (int key : MODIFIERS) {
            names.add(normalize(Texts.shortKey(InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName()).getString()));
        }
        Language language = Language.getInstance();
        for (String langKey : MODIFIER_LANG_KEYS) {
            if (language.has(langKey)) names.add(normalize(language.getOrDefault(langKey)));
        }
        names.remove("");
        return names;
    }

    private static String display(KeyMapping mapping) {
        return Texts.shortKey(mapping.getTranslatedKeyMessage()).getString();
    }
}
