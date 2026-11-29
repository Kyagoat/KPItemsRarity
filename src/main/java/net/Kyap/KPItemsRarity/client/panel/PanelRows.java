package net.Kyap.KPItemsRarity.client.panel;

import net.Kyap.KPItemsRarity.client.tooltip.card.Elem;
import net.Kyap.KPItemsRarity.compat.BetterCombatCompat;
import net.Kyap.KPItemsRarity.client.tooltip.item.PassiveRows;
import net.Kyap.KPItemsRarity.data.PassiveDefinition;
import net.Kyap.KPItemsRarity.data.RarityData;
import net.Kyap.KPItemsRarity.passive.PassiveCooldowns;
import net.Kyap.KPItemsRarity.data.StatDefinition;
import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Les lignes de la fiche : les passifs actifs en premier, puis TOUTES les caractéristiques du personnage, rangées par famille, même à 0
 * (en gris, repliées par défaut : on voit ce qu'on peut obtenir). Valeur "totale" (base comprise : 5 % de
 * critique, 40 d'endurance...) ou "bonus" (ce qu'apportent équipement, panoplies, potions, autres mods), selon
 * la stat (StatDefinition.showsTotal). Chaque ligne garde son détail pour le survol.
 */
final class PanelRows {
    private PanelRows() {}

    /** Ordre des familles : ce qui sert le plus souvent en haut. */
    private static final List<String> CATEGORIES = List.of("combat", "defense", "mobility", "harvest", "utility", "magic");
    private static final Map<String, String> CATEGORY_ICONS = Map.of("combat", "⚔", "defense", "⛨", "mobility", "➶",
            "harvest", "⛏", "utility", "✧", "magic", "✦");
    private static final Map<String, Integer> CATEGORY_COLORS = Map.of("combat", 0x9A3B2E, "defense", 0x3B5E9A, "mobility", 0x2E8A5A,
            "harvest", 0x8A6A2E, "utility", 0x6A5A8A, "magic", 0x7A3B9A);
    /** Stats déjà dans le bandeau du haut. */
    private static final Set<String> IN_BAND = Set.of("vitality", "resistance");
    /** La couleur de la stat Portée (kp_stats/range.json), pour que les deux portées se ressemblent. */
    private static final int RANGE_COLOR = 0x7BE0D8;

    /** Une ligne de la fiche. */
    sealed interface Row permits Header, StatLine, Toggle {}

    /** Titre de famille ("⚔ Combat") avec son filet. */
    record Header(Component label, int color) implements Row {}

    /** Comment afficher une stat : normale, à 0 (grisée) ou en négatif (malus). */
    enum Shade { NORMAL, ZERO, MALUS }

    /**
     * @param id      ce qui identifie la ligne d'une image à l'autre (la stat)
     * @param details le contenu de son infobulle au survol
     */
    record StatLine(String id, Component label, String value, int color, Shade shade, List<Elem> details) implements Row {}

    /** "Afficher / masquer les stats inactives". */
    record Toggle(Component label) implements Row {}

    static List<Row> build(LivingEntity entity, boolean showAll) {
        Map<String, List<Row>> active = new LinkedHashMap<>(), idle = new LinkedHashMap<>();
        for (String category : CATEGORIES) {
            active.put(category, new ArrayList<>());
            idle.put(category, new ArrayList<>());
        }
        for (StatDefinition stat : RarityData.statsSorted()) {
            if (stat.base || IN_BAND.contains(stat.id)) continue;
            var holder = stat.attributeHolder();
            if (holder.isEmpty()) continue; // mod absent : on n'affiche pas
            AttributeInstance instance = entity.getAttribute(holder.get());
            if (instance == null) continue;
            StatValue statValue = StatValue.of(stat, instance);
            String category = stat.category.toLowerCase(Locale.ROOT);
            Shade shade = statValue.gained() == 0 && statValue.points() == 0 ? Shade.ZERO : statValue.gained() < 0 ? Shade.MALUS : Shade.NORMAL;
            Row row = new StatLine(stat.id, stat.name(), stat.formatValue(statValue.points(), !statValue.total() && statValue.points() != 0), stat.rgb(), shade,
                    details(entity, stat, instance, statValue));
            (statValue.gained() != 0 ? active : idle).computeIfAbsent(category, key -> new ArrayList<>()).add(row);
        }
        if (entity instanceof Player player) active.get("combat").add(0, attackRange(player));
        List<Row> rows = new ArrayList<>();
        if (entity instanceof Player player) rows.addAll(passives(player));
        rows.addAll(arrange(active, idle, showAll));
        return rows;
    }

    /** Valeur affichée d'une stat (en points), sa base, et ce qui a été gagné en plus. */
    private record StatValue(int points, int basePoints, int gained, boolean total) {
        static StatValue of(StatDefinition stat, AttributeInstance instance) {
            double bonus = 0;
            for (AttributeModifier modifier : instance.getModifiers()) {
                if (modifier.operation() == stat.parsedOperation()) bonus += modifier.amount();
            }
            int bonusPoints = (int) Math.round(bonus / stat.scale);
            boolean total = stat.showsTotal();
            int points = total ? (int) Math.round(instance.getValue() / stat.scale) : bonusPoints;
            int basePoints = (int) Math.round(instance.getBaseValue() / stat.scale);
            return new StatValue(points, basePoints, total ? points - basePoints : bonusPoints, total);
        }
    }

