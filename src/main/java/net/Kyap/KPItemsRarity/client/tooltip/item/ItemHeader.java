package net.Kyap.KPItemsRarity.client.tooltip.item;

import net.Kyap.KPItemsRarity.ClientConfig;
import net.Kyap.KPItemsRarity.client.tooltip.card.Card;
import net.Kyap.KPItemsRarity.client.tooltip.card.Palette;
import net.Kyap.KPItemsRarity.client.tooltip.card.RpgFrame;
import net.Kyap.KPItemsRarity.client.tooltip.text.ItemTypes;
import net.Kyap.KPItemsRarity.client.tooltip.text.Texts;
import net.Kyap.KPItemsRarity.component.ItemStats;
import net.Kyap.KPItemsRarity.data.ItemDefinition;
import net.Kyap.KPItemsRarity.data.RarityData;
import net.Kyap.KPItemsRarity.data.RollRange;
import net.Kyap.KPItemsRarity.data.StatDefinition;
import net.Kyap.KPItemsRarity.rarity.ModRarity;
import net.Kyap.KPItemsRarity.stats.ItemRolls;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.jetbrains.annotations.Nullable;

/**
 * L'en-tête de l'infobulle d'un objet :
 *
 *   ÉPÉE EN NETHERITE           ✦ Épique     nom (défile s'il est trop long), rareté
 *   Épée · Palier 4               ╔════╗     type, palier
 *   ⚔ 9  (7 - 9)                  ║ 🗡 ║     valeur de base en grand (dégâts ou armure)
 *   1.6 att/s                     ╚════╝     aperçu de l'objet qui lévite et se retourne
 *
 * Dans Field Guide, la chance de butin de l'objet prend la place de la valeur de base : "♣ 25 %" en grand, sa jauge
 * et son libellé dessous.
 */
final class ItemHeader implements Card.Header {
    private static final int PAD = 7, NAME_H = 11, SUBTITLE_H = 10, ICON_TOP = PAD + 12;

    private final ItemStack stack;
    /** Depuis quand l'objet est survolé : le nom trop long attend un peu avant de défiler. */
    private final long shownSince;
    private final Component name;
    private final Component rarityLabel;
    private final Component subtitle;
    @Nullable private final BaseValue base;
    @Nullable private final DropChance chance;
    private final int accent;
    /** Taille de l'aperçu de l'objet (la même pour tous les objets). */
    private final int icon = ClientConfig.iconSize();

    /** @param dropChance chance de butin en pourcent (Field Guide), ou -1 */
    ItemHeader(ItemStack stack, @Nullable ItemDefinition definition, @Nullable ItemStats stats, ModRarity rarity, long shownSince,
               float dropChance) {
        this.stack = stack;
        this.shownSince = shownSince;
        this.accent = Palette.rarity(rarity);
        // Name: base rarity (how hard to get). Frame and label: this copy's rolls.
        int nameColor = Palette.rarity(ModRarity.fromVanilla(stack.getRarity()));
        this.name = stack.getHoverName().copy().withStyle(Style.EMPTY.withBold(true)
                .withColor(TextColor.fromRgb(Palette.mix(nameColor, 0xFFFFFF, 0.25f))));
        this.rarityLabel = rarityLabel(rarity, accent, stats != null ? stats.upgrades() : 0);
        MutableComponent sub = ItemTypes.typeName(stack).copy();
        if (definition != null) sub.append(" · ").append(Component.translatable("tooltip.kpitemsrarity.tier", definition.tier));
        this.subtitle = sub;
        this.base = BaseValue.of(stack, definition, stats);
        this.chance = dropChance >= 0 ? new DropChance(dropChance) : null;
    }

