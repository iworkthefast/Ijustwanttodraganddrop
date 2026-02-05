package com.tps.budget;

import com.tps.dirty.RegionKey;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

public class BudgetManager {
    private final Map<RegionKey, EnumMap<BudgetType, Integer>> budgets = new HashMap<>();
    private final Map<BudgetType, Integer> defaults = new EnumMap<>(BudgetType.class);
    private final Map<BudgetType, Integer> globalUsage = new EnumMap<>(BudgetType.class);

    public void setDefault(BudgetType type, int amount) {
        defaults.put(type, amount);
    }

    public int getDefault(BudgetType type) {
        return defaults.getOrDefault(type, 0);
    }

    /** Maximum ProposedUpdates to drain per tick (commit storm cap). */
    public int getDefaultCommitLimit() {
        return getDefault(BudgetType.COMMIT);
    }

    public void reset() {
        budgets.clear();
        globalUsage.clear();
    }

    public int getUsageGlobal(BudgetType type) {
        return globalUsage.getOrDefault(type, 0);
    }

    public int getLimitGlobal(BudgetType type) {
        return defaults.getOrDefault(type, 0);
    }

    public int getUsage(RegionKey key, BudgetType type) {
        EnumMap<BudgetType, Integer> region = budgets.get(key);
        return region == null ? 0 : region.getOrDefault(type, 0);
    }

    public int getLimit(RegionKey key, BudgetType type) {
        return defaults.getOrDefault(type, 0);
    }

    public boolean request(RegionKey key, BudgetType type, int amount) {
        EnumMap<BudgetType, Integer> region = budgets.computeIfAbsent(key, k -> new EnumMap<>(BudgetType.class));
        int used = region.getOrDefault(type, 0);
        int limit = defaults.getOrDefault(type, 0);
        if (used + amount > limit) {
            return false;
        }
        region.put(type, used + amount);
        return true;
    }

    public boolean requestGlobal(BudgetType type, int amount) {
        int used = globalUsage.getOrDefault(type, 0);
        int limit = defaults.getOrDefault(type, 0);
        if (used + amount > limit) {
            return false;
        }
        globalUsage.put(type, used + amount);
        return true;
    }
}
