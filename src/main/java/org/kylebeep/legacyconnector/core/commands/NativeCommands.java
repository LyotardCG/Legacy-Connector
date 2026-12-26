package org.kylebeep.legacyconnector.core.commands;

import java.util.function.Consumer;
import java.util.function.IntPredicate;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/** Runs a command line of a legacy mod in the game's own dispatcher: the vanilla commands and other mods' are only there. */
public final class NativeCommands {
    private NativeCommands() {}

    /** A legacy sender as a source: where it is, what it may do, and its messages go to {@code out}. */
    public static CommandSourceStack source(MinecraftServer server, ServerLevel level, Vec3 at, Entity entity, int permission, String name, boolean feedback,
            Consumer<Component> out) {
        CommandSource messages = new CommandSource() {
            @Override
            public void sendSystemMessage(Component message) {
                out.accept(message);
            }

            @Override
            public boolean acceptsSuccess() {
                return feedback;
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return feedback;
            }
        };
        String shown = name == null ? "Server" : name;
        return new CommandSourceStack(messages, at, entity == null ? Vec2.ZERO : entity.getRotationVector(), level, permission, shown,
                entity == null ? Component.literal(shown) : entity.getDisplayName(), server, entity);
    }

    /** The highest permission level a legacy sender says yes to. */
    public static int permission(IntPredicate allowed) {
        for (int level = 4; level > 0; level--) if (allowed.test(level)) return level;
        return 0;
    }

    /** {@code line} without its slash: one of its own ("/set" of WorldEdit's "//set") belongs to the name. How often the command succeeded (as the old handlers answered). From another thread it runs on the server's, uncounted. */
    public static int run(CommandSourceStack source, String line) {
        MinecraftServer server = source.getServer();
        if (!server.isSameThread()) {
            server.execute(() -> server.getCommands().performPrefixedCommand(source, "/" + line));
            return 0;
        }
        int[] done = {0};
        server.getCommands().performPrefixedCommand(source.withCallback((context, success, result) -> {
            if (success) done[0]++;
        }), "/" + line);
        return done[0];
    }

    /** Whether the game takes the command (without its slash) as it is, from the first word to the last. */
    public static <S> boolean understands(com.mojang.brigadier.CommandDispatcher<S> dispatcher, S source, String command) {
        var parsed = dispatcher.parse(command, source);
        return !parsed.getReader().canRead() && parsed.getContext().getLastChild().getCommand() != null;
    }
}
