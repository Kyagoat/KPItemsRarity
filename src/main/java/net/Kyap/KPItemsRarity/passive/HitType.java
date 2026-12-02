package net.Kyap.KPItemsRarity.passive;

import net.Kyap.KPItemsRarity.KPItemsRarity;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Le type d'un coup, d'après le type de dégâts que le jeu lui donne (DamageTypes) : un passif ne réagit qu'aux coups
 * des types de son réglage "hit_types" (kp_passives), tous s'il n'en a pas.
 *
 * Le filtre se fait une fois pour tous les effets (ActivePassives.reactingTo, appelé par Passives) : un effet n'a
 * jamais à vérifier le type du coup qu'il reçoit. Il ne le regarde (hit.is) que pour une partie de ce qu'il fait,
 * comme Roulé en boule qui renvoie les projectiles mais réduit tous les coups.
 *
 * Écrit en texte dans les données ("melee", "projectile"...), converti au chargement du passif
 * (PassiveDefinition.setId) : une faute de frappe y est signalée dans le journal au lieu de passer en silence.
 */
public enum HitType {
    /** Un coup porté au contact : celui d'un joueur ou d'un monstre. Pas une explosion, ni des épines. */
    MELEE("melee"),
    /** Un tir : flèche, trident lancé, boule de feu, projectile lancé ("arrow" s'écrit aussi). */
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

    HitType(String... names) {
        this.names = names;
    }

    /** Le coup décrit par {@code source} est-il de ce type ? */
    public boolean matches(DamageSource source) {
        return switch (this) {
            case MELEE -> source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO);
            case PROJECTILE -> source.is(DamageTypeTags.IS_PROJECTILE);
            case FIRE -> source.is(DamageTypeTags.IS_FIRE);
            case EXPLOSION -> source.is(DamageTypeTags.IS_EXPLOSION);
            case HOT_FLOOR -> source.is(DamageTypes.HOT_FLOOR);
            case FALL -> source.is(DamageTypeTags.IS_FALL);
            case ANY -> true;
        };
    }

    /** Le texte des données en type ; null (avec un avertissement) s'il ne correspond à rien. */
    @Nullable
    public static HitType parse(String text, String passiveId) {
        String wanted = text.trim().toLowerCase(Locale.ROOT);
        for (HitType type : values()) {
            for (String name : type.names) if (name.equals(wanted)) return type;
        }
        KPItemsRarity.LOGGER.warn("Passif {} : type de coup inconnu \"{}\" dans hit_types (attendu : melee, projectile, fire,"
                + " explosion, hot_floor, fall, any) ; ignoré", passiveId, text);
        return null;
    }
}
