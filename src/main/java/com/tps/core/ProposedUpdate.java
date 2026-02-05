package com.tps.core;

import com.tps.dirty.RegionKey;

import java.util.List;
import java.util.UUID;

public class ProposedUpdate {
    private final long applyAtTick;
    private final UUID entityId;
    private final int revision;
    private final RegionKey regionKey;
    private final int costHint;
    private final com.tps.budget.BudgetType budgetType;
    private final List<DirtyDependency> dependencies;
    private final Runnable action;

    public ProposedUpdate(long applyAtTick,
                          UUID entityId,
                          int revision,
                          RegionKey regionKey,
                          int costHint,
                          com.tps.budget.BudgetType budgetType,
                          List<DirtyDependency> dependencies,
                          Runnable action) {
        this.applyAtTick = applyAtTick;
        this.entityId = entityId;
        this.revision = revision;
        this.regionKey = regionKey;
        this.costHint = costHint;
        this.budgetType = budgetType;
        this.dependencies = dependencies;
        this.action = action;
    }

    public long getApplyAtTick() {
        return applyAtTick;
    }

    public UUID getEntityId() {
        return entityId;
    }

    public int getRevision() {
        return revision;
    }

    public RegionKey getRegionKey() {
        return regionKey;
    }

    public int getCostHint() {
        return costHint;
    }

    public com.tps.budget.BudgetType getBudgetType() {
        return budgetType;
    }

    public List<DirtyDependency> getDependencies() {
        return dependencies;
    }

    public Runnable getAction() {
        return action;
    }

    public ProposedUpdate defer(long newTick) {
        return new ProposedUpdate(
                newTick,
                entityId,
                revision,
                regionKey,
                costHint,
                budgetType,
                dependencies,
                action
        );
    }
}
