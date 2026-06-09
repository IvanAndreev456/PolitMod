package com.nezelix.politmod.commands;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class PMMessages {

    public static Component prefix() {
        return Component.literal("[").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("PM").withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD))
                .append(Component.literal("] ").withStyle(ChatFormatting.GRAY));
    }

    public static void message(ServerPlayer player, String message) {
        player.sendSystemMessage(
                prefix().copy().append(Component.literal(message).withStyle(ChatFormatting.WHITE))
        );
    }

    public static void messageUnprefixed(ServerPlayer player, String message) {
        player.sendSystemMessage(
                Component.literal(message).withStyle(ChatFormatting.WHITE)
        );
    }

    public static void error(ServerPlayer player, String message) {
        player.sendSystemMessage(
                prefix().copy().append(Component.literal(message).withStyle(ChatFormatting.RED))
        );
    }

    public static void infoCommandMessage(ServerPlayer player, String countryName, String ownerName, String citizenNames) {
        player.sendSystemMessage(
                prefix().copy().append(Component.literal("Information: \n").withStyle(ChatFormatting.WHITE))
                        .append(Component.literal("|| ").withStyle(ChatFormatting.DARK_GRAY).append(Component.literal("Name: ").withStyle(ChatFormatting.GRAY)).append(Component.literal(countryName + "\n").withStyle(ChatFormatting.WHITE)))
                        .append(Component.literal("|| ").withStyle(ChatFormatting.DARK_GRAY).append(Component.literal("Owner: ").withStyle(ChatFormatting.GRAY)).append(Component.literal(ownerName + "\n").withStyle(ChatFormatting.WHITE)))
                        .append(Component.literal("|| ").withStyle(ChatFormatting.DARK_GRAY).append(Component.literal("Citizens: ").withStyle(ChatFormatting.GRAY)).append(Component.literal(citizenNames).withStyle(ChatFormatting.WHITE)))
        );
    }

}
