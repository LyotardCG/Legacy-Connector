package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Pehkui hooks GameRenderer.bobView at the default priority, SP-Backrooms Revamped replaces the method at the same one: GameRenderer did not load. */
class OverwritePriority1201Test implements Opcodes {
    private static final String SP = "Lorg/spongepowered/asm/mixin/", GAME = "net/minecraft/client/renderer/GameRenderer";

    private static byte[] mixin(String name, String target, String annotation, Integer priority) {
        ClassNode n = new ClassNode();
        n.visit(V17, ACC_PUBLIC, name, null, "java/lang/Object", null);
        AnnotationNode a = new AnnotationNode(SP + "Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(target)))));
        if (priority != null) a.values.addAll(List.of("priority", priority));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        MethodNode m = new MethodNode(ACC_PUBLIC, "bobView", "()V", null, null);
        m.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode(SP + annotation)));
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 1;
        n.methods.add(m);
        ClassWriter w = new ClassWriter(0);
        n.accept(w);
        return w.toByteArray();
    }

    private static Object priority(byte[] data) {
        ClassNode n = new ClassNode();
        new ClassReader(data).accept(n, 0);
        List<Object> v = n.invisibleAnnotations.get(0).values;
        int at = v.indexOf("priority");
        return at < 0 ? null : v.get(at + 1);
    }

    @Test
    void onlyAReplacementWithoutAPriorityOfItsOwnGoesBelowTheDefault() {
        Map<String, byte[]> classes = new LinkedHashMap<>();
        classes.put("m/Plain.class", mixin("m/Plain", GAME, "Overwrite;", null));
        classes.put("m/Stated.class", mixin("m/Stated", GAME, "Overwrite;", 1000));
        classes.put("m/Shadowing.class", mixin("m/Shadowing", GAME, "Shadow;", null));
        classes.put("m/Library.class", mixin("m/Library", "other/mod/Screen", "Overwrite;", null));
        classes.put("c/sub/Listed.class", mixin("c/sub/Listed", GAME, "Overwrite;", null));
        Map<String, byte[]> resources = Map.of("a.mixins.json", "{\"package\":\"m\",\"mixins\":[\"Plain\"]}".getBytes(),
                "c.mixins.json", "{\"package\":\"c\",\"mixinPriority\":1500,\"client\":[\"sub.Listed\"]}".getBytes());
        assertEquals(List.of("m/Plain"), OverwritePriority1201.apply(classes, resources));
        assertEquals(999, priority(classes.get("m/Plain.class")));
        assertEquals(1000, priority(classes.get("m/Stated.class")));
        for (String same : List.of("m/Shadowing", "m/Library", "c/sub/Listed")) assertNull(priority(classes.get(same + ".class")), same);
    }
}
