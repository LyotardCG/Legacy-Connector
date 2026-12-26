package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

/**
 * Forward stage B: Forge 1.18.2's {@code IModelData} was an interface that mods implemented with their own classes (a cable bus's connection data, a
 * library's single-property data); Forge 41 replaced it with one final class, {@code ModelData}, which the stage maps it to. A class still naming it as
 * an interface would fail to load ({@code IncompatibleClassChangeError}). This pass, on the translated class (host names):
 * <ul>
 *   <li>gives such a class {@code LegacyModelData1182} instead (with {@code get}/{@code has} next to the old {@code getData}/{@code hasProperty});</li>
 *   <li>turns every {@code getData}/{@code hasProperty}/{@code setData} call on model data into {@code ModelDataBox1182}, which answers for both kinds;</li>
 *   <li>boxes the value where a {@code ModelData} is handed over without the layer knowing its class: a return, the last argument of a call, a field
 *       write ({@code ModelDataBox1182.box}, a no-op on a real {@code ModelData});</li>
 *   <li>unboxes before a cast to or {@code instanceof} test of a mod's own model data class, and boxes before a cast to the old interface;</li>
 *   <li>boxes the elements when a collection is copied into a new model data array ({@code list.toArray(new IModelData[0])}), and the value of every
 *       array store into a model data array ({@code new IModelData[] {own, other}}).</li>
 *   <li>unboxes both sides of a {@code ==}/{@code !=} on model data: a mod asks whether it was handed its own instance ({@code data == INSTANCE}), and that
 *       one arrives in a box.</li>
 * </ul>
 * The runtime classes are in {@code org.kylebeep.legacyconnector.v1_18_2.migrate}.
 */
final class ModelData1182Pass {
    static final String MODEL_DATA = "net/neoforged/neoforge/client/model/data/ModelData";
    static final String LEGACY = "org/kylebeep/legacyconnector/v1_18_2/migrate/LegacyModelData1182";
    static final String BOX = "org/kylebeep/legacyconnector/v1_18_2/migrate/ModelDataBox1182";
    /** the layer's stand-in super class for a mod's subclass of 1.18.2's ModelDataMap (mapped to the final ModelData) */
    static final String MAP = "org/kylebeep/legacyconnector/v1_18_2/migrate/LegacyModelDataMap1182";
    private static final String OLD_INTERFACE = "net/minecraftforge/client/model/data/IModelData";
    private static final String PROPERTY = "net/neoforged/neoforge/client/model/data/ModelProperty";
    private static final String MD = "L" + MODEL_DATA + ";";

    private ModelData1182Pass() {}

