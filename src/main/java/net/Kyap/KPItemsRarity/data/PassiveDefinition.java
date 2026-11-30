package net.Kyap.KPItemsRarity.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.Kyap.KPItemsRarity.KPItemsRarity;
import net.Kyap.KPItemsRarity.combat.CriticalHits;
import net.Kyap.KPItemsRarity.passive.HitType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Un passif, à la manière des objets légendaires de Dofus : data/<ns>/kp_passives/<nom>.json
 * {
 *   "effect": "life_steal",                   // type d'effet (voir passive/PassiveEffects)
 *   "params": { "ratio": 0.2, "below_health": 0.3, "low_ratio": 1.5 },  // "hit_types" : voir passive/HitType ; "crit_only" : true
 *   "cooldown": 0,                            // secondes ; 0 = pas de recharge
 *   "and": [ { "effect": "...", "params": {} } ] // facultatif : d'autres effets du même passif (même nom, même recharge)
 * }
 * Porté par un objet (kp_items : "passives": ["<ns>:<nom>"]) ou par une panoplie
 * (kp_sets : "passives": { "5": ["<ns>:<nom>"] }).
 * Nom : passive.<ns>.<nom> ; description : passive.<ns>.<nom>.desc
 */
public class PassiveDefinition {
    public transient String id;

    public String effect = "";
    public JsonObject params = new JsonObject();
    public double cooldown = 0;
    /** Les autres effets du passif (Venin : un poison ET de l'armure ignorée). Ils prennent son nom et sa recharge. */
    public List<PassiveDefinition> and = List.of();

    /** Réglage "hit_types" converti au chargement ; vide s'il est absent (tous les coups comptent alors). */
    private transient Set<HitType> hitTypes = EnumSet.noneOf(HitType.class);
    /** "crit_only" setting: the effect only reacts to critical hits. */
    private transient boolean critOnly;

    /** Donne son identifiant au passif et à ses autres effets, et lit leurs types de coups. */
    public void setId(String id) {
        this.id = id;
        this.hitTypes = readHitTypes();
        this.critOnly = flag("crit_only");
        for (PassiveDefinition part : and) {
            part.id = id;
            part.cooldown = cooldown;
            part.hitTypes = part.readHitTypes();
            part.critOnly = part.flag("crit_only");
        }
    }

    /** "hit_types": "melee" ou ["melee", "projectile"] ; les noms inconnus sont signalés et ignorés. */
    private Set<HitType> readHitTypes() {
        Set<HitType> types = EnumSet.noneOf(HitType.class);
        if (params != null && params.has("source")) {
            KPItemsRarity.LOGGER.warn("Passif {} : le réglage \"source\" s'appelle maintenant \"hit_types\" ; il est ignoré", id);
        }
        JsonElement element = params != null ? params.get("hit_types") : null;
        if (element == null) return types;
        List<JsonElement> names = new ArrayList<>();
        if (element.isJsonArray()) element.getAsJsonArray().forEach(names::add);
        else names.add(element);
        for (JsonElement name : names) {
            HitType type = name.isJsonPrimitive() ? HitType.parse(name.getAsString(), id) : null;
            if (type != null) types.add(type);
        }
        return types;
    }

    /** Les types de coups auxquels l'effet réagit (voir HitType) ; vide = tous. */
    public Set<HitType> hitTypes() {
        return hitTypes;
    }

    /** Whether the effect reacts to this hit on this target, given its "hit_types" and "crit_only" settings. */
    public boolean reactsTo(DamageSource source, Entity target) {
        return matchesHitTypes(source) && (!critOnly || isCritical(source, target));
    }

    private boolean matchesHitTypes(DamageSource source) {
        if (hitTypes.isEmpty()) return true;
        for (HitType type : hitTypes) if (type.matches(source)) return true;
        return false;
    }

    private static boolean isCritical(DamageSource source, Entity target) {
        return source.getEntity() instanceof LivingEntity attacker && CriticalHits.isCriticalNow(attacker, target);
    }

    public double num(String key, double fallback) {
        JsonElement element = params != null ? params.get(key) : null;
        return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber() ? element.getAsDouble() : fallback;
    }

    public String str(String key, String fallback) {
        JsonElement element = params != null ? params.get(key) : null;
        return element != null && element.isJsonPrimitive() ? element.getAsString() : fallback;
    }

    public boolean flag(String key) {
        JsonElement element = params != null ? params.get(key) : null;
        return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean() && element.getAsBoolean();
    }

    private String key() {
        ResourceLocation location = ResourceLocation.tryParse(id);
        return location != null ? "passive." + location.getNamespace() + "." + location.getPath() : "passive." + id;
    }

    public MutableComponent name() {
        return Component.translatable(key());
    }

    public MutableComponent description() {
        return Component.translatable(key() + ".desc");
    }
}
