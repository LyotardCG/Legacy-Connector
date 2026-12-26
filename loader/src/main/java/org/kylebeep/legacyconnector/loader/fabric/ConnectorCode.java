package org.kylebeep.legacyconnector.loader.fabric;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * What Sinytra Connector and Forgified Fabric API do to plain code that ends a mod's start:
 * <ul>
 * <li>Connector looks up every text constant that starts like a Fabric field name ({@code field_}, {@code comp_}) and puts "null" where it knows none. A mod
 * that builds such a name of parts ({@code "field_" + "41175"}) then asks for a field "null41175", and a channel called {@code comp_sync} loses its name. The
 * constant is written so that it no longer looks like one.</li>
 * <li>{@code RegistryIdRemapCallback.event} throws "Not implemented on NeoForge"; the layer has the event ({@code FabricRegistryEvents}).</li>
 * </ul>
 */
final class ConnectorCode {
    private static final Pattern FIELD = Pattern.compile("^(?:field|comp)_\\w*(?::\\S+)?$"), ID = Pattern.compile("^(?:field|comp)_\\d+(?::.*)?$");
    private static final String REMAP = "net/fabricmc/fabric/api/event/registry/RegistryIdRemapCallback";
    private static final String EVENTS = "org/kylebeep/legacyconnector/fabric/v1_20_1/FabricRegistryEvents";

    private ConnectorCode() {}

    static byte[] fit(byte[] data) {
        String raw = new String(data, StandardCharsets.ISO_8859_1);
        if (!raw.contains("field_") && !raw.contains("comp_") && !raw.contains(REMAP)) return data;
        ClassNode node = new ClassNode();
        new ClassReader(data).accept(node, 0);
        boolean changed = false;
        for (MethodNode m : node.methods) {
            boolean texts = false;
            for (AbstractInsnNode in : m.instructions.toArray()) {
                if (in instanceof LdcInsnNode l && l.cst instanceof String s && FIELD.matcher(s).matches() && !ID.matcher(s).matches()) {
                    l.cst = " " + s;
                    InsnList rest = new InsnList();
                    rest.add(new InsnNode(Opcodes.ICONST_1));
                    rest.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/String", "substring", "(I)Ljava/lang/String;", false));
                    m.instructions.insert(l, rest);
                    texts = true;
                } else if (in instanceof MethodInsnNode c && c.getOpcode() == Opcodes.INVOKESTATIC && c.owner.equals(REMAP) && c.name.equals("event")) {
                    c.owner = EVENTS;
                    c.name = "idRemap";
                    c.itf = false;
                    changed = true;
                }
            }
            if (texts) m.maxStack++;
            changed |= texts;
        }
        if (!changed) return data;
        ClassWriter w = new ClassWriter(0);
        node.accept(w);
        return w.toByteArray();
    }
}
