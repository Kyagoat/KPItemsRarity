package net.Kyap.KPItemsRarity.compat;

import net.Kyap.KPItemsRarity.KPItemsRarity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;

/**
 * Mannequin d'entraînement (Dummmmmmy) : il affiche un coup critique en rouge, avec son multiplicateur.
 *
 * En mêlée, il lit déjà CriticalHitEvent, où ce mod décide le critique en premier (CriticalHits). Mais nos tirs
 * critiques se décident ailleurs (aucun événement de critique n'existe pour un projectile) : on prévient donc le
 * mannequin nous-mêmes, par la méthode qu'il appelle lui-même depuis CriticalHitEvent. Elle note le critique, et le
 * mannequin le relie au coup qui arrive par sa source (le tireur), AU DÉBUT de son hurt() : il faut donc l'appeler
 * avant les dégâts, à l'impact du projectile (CriticalHits.decideProjectile).
 *
 * Dummmmmmy n'est PAS une dépendance de compilation : méthode trouvée par réflexion, seulement s'il est installé.
 */
public final class DummyCompat {
    private DummyCompat() {}

    private static final String MOD_ID = "dummmmmmy";
    private static final String MOD_EVENTS_CLASS = "net.mehvahdjukaar.dummmmmmy.common.ModEvents";

    private static boolean looked;
    @Nullable private static Method onCrit;

    /** Un tir critique de {@code player} sur {@code target}, de multiplicateur {@code multiplier}. */
    public static void projectileCrit(Player player, Entity target, float multiplier) {
        Method method = method();
        if (method == null) return;
        try {
            method.invoke(null, player, target, multiplier);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            onCrit = null; // version incompatible : on n'insiste pas
            KPItemsRarity.LOGGER.warn("Dummmmmmy : impossible de signaler un tir critique au mannequin", exception);
        }
    }

    @Nullable
    private static Method method() {
        if (!looked) {
            looked = true;
            if (ModList.get().isLoaded(MOD_ID)) {
                try {
                    onCrit = Class.forName(MOD_EVENTS_CLASS).getMethod("onEntityCriticalHit", Player.class, Entity.class, float.class);
                } catch (ReflectiveOperationException exception) {
                    KPItemsRarity.LOGGER.warn("Dummmmmmy présent mais sans {}.onEntityCriticalHit : tirs critiques non signalés", MOD_EVENTS_CLASS);
                }
            }
        }
        return onCrit;
    }
}
