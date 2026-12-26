package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** {@code Screen.addWidget(listener)} casts to {@code NarratableEntry} since 1.17: calls of older mods go to the layer, those of newer ones stay. */
class ScreenListenerRows1165Test {
    private static final String LISTENER = "Lnet/minecraft/client/gui/components/events/GuiEventListener;", DESC = "(" + LISTENER + ")" + LISTENER;
    private static final String HELPER = "org/kylebeep/legacyconnector/v1_16_5/client/gui/Gui1165.addWidget(Lnet/minecraft/client/gui/screens/Screen;"
            + LISTENER + ")" + LISTENER;

    /** A screen of a mod whose init calls addWidget on its own class, and what the call is after the stages of that version. */
    private static String call(String version, boolean own, int opcode) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/PanelScreen";
        node.superName = "net/minecraft/client/gui/screens/Screen";
        MethodNode m = new MethodNode(own ? Opcodes.ACC_PROTECTED : Opcodes.ACC_PUBLIC, own ? "addWidget" : "add", DESC, null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new MethodInsnNode(opcode, opcode == Opcodes.INVOKESPECIAL ? node.superName : node.name, "addWidget", DESC, false));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = 2;
        m.maxLocals = 2;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.loadChain(ForwardStage.chainFrom(version)));
        MethodInsnNode c = (MethodInsnNode) Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode mi && mi.name.equals("addWidget"))
                .findFirst().orElseThrow();   // an override's super call also gets the re-entry guard around it
        return c.owner + "." + c.name + c.desc;
    }

    @Test
    void screensUpTo1165AddAnyListener() {
        for (String version : new String[] {"1.13.2", "1.14.4", "1.15.2", "1.16.5"}) {
            assertEquals(HELPER, call(version, false, Opcodes.INVOKEVIRTUAL), version);
        }
        assertEquals(HELPER, call("1.16.5", true, Opcodes.INVOKESPECIAL), "super.addWidget of an override");
    }

    @Test
    void anOverrideOfTheModIsStillCalledAndNewerScreensKeepTheCall() {
        assertEquals("mod/PanelScreen.addWidget" + DESC, call("1.16.5", true, Opcodes.INVOKEVIRTUAL));
        assertEquals("mod/PanelScreen.addWidget" + DESC, call("1.17.1", false, Opcodes.INVOKEVIRTUAL));
    }
}
