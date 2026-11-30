package fr.ninjagoku4560.iseeitall.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.ninjagoku4560.iseeitall.Iseeitall;
import fr.ninjagoku4560.iseeitall.experimental.ModExperimentalFeature;
import fr.ninjagoku4560.iseeitall.history.Action;
import fr.ninjagoku4560.iseeitall.history.History;
import fr.ninjagoku4560.iseeitall.history.HistoryDatabase;
import fr.ninjagoku4560.iseeitall.history.HistoryEvent;
import fr.ninjagoku4560.iseeitall.history.HistoryPage;
import fr.ninjagoku4560.iseeitall.history.HistoryQuery;
import fr.ninjagoku4560.iseeitall.history.MiningSummary;
import fr.ninjagoku4560.iseeitall.utilities.ModConfig;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * /isia lookup player &lt;name&gt; [time]   history of a player
 * /isia lookup radius &lt;r&gt; [time]      history around you
 * /isia mining &lt;r&gt; [time] [player]  who broke blocks around you, or the blocks one player broke there
 * /isia alerts [time]                 X-ray alerts (default: last 7 days)
 * /isia inspect                       toggle: left-click a block to see its history,
 *                                     right-click a face to see the (broken) block that was in front of it
 * /isia page &lt;n&gt;                      another page of the last lookup
 * /isia reload                        reload config/ISIA.txt
 */
public final class IsiaCommand {
    public static final int MAX_RADIUS = 100;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
    private static final String CONSOLE_KEY = "#console";

    /** Last query of each player (or the console) for /isia page. */
    private static final Map<String, HistoryQuery> LAST_QUERIES = new ConcurrentHashMap<>();
    /** Players in inspect mode. */
    private static final Set<UUID> INSPECTORS = ConcurrentHashMap.newKeySet();

