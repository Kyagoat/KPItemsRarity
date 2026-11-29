package net.Kyap.KPItemsRarity.passive.effect.attack;

import net.Kyap.KPItemsRarity.data.PassiveDefinition;
import net.Kyap.KPItemsRarity.passive.PassiveEffect;

/** distance_bonus : un tir à plus de min_distance blocs gagne per_block par bloc (au plus max). */
public final class DistanceBonus implements PassiveEffect {
    @Override
    public String id() {
        return "distance_bonus";
    }

    @Override
    public void onAttack(Attack hit, PassiveDefinition passive) {
        if (!hit.projectile()) return;
        double over = hit.attacker().distanceTo(hit.target()) - passive.num("min_distance", 10);
        if (over <= 0) return;
        hit.multiply(1 + Math.min(passive.num("max", 0.3), over * passive.num("per_block", 0.02)));
    }
}
