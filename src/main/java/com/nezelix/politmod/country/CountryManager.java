package com.nezelix.politmod.country;

import com.mojang.brigadier.context.CommandContext;
import com.nezelix.politmod.pendings.InviteRequest;
import com.nezelix.politmod.permissionsandroles.PlayerPermission;
import com.nezelix.politmod.permissionsandroles.PlayerRole;
import com.nezelix.politmod.pendings.JoinRequest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.world.level.ChunkPos;

import java.util.*;
import java.util.List;

public class CountryManager {

    private Map<UUID, Country> countries = new HashMap<>();
    private List<JoinRequest> joinRequests = new ArrayList<>();
    private List<InviteRequest> inviteRequests = new ArrayList<>();

    public void addCountry(Country country) {
        countries.put(country.getID(), country);
    }

    public Country createCountry(UUID uuid, String name, UUID owner) {
        Country country = new Country(uuid, name, owner);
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

            result.append(name + ", ");
        }

        result.delete(result.length()-2, result.length());

        return result.toString();
    }

    public void createJoinRequest(UUID playerUUID, UUID countryUUID, long expiresAt) {
        deleteExpiredJoinRequests();

        if (hasJoinRequest(playerUUID, countryUUID)) {
            return;
        }

        joinRequests.add(
                new JoinRequest(playerUUID, countryUUID, expiresAt)
        );
    }

    public void createInviteRequest(UUID playerUUID, UUID countryUUID, long expiresAt) {
        deleteExpiredInviteRequests();

        if (hasInviteRequest(playerUUID, countryUUID)) {
            return;
        }

        inviteRequests.add(
                new InviteRequest(playerUUID, countryUUID, expiresAt)
        );
    }

    public List<JoinRequest> getJoinRequests() {
        return joinRequests;
    }

    public List<InviteRequest> getInviteRequests() {
        return inviteRequests;
    }

    public InviteRequest getInviteRequest(UUID playerUUID, UUID countryUUID) {
        for (InviteRequest x : inviteRequests) {
            if (x.getPlayerUUID().equals(playerUUID) && x.getCountryUUID().equals(countryUUID)) {
                return x;
            }
        }

        return null;
    }

    public void deleteJoinRequest(UUID playerUUID, UUID countryUUID) {
        joinRequests.removeIf(request ->
                request.getPlayerUUID().equals(playerUUID)
                        && request.getCountryUUID().equals(countryUUID)
        );
    }

    public void deleteInviteRequest(UUID playerUUID, UUID countryUUID) {
        inviteRequests.removeIf(request ->
                request.getPlayerUUID().equals(playerUUID)
                        && request.getCountryUUID().equals(countryUUID)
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

    public Country getCountryByPlayer(UUID playerUUID) {
        for(Country country : countries.values()) {
            if (country.getMembers().keySet().contains(playerUUID)) {
                return country;
            }
        }

        return null;
    }

    public boolean isInCountry(UUID playerUUID) {
        for (Country country : countries.values()) {
            if (country.getMembers().keySet().contains(playerUUID)) {
                return true;
            }
        }

        return false;
    }

    public int isValidCountryName(String countryName) {

        if (countryName == null) return 2;

        countryName = countryName.trim();

        for (Country country : countries.values()) {
            if (country.getName().trim().equalsIgnoreCase(countryName)) {
                return 1;
            }
        }

        if (countryName.length() < 3) return 3;
        if (countryName.length() > 24) return 4;

        if (!countryName.matches("[\\p{L} -]+")) return 5;

        if (countryName.contains("  ")) return 6;

        return 0;

    }

    public boolean hasPermission(UUID playerUUID, PlayerPermission permission) {

        Country country = getCountryByPlayer(playerUUID);

        if (country == null) {
            return false;
        }

        PlayerRole role = country.getRole(playerUUID);

        if (role == null) {
            return false;
        }

        return role.hasPermission(permission);

    }

    public boolean hasJoinRequest(UUID playerUUID, UUID countryUUID) {
        deleteExpiredJoinRequests();

        for (JoinRequest request : joinRequests) {
            if (request.getPlayerUUID().equals(playerUUID)
                    && request.getCountryUUID().equals(countryUUID)) {
                return true;
            }
        }

        return false;
    }

    public boolean hasInviteRequest(UUID playerUUID, UUID countryUUID) {
        deleteExpiredInviteRequests();

        for (InviteRequest request: inviteRequests) {
            if (request.getPlayerUUID().equals(playerUUID)
                    && request.getCountryUUID().equals(countryUUID)) {
                return true;
            }
        }

        return false;
    }

    private void deleteExpiredInviteRequests() {
        inviteRequests.removeIf(InviteRequest::isExpired);
    }

    private void deleteExpiredJoinRequests() {
        joinRequests.removeIf(JoinRequest::isExpired);
    }

}
