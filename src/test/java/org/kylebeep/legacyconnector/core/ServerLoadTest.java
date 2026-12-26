package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Whose code a slow server is in, and what there is more of than at the start (#659). */
class ServerLoadTest {
    private static StackTraceElement f(String module, String cls, String method) {
        return new StackTraceElement("TRANSFORMER", module, "1", cls, method, "X.java", 1);
    }

    private static final StackTraceElement JAVA = f("java.base", "java.util.ArrayList", "forEach"),
            LIBRARY = f("com.google.common", "com.google.common.collect.Lists", "newArrayList"),
            GAME = f("minecraft", "net.minecraft.world.level.Level", "getEntities"),
            LAYER = f("legacyconnector", "legacyconnector.v1_7_10.net.minecraft.world.World", "func_72839_b"),
            HOST = f("legacyconnector", "org.kylebeep.legacyconnector.v1_7_10.entity.LegacyEntityHost", "tick"),
            MOD = f("oldmod", "old.mod.Mob", "onUpdate");

    @Test
    void aSampleCountsForTheNearestFrameOfEach() {
        var shares = new ServerLoad.Shares(Set.of("oldmod", "newmod"));
        for (int i = 0; i < 3; i++) shares.add(new StackTraceElement[]{JAVA, LIBRARY, GAME, LAYER, MOD, HOST, GAME});
        shares.add(new StackTraceElement[]{JAVA, HOST, GAME});
        shares.add(new StackTraceElement[0]);
        String text = shares.text();
        assertTrue(text.contains("oldmod 75%, no mod 25%"), text);
        assertTrue(text.contains("in the mods: oldmod/old.mod.Mob.onUpdate 75%"), text);
        assertTrue(text.contains("World.func_72839_b 75%, org.kylebeep.legacyconnector.v1_7_10.entity.LegacyEntityHost.tick 25%"), text);
        assertTrue(text.contains("in the game: net.minecraft.world.level.Level.getEntities 100%"), text);
        assertFalse(text.contains("google") || text.contains("java.util"), text);
    }

    @Test
    void whatMixinAddsToTheGameBelongsToItsMod() {
        var shares = new ServerLoad.Shares(Set.of());
        shares.add(new StackTraceElement[]{f("minecraft", "net.minecraft.world.entity.Entity", "handler$zkb000$some_mod$onTick"), GAME});
        shares.add(new StackTraceElement[]{f("minecraft", "net.minecraft.world.entity.Entity", "redirect$zkb001$legacyconnector$size"), GAME});
        shares.add(new StackTraceElement[]{f("minecraft", "net.minecraft.world.entity.Entity", "lambda$tick$0"), GAME});
        String text = shares.text();
        assertTrue(text.contains("no mod 67%, some_mod 33%"), text);
        assertTrue(text.contains("in the layer: net.minecraft.world.entity.Entity.redirect$zkb001$legacyconnector$size 33%"), text);
    }

    @Test
    void countsAreShownAgainstTheStart() {
        var start = new ServerLoad.Counts(Map.of("minecraft:overworld", new ServerLoad.Level(40, 3, 600, Map.of("a:mob", 5), Map.of())), 100, 2000, 50);
        var now = new ServerLoad.Counts(Map.of("minecraft:overworld", new ServerLoad.Level(400, 4, 610, Map.of("a:mob", 300, "b:new", 7), Map.of("a:mob", 250, "b:new", 1)),
                "a:empty", ServerLoad.Level.NONE), 120, 5000, 900);
        String text = now.text(start);
        assertTrue(text.contains("minecraft:overworld: 400 (40) entities (251 in chunks that do not tick them), 4 (3) block entities in ticking chunks, 610 (600) loaded chunks; most: a:mob 300 (5), b:new 7 (0)"), text);
        assertTrue(text.contains("legacy event handlers 120 (100), heap in use 5000 (2000) MB, garbage collection so far 900 ms"), text);
        assertFalse(text.contains("a:empty"), text);
        assertTrue(now.text(null).contains("400 entities"), now.text(null));
    }
}
