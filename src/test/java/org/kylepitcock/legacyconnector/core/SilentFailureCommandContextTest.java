package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.StringRange;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The verdict of the server self test's result consumer check: one call with the dispatcher's parsed context passes, anything else fails. */
class SilentFailureCommandContextTest {

    private static CommandContext<String> parsed() {
        CommandDispatcher<String> d = new CommandDispatcher<>();
        d.register(LiteralArgumentBuilder.<String>literal("time").then(LiteralArgumentBuilder.<String>literal("query")
                .then(LiteralArgumentBuilder.<String>literal("gametime").executes(c -> 1))));
        return d.parse(SilentFailureChecks.CONTEXT_PROBE_COMMAND, "src").getContext().build(SilentFailureChecks.CONTEXT_PROBE_COMMAND);
    }

    @Test
    void theParsedContextPasses() {
        assertEquals(List.of(), SilentFailureChecks.contextProblems(1, parsed()));
    }

    @Test
    void aSourceOnlyContextOrAMissedCallFails() {
        CommandContext<String> bare = new CommandContext<>("src", "", Map.of(), null, null, List.of(), StringRange.at(0), null, null, false);
        assertTrue(SilentFailureChecks.contextProblems(1, bare).get(0).contains("did not apply"));
        assertTrue(SilentFailureChecks.contextProblems(0, null).get(0).contains("0 times"));
        assertTrue(SilentFailureChecks.contextProblems(2, parsed()).get(0).contains("2 times"));
    }
}
