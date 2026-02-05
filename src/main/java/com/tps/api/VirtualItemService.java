package com.tps.api;

import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;

/**
 * Plugin API for item virtualization (Section 14.1).
 */
public interface VirtualItemService {

    /**
     * Add a virtual drop at the given site; no physical entity is spawned.
     */
    void addVirtualDrop(Location siteKey, ItemStack itemStack);

    /**
     * Materialize up to maxStacks stacks from the virtual accumulator at the site.
     * Returns the number of items materialized (spawned as physical entities).
     */
    int materialize(Location siteKey, int maxStacks);

    /**
     * Attempt to deposit virtual items at this site into a collector (e.g. hopper/chest).
     * Returns the number of items deposited.
     */
    int depositToCollector(Location siteKey);
}
