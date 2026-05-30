package com.nezelix.politmod.country;

import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.event.level.NoteBlockEvent;

import java.util.*;

public class Country {

    private UUID id;
    private String name;
    private UUID owner;
    private Map<UUID, PlayerRole> members;
    private Set<ChunkPos> claims;
    private double balance;

    public Country(String name, UUID owner) {

        this.id = UUID.randomUUID();

        this.name = name;

        this.owner = owner;

        this.members = new HashMap<>();
        this.members.put(owner, PlayerRole.RULER);

        this.claims = new HashSet<>();

        this.balance = 0;

    }

    // Getters

    public UUID getID() {
        return id;
    }

    public String getName() {
        return name;
    }

    public UUID getOwner() {
        return owner;
    }

    public Map<UUID, PlayerRole> getMembers() {
        return members ;
    }

    public Set<ChunkPos> getClaims() {
        return claims;
    }

    public double getBalance() {
        return balance;
    }

    // Setters

    public void setName(String name) {
        this.name = name;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
    }

    public void setBalance(double balance) {
        this.balance = balance;
    }

    // Citizens

    public void addCitizen(UUID playerUUID) {
        members.put(playerUUID, PlayerRole.CITIZEN);
    }

    public void removeCitizen(UUID playerUUID) {
        members.remove(playerUUID, PlayerRole.CITIZEN);
    }

    public PlayerRole getRole(UUID playerUUID) {
        return members.get(playerUUID);
    }

    public void setRole(UUID playerUUID, PlayerRole role) {
        members.replace(playerUUID, role);
    }

    public boolean hasRole(UUID playerUUID, PlayerRole role) {
        return members.get(playerUUID) == role;

    }

    // Claims

    public void addClaim(ChunkPos chunk) {
        claims.add(chunk);
    }

    public void removeClaim(ChunkPos chunk) {
        claims.remove(chunk);
    }

}
