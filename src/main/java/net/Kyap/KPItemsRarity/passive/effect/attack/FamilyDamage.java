package net.Kyap.KPItemsRarity.passive.effect.attack;

import net.Kyap.KPItemsRarity.data.PassiveDefinition;
import net.Kyap.KPItemsRarity.passive.HitSource;
import net.Kyap.KPItemsRarity.passive.PassiveEffect;
import net.Kyap.KPItemsRarity.passive.effect.common.Families;

/** family_damage : + ratio de dégâts contre une famille de créatures. Réglages : tag ("minecraft:illager"), ratio, source (any). */
public final class FamilyDamage implements PassiveEffect {
    @Override
    public String id() {
        return "family_damage";
    }

    @Override
    public void onAttack(Attack hit, PassiveDefinition passive) {
        if (hit.from(passive.source(HitSource.ANY)) && Families.is(hit.target(), passive.str("tag", ""))) hit.multiply(1 + passive.num("ratio", 0));
    }
}
