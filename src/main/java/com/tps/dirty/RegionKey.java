package com.tps.dirty;

import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.Objects;
import java.util.UUID;

public class RegionKey {
    private final UUID worldId;
    private final int chunkX;
    private final int chunkZ;
    private final int sectionY;

    public RegionKey(World world, int chunkX, int chunkZ, int sectionY) {
        this.worldId = world.getUID();
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.sectionY = sectionY;
    }

    public static RegionKey fromLocation(Location location) {
        int sectionY = location.getBlockY() >> 4;
        return new RegionKey(location.getWorld(), location.getChunk().getX(), location.getChunk().getZ(), sectionY);
    }

    public static RegionKey fromChunkSection(Chunk chunk, int sectionY) {
        return new RegionKey(chunk.getWorld(), chunk.getX(), chunk.getZ(), sectionY);
    }

    public UUID getWorldId() {
        return worldId;
    }

    public int getChunkX() {
        return chunkX;
    }

    public int getChunkZ() {
        return chunkZ;
    }

    public int getSectionY() {
        return sectionY;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RegionKey regionKey = (RegionKey) o;
        return chunkX == regionKey.chunkX
                && chunkZ == regionKey.chunkZ
                && sectionY == regionKey.sectionY
                && worldId.equals(regionKey.worldId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(worldId, chunkX, chunkZ, sectionY);
    }
}
