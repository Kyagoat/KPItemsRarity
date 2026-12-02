package net.Kyap.KPItemsRarity.client.tooltip.item;

import net.Kyap.KPItemsRarity.ClientConfig;
import net.Kyap.KPItemsRarity.client.tooltip.card.Card;
import net.Kyap.KPItemsRarity.client.tooltip.card.Elem;
import net.Kyap.KPItemsRarity.client.tooltip.card.FrameStyle;
import net.Kyap.KPItemsRarity.client.tooltip.card.LiveCard;
import net.Kyap.KPItemsRarity.client.tooltip.card.Palette;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Une infobulle sans objet (l'aide d'un écran, le guide de Cinematic Interactions, un bouton) : même cadre que nos
 * petites fenêtres d'aide, sans en-tête. Le texte est celui du mod, ligne pour ligne et avec ses couleurs : c'est son
 * contenu, on ne lui donne que l'allure RPG. Les images (cases, icônes) restent à leur place entre les lignes.
 * Appelée par RpgTooltip quand aucune infobulle n'a d'objet ; réglage {@code rpgTextTooltips} de la config client.
 */
final class TextTooltip {
    private TextTooltip() {}

    private static final LiveCard SHOWN = new LiveCard();

    /** Ce que montre la fenêtre : son titre suffit à la reconnaître ; le reste peut s'animer (voir signature). */
    private record Shown(String title) {}

    /** @return vrai si l'infobulle a été dessinée à notre façon */
    static boolean draw(GuiGraphics graphics, Font font, List<ClientTooltipComponent> lines, int mouseX, int mouseY, int z) {
        if (!ClientConfig.rpgTextTooltips()) return false;
        SHOWN.render(graphics, font, new Shown(ForeignLines.title(lines)), ForeignLines.signature(lines), () -> card(lines), mouseX, mouseY, z);
        return true;
    }

    /** Les lignes de texte qui se suivent font un seul texte, retourné à la largeur de la fenêtre si l'une est trop longue. */
    private static Card card(List<ClientTooltipComponent> lines) {
        List<Elem> body = new ArrayList<>();
        List<Component> paragraph = new ArrayList<>();
        for (ClientTooltipComponent component : lines) {
            if (component instanceof ClientTextTooltip text) {
                Component line = ForeignLines.text(text);
                paragraph.add(line.getString().isBlank() ? Component.literal(" ") : line);
            } else {
                flush(body, paragraph);
                body.add(new Elem.Image(component));
            }
        }
        flush(body, paragraph);
        return new Card(Card.Header.NONE, body, null, FrameStyle.plain(Palette.TEXT_FAINT));
    }

    /** Le texte sans couleur prend notre gris clair ; celui que le mod a coloré garde sa couleur. */
    private static void flush(List<Elem> body, List<Component> paragraph) {
        if (paragraph.isEmpty()) return;
        body.add(new Elem.Text(List.copyOf(paragraph), Palette.TEXT_SOFT));
        paragraph.clear();
    }
}
