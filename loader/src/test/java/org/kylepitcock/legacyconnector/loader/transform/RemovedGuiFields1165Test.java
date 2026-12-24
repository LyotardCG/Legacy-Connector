package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.ACC_ABSTRACT;
import static org.objectweb.asm.Opcodes.ACC_INTERFACE;
import static org.objectweb.asm.Opcodes.ACC_PUBLIC;
import static org.objectweb.asm.Opcodes.V17;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * GUI fields later versions removed, reached through a 1.16.5 jar's accessors (FancyMenu): {@code Screen.buttons} (1.17: {@code renderables}, final),
 * {@code TitleScreen.copyrightX} (1.18: the copyright widget's x), {@code EditBox.shiftPressed} (1.20.2: a parameter of the cursor moves). Each setter
 * goes to the helper its field's call-table row names; before, they had no row and stayed unresolved. The rows sit in the stage of the last version that
 * had the field, so 1.17.1 to 1.20.1 jars that write them get the same helpers.
 */
class RemovedGuiFields1165Test {
    private static MethodNode accessor(ClassNode c, String method, String desc, String field) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, method, desc, null, null);
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        a.values = new ArrayList<>(List.of("value", field));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        c.methods.add(m);
        return m;
    }

    private static ClassNode iface(String name) {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT;
        c.name = name;
        c.superName = "java/lang/Object";
        return c;
    }

    private static String standIn(String source, String target, String method, String desc, String field) {
        ClassNode c = iface("test/Accessor");
        MethodNode m = accessor(c, method, desc, field);
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertTrue(Mixin1201.standInRemovedInstanceAccessor(m, target, c.name, st, Mc1201Tables.forSource(source)), source + " " + field);
        return st.instanceStandIns.get(c.name + "." + m.name + m.desc);
    }

    @Test
    void theButtonsSetterWritesTheDrawnList() {
        assertEquals("org/kylepitcock/legacyconnector/v1_16_5/client/Renderers1165|setButtons|(Lnet/minecraft/client/gui/screens/Screen;Ljava/util/List;)V",
                standIn("1.16.5", "net/minecraft/client/gui/screens/Screen", "setButtons", "(Ljava/util/List;)V", "buttons"));
    }

    @Test
    void theCopyrightSettersMoveTheWidget() {
        for (String source : new String[] {"1.16.5", "1.17.1"}) {
            assertEquals("org/kylepitcock/legacyconnector/v1_17_1/client/TitleCopyright1171|setCopyrightX|(Lnet/minecraft/client/gui/screens/TitleScreen;I)V",
                    standIn(source, "net/minecraft/client/gui/screens/TitleScreen", "setCopyrightX", "(I)V", "copyrightX"));
            assertEquals("org/kylepitcock/legacyconnector/v1_17_1/client/TitleCopyright1171|copyrightX|(Lnet/minecraft/client/gui/screens/TitleScreen;)I",
                    standIn(source, "net/minecraft/client/gui/screens/TitleScreen", "getCopyrightX", "()I", "copyrightX"));
        }
    }

    @Test
    void theShiftPressedAccessorsUseTheKeptValueOnEveryVersion() {
        for (String source : new String[] {"1.16.5", "1.18.2", "1.20.1"}) {
            assertEquals("org/kylepitcock/legacyconnector/v1_20_1/migrate/EditBoxShift1201|setShiftPressed|(Lnet/minecraft/client/gui/components/EditBox;Z)V",
                    standIn(source, "net/minecraft/client/gui/components/EditBox", "setShiftPressed", "(Z)V", "shiftPressed"));
            assertEquals("org/kylepitcock/legacyconnector/v1_20_1/migrate/EditBoxShift1201|shiftPressed|(Lnet/minecraft/client/gui/components/EditBox;)Z",
                    standIn(source, "net/minecraft/client/gui/components/EditBox", "getShiftPressed", "()Z", "shiftPressed"));
        }
    }
}
