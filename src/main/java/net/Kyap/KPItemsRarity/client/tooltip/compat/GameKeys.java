package net.Kyap.KPItemsRarity.client.tooltip.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.Kyap.KPItemsRarity.client.tooltip.text.Texts;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Les touches du jeu telles qu'elles s'affichent ("Z", "Maj", "Alt"), pour reconnaître une touche citée dans un texte. */
public final class GameKeys {
    private GameKeys() {}

    /** Les touches de modification, citées par les mods sans être liées à une action ("Maintenir [Maj]..."). */
    private static final int[] MODIFIERS = {GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_LEFT_ALT};

    public static boolean isKeyName(String name) {
        return names().contains(name.trim().toLowerCase(Locale.ROOT));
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
        Set<String> names = new HashSet<>();
        for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) names.add(display(mapping).toLowerCase(Locale.ROOT));
        for (int key : MODIFIERS) {
            names.add(Texts.shortKey(InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName()).getString().toLowerCase(Locale.ROOT));
        }
        return names;
    }

    private static String display(KeyMapping mapping) {
        return Texts.shortKey(mapping.getTranslatedKeyMessage()).getString();
    }
}
