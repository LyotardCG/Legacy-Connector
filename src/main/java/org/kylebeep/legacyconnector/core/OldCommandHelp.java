package org.kylebeep.legacyconnector.core;

import com.mojang.brigadier.CommandDispatcher;
import java.util.function.Function;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/** {@code /help <command>} for legacy commands: it told the usage the command itself gives, where the game's own help only knows "[args]". */
public final class OldCommandHelp {
    private OldCommandHelp() {}

    /** Adds the command to the server's {@code /help}; {@code usage} is the line shown in red, as the legacy help command threw it. */
    public static void add(CommandDispatcher<CommandSourceStack> dispatcher, String name, Function<CommandSourceStack, Component> usage) {
        var help = dispatcher.getRoot().getChild("help");
        if (help == null) return;
        help.addChild(Commands.literal(name).executes(ctx -> {
            ctx.getSource().sendFailure(usage.apply(ctx.getSource()));
            return 0;
        }).build());
    }
}
