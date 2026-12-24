package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Stack frames of Minecraft methods answer the SRG id Forge 1.20.1 showed, also for a method 1.21.1 renamed; mod frames keep their names. */
class Frames1201Test {
    @Test
    void framesReadAsTheirForge1201SrgIds() throws Exception {
        Frames1201.useTable(new java.io.StringReader("m_280039_\trenderDirtBackground\nm_108849_\trender\nm_6311_\trender\nm_93009_\trenderHotbar\n"));
        String screen = "net.minecraft.client.gui.screens.Screen";
        // renamed in 1.21.1: the frame's new name goes back to the 1.20.1 method (refs carry new>old), then to its id
        assertEquals("m_280039_", Frames1201.name(screen, "renderMenuBackground", "m_280039_ renderMenuBackground>renderDirtBackground"));
        // a name several 1.20.1 methods share: the one the mod names with the frame's class
        assertEquals("m_108849_", Frames1201.name("net.minecraft.client.renderer.CubeMap", "render", "CubeMap:m_108849_ WorldListEntry:m_6311_"));
        // one id: nothing needed from the mod
        assertEquals("m_93009_", Frames1201.name("net.minecraft.client.gui.Gui", "renderHotbar", ""));
        // a mod frame and a name the table does not have keep theirs
        assertEquals("renderHotbar", Frames1201.name("com.example.Hud", "renderHotbar", "Gui:m_93009_"));
        assertEquals("renderSomething", Frames1201.name(screen, "renderSomething", ""));
        assertEquals("m_93009_", Frames1201.methodName(new StackTraceElement("net.minecraft.client.gui.Gui", "renderHotbar", null, 1), ""));
    }
}
