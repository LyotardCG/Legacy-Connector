package org.kylebeep.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import javax.script.Invocable;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import org.junit.jupiter.api.Test;

class ScriptEngineCompatTest {
    @Test void missingPlatformProviderFallsBackAndLoadsCallerClasses() throws Exception {
        var manager = new ScriptEngineManager(null);
        var engine = ScriptEngineCompat.getEngineByName(manager, "Nashorn");
        assertNotNull(engine);
        assertEquals(42, ((Number) engine.eval("Java.type('" + Probe.class.getName() + "').value()")).intValue());
        assertNull(ScriptEngineCompat.getEngineByName(manager, "not-a-real-engine"));
    }

    @Test void everyLookupOfJava8FindsTheEngine() throws Exception {
        var manager = new ScriptEngineManager(null);
        for (String name : List.of("nashorn", "Nashorn", "js", "JS", "JavaScript", "javascript", "ECMAScript", "ecmascript"))
            assertEquals(3, ((Number) ScriptEngineCompat.getEngineByName(manager, name).eval("1 + 2")).intValue(), name);
        assertNotNull(ScriptEngineCompat.getEngineByExtension(manager, "js"));
        assertNull(ScriptEngineCompat.getEngineByExtension(manager, "lua"));
        assertNotNull(ScriptEngineCompat.getEngineByMimeType(manager, "application/javascript"));
        // a mod that lists the engines and asks for each by its language
        for (var factory : ScriptEngineCompat.getEngineFactories(manager))
            assertNotNull(ScriptEngineCompat.getEngineByName(manager, factory.getLanguageName()));
        assertEquals(1, ScriptEngineCompat.getEngineFactories(manager).stream().filter(f -> f.getNames().contains("javascript")).count());
    }

    @Test void theManagersGlobalsAreSeen() throws Exception {
        var manager = new ScriptEngineManager(null);
        manager.put("shared", "yes");
        assertEquals("yes", ScriptEngineCompat.getEngineByName(manager, "JavaScript").eval("shared"));
    }

    /** A panel mod of 1.14.4: anonymous function statements (a Nashorn extension) put into the engine, then a script's {@code init()}. */
    @Test void functionsPutIntoTheEngineAreCalledByAScript() throws Exception {
        ScriptEngine engine = ScriptEngineCompat.getEngineByName(new ScriptEngineManager(null), "Nashorn");
        engine.put("panel", engine.eval("function(){return Java.type('" + Probe.class.getName() + "').value();}"));
        engine.eval("var seen = 0;\nfunction init()\n{\n\tseen = panel();\n}\n");
        ((Invocable) engine).invokeFunction("init");
        assertEquals(42, ((Number) engine.eval("seen")).intValue());
    }

    public static class Probe { public static int value() { return 42; } }
}
