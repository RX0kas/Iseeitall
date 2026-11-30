package fr.ninjagoku4560.iseeitall.history;

import java.util.List;

/** One page of lookup results, newest first. */
public record HistoryPage(List<HistoryEvent> events, int total, int page) {
    public int pageCount() {
        return Math.max(1, (total + HistoryQuery.PAGE_SIZE - 1) / HistoryQuery.PAGE_SIZE);
    }
}
