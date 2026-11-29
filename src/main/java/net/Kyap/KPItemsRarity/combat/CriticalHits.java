package net.Kyap.KPItemsRarity.combat;

import net.Kyap.KPItemsRarity.Config;
import net.Kyap.KPItemsRarity.KPItemsRarity;
import net.Kyap.KPItemsRarity.registry.ModAttributes;
import net.Kyap.KPItemsRarity.util.AttributeValues;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Les coups critiques, côté serveur : tout ce qui décide qu'un coup est critique, et ce qu'on en retient.
 *
 * Au corps à corps, le critique vanilla (coup en sautant) est remplacé par la chance de critique du joueur, et son
 * multiplicateur par ses dégâts critiques (attributs crit_chance et crit_damage).
 *
 * Retient quel attaquant vient de porter un critique (pendant le tick du coup) : les passifs qui dépendent d'un
 * critique le demandent ici (armor_ignore, crit_effect, crit_explosion, hit_effect). Et quel attaquant aura un
 * critique au coup suivant (Mèche, Pas du Vide, kill_effect), au corps à corps comme au tir.
 */
@EventBusSubscriber(modid = KPItemsRarity.MOD_ID)
public final class CriticalHits {
    private CriticalHits() {}

    /** Tick du dernier critique de chaque attaquant. */
    private static final Map<LivingEntity, Long> LAST_CRITICAL_TICK = new WeakHashMap<>();
    /** Attaquants dont le prochain coup (de mêlée ou tiré) sera un critique. */
    private static final Set<LivingEntity> FORCED_NEXT = Collections.newSetFromMap(new WeakHashMap<>());

    // ---------------------------------------------------------------- Corps à corps

    /**
     * Décide le critique d'un coup de mêlée. En premier (HIGHEST) : les autres mods qui écoutent l'événement (chiffres
     * de dégâts du mannequin Dummmmmmy, mods de combat) voient notre décision et non le saut vanilla, et peuvent
     * encore la retoucher après nous.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void decideMelee(CriticalHitEvent event) {
        Player player = event.getEntity();
        boolean vanilla = event.isVanillaCritical() && !Config.DISABLE_VANILLA_CRITS.get();
        boolean critical = consumeForced(player) || vanilla
                || player.getRandom().nextDouble() < AttributeValues.of(player, ModAttributes.CRIT_CHANCE);
        event.setCriticalHit(critical);
        if (critical) event.setDamageMultiplier((float) AttributeValues.of(player, ModAttributes.CRIT_DAMAGE));
    }

    /** Retient le critique de mêlée tel que décidé à la fin, autres mods compris (LOWEST : après tout le monde). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void recordMelee(CriticalHitEvent event) {
        if (event.isCriticalHit() && !event.getEntity().level().isClientSide()) record(event.getEntity());
    }

    // ---------------------------------------------------------------- Ce que les passifs lisent

    /** Note que l'attaquant porte un critique, pour le coup en cours. */
    public static void record(LivingEntity attacker) {
        LAST_CRITICAL_TICK.put(attacker, attacker.level().getGameTime());
    }

    /** Le coup en cours de l'attaquant est-il un critique ? */
    public static boolean isCriticalNow(LivingEntity attacker) {
        Long tick = LAST_CRITICAL_TICK.get(attacker);
        return tick != null && tick == attacker.level().getGameTime();
    }

    /** Le prochain coup de cet attaquant, de mêlée ou tiré, sera un critique. */
    public static void forceNext(LivingEntity attacker) {
        FORCED_NEXT.add(attacker);
    }

    /** Vrai, une seule fois, si le coup en cours doit être un critique forcé. */
    public static boolean consumeForced(LivingEntity attacker) {
        return FORCED_NEXT.remove(attacker);
    }
}
