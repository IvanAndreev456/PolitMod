package com.nezelix.politmod.pendings;

import java.util.UUID;

public class PendingTransfer {

    private final UUID targetUUID;
    private final long expiresAt;

    public PendingTransfer(UUID targetUUID, long expiresAt) {
        this.targetUUID = targetUUID;
        this.expiresAt = expiresAt;
    }

    public UUID getTargetUUID() {
        return targetUUID;
    }

    public long getExpiresAt() {
        return expiresAt;
    }

    public boolean isExpired() {
        return System.currentTimeMillis() > expiresAt;
    }
}