    private IsiaCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("isia")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(literal("lookup")
                        .then(literal("player")
                                .then(argument("player", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(context.getSource().getOnlinePlayerNames(), builder))
                                        .executes(context -> lookupPlayer(context, null))
                                        .then(argument("time", StringArgumentType.word())
                                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(List.of("1h", "1d", "7d"), builder))
                                                .executes(context -> lookupPlayer(context, StringArgumentType.getString(context, "time"))))))
                        .then(literal("radius")
                                .then(argument("radius", IntegerArgumentType.integer(0, MAX_RADIUS))
                                        .executes(context -> lookupRadius(context, null))
                                        .then(argument("time", StringArgumentType.word())
                                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(List.of("1h", "1d", "7d"), builder))
                                                .executes(context -> lookupRadius(context, StringArgumentType.getString(context, "time")))))))
                .then(literal("mining")
                        .then(argument("radius", IntegerArgumentType.integer(0, MAX_RADIUS))
                                .executes(context -> mining(context, null, null))
                                .then(argument("time", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(List.of("all", "1h", "1d", "7d"), builder))
                                        .executes(context -> mining(context, StringArgumentType.getString(context, "time"), null))
                                        .then(argument("player", StringArgumentType.word())
                                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(context.getSource().getOnlinePlayerNames(), builder))
                                                .executes(context -> mining(context, StringArgumentType.getString(context, "time"),
                                                        StringArgumentType.getString(context, "player")))))))
                .then(literal("alerts")
                        .executes(context -> alerts(context, null))
                        .then(argument("time", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(List.of("all", "1d", "7d"), builder))
                                .executes(context -> alerts(context, StringArgumentType.getString(context, "time")))))
                .then(literal("inspect").executes(IsiaCommand::toggleInspect))
                .then(literal("page")
                        .then(argument("page", IntegerArgumentType.integer(1))
                                .executes(IsiaCommand::page)))
                .then(literal("reload").executes(IsiaCommand::reload)));

        // Old command name, kept so existing habits and scripts still work
        dispatcher.register(literal("reloadISIAConfig")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(IsiaCommand::reload));
    }

    /** Inspect mode: left-clicking a block shows its history instead of breaking it. */
    public static void registerInspector() {
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (world.isClientSide() || !INSPECTORS.contains(player.getUUID()) || !(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.PASS;
            }
            HistoryQuery query = HistoryQuery.area(world.dimension().identifier().toString(), pos, 0, 0);
            runQuery(serverPlayer.createCommandSourceStack(), query);
            return InteractionResult.FAIL; // cancels the break, Fabric resends the block to the client
        });
        // Right-click: history of the position in front of the clicked face, so the air where a block was broken
        // can be inspected (click the wall or floor of a tunnel).
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClientSide() || !INSPECTORS.contains(player.getUUID()) || !(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.PASS;
            }
            if (hand == InteractionHand.MAIN_HAND) {
                BlockPos inFront = hitResult.getBlockPos().relative(hitResult.getDirection());
                HistoryQuery query = HistoryQuery.area(world.dimension().identifier().toString(), inFront, 0, 0);
                runQuery(serverPlayer.createCommandSourceStack(), query);
            }
            return InteractionResult.FAIL; // no block placed, no container opened while inspecting
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            INSPECTORS.remove(handler.getPlayer().getUUID());
            LAST_QUERIES.remove(handler.getPlayer().getUUID().toString());
        });
    }

    private static int lookupPlayer(CommandContext<CommandSourceStack> context, String time) {
        Long since = parseSince(context.getSource(), time);
        if (since == null) {
            return 0;
        }
        return runQuery(context.getSource(), HistoryQuery.player(StringArgumentType.getString(context, "player"), since));
    }

    private static int lookupRadius(CommandContext<CommandSourceStack> context, String time) {
        Long since = parseSince(context.getSource(), time);
        if (since == null) {
            return 0;
        }
        CommandSourceStack source = context.getSource();
        BlockPos center = BlockPos.containing(source.getPosition());
        String dimension = source.getLevel().dimension().identifier().toString();
        return runQuery(source, HistoryQuery.area(dimension, center, IntegerArgumentType.getInteger(context, "radius"), since));
    }

    private static int mining(CommandContext<CommandSourceStack> context, String time, String player) {
        CommandSourceStack source = context.getSource();
        Long since = parseSince(source, time);
        if (since == null) {
            return 0;
        }
        int radius = IntegerArgumentType.getInteger(context, "radius");
        BlockPos center = BlockPos.containing(source.getPosition());
        HistoryQuery area = HistoryQuery.area(source.getLevel().dimension().identifier().toString(), center, radius, since);

        if (player != null) {
            // Blocks broken by one player in the area
            return runQuery(source, area.withAction(Action.BREAK).withPlayer(player));
        }

        HistoryDatabase database = History.database();
        if (database == null) {
            source.sendFailure(Component.literal("The ISIA history is not available, check the server logs"));
            return 0;
        }
        String timeArgument = time == null ? "all" : time;
        String period = time == null || time.equalsIgnoreCase("all") ? "" : " in the last " + time;
        database.miningSummary(area).whenComplete((summaries, error) -> source.getServer().execute(() -> {
            if (error != null) {
                Iseeitall.LOGGER.error("Mining summary failed", error);
                source.sendFailure(Component.literal("The lookup failed, check the server logs"));
                return;
            }
            if (summaries.isEmpty()) {
                source.sendSystemMessage(Component.literal("ISIA: no block broken within " + radius + " blocks" + period).withStyle(ChatFormatting.GRAY));
                return;
            }
            source.sendSystemMessage(Component.literal("----- ISIA: blocks broken within " + radius + " blocks" + period + " -----").withStyle(ChatFormatting.GOLD));
            long now = System.currentTimeMillis();
            for (MiningSummary summary : summaries) {
                source.sendSystemMessage(formatMining(summary, radius, timeArgument, now));
            }
        }));
        return 1;
    }

    private static Component formatMining(MiningSummary summary, int radius, String time, long now) {
        String details = "/isia mining " + radius + " " + time + " " + summary.playerName();
        MutableComponent line = Component.literal(summary.playerName()).withStyle(style -> style
                .withColor(ChatFormatting.YELLOW)
                .withClickEvent(new ClickEvent.RunCommand(details))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal("Click to list the blocks\n" + details))));
        line.append(Component.literal(": " + summary.blocks() + " block(s), last " + DurationParser.formatAgo(now - summary.lastTime()) + " ago")
                .withStyle(ChatFormatting.WHITE));
        if (!summary.ores().isEmpty()) {
            StringBuilder ores = new StringBuilder();
            summary.ores().forEach((ore, count) -> ores.append(ores.isEmpty() ? "" : ", ").append(count).append(" ").append(ore.replace("minecraft:", "")));
            line.append(Component.literal(" | ores: " + ores).withStyle(ChatFormatting.AQUA));
        }
        return line;
    }

    /** X-ray alerts, newest first (default: last 7 days). */
    private static int alerts(CommandContext<CommandSourceStack> context, String time) {
        Long since = parseSince(context.getSource(), time == null ? "7d" : time);
        if (since == null) {
            return 0;
        }
        HistoryQuery query = new HistoryQuery(null, Action.XRAY_ALERT, null, null, 0, since, 1);
        return runQuery(context.getSource(), query);
    }

    private static int toggleInspect(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (INSPECTORS.remove(player.getUUID())) {
            context.getSource().sendSuccess(() -> Component.literal("ISIA inspect mode disabled").withStyle(ChatFormatting.GOLD), false);
        } else {
            INSPECTORS.add(player.getUUID());
            context.getSource().sendSuccess(() -> Component.literal("ISIA inspect mode enabled: left-click a block to see its history, right-click a face to see the block that was in front of it (mined blocks)").withStyle(ChatFormatting.GOLD), false);
        }
        return 1;
    }

    private static int page(CommandContext<CommandSourceStack> context) {
        HistoryQuery last = LAST_QUERIES.get(key(context.getSource()));
        if (last == null) {
            context.getSource().sendFailure(Component.literal("No previous lookup, use /isia lookup first"));
            return 0;
        }
        return runQuery(context.getSource(), last.withPage(IntegerArgumentType.getInteger(context, "page")));
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        ModConfig.load();
        ModExperimentalFeature.logStatus();
        context.getSource().sendSuccess(() -> Component.literal("The config was reload"), false);
        return 1;
    }

    /** Returns the epoch millis for "time" ago, 0 if time is null, or null (after telling the source) if it is invalid. */
    private static Long parseSince(CommandSourceStack source, String time) {
        if (time == null || time.equalsIgnoreCase("all")) {
            return 0L;
        }
        try {
            return System.currentTimeMillis() - DurationParser.parseMillis(time);
        } catch (IllegalArgumentException | ArithmeticException e) {
            source.sendFailure(Component.literal(e instanceof ArithmeticException ? "Duration is too long" : e.getMessage()));
            return null;
        }
    }

    private static int runQuery(CommandSourceStack source, HistoryQuery query) {
        HistoryDatabase database = History.database();
        if (database == null) {
            source.sendFailure(Component.literal("The ISIA history is not available, check the server logs"));
            return 0;
        }
        LAST_QUERIES.put(key(source), query);
        database.query(query).whenComplete((page, error) -> source.getServer().execute(() -> {
            if (error != null) {
                Iseeitall.LOGGER.error("History lookup failed", error);
                source.sendFailure(Component.literal("The lookup failed, check the server logs"));
            } else {
                sendPage(source, page);
            }
        }));
        return 1;
    }

    private static void sendPage(CommandSourceStack source, HistoryPage page) {
        if (page.total() == 0) {
            source.sendSystemMessage(Component.literal("ISIA: no result").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (page.events().isEmpty()) {
            source.sendFailure(Component.literal("There are only " + page.pageCount() + " page(s)"));
            return;
        }
        source.sendSystemMessage(Component.literal("----- ISIA: " + page.total() + " result(s), page " + page.page() + "/" + page.pageCount() + " -----")
                .withStyle(ChatFormatting.GOLD));
        long now = System.currentTimeMillis();
        for (HistoryEvent event : page.events()) {
            source.sendSystemMessage(formatEvent(event, now));
        }
        if (page.page() < page.pageCount()) {
            String command = "/isia page " + (page.page() + 1);
            source.sendSystemMessage(Component.literal("Next page »").withStyle(style -> style
                    .withColor(ChatFormatting.AQUA)
                    .withClickEvent(new ClickEvent.RunCommand(command))
                    .withHoverEvent(new HoverEvent.ShowText(Component.literal(command)))));
        }
    }

    private static Component formatEvent(HistoryEvent event, long now) {
        MutableComponent line = Component.literal(DurationParser.formatAgo(now - event.time()) + " ago ").withStyle(style -> style
                .withColor(ChatFormatting.GRAY)
                .withHoverEvent(new HoverEvent.ShowText(Component.literal(DATE_FORMAT.format(Instant.ofEpochMilli(event.time()))))));
        line.append(Component.literal(event.playerName()).withStyle(ChatFormatting.YELLOW));
        line.append(Component.literal(" " + event.action().verb()).withStyle(ChatFormatting.WHITE));
        if (event.target() != null) {
            String amount = event.amount() == null ? "" : event.amount() + " ";
            line.append(Component.literal(" " + amount + event.target()).withStyle(ChatFormatting.AQUA));
        }
        String coordinates = event.x() + " " + event.y() + " " + event.z();
        String teleport = "/execute in " + event.dimension() + " run tp @s " + coordinates;
        line.append(Component.literal(" @ " + coordinates).withStyle(style -> style
                .withColor(ChatFormatting.DARK_GRAY)
                .withClickEvent(new ClickEvent.RunCommand(teleport))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal(event.dimension() + "\nClick to teleport")))));
        return line;
    }

    private static String key(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        return player == null ? CONSOLE_KEY : player.getUUID().toString();
    }
}
