package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * forge-members.tsv rows name Forge's classes (the generator writes one per Forge subclass). A mod's own subclass of a Forge event (a tool mod's
 * equipment change event extending {@code LivingEvent}) is named by its calls of the inherited {@code getEntityLiving()}: the rename reaches it through
 * the class's supertypes, for calls and for overrides, and through another jar's classes of the set (recorded after the Forge renames).
 */
class InheritedForgeMembersTest {
    private static final String LIVING_EVENT = "net/minecraftforge/event/entity/living/LivingEvent";
    private static final String GET = "()Lnet/minecraft/world/entity/LivingEntity;";

    private static byte[] cls(String name, String superName, MethodNode... methods) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = name;
        n.superName = superName;
        for (MethodNode m : methods) n.methods.add(m);
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        n.accept(w);
        return w.toByteArray();
    }

    private static MethodNode caller(String owner) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "handle", "(L" + owner + ";)Ljava/lang/Object;", null, null);
        m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, owner, "getEntityLiving", GET, false));
        m.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ARETURN));
        return m;
    }

    private static ClassNode read(JarFile jar, String name) throws Exception {
        JarEntry e = jar.getJarEntry(name + ".class");
        assertTrue(e != null, name);
        ClassNode n = new ClassNode();
        try (var in = jar.getInputStream(e)) {
            new ClassReader(in.readAllBytes()).accept(n, 0);
        }
        return n;
    }

    private static List<String> calls(ClassNode n) {
        List<String> out = new ArrayList<>();
        for (MethodNode m : n.methods) for (var in : m.instructions) if (in instanceof MethodInsnNode c) out.add(c.name);
        return out;
    }

    @Test
    void aModsOwnEventSubclassGetsTheInheritedRenames(@TempDir Path dir) throws Exception {
        MethodNode override = new MethodNode(Opcodes.ACC_PUBLIC, "getEntityLiving", GET, null, null);
        override.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ACONST_NULL));
        override.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ARETURN));
        Map<String, byte[]> classes = new java.util.LinkedHashMap<>();
        classes.put("x/ToolChangeEvent", cls("x/ToolChangeEvent", LIVING_EVENT));
        classes.put("x/SubToolChangeEvent", cls("x/SubToolChangeEvent", "x/ToolChangeEvent"));
        classes.put("x/OwnLivingEvent", cls("x/OwnLivingEvent", LIVING_EVENT, override));
        classes.put("x/Handler", cls("x/Handler", "java/lang/Object", caller("x/SubToolChangeEvent")));
        classes.put("x/PeerHandler", cls("x/PeerHandler", "java/lang/Object", caller("y/PeerEvent")));
        classes.put("x/Unrelated", cls("x/Unrelated", "java/lang/Object", caller("x/Unrelated")));
        Path input = dir.resolve("in.jar");
        try (var out = new JarOutputStream(Files.newOutputStream(input))) {
            for (var e : classes.entrySet()) {
                out.putNextEntry(new JarEntry(e.getKey() + ".class"));
                out.write(e.getValue());
            }
        }
        LegacyJar legacy = new LegacyJar(input);
        legacy.version = LegacyVersion.V1_20_1;
        legacy.sourceVersion = LegacyVersion.V1_18_2;
        Forge1201Transformer t = new Forge1201Transformer(ShimIndex.empty());
        t.useSourceOf(legacy);
        // another jar's event class, recorded after the Forge renames
        Map<String, ClassInfo> peers = Map.of("y/PeerEvent",
                new ClassInfo("y/PeerEvent", "net/neoforged/neoforge/event/entity/living/LivingEvent", List.of(), Opcodes.ACC_PUBLIC));
        Path output = dir.resolve("out.jar");
        var result = t.transform(legacy, output, peers);
        try (var jar = new JarFile(output.toFile())) {
            assertTrue(calls(read(jar, "x/Handler")).contains("getEntity"), result.notes.toString());
            assertTrue(calls(read(jar, "x/PeerHandler")).contains("getEntity"), result.notes.toString());
            assertTrue(!calls(read(jar, "x/Unrelated")).contains("getEntity"), "a class outside Forge's hierarchy keeps its own name");
            assertTrue(read(jar, "x/OwnLivingEvent").methods.stream().anyMatch(m -> m.name.equals("getEntity")));
        }
    }
    private static MethodNode fieldReader(String owner) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "read", "()Ljava/lang/Object;", null, null);
        m.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETSTATIC, owner, "INSTANCE", "L" + owner + ";"));
        m.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ARETURN));
        return m;
    }

    /**
     * Another jar's enum implementing Forge's IModelData declares its own INSTANCE. After the Forge renames IModelData and EmptyModelData are both
     * ModelData, but EmptyModelData's INSTANCE -> EMPTY is not the enum's: judged by the peer's own supertype names, its field keeps its name. A peer
     * event class known by its own names still gets LivingEvent's renames.
     */
    @Test
    void aPeersOwnFieldIsNotRenamedByAForgeClassMergedIntoItsSupertype(@TempDir Path dir) throws Exception {
        Map<String, byte[]> classes = new java.util.LinkedHashMap<>();
        classes.put("x/Reader", cls("x/Reader", "java/lang/Object", fieldReader("y/EmptyData")));
        classes.put("x/PeerHandler", cls("x/PeerHandler", "java/lang/Object", caller("y/PeerEvent")));
        Path input = dir.resolve("in.jar");
        try (var out = new JarOutputStream(Files.newOutputStream(input))) {
            for (var e : classes.entrySet()) {
                out.putNextEntry(new JarEntry(e.getKey() + ".class"));
                out.write(e.getValue());
            }
        }
        LegacyJar legacy = new LegacyJar(input);
        legacy.version = LegacyVersion.V1_20_1;
        legacy.sourceVersion = LegacyVersion.V1_18_2;
        Forge1201Transformer t = new Forge1201Transformer(ShimIndex.empty());
        t.useSourceOf(legacy);
        ClassInfo data = new ClassInfo("y/EmptyData", "java/lang/Enum", List.of("net/neoforged/neoforge/client/model/data/ModelData"), Opcodes.ACC_PUBLIC);
        data.originalSupers = new String[] {"java/lang/Enum", "net/minecraftforge/client/model/data/IModelData"};
        ClassInfo event = new ClassInfo("y/PeerEvent", "net/neoforged/neoforge/event/entity/living/LivingEvent", List.of(), Opcodes.ACC_PUBLIC);
        event.originalSupers = new String[] {LIVING_EVENT};
        Path output = dir.resolve("out.jar");
        var result = t.transform(legacy, output, Map.of("y/EmptyData", data, "y/PeerEvent", event));
        try (var jar = new JarFile(output.toFile())) {
            List<String> fields = new ArrayList<>();
            for (MethodNode m : read(jar, "x/Reader").methods) for (var in : m.instructions) if (in instanceof org.objectweb.asm.tree.FieldInsnNode f) fields.add(f.name);
            assertTrue(fields.contains("INSTANCE") && !fields.contains("EMPTY"), fields + " " + result.notes);
            assertTrue(calls(read(jar, "x/PeerHandler")).contains("getEntity"), result.notes.toString());
        }
    }
}
