package com.tps.budget;

import com.tps.dirty.RegionKey;

import java.util.LinkedHashMap;
import java.util.Map;

public class CircuitBreaker {
    private static final int MAX_REGION_STATES = 20_000;

    public enum State {
        NORMAL,
        DEGRADED,
        EMERGENCY
    }

    private final Map<RegionKey, State> states = new LinkedHashMap<RegionKey, State>(128, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<RegionKey, State> eldest) {
            return size() > MAX_REGION_STATES;
        }
    };
    private int softItemCap;
    private int hardItemCap;
    private double degradedVisibleFactor = 0.5;
    private int emergencyVisibleStacks = 1;

    public CircuitBreaker(int softItemCap, int hardItemCap) {
        this.softItemCap = softItemCap;
        this.hardItemCap = hardItemCap;
    }

    public void setCaps(int soft, int hard) {
        this.softItemCap = soft;
        this.hardItemCap = hard;
    }

    public void setDegradedVisibleFactor(double factor) {
        this.degradedVisibleFactor = Math.max(0.1, Math.min(1.0, factor));
    }

    public void setEmergencyVisibleStacks(int stacks) {
        this.emergencyVisibleStacks = Math.max(0, stacks);
    }

    public State getState(RegionKey key) {
        return states.getOrDefault(key, State.NORMAL);
    }

    public void updateState(RegionKey key, int itemCount) {
        if (itemCount >= hardItemCap) {
            states.put(key, State.EMERGENCY);
        } else if (itemCount >= softItemCap) {
            states.put(key, State.DEGRADED);
        } else {
            states.put(key, State.NORMAL);
        }
    }

    public int getVisibleStacksLimit(RegionKey key, int base) {
        State state = getState(key);
        if (state == State.EMERGENCY) {
            return Math.min(base, emergencyVisibleStacks);
        }
        if (state == State.DEGRADED) {
            return Math.max(1, (int) Math.ceil(base * degradedVisibleFactor));
        }
        return base;
    }

    public int countState(State state) {
        int count = 0;
        for (State value : states.values()) {
            if (value == state) {
                count++;
            }
        }
        return count;
    }
}
