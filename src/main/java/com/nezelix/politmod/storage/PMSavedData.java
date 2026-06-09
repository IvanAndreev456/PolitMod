package com.nezelix.politmod.storage;

import com.nezelix.politmod.country.Country;
import com.nezelix.politmod.country.CountryManager;
import com.nezelix.politmod.pendings.InviteRequest;
import com.nezelix.politmod.permissionsandroles.PlayerRole;
import com.nezelix.politmod.pendings.JoinRequest;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;
import org.joml.Vector3f;

import java.util.*;

public class PMSavedData extends SavedData {

    private final CountryManager countryManager = new CountryManager();

    private final Set<UUID> bordersDisabledPlayers = new HashSet<>();

    public Set<UUID> getBordersDisabledPlayers() {
        return bordersDisabledPlayers;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {

        ListTag countriesTag = new ListTag();

        for (Country country : countryManager.getCountries()) {

            CompoundTag countryTag = new CompoundTag();

            countryTag.putUUID("id", country.getID());
            countryTag.putString("name", country.getName());
            countryTag.putUUID("owner", country.getOwner());

            ListTag membersTag = new ListTag();

            for (Map.Entry<UUID, PlayerRole> entry : country.getMembers().entrySet()) {
                CompoundTag memberTag = new CompoundTag();

                memberTag.putUUID("uuid", entry.getKey());
                memberTag.putString("role", entry.getValue().name());

                membersTag.add(memberTag);
            }

            countryTag.put("members", membersTag);

            ListTag claimsTag = new ListTag();

            for (ChunkPos chunk : country.getClaims()) {

                CompoundTag claimTag = new CompoundTag();

                claimTag.putLong("pos", chunk.toLong());

                claimsTag.add(claimTag);

            }

            countryTag.put("claims", claimsTag);

            countryTag.putDouble("balance", country.getBalance());

            if (country.getVector3f() != null) {
                countryTag.putFloat("colorR", country.getVector3f().x);
                countryTag.putFloat("colorG", country.getVector3f().y);
                countryTag.putFloat("colorB", country.getVector3f().z);
            }

            countriesTag.add(countryTag);

        }

        ListTag requestsTag = new ListTag();

        for (JoinRequest request : countryManager.getJoinRequests()) {

            CompoundTag requestTag = new CompoundTag();

            requestTag.putUUID("playerUUID", request.getPlayerUUID());
            requestTag.putUUID("countryUUID", request.getCountryUUID());
            requestTag.putLong("expiresAt", request.getExpiresAt());

            requestsTag.add(requestTag);

        }

        ListTag invitesTag = new ListTag();

        for (InviteRequest request : countryManager.getInviteRequests()) {

            CompoundTag requestTag = new CompoundTag();

            requestTag.putUUID("playerUUID", request.getPlayerUUID());
            requestTag.putUUID("countryUUID", request.getCountryUUID());
            requestTag.putLong("expiresAt", request.getExpiresAt());

            invitesTag.add(requestTag);

        }

        ListTag bordersDisabledTag = new ListTag();

        for (UUID uuid : bordersDisabledPlayers) {
            CompoundTag playerTag = new CompoundTag();
            playerTag.putUUID("uuid", uuid);
            bordersDisabledTag.add(playerTag);
        }

        tag.put("countries", countriesTag);
        tag.put("requests", requestsTag);
        tag.put("invites", invitesTag);
        tag.put("bordersDisabled", bordersDisabledTag);

        return tag;

    }

    public static PMSavedData load(CompoundTag tag, HolderLookup.Provider provider) {

        PMSavedData data = new PMSavedData();

        ListTag countriesTag = tag.getList("countries", Tag.TAG_COMPOUND);

        for (Tag t : countriesTag) {

            CompoundTag countryTag = (CompoundTag) t;

            UUID id = countryTag.getUUID("id");
            String name = countryTag.getString("name");
            UUID owner = countryTag.getUUID("owner");
            double balance = countryTag.getDouble("balance");

            Country country = new Country(id, name, owner);
            country.setBalance(balance);

            ListTag members = countryTag.getList("members", Tag.TAG_COMPOUND);

            for (Tag x : members) {

                CompoundTag memberTag = (CompoundTag) x;

                UUID uuid = memberTag.getUUID("uuid");
                String roleString = memberTag.getString("role");
                PlayerRole role = PlayerRole.valueOf(roleString);

                country.addMember(uuid, role);

            }

            ListTag claims = countryTag.getList("claims", Tag.TAG_COMPOUND);

            for (Tag x : claims) {

                CompoundTag claimTag = (CompoundTag) x;

                long pos = claimTag.getLong("pos");
                ChunkPos chunk = new ChunkPos(pos);

                country.addClaim(chunk);

            }

            if (countryTag.contains("colorR")
                    && countryTag.contains("colorG")
                    && countryTag.contains("colorB")) {

                float r = countryTag.getFloat("colorR");
                float g = countryTag.getFloat("colorG");
                float b = countryTag.getFloat("colorB");

                country.setVector3f(new Vector3f(r, g, b));
            }

            data.countryManager.addCountry(country);

        }

        ListTag requestsTag = tag.getList("requests", Tag.TAG_COMPOUND);

        for (Tag t : requestsTag) {

            CompoundTag requestTag = (CompoundTag) t;

            UUID playerUUID = requestTag.getUUID("playerUUID");
            UUID countryUUID = requestTag.getUUID("countryUUID");
            long expiresAt = requestTag.getLong("expiresAt");

            data.countryManager.createJoinRequest(playerUUID, countryUUID, expiresAt);

        }

        ListTag invitesTag = tag.getList("invites", Tag.TAG_COMPOUND);

        for (Tag t : invitesTag) {

            CompoundTag requestTag = (CompoundTag) t;

            UUID playerUUID = requestTag.getUUID("playerUUID");
            UUID countryUUID = requestTag.getUUID("countryUUID");
            long expiresAt = requestTag.getLong("expiresAt");

            data.countryManager.createInviteRequest(playerUUID, countryUUID, expiresAt);

        }

        ListTag bordersDisabledTag = tag.getList("bordersDisabled", Tag.TAG_COMPOUND);

        for (Tag t : bordersDisabledTag) {
            CompoundTag playerTag = (CompoundTag) t;
            data.bordersDisabledPlayers.add(playerTag.getUUID("uuid"));
        }

        return data;

    }

    public static PMSavedData get(ServerLevel level) {

        DimensionDataStorage storage = level.getDataStorage();

        return storage.computeIfAbsent(
                new SavedData.Factory<>(
                        PMSavedData::new,
                        PMSavedData::load
                ),
                "politmod"
        );

    }

    public CountryManager getCountryManager() {
        return countryManager;
    }
}