    static int apply(ClassNode node, Mc1201Hierarchy h) {
        int n = 0;
        if (node.interfaces.remove(MODEL_DATA) | node.interfaces.remove(OLD_INTERFACE)) {
            if (!node.interfaces.contains(LEGACY)) node.interfaces.add(LEGACY);
            bridge(node, "get", "getData", "(L" + PROPERTY + ";)Ljava/lang/Object;");
            bridge(node, "has", "hasProperty", "(L" + PROPERTY + ";)Z");
            n++;
        }
        if (MODEL_DATA.equals(node.superName)) {
            // a subclass of 1.18.2's ModelDataMap: the map stand-in below it, its super calls (constructor, getData/hasProperty/setData) go there
            node.superName = MAP;
            for (MethodNode m : node.methods) {
                if (m.instructions == null) continue;
                for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                    if (insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESPECIAL && call.owner.equals(MODEL_DATA)) call.owner = MAP;
                }
            }
            // its overrides under the old names answer the interface's get/has too
            bridge(node, "get", "getData", "(L" + PROPERTY + ";)Ljava/lang/Object;");
            bridge(node, "has", "hasProperty", "(L" + PROPERTY + ";)Z");
            n++;
        }
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            n += boxArrayStores(node, m);
            n += unboxComparisons(node, m);
            boolean returnsData = Type.getReturnType(m.desc).getDescriptor().equals(MD);
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode call) {
                    if (call.owner.equals(BOX)) continue;
                    // collection.toArray(new IModelData[n]): the array is a ModelData[] now, which a mod's own data cannot be stored in
                    if (call.name.equals("toArray") && call.desc.equals("([Ljava/lang/Object;)[Ljava/lang/Object;") && call.getOpcode() != Opcodes.INVOKESTATIC
                            && previous(call) instanceof TypeInsnNode t && t.getOpcode() == Opcodes.ANEWARRAY && t.desc.equals(MODEL_DATA)) {
                        call.setOpcode(Opcodes.INVOKESTATIC);
                        call.owner = BOX;
                        call.desc = "(Ljava/util/Collection;[Ljava/lang/Object;)[Ljava/lang/Object;";
                        call.itf = false;
                        n++;
                        continue;
                    }
                    // an interface call of the old interface's methods (the call kept INVOKEINTERFACE when the owner became the final class): a 1.16.5 jar's
                    // IModelData.hasProperty is ModelData.has, which only an INVOKEVIRTUAL (or the helper below) can reach
                    if (call.owner.equals(MODEL_DATA) && call.getOpcode() == Opcodes.INVOKEINTERFACE) {
                        call.setOpcode(Opcodes.INVOKEVIRTUAL);
                        call.itf = false;
                        n++;
                    }
                    String helper = call.owner.equals(MODEL_DATA) && call.getOpcode() == Opcodes.INVOKEVIRTUAL ? helperOf(call) : null;
                    if (helper != null) {
                        call.setOpcode(Opcodes.INVOKESTATIC);
                        call.desc = "(Ljava/lang/Object;" + call.desc.substring(1);
                        call.owner = BOX;
                        call.name = helper;
                        call.itf = false;
                        n++;
                        continue;
                    }
                    Type[] args = Type.getArgumentTypes(call.desc);
                    if (args.length > 0 && args[args.length - 1].getDescriptor().equals(MD)) {
                        m.instructions.insertBefore(call, box());
                        n++;
                    }
                } else if (insn.getOpcode() == Opcodes.ARETURN && returnsData) {
                    m.instructions.insertBefore(insn, box());
                    n++;
                } else if (insn instanceof FieldInsnNode f && (f.getOpcode() == Opcodes.PUTFIELD || f.getOpcode() == Opcodes.PUTSTATIC) && f.desc.equals(MD)) {
                    m.instructions.insertBefore(insn, box());
                    n++;
                } else if (insn instanceof TypeInsnNode t && t.getOpcode() == Opcodes.CHECKCAST && t.desc.equals(MODEL_DATA)) {
                    // (IModelData) data.getData(SUB): a mod's own data (Framed Blocks' FramedBlockData, a ModelDataMap) held as the old interface, which is
                    // the final ModelData now: boxed, as where it is handed over (a no-op on a real ModelData)
                    m.instructions.insertBefore(insn, box());
                    n++;
                } else if (insn instanceof TypeInsnNode t && (t.getOpcode() == Opcodes.CHECKCAST || t.getOpcode() == Opcodes.INSTANCEOF) && ownData(t.desc, h)) {
                    m.instructions.insertBefore(insn, unbox());
                    n++;
                }
            }
        }
        return n;
    }

    private static final String MD_ARRAY = "[" + MD;

    /**
     * {@code IModelData[]} is a {@code ModelData[]} now, which a mod's own model data cannot be stored in ({@code ArrayStoreException}): the value of
     * an array store into such an array is boxed. Only methods that make or receive such an array are analysed (array types followed through locals
     * and stack copies).
     */
    private static int boxArrayStores(ClassNode owner, MethodNode m) {
        boolean touches = m.desc.contains(MD_ARRAY);
        for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null && !touches; insn = insn.getNext()) {
            touches = insn instanceof TypeInsnNode t && t.getOpcode() == Opcodes.ANEWARRAY && t.desc.equals(MODEL_DATA)
                    || insn instanceof MethodInsnNode c && c.desc.contains(MD_ARRAY)
                    || insn instanceof FieldInsnNode f && f.desc.equals(MD_ARRAY);
        }
        if (!touches) return 0;
        Frame<BasicValue>[] frames;
        try {
            frames = new Analyzer<>(new ExactReferences()).analyze(owner.name, m);
        } catch (AnalyzerException | RuntimeException e) {
            return 0;
        }
        java.util.List<AbstractInsnNode> stores = new java.util.ArrayList<>();
        AbstractInsnNode[] insns = m.instructions.toArray();
        for (int i = 0; i < insns.length; i++) {
            if (insns[i].getOpcode() != Opcodes.AASTORE || frames[i] == null) continue;
            Frame<BasicValue> f = frames[i];
            BasicValue array = f.getStack(f.getStackSize() - 3);
            if (array.getType() != null && array.getType().getDescriptor().equals(MD_ARRAY)) stores.add(insns[i]);
        }
        for (AbstractInsnNode store : stores) m.instructions.insertBefore(store, box());
        return stores.size();
    }

    /** {@code a == b} and {@code a != b} where one side is a {@code ModelData}: the values inside the boxes are compared, as the old interface's were. */
    private static int unboxComparisons(ClassNode owner, MethodNode m) {
        boolean compares = false, touches = m.desc.contains(MD);
        for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null && !(compares && touches); insn = insn.getNext()) {
            compares |= insn.getOpcode() == Opcodes.IF_ACMPEQ || insn.getOpcode() == Opcodes.IF_ACMPNE;
            touches |= insn instanceof TypeInsnNode t && t.desc.equals(MODEL_DATA) || insn instanceof MethodInsnNode c && c.desc.contains(MD)
                    || insn instanceof FieldInsnNode f && f.desc.equals(MD);
        }
        if (!compares || !touches) return 0;
        Frame<BasicValue>[] frames;
        try {
            frames = new Analyzer<>(new ExactReferences()).analyze(owner.name, m);
        } catch (AnalyzerException | RuntimeException e) {
            return 0;
        }
        int n = 0;
        AbstractInsnNode[] insns = m.instructions.toArray();
        for (int i = 0; i < insns.length; i++) {
            if (insns[i].getOpcode() != Opcodes.IF_ACMPEQ && insns[i].getOpcode() != Opcodes.IF_ACMPNE || frames[i] == null) continue;
            Frame<BasicValue> f = frames[i];
            if (!isModelData(f.getStack(f.getStackSize() - 1)) && !isModelData(f.getStack(f.getStackSize() - 2))) continue;
            // which side is which does not matter to the comparison
            m.instructions.insertBefore(insns[i], unbox());
            m.instructions.insertBefore(insns[i], new InsnNode(Opcodes.SWAP));
            m.instructions.insertBefore(insns[i], unbox());
            n++;
        }
        return n;
    }

    private static boolean isModelData(BasicValue v) {
        return v.getType() != null && v.getType().getDescriptor().equals(MD);
    }

    /** {@link BasicInterpreter} keeping each reference's exact type (two different ones merge to a plain reference). */
    private static final class ExactReferences extends BasicInterpreter {
        ExactReferences() {
            super(Opcodes.ASM9);
        }

        @Override
        public BasicValue newValue(Type type) {
            if (type != null && (type.getSort() == Type.OBJECT || type.getSort() == Type.ARRAY)) return new BasicValue(type);
            return super.newValue(type);
        }

        @Override
        public BasicValue merge(BasicValue a, BasicValue b) {
            if (a.equals(b)) return a;
            if (a.isReference() && b.isReference()) return BasicValue.REFERENCE_VALUE;
            return super.merge(a, b);
        }
    }

    /** The instruction before {@code insn}, skipping labels, line numbers and frames. */
    private static AbstractInsnNode previous(AbstractInsnNode insn) {
        AbstractInsnNode p = insn.getPrevious();
        while (p != null && p.getOpcode() < 0) p = p.getPrevious();
        return p;
    }

    /** The helper of a call of the old interface's methods on model data (names after the member renames, or the old ones), or null. */
    private static String helperOf(MethodInsnNode call) {
        String p = "(L" + PROPERTY + ";";
        return switch (call.name) {
            case "get", "getData" -> call.desc.equals(p + ")Ljava/lang/Object;") ? "get" : null;
            case "has", "hasProperty" -> call.desc.equals(p + ")Z") ? "has" : null;
            case "setData" -> call.desc.equals(p + "Ljava/lang/Object;)Ljava/lang/Object;") ? "setData" : null;
            default -> null;
        };
    }

    /** A mod's own model data class (of this jar or a jar of its set). */
    static boolean ownData(String type, Mc1201Hierarchy h) {
        if (type.startsWith("[") || type.equals(MODEL_DATA) || type.equals(LEGACY) || !h.isMod(type) && !h.knows(type)) return false;
        return h.isSubclassOf(type, LEGACY) || h.isSubclassOf(type, OLD_INTERFACE) || h.isSubclassOf(type, MODEL_DATA);
    }

    private static MethodInsnNode box() {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, BOX, "box", "(Ljava/lang/Object;)" + MD, false);
    }

    private static MethodInsnNode unbox() {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, BOX, "unbox", "(Ljava/lang/Object;)Ljava/lang/Object;", false);
    }

    /** {@code name} calling the class's {@code old} method, when the class declares only the old one. */
    private static void bridge(ClassNode node, String name, String old, String desc) {
        boolean hasNew = node.methods.stream().anyMatch(x -> x.name.equals(name) && x.desc.equals(desc));
        boolean hasOld = node.methods.stream().anyMatch(x -> x.name.equals(old) && x.desc.equals(desc));
        if (hasNew || !hasOld) return;
        MethodNode out = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_SYNTHETIC, name, desc, null, null);
        out.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        out.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        out.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, old, desc, false));
        out.instructions.add(new InsnNode(Type.getReturnType(desc).getOpcode(Opcodes.IRETURN)));
        out.maxStack = 2;
        out.maxLocals = 2;
        node.methods.add(out);
    }
}