    /** Survol d'une stat : son nom, ce qu'elle fait (une ligne courte), sa base, puis QUI la donne. */
    private static List<Elem> details(LivingEntity entity, StatDefinition stat, AttributeInstance instance, StatValue statValue) {
        List<Elem> details = new ArrayList<>();
        details.add(text(stat.name().withStyle(style -> style.withColor(stat.rgb()))));
        String descKey = "stat." + stat.namespace + "." + stat.id + ".desc";
        if (Language.getInstance().has(descKey)) {
            details.add(text(Component.translatable(descKey).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
        }
        if (statValue.total()) {
            details.add(text(Component.translatable("panel.kpitemsrarity.detail.base", stat.formatValue(statValue.basePoints(), false))
                    .withStyle(ChatFormatting.DARK_GRAY)));
        }
        details.addAll(StatSources.sources(entity, stat, instance));
        return details;
    }

    static Elem text(Component text) {
        return new Elem.Text(List.of(text), 0xFFFFFF);
    }

    /** Ce qui bouge d'abord par famille, puis le reste (si demandé), et la ligne pour tout afficher / masquer. */
    private static List<Row> arrange(Map<String, List<Row>> active, Map<String, List<Row>> idle, boolean showAll) {
        List<Row> rows = new ArrayList<>();
        int hidden = 0;
        for (String category : active.keySet()) {
            List<Row> on = active.get(category), off = idle.getOrDefault(category, List.of());
            if (on.isEmpty() && (off.isEmpty() || !showAll)) {
                hidden += off.size();
                continue;
            }
            rows.add(new Header(Component.literal(CATEGORY_ICONS.getOrDefault(category, "•") + " ")
                    .append(Component.translatable("panel.kpitemsrarity.category." + category)), CATEGORY_COLORS.getOrDefault(category, 0x7A7A7A)));
            rows.addAll(on);
            if (showAll) rows.addAll(off);
            else hidden += off.size();
        }
        if (hidden > 0 || showAll) {
            rows.add(new Toggle(showAll ? Component.translatable("panel.kpitemsrarity.hide_idle")
                    : Component.translatable("panel.kpitemsrarity.show_idle", hidden)));
        }
        return rows;
    }

    /** Couleur du titre des passifs : l'or de leurs encadrés. */
    private static final int PASSIVE_COLOR = 0xB8860B;

    /**
     * Les passifs actifs (objets et panoplies), tout en haut : leur nom, et à droite "Prêt", "En attente" ou le temps
     * de recharge qui reste. Au survol, leur encadré complet. Rien s'il n'y en a aucun.
     */
    private static List<Row> passives(Player player) {
        List<Row> rows = new ArrayList<>();
        Set<String> active = PassiveRows.activeIds(player);
        for (String id : active) {
            PassiveDefinition passive = RarityData.passive(id);
            Elem box = PassiveRows.box(id, player, active);
            if (passive == null || box == null) continue;
            PassiveRows.State state = PassiveRows.stateOf(passive, true, player);
            String value = switch (state) {
                case COOLDOWN -> Component.translatable("panel.kpitemsrarity.passive.cooldown", PassiveCooldowns.clientSecondsLeft(id)).getString();
                case WAITING -> Component.translatable("panel.kpitemsrarity.passive.waiting").getString();
                default -> Component.translatable("panel.kpitemsrarity.passive.ready").getString();
            };
            rows.add(new StatLine("passive:" + id, passive.name(), value, PassiveRows.color(state), Shade.NORMAL, List.of(box)));
        }
        if (!rows.isEmpty()) {
            rows.add(0, new Header(Component.literal("✧ ").append(Component.translatable("panel.kpitemsrarity.category.passives")), PASSIVE_COLOR));
        }
        return rows;
    }

    /** Portée d'attaque réelle avec l'arme en main (celle de Better Combat s'il est installé). */
    private static Row attackRange(Player player) {
        double range = BetterCombatCompat.attackRange(player);
        if (range <= 0) range = player.entityInteractionRange();
        String value = String.format(Locale.ROOT, "%.1f", range); // écrite comme la stat Portée ("tenths")
        List<Elem> details = List.of(
                text(Component.translatable("panel.kpitemsrarity.attack_range").withStyle(style -> style.withColor(RANGE_COLOR))),
                text(Component.translatable("panel.kpitemsrarity.attack_range.detail", player.getMainHandItem().getHoverName())
                        .withStyle(ChatFormatting.GRAY)));
        return new StatLine("attack_range", Component.translatable("panel.kpitemsrarity.attack_range"), value, RANGE_COLOR, Shade.NORMAL, details);
    }
}