    /** "✦✦ Épique" : la rareté, avec une étoile par cran gagné à la forge. */
    private static Component rarityLabel(ModRarity rarity, int accent, int upgrades) {
        MutableComponent label = Component.empty();
        if (upgrades > 0) label.append(Component.literal("✦".repeat(upgrades) + " ").withStyle(style -> style.withColor(Palette.OVERMAX)));
        label.append(rarity.displayName().copy().withStyle(style -> style.withColor(accent)));
        return label;
    }

    @Override
    public int width(Font font) {
        int nameLine = Math.min(font.width(name), ScrollingName.MAX_WIDTH) + 12 + font.width(rarityLabel);
        int besides = Math.max(base != null ? base.width(font) : 0, chance != null ? chance.width(font) : 0);
        int textBesideIcon = Math.max(font.width(subtitle), besides) + icon + 10;
        return Math.max(nameLine, textBesideIcon);
    }

    /** Assez haut pour le texte (nom, type, valeur de base) et pour l'aperçu, le plus haut des deux. */
    @Override
    public int height() {
        int textBottom = PAD + NAME_H + SUBTITLE_H + (base != null ? base.height() + 3 : 0) + (chance != null ? DropChance.HEIGHT + 3 : 0) - 3;
        int iconBottom = ICON_TOP + icon + 3;
        return Math.max(textBottom, iconBottom) + PAD - 2;
    }

    @Override
    public void draw(GuiGraphics graphics, Font font, int left, int right, int top) {
        int y = top + PAD;
        ScrollingName.draw(graphics, font, name, left, y, right - left - font.width(rarityLabel) - 6, Util.getMillis() - shownSince);
        graphics.drawString(font, rarityLabel, right - font.width(rarityLabel), y - 2, 0xFFFFFF, true);
        y += NAME_H;
        graphics.drawString(font, subtitle, left, y, Palette.TEXT_DIM, true);
        y += SUBTITLE_H;
        if (base != null) {
            base.draw(graphics, font, left, y + 3);
            y += base.height() + 3;
        }
        if (chance != null) chance.draw(graphics, font, left, y + 3);
        drawIcon(graphics, right - icon, top + ICON_TOP);
    }

    /** Aperçu de l'objet sur un petit socle ; il lévite et se retourne toutes les 6 s comme une pièce qu'on fait tourner. */
    private void drawIcon(GuiGraphics graphics, int x, int y) {
        RpgFrame.pedestal(graphics, x - 3, y - 3, icon + 6, icon + 6, accent);
        float flip = 1f, bob = 0f;
        if (ClientConfig.animatedIcon()) {
            long now = Util.getMillis();
            bob = (float) Math.sin(now / 650.0);
            float progress = (now % 6000L) / 900f;
            if (progress < 1f) {
                float eased = progress * progress * (3f - 2f * progress);
                flip = Math.max(0.06f, Math.abs((float) Math.cos(eased * Math.PI * 2)));
            }
        }
        float scale = icon / 16f;
        graphics.pose().pushPose();
        graphics.pose().translate(x + icon / 2f, y + icon / 2f + bob, 0);
        graphics.pose().scale(scale * flip, scale, 1.0f);
        graphics.renderFakeItem(stack, -8, -8);
        graphics.pose().popPose();
    }

    // ---------------------------------------------------------------- Valeur de base

    /** "🛡 5" ou "⚔ 6 (5 - 7)" en grand, avec la vitesse d'attaque dessous ({@code label}, vide s'il n'y en a pas). */
    /**
     * @param rolled faux pour la fourchette d'un objet pas encore tiré (menu créatif, JEI) : écrite en gris
     */
    record BaseValue(Component label, String value, String range, boolean armor, boolean rolled) {

