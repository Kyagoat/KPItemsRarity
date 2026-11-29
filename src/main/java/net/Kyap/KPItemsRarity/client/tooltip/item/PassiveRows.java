package net.Kyap.KPItemsRarity.client.tooltip.item;

import net.Kyap.KPItemsRarity.client.tooltip.card.Elem;
import net.Kyap.KPItemsRarity.client.tooltip.card.Palette;
import net.Kyap.KPItemsRarity.data.ItemDefinition;
import net.Kyap.KPItemsRarity.data.PassiveDefinition;
import net.Kyap.KPItemsRarity.data.RarityData;
import net.Kyap.KPItemsRarity.data.SetDefinition;
import net.Kyap.KPItemsRarity.passive.ActivePassives;
import net.Kyap.KPItemsRarity.passive.PassiveCooldowns;
import net.Kyap.KPItemsRarity.passive.PassiveEffect;
import net.Kyap.KPItemsRarity.passive.PassiveEffects;
import net.Kyap.KPItemsRarity.stats.Conditions;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Les conditions d'équipement ("✔ Armure totale ≤ 8") et les passifs, chacun dans son encadré avec son état en
 * direct : actif, en recharge, en attente (condition pas remplie), inactif.
 *
 * Où on les voit : l'infobulle d'un objet ne montre que SES passifs ; ceux d'une panoplie sont dans sa carte
 * ([Alt], à leur palier), et tous ceux qui sont actifs dans la fiche de stats de l'inventaire, avec leur recharge.
 */
public final class PassiveRows {
    private PassiveRows() {}

    /** Couleurs du nom d'un passif (actif, pas porté) et de son état (en recharge, en attente). */
    private static final int ACTIVE = 0xF2C14E, INACTIVE = 0x9A8A6A, COOLDOWN = 0xF0A040, WAITING = 0xE8D25A;

    /** "✔ Armure totale ≤ 8" en vert si le joueur remplit la condition, "✖ ..." en rouge sinon. */
    static void addConditions(List<Elem> body, @Nullable ItemDefinition definition) {
        if (definition == null || !definition.hasConditions()) return;
        Player player = Minecraft.getInstance().player;
        body.add(Elem.Gap.SECTION);
        definition.conditions.forEach((condition, limit) -> {
            boolean met = player == null || Conditions.met(player, condition, limit);
            Component line = Component.literal(met ? "✔ " : "✖ ")
                    .append(Conditions.text(condition, limit))
                    .withStyle(style -> style.withColor(met ? Palette.POSITIVE : Palette.NEGATIVE));
            body.add(new Elem.Line(line));
        });
    }

    /** Les passifs de l'objet lui-même (ceux de sa panoplie sont dans la carte de panoplie). */
    static void addPassives(List<Elem> body, @Nullable ItemDefinition definition) {
        if (definition == null || definition.passives.isEmpty()) return;
        Player player = Minecraft.getInstance().player;
        Set<String> active = activeIds(player);
        List<Elem> boxes = new ArrayList<>();
        for (String id : definition.passives) {
            Elem box = box(id, player, active);
            if (box != null) boxes.add(box);
        }
        if (boxes.isEmpty()) return;
        body.add(Elem.Gap.SECTION);
        body.addAll(boxes);
    }

    /** Les identifiants des passifs actifs du joueur, dans l'ordre (objets, puis panoplies), sans doublon. */
    public static Set<String> activeIds(@Nullable Player player) {
        Set<String> ids = new LinkedHashSet<>();
        if (player != null) ActivePassives.list(player).forEach(passive -> ids.add(passive.id));
        return ids;
    }

    /**
     * L'encadré d'un passif, avec son état en direct ; null si le passif n'existe pas.
     *
     * @param active les passifs actifs du joueur ({@link #activeIds}), calculés une fois par l'appelant pour tous
     *               ses encadrés : les retrouver demande de relire tout l'équipement
     */
    @Nullable
    public static Elem box(String id, @Nullable Player player, Set<String> active) {
        PassiveDefinition passive = RarityData.passive(id);
        if (passive == null) return null;
        boolean on = active.contains(id);
        int color = on ? ACTIVE : INACTIVE;
        MutableComponent name = Component.literal("✧ ").append(passive.name()).withStyle(style -> style.withColor(color).withBold(true));
        return new Elem.Passive(name, state(passive, on, player), passive.description(), color, on);
    }

    /** L'état d'un passif porté. */
    public enum State { INACTIVE, COOLDOWN, WAITING, ACTIVE }

    public static State stateOf(PassiveDefinition passive, boolean on, @Nullable Player player) {
        if (!on) return State.INACTIVE;
        if (PassiveCooldowns.clientSecondsLeft(passive.id) > 0) return State.COOLDOWN;
        if (player != null && isWaiting(passive, player)) return State.WAITING;
        return State.ACTIVE;
    }

    /** Couleur d'un état, la même partout. */
    public static int color(State state) {
        return switch (state) {
            case INACTIVE -> Palette.TEXT_FAINT;
            case COOLDOWN -> COOLDOWN;
            case WAITING -> WAITING;
            case ACTIVE -> Palette.POSITIVE;
        };
    }

    /** Le voyant à droite du nom : inactif (pas porté), en recharge, en attente de sa condition, ou actif. */
    private static Component state(PassiveDefinition passive, boolean on, @Nullable Player player) {
        State state = stateOf(passive, on, player);
        Component text = switch (state) {
            case INACTIVE -> Component.translatable("tooltip.kpitemsrarity.passive.inactive");
            case COOLDOWN -> Component.translatable("tooltip.kpitemsrarity.passive.cooldown", PassiveCooldowns.clientSecondsLeft(passive.id));
            case WAITING -> Component.translatable("tooltip.kpitemsrarity.passive.waiting");
            case ACTIVE -> Component.translatable("tooltip.kpitemsrarity.passive.active");
        };
        return text.copy().withStyle(style -> style.withColor(color(state)));
    }

    private static boolean isWaiting(PassiveDefinition passive, Player player) {
        PassiveEffect effect = PassiveEffects.get(passive.effect);
        return effect != null && effect.isWaiting(player, passive);
    }
}
