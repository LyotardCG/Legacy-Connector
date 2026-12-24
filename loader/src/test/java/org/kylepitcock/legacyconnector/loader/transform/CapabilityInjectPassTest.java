package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.util.CheckClassAdapter;

/** The class initializer hands every {@code @CapabilityInject} field and method to the runtime with the class's own lookup. */
class CapabilityInjectPassTest implements Opcodes {
    private static final String CAP = "L" + CapabilityInjectPass.CAPABILITY + ";";

    private static AnnotationNode inject(String iface) {
        AnnotationNode a = new AnnotationNode("Lnet/minecraftforge/common/capabilities/CapabilityInject;");
        a.values = new ArrayList<>(List.of("value", Type.getObjectType(iface)));
        return a;
    }

    @Test
    void fieldsAndMethodsGoThroughTheLookup() {
        ClassNode node = new ClassNode();
        node.visit(V17, ACC_PUBLIC, "t/Holder", null, "java/lang/Object", null);
        FieldNode f = new FieldNode(ACC_PUBLIC | ACC_STATIC | ACC_FINAL, "FOO", CAP, null, null);
        f.visibleAnnotations = new ArrayList<>(List.of(inject("a/b/IFoo")));
        node.fields.add(f);
        MethodNode m = new MethodNode(ACC_PRIVATE | ACC_STATIC, "onBar", "(" + CAP + ")V", null, null);
        m.visibleAnnotations = new ArrayList<>(List.of(inject("a/b/IBar")));
        m.instructions.add(new InsnNode(RETURN));
        node.methods.add(m);

        assertEquals(2, CapabilityInjectPass.apply(node));
        assertTrue((f.access & ACC_FINAL) == 0, "set again at registration: not final");

        MethodNode clinit = node.methods.stream().filter(x -> x.name.equals("<clinit>")).findFirst().orElseThrow();
        List<String> calls = new ArrayList<>();
        List<Object> constants = new ArrayList<>();
        for (AbstractInsnNode in : clinit.instructions) {
            if (in instanceof MethodInsnNode mi) calls.add(mi.owner + "." + mi.name);
            if (in instanceof LdcInsnNode l) constants.add(l.cst);
        }
        assertEquals(List.of("java/lang/invoke/MethodHandles.lookup", CapabilityInjectPass.HELPER + ".injectField",
                "java/lang/invoke/MethodHandles.lookup", CapabilityInjectPass.HELPER + ".injectMethod"), calls);
        assertEquals(List.of("a.b.IFoo", "FOO", "a.b.IBar", "onBar", "(" + CAP + ")V"), constants);

        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(cw);
        StringWriter log = new StringWriter();
        CheckClassAdapter.verify(new ClassReader(cw.toByteArray()), getClass().getClassLoader(), false, new PrintWriter(log));
        assertEquals("", log.toString(), "class must stay valid");
    }
}
