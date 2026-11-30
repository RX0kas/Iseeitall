package fr.ninjagoku4560.iseeitall.history;

import java.util.Map;

/**
 * Blocks broken by one player in an area.
 *
 * @param ores ore id -> count, highest first (diamond ore, ancient debris...)
 */
public record MiningSummary(String playerName, int blocks, long lastTime, Map<String, Integer> ores) {
}
