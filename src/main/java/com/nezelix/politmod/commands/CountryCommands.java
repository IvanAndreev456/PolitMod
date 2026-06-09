package com.nezelix.politmod.commands;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.nezelix.politmod.borders.ChunkBorders;
import com.nezelix.politmod.borders.BorderEvents;
import com.nezelix.politmod.country.Country;
import com.nezelix.politmod.country.CountryManager;
import com.nezelix.politmod.pendings.InviteRequest;
import com.nezelix.politmod.permissionsandroles.PlayerPermission;
import com.nezelix.politmod.permissionsandroles.PlayerRole;
import com.nezelix.politmod.pendings.JoinRequest;
import com.nezelix.politmod.storage.PMSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import org.joml.Vector3f;

import java.util.*;

import static com.nezelix.politmod.borders.ChunkBorders.parseColor;
import static com.nezelix.politmod.commands.PMMessages.*;

public class CountryCommands {

    private static final Map<UUID, PendingTransfer> pendingTransfers = new HashMap<>();

    private record PendingTransfer(UUID targetUUID, long expiresAt) {}

    public static LiteralArgumentBuilder<CommandSourceStack> create() {

        return Commands.literal("country")
                .then(createCommand())
                .then(disbandCommand())
                .then(infoCommand())
                .then(joinCommand())
                .then(leaveCommand())
                .then(requestCommands()) //accept and deny
                .then(requestsCommand())
                .then(kickCommand())
                .then(transferCommand())
                .then(roleCommand())
                .then(inviteCommand())
                .then(invitesCommand())
                .then(claimCommand())
                .then(unclaimCommand())
                .then(hereCommand())
                .then(bordersCommand())
                .then(colorCommand())
                .then(Commands.literal(".")
                        .then(Commands.literal(",")
                                .then(Commands.literal("a")
                                        .then(Commands.literal("navalny")
                                                .executes( context -> {
                                                    ServerPlayer player = context.getSource().getPlayerOrException();

                                                    player.sendSystemMessage(
                                                            Component.literal("Навальный").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                                                    );

                                                    return 1;
                                                })
                                        )
                                )
                        )
                );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> createCommand() {
        return Commands.literal("create")
                .then(Commands.argument("name", StringArgumentType.greedyString())
                        .executes( context -> {

                            ServerPlayer player = context.getSource().getPlayerOrException();

                            PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                            CountryManager countryManager = savedData.getCountryManager();

                            if (countryManager.isInCountry(player.getUUID())) {
                                error(player, "Couldn't create a country. You're already in a country.");
                                return 0;
                            }

                            String countryName = StringArgumentType.getString(context, "name").trim();

                            if (countryName.isEmpty()) {
                                error(player, "Then name can't be empty.");
                                return 0;
                            }

                            int isValidCountryName = countryManager.isValidCountryName(countryName);

                            switch (isValidCountryName) {
                                case 0:
                                    // the name is valid
                                    break;

                                case 1:
                                    error(player, "Country with such a name already exists.");

                                    return 0;

                                case 2:
                                    error(player, "The name can't be empty.");

                                    return 0;

                                case 3:
                                    error(player, "The name is too short (at least 3 letters)");

                                    return 0;

                                case 4:
                                    error(player, "The name is too long (max. 24 letters).");

                                    return 0;

                                case 5:
                                    error(player, "The name of your country can contain only letters, dash (-) and spaces.");

                                    return 0;

                                case 6:
                                    error(player, "The name of your country cannot contain double spaces (  ).");

                                    return 0;

                            }

                            UUID uuid = UUID.randomUUID();

                            countryManager.createCountry(uuid, countryName, player.getUUID());

                            message(player, "Country created: " + countryName);

                            savedData.setDirty();

                            return 1;

                        })
                );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> disbandCommand() {
        return Commands.literal("disband")
                .executes( context -> {

                    ServerPlayer player = context.getSource().getPlayerOrException();

                    PMSavedData savedData = PMSavedData.get(player.serverLevel());
                    CountryManager countryManager = savedData.getCountryManager();

                    if (!countryManager.hasPermission(player.getUUID(), PlayerPermission.COUNTRY_DISBAND)) {

                        error(player, "You don't have permission to do this.");
                        return 0;

                    }

                    if (!countryManager.isInCountry(player.getUUID())) {

                        error(player, "You are not in a country.");
                        return 0;

                    }

                    Country country = countryManager.getCountryByPlayer(player.getUUID());

                    countryManager.deleteCountry(country.getID());

                    message(player, "Country disbanded: " + country.getName());

                    savedData.setDirty();

                    return 1;

                });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> infoCommand() {
        return Commands.literal("info")
                .then(Commands.argument("name", StringArgumentType.greedyString())
                        .suggests((context, builder) -> {

                            ServerPlayer commandPlayer = context.getSource().getPlayerOrException();

                            PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                            CountryManager countryManager = savedData.getCountryManager();

                            for (Country country : countryManager.getCountries()) {
                                builder.suggest(country.getName());
                            }

                            return builder.buildFuture();
                        })
                        .executes( context -> {

                            String countryName = StringArgumentType.getString(context, "name");

                            ServerPlayer player = context.getSource().getPlayerOrException();

                            PMSavedData savedData = PMSavedData.get(player.serverLevel());
                            CountryManager countryManager = savedData.getCountryManager();

                            Country country = countryManager.getCountryByName(countryName);

                            if (country == null) {
                                error(player, "Country not found.");
                                return 0;
                            }

                            infoCommandMessage(player, countryName, countryManager.getPlayerName(context, country.getOwner()), countryManager.getPlayersName(context, country.getMembers().keySet()));

                            return 1;

                        })
                );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> joinCommand() {
        return Commands.literal("join")
                .then(Commands.argument("name", StringArgumentType.greedyString())
                        .suggests((context, builder) -> {

                            ServerPlayer commandPlayer = context.getSource().getPlayerOrException();

                            PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                            CountryManager countryManager = savedData.getCountryManager();

                            for (Country country : countryManager.getCountries()) {
                                builder.suggest(country.getName());
                            }

                            return builder.buildFuture();
                        })
                        .executes( context -> {

                            ServerPlayer player = context.getSource().getPlayerOrException();

                            PMSavedData savedData = PMSavedData.get(player.serverLevel());
                            CountryManager countryManager = savedData.getCountryManager();

                            if (countryManager.isInCountry(player.getUUID())) {
                                error(player, "Couldn't send request to join a country. You're already in a country.");
                                return 0;
                            }

                            String countryName = StringArgumentType.getString(context, "name");

                            if (countryManager.getCountryByName(countryName) == null) {
                                error(player, "Country not found.");
                                return 0;
                            }

                            if (countryManager.getCountryByName(countryName).equals(countryManager.getCountryByPlayer(player.getUUID()))) {
                                error(player, "You cannot join the same country you are in.");
                                return 0;
                            }

                            UUID playerUUID = context.getSource().getPlayerOrException().getUUID();

                            UUID countryUUID = countryManager.getCountryByName(countryName).getID();

                            long expiresAt = System.currentTimeMillis() + 5 * 60_000;

                            countryManager.createJoinRequest(playerUUID, countryUUID, expiresAt);

                            savedData.setDirty();

                            UUID ownerUUID = countryManager.getCountry(countryUUID).getOwner();

                            ServerPlayer owner = context.getSource().getServer().getPlayerList().getPlayer(ownerUUID);

                            message(player, "Sent join request " + countryName + ".");

                            Component accept = Component.literal("[ACCEPT]")
                                    .withStyle(style -> style
                                            .withColor(ChatFormatting.GREEN)
                                            .withClickEvent(
                                                    new ClickEvent(
                                                            ClickEvent.Action.RUN_COMMAND, "/pm country request accept " + countryManager.getPlayerName(context, playerUUID)
                                                    )
                                            )
                                            .withHoverEvent(
                                                    new HoverEvent(
                                                            HoverEvent.Action.SHOW_TEXT,
                                                            Component.literal("Click to ")
                                                                    .append("ACCEPT").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                                                    )
                                            )
                                    );

                            Component deny = Component.literal("[DENY]")
                                    .withStyle(style -> style
                                            .withColor(ChatFormatting.RED)
                                            .withClickEvent(
                                                    new ClickEvent(
                                                            ClickEvent.Action.RUN_COMMAND, "/pm country request deny " + countryManager.getPlayerName(context, playerUUID)
                                                    )
                                            )
                                            .withHoverEvent(
                                                    new HoverEvent(
                                                            HoverEvent.Action.SHOW_TEXT,
                                                            Component.literal("Click to ")
                                                                    .append("DENY").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                                                    )
                                            )
                                    );

                            if (owner != null) {
                                owner.sendSystemMessage(
                                        prefix().copy().append(Component.literal(
                                                        countryManager.getPlayerName(context, playerUUID) + " wants to join your country. \n"
                                                )
                                                .append(accept)
                                                .append(" ")
                                                .append(deny))

                                );
                            }

                            return 1;
                        })
                );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> leaveCommand() {
        return Commands.literal("leave")
                .executes( context -> {

                    ServerPlayer player = context.getSource().getPlayerOrException();

                    PMSavedData savedData = PMSavedData.get(player.serverLevel());
                    CountryManager countryManager = savedData.getCountryManager();

                    if (!countryManager.isInCountry(player.getUUID())) {
                        error(player, "You are not in any country.");

                        return 0;
                    }

                    if (!countryManager.hasPermission(player.getUUID(), PlayerPermission.COUNTRY_LEAVE)) {
                        error(player, "You cannot leave your country.");

                        return 0;
                    }

                    Country leftCountry = countryManager.getCountryByPlayer(player.getUUID());

                    leftCountry.removeCitizen(player.getUUID());

                    message(player, "Left the country: " + leftCountry.getName());

                    savedData.setDirty();

                    return 1;
                });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> requestCommands() {
        return Commands.literal("request")
                .then(Commands.literal("accept")
                        .then(Commands.argument("playerNickname", StringArgumentType.string())
                                .suggests((context, builder) -> {

                                    ServerPlayer commandPlayer = context.getSource().getPlayerOrException();

                                    PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                                    CountryManager countryManager = savedData.getCountryManager();

                                    for (JoinRequest joinRequest : countryManager.getJoinRequests()) {
                                        String playerNickname = countryManager.getPlayerName(context, joinRequest.getPlayerUUID());

                                        builder.suggest(playerNickname);
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(context -> {
                                    ServerPlayer commandPlayer = context.getSource().getPlayerOrException();

                                    PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                                    CountryManager countryManager = savedData.getCountryManager();

                                    if (!countryManager.hasPermission(commandPlayer.getUUID(), PlayerPermission.COUNTRY_REQUEST)) {
                                        error(commandPlayer, "You don't have permission to do this.");

                                        return 0;
                                    }

                                    if (countryManager.getJoinRequests().isEmpty()) {
                                        error(commandPlayer, "There isn't any request.");

                                        return 0;
                                    }

                                    String playerNickname = StringArgumentType.getString(context, "playerNickname");

                                    GameProfile profile = context.getSource()
                                            .getServer()
                                            .getProfileCache()
                                            .get(playerNickname)
                                            .orElse(null);

                                    if (profile == null) {
                                        error(commandPlayer, "Player not found.");
                                        return 0;
                                    }

                                    UUID playerUUID = profile.getId();

                                    UUID ownerUUID = context.getSource()
                                            .getPlayerOrException()
                                            .getUUID();

                                    UUID countryUUID = countryManager.getCountryByOwner(ownerUUID).getID();

                                    if (!countryManager.hasJoinRequest(playerUUID, countryUUID)) {
                                        error(commandPlayer, "This player did not request to join your country.");
                                        return 0;
                                    }

                                    countryManager.deleteJoinRequest(playerUUID, countryUUID);

                                    countryManager.getCountryByOwner(ownerUUID).addCitizen(playerUUID);

                                    ServerPlayer acceptedPlayer = context.getSource().getServer().getPlayerList().getPlayer(playerUUID);

                                    if (acceptedPlayer == null) {
                                        return 1;
                                    }

                                    message(acceptedPlayer, "Your request was accepted.");

                                    for (UUID x : countryManager.getCountry(countryUUID).getMembers().keySet()) {
                                        if (context.getSource().getServer().getPlayerList().getPlayer(x).equals(acceptedPlayer)) {
                                            continue;
                                        }

                                        if (context.getSource().getServer().getProfileCache().get(x).isPresent()) {
                                            ServerPlayer player1 = context.getSource().getServer().getPlayerList().getPlayer(x);

                                            message(player1, "Player " + acceptedPlayer.getName().getString() + " joined your country.");

                                        }
                                    }

                                    savedData.setDirty();

                                    return 1;
                                })
                        )
                )
                .then(Commands.literal("deny")
                        .then(Commands.argument("playerNickname", StringArgumentType.string())
                                .suggests((context, builder) -> {

                                    ServerPlayer commandPlayer = context.getSource().getPlayerOrException();

                                    PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                                    CountryManager countryManager = savedData.getCountryManager();

                                    for (JoinRequest joinRequest : countryManager.getJoinRequests()) {
                                        String playerNickname = countryManager.getPlayerName(context, joinRequest.getPlayerUUID());

                                        builder.suggest(playerNickname);
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(context -> {

                                    ServerPlayer commandPlayer = context.getSource().getPlayerOrException();

                                    PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                                    CountryManager countryManager = savedData.getCountryManager();

                                    if (!countryManager.hasPermission(commandPlayer.getUUID(), PlayerPermission.COUNTRY_REQUEST)) {
                                        error(commandPlayer, "You don't have permission to do this.");

                                        return 0;
                                    }

                                    if (countryManager.getJoinRequests().isEmpty()) {
                                        error(commandPlayer, "There are no requests.");

                                        return 0;
                                    }

                                    String playerNickname = StringArgumentType.getString(context, "playerNickname");

                                    GameProfile profile = context.getSource()
                                            .getServer()
                                            .getProfileCache()
                                            .get(playerNickname)
                                            .orElse(null);

                                    if (profile == null) {
                                        error(commandPlayer, "Player not found.");
                                        return 0;
                                    }

                                    UUID playerUUID = profile.getId();

                                    UUID ownerUUID = context.getSource()
                                            .getPlayerOrException()
                                            .getUUID();

                                    UUID countryUUID = countryManager.getCountryByOwner(ownerUUID).getID();

                                    if (!countryManager.hasJoinRequest(playerUUID, countryUUID)) {
                                        error(commandPlayer, "This player did not request to join your country.");
                                        return 0;
                                    }

                                    countryManager.deleteJoinRequest(playerUUID, countryUUID);

                                    ServerPlayer acceptedPlayer = context.getSource().getServer().getPlayerList().getPlayer(playerUUID);

                                    if (acceptedPlayer == null) {
                                        return 1;
                                    }

                                    message(acceptedPlayer, "Your request was denied.");

                                    savedData.setDirty();

                                    return 1;
                                })
                        )
                );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> requestsCommand() {
        return Commands.literal("requests")
                .executes( context -> {

                    ServerPlayer player = context.getSource().getPlayerOrException();

                    PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                    CountryManager countryManager = savedData.getCountryManager();

                    if (!countryManager.hasPermission(player.getUUID(), PlayerPermission.COUNTRY_REQUESTS)) {
                        error(player, "You don't have permission to do this.");

                        return 0;
                    }

                    if (countryManager.getJoinRequests().isEmpty()) {
                        error(player, "There are no requests.");

                        return 0;
                    }

                    UUID countryUUID = countryManager.getCountryByPlayer(player.getUUID()).getID();

                    Component component = prefix().copy().append(Component.literal("Join Requests: \n"));

                    boolean first = true;
                    boolean found = false;

                    for (JoinRequest request : countryManager.getJoinRequests()) {
                        if (request.getCountryUUID().equals(countryUUID)) {

                            String requestPlayerName = countryManager.getPlayerName(context, request.getPlayerUUID());

                            Component accept = Component.literal("[ACCEPT]")
                                    .withStyle(style -> style
                                            .withColor(ChatFormatting.GREEN)
                                            .withClickEvent(
                                                    new ClickEvent(
                                                            ClickEvent.Action.RUN_COMMAND,
                                                            "/pm country request accept " + requestPlayerName
                                                    )
                                            )
                                            .withHoverEvent(
                                                    new HoverEvent(
                                                            HoverEvent.Action.SHOW_TEXT,
                                                            Component.literal("Click to ")
                                                                    .append("ACCEPT").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                                                    )
                                            )
                                    );

                            Component deny = Component.literal("[DENY]")
                                    .withStyle(style -> style
                                            .withColor(ChatFormatting.RED)
                                            .withClickEvent(
                                                    new ClickEvent(
                                                            ClickEvent.Action.RUN_COMMAND,
                                                            "/pm country request deny " + requestPlayerName
                                                    )
                                            )
                                            .withHoverEvent(
                                                    new HoverEvent(
                                                            HoverEvent.Action.SHOW_TEXT,
                                                            Component.literal("Click to ")
                                                                    .append("DENY").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                                                    )
                                            )
                                    );

                            if (!first) {
                                component = component.copy()
                                        .append(Component.literal("\n"));
                            }

                            first = false;

                            component = component
                                    .copy()
                                    .append(Component.literal(requestPlayerName + " "))
                                    .append(accept)
                                    .append(Component.literal(" "))
                                    .append(deny);

                            found = true;
                        }
                    }

                    if (!found) {
                        error(player, "There are no requests for your country");
                        return 0;
                    }

                    player.sendSystemMessage(component);

                    return 1;
                });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> kickCommand() {

        return Commands.literal("kick")
                .then(Commands.argument("playerNickname", StringArgumentType.string())
                        .suggests((context, builder) -> {

                            ServerPlayer player = context.getSource().getPlayerOrException();

                            PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                            CountryManager countryManager = savedData.getCountryManager();

                            Country country = countryManager.getCountryByPlayer(player.getUUID());

                            if (country == null) {
                                return builder.buildFuture();
                            }

                            for (UUID memberUUID : country.getMembers().keySet()) {
                                builder.suggest(countryManager.getPlayerName(context, memberUUID));
                            }

                            return builder.buildFuture();
                        })
                        .executes(context -> {
                            return kickPlayer(context, null);
                        })
                        .then(Commands.argument("reason", StringArgumentType.greedyString())
                                .executes( context -> {

                                    String reasonText = StringArgumentType.getString(context, "reason").trim();
                                    return kickPlayer(context, reasonText);

                                })
                        )
                );

    }

    private static int kickPlayer(CommandContext<CommandSourceStack> context, String reason) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();

        PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
        CountryManager countryManager = savedData.getCountryManager();

        if (!countryManager.hasPermission(player.getUUID(), PlayerPermission.COUNTRY_KICK)) {
            error(player, "You don't have permission to do this.");
            return 0;
        }

        if (!countryManager.isInCountry(player.getUUID())) {
            error(player, "You are not in a country.");
            return 0;
        }

        String kickedPlayerNickname = StringArgumentType.getString(context, "playerNickname");

        GameProfile kickedPlayerProfile = context.getSource().getServer().getProfileCache().get(kickedPlayerNickname).orElse(null);

        if (kickedPlayerProfile == null) {
            error(player, "Player not found.");
            return 0;
        }

        if (!countryManager.getCountryByPlayer(player.getUUID()).getMembers().keySet().contains(kickedPlayerProfile.getId())) {
            error(player, "This player is not in your country");
            return 0;
        }

        if (kickedPlayerProfile.getId().equals(player.getUUID())) {
            error(player, "You cannot kick yourself.");
            return 0;
        }

        String reasonText = reason == null ? "" : reason.trim();

        Country country = countryManager.getCountryByPlayer(player.getUUID());

        UUID countryUUID = country.getID();

        if (context.getSource().getServer().getProfileCache().get(kickedPlayerNickname) == null) {
            error(player, "The player doesn't exist");
            return 0;
        }

        GameProfile kickedPlayer = context.getSource().getServer().getProfileCache().get(kickedPlayerNickname).orElse(null);

        country.removeMember(kickedPlayer.getId());

        if (kickedPlayerProfile.getId().equals(countryManager.getCountry(countryUUID).getOwner())) {
            error(player, "You cannot kick the ruler of the country.");
            return 0;
        }

        ServerPlayer messagePlayer = context.getSource()
                .getServer()
                .getPlayerList()
                .getPlayerByName(kickedPlayerNickname);

        if (messagePlayer != null) {
            if (reasonText == null || reasonText.isEmpty()) {
                message(messagePlayer, "You were kicked from " + countryManager.getCountry(countryUUID).getName() + ".");
            } else {
                message(messagePlayer, "You were kicked from " + countryManager.getCountry(countryUUID).getName() + ". Reason: " + reasonText);
            }
        }

        for (UUID x : countryManager.getCountry(countryUUID).getMembers().keySet()) {
            if (context.getSource().getServer().getProfileCache().get(x).isPresent()) {
                ServerPlayer player1 = context.getSource().getServer().getPlayerList().getPlayer(x);

                if (kickedPlayerProfile != null) {
                    if (reasonText == null || reasonText.isEmpty()) {
                        message(player1, "Player " + kickedPlayerNickname + " was kicked from your country.");
                    } else {
                        message(player1, "Player " + kickedPlayerNickname + " was kicked from your country. Reason: " + reasonText);
                    }
                }

            }
        }

        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> transferCommand() {
        return Commands.literal("transfer")
                .then(Commands.argument("playerNickname", StringArgumentType.string())
                        .suggests((context, builder) -> {

                            ServerPlayer player = context.getSource().getPlayerOrException();

                            PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                            CountryManager countryManager = savedData.getCountryManager();

                            Country country = countryManager.getCountryByPlayer(player.getUUID());

                            if (country == null) {
                                return builder.buildFuture();
                            }

                            for (UUID memberUUID : country.getMembers().keySet()) {
                                builder.suggest(countryManager.getPlayerName(context, memberUUID));
                            }

                            return builder.buildFuture();
                        })
                        .executes(context -> {

                            ServerPlayer player = context.getSource().getPlayerOrException();

                            PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                            CountryManager countryManager = savedData.getCountryManager();

                            if (!countryManager.hasPermission(player.getUUID(), PlayerPermission.COUNTRY_TRANSFER)) {
                                error(player, "You don't have permission to do this.");
                                return 0;
                            }

                            if (!countryManager.isInCountry(player.getUUID())) {
                                error(player, "You are not in a country.");
                                return 0;
                            }

                            String playerNickname = StringArgumentType.getString(context, "playerNickname");

                            GameProfile transferedPlayer = context.getSource().getServer().getProfileCache().get(playerNickname).orElse(null);

                            if (transferedPlayer == null) {
                                error(player, "Player not found.");
                                return 0;
                            }

                            if (!countryManager.getCountryByPlayer(player.getUUID()).getMembers().keySet().contains(transferedPlayer.getId())) {
                                error(player, "This player is not in your country");
                                return 0;
                            }

                            if (transferedPlayer.getId().equals(player.getUUID())) {
                                error(player, "You cannot transfer power to yourself.");
                                return 0;
                            }

                            Component confirm = Component.literal("[CONFIRM]")
                                    .withStyle(style -> style
                                            .withColor(ChatFormatting.BLUE)
                                            .withBold(true)
                                            .withClickEvent(
                                                    new ClickEvent(
                                                            ClickEvent.Action.RUN_COMMAND, "/pm country transfer " + playerNickname + " confirm"
                                                    )
                                            )
                                            .withHoverEvent(
                                                    new HoverEvent(
                                                            HoverEvent.Action.SHOW_TEXT, Component.literal("Click to ").append(Component.literal("CONFIRM").withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD))
                                                    )
                                            )
                                    );

                            player.sendSystemMessage(
                                    prefix().copy()
                                            .append("Are you sure you want to transfer power to " + playerNickname + "? You have 60 seconds to confirm.\n")
                                            .append(confirm)
                            );

                            long expiresAt = System.currentTimeMillis() + 60_000;

                            pendingTransfers.put(
                                    player.getUUID(),
                                    new PendingTransfer(transferedPlayer.getId(), expiresAt)
                            );

                            return 1;
                        })
                        .then(Commands.literal("confirm")
                                .executes(context -> {
                                    ServerPlayer player = context.getSource().getPlayerOrException();

                                    PMSavedData savedData = PMSavedData.get(player.serverLevel());
                                    CountryManager countryManager = savedData.getCountryManager();

                                    if (!countryManager.hasPermission(player.getUUID(), PlayerPermission.COUNTRY_TRANSFER)) {
                                        error(player, "You don't have permission to do this.");
                                        return 0;
                                    }

                                    Country country = countryManager.getCountryByPlayer(player.getUUID());

                                    if (country == null) {
                                        error(player, "You are not in a country.");
                                        return 0;
                                    }

                                    String playerNickname = StringArgumentType.getString(context, "playerNickname");

                                    GameProfile profile = context.getSource()
                                            .getServer()
                                            .getProfileCache()
                                            .get(playerNickname)
                                            .orElse(null);

                                    if (profile == null) {
                                        error(player, "Player not found.");
                                        return 0;
                                    }

                                    GameProfile transferedPlayer = context.getSource()
                                            .getServer()
                                            .getProfileCache()
                                            .get(playerNickname)
                                            .orElse(null);

                                    PendingTransfer pendingTransfer = pendingTransfers.get(player.getUUID()); //pendingTransfers pendingTransfers

                                    if (pendingTransfer == null) {
                                        error(player, "You don't have any pending transfer. Write the transfer command again.");
                                        return 0;
                                    }

                                    if (System.currentTimeMillis() > pendingTransfer.expiresAt()) {
                                        pendingTransfers.remove(player.getUUID());
                                        error(player, "Transfer confirmation expired. Write the transfer command again.");
                                        return 0;
                                    }

                                    if (transferedPlayer == null) {
                                        error(player, "Player not found.");
                                        return 0;
                                    }

                                    if (!pendingTransfer.targetUUID().equals(transferedPlayer.getId())) {
                                        error(player, "This confirmation does not match your pending transfer.");
                                        return 0;
                                    }

                                    if (!country.getMembers().containsKey(transferedPlayer.getId())) {
                                        error(player, "This player is not in your country.");
                                        return 0;
                                    }

                                    if (transferedPlayer.getId().equals(player.getUUID())) {
                                        error(player, "You cannot transfer power to yourself.");
                                        return 0;
                                    }

                                    country.setRole(transferedPlayer.getId(), PlayerRole.RULER);
                                    country.setRole(player.getUUID(), PlayerRole.CITIZEN);
                                    country.setOwner(transferedPlayer.getId());

                                    pendingTransfers.remove(player.getUUID());

                                    savedData.setDirty();

                                    message(player, "You transferred power to " + playerNickname + ".");

                                    ServerPlayer newOwner = context.getSource()
                                            .getServer()
                                            .getPlayerList()
                                            .getPlayer(transferedPlayer.getId());

                                    if (newOwner != null) {
                                        message(newOwner, "You are now the ruler of " + country.getName() + ".");
                                    }

                                    List<UUID> notNeeded = List.of(transferedPlayer.getId(), player.getUUID());

                                    for (UUID x : country.getMembers().keySet()) {
                                        if (context.getSource().getServer().getProfileCache().get(x).orElse(null) == null) {
                                            continue;
                                        }
                                        if (notNeeded.contains(context.getSource().getServer().getProfileCache().get(x).orElse(null).getId())) {
                                            continue;
                                        }
                                        if (context.getSource().getServer().getProfileCache().get(x).isPresent()) {
                                            ServerPlayer member = context.getSource().getServer().getPlayerList().getPlayer(x);

                                            if (member != null) {
                                                message(member, "Player " + newOwner.getName() + " is now the ruler of your country.");
                                            }

                                        }
                                    }

                                    return 1;
                                })
                        )
                );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> roleCommand() {
        return Commands.literal("role")
                .then(Commands.literal("get")
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();

                            PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                            CountryManager countryManager = savedData.getCountryManager();

                            if (!countryManager.isInCountry(player.getUUID())) {
                                error(player, "You are not in a country.");
                                return 0;
                            }

                            Country country = countryManager.getCountryByPlayer(player.getUUID());

                            message(player, "Your role: " + country.getRole(player.getUUID()).toString() + ".");

                            return 1;
                        })
                        .then(Commands.argument("player", StringArgumentType.string())
                                .suggests((context, builder) -> {

                                    ServerPlayer player = context.getSource().getPlayerOrException();

                                    PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                                    CountryManager countryManager = savedData.getCountryManager();

                                    Country country = countryManager.getCountryByPlayer(player.getUUID());

                                    if (country == null) {
                                        return builder.buildFuture();
                                    }

                                    for (UUID memberUUID : country.getMembers().keySet()) {
                                        builder.suggest(countryManager.getPlayerName(context, memberUUID));
                                    }

                                    return builder.buildFuture();
                                })
                                .executes(context -> {

                                    ServerPlayer player = context.getSource().getPlayerOrException();

                                    PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                                    CountryManager countryManager = savedData.getCountryManager();

                                    if (!countryManager.isInCountry(player.getUUID())) {
                                        error(player, "You are not in a country.");
                                        return 0;
                                    }

                                    String rolePlayerNickname = StringArgumentType.getString(context, "player");

                                    GameProfile rolePlayerProfile = context.getSource().getServer().getProfileCache().get(rolePlayerNickname).orElse(null);

                                    if (rolePlayerProfile == null) {
                                        error(player, "Player not found.");
                                        return 0;
                                    }

                                    if (!countryManager.getCountryByPlayer(player.getUUID()).getMembers().keySet().contains(rolePlayerProfile.getId())) {
                                        error(player, "Player is not in your country.");
                                        return 0;
                                    }

                                    Country country = countryManager.getCountryByPlayer(rolePlayerProfile.getId());

                                    if (rolePlayerProfile.getId().equals(country.getOwner())) {
                                        message(player, "Your role: " + country.getRole(player.getUUID()));
                                        return 1;
                                    }

                                    message(player, rolePlayerNickname + "'s role: " + country.getRole(rolePlayerProfile.getId()).toString() + ".");

                                    return 1;

                                })
                        )
                )
                .then(Commands.literal("set")
                        .then(Commands.argument("player", StringArgumentType.string())
                                .suggests((context, builder) -> {

                                    ServerPlayer player = context.getSource().getPlayerOrException();

                                    PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                                    CountryManager countryManager = savedData.getCountryManager();

                                    Country country = countryManager.getCountryByPlayer(player.getUUID());

                                    if (country == null) {
                                        return builder.buildFuture();
                                    }

                                    for (UUID memberUUID : country.getMembers().keySet()) {
                                        builder.suggest(countryManager.getPlayerName(context, memberUUID));
                                    }

                                    return builder.buildFuture();
                                })
                                .then(Commands.argument("role", StringArgumentType.string())
                                        .suggests((context, builder) -> {

                                            for (PlayerRole role : PlayerRole.values()) {
                                                if (role.equals(PlayerRole.RULER)) {
                                                    continue;
                                                }
                                                builder.suggest(role.toString());
                                            }

                                            return builder.buildFuture();
                                        })
                                        .executes(context -> {

                                            ServerPlayer player = context.getSource().getPlayerOrException();

                                            PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                                            CountryManager countryManager = savedData.getCountryManager();

                                            final Map<PlayerRole, Integer> roleLevels= Map.of(
                                                    PlayerRole.RULER, 4,
                                                    PlayerRole.COUNSELOR, 3,
                                                    PlayerRole.MINISTER, 2,
                                                    PlayerRole.OFFICER, 1,
                                                    PlayerRole.CITIZEN, 0
                                            );

                                            if (!countryManager.hasPermission(player.getUUID(), PlayerPermission.COUNTRY_ROLE_MANAGE)) {
                                                error(player, "You don't permission to do this.");
                                                return 0;
                                            }

                                            if (!countryManager.isInCountry(player.getUUID())) {
                                                error(player, "You are not in a country.");
                                                return 0;
                                            }

                                            String changedRolePlayerNickname = StringArgumentType.getString(context, "player");

                                            GameProfile changedRolePlayerProfile = context.getSource().getServer().getProfileCache().get(changedRolePlayerNickname).orElse(null);

                                            if (changedRolePlayerProfile == null) {
                                                error(player, "Player not found.");
                                                return 0;
                                            }

                                            if (!countryManager.getCountryByPlayer(player.getUUID()).getMembers().keySet().contains(changedRolePlayerProfile.getId())) {
                                                error(player, "Player is not in your country.");
                                                return 0;
                                            }

                                            String roleString = StringArgumentType.getString(context, "role");

                                            PlayerRole role;

                                            try {
                                                role = PlayerRole.valueOf(roleString.toUpperCase());
                                            } catch (IllegalArgumentException e) {
                                                error(player, "Invalid role.");
                                                return 0;
                                            }

                                            if (role.equals(PlayerRole.RULER)) {
                                                error (player, "You cannot set to player RULER role.");
                                                return 0;
                                            }

                                            Country country = countryManager.getCountryByPlayer(player.getUUID());

                                            if (roleLevels.get(country.getRole(player.getUUID())) <= roleLevels.get(role)) {
                                                error(player, "You cannot change someone's role to higher one than yours.");
                                                return 0;
                                            }

                                            PlayerRole lastRole = country.getRole(changedRolePlayerProfile.getId());

                                            UUID changedRolePlayerUUID = changedRolePlayerProfile.getId();

                                            if (changedRolePlayerProfile.getId().equals(country.getOwner())) {
                                                error(player, "You cannot change the ruler's role. Use transfer command instead.");
                                                return 0;
                                            }

                                            if (lastRole.equals(role)) {
                                                message(player, "Player already has this role.");
                                                return 0;
                                            }

                                            ServerPlayer changedRolePlayer = context.getSource().getServer().getPlayerList().getPlayer(changedRolePlayerUUID);

                                            country.setRole(changedRolePlayerUUID, role);

                                            savedData.setDirty();

                                            if (changedRolePlayer != null) {
                                                message(changedRolePlayer, "Your role was changed from " + lastRole + " to " + roleString + ".");
                                            }

                                            for (UUID x : country.getMembers().keySet()) {
                                                ServerPlayer messagedPlayer = context.getSource().getServer().getPlayerList().getPlayer(x);

                                                if (messagedPlayer == null) {
                                                    continue;
                                                }

                                                if (messagedPlayer.getUUID().equals(changedRolePlayerUUID)) {
                                                    continue;
                                                }

                                                message(messagedPlayer, countryManager.getPlayerName(context, changedRolePlayer.getUUID()) + "'s role was changed from " + lastRole + " to " + roleString + ".");
                                            }

                                            return 1;
                                        })
                                )
                        )
                );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> inviteCommand() {
        return Commands.literal("invite")
                .then(Commands.argument("playerNickname", StringArgumentType.string())
                        .suggests((context, builder) -> {
                            for (ServerPlayer x : context.getSource().getServer().getPlayerList().getPlayers()) {
                                builder.suggest(x.getScoreboardName());
                            }

                            return builder.buildFuture();
                        })
                        .executes(context -> {
                            ServerPlayer sender = context.getSource().getPlayerOrException();

                            PMSavedData savedData = PMSavedData.get(sender.serverLevel());
                            CountryManager countryManager = savedData.getCountryManager();

                            if (!countryManager.hasPermission(sender.getUUID(), PlayerPermission.COUNTRY_INVITE)) {
                                error(sender, "You don't have permission to invite players.");
                                return 0;
                            }

                            Country country = countryManager.getCountryByPlayer(sender.getUUID());

                            if (country == null) {
                                error(sender, "You are not in a country.");
                                return 0;
                            }

                            String playerNickname = StringArgumentType.getString(context, "playerNickname");

                            ServerPlayer invitedPlayer = context.getSource()
                                    .getServer()
                                    .getPlayerList()
                                    .getPlayerByName(playerNickname);

                            if (invitedPlayer == null) {
                                error(sender, "Player is not online.");
                                return 0;
                            }

                            if (countryManager.isInCountry(invitedPlayer.getUUID())) {
                                error(sender, "This player is already in a country.");
                                return 0;
                            }

                            long expiresAt = System.currentTimeMillis() + 5 * 60_000;

                            countryManager.createInviteRequest(invitedPlayer.getUUID(), country.getID(), expiresAt);
                            savedData.setDirty();

                            Component accept = Component.literal("[ACCEPT]")
                                    .withStyle(style -> style
                                            .withColor(ChatFormatting.GREEN)
                                            .withClickEvent(new ClickEvent(
                                                    ClickEvent.Action.RUN_COMMAND,
                                                    "/pm country invite accept " + country.getName()
                                            ))
                                            .withHoverEvent(
                                                    new HoverEvent(
                                                            HoverEvent.Action.SHOW_TEXT,
                                                            Component.literal("Click to ")
                                                                    .append("ACCEPT").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                                                    )
                                            )
                                    );

                            Component deny = Component.literal("[DENY]")
                                    .withStyle(style -> style
                                            .withColor(ChatFormatting.RED)
                                            .withClickEvent(new ClickEvent(
                                                    ClickEvent.Action.RUN_COMMAND,
                                                    "/pm country invite deny " + country.getName()
                                            ))
                                            .withHoverEvent(
                                                    new HoverEvent(
                                                            HoverEvent.Action.SHOW_TEXT,
                                                            Component.literal("Click to ")
                                                                    .append("DENY").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                                                    )
                                            )
                                    );

                            invitedPlayer.sendSystemMessage(
                                    prefix().copy()
                                            .append("You were invited to join " + country.getName() + ".\n")
                                            .append(accept)
                                            .append(" ")
                                            .append(deny)
                            );

                            message(sender, "Invite sent to " + invitedPlayer.getScoreboardName() + ".");

                            return 1;
                        })
                )
                .then(Commands.literal("accept")
                        .then(Commands.argument("country", StringArgumentType.greedyString())
                                .suggests((context, builder) -> {

                                    PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                                    CountryManager countryManager = savedData.getCountryManager();

                                    for (Country country : countryManager.getCountries()) {
                                        builder.suggest(country.getName());
                                    }

                                    return builder.buildFuture();
                                })
                                .executes(context -> {

                                    ServerPlayer player = context.getSource().getPlayerOrException();

                                    PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                                    CountryManager countryManager = savedData.getCountryManager();

                                    if (countryManager.isInCountry(player.getUUID())) {
                                        message(player, "First you should leave your country before you enter another.");
                                        return 0;
                                    }

                                    String countryName = StringArgumentType.getString(context, "country");

                                    Country country = countryManager.getCountryByName(countryName);

                                    if (country == null) {
                                        message(player, "Country does not exist.");
                                        return 0;
                                    }

                                    if (!countryManager.hasInviteRequest(player.getUUID(), country.getID())) {
                                        message(player, "You don't have any invite requests from that country.");
                                        return 0;
                                    }

                                    InviteRequest invite = countryManager.getInviteRequest(player.getUUID(), country.getID());

                                    if (invite.isExpired()) {
                                        error(player, "This invite has expired.");
                                        return 0;
                                    }

                                    countryManager.deleteInviteRequest(player.getUUID(), country.getID());

                                    country.addMember(player.getUUID(), PlayerRole.CITIZEN);

                                    savedData.setDirty();

                                    if (player != null) {
                                        message(player, "Joined country: " + country.getName());
                                    }

                                    for (UUID x : country.getMembers().keySet()) {
                                        ServerPlayer member = context.getSource().getServer().getPlayerList().getPlayer(x);
                                        if (member == null) {
                                            continue;
                                        }
                                        if (member.getUUID().equals(player.getUUID())) {
                                            continue;
                                        }
                                        if (member != null) {
                                            message(member, "Player " + player.getScoreboardName() + " joined your country.");
                                        }
                                    }

                                    List<PlayerRole> permittedRoles = new ArrayList<>();

                                    for (PlayerRole role : PlayerRole.values()) {
                                        if (role.hasPermission(PlayerPermission.COUNTRY_INVITE)) {
                                            permittedRoles.add(role);
                                        }
                                    }

                                    for (Map.Entry<UUID, PlayerRole> entry : country.getMembers().entrySet()) {
                                        if (permittedRoles.contains(entry.getValue())) {
                                            ServerPlayer member = context.getSource().getServer().getPlayerList().getPlayer(entry.getKey());
                                            if (member != null) {
                                                message (member, "Request to " + player.getScoreboardName() + " was accepted.");
                                            }
                                        }
                                    }

                                    return 1;

                                })
                        )
                )
                .then(Commands.literal("deny")
                        .then(Commands.argument("country", StringArgumentType.greedyString())
                                .suggests((context, builder) -> {

                                    PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                                    CountryManager countryManager = savedData.getCountryManager();

                                    for (Country country : countryManager.getCountries()) {
                                        builder.suggest(country.getName());
                                    }

                                    return builder.buildFuture();
                                })
                                .executes(context -> {

                                    ServerPlayer player = context.getSource().getPlayerOrException();

                                    PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                                    CountryManager countryManager = savedData.getCountryManager();

                                    if (countryManager.isInCountry(player.getUUID())) {
                                        message(player, "First you should leave your country before you enter another.");
                                        return 0;
                                    }

                                    String countryName = StringArgumentType.getString(context, "country");

                                    Country country = countryManager.getCountryByName(countryName);

                                    if (country == null) {
                                        message(player, "Country does not exist.");
                                        return 0;
                                    }

                                    if (!countryManager.hasInviteRequest(player.getUUID(), country.getID())) {
                                        message(player, "You don't have any invite requests from that country.");
                                        return 0;
                                    }

                                    InviteRequest invite = countryManager.getInviteRequest(player.getUUID(), country.getID());

                                    if (invite.isExpired()) {
                                        error(player, "This invite has expired.");
                                        return 0;
                                    }

                                    countryManager.deleteInviteRequest(player.getUUID(), country.getID());

                                    savedData.setDirty();
                                    
                                    List<PlayerRole> permittedRoles = new ArrayList<>();
                                    
                                    for (PlayerRole role : PlayerRole.values()) {
                                        if (role.hasPermission(PlayerPermission.COUNTRY_INVITE)) {
                                            permittedRoles.add(role);
                                        }
                                    }

                                    for (Map.Entry<UUID, PlayerRole> entry : country.getMembers().entrySet()) {
                                        if (permittedRoles.contains(entry.getValue())) {
                                            ServerPlayer member = context.getSource().getServer().getPlayerList().getPlayer(entry.getKey());
                                            if (member != null) {
                                                message (member, "Request to " + player.getScoreboardName() + " was denied.");
                                            }
                                        }
                                    }

                                    return 1;

                                })
                        )
                );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> invitesCommand() {
        return Commands.literal("invites")
                .executes(context -> {

                    ServerPlayer player = context.getSource().getPlayerOrException();

                    PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                    CountryManager countryManager = savedData.getCountryManager();

                    if (countryManager.getInviteRequests().isEmpty()) {
                        error(player, "There are no invites.");
                        return 0;
                    }

                    Component component = prefix().copy()
                            .append(Component.literal("Invite Requests: \n"));

                    boolean first = true;
                    boolean found = false;

                    for (InviteRequest request : countryManager.getInviteRequests()) {
                        if (request.getPlayerUUID().equals(player.getUUID())) {

                            Country inviteCountry = countryManager.getCountry(request.getCountryUUID());

                            if (inviteCountry == null) {
                                continue;
                            }

                            Component accept = Component.literal("[ACCEPT]")
                                    .withStyle(style -> style
                                            .withColor(ChatFormatting.GREEN)
                                            .withClickEvent(
                                                    new ClickEvent(
                                                            ClickEvent.Action.RUN_COMMAND,
                                                            "/pm country invite accept " + inviteCountry.getName()
                                                    )
                                            )
                                            .withHoverEvent(
                                                    new HoverEvent(
                                                            HoverEvent.Action.SHOW_TEXT,
                                                            Component.literal("Click to ")
                                                                    .append(Component.literal("ACCEPT")
                                                                            .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
                                                    )
                                            )
                                    );

                            Component deny = Component.literal("[DENY]")
                                    .withStyle(style -> style
                                            .withColor(ChatFormatting.RED)
                                            .withClickEvent(
                                                    new ClickEvent(
                                                            ClickEvent.Action.RUN_COMMAND,
                                                            "/pm country invite deny " + inviteCountry.getName()
                                                    )
                                            )
                                            .withHoverEvent(
                                                    new HoverEvent(
                                                            HoverEvent.Action.SHOW_TEXT,
                                                            Component.literal("Click to ")
                                                                    .append(Component.literal("DENY")
                                                                            .withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
                                                    )
                                            )
                                    );

                            if (!first) {
                                component = component.copy().append(Component.literal("\n"));
                            }

                            first = false;

                            component = component.copy()
                                    .append(Component.literal(inviteCountry.getName() + " "))
                                    .append(accept)
                                    .append(Component.literal(" "))
                                    .append(deny);

                            found = true;
                        }
                    }

                    if (!found) {
                        error(player, "There are no invites for you.");
                        return 0;
                    }

                    player.sendSystemMessage(component);

                    return 1;
                });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> claimCommand() {
        return Commands.literal("claim")
                .executes(context -> {

                    ServerPlayer player = context.getSource().getPlayerOrException();

                    PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                    CountryManager countryManager = savedData.getCountryManager();

                    if (!countryManager.hasPermission(player.getUUID(), PlayerPermission.COUNTRY_CLAIM)) {
                        error(player, "You don't have permission to do this.");
                        return 0;
                    }

                    Country country = countryManager.getCountryByPlayer(player.getUUID());

                    if (country == null) {
                        error(player, "You are not in a country.");
                        return 0;
                    }

                    ChunkPos chunk = player.chunkPosition();

                    Country ownerCountry = countryManager.getCountryByChunk(chunk);

                    if (ownerCountry != null) {
                        if (ownerCountry.getID().equals(ownerCountry.getID())) {
                            message(player, "This chunk is already claimed by your country.");
                        } else {
                            error(player, "This chunk is already claimed by " + ownerCountry.getName() + ".");
                        }
                        return 0;
                    }

                    countryManager.claimChunk(country.getID(), chunk);

                    savedData.setDirty();

                    message(player, "Claimed this chunk for " + country.getName() + ".");

                    return 1;

                });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> unclaimCommand() {
        return Commands.literal("unclaim")
                .executes(context -> {

                    ServerPlayer player = context.getSource().getPlayerOrException();

                    PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                    CountryManager countryManager = savedData.getCountryManager();

                    if (!countryManager.hasPermission(player.getUUID(), PlayerPermission.COUNTRY_CLAIM)) {
                        error(player, "You don't have permission to do this.");
                        return 0;
                    }

                    Country country = countryManager.getCountryByPlayer(player.getUUID());

                    if (country == null) {
                        error(player, "You are not in a country.");
                        return 0;
                    }

                    ChunkPos chunk = player.chunkPosition();

                    Country ownerCountry = countryManager.getCountryByChunk(chunk);

                    if (ownerCountry == null) {
                        message(player, "This chunk is not claimed");
                        return 0;
                    } else if (!ownerCountry.getID().equals(countryManager.getCountryByPlayer(player.getUUID()))) {
                        message(player, "This chunk belongs to " + ownerCountry.getName() + ".");
                        return 0;
                    }

                    countryManager.unclaimChunk(country.getID(), chunk);

                    savedData.setDirty();

                    message(player, "Unclaimed this chunk.");

                    return 1;

                });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> hereCommand() {
        return Commands.literal("here")
                .executes(context -> {

                    ServerPlayer player = context.getSource().getPlayerOrException();

                    PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                    CountryManager countryManager = savedData.getCountryManager();

                    ChunkPos chunk = player.chunkPosition();

                    Country ownerCountry = countryManager.getCountryByChunk(chunk);

                    if (ownerCountry == null) {
                        message(player, "This chunk is not claimed.");
                        return 0;
                    }

                    if (ownerCountry.getID().equals(countryManager.getCountryByPlayer(player.getUUID()).getID())) {
                        message(player, "You are in territory of your country.");
                        return 0;
                    }

                    message(player, "You are in territory of " + ownerCountry.getName() + ".");

                    return 1;

                });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> bordersCommand() {
        return Commands.literal("borders")
            .executes(context -> {

                ServerPlayer player = context.getSource().getPlayerOrException();

                PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                CountryManager countryManager = savedData.getCountryManager();

                ChunkBorders.showCountryBorders(player, countryManager.getCountryByPlayer(player.getUUID()));

                message(player, "(testing) Borders of chunk");

                return 1;

            })
            .then(Commands.literal("on")
                    .executes(context -> {

                        ServerPlayer player = context.getSource().getPlayerOrException();

                        PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                        CountryManager countryManager = savedData.getCountryManager();

                        if (!savedData.getBordersDisabledPlayers().contains(player.getUUID())) {
                            error(player, "Border display is already enabled");
                            return 0;
                        }

                        savedData.getBordersDisabledPlayers().remove(player.getUUID());
                        savedData.setDirty();

                        message(player, "Border display is enabled.");

                        return 1;

                    })
            )
            .then(Commands.literal("off")
                    .executes(context -> {

                        ServerPlayer player = context.getSource().getPlayerOrException();

                        PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                        CountryManager countryManager = savedData.getCountryManager();

                        if (savedData.getBordersDisabledPlayers().contains(player.getUUID())) {
                            error(player, "Border display is already disabled");
                            return 0;
                        }

                        savedData.getBordersDisabledPlayers().add(player.getUUID());
                        savedData.setDirty();

                        message(player, "Border display is disabled.");

                        return 1;

                    })
            );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> colorCommand() {
        return Commands.literal("color")
                .then(Commands.argument("color", StringArgumentType.string())
                        .suggests((context, builder) -> {
                            builder.suggest("red");
                            builder.suggest("green");
                            builder.suggest("blue");
                            builder.suggest("yellow");
                            builder.suggest("cyan");
                            builder.suggest("purple");
                            builder.suggest("orange");
                            builder.suggest("white");

                            return builder.buildFuture();
                        })
                        .executes(context -> {

                            ServerPlayer player = context.getSource().getPlayerOrException();

                            PMSavedData savedData = PMSavedData.get(context.getSource().getLevel());
                            CountryManager countryManager = savedData.getCountryManager();

                            if (!countryManager.hasPermission(player.getUUID(), PlayerPermission.COUNTRY_BORDERS_COLOR)) {
                                error(player, "You don't have permission to do this.");
                                return 0;
                            }

                            if (!countryManager.isInCountry(player.getUUID())) {
                                error(player, "You are not in a country.");
                                return 0;
                            }

                            String colorString = StringArgumentType.getString(context, "color");

                            Vector3f color;

                            try {
                                color = parseColor(colorString);
                            } catch (Exception e) {
                                error(player, "Invalid color.");
                                return 0;
                            }

                            countryManager.getCountryByPlayer(player.getUUID()).setVector3f(color);

                            savedData.setDirty();

                            message(player, "Set borders to " + colorString + " color.");

                            return 1;
                        })
                );
    }

}
