package net.Kyap.KPItemsRarity.passive;

import net.Kyap.KPItemsRarity.data.ItemDefinition;
import net.Kyap.KPItemsRarity.data.PassiveDefinition;
import net.Kyap.KPItemsRarity.data.RarityData;
import net.Kyap.KPItemsRarity.data.SetDefinition;
import net.Kyap.KPItemsRarity.stats.Conditions;
import net.Kyap.KPItemsRarity.stats.EquippedStats;
import net.Kyap.KPItemsRarity.stats.GearSlots;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

/**
 * Les passifs actifs d'une créature à un instant : objets portés (armure, mains, accessoires Curios) et
 * panoplies au bon palier. Calculé une fois par événement, puis parcouru par effet.
 */
public final class ActivePassives {
    private static final ActivePassives NONE = new ActivePassives(List.of());

    private final List<PassiveDefinition> passives;

    private ActivePassives(List<PassiveDefinition> passives) {
        this.passives = passives;
    }

    /** Les passifs d'un joueur (les autres créatures n'en ont pas). */
    public static ActivePassives of(LivingEntity entity) {
        return entity instanceof Player ? new ActivePassives(list(entity)) : NONE;
    }

    /** Les passifs actifs, dans l'ordre des objets puis des panoplies (sans doublon), chacun suivi de ses autres effets. */
    public static List<PassiveDefinition> list(LivingEntity entity) {
        Set<String> ids = new LinkedHashSet<>();
        List<ItemStack> worn = new ArrayList<>(GearSlots.wornGear(entity));
        worn.addAll(GearSlots.wornAccessories(entity));
        for (ItemStack stack : worn) {
            ItemDefinition definition = RarityData.itemDef(stack);
            if (definition != null && Conditions.met(entity, definition)) ids.addAll(definition.passives);
        }
        EquippedStats.countSetPieces(entity).forEach((setId, count) -> {
            SetDefinition set = RarityData.set(setId);
            if (set != null) ids.addAll(set.activePassives(count));
        });
        List<PassiveDefinition> out = new ArrayList<>();
        for (String id : ids) {
            PassiveDefinition passive = RarityData.passive(id);
            if (passive == null) continue;
            out.add(passive);
            out.addAll(passive.and);
        }
        return out;
    }

    public boolean isEmpty() {
        return passives.isEmpty();
    }

    /**
     * Seulement les passifs qui réagissent à ce coup (leur réglage "hit_types", voir HitType). Passives filtre ainsi
     * chaque moment qui a un coup (donné, reçu, infligé, subi, mortel, kill) : les effets n'ont pas à le vérifier.
     */
    ActivePassives reactingTo(DamageSource source) {
        if (passives.isEmpty()) return this;
        List<PassiveDefinition> kept = new ArrayList<>();
        for (PassiveDefinition passive : passives) if (passive.reactsTo(source)) kept.add(passive);
        return new ActivePassives(kept);
    }

    /** Chaque passif dans l'ordre où il est porté. */
    void forEachInOrder(BiConsumer<PassiveEffect, PassiveDefinition> action) {
        for (PassiveDefinition passive : passives) {
            PassiveEffect effect = PassiveEffects.get(passive.effect);
            if (effect != null) action.accept(effect, passive);
        }
    }

    /** Effet par effet (ordre de PassiveEffects), puis dans l'ordre où les passifs sont portés. */
    void forEachByEffect(BiConsumer<PassiveEffect, PassiveDefinition> action) {
        anyByEffect((effect, passive) -> {
            action.accept(effect, passive);
            return false;
        });
    }

    /** Comme forEachByEffect, mais s'arrête au premier passif qui renvoie true. */
    boolean anyByEffect(BiPredicate<PassiveEffect, PassiveDefinition> action) {
        if (passives.isEmpty()) return false;
        for (PassiveEffect effect : PassiveEffects.inOrder()) {
            for (PassiveDefinition passive : passives) {
                if (effect.id().equals(passive.effect) && action.test(effect, passive)) return true;
            }
        }
        return false;
    }
}
