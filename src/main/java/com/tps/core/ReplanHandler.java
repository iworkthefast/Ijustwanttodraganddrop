package com.tps.core;

import java.util.UUID;

public interface ReplanHandler {
    void requestReplan(UUID entityId);

    void requestFallback(UUID entityId);
}
