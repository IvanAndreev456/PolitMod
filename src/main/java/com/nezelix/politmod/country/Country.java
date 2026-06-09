package com.nezelix.politmod.country;

import com.nezelix.politmod.permissionsandroles.PlayerRole;
import net.minecraft.world.level.ChunkPos;
import org.joml.Vector3f;

import java.util.*;

public class Country {

    private UUID id;
    private String name;
    private UUID owner;
    private Map<UUID, PlayerRole> members;
    private Set<ChunkPos> claims;
    private double balance;
    private Vector3f color;

    public Country(UUID id, String name, UUID owner) {

        this.id = id;

        this.name = name;

        this.owner = owner;

        this.members = new HashMap<>();
        this.members.put(owner, PlayerRole.RULER);

        this.claims = new HashSet<>();

        this.balance = 0;

        this.color = null;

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

    public void addMember (UUID playerUUID, PlayerRole role) {
        members.put(playerUUID, role);
    }

    public void addCitizen(UUID playerUUID) {
        members.put(playerUUID, PlayerRole.CITIZEN);
    }

    public void removeMember(UUID playerUUID) {
        members.remove(playerUUID);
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

    public Vector3f getVector3f() {
        return color;
    }

    public void setVector3f(Vector3f newColor) {
        this.color = newColor;
    }
}
