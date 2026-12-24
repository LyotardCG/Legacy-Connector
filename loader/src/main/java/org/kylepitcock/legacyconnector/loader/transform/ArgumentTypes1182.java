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
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SourceInterpreter;
import org.objectweb.asm.tree.analysis.SourceValue;

/**
 * Minecraft 1.16-1.18's {@code ArgumentTypes.register(name, Class, serializer)} (the runtime's {@code Arguments1182.register}): mods commonly call it in
 * common setup, after NeoForge froze the {@code command_argument_type} registry. The loader reads the calls whose name and class are constants and
 * writes them into the translated jar ({@link #RESOURCE}: {@code id TAB class}); the runtime registers an entry for each id at the registry event and
 * binds it to the mod's serializer when the mod's own call comes, so the type is in the registry under its own id, as it was in 1.16.
 */
public final class ArgumentTypes1182 {
    public static final String RESOURCE = "META-INF/legacyconnector/argument-types-1182.tsv";
    static final String OWNER = "org/kylepitcock/legacyconnector/v1_18_2/migrate/Arguments1182";
    static final String DESC = "(Ljava/lang/String;Ljava/lang/Class;Lorg/kylepitcock/legacyconnector/v1_18_2/migrate/ArgumentSerializer1182;)V";

    private ArgumentTypes1182() {}

    /** The ids of the translated classes as the resource's text, or null when there are none. */
    public static byte[] scan(Collection<byte[]> classes) {
        Map<String, String> ids = new TreeMap<>();
        for (byte[] bytes : classes) {
            ClassNode node = new ClassNode();
            try {
                new ClassReader(bytes).accept(node, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG);
            } catch (RuntimeException e) {
                continue;
            }
            for (MethodNode m : node.methods) scan(node.name, m, ids);
        }
        if (ids.isEmpty()) return null;
        StringBuilder out = new StringBuilder();
        ids.forEach((id, type) -> out.append(id).append('\t').append(type).append('\n'));
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    static void scan(String owner, MethodNode m, Map<String, String> ids) {
        if (m.instructions == null || !calls(m)) return;
        Frame<SourceValue>[] frames;
        try {
            frames = new Analyzer<>(new SourceInterpreter()).analyze(owner, m);
        } catch (AnalyzerException | RuntimeException e) {
            return; // not analysable: the runtime's late path still serves its calls
        }
        AbstractInsnNode[] insns = m.instructions.toArray();
        for (int i = 0; i < insns.length; i++) {
            if (!(insns[i] instanceof MethodInsnNode c) || !isRegister(c) || frames[i] == null) continue;
            Frame<SourceValue> f = frames[i];
            int top = f.getStackSize();
            String name = constant(f.getStack(top - 3), String.class);
            Type type = constant(f.getStack(top - 2), Type.class);
            if (name == null || type == null || type.getSort() != Type.OBJECT) continue;
            String id = name.indexOf(':') >= 0 ? name : "minecraft:" + name; // 1.16 read the name as a resource location
            if (!validId(id)) continue;
            ids.putIfAbsent(id, type.getClassName());
        }
    }

    private static boolean calls(MethodNode m) {
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
            if (in instanceof MethodInsnNode c && isRegister(c)) return true;
        }
        return false;
    }

    private static boolean isRegister(MethodInsnNode c) {
        return c.getOpcode() == Opcodes.INVOKESTATIC && c.owner.equals(OWNER) && c.name.equals("register") && c.desc.equals(DESC);
    }

    /** The constant a stack value always holds (one LDC source), else null. */
    private static <T> T constant(SourceValue v, Class<T> kind) {
        if (v == null || v.insns.size() != 1) return null;
        return v.insns.iterator().next() instanceof LdcInsnNode l && kind.isInstance(l.cst) ? kind.cast(l.cst) : null;
    }

    private static boolean validId(String id) {
        int colon = id.indexOf(':');
        if (colon <= 0 || colon == id.length() - 1 || id.indexOf(':', colon + 1) >= 0) return false;
        for (int i = 0; i < id.length(); i++) {
            char ch = id.charAt(i);
            boolean ok = ch >= 'a' && ch <= 'z' || ch >= '0' && ch <= '9' || ch == '_' || ch == '-' || ch == '.' || ch == ':' || (ch == '/' && i > colon);
            if (!ok) return false;
        }
        return true;
    }
}
