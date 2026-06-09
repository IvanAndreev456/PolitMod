package com.nezelix.politmod.borders;

import com.nezelix.politmod.country.Country;
import com.nezelix.politmod.country.CountryManager;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import org.joml.Vector3f;

import java.util.Map;
import java.util.Set;

public class ChunkBorders {

    private static final double STEP = 0.5;
    private static final double Y_OFFSET = 0.15;
    private static final Map<String, Vector3f> COLORS = Map.of(
            "red", new Vector3f(1f, 0f, 0f),
            "green", new Vector3f(0f, 1f, 0f),
            "blue", new Vector3f(0f, 0f, 1f),
            "yellow", new Vector3f(1f, 1f, 0f),
            "cyan", new Vector3f(0f, 1f, 1f),
            "purple", new Vector3f(1f, 0f, 1f),
            "orange", new Vector3f(1f, 0.5f, 0f),
            "white", new Vector3f(1f, 1f, 1f),
            "gray", new Vector3f(0.5f, 0.5f, 0.5f),
            "black", new Vector3f(0f, 0f, 0f)
    );

    public static void showCountryBorders(ServerPlayer player, Country country) {
        Set<ChunkPos> claims = country.getClaims();

        for (ChunkPos chunk : claims) {
            showChunkOuterBorders(player, country, chunk, claims);
        }
    }

    private static void showChunkOuterBorders(ServerPlayer player, Country country, ChunkPos chunk, Set<ChunkPos> claims) {
        double minX = chunk.getMinBlockX();
        double maxX = chunk.getMaxBlockX() + 1;
        double minZ = chunk.getMinBlockZ();
        double maxZ = chunk.getMaxBlockZ() + 1;

        boolean north = !claims.contains(new ChunkPos(chunk.x, chunk.z - 1));
        boolean south = !claims.contains(new ChunkPos(chunk.x, chunk.z + 1));
        boolean west = !claims.contains(new ChunkPos(chunk.x - 1, chunk.z));
        boolean east = !claims.contains(new ChunkPos(chunk.x + 1, chunk.z));

        if (north) {
            for (double x = minX; x <= maxX; x += STEP) {
                spawnParticle(player, country, x, minZ);
            }
        }

        if (south) {
            for (double x = minX; x <= maxX; x += STEP) {
                spawnParticle(player, country, x, maxZ);
            }
        }

        if (west) {
            for (double z = minZ; z <= maxZ; z += STEP) {
                spawnParticle(player, country, minX, z);
            }
        }

        if (east) {
            for (double z = minZ; z <= maxZ; z += STEP) {
                spawnParticle(player, country, maxX, z);
            }
        }
    }

    private static void spawnParticle(ServerPlayer player, Country country, double x, double z) {
        ServerLevel level = player.serverLevel();

        int blockX = (int) Math.floor(x);
        int blockZ = (int) Math.floor(z);

        int y = level.getHeight(
                Heightmap.Types.WORLD_SURFACE,
                blockX,
                blockZ
        );

        level.sendParticles(
                player,
                getCountryParticle(country),
                true,
                x,
                y + Y_OFFSET,
                z,
                1,
                0, 0, 0,
                0
        );
    }

    public static void showVisibleBorders(ServerPlayer player, CountryManager countryManager, int radius ) {

        ChunkPos playerChunk = player.chunkPosition();

        for (Country country : countryManager.getCountries()) {
            Set<ChunkPos> claims = country.getClaims();

            for (ChunkPos chunk : claims) {
                int dx = Math.abs(chunk.x - playerChunk.x);
                int dz = Math.abs(chunk.z - playerChunk.z);

                if (dx > radius || dz > radius) {
                    continue;
                }

                showChunkOuterBorders(player, country, chunk, claims);
            }
        }

    }

    private static DustParticleOptions getCountryParticle(Country country) {

        if (country.getVector3f() != null) {
            return new DustParticleOptions(
                    country.getVector3f(),
                    1.2f
            );
        }

        int hash = country.getID().hashCode();

        float r = ((hash >> 16) & 255) / 255.0f;
        float g = ((hash >> 8) & 255) / 255.0f;
        float b = (hash & 255) / 255.0f;

        r = Math.max(r, 0.25f);
        g = Math.max(g, 0.25f);
        b = Math.max(b, 0.25f);

        return new DustParticleOptions(
                new Vector3f(r, g, b),
                1.2f
        );
    }

    public static Vector3f parseColor(String input) {

        input = input.toLowerCase();

        if (COLORS.containsKey(input)) {
            return COLORS.get(input);
        }

        if (input.startsWith("#")) {
            return hexToVector3f(input);
        }

        throw new IllegalArgumentException("Unknown color");

    }

    private static Vector3f hexToVector3f(String hex) {

        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        }

        if (!hex.matches("[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException("Invalid HEX color");
        }


        int rgb = Integer.parseInt(hex, 16);

        float r = ((rgb >> 16) & 255) / 255f;
        float g = ((rgb >> 8) & 255) / 255f;
        float b = (rgb & 255) / 255f;

        return new Vector3f(r, g, b);

    }

}