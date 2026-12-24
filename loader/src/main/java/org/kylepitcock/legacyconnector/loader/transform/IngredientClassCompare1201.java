package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.List;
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
 * Forge 1.19.2/1.20.1 custom ingredients were {@code Ingredient} subclasses; on 1.21.1 most are a plain {@code Ingredient} carrying an
 * {@code ICustomIngredient}. Legacy code told a vanilla ingredient apart with {@code ingredient.getClass() == Ingredient.class}. Only that test is
 * redirected to {@code IngredientClasses1201.classOf} (a plain Ingredient with a custom part answers the part's class, so the test says "not vanilla"):
 * the {@code getClass()} whose result is compared, by {@code ==}, {@code !=} or {@code equals}, with the constant {@code Ingredient.class}.
 * <p>
 * Every other {@code getClass()} keeps the object's own class, so it agrees with a cast: code that looks a handler up by class and then casts to
 * that class (a class-keyed map of ingredient handlers) gets {@code Ingredient} and casts to {@code Ingredient}. Answering the custom part's class there
 * made the cast fail on the plain Ingredient that carries it.
 */
final class IngredientClassCompare1201 {
    private IngredientClassCompare1201() {}

    static final String INGREDIENT = "net/minecraft/world/item/crafting/Ingredient";
    static final String HELPER = "org/kylepitcock/legacyconnector/v1_20_1/migrate/IngredientClasses1201";
    private static final String GET_CLASS_DESC = "()Ljava/lang/Class;";

    /** Rewrites the qualifying {@code getClass()} calls of every method of {@code node}; returns how many. */
    static int apply(ClassNode node) {
        int changed = 0;
        for (MethodNode m : node.methods) changed += apply(node.name, m);
        return changed;
    }

    static int apply(String owner, MethodNode m) {
        if (m.instructions == null || m.instructions.size() == 0) return 0;
        boolean hasGetClass = false, hasConstant = false;
        for (AbstractInsnNode i : m.instructions) {
            if (isGetClass(i)) hasGetClass = true;
            else if (isIngredientConstant(i)) hasConstant = true;
        }
        if (!hasGetClass || !hasConstant) return 0;
        Frame<SourceValue>[] frames;
        try {
            frames = new Analyzer<>(new SourceInterpreter()).analyze(owner, m);
        } catch (AnalyzerException | RuntimeException e) {
            return 0;
        }
        List<MethodInsnNode> marked = new ArrayList<>();
        AbstractInsnNode[] insns = m.instructions.toArray();
        for (int k = 0; k < insns.length; k++) {
            AbstractInsnNode i = insns[k];
            Frame<SourceValue> f = frames[k];
            if (f == null || !isCompare(i)) continue;
            int top = f.getStackSize();
            if (top < 2) continue;
            SourceValue a = f.getStack(top - 2), b = f.getStack(top - 1);
            mark(a, b, marked);
            mark(b, a, marked);
        }
        for (MethodInsnNode call : marked) {
            if (call.getOpcode() == Opcodes.INVOKESTATIC) continue; // already rewritten (both operands' sources may name it twice)
            m.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "classOf", "(Ljava/lang/Object;)Ljava/lang/Class;", false));
        }
        return (int) marked.stream().distinct().count();
    }

    /** {@code value} comes only from a {@code getClass()} call and {@code other} only from the {@code Ingredient.class} constant. */
    private static void mark(SourceValue value, SourceValue other, List<MethodInsnNode> marked) {
        if (value.insns.isEmpty() || other.insns.isEmpty()) return;
        for (AbstractInsnNode o : other.insns) if (!isIngredientConstant(o)) return;
        for (AbstractInsnNode v : value.insns) if (!isGetClass(v)) return;
        for (AbstractInsnNode v : value.insns) if (!marked.contains(v)) marked.add((MethodInsnNode) v);
    }

    private static boolean isCompare(AbstractInsnNode i) {
        int op = i.getOpcode();
        if (op == Opcodes.IF_ACMPEQ || op == Opcodes.IF_ACMPNE) return true;
        return op == Opcodes.INVOKEVIRTUAL && i instanceof MethodInsnNode c && c.name.equals("equals") && c.desc.equals("(Ljava/lang/Object;)Z")
                && (c.owner.equals("java/lang/Object") || c.owner.equals("java/lang/Class"));
    }

    static boolean isGetClass(AbstractInsnNode i) {
        return i instanceof MethodInsnNode c && c.getOpcode() == Opcodes.INVOKEVIRTUAL && c.name.equals("getClass") && c.desc.equals(GET_CLASS_DESC);
    }

    private static boolean isIngredientConstant(AbstractInsnNode i) {
        return i instanceof LdcInsnNode l && l.cst instanceof Type t && t.getSort() == Type.OBJECT && t.getInternalName().equals(INGREDIENT);
    }
}
