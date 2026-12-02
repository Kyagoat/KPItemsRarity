package net.Kyap.KPItemsRarity.passive.effect.attack;

import net.Kyap.KPItemsRarity.data.PassiveDefinition;
import net.Kyap.KPItemsRarity.passive.PassiveEffect;
import net.Kyap.KPItemsRarity.passive.PassiveStats;

/** bonus_damage : dégâts × (1 + ratio × stat en %). Réglages : hit_types (voir HitType), stat, ratio. */
public final class BonusDamage implements PassiveEffect {
    @Override
    public String id() {
        return "bonus_damage";
    }

    @Override
    public void onAttack(Attack hit, PassiveDefinition passive) {
        double bonus = passive.num("ratio", 0) * PassiveStats.fraction(hit.attacker(), passive.str("stat", "strength"));
        if (bonus != 0) hit.multiply(1 + bonus);
    }
}
