package com.tps.domain;

/**
 * Tracks the total number of mobs (non-Item) in VANILLA domain.
 * Used to cap total active mobs near players (proximity.max_active_mobs_near_players).
 */
public class ActiveMobCounter {
    private int total;

    public int getTotal() {
        return total;
    }

    public void increment() {
        total++;
    }

    public void decrement() {
        if (total > 0) {
            total--;
        }
    }
}
