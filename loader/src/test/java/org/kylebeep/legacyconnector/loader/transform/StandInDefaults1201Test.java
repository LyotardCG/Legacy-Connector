package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** Defaults ({@code mc-defaults.tsv}) of classes below a stand-in of the layer, whose own and inherited methods count as implemented. */
class StandInDefaults1201Test implements Opcodes {
    private static final String CHECKBOX = "org/kylebeep/legacyconnector/v1_20_1/migrate/LegacyCheckbox";
    private static final String LISTENER = "net/minecraft/client/gui/components/events/GuiEventListener";

    private static ClassNode cls(String name, String sup, String... itfs) {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = name;
        c.superName = sup;
        c.interfaces = new ArrayList<>(List.of(itfs));
        return c;
    }

    private static long count(ClassNode c, String name) {
        return c.methods.stream().filter((MethodNode m) -> m.name.equals(name)).count();
    }

    private static void migrate(ClassNode c, Map<String, ClassInfo> peers, String source) {
        Mc1201Migration.apply(c, new Mc1201Hierarchy().peers(peers).add(c), Mc1201Tables.forSource(source));
    }

    /** Another jar's checkbox class with a final isFocused() above the mod's class: a second one made the JVM refuse the class. */
    @Test
    void aFinalMethodOfAnotherJarIsNotOverridden() {
        ClassInfo mapping = new ClassInfo("lib/CheckboxMapping", CHECKBOX, List.of(), ACC_PUBLIC | ACC_ABSTRACT);
        mapping.methods.put("isFocused()Z", ACC_PUBLIC | ACC_FINAL);
        ClassNode box = cls("test/ConfigBox", "lib/CheckboxMapping");
        migrate(box, Map.of("lib/CheckboxMapping", mapping), "1.17.1");
        assertEquals(0, count(box, "isFocused"));
        assertEquals(0, count(box, "setFocused"), "AbstractWidget has it, above the stand-in");
    }

    @Test
    void aSubclassOfAStandInKeepsWhatItInherits() {
        ClassNode box = cls("test/Box", CHECKBOX);
        migrate(box, Map.of(), "1.19.2");
        assertEquals(0, count(box, "isFocused"));
        assertEquals(0, count(box, "setFocused"));
        assertEquals(0, count(box, "renderWidget"));
        ClassNode old = cls("test/OldBox", CHECKBOX);
        migrate(old, Map.of(), "1.16.5");
        assertEquals(0, count(old, "updateWidgetNarration"), "the stand-in narrates itself; AbstractButton above it does not");
    }

    @Test
    void aClassWithoutTheMethodStillGetsTheDefault() {
        ClassNode plain = cls("test/Panel", "java/lang/Object", LISTENER);
        migrate(plain, Map.of(), "1.19.2");
        assertEquals(1, count(plain, "isFocused"));
        assertEquals(1, count(plain, "setFocused"));
        // a stand-in that has nothing to do with the listener implements none of it
        ClassNode drawn = cls("test/DrawnPanel", "org/kylebeep/legacyconnector/v1_19_2/migrate/LegacyGuiComponent", LISTENER);
        migrate(drawn, Map.of(), "1.19.2");
        assertEquals(1, count(drawn, "isFocused"));
    }

    /** The guard behind the lookup: final methods above a class, of the game and of other jars, not of the class itself. */
    @Test
    void finalMethodsAboveAreKnown() {
        ClassInfo base = new ClassInfo("lib/Base", "missing/Unknown", List.of(), ACC_PUBLIC);
        base.methods.put("tick()V", ACC_PUBLIC | ACC_FINAL);
        base.methods.put("own()V", ACC_PRIVATE | ACC_FINAL);
        base.methods.put("open()V", ACC_PUBLIC);
        Mc1201Hierarchy h = new Mc1201Hierarchy().peers(Map.of("lib/Base", base)).add(cls("test/Sub", "lib/Base")).add(cls("test/Box", CHECKBOX));
        assertTrue(h.finalAbove("test/Sub", "tick()V"), "although the chain above lib/Base is not known");
        assertFalse(h.finalAbove("test/Sub", "own()V"));
        assertFalse(h.finalAbove("test/Sub", "open()V"));
        assertFalse(h.finalAbove("lib/Base", "tick()V"));
        assertTrue(h.finalAbove("test/Box", "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"), "AbstractWidget.render, two classes above the stand-in");
        assertFalse(h.finalAbove("test/Box", "isFocused()Z"));
    }
}
