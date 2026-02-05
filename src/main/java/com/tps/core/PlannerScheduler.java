package com.tps.core;

import java.util.Comparator;
import java.util.PriorityQueue;

public class PlannerScheduler {
    private final PriorityQueue<ProposedUpdate> scheduled = new PriorityQueue<>(
            Comparator.comparingLong(ProposedUpdate::getApplyAtTick)
    );

    public void schedule(ProposedUpdate update) {
        if (update != null) {
            scheduled.add(update);
        }
    }

    public void flushDue(long tick, CommitEngine commitEngine) {
        while (!scheduled.isEmpty()) {
            ProposedUpdate update = scheduled.peek();
            if (update.getApplyAtTick() > tick) {
                break;
            }
            scheduled.poll();
            commitEngine.enqueue(update);
        }
    }

    public int getScheduledSize() {
        return scheduled.size();
    }
}
