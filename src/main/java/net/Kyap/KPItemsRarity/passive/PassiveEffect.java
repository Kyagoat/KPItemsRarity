package net.Kyap.KPItemsRarity.passive;

import net.Kyap.KPItemsRarity.data.PassiveDefinition;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.function.BiConsumer;

/**
 * Un type d'effet de passif (le champ "effect" d'un fichier kp_passives). Un effet ne réagit qu'aux moments
 * qui le concernent ; les autres méthodes ne font rien. Ses réglages viennent du passif (passive.num, passive.str, passive.flag).
 *
 * Une méthode qui renvoie true arrête le moment en cours pour les passifs suivants (esquive réussie, mort
 * évitée, rebond fait...). L'ordre dans lequel les effets passent est celui de {@link PassiveEffects}.
 */
public interface PassiveEffect {
    /** Identifiant dans les données ("effect": "life_steal"). */
    String id();

    /** Le porteur lance un coup de mêlée sur une créature, avant le calcul du critique. */
    default void onSwing(Swing swing, PassiveDefinition passive) {}

    /** Le porteur frappe : dégâts de la cible avant armure. */
    default void onAttack(Attack hit, PassiveDefinition passive) {}

    /** Le porteur est frappé : dégâts avant armure. true = arrêter (coup esquivé...). */
    default boolean onDefend(Defense hit, PassiveDefinition passive) {
        return false;
    }

    /** Le porteur va perdre des PV : armure, enchantements et absorption comptés (Inébranlable). */
    default void onHurt(Hurt hit, PassiveDefinition passive) {}

    /** Le coup tuerait le porteur. true = la mort est évitée. */
    default boolean onLethal(Lethal hit, PassiveDefinition passive) {
        return false;
    }

    /** Dégâts infligés par le porteur, armure comprise. true = arrêter. */
    default boolean onDealt(Dealt hit, PassiveDefinition passive) {
        return false;
    }

    /** Dégâts subis par le porteur, armure comprise. */
    default void onTaken(Taken hit, PassiveDefinition passive) {}

    /** Le porteur est soigné. */
    default void onHeal(Heal heal, PassiveDefinition passive) {}

    /** Le porteur tombe. true = la chute est prise en charge (rebond). */
    default boolean onFall(Fall fall, PassiveDefinition passive) {
        return false;
    }

    /** Un autre joueur, près du porteur, frappe (auras de groupe : la Bannière). */
    default void onAllyAttack(Attack hit, PassiveDefinition passive) {}

    /** Un effet de potion que le porteur donne (potion bue, jetée, flèche) arrive sur une créature, lui compris. */
    default void onEffectGiven(EffectGiven given, PassiveDefinition passive) {}

    /** Une flèche (ou un carreau) du porteur vient d'être tirée. */
    default void onShoot(Shot shot, PassiveDefinition passive) {}

    /** Le porteur tue une créature. */
    default void onKill(Kill kill, PassiveDefinition passive) {}

    /** Le porteur saute (côté serveur). */
    default void onJump(Jump jump, PassiveDefinition passive) {}

    /**
     * Les bonus de panoplie sont recalculés (changement d'équipement, connexion...) : le passif peut ajouter des
     * points de stat permanents tant qu'il est porté (Bras du Vide : de la portée selon l'Agilité).
     */
    default void onRefresh(Refresh refresh, PassiveDefinition passive) {}

    /**
     * Pour l'infobulle : le passif est porté, mais sa condition n'est pas remplie en ce moment (vie trop haute,
     * hors de l'eau, sous la pluie...). Il agira dès qu'elle le sera.
     */
    default boolean isWaiting(Player wearer, PassiveDefinition passive) {
        return false;
    }

    // ---------------------------------------------------------------- Ce que reçoit chaque moment

    record Attack(Player attacker, LivingEntity target, LivingIncomingDamageEvent event, boolean melee, boolean projectile) {
        public boolean from(HitSource hitSourceWanted) {
            return hitSourceWanted.matches(event.getSource(), melee, projectile);
        }

        public void multiply(double factor) {
            event.setAmount((float) (event.getAmount() * factor));
        }

        public void add(double amount) {
            event.setAmount((float) (event.getAmount() + amount));
        }
    }

    record Defense(Player victim, DamageSource source, LivingIncomingDamageEvent event, boolean melee, boolean projectile) {
        public boolean from(HitSource hitSourceWanted) {
            return hitSourceWanted.matches(source, melee, projectile);
        }

        public void multiply(double factor) {
            event.setAmount((float) (event.getAmount() * factor));
        }
    }

    record Swing(Player attacker, Entity target) {}

    record Hurt(Player victim, LivingDamageEvent.Pre event) {}

    record Lethal(Player victim, LivingDamageEvent.Pre event) {}

    record Dealt(Player attacker, LivingEntity victim, DamageSource source, float damage) {
        public boolean from(HitSource hitSourceWanted) {
            return hitSourceWanted.matches(source, source.getDirectEntity() == attacker, source.getDirectEntity() instanceof Projectile);
        }
    }

    record Taken(Player victim, DamageSource source, float damage) {}

    record Heal(Player player, LivingHealEvent event) {}

    record Fall(Player player, LivingFallEvent event) {}

    record EffectGiven(Player giver, LivingEntity target, MobEffectInstance effect) {}

    record Shot(Player shooter, AbstractArrow arrow) {}

    record Jump(Player player) {}

    record Kill(Player killer, LivingEntity victim, DamageSource source) {}

    /** addStat(stat, points) : des points de stat en plus, comme ceux d'un bonus de panoplie. */
    record Refresh(Player player, BiConsumer<String, Double> addStat) {}
}
