package com.tps.api;

import java.util.Map;

/**
 * Plugin API for observability (Section 14.1, FR-7).
 */
public interface MetricsService {

    /**
     * Get current counters (virtual items, queue depth, applied updates, circuit states, etc.).
     */
    Map<String, Object> getCounters();

    /**
     * Dump a human-readable snapshot of current state.
     */
    String dumpSnapshot();

    /**
     * Export metrics snapshot to a file. Returns the path written, or null on failure.
     */
    String exportToFile(String path);
}
