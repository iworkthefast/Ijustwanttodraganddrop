package com.tps.domain;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DomainRegistry {
    public static class DomainState {
        private Domain domain;
        private int revision;
        private long lastTransitionTick;

        public DomainState(Domain domain, long tick) {
            this.domain = domain;
            this.revision = 1;
            this.lastTransitionTick = tick;
        }

        public Domain getDomain() {
            return domain;
        }

        public int getRevision() {
            return revision;
        }

        public void setDomain(Domain domain, long tick) {
            if (this.domain != domain) {
                this.domain = domain;
                this.revision++;
                this.lastTransitionTick = tick;
            }
        }
    }

    private final Map<UUID, DomainState> domains = new HashMap<>();

    public Domain getDomain(UUID entityId) {
        DomainState state = domains.get(entityId);
        return state == null ? Domain.VANILLA : state.getDomain();
    }

    public int getRevision(UUID entityId) {
        DomainState state = domains.get(entityId);
        return state == null ? 0 : state.getRevision();
    }

    public void setDomain(UUID entityId, Domain domain, long tick) {
        DomainState state = domains.get(entityId);
        if (state == null) {
            domains.put(entityId, new DomainState(domain, tick));
            return;
        }
        state.setDomain(domain, tick);
    }
}
