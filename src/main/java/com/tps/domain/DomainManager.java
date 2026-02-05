package com.tps.domain;

import com.tps.budget.CircuitBreaker;
import com.tps.dirty.RegionKey;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class DomainManager {
    private static final EntityType ITEM_ENTITY_TYPE = itemEntityType();

    private static EntityType itemEntityType() {
        try {
            return EntityType.valueOf("ITEM");
        } catch (IllegalArgumentException e) {
            return EntityType.valueOf("DROPPED_ITEM");
        }
    }

    private final int fullFidelityRadius;
    private final int softFidelityRadius;
    private final List<Player> players = new ArrayList<>();
    private ActiveMobCounter activeMobCounter;
    private int maxActiveMobsNearPlayers;
    private ProximityGrid proximityGrid;
    private CircuitBreaker circuitBreaker;

    public DomainManager(int fullFidelityRadius, int softFidelityRadius) {
        this.fullFidelityRadius = fullFidelityRadius;
        this.softFidelityRadius = softFidelityRadius;
    }

    public void setActiveMobCounter(ActiveMobCounter counter) {
        this.activeMobCounter = counter;
    }

    public void setMaxActiveMobsNearPlayers(int max) {
        this.maxActiveMobsNearPlayers = Math.max(0, max);
    }

    public void setProximityGrid(ProximityGrid grid) {
        this.proximityGrid = grid;
    }

    public void setCircuitBreaker(CircuitBreaker circuitBreaker) {
        this.circuitBreaker = circuitBreaker;
    }

    public void updatePlayers(java.util.List<? extends Player> onlinePlayers) {
        players.clear();
        players.addAll(onlinePlayers);
        if (proximityGrid != null) {
            proximityGrid.refresh(onlinePlayers);
        }
    }

    public Domain classify(Entity entity) {
        if (isNearPlayer(entity.getLocation(), fullFidelityRadius)) {
            return applyMobCap(entity, Domain.VANILLA);
        }
        if (isNearPlayer(entity.getLocation(), softFidelityRadius)) {
            return applyMobCap(entity, Domain.VANILLA);
        }
        if (entity.getType() == ITEM_ENTITY_TYPE) {
            return Domain.AGGREGATE;
        }
        return Domain.SLEEP;
    }

    private Domain applyMobCap(Entity entity, Domain wouldBe) {
        if (wouldBe != Domain.VANILLA || entity.getType() == ITEM_ENTITY_TYPE) {
            return wouldBe;
        }
        CircuitBreaker.State state = CircuitBreaker.State.NORMAL;
        if (circuitBreaker != null) {
            RegionKey key = RegionKey.fromLocation(entity.getLocation());
            state = circuitBreaker.getState(key);
            // In EMERGENCY, this region is overloaded: force mobs to SLEEP and
            // rely on interact-to-wake plus future reclassification when load drops.
            if (state == CircuitBreaker.State.EMERGENCY) {
                return Domain.SLEEP;
            }
        }
        if (maxActiveMobsNearPlayers <= 0 || activeMobCounter == null) {
            return Domain.VANILLA;
        }
        int effectiveCap = maxActiveMobsNearPlayers;
        // In DEGRADED state, make this region "lower priority" for active mobs by
        // tightening the effective cap. This pushes more mobs into SLEEP under
        // crowding without changing the global configuration value.
        if (state == CircuitBreaker.State.DEGRADED) {
            effectiveCap = Math.max(1, maxActiveMobsNearPlayers / 2);
        }
        if (activeMobCounter.getTotal() >= effectiveCap) {
            return Domain.SLEEP;
        }
        return Domain.VANILLA;
    }

    private boolean isNearPlayer(Location location, int radius) {
        if (proximityGrid != null) {
            return proximityGrid.isNear(location, radius);
        }
        int radiusSq = radius * radius;
        for (Player player : players) {
            if (player.getWorld() != location.getWorld()) {
                continue;
            }
            if (player.getLocation().distanceSquared(location) <= radiusSq) {
                return true;
            }
        }
        return false;
    }

    public boolean isNearFullFidelity(Location location) {
        return isNearPlayer(location, fullFidelityRadius);
    }
}