        /** La valeur de base de l'objet (armure ou dégâts), ou null s'il n'en a pas. */
        @Nullable
        static BaseValue of(ItemStack stack, @Nullable ItemDefinition definition, @Nullable ItemStats stats) {
            ItemAttributeModifiers mods = stack.getAttributeModifiers();
            if (stack.getItem() instanceof ArmorItem) {
                double armor = sum(mods, Attributes.ARMOR);
                if (armor > 0) return new BaseValue(Component.empty(), Texts.number(armor), "", true, true); // l'icône d'armure suffit
            }
            BaseValue damage = modDamage(definition, stats, attackSpeed(mods));
            if (damage != null) return damage;
            double vanilla = sum(mods, Attributes.ATTACK_DAMAGE);
            return vanilla > 0 ? new BaseValue(attackSpeed(mods), Texts.number(1.0 + vanilla), "", false, true) : null;
        }

        /** La ligne de base "Dégâts" du mod : le jet et sa fourchette, ou la fourchette seule d'un objet pas encore tiré. */
        @Nullable
        private static BaseValue modDamage(@Nullable ItemDefinition definition, @Nullable ItemStats stats, Component speed) {
            if (definition == null) return null;
            for (String statId : definition.stats.keySet()) {
                StatDefinition statDefinition = RarityData.stat(statId);
                if (statDefinition == null || !statDefinition.base) continue;
                if (stats != null) {
                    if (!stats.lines().containsKey(statId)) continue;
                    RollRange range = ItemRolls.range(definition, statId, stats.upgrades());
                    return new BaseValue(speed, String.valueOf(stats.get(statId)), range != null ? "(" + range.format(statDefinition) + ")" : "", false, true);
                }
                RollRange range = definition.range(statId);
                if (range != null) return new BaseValue(speed, range.format(statDefinition), "", false, false);
            }
            return null;
        }

        /** L'icône ⚔ suffit pour "Dégâts" : on n'affiche que la vitesse d'attaque (vide si l'objet n'en change pas). */
        private static Component attackSpeed(ItemAttributeModifiers mods) {
            double speed = sum(mods, Attributes.ATTACK_SPEED);
            return speed != 0 ? Component.translatable("tooltip.kpitemsrarity.rpg.speed", Texts.number(4.0 + speed)) : Component.empty();
        }

        /** Somme des bonus fixes de cet attribut sur l'objet. */
        static double sum(ItemAttributeModifiers mods, Holder<Attribute> attribute) {
            double total = 0;
            for (ItemAttributeModifiers.Entry entry : mods.modifiers()) {
                if (entry.attribute().equals(attribute) && entry.modifier().operation() == AttributeModifier.Operation.ADD_VALUE) {
                    total += entry.modifier().amount();
                }
            }
            return total;
        }

        int width(Font font) {
            return Math.max(12 + (int) (font.width(value) * 1.5f) + 4 + (range.isEmpty() ? 0 : font.width(range)), 12 + font.width(label));
        }

        /** La valeur, plus la vitesse d'attaque en dessous s'il y en a une. */
        int height() {
            return label.getString().isEmpty() ? 14 : 23;
        }

        void draw(GuiGraphics graphics, Font font, int x, int y) {
            if (armor) graphics.blitSprite(ResourceLocation.withDefaultNamespace("hud/armor_full"), x, y + 2, 9, 9);
            else graphics.drawString(font, "⚔", x, y + 2, Palette.TEXT_SOFT, true);
            int valueX = x + 12;
            graphics.pose().pushPose();
            graphics.pose().translate(valueX, y, 0);
            graphics.pose().scale(1.5f, 1.5f, 1.0f);
            graphics.drawString(font, value, 0, 0, rolled ? Palette.TEXT : Palette.TEXT_DIM, true);
            graphics.pose().popPose();
            if (!range.isEmpty()) graphics.drawString(font, range, valueX + (int) (font.width(value) * 1.5f) + 4, y + 4, Palette.TEXT_FAINT, true);
            if (!label.getString().isEmpty()) graphics.drawString(font, label, valueX, y + 14, Palette.TEXT_DIM, true);
        }
    }

    // ---------------------------------------------------------------- Chance de butin

