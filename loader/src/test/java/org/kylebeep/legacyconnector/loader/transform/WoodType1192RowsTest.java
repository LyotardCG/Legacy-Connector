package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A mod's own wood type class ({@code class ModWoodType extends WoodType}, constructor {@code super(name)}) and the set it adds its wood types to. */
class WoodType1192RowsTest {
    private static final String WOOD = "net/minecraft/world/level/block/state/properties/WoodType", SET = "Lnet/minecraft/world/level/block/state/properties/BlockSetType;";

    @Test
    void aModsOwnWoodType() {
        for (String version : new String[] {"1.16.5", "1.17.1", "1.18.2", "1.19.2"}) {
            ClassNode node = new ClassNode();
            node.version = Opcodes.V1_8;
            node.access = Opcodes.ACC_PUBLIC;
            node.name = "test/ModWoodType";
            node.superName = WOOD;
            MethodNode ctor = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "(Ljava/lang/String;)V", null, null);
            ctor.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            ctor.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            ctor.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, WOOD, "<init>", "(Ljava/lang/String;)V", false));
            ctor.instructions.add(new InsnNode(Opcodes.RETURN));
            MethodNode plain = new MethodNode(Opcodes.ACC_STATIC, "plain", "()L" + WOOD + ";", null, null);
            plain.instructions.add(new TypeInsnNode(Opcodes.NEW, WOOD));
            plain.instructions.add(new InsnNode(Opcodes.DUP));
            plain.instructions.add(new LdcInsnNode("test"));
            plain.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, WOOD, "<init>", "(Ljava/lang/String;)V", false));
            plain.instructions.add(new InsnNode(Opcodes.ARETURN));
            MethodNode all = new MethodNode(Opcodes.ACC_STATIC, "all", "()Ljava/util/Set;", null, null);
            all.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, WOOD, "VALUES", "Ljava/util/Set;"));
            all.instructions.add(new InsnNode(Opcodes.ARETURN));
            for (MethodNode m : List.of(ctor, plain, all)) {
                m.maxStack = 4;
                m.maxLocals = 2;
                node.methods.add(m);
            }
            Mc1201Hierarchy h = new Mc1201Hierarchy();
            h.add(node);
            Mc1201Tables tables = Mc1201Tables.forSource(version);
            Random1182Pass.apply(node, h, tables.calls.keySet(), tables);
            Mc1201Migration.apply(node, h, tables);

            List<String> built = List.of("woodSet(Ljava/lang/String;)" + SET, "<init>(Ljava/lang/String;" + SET + ")V");
            assertEquals(built, calls(ctor), version);
            assertEquals(built, calls(plain), version);
            assertEquals(List.of("woodTypes()Ljava/util/Set;"), calls(all), version);
        }
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (var i : m.instructions) if (i instanceof MethodInsnNode c) out.add(c.name + c.desc);
        return out;
    }
}
