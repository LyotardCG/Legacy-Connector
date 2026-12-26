package org.kylebeep.legacyconnector.loader.fabric.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

class FabricPluginMarksTest {
    private static byte[] type(String name) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        w.visitEnd();
        return w.toByteArray();
    }

    private static List<AnnotationNode> marks(byte[] data) {
        ClassNode n = new ClassNode();
        new ClassReader(data).accept(n, 0);
        return n.visibleAnnotations;
    }

    @Test
    void aVoiceChatPluginGetsTheAnnotationOnce() {
        Map<String, byte[]> classes = new HashMap<>(Map.of("a/Voice.class", type("a/Voice"), "a/Main.class", type("a/Main")));
        var meta = JsonParser.parseString("{\"entrypoints\":{\"main\":[\"a.Main\"],\"voicechat\":[{\"value\":\"a.Voice\"},\"a.Gone\"]}}").getAsJsonObject();
        assertEquals(1, FabricPluginMarks.apply(meta, classes));
        assertEquals("Lde/maxhenkel/voicechat/api/ForgeVoicechatPlugin;", marks(classes.get("a/Voice.class")).get(0).desc);
        assertNull(marks(classes.get("a/Main.class")));
        byte[] once = classes.get("a/Voice.class");
        assertEquals(0, FabricPluginMarks.apply(meta, classes));
        assertSame(once, classes.get("a/Voice.class"));
    }
}
