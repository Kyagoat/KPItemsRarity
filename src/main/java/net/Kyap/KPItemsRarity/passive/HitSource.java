package net.Kyap.KPItemsRarity.passive;

import net.Kyap.KPItemsRarity.KPItemsRarity;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * D'où vient un coup, pour un passif qui ne réagit qu'à certains : réglage "source" d'un passif (kp_passives).
 *
 * Écrit en texte dans les données ("melee", "arrow"...), converti une fois au chargement du passif
 * (PassiveDefinition.setId) : une faute de frappe y est signalée dans le journal, au lieu de valoir "tout" en silence.
 */
public enum HitSource {
    /** Un coup direct, au corps à corps. */
    MELEE("melee"),
    /** Un tir : flèche, trident lancé... ("arrow" s'écrit aussi). */
    PROJECTILE("projectile", "arrow"),
    /** Le feu, la lave. */
    FIRE("fire"),
    EXPLOSION("explosion"),
    /** Bloc de magma. */
    HOT_FLOOR("hot_floor"),
    FALL("fall"),
    /** Tous les coups. */
    ANY("any");

    private final String[] names;

    HitSource(String... names) {
        this.names = names;
    }

    /**
     * @param melee      ce qui a touché est l'attaquant lui-même
     * @param projectile ce qui a touché est un projectile
     */
    public boolean matches(DamageSource source, boolean melee, boolean projectile) {
        return switch (this) {
            case MELEE -> melee;
            case PROJECTILE -> projectile;
            case FIRE -> source.is(DamageTypeTags.IS_FIRE);
            case EXPLOSION -> source.is(DamageTypeTags.IS_EXPLOSION);
            case HOT_FLOOR -> source.is(DamageTypes.HOT_FLOOR);
            case FALL -> source.is(DamageTypeTags.IS_FALL);
            case ANY -> true;
        };
    }

    /** Le texte des données en source ; null (avec un avertissement) s'il ne correspond à rien. */
    @Nullable
    public static HitSource parse(String text, String passiveId) {
        String wanted = text.trim().toLowerCase(Locale.ROOT);
        for (HitSource source : values()) {
            for (String name : source.names) if (name.equals(wanted)) return source;
        }
        KPItemsRarity.LOGGER.warn("Passif {} : source inconnue \"{}\" (attendu : melee, projectile, fire, explosion, hot_floor, fall, any) ;"
                + " la source par défaut de l'effet est utilisée", passiveId, text);
        return null;
    }
}
