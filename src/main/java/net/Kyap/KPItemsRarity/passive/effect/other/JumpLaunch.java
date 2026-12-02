package net.Kyap.KPItemsRarity.passive.effect.other;

import net.Kyap.KPItemsRarity.data.PassiveDefinition;
import net.Kyap.KPItemsRarity.passive.PassiveCooldowns;
import net.Kyap.KPItemsRarity.passive.PassiveEffect;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/**
 * jump_launch : un saut accroupi projette le porteur à "height" blocs de haut (Rafale). Réglages : height (6) ;
 * la recharge du passif évite de voler.
 */
public final class JumpLaunch implements PassiveEffect {
    @Override
    public String id() {
        return "jump_launch";
    }

    @Override
    public void onJump(Jump jump, PassiveDefinition passive) {
        Player player = jump.player();
        if (!player.isCrouching() || !PassiveCooldowns.ready(player, passive)) return;
        player.setDeltaMovement(player.getDeltaMovement().x, velocityFor(passive.num("height", 6)), player.getDeltaMovement().z);
        player.hurtMarked = true; // envoie le nouvel élan au client
        player.fallDistance = 0;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WIND_CHARGE_BURST, SoundSource.PLAYERS, 0.8f, 1.2f);
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.GUST, player.getX(), player.getY(), player.getZ(), 1, 0, 0, 0, 0);
        }
    }

    /** Élan vertical pour monter de "height" blocs (gravité 0,08 par tick, frottement 2 %), cherché pas à pas. */
    static double velocityFor(double height) {
        double velocity = 0.42;
        while (velocity < 4 && peak(velocity) < height) velocity += 0.01;
        return velocity;
    }

    private static double peak(double velocity) {
        double y = 0;
        while (velocity > 0) {
            y += velocity;
            velocity = (velocity - 0.08) * 0.98;
        }
        return y;
    }

    @Override
    public boolean isWaiting(Player wearer, PassiveDefinition passive) {
        return !wearer.isCrouching();
    }
}