    /** "♣ 25 %" en grand, une jauge fine dessous, puis "Chance de butin". La couleur dit si c'est courant ou rare. */
    record DropChance(float percent) {
        static final int HEIGHT = 27;
        private static final int BAR_WIDTH = 46;

        private String value() {
            String number;
            if (percent >= 10 || percent == Math.rint(percent)) number = String.valueOf(Math.round(percent));
            else number = String.format(java.util.Locale.ROOT, percent >= 1 ? "%.1f" : "%.2f", percent).replaceAll("\\.?0+$", "");
            String separator = Language.getInstance().getOrDefault("tooltip.kpitemsrarity.rpg.decimal", ".");
            return number.replace(".", separator) + " %";
        }

        private int color() {
            if (percent >= 50) return Palette.POSITIVE;
            if (percent >= 10) return Palette.TEXT;
            return Palette.OVERMAX;
        }

        private Component label() {
            return Component.translatable("tooltip.kpitemsrarity.rpg.drop_chance");
        }

        int width(Font font) {
            return 12 + Math.max(Math.max((int) (font.width(value()) * 1.5f), BAR_WIDTH), font.width(label()));
        }

        void draw(GuiGraphics graphics, Font font, int x, int y) {
            int color = color();
            graphics.drawString(font, "♣", x, y + 2, color, true);
            int valueX = x + 12;
            graphics.pose().pushPose();
            graphics.pose().translate(valueX, y, 0);
            graphics.pose().scale(1.5f, 1.5f, 1.0f);
            graphics.drawString(font, value(), 0, 0, color, true);
            graphics.pose().popPose();
            // La jauge suit la racine de la chance : 1 % se voit encore, 100 % la remplit.
            int barY = y + 14, filled = Math.max(1, Math.round(BAR_WIDTH * (float) Math.sqrt(percent / 100f)));
            graphics.fill(valueX, barY, valueX + BAR_WIDTH, barY + 2, 0xFF000000 | Palette.TEXT_FAINT);
            graphics.fill(valueX, barY, valueX + filled, barY + 2, 0xFF000000 | color);
            graphics.drawString(font, label(), valueX, barY + 5, Palette.TEXT_DIM, true);
        }
    }

    // ---------------------------------------------------------------- Nom qui défile

    /**
     * Nom trop long pour la place : "…" d'abord, puis après une seconde de survol il défile d'un bout à l'autre
     * (aller-retour, avec une pause à chaque extrémité).
     */
    static final class ScrollingName {
        private ScrollingName() {}

        /** Largeur maximale que le nom peut imposer à l'infobulle. */
        static final int MAX_WIDTH = 110;
        private static final long WAIT_MS = 1000, PAUSE_MS = 900;
        private static final float SPEED = 0.03f; // pixels par milliseconde

        /** @param hoveredMs depuis combien de temps l'objet est survolé */
        static void draw(GuiGraphics graphics, Font font, Component name, int x, int y, int maxW, long hoveredMs) {
            int full = font.width(name);
            long scrollingMs = hoveredMs - WAIT_MS;
            if (full <= maxW || scrollingMs < 0) {
                graphics.drawString(font, RpgFrame.fit(font, name, maxW), x, y, 0xFFFFFF, true);
                return;
            }
            graphics.enableScissor(x, y - 1, x + maxW, y + 10);
            graphics.drawString(font, name, x - Math.round(shift(full - maxW, scrollingMs)), y, 0xFFFFFF, true);
            graphics.disableScissor();
        }

        /** Décalage du texte : aller, pause au bout, retour, pause au début. */
        private static float shift(int overflow, long elapsed) {
            long travel = (long) (overflow / SPEED);
            long moment = elapsed % (2 * (travel + PAUSE_MS));
            if (moment < travel) return moment * SPEED;
            if (moment < travel + PAUSE_MS) return overflow;
            if (moment < 2 * travel + PAUSE_MS) return overflow - (moment - travel - PAUSE_MS) * SPEED;
            return 0;
        }
    }
}
