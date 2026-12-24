package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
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
 * Values of a layer stand-in where the modern class is expected. Up to 1.18.2 some Forge classes were subclasses of the game's: Forge 1.18.2's
 * {@code ForgeModelBakery} extended {@code ModelBakery} (handed out by {@code ModelBakeEvent.getModelLoader()} and {@code ForgeModelBakery.instance()}),
 * and a mod's own {@code IModelData} class was model data. Their stand-ins are not ({@code ForgeModelBakery} wraps the game's bakery; a mod's model data
 * implements {@code LegacyModelData1182}), so code that passed such a value on as a {@code ModelBakery} or {@code ModelData} (an implicit upcast: no
 * cast in the bytecode) fails verification ("Bad type on operand stack"): Immersive Engineering, Mekanism, Patchouli, Farmer's Delight, Structure Gel.
 *
 * <p>This pass follows the declared class of every value (a method's return type, a field's, a cast's) and converts where a stand-in value reaches a
 * call argument (also of {@code invokedynamic}: captured lambda values), a field write or a return typed as the modern class: {@code
 * ForgeModelBakery.toBakery} (the game's bakery behind it) or {@code ModelDataBox1182.box}. Arguments below the top of the stack go through fresh locals.
 * A cast to {@code ForgeModelBakery} of a value typed {@code ModelBakery} (1.18.2's downcast, now of an unrelated class) wraps the bakery instead
 * ({@code ForgeModelBakery.fromBakery}).</p>
 */
final class StandInCoercions1201 {
    static final String FMB = "legacyconnector/v1_20_1/net/minecraftforge/client/model/ForgeModelBakery";
    static final String BAKERY = "net/minecraft/client/resources/model/ModelBakery";

    /** A stand-in class (by predicate) that converts to {@code to} through {@code owner.name(Object)}. */
    record Coercion(Predicate<String> from, String to, String owner, String name) {
        AbstractInsnNode call() {
            return new MethodInsnNode(Opcodes.INVOKESTATIC, owner, name, "(Ljava/lang/Object;)L" + to + ";", false);
        }
    }

    private StandInCoercions1201() {}

    static List<Coercion> coercions(Mc1201Hierarchy h, boolean modelData) {
        List<Coercion> out = new ArrayList<>();
        out.add(new Coercion(FMB::equals, BAKERY, FMB, "toBakery"));
        if (modelData) out.add(new Coercion(t -> ModelData1182Pass.ownData(t, h), ModelData1182Pass.MODEL_DATA, ModelData1182Pass.BOX, "box"));
        return out;
    }

    /** Converts every stand-in value that reaches a slot of the modern class; the number of conversions. */
    static int apply(ClassNode node, List<Coercion> coercions) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            n += downcasts(m);
            if (!mentions(m, coercions)) continue;
            Frame<BasicValue>[] frames;
            try {
                frames = new Analyzer<>(new Types()).analyze(node.name, m);
            } catch (AnalyzerException | RuntimeException e) {
                continue; // code the analyzer cannot follow stays as it is
            }
            List<Runnable> edits = new ArrayList<>();
            AbstractInsnNode[] insns = m.instructions.toArray();
            for (int i = 0; i < insns.length; i++) {
                Frame<BasicValue> f = frames[i];
                if (f == null) continue;
                AbstractInsnNode insn = insns[i];
                Type[] slots = slotTypes(insn, m);
                if (slots == null) continue;
                int base = f.getStackSize() - slots.length;
                if (base < 0) continue;
                Coercion[] at = new Coercion[slots.length];
                boolean any = false;
                for (int k = 0; k < slots.length; k++) {
                    at[k] = match(coercions, f.getStack(base + k), slots[k]);
                    any |= at[k] != null;
                }
                if (!any) continue;
                for (Coercion c : at) if (c != null) n++;
                edits.add(() -> convert(m, insn, slots, at));
            }
            edits.forEach(Runnable::run);
        }
        return n;
    }

    private static boolean mentions(MethodNode m, List<Coercion> coercions) {
        for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            String d = insn instanceof MethodInsnNode mi ? mi.desc : insn instanceof InvokeDynamicInsnNode id ? id.desc
                    : insn instanceof FieldInsnNode fi ? fi.desc : insn instanceof TypeInsnNode t ? t.desc : null;
            if (d == null) continue;
            for (Coercion c : coercions) if (d.contains(c.to())) return true;
        }
        for (Coercion c : coercions) if (m.desc.contains("L" + c.to() + ";")) return true; // a return of that class
        return false;
    }

    /** {@code checkcast ForgeModelBakery}: a ModelBakery value becomes the stand-in wrapping it (a stand-in value passes through). */
    private static int downcasts(MethodNode m) {
        int n = 0;
        for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof TypeInsnNode t && t.getOpcode() == Opcodes.CHECKCAST && t.desc.equals(FMB)) {
                MethodInsnNode wrap = new MethodInsnNode(Opcodes.INVOKESTATIC, FMB, "fromBakery", "(Ljava/lang/Object;)L" + FMB + ";", false);
                m.instructions.set(t, wrap);
                insn = wrap;
                n++;
            }
        }
        return n;
    }

    /** The declared types of the stack values an instruction consumes that this pass may convert (receivers excluded), or null. */
    private static Type[] slotTypes(AbstractInsnNode insn, MethodNode m) {
        if (insn instanceof MethodInsnNode mi) return Type.getArgumentTypes(mi.desc);
        if (insn instanceof InvokeDynamicInsnNode id) return Type.getArgumentTypes(id.desc);
        if (insn instanceof FieldInsnNode fi && (fi.getOpcode() == Opcodes.PUTFIELD || fi.getOpcode() == Opcodes.PUTSTATIC)) return new Type[] {Type.getType(fi.desc)};
        if (insn.getOpcode() == Opcodes.ARETURN) return new Type[] {Type.getReturnType(m.desc)};
        return null;
    }

    private static Coercion match(List<Coercion> coercions, BasicValue v, Type slot) {
        if (v == null || v.getType() == null || v.getType().getSort() != Type.OBJECT || slot.getSort() != Type.OBJECT) return null;
        String have = v.getType().getInternalName();
        for (Coercion c : coercions) if (slot.getInternalName().equals(c.to()) && !have.equals(c.to()) && c.from().test(have)) return c;
        return null;
    }

    /** Converts the marked values among the top {@code slots.length} stack values before {@code insn}. */
    private static void convert(MethodNode m, AbstractInsnNode insn, Type[] slots, Coercion[] at) {
        int first = 0;
        while (at[first] == null) first++;
        InsnList code = new InsnList();
        if (first == slots.length - 1) { // only the top value: convert in place
            code.add(at[first].call());
            m.instructions.insertBefore(insn, code);
            return;
        }
        // spill the values from the top down to the first converted one into fresh locals, then load them back, converting
        int[] local = new int[slots.length];
        int next = m.maxLocals;
        for (int k = first; k < slots.length; k++) {
            local[k] = next;
            next += slots[k].getSize();
        }
        m.maxLocals = next;
        for (int k = slots.length - 1; k >= first; k--) code.add(new VarInsnNode(slots[k].getOpcode(Opcodes.ISTORE), local[k]));
        for (int k = first; k < slots.length; k++) {
            code.add(new VarInsnNode(slots[k].getOpcode(Opcodes.ILOAD), local[k]));
            if (at[k] != null) code.add(at[k].call());
        }
        m.instructions.insertBefore(insn, code);
    }

    /** Follows the declared class of every reference value; where two different classes meet, the value is just a reference. */
    static final class Types extends BasicInterpreter {
        Types() {
            super(Opcodes.ASM9);
        }

        @Override
        public BasicValue newValue(Type type) {
            return type != null && (type.getSort() == Type.OBJECT || type.getSort() == Type.ARRAY) ? new BasicValue(type) : super.newValue(type);
        }

        @Override
        public BasicValue merge(BasicValue a, BasicValue b) {
            if (a.equals(b)) return a;
            if (a.isReference() && b.isReference()) return BasicValue.REFERENCE_VALUE;
            return super.merge(a, b);
        }
    }
}
