package fr.ninjagoku4560.iseeitall.xray;

import fr.ninjagoku4560.iseeitall.Iseeitall;
import fr.ninjagoku4560.iseeitall.command.DurationParser;
import fr.ninjagoku4560.iseeitall.history.Action;
import fr.ninjagoku4560.iseeitall.history.History;
import fr.ninjagoku4560.iseeitall.utilities.ModConfig;
import fr.ninjagoku4560.iseeitall.utilities.getPlayerInfo;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/** Watches block breaks and warns the staff when a player's mining looks like X-ray. */
public final class XrayDetector {
    /** Rare ores that are worth X-raying, mapped to the kind shown in alerts. */
    private static final Map<Block, String> WATCHED_ORES = Map.of(
            Blocks.DIAMOND_ORE, "diamond",
            Blocks.DEEPSLATE_DIAMOND_ORE, "diamond",
            Blocks.ANCIENT_DEBRIS, "ancient_debris",
            Blocks.EMERALD_ORE, "emerald",
            Blocks.DEEPSLATE_EMERALD_ORE, "emerald");

    private static final int CLEANUP_INTERVAL_TICKS = 20 * 60 * 5;

    /** Only touched from the server thread. */
    private static final Map<UUID, MiningTracker> TRACKERS = new HashMap<>();
    private static int ticks;

    private XrayDetector() {}

    public static void register() {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer serverPlayer) {
                onBreak(serverPlayer, world, pos, state);
            }
        });
        // Forget players who stopped mining, so memory does not grow forever
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++ticks % CLEANUP_INTERVAL_TICKS == 0) {
                long now = System.currentTimeMillis();
                XraySettings settings = XraySettings.fromConfig();
                TRACKERS.values().removeIf(tracker -> tracker.isEmpty(now, settings));
            }
        });
    }

    private static void onBreak(ServerPlayer player, Level world, BlockPos pos, BlockState state) {
        if (!ModConfig.get(ModConfig.XRAY_DETECTION) || player.isCreative() || player.isSpectator() || !getPlayerInfo.shouldLog(player)) {
            return;
        }
        String ore = WATCHED_ORES.get(state.getBlock());
        MiningTracker tracker = TRACKERS.computeIfAbsent(player.getUUID(), uuid -> new MiningTracker());
        Optional<Suspicion> suspicion = tracker.recordBreak(System.currentTimeMillis(), ore, pos, XraySettings.fromConfig());
        suspicion.ifPresent(found -> alert(player, world, pos, found));
    }

    private static void alert(ServerPlayer player, Level world, BlockPos pos, Suspicion suspicion) {
        String name = player.getName().getString();
        String veins = suspicion.veinsByOre().entrySet().stream()
                .map(entry -> entry.getValue() + " " + entry.getKey())
                .collect(Collectors.joining(", "));
        String summary = suspicion.veins() + " vein(s) (" + veins + ") in " + DurationParser.formatAgo(suspicion.durationMillis())
                + " with only " + suspicion.blocksBroken() + " block(s) broken (" + suspicion.blocksPerVein() + " per vein)";

        Iseeitall.LOGGER.warn("Possible X-ray: {} found {} at {} in {}", name, summary, pos.toShortString(), world.dimension().identifier());
        History.save(player.getUUID(), name, Action.XRAY_ALERT, summary, suspicion.veins(), world, pos);

        String dimension = world.dimension().identifier().toString();
        String teleport = "/execute in " + dimension + " run tp @s " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
        String history = "/isia lookup player " + name + " 1h";
        MutableComponent message = Component.literal("[ISIA] ").withStyle(ChatFormatting.RED)
                .append(Component.literal("Possible X-ray: ").withStyle(ChatFormatting.GOLD))
                .append(Component.literal(name).withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(" found " + summary + " ").withStyle(ChatFormatting.WHITE))
                .append(button("[Teleport]", teleport, "Teleport to the last ore " + pos.toShortString()))
                .append(Component.literal(" "))
                .append(button("[History]", history, history));

        MinecraftServer server = player.level().getServer();
        for (ServerPlayer staff : server.getPlayerList().getPlayers()) {
            if (getPlayerInfo.isOP(staff)) {
                staff.sendSystemMessage(message);
            }
        }
    }

    private static Component button(String text, String command, String hover) {
        return Component.literal(text).withStyle(style -> style
                .withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent.RunCommand(command))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal(hover))));
    }
}
