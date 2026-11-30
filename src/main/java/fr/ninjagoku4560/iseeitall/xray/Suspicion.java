package fr.ninjagoku4560.iseeitall.xray;

import java.util.Map;

/**
 * Why a player looks suspicious.
 *
 * @param veinsByOre     ore -> veins found in the window (e.g. diamond -> 4)
 * @param blocksBroken   all blocks broken in the window
 * @param durationMillis time between the oldest counted break and now
 */
public record Suspicion(Map<String, Integer> veinsByOre, int blocksBroken, long durationMillis) {
    public int veins() {
        return veinsByOre.values().stream().mapToInt(Integer::intValue).sum();
    }

    public int blocksPerVein() {
        return blocksBroken / Math.max(1, veins());
    }
}
