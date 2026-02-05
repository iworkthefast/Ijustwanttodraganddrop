package com.tps.api;

import com.tps.lanes.LaneKey;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;

/**
 * Plugin API for lane/pathway operations (Section 14.1).
 */
public interface LaneServiceApi {

    /**
     * Check if the entity's location is inside a certified lane.
     */
    boolean isInLane(Entity entity);

    /**
     * Try to put the entity (e.g. item) onto a lane; returns true if accepted.
     */
    boolean tryEnterLane(Entity entity);

    /**
     * Route a virtual item packet along the lane from the given location.
     */
    void routePacket(LaneKey laneId, ItemStack packet, Location from);
}
