package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** Container screens draw their dark background without NeoForge's event, so the layer tells the legacy side itself. */
class ContainerBackgroundsTest {
    private static final String EVENT = "net/neoforged/neoforge/client/event/ScreenEvent$BackgroundRendered";

    private static List<String> renderBackground(String owner) throws IOException {
        var node = new ClassNode();
        try (var in = ContainerBackgroundsTest.class.getClassLoader().getResourceAsStream(owner + ".class")) {
            new ClassReader(in).accept(node, 0);
        }
        List<String> out = new ArrayList<>();
        for (var m : node.methods) {
            if (!m.name.equals("renderBackground") || !m.desc.equals("(Lnet/minecraft/client/gui/GuiGraphics;IIF)V")) continue;
            for (var i : m.instructions) {
                if (i instanceof MethodInsnNode c) out.add(c.name);
                else if (i instanceof TypeInsnNode t) out.add(t.desc);
            }
        }
        return out;
    }

    @Test
    void onlyThePlainScreenPostsNeoForgesEvent() throws IOException {
        assertTrue(renderBackground("net/minecraft/client/gui/screens/Screen").contains(EVENT));
        // when this fails NeoForge posts the event for containers again: drop the mixin, or 1.12.2 mods get it twice
        assertFalse(renderBackground("net/minecraft/client/gui/screens/inventory/AbstractContainerScreen").contains(EVENT));
    }

    @Test
    void theHookSitsBetweenTheDarkBackgroundAndTheContainersPicture() throws IOException {
        assertEquals(List.of("renderTransparentBackground", "renderBg"),
                renderBackground("net/minecraft/client/gui/screens/inventory/AbstractContainerScreen"));
    }

    @Test
    void theInventoriesUseTheContainersMethod() throws IOException {
        for (var s : List.of("CreativeModeInventoryScreen", "InventoryScreen", "EffectRenderingInventoryScreen", "ContainerScreen", "CraftingScreen", "FurnaceScreen")) {
            assertEquals(List.of(), renderBackground("net/minecraft/client/gui/screens/inventory/" + s), s);
        }
    }

    @Test
    void booksAndSignsDrawTheGradientWithoutTheEvent() throws IOException {
        // the screens the mixin on renderTransparentBackground is for
        for (var s : List.of("AbstractSignEditScreen", "BookEditScreen", "BookViewScreen", "AbstractCommandBlockEditScreen", "StructureBlockEditScreen", "JigsawBlockEditScreen")) {
            var calls = renderBackground("net/minecraft/client/gui/screens/inventory/" + s);
            assertTrue(calls.contains("renderTransparentBackground") && !calls.contains(EVENT), s + calls);
        }
    }

    @Test
    void nobodyListeningIsFine() {
        ContainerBackgrounds.drawn(null, null);
    }
}
