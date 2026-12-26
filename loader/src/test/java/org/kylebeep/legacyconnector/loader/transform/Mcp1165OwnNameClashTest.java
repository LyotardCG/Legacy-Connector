package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A mod's own method whose name and descriptor a renamed game method takes ({@link Mcp1165Names#ownNames}). */
class Mcp1165OwnNameClashTest {
    private static final Mcp1165Names NAMES = new Mcp1165Names(Map.of("net/minecraft/client/gui/GuiScreen", "net/minecraft/client/gui/screens/Screen"),
            Map.of("func_73866_w_", "init"));

    private static byte[] cls(String name, String sup, String[] interfaces, String[] methods, String... callOwnerAndName) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, name, null, sup, interfaces);
        for (String m : methods) {
            MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, m, "()V", null, null);
            mv.visitCode();
            for (int i = 0; i < callOwnerAndName.length; i += 2) {
                mv.visitVarInsn(Opcodes.ALOAD, 0);
                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, callOwnerAndName[i], callOwnerAndName[i + 1], "()V", false);
            }
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(1, 1);
            mv.visitEnd();
        }
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static List<String> names(byte[] data, boolean calls) {
        ClassNode n = new ClassNode();
        new ClassReader(data).accept(n, 0);
        List<String> out = new ArrayList<>();
        for (MethodNode m : n.methods) {
            if (!calls) out.add(m.name);
            else m.instructions.forEach(i -> { if (i instanceof MethodInsnNode c) out.add(c.name); });
        }
        return out;
    }

    @Test
    void theModsOwnMethodMovesWithItsCallsAndItsFamily() {
        Map<String, byte[]> jar = new LinkedHashMap<>();
        jar.put("mod/Page", cls("mod/Page", "java/lang/Object", null, new String[] {"init"}));
        jar.put("mod/Gui", cls("mod/Gui", "net/minecraft/client/gui/GuiScreen", new String[] {"mod/Page"}, new String[] {"func_73866_w_", "init"}, "mod/Gui", "func_73866_w_", "mod/Gui", "init"));
        jar.put("mod/SubGui", cls("mod/SubGui", "mod/Gui", null, new String[] {"init"}, "mod/SubGui", "init"));
        jar.put("mod/OtherPage", cls("mod/OtherPage", "java/lang/Object", new String[] {"mod/Page"}, new String[] {"init"}));
        jar.put("mod/Unrelated", cls("mod/Unrelated", "java/lang/Object", null, new String[] {"init"}, "mod/Page", "init", "mod/Unrelated", "init"));
        NAMES.renameJar(jar, new HashMap<>());
        assertEquals(List.of("init", "mod$init"), names(jar.get("mod/Gui"), false));
        assertEquals(List.of("init", "mod$init", "init", "mod$init"), names(jar.get("mod/Gui"), true));
        assertEquals(List.of("mod$init"), names(jar.get("mod/SubGui"), false));
        assertEquals(List.of("mod$init"), names(jar.get("mod/SubGui"), true));
        assertEquals(List.of("mod$init"), names(jar.get("mod/Page"), false));
        assertEquals(List.of("mod$init"), names(jar.get("mod/OtherPage"), false));
        assertEquals(List.of("init"), names(jar.get("mod/Unrelated"), false));
        assertEquals(List.of("mod$init", "init"), names(jar.get("mod/Unrelated"), true));
    }

    @Test
    void aJarWithoutAClashKeepsItsNames() {
        Map<String, byte[]> jar = new LinkedHashMap<>();
        jar.put("mod/Gui", cls("mod/Gui", "net/minecraft/client/gui/GuiScreen", null, new String[] {"func_73866_w_"}));
        jar.put("mod/Machine", cls("mod/Machine", "java/lang/Object", null, new String[] {"init"}));
        NAMES.renameJar(jar, new HashMap<>());
        assertEquals(List.of("init"), names(jar.get("mod/Gui"), false));
        assertEquals(List.of("init"), names(jar.get("mod/Machine"), false));
    }
}
