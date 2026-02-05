package com.tps.api;

import com.tps.budget.BudgetType;
import com.tps.budget.CircuitBreaker;
import com.tps.dirty.RegionKey;
import com.tps.domain.Domain;
import com.tps.lanes.LaneKey;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;

import java.util.function.LongSupplier;

/**
 * Registers TPS Resilience plugin API services (Section 14.1).
 */
public final class TpsApiRegistration {

    public static void registerAll(
            Plugin plugin,
            com.tps.items.ItemVirtualizer itemVirtualizer,
            com.tps.domain.DomainManager domainManager,
            com.tps.domain.DomainRegistry domainRegistry,
            com.tps.domain.DomainTransitioner domainTransitioner,
            com.tps.budget.BudgetManager budgetManager,
            CircuitBreaker circuitBreaker,
            com.tps.lanes.LaneService laneService,
            com.tps.harvest.PistonOutcomeHarvester harvester,
            MetricsService metricsService,
            LongSupplier currentTickSupplier
    ) {
        VirtualItemService virtualItemService = new VirtualItemService() {
            @Override
            public void addVirtualDrop(Location siteKey, ItemStack itemStack) {
                itemVirtualizer.addVirtualDrop(siteKey, itemStack);
            }
            @Override
            public int materialize(Location siteKey, int maxStacks) {
                return itemVirtualizer.materialize(siteKey, maxStacks);
            }
            @Override
            public int depositToCollector(Location siteKey) {
                return itemVirtualizer.depositToCollector(siteKey);
            }
        };
        Bukkit.getServicesManager().register(VirtualItemService.class, virtualItemService, plugin, ServicePriority.Normal);

        DomainService domainService = new DomainService() {
            @Override
            public Domain getDomain(Entity entity) {
                return entity == null ? Domain.VANILLA : domainRegistry.getDomain(entity.getUniqueId());
            }
            @Override
            public void forceDomain(Entity entity, Domain domain) {
                if (entity != null) {
                    domainTransitioner.applyDomain(entity, domain, currentTickSupplier.getAsLong());
                }
            }
            @Override
            public void promoteNearPlayers(Entity entity) {
                if (entity != null) {
                    domainTransitioner.applyDomain(entity, Domain.VANILLA, currentTickSupplier.getAsLong());
                }
            }
        };
        Bukkit.getServicesManager().register(DomainService.class, domainService, plugin, ServicePriority.Normal);

        BudgetService budgetService = new BudgetService() {
            @Override
            public boolean request(RegionKey regionKey, BudgetType budgetType, int amount) {
                return budgetManager.request(regionKey, budgetType, amount);
            }
            @Override
            public com.tps.budget.CircuitBreaker.State getRegionState(RegionKey regionKey) {
                return circuitBreaker.getState(regionKey);
            }
        };
        Bukkit.getServicesManager().register(BudgetService.class, budgetService, plugin, ServicePriority.Normal);

        if (laneService != null) {
            LaneServiceApi laneServiceApi = new LaneServiceApi() {
                @Override
                public boolean isInLane(Entity entity) {
                    return entity != null && laneService.detectLane(entity.getLocation()) != null;
                }
                @Override
                public boolean tryEnterLane(Entity entity) {
                    if (entity == null || !(entity instanceof org.bukkit.entity.Item)) {
                        return false;
                    }
                    org.bukkit.entity.Item item = (org.bukkit.entity.Item) entity;
                    com.tps.lanes.LanePlan plan = laneService.planLane(item.getLocation(), currentTickSupplier.getAsLong());
                    if (plan == null) {
                        return false;
                    }
                    LaneKey laneKey = laneService.detectLane(item.getLocation());
                    if (laneKey != null) {
                        laneService.enqueuePacket(plan, item.getItemStack(), laneKey);
                        item.remove();
                        return true;
                    }
                    return false;
                }
                @Override
                public void routePacket(LaneKey laneId, ItemStack packet, Location from) {
                    if (laneId == null || packet == null || from == null) {
                        return;
                    }
                    com.tps.lanes.LanePlan plan = laneService.planLane(from, currentTickSupplier.getAsLong());
                    if (plan != null) {
                        laneService.enqueuePacket(plan, packet, laneId);
                    }
                }
            };
            Bukkit.getServicesManager().register(LaneServiceApi.class, laneServiceApi, plugin, ServicePriority.Normal);
        }

        HarvesterService harvesterService = new HarvesterService() {
            @Override
            public String registerHarvester(Location regionOrigin) {
                return harvester.registerHarvester(regionOrigin);
            }
            @Override
            public void triggerHarvest(String harvesterId) {
                harvester.triggerHarvest(harvesterId);
            }
            @Override
            public void setOutputCollector(String harvesterId, Location collectorLocation) {
                harvester.setOutputCollector(harvesterId, collectorLocation);
            }
        };
        Bukkit.getServicesManager().register(HarvesterService.class, harvesterService, plugin, ServicePriority.Normal);

        if (metricsService != null) {
            Bukkit.getServicesManager().register(MetricsService.class, metricsService, plugin, ServicePriority.Normal);
        }
    }
}
