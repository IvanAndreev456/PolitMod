package com.nezelix.politmod.country;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.context.CommandContext;
import com.nezelix.politmod.requests.JoinRequest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;

import java.util.*;

public class CountryManager {

    private Map<UUID, Country> countries = new HashMap<>();
    private Map<UUID, JoinRequest> joinRequests = new HashMap<>();

    public Country createCountry(String name, UUID owner) {
        Country country = new Country(name, owner);
        countries.put(country.getID(), country);
        return country;
    }

    public void deleteCountry(UUID countryId) {
        countries.remove(countryId);
    }

    public Country getCountry(UUID countryId) {
        Country country = countries.get(countryId);
        return country;
    }

    public Country getCountryByName(String name) {
        for (Country country : countries.values()) {
            if (country.getName().equals(name)) {
                return country;
            }
        }

        return null;
    }

    public void addCitizen(UUID countryId, UUID playerUUID) {
        Country country = countries.get(countryId);

        if (country == null) {
            return;
        }

        country.addCitizen(playerUUID);
    }

    public void removeCitizen(UUID countryId, UUID playerUUID) {
        Country country = countries.get(countryId);

        if (country == null) {
            return;
        }

        country.removeCitizen(playerUUID);
    }

    public void claimChunk(UUID countryId, ChunkPos chunk) {
        Country country = countries.get(countryId);

        if (country == null) {
            return;
        }

        country.addClaim(chunk);
    }

    public void unclaimChunk(UUID countryId, ChunkPos chunk) {
        Country country = countries.get(countryId);

        if (country == null) {
            return;
        }

        country.removeClaim(chunk);
    }

    public Country getCountryByChunk(ChunkPos chunk) {
        for (Country country : countries.values()) {
            if (country.getClaims().contains(chunk)) {
                return country;
            }
        }

        return null;
    }

    public Collection<Country> getCountries() {
        return countries.values();
    }

    public String getPlayerName(CommandContext<CommandSourceStack> context, UUID playerUUID) {
        return context.getSource()
                .getServer()
                .getProfileCache()
                .get(playerUUID)
                .map(profile -> profile.getName())
                .orElse("Unknown");
    }

    public String getPlayersName(CommandContext<CommandSourceStack> context, Set<UUID> playerUUIDs) {
        StringBuilder result = new StringBuilder();

        if (playerUUIDs.isEmpty()) {
            return "None";
        }

        for (UUID playerUUID : playerUUIDs) {
            String name = context.getSource()
                    .getServer()
                    .getProfileCache()
                    .get(playerUUID)
                    .map(profile -> profile.getName())
                    .orElse("Unknown");

            result.append(name + " ,");
        }

        result.delete(result.length()-2, result.length());

        return result.toString();
    }

    public void createJoinRequest(UUID playerUUID, UUID countryUUID) {
        joinRequests.put(
                getCountry(countryUUID).getOwner(), new JoinRequest(playerUUID, countryUUID)
        );
    }

    public Map<UUID, JoinRequest> getJoinRequests() {
        return joinRequests;
    }

    public void deleteJoinRequest(UUID playerUUID, UUID countryUUID) {
        joinRequests.remove(
                getCountry(countryUUID).getOwner(), new JoinRequest(playerUUID, countryUUID)
        );
    }

    public Country getCountryByOwner(UUID ownerUUID) {
        for (Country country : countries.values()) {
            if (country.getOwner().equals(ownerUUID)) {
                return country;
            }
        }

        return null;
    }

    public void createInviteRequest(UUID invitedUUID, UUID countryUUID, UUID inviterUUID) {

    }
}
