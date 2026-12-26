package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/**
 * {@code mc-defaults.tsv} adds a method only where no ancestor implements it. An ancestor in another jar of the set, or the game class above one of the
 * layer's stand-ins, was not seen: an add-on's checkbox got a second {@code isFocused()} over the final one of the library it extends (Joban Client Mod).
 */
class PeerDefaults1201Test implements Opcodes {
    private static final String LISTENER = "net/minecraft/client/gui/components/events/GuiEventListener";
    private static final String CHECKBOX = "org/kylebeep/legacyconnector/v1_20_1/migrate/LegacyCheckbox";

    private static ClassNode cls(String name, String sup, String... itfs) {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = name;
        c.superName = sup;
        c.interfaces = new ArrayList<>(List.of(itfs));
        return c;
    }

    private static boolean getsIsFocused(ClassNode c, Map<String, ClassInfo> peers) {
        Mc1201Hierarchy h = new Mc1201Hierarchy().peers(peers);
        h.add(c);
        Mc1201Migration.addDefaults(c, h, Mc1201Tables.forSource("1.17.1"), new Mc1201Migration.Counts());
        return c.methods.stream().anyMatch(m -> m.name.equals("isFocused") && m.desc.equals("()Z"));
    }

    @Test
    void aClassWithNoImplementationGetsTheDefault() {
        assertTrue(getsIsFocused(cls("test/Plain", "java/lang/Object", LISTENER), Map.of()));
        ClassInfo base = new ClassInfo("lib/Base", "java/lang/Object", List.of(LISTENER), ACC_PUBLIC);
        assertTrue(getsIsFocused(cls("test/OverPlainPeer", "lib/Base"), Map.of("lib/Base", base)));
    }

    @Test
    void anotherJarsImplementationIsKept() {
        ClassInfo base = new ClassInfo("lib/Base", "java/lang/Object", List.of(LISTENER), ACC_PUBLIC);
        base.methods.put("isFocused()Z", ACC_PUBLIC | ACC_FINAL);
        assertFalse(getsIsFocused(cls("test/OverPeer", "lib/Base"), Map.of("lib/Base", base)));
    }

    @Test
    void theGameClassAboveAStandInAnswers() {
        assertFalse(getsIsFocused(cls("test/Box", CHECKBOX), Map.of()));
        ClassInfo base = new ClassInfo("lib/Box", CHECKBOX, List.of(), ACC_PUBLIC);
        assertFalse(getsIsFocused(cls("test/OverPeerBox", "lib/Box"), Map.of("lib/Box", base)));
    }

    /** What the peer scan keeps of a class is what these tables look up: a default's method and the one it requires, in every lane. */
    @Test
    void thePeerScanKeepsTheMethodsOfTheDefaults() {
        for (String source : new String[] {"1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2", "1.19.2", "1.20.1"}) {
            Mc1201Tables t = Mc1201Tables.forSource(source);
            for (Mc1201Tables.Default d : t.defaults) {
                assertTrue(t.watchedMethodNames().contains(d.name()), source + " " + d.name());
                if (d.requires() == null) continue;
                String required = d.requires().substring(0, d.requires().indexOf('('));
                assertTrue(t.watchedMethodNames().contains(required), source + " " + required);
            }
        }
    }
}
