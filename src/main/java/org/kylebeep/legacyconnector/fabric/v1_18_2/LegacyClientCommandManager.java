package org.kylebeep.legacyconnector.fabric.v1_18_2;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

/**
 * Fabric API's {@code ClientCommandManager} of client command api v1 (gone since 1.19): one dispatcher for the whole game, which mods filled while they
 * started. 1.19 makes a dispatcher per connection; what this one holds goes into each.
 */
public final class LegacyClientCommandManager {
    public static final CommandDispatcher<FabricClientCommandSource> DISPATCHER = new CommandDispatcher<>();

    static {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (CommandNode<FabricClientCommandSource> command : DISPATCHER.getRoot().getChildren()) dispatcher.getRoot().addChild(command);
        });
    }

    private LegacyClientCommandManager() {}

    public static LiteralArgumentBuilder<FabricClientCommandSource> literal(String name) {
        return LiteralArgumentBuilder.literal(name);
    }

    public static <T> RequiredArgumentBuilder<FabricClientCommandSource, T> argument(String name, ArgumentType<T> type) {
        return RequiredArgumentBuilder.argument(name, type);
    }
}
