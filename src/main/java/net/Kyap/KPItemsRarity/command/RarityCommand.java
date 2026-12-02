package net.Kyap.KPItemsRarity.command;

import net.Kyap.KPItemsRarity.KPItemsRarity;
import net.Kyap.KPItemsRarity.component.ItemStats;
import net.Kyap.KPItemsRarity.component.ModDataComponents;
import net.Kyap.KPItemsRarity.data.ItemDefinition;
import net.Kyap.KPItemsRarity.data.RarityData;
import net.Kyap.KPItemsRarity.data.RollRange;
import net.Kyap.KPItemsRarity.data.StatDefinition;
import net.Kyap.KPItemsRarity.rarity.ItemRarity;
import net.Kyap.KPItemsRarity.rarity.ModRarity;
import net.Kyap.KPItemsRarity.stats.ItemRolls;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Commandes de test (niveau OP 2), sur l'objet en main :
 *  /rarity roll                 nouveaux jets dans les fourchettes
 *  /rarity max                  jets parfaits
 *  /rarity upgrade              monte la rareté d'un cran (lignes au max, fourchettes +10 %)
 *  /rarity set <stat> <valeur>  force une ligne (même hors fourchette, pour tester l'overmax)
 *  /rarity exo <stat> <valeur>  ajoute un exo (valeur 0 = retire l'exo)
 *  /rarity remove               retire jets et rareté (ils reviendront au prochain scan)
 *  /rarity info                 détail des jets
 */
@EventBusSubscriber(modid = KPItemsRarity.MOD_ID)
public final class RarityCommand {
    private RarityCommand() {}

    private static final SimpleCommandExceptionType NO_STATS =
            new SimpleCommandExceptionType(Component.translatable("commands.kpitemsrarity.no_stats"));
    private static final SimpleCommandExceptionType UNKNOWN_STAT =
            new SimpleCommandExceptionType(Component.translatable("commands.kpitemsrarity.unknown_stat"));

    private static final SuggestionProvider<CommandSourceStack> STATS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(RarityData.statsSorted().stream().filter(StatDefinition::isActive).map(stat -> stat.id), builder);

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("rarity")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("roll").executes(RarityCommand::roll))
                .then(Commands.literal("max").executes(RarityCommand::max))
                .then(Commands.literal("upgrade").executes(RarityCommand::upgrade))
                .then(Commands.literal("set")
                        .then(Commands.argument("stat", StringArgumentType.word()).suggests(STATS)
                                .then(Commands.argument("value", IntegerArgumentType.integer(-1000, 1000))
                                        .executes(RarityCommand::setLine))))
                .then(Commands.literal("exo")
                        .then(Commands.argument("stat", StringArgumentType.word()).suggests(STATS)
                                .then(Commands.argument("value", IntegerArgumentType.integer(0, 1000))
                                        .executes(RarityCommand::exo))))
                .then(Commands.literal("remove").executes(RarityCommand::remove))
                .then(Commands.literal("info").executes(RarityCommand::info)));
    }

    private static ItemStack held(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        if (RarityData.itemDef(stack) == null) throw NO_STATS.create();
        return stack;
    }

    private static int roll(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ItemStack stack = held(context);
        ItemRolls.roll(stack, RarityData.itemDef(stack), context.getSource().getLevel().getRandom());
        return info(context);
    }

    private static int max(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ItemStack stack = held(context);
        ItemRolls.maxOut(stack, RarityData.itemDef(stack));
        return info(context);
    }

    private static int upgrade(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ItemStack stack = held(context);
        if (!ItemRolls.upgradeRarity(stack, context.getSource().getLevel().getRandom())) {
            context.getSource().sendFailure(Component.translatable("commands.kpitemsrarity.max_rarity"));
            return 0;
        }
        return info(context);
    }

    private static int setLine(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ItemStack stack = held(context);
        String stat = StringArgumentType.getString(context, "stat");
        if (RarityData.stat(stat) == null) throw UNKNOWN_STAT.create();
        ItemRolls.ensureRolled(stack, context.getSource().getLevel().getRandom());
        ItemStats stats = stack.get(ModDataComponents.STATS);
        stack.set(ModDataComponents.STATS, stats.withLine(stat, IntegerArgumentType.getInteger(context, "value")));
        return info(context);
    }

    private static int exo(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ItemStack stack = held(context);
        String stat = StringArgumentType.getString(context, "stat");
        if (RarityData.stat(stat) == null) throw UNKNOWN_STAT.create();
        ItemRolls.ensureRolled(stack, context.getSource().getLevel().getRandom());
        int value = IntegerArgumentType.getInteger(context, "value");
        ItemStats stats = stack.get(ModDataComponents.STATS);
        stack.set(ModDataComponents.STATS, value == 0 ? stats.withExo("", 0) : stats.withExo(stat, value));
        return info(context);
    }

    private static int remove(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ItemStack stack = held(context);
        stack.remove(ModDataComponents.RARITY);
        stack.remove(ModDataComponents.STATS);
        context.getSource().sendSuccess(() -> Component.translatable("commands.kpitemsrarity.removed"), false);
        return 1;
    }

    private static int info(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ItemStack stack = held(context);
        ItemDefinition definition = RarityData.itemDef(stack);
        ItemStats stats = stack.get(ModDataComponents.STATS);
        ModRarity rarity = ItemRarity.of(stack);

        MutableComponent text = Component.empty()
                .append(stack.getHoverName()).append(" · ")
                .append(rarity.displayName().copy().withStyle(rarity.vanilla().getStyleModifier()))
                .append(" · ").append(Component.translatable("tooltip.kpitemsrarity.tier", definition.tier));
        if (stats == null) {
            text.append("\n  ").append(Component.translatable("commands.kpitemsrarity.not_rolled"));
        } else {
            stats.lines().forEach((statId, value) -> {
                StatDefinition stat = RarityData.stat(statId);
                RollRange range = ItemRolls.range(definition, statId, stats.upgrades());
                text.append("\n  ").append(stat != null ? stat.formatValue(value, !stat.base) + " " : value + " ")
                        .append(stat != null ? stat.name() : Component.literal(statId));
                if (range != null) text.append(" (" + range.min() + " - " + range.max() + ")");
            });
            if (stats.hasExo()) {
                StatDefinition stat = RarityData.stat(stats.exoStat());
                text.append("\n  [exo] ").append(stat != null ? stat.formatValue(stats.exoValue(), true) + " " : "")
                        .append(stat != null ? stat.name() : Component.literal(stats.exoStat()));
            }
            text.append("\n  ").append(Component.translatable("commands.kpitemsrarity.quality",
                    Math.round(ItemRarity.quality(stack) * 100)));
        }
        context.getSource().sendSuccess(() -> text, false);
        return 1;
    }
}
