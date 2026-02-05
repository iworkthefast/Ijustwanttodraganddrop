package com.tps.ballistic;

import com.tps.core.PlannerScheduler;
import com.tps.core.ProposedUpdate;
import com.tps.core.SnapshotFactory;
import com.tps.dirty.RegionKey;
import org.bukkit.Location;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Explosive;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Projectile;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.List;

public class BallisticPlanner {
    private final PlannerScheduler scheduler;
    private final int maxHorizonTicks;
    private final double gravityPerTick;
    private final int fullFidelityRadius;
    private final double damageMultiplier;

    public BallisticPlanner(PlannerScheduler scheduler, int maxHorizonTicks, double gravityPerTick, int fullFidelityRadius, double damageMultiplier) {
        this.scheduler = scheduler;
        this.maxHorizonTicks = maxHorizonTicks;
        this.gravityPerTick = gravityPerTick;
        this.fullFidelityRadius = fullFidelityRadius;
        this.damageMultiplier = damageMultiplier;
    }

    public ProposedUpdate buildUpdate(SnapshotFactory.EntitySnapshot snapshot, long currentTick) {
        long impactTick = currentTick + computeHorizonTicks(snapshot.getVy(), snapshot.getY());
        RegionKey regionKey = RegionKey.fromLocation(new Location(
                org.bukkit.Bukkit.getWorld(snapshot.getWorldId()),
                snapshot.getX(),
                snapshot.getY(),
                snapshot.getZ()
        ));
        return new ProposedUpdate(
                impactTick,
                snapshot.getEntityId(),
                0,
                regionKey,
                1,
                com.tps.budget.BudgetType.TRACE,
                List.of(),
                () -> {
                    org.bukkit.entity.Entity entity = org.bukkit.Bukkit.getEntity(snapshot.getEntityId());
                    if (entity == null) {
                        return;
                    }
                    if (isNearPlayer(entity.getLocation(), fullFidelityRadius)) {
                        return;
                    }
                    entity.remove();
                }
        );
    }

    public ProposedUpdate buildUpdateWithRayTrace(Projectile projectile, long currentTick) {
        Location origin = projectile.getLocation();
        Vector velocity = projectile.getVelocity();
        double speed = velocity.length();
        Vector direction = speed <= 0.0001 ? new Vector(0, -1, 0) : velocity.clone().normalize();
        double maxDistance = Math.max(1.0, speed * maxHorizonTicks);
        RayTraceResult blockHit = origin.getWorld().rayTraceBlocks(origin, direction, maxDistance, org.bukkit.FluidCollisionMode.NEVER, true);
        RayTraceResult entityHit = origin.getWorld().rayTraceEntities(origin, direction, maxDistance, entity -> entity != projectile);
        RayTraceResult hit = chooseNearest(origin, blockHit, entityHit);
        double distance = hit == null ? maxDistance : origin.distance(hit.getHitPosition().toLocation(origin.getWorld()));
        long ticks = speed <= 0.001 ? 1 : (long) Math.ceil(distance / speed);
        long impactTick = currentTick + Math.min(maxHorizonTicks, ticks);
        RegionKey regionKey = RegionKey.fromLocation(origin);
        Location hitLocation = hit == null ? null : hit.getHitPosition().toLocation(origin.getWorld());
        Entity hitEntity = hit == null ? null : hit.getHitEntity();
        com.tps.budget.BudgetType budgetType = hitEntity == null ? com.tps.budget.BudgetType.TRACE : com.tps.budget.BudgetType.COLLISION;
        return new ProposedUpdate(
                impactTick,
                projectile.getUniqueId(),
                0,
                regionKey,
                1,
                budgetType,
                List.of(),
                () -> {
                    if (!projectile.isValid()) {
                        return;
                    }
                    if (isNearPlayer(projectile.getLocation(), fullFidelityRadius)) {
                        return;
                    }
                    if (hitLocation != null) {
                        projectile.teleport(hitLocation);
                    }
                    if (hitEntity instanceof LivingEntity living) {
                        double damage = 1.0 * damageMultiplier;
                        if (projectile instanceof AbstractArrow arrow) {
                            damage = arrow.getDamage() * damageMultiplier;
                        }
                        Entity shooter = projectile.getShooter() instanceof Entity ? (Entity) projectile.getShooter() : null;
                        if (shooter != null) {
                            living.damage(damage, shooter);
                        } else {
                            living.damage(damage);
                        }
                    }
                    if (hitEntity == null && hitLocation != null && projectile instanceof Explosive explosive) {
                        projectile.getWorld().createExplosion(hitLocation, explosive.getYield(), explosive.isIncendiary(), false);
                    }
                    projectile.remove();
                }
        );
    }

    private long computeHorizonTicks(double vy, double y) {
        double velocity = vy;
        double position = y;
        int ticks = 0;
        while (ticks < maxHorizonTicks && position > 0) {
            position += velocity;
            velocity -= gravityPerTick;
            ticks++;
        }
        return Math.max(1, ticks);
    }

    private boolean isNearPlayer(Location location, int radius) {
        int radiusSq = radius * radius;
        for (org.bukkit.entity.Player player : org.bukkit.Bukkit.getOnlinePlayers()) {
            if (player.getWorld() != location.getWorld()) {
                continue;
            }
            if (player.getLocation().distanceSquared(location) <= radiusSq) {
                return true;
            }
        }
        return false;
    }

    private RayTraceResult chooseNearest(Location origin, RayTraceResult blockHit, RayTraceResult entityHit) {
        if (blockHit == null) {
            return entityHit;
        }
        if (entityHit == null) {
            return blockHit;
        }
        double blockDist = origin.distance(blockHit.getHitPosition().toLocation(origin.getWorld()));
        double entityDist = origin.distance(entityHit.getHitPosition().toLocation(origin.getWorld()));
        return entityDist <= blockDist ? entityHit : blockHit;
    }
}
