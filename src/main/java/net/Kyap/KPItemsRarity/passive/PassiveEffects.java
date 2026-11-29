package net.Kyap.KPItemsRarity.passive;

import net.Kyap.KPItemsRarity.passive.effect.attack.AllyStrength;
import net.Kyap.KPItemsRarity.passive.effect.attack.ArmorIgnore;
import net.Kyap.KPItemsRarity.passive.effect.attack.BonusDamage;
import net.Kyap.KPItemsRarity.passive.effect.attack.ChargedStrike;
import net.Kyap.KPItemsRarity.passive.effect.attack.ContextDamage;
import net.Kyap.KPItemsRarity.passive.effect.attack.CritEffect;
import net.Kyap.KPItemsRarity.passive.effect.attack.CritExplosion;
import net.Kyap.KPItemsRarity.passive.effect.attack.DistanceBonus;
import net.Kyap.KPItemsRarity.passive.effect.attack.FallingStrike;
import net.Kyap.KPItemsRarity.passive.effect.attack.FamilyDamage;
import net.Kyap.KPItemsRarity.passive.effect.attack.FlatDamage;
import net.Kyap.KPItemsRarity.passive.effect.attack.Ignite;
import net.Kyap.KPItemsRarity.passive.effect.attack.MissingHealthBonus;
import net.Kyap.KPItemsRarity.passive.effect.attack.SprintCharge;
import net.Kyap.KPItemsRarity.passive.effect.attack.StrengthInWater;
import net.Kyap.KPItemsRarity.passive.effect.attack.TargetStateBonus;
import net.Kyap.KPItemsRarity.passive.effect.dealt.HitEffect;
import net.Kyap.KPItemsRarity.passive.effect.dealt.LifeSteal;
import net.Kyap.KPItemsRarity.passive.effect.dealt.Ricochet;
import net.Kyap.KPItemsRarity.passive.effect.dealt.SplashDamage;
import net.Kyap.KPItemsRarity.passive.effect.defense.CallAllies;
import net.Kyap.KPItemsRarity.passive.effect.defense.CrouchGuard;
import net.Kyap.KPItemsRarity.passive.effect.defense.DamageReduction;
import net.Kyap.KPItemsRarity.passive.effect.defense.Dodge;
import net.Kyap.KPItemsRarity.passive.effect.defense.FallBounce;
import net.Kyap.KPItemsRarity.passive.effect.defense.FamilyResistance;
import net.Kyap.KPItemsRarity.passive.effect.defense.Repel;
import net.Kyap.KPItemsRarity.passive.effect.healing.HealingInWater;
import net.Kyap.KPItemsRarity.passive.effect.healing.ShareHealing;
import net.Kyap.KPItemsRarity.passive.effect.other.ContextProspection;
import net.Kyap.KPItemsRarity.passive.effect.other.JumpLaunch;
import net.Kyap.KPItemsRarity.passive.effect.other.KillEffect;
import net.Kyap.KPItemsRarity.passive.effect.other.PotionDuration;
import net.Kyap.KPItemsRarity.passive.effect.other.StatConversion;
import net.Kyap.KPItemsRarity.passive.effect.other.Taunt;
import net.Kyap.KPItemsRarity.passive.effect.other.Volley;
import net.Kyap.KPItemsRarity.passive.effect.taken.BigHitReduction;
import net.Kyap.KPItemsRarity.passive.effect.taken.CheatDeath;
import net.Kyap.KPItemsRarity.passive.effect.taken.LowHealthEffect;
import net.Kyap.KPItemsRarity.passive.effect.taken.Reflect;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tous les effets de passifs, dans l'ordre où ils passent quand plusieurs réagissent au même moment :
 * renvoi des projectiles avant esquive avant réduction avant repousse, effet de coup avant vol de vie avant ricochet
 * et souffle, soins dans l'eau avant partage, rebond de chute avant celui de la repousse. Au moment d'un coup donné,
 * c'est l'ordre des passifs portés.
 * Chaque classe d'effet décrit ses réglages ("params" du fichier kp_passives).
 *
 * Les effets sont rangés par moment où ils agissent (la méthode de PassiveEffect qu'ils redéfinissent) :
 *   effect/attack   coup lancé ou donné (onSwing, onAttack, onAllyAttack)
 *   effect/defense  coup reçu, chute (onDefend, onFall)
 *   effect/dealt    après les dégâts infligés (onDealt)
 *   effect/taken    vie perdue, coup mortel, dégâts subis (onHurt, onLethal, onTaken)
 *   effect/healing  soins (onHeal)
 *   effect/other    kill, tir, saut, potion donnée, stats du porteur, ou lus ailleurs (Prospection, Provocation)
 *   effect/common   outils partagés, pas des effets (Effects, Families, Contexts)
 * Un effet à deux moments va dans celui de son rôle principal (CrouchGuard : défense, même s'il agit aussi au coup donné).
 * Les dossiers ne changent pas l'ordre d'exécution : c'est la liste ci-dessous qui le donne.
 */
public final class PassiveEffects {
    private PassiveEffects() {}

    private static final Map<String, PassiveEffect> EFFECTS = new LinkedHashMap<>();

    static {
        for (PassiveEffect effect : List.of(
                // coup lancé, coup donné
                new ChargedStrike(), new BonusDamage(), new FlatDamage(), new FamilyDamage(), new ContextDamage(), new TargetStateBonus(),
                new DistanceBonus(), new StrengthInWater(), new FallingStrike(), new SprintCharge(), new MissingHealthBonus(),
                new ArmorIgnore(), new CritEffect(), new CritExplosion(), new CrouchGuard(), new AllyStrength(), new Ignite(),
                // coup reçu (renvoi des projectiles avant l'esquive), chute
                new CallAllies(), new Dodge(), new DamageReduction(), new FamilyResistance(), new FallBounce(), new Repel(),
                // PV perdus, coup mortel
                new BigHitReduction(), new CheatDeath(), new LowHealthEffect(),
                // dégâts infligés / subis
                new HitEffect(), new LifeSteal(), new Ricochet(), new SplashDamage(), new Reflect(),
                // soins
                new HealingInWater(), new ShareHealing(),
                // kills, hors combat
                new KillEffect(), new PotionDuration(), new Volley(), new JumpLaunch(),
                // lus ailleurs (Prospection, Provocation), points de stat tant que le passif est porté
                new ContextProspection(), new Taunt(), new StatConversion()))
            EFFECTS.put(effect.id(), effect);
    }

    /** L'effet d'un identifiant de données, ou null s'il n'existe pas. */
    public static PassiveEffect get(String id) {
        return EFFECTS.get(id);
    }

    /** Les effets dans leur ordre de passage. */
    static Iterable<PassiveEffect> inOrder() {
        return EFFECTS.values();
    }
}
