package net.Kyap.KPItemsRarity.passive.effect.defense;

import net.Kyap.KPItemsRarity.data.PassiveDefinition;
import net.Kyap.KPItemsRarity.passive.HitType;
import net.Kyap.KPItemsRarity.passive.PassiveEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * crouch_guard (Roulé en boule) : accroupi, le porteur prend ratio de dégâts en moins, mais ses coups et ses tirs ne
 * font rien. reflect_projectiles : accroupi, les projectiles rebondissent et blessent leur tireur à sa place.
 */
public final class CrouchGuard implements PassiveEffect {
    @Override
    public String id() {
        return "crouch_guard";
    }

    @Override
    public boolean onDefend(Defense hit, PassiveDefinition passive) {
        Player victim = hit.victim();
        if (!victim.isCrouching()) return false;
        if (passive.flag("reflect_projectiles") && hit.is(HitType.PROJECTILE) && hit.source().getEntity() instanceof LivingEntity shooter && shooter != victim) {
            float damage = hit.event().getAmount();
            hit.event().setCanceled(true);
            shooter.hurt(victim.damageSources().thorns(victim), damage);
            return true;
        }
        hit.multiply(1 - passive.num("ratio", 0.3));
        return false;
    }

    @Override
    public void onAttack(Attack hit, PassiveDefinition passive) {
        if (hit.attacker().isCrouching()) hit.event().setCanceled(true);
    }

    @Override
    public boolean isWaiting(Player wearer, PassiveDefinition passive) {
        return !wearer.isCrouching();
    }
}
