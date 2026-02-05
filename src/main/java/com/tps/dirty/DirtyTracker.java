package com.tps.dirty;

import org.bukkit.Location;

import java.util.HashMap;
import java.util.Map;

public class DirtyTracker {
    private final Map<RegionKey, Long> dirtyBlocks = new HashMap<>();
    private final Map<RegionKey, Long> dirtyTopology = new HashMap<>();

    public void markBlockDirty(Location location) {
        RegionKey key = RegionKey.fromLocation(location);
        dirtyBlocks.put(key, dirtyBlocks.getOrDefault(key, 0L) + 1);
    }

    public void markTopologyDirty(Location location) {
        RegionKey key = RegionKey.fromLocation(location);
        dirtyTopology.put(key, dirtyTopology.getOrDefault(key, 0L) + 1);
    }

    public long getBlockDirtyVersion(RegionKey key) {
        return dirtyBlocks.getOrDefault(key, 0L);
    }

    public long getTopologyDirtyVersion(RegionKey key) {
        return dirtyTopology.getOrDefault(key, 0L);
    }
}
