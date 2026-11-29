package net.Kyap.KPItemsRarity.passive.effect.attack;

import net.Kyap.KPItemsRarity.data.PassiveDefinition;
import net.Kyap.KPItemsRarity.passive.CritTracker;
import net.Kyap.KPItemsRarity.passive.PassiveCooldowns;
import net.Kyap.KPItemsRarity.passive.HitSource;
import net.Kyap.KPItemsRarity.passive.PassiveEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * crit_explosion : un critique sous max_health PV fait exploser la cible (radius ; ne casse pas de blocs).
 * Réglage source : quels critiques comptent (voir HitSource ; mêlée par défaut).
 */
public final class CritExplosion implements PassiveEffect {
    @Override
    public String id() {
        return "crit_explosion";
    }

    @Override
    public void onAttack(Attack hit, PassiveDefinition passive) {
        Player attacker = hit.attacker();
        if (!hit.from(passive.source(HitSource.MELEE)) || !CritTracker.critNow(attacker) || isWaiting(attacker, passive) || !PassiveCooldowns.ready(attacker, passive)) return;
        LivingEntity target = hit.target();
        attacker.level().explode(attacker, target.getX(), target.getY(0.5), target.getZ(),
                (float) passive.num("radius", 2.5), Level.ExplosionInteraction.NONE);
    }

    /** N'agit que sous max_health PV. */
    @Override
    public boolean isWaiting(Player wearer, PassiveDefinition passive) {
        return wearer.getHealth() > passive.num("max_health", 2.0);
    }
}
