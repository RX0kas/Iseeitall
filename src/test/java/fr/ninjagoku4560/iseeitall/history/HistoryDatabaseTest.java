package fr.ninjagoku4560.iseeitall.history;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class HistoryDatabaseTest {
    private static final String OVERWORLD = "minecraft:overworld";
    private static final String NETHER = "minecraft:the_nether";

    @TempDir
    Path folder;

    private HistoryDatabase database;

    @BeforeEach
    void open() throws Exception {
        database = HistoryDatabase.open(folder.resolve("history.db"));
    }

    @AfterEach
    void close() {
        database.close();
    }

    private static HistoryEvent event(long time, String player, Action action, String dimension, int x, int y, int z) {
        return new HistoryEvent(time, UUID.nameUUIDFromBytes(player.getBytes()), player, action, "minecraft:stone", null, dimension, x, y, z);
    }

    @Test
    void findsPlayerEventsCaseInsensitiveNewestFirst() throws Exception {
        database.record(event(1000, "Steve", Action.BREAK, OVERWORLD, 0, 64, 0));
        database.record(event(2000, "Steve", Action.HIT, OVERWORLD, 0, 64, 0));
        database.record(event(3000, "Alex", Action.BREAK, OVERWORLD, 0, 64, 0));

        HistoryPage page = database.query(HistoryQuery.player("steve", 0)).get();

        assertEquals(2, page.total());
        assertEquals(Action.HIT, page.events().get(0).action());
        assertEquals(Action.BREAK, page.events().get(1).action());
        assertEquals("Steve", page.events().get(0).playerName());
    }

    @Test
    void filtersByTime() throws Exception {
        database.record(event(1000, "Steve", Action.BREAK, OVERWORLD, 0, 64, 0));
        database.record(event(5000, "Steve", Action.BREAK, OVERWORLD, 0, 64, 0));

        assertEquals(1, database.query(HistoryQuery.player("Steve", 5000)).get().total());
    }

    @Test
    void filtersByAreaAndDimension() throws Exception {
        database.record(event(1000, "Steve", Action.BREAK, OVERWORLD, 10, 64, 10));  // exact block
        database.record(event(1000, "Steve", Action.BREAK, OVERWORLD, 13, 60, 7));   // inside radius 5
        database.record(event(1000, "Steve", Action.BREAK, OVERWORLD, 16, 64, 10));  // outside radius 5
        database.record(event(1000, "Steve", Action.BREAK, NETHER, 10, 64, 10));     // other dimension

        BlockPos center = new BlockPos(10, 64, 10);
        assertEquals(1, database.query(HistoryQuery.area(OVERWORLD, center, 0, 0)).get().total());
        assertEquals(2, database.query(HistoryQuery.area(OVERWORLD, center, 5, 0)).get().total());
        assertEquals(1, database.query(HistoryQuery.area(NETHER, center, 5, 0)).get().total());
    }

    @Test
    void paginates() throws Exception {
        for (int i = 0; i < 25; i++) {
            database.record(event(i, "Steve", Action.BREAK, OVERWORLD, 0, 64, 0));
        }

        HistoryPage first = database.query(HistoryQuery.player("Steve", 0)).get();
        HistoryPage last = database.query(HistoryQuery.player("Steve", 0).withPage(3)).get();
        HistoryPage beyond = database.query(HistoryQuery.player("Steve", 0).withPage(4)).get();

        assertEquals(25, first.total());
        assertEquals(3, first.pageCount());
        assertEquals(HistoryQuery.PAGE_SIZE, first.events().size());
        assertEquals(24, first.events().get(0).time());
        assertEquals(5, last.events().size());
        assertEquals(0, last.events().get(4).time());
        assertEquals(0, beyond.events().size());
    }

    @Test
    void storesNullableFieldsAndKeepsDataAfterReopen() throws Exception {
        database.record(new HistoryEvent(1000, null, "Steve", Action.CONTAINER_TAKE, "minecraft:diamond", 5, OVERWORLD, 1, 2, 3));
        database.record(new HistoryEvent(2000, UUID.randomUUID(), "Steve", Action.SLEEP_START, null, null, OVERWORLD, 1, 2, 3));
        database.close(); // must flush the queue

        database = HistoryDatabase.open(folder.resolve("history.db"));
        HistoryPage page = database.query(HistoryQuery.player("Steve", 0)).get();

        assertEquals(2, page.total());
        HistoryEvent sleep = page.events().get(0);
        HistoryEvent take = page.events().get(1);
        assertNull(sleep.target());
        assertNull(sleep.amount());
        assertNull(take.playerUuid());
        assertEquals(5, take.amount());
        assertEquals("minecraft:diamond", take.target());
    }

    private static HistoryEvent broke(long time, String player, String block, int x, int y, int z) {
        return new HistoryEvent(time, null, player, Action.BREAK, block, null, OVERWORLD, x, y, z);
    }

    @Test
    void miningSummaryGroupsByPlayerWithOres() throws Exception {
        for (int i = 0; i < 30; i++) {
            database.record(broke(1000 + i, "Steve", "minecraft:stone", i, 12, 0));
        }
        database.record(broke(2000, "Steve", "minecraft:deepslate_diamond_ore", 5, 12, 1));
        database.record(broke(2001, "Steve", "minecraft:deepslate_diamond_ore", 6, 12, 1));
        database.record(broke(2002, "Steve", "minecraft:ancient_debris", 7, 12, 1));
        database.record(broke(3000, "Alex", "minecraft:stone", 1, 12, 0));
        database.record(broke(3001, "Alex", "minecraft:redstone", 1, 13, 0));  // not an ore block
        database.record(broke(3002, "Alex", "minecraft:stone", 50, 12, 0));    // outside the area
        database.record(event(3003, "Alex", Action.HIT, OVERWORLD, 1, 12, 0)); // not a break

        HistoryQuery area = HistoryQuery.area(OVERWORLD, new BlockPos(10, 12, 0), 20, 0);
        List<MiningSummary> summaries = database.miningSummary(area).get();

        assertEquals(2, summaries.size());
        MiningSummary steve = summaries.get(0);
        assertEquals("Steve", steve.playerName());
        assertEquals(33, steve.blocks());
        assertEquals(2002, steve.lastTime());
        assertEquals(Map.of("minecraft:deepslate_diamond_ore", 2, "minecraft:ancient_debris", 1), steve.ores());
        assertEquals("minecraft:deepslate_diamond_ore", steve.ores().keySet().iterator().next()); // most first

        MiningSummary alex = summaries.get(1);
        assertEquals(2, alex.blocks());
        assertEquals(Map.of(), alex.ores());
    }

    @Test
    void filtersByActionAndPlayerInArea() throws Exception {
        database.record(broke(1000, "Steve", "minecraft:stone", 0, 12, 0));
        database.record(broke(1001, "Alex", "minecraft:stone", 0, 12, 0));
        database.record(event(1002, "Steve", Action.HIT, OVERWORLD, 0, 12, 0));

        HistoryQuery query = HistoryQuery.area(OVERWORLD, new BlockPos(0, 12, 0), 5, 0)
                .withAction(Action.BREAK).withPlayer("steve");
        HistoryPage page = database.query(query).get();

        assertEquals(1, page.total());
        assertEquals(Action.BREAK, page.events().get(0).action());
    }
}
