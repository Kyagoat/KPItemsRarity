package net.Kyap.KPItemsRarity.client.tooltip.item;

import net.Kyap.KPItemsRarity.client.ShareKey;
import net.Kyap.KPItemsRarity.client.tooltip.card.Card;
import net.Kyap.KPItemsRarity.client.tooltip.card.Elem;
import net.Kyap.KPItemsRarity.client.tooltip.card.FrameStyle;
import net.Kyap.KPItemsRarity.client.tooltip.card.Palette;
import net.Kyap.KPItemsRarity.client.tooltip.compat.CreateCompat;
import net.Kyap.KPItemsRarity.client.tooltip.compat.ForeignTooltips;
import net.Kyap.KPItemsRarity.client.tooltip.text.ItemDescriptions;
import net.Kyap.KPItemsRarity.client.tooltip.text.Texts;
import net.Kyap.KPItemsRarity.component.ItemStats;
import net.Kyap.KPItemsRarity.component.ModDataComponents;
import net.Kyap.KPItemsRarity.data.ItemDefinition;
import net.Kyap.KPItemsRarity.data.RarityData;
import net.Kyap.KPItemsRarity.data.SetDefinition;
import net.Kyap.KPItemsRarity.data.StatDefinition;
import net.Kyap.KPItemsRarity.rarity.ItemRarity;
import net.Kyap.KPItemsRarity.rarity.ModRarity;
import net.Kyap.KPItemsRarity.stats.SetLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Ce que montre l'infobulle d'un objet, rangé en une {@link Card} : l'en-tête ({@link ItemHeader}), puis le corps
 * de haut en bas (voir {@link #build}), et la durabilité en pied. Les objets hors du mod (matériaux, blocs,
 * nourriture...) ont la même infobulle.
 */
final class ItemCard {
    private static final int WELL = 0x6FD8E8;

    private final ItemStack stack;
    @Nullable private final ItemDefinition definition;
    @Nullable private final ItemStats stats;
    private final Font font;
    private final List<Elem> body = new ArrayList<>();

    private ItemCard(ItemStack stack, Font font) {
        this.stack = stack;
        this.font = font;
        this.definition = RarityData.itemDef(stack);
        this.stats = stack.get(ModDataComponents.STATS);
    }

    /**
     * @param vanilla    lignes de l'infobulle vanilla (et des autres mods)
     * @param shownSince depuis quand l'objet est survolé (le nom trop long défile au bout d'un moment)
     */
    static Card of(ItemStack stack, List<ClientTooltipComponent> vanilla, Font font, long shownSince) {
        return new ItemCard(stack, font).build(vanilla, shownSince);
    }

    private Card build(List<ClientTooltipComponent> vanilla, long shownSince) {
        ItemEnchantments enchantments = stack.getTagEnchantments();
        ForeignLines.Split foreign = ForeignLines.read(vanilla, stack, enchantmentNames(enchantments));
        ItemDescriptions.Description values = definition != null || stats != null ? null : ItemDescriptions.values(stack);
        // La phrase redit déjà les lignes vanilla (effets d'une potion...) : on ne les répète pas.
        boolean vanillaRepeated = values != null && values.coversVanillaLines();

        StatRows.add(body, stack, definition, stats, font);
        addFood();
        if (!vanillaRepeated) body.addAll(foreign.statLines());
        addGauges(foreign.gauges());
        foreign.images().forEach(image -> body.add(new Elem.Image(image)));
        addExo();
        addWell();
        addEnchantments(enchantments);
        addSet();
        PassiveRows.addConditions(body, definition);
        PassiveRows.addPassives(body, definition);
        List<Component> foreignTexts = vanillaRepeated ? dropRepeated(foreign.texts()) : foreign.texts();
        List<String> keys = foreign.keys();
        List<Component> createSummary = CreateCompat.description(stack);
        if (!createSummary.isEmpty()) {
            // Le résumé de Create est affiché d'office : son aide [Maj] s'en va, et si Maj est quand même enfoncée,
            // les lignes que Create ajoute alors sont ce même résumé : on ne le montre qu'une fois.
            keys = keys.stream().filter(key -> !CreateCompat.isSummaryKey(key)).toList();
            List<Component> texts = new ArrayList<>(createSummary);
            if (!Screen.hasShiftDown()) texts.addAll(foreignTexts);
            foreignTexts = texts;
        }
        addBottomText(foreignTexts, values, foreignKeys(keys, foreign.hold()));

        ModRarity rarity = ItemRarity.of(stack);
        return new Card(new ItemHeader(stack, definition, stats, rarity, shownSince, foreign.dropChance()), body, durability(), FrameStyle.of(rarity));
    }

    @Nullable
    private Component durability() {
        if (!stack.isDamageableItem()) return null;
        return Component.translatable("tooltip.kpitemsrarity.rpg.durability", stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage())
                .withStyle(style -> style.withColor(Palette.DURABILITY));
    }

    // ---------------------------------------------------------------- Corps, dans l'ordre

    /**
     * Les lignes vanilla que la phrase en couleur redit (effets d'une potion, musique d'un disque) : on les retire,
     * mais on garde celles des autres mods (Item Descriptions).
     */
    private List<Component> dropRepeated(List<Component> texts) {
        Level level = Minecraft.getInstance().level;
        List<Component> vanilla = new ArrayList<>();
        Item.TooltipContext context = level == null ? Item.TooltipContext.EMPTY : Item.TooltipContext.of(level);
        stack.getItem().appendHoverText(stack, context, vanilla, TooltipFlag.NORMAL);
        if (level != null) JukeboxSong.fromStack(level.registryAccess(), stack).ifPresent(song -> vanilla.add(song.value().description()));
        Set<String> repeated = new HashSet<>();
        vanilla.forEach(line -> repeated.add(line.getString()));
        return texts.stream().filter(line -> !repeated.contains(line.getString())).toList();
    }

    /** Nourriture : "+4 Nutrition", la saturation à droite. */
    private void addFood() {
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food == null) return;
        Component nutrition = Component.literal("+" + food.nutrition() + " ").withStyle(style -> style.withColor(Palette.POSITIVE))
                .append(Component.translatable("tooltip.kpitemsrarity.rpg.nutrition").withStyle(style -> style.withColor(Palette.TEXT_SOFT)));
        Component saturation = Component.translatable("tooltip.kpitemsrarity.rpg.saturation", Texts.number(food.saturation()))
                .withStyle(style -> style.withColor(Palette.TEXT_FAINT));
        body.add(new Elem.Line(nutrition, saturation));
    }

    /** La ligne exotique ajoutée à la forge, sous son propre titre. */
    private void addExo() {
        if (stats == null || !stats.hasExo()) return;
        StatDefinition stat = RarityData.stat(stats.exoStat());
        String value = stat != null ? stat.formatValue(stats.exoValue(), true) : "+" + stats.exoValue();
        Component name = stat != null ? stat.name() : Component.literal(stats.exoStat());
        body.add(Elem.Gap.SECTION);
        body.add(new Elem.Title(Component.translatable("tooltip.kpitemsrarity.rpg.exo"), Palette.EXO));
        body.add(new Elem.Line(Component.literal("✦ " + value + " ").append(name).withStyle(style -> style.withColor(Palette.EXO))));
    }

    /** Puits de forgemagie : ce que les échecs ont mis de côté pour les prochaines runes. */
    private void addWell() {
        if (stats == null || stats.well() <= 0) return;
        body.add(new Elem.Line(Component.translatable("tooltip.kpitemsrarity.well", stats.well()).withStyle(style -> style.withColor(WELL))));
    }

    private void addEnchantments(ItemEnchantments enchantments) {
        if (enchantments.isEmpty()) return;
        body.add(Elem.Gap.SECTION);
        body.add(new Elem.Title(Component.translatable("tooltip.kpitemsrarity.rpg.enchantments"), Palette.MAGIC));
        for (var entry : enchantments.entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            int color = enchantment.is(EnchantmentTags.CURSE) ? Palette.NEGATIVE : Palette.mix(Palette.MAGIC, 0xFFFFFF, 0.3f);
            Component name = Enchantment.getFullname(enchantment, entry.getIntValue());
            body.add(new Elem.Line(Component.literal("◆ ").withStyle(style -> style.withColor(Palette.MAGIC))
                    .append(Component.literal(name.getString()).withStyle(style -> style.withColor(color)))));
        }
    }

    /** Le texte de chaque enchantement, pour ne pas le répéter parmi les lignes vanilla. */
    private static Set<String> enchantmentNames(ItemEnchantments enchantments) {
        Set<String> names = new HashSet<>();
        for (var entry : enchantments.entrySet()) names.add(Enchantment.getFullname(entry.getKey(), entry.getIntValue()).getString());
        return names;
    }

    /** "Panoplie X ◆◆◇◇◇                    [Alt]" : la touche ouvre la carte de la panoplie, au bout de sa ligne. */
    private void addSet() {
        if (definition == null || !definition.hasSet()) return;
        SetDefinition set = RarityData.set(definition.set);
        if (set == null) return;
        int tier = SetLayout.of(definition.set).tier();
        Component left = set.name().withStyle(style -> style.withColor(Palette.tier(tier))).append(" ").append(Texts.tierPips(tier));
        Component key = Component.translatable("tooltip.kpitemsrarity.rpg.set_hint", Texts.shortKey(ShareKey.SET_DETAILS.getTranslatedKeyMessage()))
                .withStyle(style -> style.withColor(Palette.KEY));
        body.add(Elem.Gap.SECTION);
        body.add(new Elem.Line(left, key));
    }

    // ---------------------------------------------------------------- Touches

    /**
     * Les touches des autres mods ("[Z] [Maj]" de Create : Ponder, résumé) : elles agissent sur la description de
     * l'objet, elles se mettent donc au bout de sa première ligne. La touche de Ponder vient toujours en premier et
     * reste là pendant qu'on la maintient (Create remplace alors son aide par une barre) : le maintien se voit au
     * trait qui se remplit sous elle, sans que rien ne bouge.
     */
    @Nullable
    private Elem.Keys foreignKeys(List<String> keys, float hold) {
        List<String> shown = new ArrayList<>();
        String ponder = CreateCompat.ponderKey();
        if (ponder != null && (hold >= 0 || keys.contains(ponder))) shown.add(ponder);
        for (String key : keys) if (!shown.contains(key)) shown.add(key);
        if (shown.isEmpty()) return null;
        MutableComponent text = Component.empty();
        for (int i = 0; i < shown.size(); i++) {
            if (i > 0) text.append(" ");
            text.append(Component.literal("[" + shown.get(i) + "]"));
        }
        text.withStyle(style -> style.withColor(Palette.KEY));
        int barWidth = font.width("[" + shown.getFirst() + "]");
        return new Elem.Keys(text, barWidth, shown.getFirst().equals(ponder) ? hold : -1);
    }

    /** Les jauges des autres mods ("Impact sur le stress cinétique  ◆◇◇ Faible"), comme nos lignes de stats. */
    private void addGauges(List<ForeignTooltips.Gauge> gauges) {
        for (ForeignTooltips.Gauge gauge : gauges) {
            Component left = Component.literal(gauge.label()).withStyle(style -> style.withColor(Palette.TEXT_SOFT));
            MutableComponent right = Component.literal("◆".repeat(gauge.filled())).withStyle(style -> style.withColor(Palette.KEY_FILL))
                    .append(Component.literal("◇".repeat(gauge.total() - gauge.filled())).withStyle(style -> style.withColor(Palette.TEXT_FAINT)));
            if (!gauge.word().isEmpty()) {
                right.append(Component.literal(" " + gauge.word()).withStyle(style -> style.withColor(Palette.TEXT_SOFT)));
            }
            body.add(gauge.label().isEmpty() ? new Elem.Line(right) : new Elem.Line(left, right));
        }
    }

    /**
     * Le texte du bas, après un trait : la phrase qui lit les valeurs de l'objet (effets en couleur), puis le texte
     * des autres mods. Les descriptions et le lore viennent d'Item Descriptions (Ctrl), comme n'importe quel autre mod.
     */
    private void addBottomText(List<Component> foreignTexts, @Nullable ItemDescriptions.Description values, @Nullable Elem.Keys keys) {
        List<Component> texts = new ArrayList<>();
        if (values != null) texts.addAll(values.lines());
        texts.addAll(foreignTexts);
        if (texts.isEmpty()) {
            if (keys == null) return;
            texts.add(Component.empty()); // des touches sans texte : une ligne vide les porte, avec leur barre de maintien
        }
        if (!body.isEmpty()) body.add(new Elem.Rule());
        body.add(new Elem.Text(texts, Palette.TEXT_DIM, keys));
    }
}
