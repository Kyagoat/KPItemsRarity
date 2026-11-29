package net.Kyap.KPItemsRarity.passive.effect.defense;

import net.Kyap.KPItemsRarity.data.PassiveDefinition;
import net.Kyap.KPItemsRarity.passive.HitSource;
import net.Kyap.KPItemsRarity.passive.PassiveEffect;
import net.minecraft.world.entity.player.Player;

/**
 * damage_reduction : dégâts reçus × (1 − ratio). Réglages : source (voir HitSource ; any par défaut),
 * ratio (1 = aucun dégât : le coup est annulé, une flèche rebondit), chance (1 : à chaque coup), crouch_only
 * (seulement accroupi).
 */
public final class DamageReduction implements PassiveEffect {
    @Override
    public String id() {
        return "damage_reduction";
    }

    @Override
    public boolean onDefend(Defense hit, PassiveDefinition passive) {
        if (!hit.from(passive.source(HitSource.ANY)) || isWaiting(hit.victim(), passive)) return false;
        if (hit.victim().getRandom().nextDouble() >= passive.num("chance", 1)) return false;
        double ratio = passive.num("ratio", 0);
        if (ratio >= 1) {
            hit.event().setCanceled(true);
            return true;
        }
        hit.multiply(Math.max(0.0, 1 - ratio));
        return false;
    }

    @Override
    public boolean isWaiting(Player wearer, PassiveDefinition passive) {
        return passive.flag("crouch_only") && !wearer.isCrouching();
    }
}
