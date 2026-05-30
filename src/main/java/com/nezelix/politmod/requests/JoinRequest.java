package com.nezelix.politmod.requests;

import java.util.UUID;

public class JoinRequest {

    private final UUID playerUUID;
    private final UUID countryUUID;

    public JoinRequest(UUID playerUUID, UUID countryUUID) {
        this.playerUUID = playerUUID;
        this.countryUUID = countryUUID;
    }

    public UUID getPlayerUUID() {
        return playerUUID;
    }

    public UUID getCountryUUID() {
        return countryUUID;
    }

}
