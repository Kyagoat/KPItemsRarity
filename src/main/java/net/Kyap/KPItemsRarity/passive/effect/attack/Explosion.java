package net.Kyap.KPItemsRarity.passive.effect.attack;

import net.Kyap.KPItemsRarity.data.PassiveDefinition;
import net.Kyap.KPItemsRarity.passive.PassiveCooldowns;
import net.Kyap.KPItemsRarity.passive.PassiveEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** explosion: the hit explodes around the target without breaking blocks. Settings: radius, max_health. */
public final class Explosion implements PassiveEffect {
    @Override
    public String id() {
        return "explosion";
    }

    @Override
    public void onAttack(Attack hit, PassiveDefinition passive) {
        Player attacker = hit.attacker();
        if (isWaiting(attacker, passive) || !PassiveCooldowns.ready(attacker, passive)) return;
        LivingEntity target = hit.target();
        attacker.level().explode(attacker, target.getX(), target.getY(0.5), target.getZ(),
                (float) passive.num("radius", 2.5), Level.ExplosionInteraction.NONE);
    }

    /** Only active at or below max_health. */
    @Override
    public boolean isWaiting(Player wearer, PassiveDefinition passive) {
        return wearer.getHealth() > passive.num("max_health", 2.0);
    }
}
