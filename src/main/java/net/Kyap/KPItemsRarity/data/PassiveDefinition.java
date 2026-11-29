package net.Kyap.KPItemsRarity.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.Kyap.KPItemsRarity.passive.HitSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Un passif, à la manière des objets légendaires de Dofus : data/<ns>/kp_passives/<nom>.json
 * {
 *   "effect": "life_steal",                   // type d'effet (voir passive/PassiveEffects)
 *   "params": { "ratio": 0.2, "below_health": 0.3, "low_ratio": 1.5 },  // "source" : voir passive/HitSource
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

    /** Réglage "source" converti au chargement ; null s'il est absent ou faux (tous les coups comptent alors). */
    @Nullable private transient HitSource source;

    /** Donne son identifiant au passif et à ses autres effets, et lit leur source. */
    public void setId(String id) {
        this.id = id;
        this.source = readSource();
        for (PassiveDefinition part : and) {
            part.id = id;
            part.cooldown = cooldown;
            part.source = part.readSource();
        }
    }

    @Nullable
    private HitSource readSource() {
        JsonElement element = params != null ? params.get("source") : null;
        return element != null && element.isJsonPrimitive() ? HitSource.parse(element.getAsString(), id) : null;
    }

    /**
     * D'où doivent venir les coups auxquels l'effet réagit : le réglage "source" du JSON, sinon tous les coups (ANY).
     * Un passif qui ne veut qu'un genre de coup le dit dans ses données ("source": "melee", "arrow"...).
     */
    public HitSource source() {
        return source != null ? source : HitSource.ANY;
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
