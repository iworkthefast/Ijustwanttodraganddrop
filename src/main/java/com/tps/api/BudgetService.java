package com.tps.api;

import com.tps.budget.BudgetType;
import com.tps.dirty.RegionKey;

/**
 * Plugin API for budget and circuit breaker state (Section 14.1).
 */
public interface BudgetService {

    /**
     * Request budget for the region. Returns true if allowed, false if over budget.
     */
    boolean request(RegionKey regionKey, BudgetType budgetType, int amount);

    /**
     * Get current circuit breaker / region state (e.g. NORMAL, DEGRADED, EMERGENCY).
     */
    com.tps.budget.CircuitBreaker.State getRegionState(RegionKey regionKey);
}
