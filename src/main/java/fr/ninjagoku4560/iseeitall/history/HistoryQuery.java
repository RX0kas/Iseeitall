package fr.ninjagoku4560.iseeitall.history;

import net.minecraft.core.BlockPos;

/**
 * Filters for a lookup. Every filter is optional.
 *
 * @param playerName player to look for (case-insensitive), or null for everyone
 * @param action     only this kind of event, or null for all
 * @param dimension  dimension of the area, or null for no area filter
 * @param center     center of the area (used with dimension)
 * @param radius     half size of the cube around center, 0 means exactly that block
 * @param since      only events at or after this epoch millis, 0 for no limit
 * @param page       page number, starting at 1
 */
public record HistoryQuery(String playerName, Action action, String dimension, BlockPos center, int radius, long since, int page) {
    public static final int PAGE_SIZE = 10;

    public static HistoryQuery player(String playerName, long since) {
        return new HistoryQuery(playerName, null, null, null, 0, since, 1);
    }

    public static HistoryQuery area(String dimension, BlockPos center, int radius, long since) {
        return new HistoryQuery(null, null, dimension, center, radius, since, 1);
    }

    public HistoryQuery withPlayer(String newPlayerName) {
        return new HistoryQuery(newPlayerName, action, dimension, center, radius, since, page);
    }

    public HistoryQuery withAction(Action newAction) {
        return new HistoryQuery(playerName, newAction, dimension, center, radius, since, page);
    }

    public HistoryQuery withPage(int newPage) {
        return new HistoryQuery(playerName, action, dimension, center, radius, since, newPage);
    }
}
