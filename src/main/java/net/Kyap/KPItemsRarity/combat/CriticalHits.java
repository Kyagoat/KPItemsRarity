package net.Kyap.KPItemsRarity.combat;

import net.Kyap.KPItemsRarity.Config;
import net.Kyap.KPItemsRarity.KPItemsRarity;
import net.Kyap.KPItemsRarity.compat.DummyCompat;
import net.Kyap.KPItemsRarity.registry.ModAttributes;
import net.Kyap.KPItemsRarity.util.AttributeValues;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Replaces vanilla crits with the crit_chance and crit_damage attributes, for melee and projectiles. */
@EventBusSubscriber(modid = KPItemsRarity.MOD_ID)
public final class CriticalHits {
    private CriticalHits() {}

    /** Crit particles on a projectile hit, matching vanilla melee crits. */
    private static final int PROJECTILE_PARTICLE_COUNT = 10;
    private static final double PROJECTILE_PARTICLE_SPREAD = 0.3;
    private static final double PROJECTILE_PARTICLE_SPEED = 0.2;

    /** Who last landed a crit on a target, and on which game tick. */
    private record CriticalHit(LivingEntity attacker, long tick) {}

    /** Last crit received by each target. */
    private static final Map<Entity, CriticalHit> LAST_CRITICAL_HIT = new WeakHashMap<>();
    /** Attackers whose next hit, melee or projectile, is a guaranteed crit. */
    private static final Set<LivingEntity> FORCED_NEXT = Collections.newSetFromMap(new WeakHashMap<>());
    /**
     * Crit multiplier decided on impact, waiting for the projectile's damage.
     * Decided on impact because Dummmmmmy reads crits before the damage event.
     */
    private static final Map<Projectile, Float> PENDING_PROJECTILE_MULTIPLIER = Collections.synchronizedMap(new WeakHashMap<>());

    /** Decides a melee crit first (HIGHEST) so other listeners see our decision and can still change it. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void decideMelee(CriticalHitEvent event) {
        Player attacker = event.getEntity();
        if (attacker.level().isClientSide()) return;
        boolean isVanillaCrit = event.isVanillaCritical() && !Config.DISABLE_VANILLA_CRITS.get();
        boolean critical = consumeForcedCritical(attacker) || isVanillaCrit || rollCrit(attacker);
        event.setCriticalHit(critical);
        if (critical) {
            float attackerCritDamage = (float) AttributeValues.of(attacker, ModAttributes.CRIT_DAMAGE);
            event.setDamageMultiplier(attackerCritDamage);
        }
    }

    /** Records the final melee crit, after every other listener (LOWEST). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void recordMelee(CriticalHitEvent event) {
        if (event.isCriticalHit() && !event.getEntity().level().isClientSide()) record(event.getEntity(), event.getTarget());
    }

    /** Decides a projectile crit when it hits a living entity. */
    @SubscribeEvent
    public static void decideProjectile(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (projectile.level().isClientSide() || !(projectile.getOwner() instanceof Player attacker)) return;
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target)) return;
        boolean critical = consumeForcedCritical(attacker) || rollCrit(attacker);
        if (critical) {
            float attackerCritDamage = (float) AttributeValues.of(attacker, ModAttributes.CRIT_DAMAGE);
            PENDING_PROJECTILE_MULTIPLIER.put(projectile, attackerCritDamage);
            DummyCompat.projectileCrit(attacker, target, attackerCritDamage);
            return;
        }
        PENDING_PROJECTILE_MULTIPLIER.remove(projectile); // a piercing arrow rolls again on each target
    }

    /** Applies the crit decided on impact to the projectile's damage. Called by CombatEvents. */
    public static void applyToProjectileHit(LivingIncomingDamageEvent event, LivingEntity attacker) {
        if (!(event.getSource().getDirectEntity() instanceof Projectile projectile)) return;
        Float multiplier = PENDING_PROJECTILE_MULTIPLIER.remove(projectile);
        if (multiplier == null) return;
        event.setAmount(event.getAmount() * multiplier);
        record(attacker, event.getEntity());
        playProjectileCritFeedback(event.getEntity());
    }

    /** Crit sound and particles on the target, like a vanilla melee crit. */
    private static void playProjectileCritFeedback(LivingEntity target) {
        ServerLevel level = (ServerLevel) target.level();
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0f, 1.0f);
        level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(),
                PROJECTILE_PARTICLE_COUNT, PROJECTILE_PARTICLE_SPREAD, PROJECTILE_PARTICLE_SPREAD, PROJECTILE_PARTICLE_SPREAD,
                PROJECTILE_PARTICLE_SPEED);
    }

    /** Removes the vanilla full-draw arrow crit (random bonus damage) when vanilla crits are disabled. */
    @SubscribeEvent
    public static void removeVanillaArrowCrit(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !Config.DISABLE_VANILLA_CRITS.get()) return;
        if (event.getEntity() instanceof AbstractArrow arrow) arrow.setCritArrow(false);
    }

    private static void record(LivingEntity attacker, Entity target) {
        LAST_CRITICAL_HIT.put(target, new CriticalHit(attacker, attacker.level().getGameTime()));
    }

    /** Whether the attacker's current hit on this target is a crit. */
    public static boolean isCriticalNow(LivingEntity attacker, Entity target) {
        CriticalHit hit = LAST_CRITICAL_HIT.get(target);
        return hit != null && hit.attacker() == attacker && hit.tick() == attacker.level().getGameTime();
    }

    /** Makes the attacker's next hit, melee or projectile, a crit. */
    public static void forceNext(LivingEntity attacker) {
        FORCED_NEXT.add(attacker);
    }

    /** True once if a forced crit was pending, and clears it. */
    private static boolean consumeForcedCritical(LivingEntity attacker) {
        return FORCED_NEXT.remove(attacker);
    }

    private static boolean rollCrit(Player player) {
        return player.getRandom().nextDouble() < AttributeValues.of(player, ModAttributes.CRIT_CHANCE);
    }
}
