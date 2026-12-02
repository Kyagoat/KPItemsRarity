package net.Kyap.KPItemsRarity.passive.effect.attack;

import net.Kyap.KPItemsRarity.data.PassiveDefinition;
import net.Kyap.KPItemsRarity.passive.PassiveEffect;
import net.minecraft.world.entity.player.Player;

/** strength_in_water : + bonus de dégâts quand le porteur est dans l'eau. */
public final class StrengthInWater implements PassiveEffect {
    @Override
    public String id() {
        return "strength_in_water";
    }

    @Override
    public void onAttack(Attack hit, PassiveDefinition passive) {
        if (!isWaiting(hit.attacker(), passive)) hit.multiply(1 + passive.num("bonus", 0.15));
    }

    @Override
    public boolean isWaiting(Player wearer, PassiveDefinition passive) {
        return !wearer.isInWater();
    }
}
