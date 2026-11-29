package net.Kyap.KPItemsRarity.client.tooltip.card;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.Kyap.KPItemsRarity.KPItemsRarity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Le thème de couleurs des fenêtres RPG : assets/kpitemsrarity/theme.json, que tout resource pack peut fournir.
 *
 *   { "text": "#E9ECF2", "positive": "#46E39A", "rarity.epic": "#B65CFF", "tier.3": "#EAD9A0" }
 *
 * Les packs sont lus du plus bas au plus haut : chacun ne change que les couleurs qu'il cite. Les clés possibles sont
 * dans {@link Palette#set}. Le dessin des fenêtres, lui, vient des sprites de textures/gui/sprites/frame/ (voir
 * {@link GuiSprites}).
 */
@EventBusSubscriber(modid = KPItemsRarity.MOD_ID, value = Dist.CLIENT)
public final class ThemeLoader extends SimplePreparableReloadListener<Map<String, Integer>> {
    private static final ResourceLocation FILE = KPItemsRarity.id("theme.json");

    @SubscribeEvent
    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new ThemeLoader());
    }

    @Override
    protected Map<String, Integer> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<String, Integer> theme = new LinkedHashMap<>();
        for (Resource resource : manager.getResourceStack(FILE)) {
            try (Reader reader = resource.openAsReader()) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
                    Integer rgb = parse(entry.getValue().getAsString());
                    if (rgb == null) KPItemsRarity.LOGGER.warn("Thème {} : couleur illisible pour \"{}\"", resource.sourcePackId(), entry.getKey());
                    else theme.put(entry.getKey(), rgb);
                }
            } catch (Exception exception) {
                KPItemsRarity.LOGGER.warn("Thème illisible dans {} ({})", resource.sourcePackId(), exception.getMessage());
            }
        }
        return theme;
    }

    @Override
    protected void apply(Map<String, Integer> theme, ResourceManager manager, ProfilerFiller profiler) {
        Palette.reset();
        theme.forEach((key, rgb) -> {
            if (!Palette.set(key, rgb)) KPItemsRarity.LOGGER.warn("Thème : clé inconnue \"{}\"", key);
        });
    }

    /** "#RRGGBB" ou "RRGGBB" ; null si ce n'est pas une couleur. */
    private static Integer parse(String text) {
        String hex = text.startsWith("#") ? text.substring(1) : text;
        if (hex.length() != 6) return null;
        try {
            return Integer.parseInt(hex, 16);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
