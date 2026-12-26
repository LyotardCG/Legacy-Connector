package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.Deque;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.ServerFunctionManager;

/** 1.17 to 1.20.1's {@code CommandFunction.Entry}: one step of a function a mod makes itself ({@link CommandFunctionCompat#function}). */
public interface FunctionEntry1201 {
    void execute(ServerFunctionManager manager, CommandSourceStack source, Deque<Object> queue, int limit, int depth, FunctionTrace1201 trace);
}
