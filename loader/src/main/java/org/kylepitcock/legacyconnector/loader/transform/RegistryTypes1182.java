package org.kylepitcock.legacyconnector.loader.transform;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Forge 1.18.2 found a registry by the class of its entries ({@code DeferredRegister.create(Thing.class, modid)}), and a mod made its own registry in
 * {@code NewRegistryEvent} with {@code new RegistryBuilder().setName(id).setType(Thing.class)}, after other code had already asked for the register by
 * class. NeoForge needs the registry's name up front. The loader reads those builder chains (constant names and classes) and writes the pairs into the
 * translated jar ({@link #RESOURCE}: {@code class TAB registry id}); the runtime ({@code Registries1182}) answers {@code create(Class, modid)} from them.
 */
public final class RegistryTypes1182 {
    public static final String RESOURCE = "META-INF/legacyconnector/registry-types-1182.tsv";
    private static final String RL = "net/minecraft/resources/ResourceLocation";

    private RegistryTypes1182() {}

    /** The pairs of the translated classes as the resource's text, or null when there are none. */
    public static byte[] scan(Collection<byte[]> classes) {
        Map<String, String> pairs = new TreeMap<>();
        for (byte[] bytes : classes) {
            ClassNode node = new ClassNode();
            try {
                new ClassReader(bytes).accept(node, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG);
            } catch (RuntimeException e) {
                continue;
            }
            for (MethodNode m : node.methods) scan(m, pairs);
        }
        if (pairs.isEmpty()) return null;
        StringBuilder out = new StringBuilder();
        pairs.forEach((type, id) -> out.append(type.replace('/', '.')).append('\t').append(id).append('\n'));
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    static void scan(MethodNode m, Map<String, String> pairs) {
        if (m.instructions == null) return;
        String id = null;   // the resource location last made from constants
        String name = null; // the builder's name
        String type = null; // the builder's entry class
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
            if (in instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && t.desc.endsWith("/RegistryBuilder")) {
                name = null;
                type = null;
            } else if (in instanceof MethodInsnNode c) {
                if (c.owner.equals(RL)) {
                    id = constantId(c);
                } else if (c.owner.endsWith("/RegistryBuilder") && c.name.equals("setName")) {
                    name = id;
                } else if (c.owner.endsWith("/RegistryBuilder") && c.name.equals("setType")) {
                    AbstractInsnNode prev = previous(c);
                    type = prev instanceof LdcInsnNode l && l.cst instanceof Type t ? t.getInternalName() : null;
                }
                if (name != null && type != null) {
                    pairs.putIfAbsent(type, name);
                    name = null;
                    type = null;
                }
            }
        }
    }

    /** {@code new ResourceLocation("ns", "path")}, {@code fromNamespaceAndPath}, {@code parse("ns:path")} of constants, else null. */
    private static String constantId(MethodInsnNode c) {
        AbstractInsnNode a = previous(c);
        if (!(a instanceof LdcInsnNode last) || !(last.cst instanceof String s)) return null;
        if (c.desc.startsWith("(Ljava/lang/String;Ljava/lang/String;)")) {
            AbstractInsnNode b = previous(a);
            return b instanceof LdcInsnNode first && first.cst instanceof String ns ? ns + ":" + s : null;
        }
        if (c.desc.startsWith("(Ljava/lang/String;)")) return s.contains(":") ? s : "minecraft:" + s;
        return null;
    }

    private static AbstractInsnNode previous(AbstractInsnNode in) {
        AbstractInsnNode p = in.getPrevious();
        while (p != null && p.getOpcode() < 0) p = p.getPrevious();
        return p;
    }
}
