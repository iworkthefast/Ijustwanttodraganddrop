package com.tps.core;

import com.tps.budget.BudgetManager;
import com.tps.budget.BudgetType;
import com.tps.dirty.DirtyTracker;
import com.tps.dirty.RegionKey;
import org.bukkit.Bukkit;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.UUID;

public class CommitEngine {
    private final BudgetManager budgetManager;
    private final DirtyTracker dirtyTracker;
    private final com.tps.domain.DomainRegistry domainRegistry;
    private final ReplanHandler replanHandler;
    private final Queue<ProposedUpdate> queue = new ArrayDeque<>();
    private final java.util.Map<java.util.UUID, Integer> deferrals = new java.util.HashMap<>();
    private final java.util.Map<java.util.UUID, FallbackTier> fallbackTier = new java.util.HashMap<>();
    private int appliedLastTick;

    public CommitEngine(BudgetManager budgetManager, DirtyTracker dirtyTracker,
                        com.tps.domain.DomainRegistry domainRegistry,
                        ReplanHandler replanHandler) {
        this.budgetManager = budgetManager;
        this.dirtyTracker = dirtyTracker;
        this.domainRegistry = domainRegistry;
        this.replanHandler = replanHandler;
    }

    public void enqueue(ProposedUpdate update) {
        if (update != null) {
            queue.add(update);
        }
    }

    public void drain(long currentTick) {
        appliedLastTick = 0;
        int maxCommit = budgetManager.getDefaultCommitLimit();
        int size = Math.min(queue.size(), maxCommit > 0 ? maxCommit : queue.size());
        for (int i = 0; i < size; i++) {
            ProposedUpdate update = queue.poll();
            if (update == null) {
                continue;
            }
            if (update.getApplyAtTick() > currentTick) {
                queue.add(update);
                continue;
            }
            if (update.getEntityId() != null && org.bukkit.Bukkit.getEntity(update.getEntityId()) == null) {
                continue;
            }
            if (!validateDependencies(update)) {
                if (replanHandler != null && update.getEntityId() != null) {
                    replanHandler.requestReplan(update.getEntityId());
                    replanHandler.requestFallback(update.getEntityId());
                }
                continue;
            }
            if (update.getEntityId() != null && domainRegistry != null) {
                int currentRevision = domainRegistry.getRevision(update.getEntityId());
                if (update.getRevision() != 0 && currentRevision != 0 && update.getRevision() != currentRevision) {
                    if (replanHandler != null) {
                        replanHandler.requestReplan(update.getEntityId());
                        replanHandler.requestFallback(update.getEntityId());
                    }
                    continue;
                }
            }
            BudgetType type = update.getBudgetType() == null ? BudgetType.COMMIT : update.getBudgetType();
            if (type == BudgetType.COMMIT && update.getRegionKey() != null) {
                type = BudgetType.COMMIT_REGION;
            }
            int cost = Math.max(1, update.getCostHint());
            boolean allowed;
            if (type == BudgetType.COMMIT || update.getRegionKey() == null) {
                allowed = budgetManager.requestGlobal(type, cost);
            } else {
                allowed = budgetManager.request(update.getRegionKey(), type, cost);
            }
            if (!allowed) {
                if (update.getEntityId() != null) {
                    int count = deferrals.getOrDefault(update.getEntityId(), 0) + 1;
                    deferrals.put(update.getEntityId(), count);
                    if (count >= 3 && replanHandler != null) {
                        bumpFallback(update.getEntityId());
                        replanHandler.requestReplan(update.getEntityId());
                        continue;
                    }
                }
                queue.add(update.defer(currentTick + 1));
                continue;
            }
            try {
                update.getAction().run();
                appliedLastTick++;
                if (update.getEntityId() != null) {
                    deferrals.remove(update.getEntityId());
                    fallbackTier.remove(update.getEntityId());
                }
            } catch (Exception ex) {
                Bukkit.getLogger().warning("[TPSResilience] Commit failed: " + ex.getMessage());
                if (replanHandler != null && update.getEntityId() != null) {
                    bumpFallback(update.getEntityId());
                    replanHandler.requestFallback(update.getEntityId());
                }
            }
        }
    }

    private boolean validateDependencies(ProposedUpdate update) {
        if (update.getDependencies() == null) {
            return true;
        }
        for (DirtyDependency dep : update.getDependencies()) {
            RegionKey key = dep.getRegionKey();
            if (dirtyTracker.getBlockDirtyVersion(key) != dep.getBlockVersion()) {
                return false;
            }
            if (dirtyTracker.getTopologyDirtyVersion(key) != dep.getTopologyVersion()) {
                return false;
            }
        }
        return true;
    }

    public int getQueueSize() {
        return queue.size();
    }

    public int getAppliedLastTick() {
        return appliedLastTick;
    }

    public BudgetManager getBudgetManager() {
        return budgetManager;
    }

    private void bumpFallback(java.util.UUID entityId) {
        FallbackTier tier = fallbackTier.getOrDefault(entityId, FallbackTier.A);
        switch (tier) {
            case A -> fallbackTier.put(entityId, FallbackTier.B);
            case B -> fallbackTier.put(entityId, FallbackTier.C);
            case C -> fallbackTier.put(entityId, FallbackTier.D);
            case D -> fallbackTier.put(entityId, FallbackTier.D);
        }
    }

    public FallbackTier getFallbackTier(java.util.UUID entityId) {
        return fallbackTier.getOrDefault(entityId, FallbackTier.A);
    }

    public enum FallbackTier {
        A, B, C, D
    }
}
