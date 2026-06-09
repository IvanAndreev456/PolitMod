package com.nezelix.politmod.pendings;

import java.util.UUID;

public class InviteRequest {

    private final UUID playerUUID;
    private final UUID countryUUID;
    private final long expiresAt;

    public InviteRequest(UUID playerUUID, UUID countryUUID, long expiresAt) {
        this.playerUUID = playerUUID;
        this.countryUUID = countryUUID;
        this.expiresAt = expiresAt;
    }

    public UUID getPlayerUUID() {
        return playerUUID;
    }

    public UUID getCountryUUID() {
        return countryUUID;
    }

    public boolean isExpired() {
        return System.currentTimeMillis() > expiresAt;
    }

    public long getExpiresAt() {
        return expiresAt;
    }

}
