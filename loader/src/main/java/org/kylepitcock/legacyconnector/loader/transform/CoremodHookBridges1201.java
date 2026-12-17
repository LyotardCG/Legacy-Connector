package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A legacy JavaScript coremod inserts calls to the mod's static hook methods into vanilla classes ({@code EnchHooks.getMaxLevel(enchantment)} in
 * {@code Enchantment} code). The hook's signature names types the layer migrated in mod code ({@code Enchantment} became {@code LegacyEnchantment}),
 * which vanilla code does not hold, so the call cannot be made as written. This pass gives each such hook a vanilla-typed overload (same name, the
 * vanilla types in its descriptor) that converts the arguments to the layer's types, calls the hook and converts its result back; the coremod guard
 * ({@link JsCoremods1201}) points the call it inserts into a vanilla class at that overload. The hook runs as the mod wrote it, for vanilla objects too.
 * <p>
 * Only types with a lossless conversion both ways are handled ({@link #CONVERSIONS}); a hook naming another layer type gets no overload, and the guard
 * skips that patch and reports it.
 */
public final class CoremodHookBridges1201 {
    private CoremodHookBridges1201() {}

    /** A layer type, the vanilla type it stands for, and the static converters both ways. */
    record Conversion(String layer, String vanilla, String toLayerOwner, String toLayer, String toVanillaOwner, String toVanilla) {}

    static final List<Conversion> CONVERSIONS = List.of(
            new Conversion("org/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyEnchantment", "net/minecraft/world/item/enchantment/Enchantment",
                    "org/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyEnchantments", "legacyOf",
                    "org/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyEnchantments", "vanillaOf"));

    /** The descriptor with every converted layer type replaced by its vanilla type, or null when another layer type remains. */
    public static String vanillaDescriptor(String desc) {
        String out = desc;
        for (Conversion c : CONVERSIONS) {
            if (out.contains("[L" + c.layer() + ";")) return null;   // arrays have no element-wise conversion here
            out = out.replace("L" + c.layer() + ";", "L" + c.vanilla() + ";");
        }
        return out.contains("Lorg/kylepitcock/legacyconnector/") ? null : out;
    }

    /**
     * Adds the overloads to the classes the converted coremod scripts name (internal or dotted names). Returns how many were added; the class bytes in
     * {@code classes} are replaced.
     */
    public static int apply(Map<String, byte[]> classes, Collection<String> scripts) {
        if (scripts.isEmpty()) return 0;
        int added = 0;
        for (Map.Entry<String, byte[]> e : classes.entrySet()) {
            String internal = e.getKey().substring(0, e.getKey().length() - ".class".length());
            boolean named = false;
            for (String s : scripts) {
                if (s.contains(internal) || s.contains(internal.replace('/', '.'))) {
                    named = true;
                    break;
                }
            }
            if (!named) continue;
            ClassNode node = new ClassNode();
            new ClassReader(e.getValue()).accept(node, 0);
            int here = addOverloads(node);
            if (here == 0) continue;
            ClassWriter w = new ClassWriter(0);
            node.accept(w);
            e.setValue(w.toByteArray());
            added += here;
        }
        return added;
    }

    static int addOverloads(ClassNode node) {
        boolean itf = (node.access & Opcodes.ACC_INTERFACE) != 0;
        Set<String> existing = new HashSet<>();
        for (MethodNode m : node.methods) existing.add(m.name + m.desc);
        List<MethodNode> out = new ArrayList<>();
        for (MethodNode m : node.methods) {
            if ((m.access & Opcodes.ACC_STATIC) == 0 || (m.access & Opcodes.ACC_PUBLIC) == 0 || m.name.startsWith("<")) continue;
            if (!m.desc.contains("Lorg/kylepitcock/legacyconnector/")) continue;
            String vanilla = vanillaDescriptor(m.desc);
            if (vanilla == null || vanilla.equals(m.desc) || !existing.add(m.name + vanilla)) continue;
            MethodNode b = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, m.name, vanilla, null, null);
            Type[] args = Type.getArgumentTypes(m.desc);
            int slot = 0;
            int stack = 0;
            for (Type a : args) {
                b.visitVarInsn(a.getOpcode(Opcodes.ILOAD), slot);
                Conversion c = conversion(a);
                if (c != null) b.visitMethodInsn(Opcodes.INVOKESTATIC, c.toLayerOwner(), c.toLayer(), "(L" + c.vanilla() + ";)L" + c.layer() + ";", false);
                slot += a.getSize();
                stack += a.getSize();
            }
            b.visitMethodInsn(Opcodes.INVOKESTATIC, node.name, m.name, m.desc, itf);
            Type ret = Type.getReturnType(m.desc);
            Conversion rc = conversion(ret);
            if (rc != null) b.visitMethodInsn(Opcodes.INVOKESTATIC, rc.toVanillaOwner(), rc.toVanilla(), "(L" + rc.layer() + ";)L" + rc.vanilla() + ";", false);
            b.visitInsn(ret.getOpcode(Opcodes.IRETURN));
            b.visitMaxs(Math.max(stack, ret.getSize()), slot);
            out.add(b);
        }
        node.methods.addAll(out);
        return out.size();
    }

    private static Conversion conversion(Type t) {
        if (t.getSort() != Type.OBJECT) return null;
        for (Conversion c : CONVERSIONS) if (c.layer().equals(t.getInternalName())) return c;
        return null;
    }
}
