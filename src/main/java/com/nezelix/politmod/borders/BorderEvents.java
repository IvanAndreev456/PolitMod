package com.nezelix.politmod.borders;

import com.nezelix.politmod.country.Country;
import com.nezelix.politmod.country.CountryManager;
import com.nezelix.politmod.storage.PMSavedData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public class BorderEvents {

    private static int tickCounter = 0;

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        tickCounter++;

        if (tickCounter < 5) {
            return;
        }

        tickCounter = 0;

        for (ServerLevel level : event.getServer().getAllLevels()) {
            PMSavedData savedData = PMSavedData.get(level);
            CountryManager countryManager = savedData.getCountryManager();

            for (ServerPlayer player : level.players()) {
                if (savedData.getBordersDisabledPlayers().contains(player.getUUID())) {
                    continue;
                }

                ChunkBorders.showVisibleBorders(player, countryManager, 4);
            }

        }
    }
}
