package legacyconnector.v1_6_4.net.minecraft.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.logging.Logger;

import org.junit.jupiter.api.Test;

import org.kylepitcock.legacyconnector.compat.jdk.ReflectionCompat;

/** 1.6.4 mods take {@code LogAgent}'s logger by reflection, under 1.6.4's name ({@code serverLogger}, SRG {@code field_98242_a}). */
class LogAgentTest {
    @Test
    void theLoggerIsTheField164Named() throws Exception {
        Logger logger = Logger.getLogger("lc-test");
        LogAgent agent = new LogAgent(logger);
        Field f = ReflectionCompat.getDeclaredField(LogAgent.class, "serverLogger");
        ReflectionCompat.setAccessible(f, true);
        assertSame(logger, ReflectionCompat.get(f, agent));
        // 1.6.4's order: serverLogger, logFile, loggerName, loggerPrefix (the shared world agent comes after them)
        assertEquals(Arrays.asList("serverLogger", "logFile", "loggerName", "loggerPrefix"),
                Arrays.stream(LogAgent.class.getDeclaredFields()).map(Field::getName).limit(4).toList());
        // a mod that sets the logger is written to
        Logger other = Logger.getLogger("lc-test-other");
        f.set(agent, other);
        assertSame(other, agent.func_120013_a());
    }

    @Test
    void the164ConstructorNamesItsLogger() {
        LogAgent agent = new LogAgent("lc-test-named", "[x]", "x.log");
        assertEquals("lc-test-named", agent.func_120013_a().getName());
    }
}
