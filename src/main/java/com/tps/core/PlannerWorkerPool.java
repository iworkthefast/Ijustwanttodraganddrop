package com.tps.core;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

public class PlannerWorkerPool {
    private final ExecutorService executorService;
    private final PlannerScheduler scheduler;

    public PlannerWorkerPool(int threads, PlannerScheduler scheduler) {
        this.executorService = Executors.newFixedThreadPool(Math.max(1, threads));
        this.scheduler = scheduler;
    }

    public void submit(Supplier<ProposedUpdate> task) {
        executorService.submit(() -> {
            ProposedUpdate update = task.get();
            if (update != null) {
                scheduler.schedule(update);
            }
        });
    }

    public void shutdown() {
        executorService.shutdownNow();
    }
}
