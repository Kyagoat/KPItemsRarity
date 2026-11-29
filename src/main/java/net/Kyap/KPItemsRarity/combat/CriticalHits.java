package net.Kyap.KPItemsRarity.combat;

import net.minecraft.world.entity.LivingEntity;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Les coups critiques, côté serveur.
 *
 * Retient quel attaquant vient de porter un critique (pendant le tick du coup) : les passifs qui dépendent d'un
 * critique le demandent ici (armor_ignore, crit_effect, crit_explosion, hit_effect). Et quel attaquant aura un
 * critique au coup suivant (Mèche, Pas du Vide, kill_effect), au corps à corps comme au tir.
 */
public final class CriticalHits {
    private CriticalHits() {}

    /** Tick du dernier critique de chaque attaquant. */
    private static final Map<LivingEntity, Long> LAST_CRITICAL_TICK = new WeakHashMap<>();
    /** Attaquants dont le prochain coup (de mêlée ou tiré) sera un critique. */
    private static final Set<LivingEntity> FORCED_NEXT = Collections.newSetFromMap(new WeakHashMap<>());

    /** Note que l'attaquant porte un critique, pour le coup en cours. */
    public static void record(LivingEntity attacker) {
        LAST_CRITICAL_TICK.put(attacker, attacker.level().getGameTime());
    }

    /** Le coup en cours de l'attaquant est-il un critique ? */
    public static boolean isCriticalNow(LivingEntity attacker) {
        Long tick = LAST_CRITICAL_TICK.get(attacker);
        return tick != null && tick == attacker.level().getGameTime();
    }

    /** Le prochain coup de cet attaquant, de mêlée ou tiré, sera un critique. */
    public static void forceNext(LivingEntity attacker) {
        FORCED_NEXT.add(attacker);
    }

    /** Vrai, une seule fois, si le coup en cours doit être un critique forcé. */
    public static boolean consumeForced(LivingEntity attacker) {
        return FORCED_NEXT.remove(attacker);
    }
}
