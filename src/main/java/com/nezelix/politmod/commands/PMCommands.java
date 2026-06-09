package com.nezelix.politmod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import static com.nezelix.politmod.commands.CountryCommands.create;

public class PMCommands {

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(createRootCommand("politmod"));
        dispatcher.register(createRootCommand("pm"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> createRootCommand(String name) {
        return Commands.literal(name)
                .then(create());
    }
}
