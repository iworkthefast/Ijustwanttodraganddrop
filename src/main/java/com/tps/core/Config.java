package com.tps.core;

import com.tps.items.DropSiteKey;
import org.bukkit.configuration.file.FileConfiguration;

public class Config {
    private final FileConfiguration config;

    public Config(FileConfiguration config) {
        this.config = config;
    }

    public int getFullFidelityRadius() {
        return config.getInt("proximity.full_fidelity_radius_blocks", 48);
    }

    public int getSoftFidelityRadius() {
        return config.getInt("proximity.soft_fidelity_radius_blocks", 96);
    }

    public int transitionScanPerTick() {
        return config.getInt("proximity.transition_scan_per_tick", 200);
    }

    /** Total VANILLA mobs near any player; 0 = no cap. Rest stay SLEEP; player interact wakes one. */
    public int maxActiveMobsNearPlayers() {
        return config.getInt("proximity.max_active_mobs_near_players", 300);
    }

    public boolean itemsEnabled() {
        return config.getBoolean("items.enabled", true);
    }

    public int itemsSoftCap() {
        return config.getInt("items.section_soft_cap", 200);
    }

    public int itemsHardCap() {
        return config.getInt("items.section_hard_cap", 400);
    }

    public int itemsMaxVisibleStacks() {
        return config.getInt("items.max_visible_stacks_per_site", 4);
    }

    public int itemsMaxVisiblePerSection() {
        return config.getInt("items.max_visible_entities_per_section", 16);
    }

    public int itemsDripFeedRate() {
        return config.getInt("items.drip_feed_rate_items_per_tick", 128);
    }

    /** Max drop sites to process per tick to avoid blocking the server thread. */
    public int itemsMaxSitesPerTick() {
        return config.getInt("items.max_sites_per_tick", 8);
    }

    public int itemsPersistIntervalSeconds() {
        return config.getInt("items.persist_interval_seconds", 60);
    }

    public int budgetTrace() {
        return config.getInt("budgets.trace_per_section_per_tick", 200);
    }

    public int budgetCollision() {
        return config.getInt("budgets.collision_per_section_per_tick", 200);
    }

    public int budgetAI() {
        return config.getInt("budgets.ai_per_section_per_tick", 100);
    }

    public int budgetPath() {
        return config.getInt("budgets.path_per_section_per_tick", 100);
    }

    public int budgetCommit() {
        return config.getInt("budgets.commit_updates_per_tick", 5000);
    }

    public int budgetCommitPerSection() {
        return config.getInt("budgets.commit_updates_per_section_per_tick", 500);
    }

    public int budgetVisibleItems() {
        return config.getInt("budgets.visible_item_entities_per_section", 16);
    }

    public double circuitDegradedVisibleFactor() {
        return config.getDouble("circuit_breaker.degraded_visible_factor", 0.5);
    }

    public int circuitEmergencyVisibleStacks() {
        return config.getInt("circuit_breaker.emergency_visible_stacks", 1);
    }

    public boolean harvestEnabled() {
        return config.getBoolean("harvest.enabled", true);
    }

    public int harvestMaxBlocks() {
        return config.getInt("harvest.max_blocks_per_trigger", 500);
    }

    public int harvestRadius() {
        return config.getInt("harvest.radius_blocks", 6);
    }

    public org.bukkit.Material harvestToolMaterial() {
        String value = config.getString("harvest.tool_material", "DIAMOND_HOE");
        org.bukkit.Material material = org.bukkit.Material.matchMaterial(value);
        return material == null ? org.bukkit.Material.AIR : material;
    }

    public int metricsInterval() {
        return config.getInt("metrics.log_interval_seconds", 10);
    }

    public boolean lanesEnabled() {
        return config.getBoolean("lanes.enabled", true);
    }

    public int laneScanRadius() {
        return config.getInt("lanes.scan_radius_blocks", 1);
    }

    public int laneMaxLength() {
        return config.getInt("lanes.max_length_blocks", 128);
    }

    public double laneSpeedBlocksPerTick() {
        return config.getDouble("lanes.speed_blocks_per_tick", 0.4);
    }

    public int laneOccupancySpacingTicks() {
        return config.getInt("lanes.occupancy_spacing_ticks", 5);
    }

    public boolean laneAllowJunctions() {
        return config.getBoolean("lanes.allow_junctions", true);
    }

    public String laneJunctionRouting() {
        return config.getString("lanes.junction_routing", "STRAIGHT_FIRST");
    }

    public boolean ballisticEnabled() {
        return config.getBoolean("ballistic.enabled", true);
    }

    public int ballisticMaxHorizonTicks() {
        return config.getInt("ballistic.max_horizon_ticks", 120);
    }

    public double ballisticGravityPerTick() {
        return config.getDouble("ballistic.gravity_per_tick", 0.05);
    }

    public boolean ballisticUseRayTrace() {
        return config.getBoolean("ballistic.use_raytrace", true);
    }

    public double ballisticDamageMultiplier() {
        return config.getDouble("ballistic.collision_damage_multiplier", 1.0);
    }

    public int plannerWorkerThreads() {
        return config.getInt("planner.worker_threads", 2);
    }

    public boolean sleepEnabled() {
        return config.getBoolean("sleep.enabled", true);
    }

    public int sleepCheckIntervalTicks() {
        return config.getInt("sleep.check_interval_ticks", 40);
    }

    public java.util.Set<String> sleepExcludedEntities() {
        return new java.util.HashSet<>(config.getStringList("sleep.exclude_entities"));
    }

    public DropSiteKey.Granularity siteGranularity() {
        String value = config.getString("virtual_items.site_key_granularity", "BLOCK");
        try {
            return DropSiteKey.Granularity.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return DropSiteKey.Granularity.BLOCK;
        }
    }

    public int safetyEmergencyFreezeRadiusSections() {
        return config.getInt("safety.emergency_freeze_radius_sections", 0);
    }

    public java.util.List<String> safetyAutoCleanupPolicies() {
        return config.getStringList("safety.auto_cleanup_policies");
    }

    public String harvestReplantMode() {
        return config.getString("harvest.replant_mode", "REPLANT");
    }
}
