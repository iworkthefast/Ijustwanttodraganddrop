package com.tps.core;

import org.bukkit.Location;
import org.bukkit.entity.Entity;

public class SnapshotFactory {
    public EntitySnapshot capture(Entity entity) {
        Location loc = entity.getLocation();
        org.bukkit.util.Vector vel = entity.getVelocity();
        return new EntitySnapshot(entity.getUniqueId(), entity.getType().name(), loc.getWorld().getUID(),
                loc.getX(), loc.getY(), loc.getZ(), vel.getX(), vel.getY(), vel.getZ());
    }

    public static class EntitySnapshot {
        private final java.util.UUID entityId;
        private final String type;
        private final java.util.UUID worldId;
        private final double x;
        private final double y;
        private final double z;
        private final double vx;
        private final double vy;
        private final double vz;

        public EntitySnapshot(java.util.UUID entityId, String type, java.util.UUID worldId,
                              double x, double y, double z,
                              double vx, double vy, double vz) {
            this.entityId = entityId;
            this.type = type;
            this.worldId = worldId;
            this.x = x;
            this.y = y;
            this.z = z;
            this.vx = vx;
            this.vy = vy;
            this.vz = vz;
        }

        public java.util.UUID getEntityId() {
            return entityId;
        }

        public String getType() {
            return type;
        }

        public java.util.UUID getWorldId() {
            return worldId;
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        public double getZ() {
            return z;
        }

        public double getVx() {
            return vx;
        }

        public double getVy() {
            return vy;
        }

        public double getVz() {
            return vz;
        }
    }
}
