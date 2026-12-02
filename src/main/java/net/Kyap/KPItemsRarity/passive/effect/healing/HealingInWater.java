package net.Kyap.KPItemsRarity.passive.effect.healing;

import net.Kyap.KPItemsRarity.data.PassiveDefinition;
import net.Kyap.KPItemsRarity.passive.PassiveEffect;
import net.minecraft.world.entity.player.Player;

/** healing_in_water : soins reçus × multiplier dans l'eau. */
public final class HealingInWater implements PassiveEffect {
    @Override
    public String id() {
        return "healing_in_water";
    }

    @Override
    public void onHeal(Heal heal, PassiveDefinition passive) {
        if (!isWaiting(heal.player(), passive)) heal.event().setAmount((float) (heal.event().getAmount() * passive.num("multiplier", 2)));
    }

    @Override
    public boolean isWaiting(Player wearer, PassiveDefinition passive) {
        return !wearer.isInWater();
    }
}
