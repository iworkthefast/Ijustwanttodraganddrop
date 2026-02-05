package com.tps.core;

import com.tps.dirty.RegionKey;

public class DirtyDependency {
    private final RegionKey regionKey;
    private final long blockVersion;
    private final long topologyVersion;

    public DirtyDependency(RegionKey regionKey, long blockVersion, long topologyVersion) {
        this.regionKey = regionKey;
        this.blockVersion = blockVersion;
        this.topologyVersion = topologyVersion;
    }

    public RegionKey getRegionKey() {
        return regionKey;
    }

    public long getBlockVersion() {
        return blockVersion;
    }

    public long getTopologyVersion() {
        return topologyVersion;
    }
}
