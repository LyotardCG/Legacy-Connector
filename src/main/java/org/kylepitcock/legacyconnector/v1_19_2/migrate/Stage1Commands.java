package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/**
 * Forward stage C (1.19.2 -> 1.20.1), stage 1 rows for commands, the network and chat (forward/1.19.2/mc-calls.tsv). Each method stands for a 1.19.2
 * member the translated code called; the comment names it.
 */
public final class Stage1Commands {
    private Stage1Commands() {}

    /** {@code CommandSourceStack.sendSuccess(Component, boolean)}: 1.20 takes a supplier. */
    public static void sendSuccess(CommandSourceStack source, Component message, boolean broadcast) {
        source.sendSuccess(() -> message, broadcast);
    }

    /** {@code ServerGamePacketListenerImpl.connection} (a public field in 1.19.2, protected in the common listener since 1.20.2). */
    public static Connection connection(ServerGamePacketListenerImpl listener) {
        return listener.getConnection();
    }
}
