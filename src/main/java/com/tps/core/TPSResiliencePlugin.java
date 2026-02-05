package com.tps.core;

import com.tps.budget.BudgetManager;
import com.tps.budget.BudgetType;
import com.tps.budget.CircuitBreaker;
import com.tps.ballistic.BallisticPlanner;
import com.tps.dirty.DirtyTracker;
import com.tps.domain.ActiveMobCounter;
import com.tps.domain.DomainManager;
import com.tps.domain.SleepManager;
import com.tps.domain.DomainRegistry;
import com.tps.domain.DomainTransitioner;
import com.tps.domain.ProximityGrid;
import com.tps.harvest.PistonOutcomeHarvester;
import com.tps.items.ItemVirtualizer;
import com.tps.lanes.LaneDetector;
import com.tps.lanes.LaneService;
import com.tps.metrics.MetricsReporter;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

public class TPSResiliencePlugin extends JavaPlugin implements Listener, ReplanHandler {
    private Config config;
    private ActiveMobCounter activeMobCounter;
    private DomainManager domainManager;
    private BudgetManager budgetManager;
    private CircuitBreaker circuitBreaker;
    private DirtyTracker dirtyTracker;
    private DomainRegistry domainRegistry;
    private DomainTransitioner domainTransitioner;
    private ProximityGrid proximityGrid;
    private ItemVirtualizer itemVirtualizer;
    private PistonOutcomeHarvester harvester;
    private CommitEngine commitEngine;
    private PlannerScheduler plannerScheduler;
    private SnapshotFactory snapshotFactory;
    private PlannerWorkerPool plannerWorkerPool;
    private long currentTick;
    private LaneService laneService;
    private BallisticPlanner ballisticPlanner;
    private SleepManager sleepManager;
    private int sleepTickCounter;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        config = new Config(getConfig());
        activeMobCounter = new ActiveMobCounter();
        proximityGrid = new ProximityGrid();
        domainManager = new DomainManager(config.getFullFidelityRadius(), config.getSoftFidelityRadius());
        domainManager.setActiveMobCounter(activeMobCounter);
        domainManager.setMaxActiveMobsNearPlayers(config.maxActiveMobsNearPlayers());
        domainManager.setProximityGrid(proximityGrid);
        budgetManager = new BudgetManager();
        budgetManager.setDefault(BudgetType.TRACE, config.budgetTrace());
        budgetManager.setDefault(BudgetType.COLLISION, config.budgetCollision());
        budgetManager.setDefault(BudgetType.AI, config.budgetAI());
        budgetManager.setDefault(BudgetType.PATH, config.budgetPath());
        budgetManager.setDefault(BudgetType.COMMIT, config.budgetCommit());
        budgetManager.setDefault(BudgetType.COMMIT_REGION, config.budgetCommitPerSection());
        budgetManager.setDefault(BudgetType.VISIBLE_ITEMS, config.budgetVisibleItems());
        circuitBreaker = new CircuitBreaker(config.itemsSoftCap(), config.itemsHardCap());
        circuitBreaker.setDegradedVisibleFactor(config.circuitDegradedVisibleFactor());
        circuitBreaker.setEmergencyVisibleStacks(config.circuitEmergencyVisibleStacks());
        domainManager.setCircuitBreaker(circuitBreaker);
        dirtyTracker = new DirtyTracker();
        domainRegistry = new DomainRegistry();
        domainTransitioner = new DomainTransitioner(domainManager, domainRegistry, config.transitionScanPerTick());
        domainTransitioner.setActiveMobCounter(activeMobCounter);
        domainTransitioner.setCircuitBreaker(circuitBreaker);
        commitEngine = new CommitEngine(budgetManager, dirtyTracker, domainRegistry, this);
        plannerScheduler = new PlannerScheduler();
        snapshotFactory = new SnapshotFactory();
        if (config.lanesEnabled()) {
            laneService = new LaneService(
                    new LaneDetector(config.laneScanRadius()),
                    config.laneMaxLength(),
                    config.laneSpeedBlocksPerTick(),
                    config.laneOccupancySpacingTicks()
            );
            laneService.setAllowJunctions(config.laneAllowJunctions());
            try {
                laneService.setJunctionRouting(
                        com.tps.lanes.LaneService.JunctionRouting.valueOf(config.laneJunctionRouting().toUpperCase())
                );
            } catch (IllegalArgumentException ignored) {
                laneService.setJunctionRouting(com.tps.lanes.LaneService.JunctionRouting.STRAIGHT_FIRST);
            }
        }
        plannerWorkerPool = new PlannerWorkerPool(config.plannerWorkerThreads(), plannerScheduler);
        if (config.ballisticEnabled()) {
            ballisticPlanner = new BallisticPlanner(
                    plannerScheduler,
                    config.ballisticMaxHorizonTicks(),
                    config.ballisticGravityPerTick(),
                    config.getFullFidelityRadius(),
                    config.ballisticDamageMultiplier()
            );
        }
        if (config.sleepEnabled()) {
            sleepManager = new SleepManager(domainManager);
            sleepManager.setExcludedTypes(config.sleepExcludedEntities());
            sleepManager.setCircuitBreaker(circuitBreaker);
            domainTransitioner.setSleepManager(sleepManager);
        }
        itemVirtualizer = new ItemVirtualizer(
                this,
                domainManager,
                budgetManager,
                circuitBreaker,
                config.siteGranularity(),
                config.itemsMaxVisibleStacks(),
                config.itemsMaxVisiblePerSection(),
                config.itemsDripFeedRate(),
                config.itemsMaxSitesPerTick(),
                laneService,
                plannerScheduler,
                () -> currentTick
        );
        harvester = new PistonOutcomeHarvester(itemVirtualizer, config.harvestMaxBlocks(), config.harvestRadius());
        harvester.setToolMaterial(config.harvestToolMaterial());
        harvester.setSiteGranularity(config.siteGranularity());
        MetricsReporter metricsReporter = new MetricsReporter(this, itemVirtualizer, config.metricsInterval(), commitEngine, plannerScheduler, circuitBreaker, laneService);
        metricsReporter.start();
        com.tps.api.TpsApiRegistration.registerAll(
                this,
                itemVirtualizer,
                domainManager,
                domainRegistry,
                domainTransitioner,
                budgetManager,
                circuitBreaker,
                laneService,
                harvester,
                metricsReporter,
                () -> currentTick
        );
        Bukkit.getPluginManager().registerEvents(this, this);
        scheduleTickLoop();
        schedulePersistence();
    }

    private void scheduleTickLoop() {
        new BukkitRunnable() {
            @Override
            public void run() {
                budgetManager.reset();
                domainManager.updatePlayers(new java.util.ArrayList<>(Bukkit.getOnlinePlayers()));
                currentTick++;
                plannerScheduler.flushDue(currentTick, commitEngine);
                if (config.itemsEnabled()) {
                    plannerScheduler.schedule(itemVirtualizer.buildDripFeedUpdate(currentTick));
                }
                if (sleepManager != null) {
                    sleepTickCounter++;
                    if (sleepTickCounter >= config.sleepCheckIntervalTicks()) {
                        sleepTickCounter = 0;
                        sleepManager.tick();
                    }
                }
                if (domainTransitioner != null) {
                    domainTransitioner.scan(currentTick);
                }
                commitEngine.drain(currentTick);
            }
        }.runTaskTimer(this, 1L, 1L);
    }

    private void schedulePersistence() {
        new BukkitRunnable() {
            @Override
            public void run() {
                itemVirtualizer.save();
            }
        }.runTaskTimer(this, 20L, Math.max(10, config.itemsPersistIntervalSeconds()) * 20L);
    }

    @Override
    public void onDisable() {
        if (itemVirtualizer != null) {
            itemVirtualizer.save();
        }
        if (plannerWorkerPool != null) {
            plannerWorkerPool.shutdown();
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemSpawn(ItemSpawnEvent event) {
        if (!config.itemsEnabled()) {
            return;
        }
        Item item = event.getEntity();
        domainRegistry.setDomain(item.getUniqueId(), domainManager.classify(item), currentTick);
        boolean allow = itemVirtualizer.handleItemSpawn(item);
        if (!allow) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        if (activeMobCounter == null) {
            return;
        }
        if (event.getEntity() instanceof Item) {
            return;
        }
        if (domainRegistry.getDomain(event.getEntity().getUniqueId()) == com.tps.domain.Domain.VANILLA) {
            activeMobCounter.decrement();
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        tryWakeMobOnInteract(event.getRightClicked(), event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof org.bukkit.entity.Player) {
            tryWakeMobOnInteract(event.getEntity(), (org.bukkit.entity.Player) event.getDamager());
        }
    }

    /**
     * When a player interacts with or attacks a SLEEP mob, wake it (VANILLA).
     * If at cap, demote the VANILLA mob farthest from the player to make room.
     */
    private void tryWakeMobOnInteract(org.bukkit.entity.Entity entity, org.bukkit.entity.Player player) {
        if (sleepManager == null || activeMobCounter == null || domainTransitioner == null) {
            return;
        }
        if (entity instanceof Player || entity instanceof Item) {
            return;
        }
        if (domainRegistry.getDomain(entity.getUniqueId()) != com.tps.domain.Domain.SLEEP) {
            return;
        }
        int cap = config.maxActiveMobsNearPlayers();
        if (cap <= 0) {
            domainTransitioner.applyDomain(entity, com.tps.domain.Domain.VANILLA, currentTick);
            sleepManager.wake(entity);
            return;
        }
        if (activeMobCounter.getTotal() >= cap) {
            org.bukkit.entity.Entity victim = findFarthestVanillaMobFrom(player, entity);
            if (victim != null) {
                domainTransitioner.applyDomain(victim, com.tps.domain.Domain.SLEEP, currentTick);
                sleepManager.forceSleep(victim);
            }
        }
        domainTransitioner.applyDomain(entity, com.tps.domain.Domain.VANILLA, currentTick);
        sleepManager.wake(entity);
    }

    private org.bukkit.entity.Entity findFarthestVanillaMobFrom(org.bukkit.entity.Player player, org.bukkit.entity.Entity exclude) {
        org.bukkit.Location playerLoc = player.getLocation();
        org.bukkit.World world = player.getWorld();
        org.bukkit.entity.Entity farthest = null;
        double maxDistSq = -1;
        for (org.bukkit.entity.Entity e : world.getEntities()) {
            if (e instanceof Player || e instanceof Item || e.equals(exclude)) {
                continue;
            }
            if (domainRegistry.getDomain(e.getUniqueId()) != com.tps.domain.Domain.VANILLA) {
                continue;
            }
            double dSq = e.getLocation().distanceSquared(playerLoc);
            if (dSq > maxDistSq) {
                maxDistSq = dSq;
                farthest = e;
            }
        }
        return farthest;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntitySpawn(EntitySpawnEvent event) {
        if (sleepManager == null) {
            return;
        }
        if (event.getEntity() instanceof Item) {
            return;
        }
        sleepManager.trySleep(event.getEntity());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        dirtyTracker.markBlockDirty(event.getBlock().getLocation());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        dirtyTracker.markBlockDirty(event.getBlock().getLocation());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        dirtyTracker.markTopologyDirty(event.getBlock().getLocation());
        if (laneService != null) {
            laneService.invalidate(com.tps.dirty.RegionKey.fromLocation(event.getBlock().getLocation()));
        }
        if (config.harvestEnabled()) {
            harvester.handlePiston(event.getBlock(), event.getBlocks(), event);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        dirtyTracker.markTopologyDirty(event.getBlock().getLocation());
        if (laneService != null) {
            laneService.invalidate(com.tps.dirty.RegionKey.fromLocation(event.getBlock().getLocation()));
        }
        if (config.harvestEnabled()) {
            harvester.handlePiston(event.getBlock(), event.getBlocks(), event);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        for (Block block : event.blockList()) {
            dirtyTracker.markTopologyDirty(block.getLocation());
            if (laneService != null) {
                laneService.invalidate(com.tps.dirty.RegionKey.fromLocation(block.getLocation()));
            }
            if (block.getType() == Material.AIR) {
                continue;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        if (ballisticPlanner == null) {
            return;
        }
        if (config.ballisticUseRayTrace()) {
            plannerScheduler.schedule(ballisticPlanner.buildUpdateWithRayTrace(event.getEntity(), currentTick));
        } else {
            SnapshotFactory.EntitySnapshot snapshot = snapshotFactory.capture(event.getEntity());
            plannerWorkerPool.submit(() -> ballisticPlanner.buildUpdate(snapshot, currentTick));
        }
    }

    @Override
    public void requestReplan(java.util.UUID entityId) {
        org.bukkit.entity.Entity entity = org.bukkit.Bukkit.getEntity(entityId);
        if (entity == null || ballisticPlanner == null) {
            return;
        }
        if (entity instanceof org.bukkit.entity.Projectile) {
            if (config.ballisticUseRayTrace()) {
                plannerScheduler.schedule(ballisticPlanner.buildUpdateWithRayTrace((org.bukkit.entity.Projectile) entity, currentTick + 1));
            } else {
                SnapshotFactory.EntitySnapshot snapshot = snapshotFactory.capture(entity);
                plannerWorkerPool.submit(() -> ballisticPlanner.buildUpdate(snapshot, currentTick + 1));
            }
        }
    }

    @Override
    public void requestFallback(java.util.UUID entityId) {
        org.bukkit.entity.Entity entity = org.bukkit.Bukkit.getEntity(entityId);
        if (entity == null) {
            return;
        }
        CommitEngine.FallbackTier tier = commitEngine.getFallbackTier(entityId);
        if (domainManager.isNearFullFidelity(entity.getLocation())) {
            domainTransitioner.applyDomain(entity, com.tps.domain.Domain.VANILLA, currentTick);
            return;
        }
        if (tier == CommitEngine.FallbackTier.A) {
            return;
        }
        if (tier == CommitEngine.FallbackTier.B) {
            if (entity instanceof Item) {
                itemVirtualizer.virtualizeItem((Item) entity);
                domainRegistry.setDomain(entityId, com.tps.domain.Domain.AGGREGATE, currentTick);
                return;
            }
            domainTransitioner.applyDomain(entity, com.tps.domain.Domain.SLEEP, currentTick);
            if (sleepManager != null) {
                sleepManager.trySleep(entity);
            }
            return;
        }
        if (tier == CommitEngine.FallbackTier.C) {
            if (entity instanceof Item) {
                itemVirtualizer.virtualizeItem((Item) entity);
                return;
            }
            if (sleepManager != null) {
                sleepManager.trySleep(entity);
            }
            return;
        }
        if (tier == CommitEngine.FallbackTier.D) {
            if (entity instanceof Item) {
                itemVirtualizer.virtualizeItem((Item) entity);
                return;
            }
            if (sleepManager != null) {
                sleepManager.trySleep(entity);
            }
        }
    }
}
