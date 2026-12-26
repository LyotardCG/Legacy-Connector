package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

class ModelData1182PassTest {
    private static final String MD = ModelData1182Pass.MODEL_DATA;
    private static final String PROPERTY = "net/neoforged/neoforge/client/model/data/ModelProperty";

    private static ClassNode cls(String name, String... interfaces) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = name;
        node.superName = "java/lang/Object";
        node.interfaces.addAll(List.of(interfaces));
        return node;
    }

    @Test
    void ownModelDataClassGetsTheLayerInterfaceAndItsValuesAreBoxed() {
        // a mod's own data class: IModelData, mapped by the stage onto the final ModelData class
        ClassNode data = cls("x/CableData", MD);
        MethodNode getData = new MethodNode(Opcodes.ACC_PUBLIC, "getData", "(L" + PROPERTY + ";)Ljava/lang/Object;", null, null);
        getData.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        getData.instructions.add(new InsnNode(Opcodes.ARETURN));
        data.methods.add(getData);
        // a block entity handing it over as ModelData, and a model testing for it and reading a property
        ClassNode user = cls("x/CableBus");
        MethodNode give = new MethodNode(Opcodes.ACC_PUBLIC, "getModelData", "()L" + MD + ";", null, null);
        give.instructions.add(new TypeInsnNode(Opcodes.NEW, "x/CableData"));
        give.instructions.add(new InsnNode(Opcodes.DUP));
        give.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "x/CableData", "<init>", "()V", false));
        give.instructions.add(new InsnNode(Opcodes.ARETURN));
        user.methods.add(give);
        MethodNode read = new MethodNode(Opcodes.ACC_PUBLIC, "read", "(L" + MD + ";L" + PROPERTY + ";)Ljava/lang/Object;", null, null);
        read.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        read.instructions.add(new TypeInsnNode(Opcodes.INSTANCEOF, "x/CableData"));
        read.instructions.add(new InsnNode(Opcodes.POP));
        read.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        read.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        read.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, MD, "get", "(L" + PROPERTY + ";)Ljava/lang/Object;", false));
        read.instructions.add(new InsnNode(Opcodes.ARETURN));
        user.methods.add(read);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(data);
        h.add(user);

        assertTrue(ModelData1182Pass.apply(data, h) > 0);
        assertFalse(data.interfaces.contains(MD), data.interfaces.toString());
        assertTrue(data.interfaces.contains(ModelData1182Pass.LEGACY), data.interfaces.toString());
        assertTrue(data.methods.stream().anyMatch(m -> m.name.equals("get") && m.desc.equals("(L" + PROPERTY + ";)Ljava/lang/Object;")),
                "get next to the old getData");

        assertTrue(ModelData1182Pass.apply(user, h) > 0);
        assertEquals(List.of("CableData.<init>", "ModelDataBox1182.box"), calls(give));
        assertEquals(List.of("ModelDataBox1182.unbox", "ModelDataBox1182.get"), calls(read));
        MethodInsnNode get = (MethodInsnNode) last(read, MethodInsnNode.class);
        assertEquals("(Ljava/lang/Object;L" + PROPERTY + ";)Ljava/lang/Object;", get.desc);
        assertEquals(Opcodes.INVOKESTATIC, get.getOpcode());
    }

    /** Flywheel's {@code VirtualEmptyModelData.is(data)}: {@code data == INSTANCE}, false for every box; models then answered no quads (Create's shafts). */
    @Test
    void aComparisonWithAModsOwnInstanceLooksIntoTheBox() {
        ClassNode data = cls("x/OwnData", MD);
        MethodNode is = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "is", "(L" + MD + ";)Z", null, null);
        LabelNode no = new LabelNode();
        is.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        is.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, "x/OwnData", "INSTANCE", "Lx/OwnData;"));
        is.instructions.add(new JumpInsnNode(Opcodes.IF_ACMPNE, no));
        is.instructions.add(new InsnNode(Opcodes.ICONST_1));
        is.instructions.add(new InsnNode(Opcodes.IRETURN));
        is.instructions.add(no);
        is.instructions.add(new InsnNode(Opcodes.ICONST_0));
        is.instructions.add(new InsnNode(Opcodes.IRETURN));
        is.maxStack = 2;
        is.maxLocals = 1;
        data.methods.add(is);
        // two other references in a method that sees model data stay as they are
        MethodNode other = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "other", "(L" + MD + ";Ljava/lang/String;Ljava/lang/String;)V", null, null);
        LabelNode end = new LabelNode();
        other.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        other.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        other.instructions.add(new JumpInsnNode(Opcodes.IF_ACMPEQ, end));
        other.instructions.add(end);
        other.instructions.add(new InsnNode(Opcodes.RETURN));
        other.maxStack = 2;
        other.maxLocals = 3;
        data.methods.add(other);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(data);

        ModelData1182Pass.apply(data, h);
        assertEquals(List.of("ModelDataBox1182.unbox", "ModelDataBox1182.unbox"), calls(is));
        assertEquals(List.of(), calls(other));
    }

    @Test
    void codeWithoutModelDataIsLeftAlone() {
        ClassNode plain = cls("x/Plain");
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "f", "(Ljava/lang/Object;)Ljava/lang/Object;", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, "java/lang/String"));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        plain.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(plain);
        assertEquals(0, ModelData1182Pass.apply(plain, h));
    }

    @Test
    void aCastToTheOldInterfaceBoxesTheValue() {
        // Framed Blocks: (IModelData) data.getData(SUB) holds the mod's own ModelDataMap subclass, and the old interface is the final ModelData now
        ClassNode user = cls("x/DoubleModel");
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "sub", "(Ljava/lang/Object;)Ljava/lang/Object;", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, MD));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        user.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(user);
        assertTrue(ModelData1182Pass.apply(user, h) > 0);
        assertEquals(List.of("ModelDataBox1182.box"), calls(m));
        assertEquals(Opcodes.CHECKCAST, m.instructions.get(2).getOpcode(), "the box comes before the cast");
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode insn : m.instructions) {
            if (insn instanceof MethodInsnNode c) out.add(c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name);
        }
        return out;
    }

    @Test
    void interfaceCallOfTheOldInterfaceBecomesAVirtualCallOfTheClass() {
        // a 1.16.5 jar: invokeinterface IModelData.hasProperty, owner and name renamed to ModelData.has but the opcode still the interface one
        ClassNode user = cls("x/FlowerRenderer");
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "test", "(L" + MD + ";L" + PROPERTY + ";)Z", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        MethodInsnNode call = new MethodInsnNode(Opcodes.INVOKEINTERFACE, MD, "has", "(L" + PROPERTY + ";)Z", true);
        m.instructions.add(call);
        m.instructions.add(new InsnNode(Opcodes.IRETURN));
        user.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(user);
        assertTrue(ModelData1182Pass.apply(user, h) > 0);
        assertFalse(call.itf);
        assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
        assertEquals(ModelData1182Pass.BOX, call.owner);
    }

    @Test
    void listCopiedIntoAModelDataArrayBoxesItsElements() {
        // list.toArray(new IModelData[0]): the array type is the final ModelData now, a mod's own data cannot be stored in it
        ClassNode user = cls("x/SmartModel");
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "combine", "(Ljava/util/List;)[Ljava/lang/Object;", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new InsnNode(Opcodes.ICONST_0));
        m.instructions.add(new TypeInsnNode(Opcodes.ANEWARRAY, MD));
        MethodInsnNode call = new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/List", "toArray", "([Ljava/lang/Object;)[Ljava/lang/Object;", true);
        m.instructions.add(call);
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        // an array of another type is left alone
        MethodNode other = new MethodNode(Opcodes.ACC_PUBLIC, "names", "(Ljava/util/List;)[Ljava/lang/Object;", null, null);
        other.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        other.instructions.add(new InsnNode(Opcodes.ICONST_0));
        other.instructions.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/String"));
        MethodInsnNode plain = new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/List", "toArray", "([Ljava/lang/Object;)[Ljava/lang/Object;", true);
        other.instructions.add(plain);
        other.instructions.add(new InsnNode(Opcodes.ARETURN));
        user.methods.add(m);
        user.methods.add(other);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(user);
        assertTrue(ModelData1182Pass.apply(user, h) > 0);
        assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
        assertEquals(ModelData1182Pass.BOX, call.owner);
        assertEquals("(Ljava/util/Collection;[Ljava/lang/Object;)[Ljava/lang/Object;", call.desc);
        assertFalse(call.itf);
        assertEquals(Opcodes.INVOKEINTERFACE, plain.getOpcode());
        assertEquals("java/util/List", plain.owner);
    }

    @Test
    void storesIntoAModelDataArrayAreBoxed() {
        // new IModelData[] {own, other}: anewarray (a ModelData[] now), dup, index, value, aastore; a String[] store is left alone
        ClassNode user = cls("x/SplitModel");
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "combine", "(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;", null, null);
        m.instructions.add(new InsnNode(Opcodes.ICONST_1));
        m.instructions.add(new TypeInsnNode(Opcodes.ANEWARRAY, MD));
        m.instructions.add(new VarInsnNode(Opcodes.ASTORE, 3));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        m.instructions.add(new InsnNode(Opcodes.ICONST_0));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        InsnNode store = new InsnNode(Opcodes.AASTORE);
        m.instructions.add(store);
        m.instructions.add(new InsnNode(Opcodes.ICONST_1));
        m.instructions.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/String"));
        m.instructions.add(new InsnNode(Opcodes.DUP));
        m.instructions.add(new InsnNode(Opcodes.ICONST_0));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        InsnNode plain = new InsnNode(Opcodes.AASTORE);
        m.instructions.add(plain);
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = 4;
        m.maxLocals = 4;
        user.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(user);
        assertTrue(ModelData1182Pass.apply(user, h) > 0);
        assertTrue(store.getPrevious() instanceof MethodInsnNode c && c.owner.equals(ModelData1182Pass.BOX) && c.name.equals("box"),
                "the value stored into the model data array is boxed");
        assertTrue(plain.getPrevious() instanceof VarInsnNode, "the String[] store is left alone");
    }

    private static AbstractInsnNode last(MethodNode m, Class<?> type) {
        AbstractInsnNode found = null;
        for (AbstractInsnNode insn : m.instructions) if (type.isInstance(insn)) found = insn;
        return found;
    }
}
