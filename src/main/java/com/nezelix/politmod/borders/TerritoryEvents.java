package com.nezelix.politmod.borders;

import com.nezelix.politmod.country.Country;
import com.nezelix.politmod.country.CountryManager;
import com.nezelix.politmod.storage.PMSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class TerritoryEvents {

    private static int tickCounter = 0;

    private static final Map<UUID, UUID> lastTerritory = new HashMap<>();

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        tickCounter++;

        if (tickCounter < 10) {
            return;
        }

        tickCounter = 0;

        for (ServerLevel level : event.getServer().getAllLevels()) {
            PMSavedData savedData = PMSavedData.get(level);
            CountryManager countryManager = savedData.getCountryManager();

            for (ServerPlayer player : level.players()) {
                Country country = countryManager.getCountryByChunk(player.chunkPosition());

                UUID currentTerritory = country == null ? null : country.getID();
                UUID previousTerritory = lastTerritory.get(player.getUUID());

                if (Objects.equals(currentTerritory, previousTerritory)) {
                    continue;
                }

                lastTerritory.put(player.getUUID(), currentTerritory);

                if (country == null) {
                    player.displayClientMessage(
                            Component.literal("You entered ")
                                    .withStyle(ChatFormatting.GRAY)
                                    .append(Component.literal("wilderness")
                                            .withStyle(ChatFormatting.WHITE)),
                            true
                    );
                } else {
                    Vector3f color = country.getVector3f();

                    Component countryName = Component.literal(country.getName());

                    if (color != null) {
                        countryName = countryName.copy().withStyle(style ->
                                style.withColor(vectorToTextColor(color))
                        );
                    } else {
                        countryName = countryName.copy().withStyle(ChatFormatting.YELLOW);
                    }

                    player.displayClientMessage(
                            Component.literal("You entered ")
                                    .withStyle(ChatFormatting.GRAY)
                                    .append(countryName),
                            true
                    );
                }
            }
        }
    }

    private static TextColor vectorToTextColor(Vector3f color) {
        int r = (int) (color.x * 255);
        int g = (int) (color.y * 255);
        int b = (int) (color.z * 255);

        int rgb = (r << 16) | (g << 8) | b;

        return TextColor.fromRgb(rgb);
    }
}
