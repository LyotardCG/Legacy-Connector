package org.kylebeep.legacyconnector.v1_16_5.migrate;

import java.util.ArrayDeque;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.ServerFunctionManager;

/**
 * {@code CommandFunction.Entry} up to 1.16.5: one step of a function, run with the function manager. Mods make functions of their own from entries
 * ({@code new CommandFunction(id, entries)}); 1.21.1's functions are made of entry actions, so each entry becomes one
 * ({@link Misc1165#commandFunction}).
 */
public interface FunctionEntry1165 {
    /** {@code queue}: the steps 1.16.5 still had to run (an entry that calls a function put them first); {@code limit}: the longest it may get. */
    void execute(ServerFunctionManager manager, CommandSourceStack source, ArrayDeque<Object> queue, int limit);
}
