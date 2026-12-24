package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * 1.16's and 1.17's {@code AbstractWidget.isHovered()} answered hovered or focused; 1.18 renamed it {@code isHoveredOrFocused()}, and 1.19.4 added an unrelated
 * {@code isHovered()} (the hover flag). A 1.16 widget's own {@code isHovered()} and its {@code super.isHovered()} must reach the hovered-or-focused
 * method, never {@code isHovered$1192}, which only a 1.19.2 widget's own method is renamed to (a super call to it reached no method: JourneyMap's and
 * Konkrete's buttons).
 */
class WidgetIsHovered1165Test implements Opcodes {
    private static final String WIDGET = "net/minecraft/client/gui/components/AbstractWidget";

    @Test
    void a1165OverrideBecomesTheHoveredOrFocusedOverride() {
        overrideBecomesHoveredOrFocused("1.16.5");
    }

    @Test
    void a1171OverrideToo() {
        overrideBecomesHoveredOrFocused("1.17.1");
    }

    private static void overrideBecomesHoveredOrFocused(String source) {
        ClassNode n = widget("test/HoverButton");
        n.methods.add(superIsHovered());
        migrate(n, source);
        assertNull(method(n, "isHovered"));
        assertNull(method(n, "isHovered$1192"));
        MethodNode m = method(n, "isHoveredOrFocused");
        assertNotNull(m);
        assertEquals(List.of("INVOKESPECIAL " + WIDGET + ".isHoveredOrFocused"), calls(m));
    }

    @Test
    void aClassWithItsOwnHoveredOrFocusedKeepsItAndItsSuperCallReachesTheGame() {
        ClassNode n = widget("test/JourneyButton");
        n.methods.add(superIsHovered());
        MethodNode own = new MethodNode(ACC_PUBLIC, "isHoveredOrFocused", "()Z", null, null);
        own.instructions.add(new VarInsnNode(ALOAD, 0));
        own.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, n.name, "isHovered", "()Z", false));
        own.instructions.add(new InsnNode(IRETURN));
        n.methods.add(own);
        migrate(n, "1.16.5");
        assertNull(method(n, "isHovered"));
        assertEquals(List.of("INVOKESPECIAL " + WIDGET + ".isHoveredOrFocused"), calls(method(n, "isHovered$1192")));
        assertEquals(List.of("INVOKEVIRTUAL " + n.name + ".isHovered$1192"), calls(method(n, "isHoveredOrFocused")));
    }

    @Test
    void a1192WidgetsOwnIsHoveredStillKeepsItsBodyApart() {
        ClassNode n = widget("test/Button1192");
        MethodNode m = new MethodNode(ACC_PUBLIC, "isHovered", "()Z", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, WIDGET, "isHoveredOrFocused", "()Z", false));
        m.instructions.add(new InsnNode(IRETURN));
        n.methods.add(m);
        migrate(n, "1.19.2");
        assertNull(method(n, "isHovered"));
        assertEquals(List.of("INVOKESPECIAL " + WIDGET + ".isHoveredOrFocused"), calls(method(n, "isHovered$1192")));
    }

    private static ClassNode widget(String name) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = WIDGET;
        return n;
    }

    /** {@code isHovered() { return super.isHovered(); }} as a 1.16 widget wrote it. */
    private static MethodNode superIsHovered() {
        MethodNode m = new MethodNode(ACC_PUBLIC, "isHovered", "()Z", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, WIDGET, "isHovered", "()Z", false));
        m.instructions.add(new InsnNode(IRETURN));
        return m;
    }

    private static void migrate(ClassNode n, String source) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource(source));
    }

    private static MethodNode method(ClassNode n, String name) {
        return n.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals("()Z")).findFirst().orElse(null);
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
            if (in instanceof MethodInsnNode c) out.add((c.getOpcode() == INVOKESPECIAL ? "INVOKESPECIAL " : "INVOKEVIRTUAL ") + c.owner + "." + c.name);
        }
        return out;
    }
}
