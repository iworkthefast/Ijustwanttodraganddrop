package com.tps.api;

import org.bukkit.entity.Entity;

/**
 * Plugin API for domain management (Section 14.1).
 */
public interface DomainService {

    /**
     * Get the current simulation domain for the entity.
     */
    com.tps.domain.Domain getDomain(Entity entity);

    /**
     * Force the entity into the given domain (e.g. for testing or admin override).
     */
    void forceDomain(Entity entity, com.tps.domain.Domain domain);

    /**
     * Promote entity to full fidelity (VANILLA) as if near players.
     */
    void promoteNearPlayers(Entity entity);
}
