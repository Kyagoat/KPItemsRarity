package net.Kyap.KPItemsRarity.passive.effect.defense;

import net.Kyap.KPItemsRarity.data.PassiveDefinition;
import net.Kyap.KPItemsRarity.passive.PassiveEffect;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/** fall_bounce : pas de dégâts de chute au-delà de min_fall blocs, on rebondit ("strength"). */
public final class FallBounce implements PassiveEffect {
    @Override
    public String id() {
        return "fall_bounce";
    }

    @Override
    public boolean onFall(Fall fall, PassiveDefinition passive) {
        return bounce(fall, passive);
    }

    /** Rebondit si la chute dépasse min_fall (6 par défaut). true = rebond fait. */
    static boolean bounce(Fall fall, PassiveDefinition passive) {
        LivingFallEvent event = fall.event();
        if (event.getDistance() < passive.num("min_fall", 6)) return false;
        Player player = fall.player();
        event.setDamageMultiplier(0);
        double up = Math.min(1.2, Math.sqrt(event.getDistance()) * passive.num("strength", 0.18));
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, up, motion.z);
        player.hurtMarked = true;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1.0f, 1.0f);
        return true;
    }
}
