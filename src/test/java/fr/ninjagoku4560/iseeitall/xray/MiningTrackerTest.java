package fr.ninjagoku4560.iseeitall.xray;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MiningTrackerTest {
    private static final long MINUTE = 60_000L;
    /** 30 min window, alert at 4 veins with 50 blocks or less per vein, 10 min cooldown. */
    private static final XraySettings SETTINGS = new XraySettings(30 * MINUTE, 4, 50, 10 * MINUTE);

    private final MiningTracker tracker = new MiningTracker();
    private long now = 1_000_000L;
    private int x;

    /** Digs a straight tunnel of stone. */
    private void digStone(int blocks) {
        for (int i = 0; i < blocks; i++) {
            now += 500;
            assertTrue(tracker.recordBreak(now, null, new BlockPos(x++, -58, 0), SETTINGS).isEmpty());
        }
    }

    private Optional<Suspicion> mineOre(String ore, BlockPos pos) {
        now += 500;
        return tracker.recordBreak(now, ore, pos, SETTINGS);
    }

    /** Mines a vein of the given size next to the tunnel, returns the result of the last block. */
    private Optional<Suspicion> mineVein(String ore, int size) {
        Optional<Suspicion> result = Optional.empty();
        for (int i = 0; i < size; i++) {
            Optional<Suspicion> current = mineOre(ore, new BlockPos(x, -58, 1 + i));
            if (current.isPresent()) {
                result = current;
            }
        }
        return result;
    }

    @Test
    void alertsWhenDiggingStraightToVeins() {
        for (int vein = 1; vein <= 3; vein++) {
            digStone(10);
            assertTrue(mineVein("diamond", 4).isEmpty(), "no alert before the 4th vein");
        }
        digStone(10);
        Suspicion suspicion = mineVein("diamond", 4).orElseThrow();

        assertEquals(4, suspicion.veins());
        assertEquals(Map.of("diamond", 4), suspicion.veinsByOre());
        assertEquals(53, suspicion.blocksBroken()); // 40 stone + 12 ores + first block of the 4th vein
        assertEquals(13, suspicion.blocksPerVein());
    }

    @Test
    void noAlertForNormalStripMining() {
        for (int vein = 1; vein <= 6; vein++) {
            digStone(300);
            assertTrue(mineVein("diamond", 4).isEmpty());
        }
    }

    @Test
    void aBigVeinCountsOnce() {
        digStone(5);
        for (int i = 0; i < 12; i++) {
            assertTrue(mineOre("diamond", new BlockPos(0, -58 + i % 3, i / 3)).isEmpty());
        }
        digStone(5);
        assertTrue(mineVein("diamond", 1).isEmpty());
        digStone(5);
        assertTrue(mineVein("diamond", 1).isEmpty()); // only 3 veins so far
        digStone(5);
        assertEquals(4, mineVein("diamond", 1).orElseThrow().veins());
    }

    @Test
    void differentOresNextToEachOtherAreDifferentVeins() {
        mineOre("diamond", new BlockPos(0, 0, 0));
        mineOre("emerald", new BlockPos(1, 0, 0));
        mineOre("ancient_debris", new BlockPos(0, 1, 0));
        Suspicion suspicion = mineOre("diamond", new BlockPos(50, 0, 0)).orElseThrow();

        assertEquals(Map.of("ancient_debris", 1, "diamond", 2, "emerald", 1), suspicion.veinsByOre());
    }

    @Test
    void waitsForTheCooldownBeforeAlertingAgain() {
        for (int vein = 1; vein <= 4; vein++) {
            digStone(5);
            mineVein("diamond", 1);
        }
        digStone(5);
        assertTrue(mineVein("diamond", 1).isEmpty(), "5th vein is inside the cooldown");

        now += 10 * MINUTE;
        digStone(5);
        assertTrue(mineVein("diamond", 1).isPresent(), "alerts again after the cooldown");
    }

    @Test
    void forgetsVeinsOutsideTheWindow() {
        for (int vein = 1; vein <= 3; vein++) {
            digStone(5);
            mineVein("diamond", 1);
        }
        now += 31 * MINUTE;
        digStone(5);
        assertTrue(mineVein("diamond", 1).isEmpty(), "the 3 old veins expired");
        assertFalse(tracker.isEmpty(now, SETTINGS));

        now += 31 * MINUTE;
        assertTrue(tracker.isEmpty(now, SETTINGS));
    }
}
