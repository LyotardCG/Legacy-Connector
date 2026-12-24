package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyModDecl;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;

/** Issue 704: Render Player API 1.9.4 and the mod requiring it are reported as not taking effect, not loaded as a silent no-op. */
class SourceCoremodNotesTest {
    private static LegacyJar jar(String file, LegacyVersion source) {
        LegacyJar j = new LegacyJar(Path.of(file));
        j.version = LegacyVersion.V1_12_2;
        j.sourceVersion = source;
        return j;
    }

    @Test
    void coremodAndDependentAreReported() {
        LegacyJar api = jar("Render-Player-API-Core-1.9.4.jar", LegacyVersion.V1_9_4);
        api.coreModClass = "api.player.forge.RenderPlayerAPIPlugin";
        api.containerModIds.add("renderplayerapi");
        LegacyJar board = jar("Skateboarding-Mod-1.9.4.jar", LegacyVersion.V1_9_4);
        LegacyModDecl m = new LegacyModDecl();
        m.legacyId = "csm";
        m.dependencies = "required-after:Forge@[12.17,);required-after:renderplayerapi@[1.1,)";
        board.mods.add(m);
        LegacyJar other = jar("Other.jar", LegacyVersion.V1_9_4);
        LegacyModDecl o = new LegacyModDecl();
        o.legacyId = "other";
        o.dependencies = "required-after:Forge";
        other.mods.add(o);
        List<String> log = SourceCoremodNotes.apply(List.of(api, board, other));
        assertEquals(1, log.size());
        assertTrue(log.get(0).contains("Skateboarding-Mod-1.9.4.jar"), log.get(0));
        assertEquals(1, api.notes.size());
        assertEquals(1, board.notes.size());
        assertTrue(other.notes.isEmpty());
    }

    @Test
    void nativeCoremodsAreLeftAlone() {
        LegacyJar core = jar("core.jar", null);
        core.coreModClass = "x.Plugin";
        assertTrue(SourceCoremodNotes.apply(List.of(core)).isEmpty());
        assertFalse(SourceCoremodNotes.depends("required-after:Forge", "renderplayerapi"));
        assertTrue(SourceCoremodNotes.depends("required-after:Forge;after:renderplayerapi", "renderplayerapi"));
    }
}
