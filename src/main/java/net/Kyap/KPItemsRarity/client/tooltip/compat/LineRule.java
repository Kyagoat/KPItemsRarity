package net.Kyap.KPItemsRarity.client.tooltip.compat;

import net.minecraft.network.chat.Component;

/** Une forme de ligne qu'un autre mod met dans ses infobulles, et ce que l'infobulle RPG en garde. */
interface LineRule {
    /**
     * @param line  la ligne, avec ses styles (les couleurs disent parfois quelque chose : la barre de maintien)
     * @param text  son texte seul
     * @param found où ranger ce qu'elle contient
     * @return vrai si la règle prend la ligne (elle ne sera pas affichée comme texte)
     */
    boolean take(Component line, String text, ForeignTooltips.Found found);
}
