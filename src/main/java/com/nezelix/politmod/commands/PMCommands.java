package com.nezelix.politmod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.nezelix.politmod.country.Country;
import com.nezelix.politmod.country.CountryManager;
import com.nezelix.politmod.requests.JoinRequest;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.UUID;

public class PMCommands {

    private static final CountryManager countryManager = new CountryManager();

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(createRootCommand("politmod"));
        dispatcher.register(createRootCommand("pm"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> createRootCommand(String name) {
        return Commands.literal(name)
                .then(Commands.literal("country")
                        .then(Commands.literal("create")
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes( context -> {

                                            String countryName = StringArgumentType.getString(context,  "name");

                                            ServerPlayer player = context.getSource().getPlayerOrException();

                                            countryManager.createCountry(countryName, player.getUUID());

                                            context.getSource().sendSuccess(
                                                    () -> Component.literal("Country created: " + countryName),
                                                    false
                                            );

                                            return 1;

                                        })
                                )
                        )
                        .then(Commands.literal("delete")
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .suggests((context, builder) -> {

                                            for (Country country : countryManager.getCountries()) {
                                                builder.suggest(country.getName());
                                            }

                                            return builder.buildFuture();
                                        })
                                        .executes( context -> {

                                            String countryName = StringArgumentType.getString(context, "name");

                                            Country country = countryManager.getCountryByName(countryName);

                                            countryManager.deleteCountry(country.getID());

                                            context.getSource().sendSuccess(
                                                    () -> Component.literal("Country created " + country.getName()),
                                            false);

                                            return 1;

                                        })
                                )
                        )
                        .then(Commands.literal("info")
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .suggests((context, builder) -> {

                                            for (Country country : countryManager.getCountries()) {
                                                builder.suggest(country.getName());
                                            }

                                            return builder.buildFuture();
                                        })
                                        .executes( context -> {

                                            String countryName = StringArgumentType.getString(context, "name");

                                            Country country = countryManager.getCountryByName(countryName);

                                            context.getSource().sendSuccess(
                                                    () -> Component.literal( "Information:\nName: " + countryName + "\nOwner: " + countryManager.getPlayerName(context, country.getOwner()) + "\nCitizens: " + countryManager.getPlayersName(context, country.getMembers().keySet())),
                                                    false
                                            );

                                            return 1;

                                        })
                                )
                        )
                        .then(Commands.literal("join")
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .suggests((context, builder) -> {

                                            for (Country country : countryManager.getCountries()) {
                                                builder.suggest(country.getName());
                                            }

                                            return builder.buildFuture();
                                        })
                                        .executes( context -> {

                                            String countryName = StringArgumentType.getString(context, "name");

                                            UUID playerUUID = context.getSource().getPlayerOrException().getUUID();

                                            UUID countryUUID = countryManager.getCountryByName(countryName).getID();

                                            countryManager.createJoinRequest(playerUUID, countryUUID);

                                            UUID ownerUUID = countryManager.getCountry(countryUUID).getOwner();

                                            ServerPlayer owner = context.getSource().getServer().getPlayerList().getPlayer(ownerUUID);

                                            Component accept = Component.literal("[ACCEPT]")
                                                    .withStyle(style -> style
                                                            .withColor(ChatFormatting.GREEN)
                                                            .withClickEvent(
                                                                    new ClickEvent(
                                                                            ClickEvent.Action.RUN_COMMAND, "/pm country request join accept " + countryManager.getPlayerName(context, playerUUID)
                                                                    )
                                                            )
                                                    );

                                            Component deny = Component.literal("[DENY]")
                                                    .withStyle(style -> style
                                                            .withColor(ChatFormatting.RED)
                                                            .withClickEvent(
                                                                    new ClickEvent(
                                                                            ClickEvent.Action.RUN_COMMAND, "/pm country request join deny " + countryManager.getPlayerName(context, playerUUID)
                                                                    )
                                                            )
                                                    );

                                            if (owner != null) {
                                                owner.sendSystemMessage(
                                                        Component.literal(
                                                                countryManager.getPlayerName(context, playerUUID) + " wants to join your country. \n"
                                                        )
                                                                .append(accept)
                                                                .append(" ")
                                                                .append(deny)
                                                );
                                            }

                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("request")
                                .then(Commands.literal("join")
                                        .then(Commands.literal("accept")
                                                .then(Commands.argument("playerNickname", StringArgumentType.string())
                                                        .suggests((context, builder) -> {
                                                            for (JoinRequest joinRequest : countryManager.getJoinRequests().values()) {
                                                                String playerNickname = countryManager.getPlayerName(context, joinRequest.getPlayerUUID());

                                                                builder.suggest(playerNickname);
                                                            }
                                                            return builder.buildFuture();
                                                        })
                                                        .executes(context -> {
                                                            String playerNickname = StringArgumentType.getString(context, "playerNickname");

                                                            UUID playerUUID = context.getSource()
                                                                    .getServer()
                                                                    .getProfileCache()
                                                                    .get(playerNickname)
                                                                    .orElse(null)
                                                                    .getId();

                                                            UUID ownerUUID = context.getSource()
                                                                    .getPlayerOrException()
                                                                    .getUUID();

                                                            UUID countryUUID = countryManager.getCountryByOwner(ownerUUID).getID();

                                                            countryManager.deleteJoinRequest(playerUUID, countryUUID);

                                                            countryManager.getCountryByOwner(ownerUUID).addCitizen(playerUUID);

                                                            ServerPlayer player = context.getSource().getServer().getPlayerList().getPlayer(playerUUID);

                                                            player.sendSystemMessage(
                                                                    Component.literal("Your request was accepted.")
                                                            );

                                                            return 1;
                                                        })
                                                )
                                        )
                                        .then(Commands.literal("deny")
                                                .then(Commands.argument("playerNickname", StringArgumentType.string())
                                                        .suggests((context, builder) -> {
                                                            for (JoinRequest joinRequest : countryManager.getJoinRequests().values()) {
                                                                String playerNickname = countryManager.getPlayerName(context, joinRequest.getPlayerUUID());

                                                                builder.suggest(playerNickname);
                                                            }
                                                            return builder.buildFuture();
                                                        })
                                                        .executes(context -> {
                                                            String playerNickname = StringArgumentType.getString(context, "playerNickname");

                                                            UUID playerUUID = context.getSource()
                                                                    .getServer()
                                                                    .getProfileCache()
                                                                    .get(playerNickname)
                                                                    .orElse(null)
                                                                    .getId();

                                                            UUID ownerUUID = context.getSource()
                                                                    .getPlayerOrException()
                                                                    .getUUID();

                                                            UUID countryUUID = countryManager.getCountryByOwner(ownerUUID).getID();

                                                            countryManager.deleteJoinRequest(playerUUID, countryUUID);

                                                            ServerPlayer player = context.getSource().getServer().getPlayerList().getPlayer(playerUUID);

                                                            player.sendSystemMessage(
                                                                    Component.literal("Your request was denied.")
                                                            );

                                                            return 1;
                                                        })
                                                )
                                        )
                                )
                        )
                );
    }
}
