package fr.ninjagoku4560.iseeitall.xray;

import net.minecraft.core.BlockPos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Recent mining of one player, used to spot X-ray: many rare ore veins with very few blocks broken
 * between them means the player digs straight to ores they cannot see.
 * <p>
 * Ores next to each other (distance 2 or less) of the same kind count as one vein, so mining a
 * vein of 8 diamonds counts once. Not thread-safe: only used from the server thread.
 */
public final class MiningTracker {
    private static final int VEIN_DISTANCE = 2;

    private final ArrayDeque<Long> breakTimes = new ArrayDeque<>();
    private final List<Vein> veins = new ArrayList<>();
    /** Time of the last alert, or null if there was none. */
    private Long lastAlert;

    private static final class Vein {
        final String ore;
        final List<BlockPos> blocks = new ArrayList<>();
        long lastTime;

        Vein(String ore) {
            this.ore = ore;
        }

        boolean contains(String otherOre, BlockPos pos) {
            if (!ore.equals(otherOre)) {
                return false;
            }
            for (BlockPos block : blocks) {
                if (block.distChessboard(pos) <= VEIN_DISTANCE) {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * Records a broken block.
     *
     * @param ore the rare ore kind (e.g. "diamond"), or null for any other block
     * @return a suspicion when this break makes the player cross the thresholds (at most once per cooldown)
     */
    public Optional<Suspicion> recordBreak(long now, String ore, BlockPos pos, XraySettings settings) {
        prune(now - settings.windowMillis());
        breakTimes.addLast(now);
        if (ore == null) {
            return Optional.empty();
        }

        for (Vein vein : veins) {
            if (vein.contains(ore, pos)) {
                // Same vein: no new information
                vein.blocks.add(pos.immutable());
                vein.lastTime = now;
                return Optional.empty();
            }
        }
        Vein vein = new Vein(ore);
        vein.blocks.add(pos.immutable());
        vein.lastTime = now;
        veins.add(vein);

        Suspicion suspicion = snapshot(now);
        boolean suspicious = suspicion.veins() >= settings.alertVeins()
                && suspicion.blocksPerVein() <= settings.maxBlocksPerVein()
                && (lastAlert == null || now - lastAlert >= settings.cooldownMillis());
        if (!suspicious) {
            return Optional.empty();
        }
        lastAlert = now;
        return Optional.of(suspicion);
    }

    /** True when nothing recent is left, so the tracker can be forgotten. */
    public boolean isEmpty(long now, XraySettings settings) {
        prune(now - settings.windowMillis());
        return breakTimes.isEmpty() && veins.isEmpty();
    }

    private void prune(long cutoff) {
        while (!breakTimes.isEmpty() && breakTimes.peekFirst() < cutoff) {
            breakTimes.removeFirst();
        }
        for (Iterator<Vein> iterator = veins.iterator(); iterator.hasNext(); ) {
            if (iterator.next().lastTime < cutoff) {
                iterator.remove();
            }
        }
    }

    private Suspicion snapshot(long now) {
        Map<String, Integer> veinsByOre = new TreeMap<>();
        for (Vein vein : veins) {
            veinsByOre.merge(vein.ore, 1, Integer::sum);
        }
        long oldest = breakTimes.isEmpty() ? now : breakTimes.peekFirst();
        return new Suspicion(veinsByOre, breakTimes.size(), now - oldest);
    }
}
