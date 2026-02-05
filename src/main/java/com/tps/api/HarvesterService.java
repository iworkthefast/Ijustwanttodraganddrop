package com.tps.api;

import org.bukkit.Location;

/**
 * Plugin API for outcome-based harvester (Section 14.1).
 */
public interface HarvesterService {

    /**
     * Register a harvester region (origin block). Returns a harvester ID.
     */
    String registerHarvester(Location regionOrigin);

    /**
     * Trigger harvest at the given harvester (outcome-based, no piston movement).
     */
    void triggerHarvest(String harvesterId);

    /**
     * Set where harvested drops are sent (virtual drop site / collector).
     */
    void setOutputCollector(String harvesterId, Location collectorLocation);
}
