package fr.ninjagoku4560.iseeitall.history;

import fr.ninjagoku4560.iseeitall.Iseeitall;
import fr.ninjagoku4560.iseeitall.utilities.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.nio.file.Path;
import java.util.UUID;

/** Entry point used by the listeners to log an action to the console and save it in the history. */
public final class History {
    private static volatile HistoryDatabase database;

    private History() {}

    public static void start(Path file) {
        try {
            database = HistoryDatabase.open(file);
            Iseeitall.LOGGER.info("History database opened: {}", file);
        } catch (Exception e) {
            Iseeitall.LOGGER.error("Could not open the history database {}, the history is disabled", file, e);
        }
    }

    public static void stop() {
        HistoryDatabase current = database;
        database = null;
        if (current != null) {
            current.close();
        }
    }

    /** The open database, or null if it is not available. */
    public static HistoryDatabase database() {
        return database;
    }

    /** Logs "player verb target at x y z in dimension" to the console and saves it in the history. */
    public static void log(Player player, Action action, String target, Level level, BlockPos pos) {
        Iseeitall.LOGGER.info("{} {} {} at {} in {}", player.getName().getString(), action.verb(),
                target == null ? "" : target, pos.toShortString(), level.dimension().identifier());
        save(player.getUUID(), player.getName().getString(), action, target, null, level, pos);
    }

    /** Saves an event in the history without writing to the console. */
    public static void save(UUID playerUuid, String playerName, Action action, String target, Integer amount, Level level, BlockPos pos) {
        HistoryDatabase current = database;
        if (current == null || !ModConfig.get(ModConfig.SAVE_HISTORY)) {
            return;
        }
        current.record(new HistoryEvent(System.currentTimeMillis(), playerUuid, playerName, action, target, amount,
                level.dimension().identifier().toString(), pos.getX(), pos.getY(), pos.getZ()));
    }
}
