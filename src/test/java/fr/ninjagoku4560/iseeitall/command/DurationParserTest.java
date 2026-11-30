package fr.ninjagoku4560.iseeitall.command;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DurationParserTest {
    @Test
    void parsesSingleUnits() {
        assertEquals(30_000L, DurationParser.parseMillis("30s"));
        assertEquals(15 * 60_000L, DurationParser.parseMillis("15m"));
        assertEquals(2 * 3_600_000L, DurationParser.parseMillis("2h"));
        assertEquals(7 * 86_400_000L, DurationParser.parseMillis("7d"));
        assertEquals(604_800_000L, DurationParser.parseMillis("1w"));
    }

    @Test
    void parsesCombinedUnitsCaseInsensitive() {
        assertEquals(86_400_000L + 12 * 3_600_000L, DurationParser.parseMillis("1d12H"));
    }

    @Test
    void rejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> DurationParser.parseMillis("abc"));
        assertThrows(IllegalArgumentException.class, () -> DurationParser.parseMillis("2"));
        assertThrows(IllegalArgumentException.class, () -> DurationParser.parseMillis("h2"));
        assertThrows(IllegalArgumentException.class, () -> DurationParser.parseMillis(""));
    }

    @Test
    void rejectsOverflow() {
        assertThrows(ArithmeticException.class, () -> DurationParser.parseMillis("99999999999999w"));
    }

    @Test
    void formatsAgo() {
        assertEquals("45s", DurationParser.formatAgo(45_000));
        assertEquals("12m", DurationParser.formatAgo(12 * 60_000));
        assertEquals("3h", DurationParser.formatAgo(3 * 3_600_000));
        assertEquals("5d", DurationParser.formatAgo(5 * 86_400_000L));
        assertEquals("0s", DurationParser.formatAgo(-5));
    }
}
