package net.Kyap.KPItemsRarity.passive.effect.dealt;

import net.Kyap.KPItemsRarity.combat.CriticalHits;
import net.Kyap.KPItemsRarity.data.PassiveDefinition;
import net.Kyap.KPItemsRarity.passive.PassiveEffect;
import net.Kyap.KPItemsRarity.passive.effect.common.Effects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

/**
 * hit_effect : un coup ou un tir qui blesse donne un effet à la cible (Toxine : poison ; Faim du Wither : wither).
 * Réglages : hit_types (voir HitType), effect, seconds, amplifier (voir Effects), chance (1), crit_only.
 * Seuls les coups et les tirs comptent (pas les épines, le feu ni les autres passifs).
 */
public final class HitEffect implements PassiveEffect {
    @Override
    public String id() {
        return "hit_effect";
    }

    @Override
    public boolean onDealt(Dealt hit, PassiveDefinition passive) {
        Player attacker = hit.attacker();
        if (attacker == hit.victim() || !hit.victim().isAlive()) return false;
        if (passive.flag("crit_only") && !CriticalHits.isCriticalNow(attacker)) return false;
        if (attacker.getRandom().nextDouble() >= passive.num("chance", 1)) return false;
        MobEffectInstance effect = Effects.of(passive);
        if (effect != null) hit.victim().addEffect(effect, attacker);
        return false;
    }
}
