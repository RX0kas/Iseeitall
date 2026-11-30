package fr.ninjagoku4560.iseeitall.history;

import java.util.UUID;

/**
 * One row of the history.
 *
 * @param playerUuid may be null when only the name is known (steal detection)
 * @param target     block, item or entity id (e.g. "minecraft:chest"), or null
 * @param amount     item count for container events, otherwise null
 */
public record HistoryEvent(long time, UUID playerUuid, String playerName, Action action, String target, Integer amount,
                           String dimension, int x, int y, int z) {
}
