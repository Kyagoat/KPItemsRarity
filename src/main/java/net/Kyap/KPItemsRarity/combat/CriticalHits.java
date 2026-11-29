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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Les coups critiques, côté serveur : tout ce qui décide qu'un coup est critique, et ce qu'on en retient.
 *
 * Au corps à corps, le critique vanilla (coup en sautant) est remplacé par la chance de critique du joueur, et son
 * multiplicateur par ses dégâts critiques (attributs crit_chance et crit_damage). Au tir, aucun critique n'existe en
 * vanilla (hors flèche à pleine tension) : la même chance et les mêmes dégâts critiques s'appliquent.
 *
 * Retient quel attaquant vient de porter un critique (pendant le tick du coup) : les passifs qui dépendent d'un
 * critique le demandent ici (armor_ignore, crit_effect, crit_explosion, hit_effect). Et quel attaquant aura un
 * critique au coup suivant (Mèche, Pas du Vide, kill_effect), au corps à corps comme au tir.
 */
@EventBusSubscriber(modid = KPItemsRarity.MOD_ID)
public final class CriticalHits {
    private CriticalHits() {}

    /** Tick du dernier critique de chaque attaquant. */
    private static final Map<LivingEntity, Long> LAST_CRITICAL_TICK = new WeakHashMap<>();
    /** Attaquants dont le prochain coup (de mêlée ou tiré) sera un critique. */
    private static final Set<LivingEntity> FORCED_NEXT = Collections.newSetFromMap(new WeakHashMap<>());

    // ---------------------------------------------------------------- Corps à corps

    /**
     * Décide le critique d'un coup de mêlée. En premier (HIGHEST) : les autres mods qui écoutent l'événement (chiffres
     * de dégâts du mannequin Dummmmmmy, mods de combat) voient notre décision et non le saut vanilla, et peuvent
     * encore la retoucher après nous.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void decideMelee(CriticalHitEvent event) {
        Player player = event.getEntity();
        boolean vanilla = event.isVanillaCritical() && !Config.DISABLE_VANILLA_CRITS.get();
        boolean critical = consumeForced(player) || vanilla
                || player.getRandom().nextDouble() < AttributeValues.of(player, ModAttributes.CRIT_CHANCE);
        event.setCriticalHit(critical);
        if (critical) event.setDamageMultiplier((float) AttributeValues.of(player, ModAttributes.CRIT_DAMAGE));
    }

    /** Retient le critique de mêlée tel que décidé à la fin, autres mods compris (LOWEST : après tout le monde). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void recordMelee(CriticalHitEvent event) {
        if (event.isCriticalHit() && !event.getEntity().level().isClientSide()) record(event.getEntity());
    }

    // ---------------------------------------------------------------- Tirs

    /**
     * Multiplicateur décidé à l'impact, par projectile, en attendant ses dégâts. Décidé à l'impact et non dans les
     * dégâts : un mod qui veut savoir qu'un coup est critique (le mannequin Dummmmmmy) le regarde au début de son
     * hurt(), avant l'événement de dégâts ; décidé plus tard, il le rate.
     */
    private static final Map<Projectile, Float> PENDING_PROJECTILE_MULTIPLIER = Collections.synchronizedMap(new WeakHashMap<>());

    /** Particules du critique de tir, comme celles d'un critique de mêlée vanilla : nombre, étalement, vitesse. */
    private static final int PROJECTILE_PARTICLE_COUNT = 10;
    private static final double PROJECTILE_PARTICLE_SPREAD = 0.3;
    private static final double PROJECTILE_PARTICLE_SPEED = 0.2;

    /** Décide le critique d'un tir quand le projectile touche une créature. */
    @SubscribeEvent
    public static void decideProjectile(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (projectile.level().isClientSide() || !(projectile.getOwner() instanceof Player player)) return;
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target)) return;
        boolean forced = consumeForced(player);
        if (!forced && player.getRandom().nextDouble() >= AttributeValues.of(player, ModAttributes.CRIT_CHANCE)) {
            PENDING_PROJECTILE_MULTIPLIER.remove(projectile); // une flèche perçante qui touche une 2e cible relance son critique
            return;
        }
        float multiplier = (float) AttributeValues.of(player, ModAttributes.CRIT_DAMAGE);
        PENDING_PROJECTILE_MULTIPLIER.put(projectile, multiplier);
        DummyCompat.projectileCrit(player, target, multiplier); // le mannequin d'entraînement l'affichera en rouge
    }

    /**
     * Applique aux dégâts d'un tir le critique décidé à son impact : multiplicateur, son et particules. Appelé par
     * CombatEvents à sa place dans le calcul des dégâts (après les dégâts fixes, avant le perce-armure).
     */
    public static void applyToProjectileHit(LivingIncomingDamageEvent event, LivingEntity attacker) {
        if (!(attacker instanceof Player player) || !(event.getSource().getDirectEntity() instanceof Projectile projectile)) return;
        Float multiplier = PENDING_PROJECTILE_MULTIPLIER.remove(projectile);
        if (multiplier == null) return;
        event.setAmount(event.getAmount() * multiplier);
        record(player);
        LivingEntity target = event.getEntity();
        target.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0f, 1.0f);
        if (target.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(), PROJECTILE_PARTICLE_COUNT,
                    PROJECTILE_PARTICLE_SPREAD, PROJECTILE_PARTICLE_SPREAD, PROJECTILE_PARTICLE_SPREAD, PROJECTILE_PARTICLE_SPEED);
        }
    }

    // ---------------------------------------------------------------- Ce que les passifs lisent et demandent

    /** Note que l'attaquant porte un critique, pour le coup en cours. */
    private static void record(LivingEntity attacker) {
        LAST_CRITICAL_TICK.put(attacker, attacker.level().getGameTime());
    }

    /** Le coup en cours de l'attaquant est-il un critique ? */
    public static boolean isCriticalNow(LivingEntity attacker) {
        Long tick = LAST_CRITICAL_TICK.get(attacker);
        return tick != null && tick == attacker.level().getGameTime();
    }

    /** Le prochain coup de cet attaquant, de mêlée ou tiré, sera un critique. */
    public static void forceNext(LivingEntity attacker) {
        FORCED_NEXT.add(attacker);
    }

    /** Vrai, une seule fois, si le coup en cours doit être un critique forcé. */
    private static boolean consumeForced(LivingEntity attacker) {
        return FORCED_NEXT.remove(attacker);
    }
}
