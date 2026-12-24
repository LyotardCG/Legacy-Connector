package org.kylepitcock.legacyconnector.loader.transform;

import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Legacy mixin hooks on {@code RecipeManager.apply(Map<ResourceLocation, JsonElement>, ResourceManager, ProfilerFiller)} read and edit the recipe JSON
 * before it is parsed (recipe unifiers, script mods). The recipes are 1.21.1 files by then (the loader converted the legacy jars' own ones), so the
 * hook found none of the {@code "item"} results and {@code forge:} tags it looks for. Such a handler's body is wrapped: on entry its map argument becomes
 * the layer's legacy view ({@code LegacyRecipeJson1201.enter}), and before every return the view puts the hook's changes back
 * ({@code LegacyRecipeJson1201.exit}). Only legacy handlers see the old shape; every other hook keeps seeing 1.21.1 recipes.
 */
final class RecipeJsonHooks1201 implements Opcodes {
    static final String TARGET = "net/minecraft/world/item/crafting/RecipeManager";
    static final String HELPER = "org/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyRecipeJson1201";
    private static final String MAP = "Ljava/util/Map;";
    /** apply's name in 1.21.1 and its SRG name (a selector a refmap did not rename). */
    private static final List<String> NAMES = List.of("apply", "m_5787_");
    /** Only {@code @Inject}: a handler that returns the map ({@code @ModifyVariable}, {@code @ModifyArg}) would hand the view back to the method. */
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";

    private RecipeJsonHooks1201() {}

    /** Wraps the recipe-map handlers of a mixin into {@code target}; answers how many. */
    static int apply(ClassNode node, String target) {
        if (!TARGET.equals(target)) return 0;
        int wrapped = 0;
        for (MethodNode m : node.methods) {
            if (!targetsApply(m.visibleAnnotations) && !targetsApply(m.invisibleAnnotations)) continue;
            Type[] args = Type.getArgumentTypes(m.desc);
            if (args.length == 0 || !MAP.equals(args[0].getDescriptor())) continue;
            if (wrap(m, node.name)) wrapped++;
        }
        return wrapped;
    }

    private static boolean targetsApply(List<AnnotationNode> annotations) {
        if (annotations == null) return false;
        for (AnnotationNode a : annotations) {
            if (!INJECT.equals(a.desc) || !(value(a, "method") instanceof List<?> selectors)) continue;
            for (Object s : selectors) if (s instanceof String selector && selectsApply(selector)) return true;
        }
        return false;
    }

    /** {@code apply}, {@code apply(Ljava/util/Map;...)V}, {@code Lowner;apply(...)V} or the SRG name, with a map first when a descriptor is given. */
    static boolean selectsApply(String selector) {
        String s = selector;
        int paren = s.indexOf('(');
        int owner = s.indexOf(';');
        if (s.startsWith("L") && owner > 0 && (paren < 0 || owner < paren)) {
            s = s.substring(owner + 1);
            paren = s.indexOf('(');
        }
        if (paren >= 0) {
            if (!s.startsWith("(" + MAP, paren)) return false;
            s = s.substring(0, paren);
        }
        return NAMES.contains(s);
    }

    /** {@code owner}: the mixin class, handed to the view (a hook whose mod reads tags under their 1.21.1 names keeps them so). */
    private static boolean wrap(MethodNode m, String owner) {
        if (m.instructions == null || m.instructions.size() == 0) return false;
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof MethodInsnNode c && c.owner.equals(HELPER)) return false; // already wrapped
        }
        int slot = (m.access & ACC_STATIC) != 0 ? 0 : 1;
        InsnList enter = new InsnList();
        enter.add(new VarInsnNode(ALOAD, slot));
        enter.add(new LdcInsnNode(owner));
        enter.add(new MethodInsnNode(INVOKESTATIC, HELPER, "enter", "(" + MAP + "Ljava/lang/String;)" + MAP, false));
        enter.add(new VarInsnNode(ASTORE, slot));
        m.instructions.insert(enter);
        for (AbstractInsnNode in : m.instructions.toArray()) {
            int op = in.getOpcode();
            if (op < IRETURN || op > RETURN) continue;
            InsnList exit = new InsnList();
            exit.add(new VarInsnNode(ALOAD, slot));
            exit.add(new MethodInsnNode(INVOKESTATIC, HELPER, "exit", "(" + MAP + ")V", false));
            m.instructions.insertBefore(in, exit);
        }
        m.maxStack = Math.max(m.maxStack, 2) + 2;
        return true;
    }

    private static Object value(AnnotationNode annotation, String key) {
        if (annotation.values != null) for (int i = 0; i < annotation.values.size(); i += 2) {
            if (key.equals(annotation.values.get(i))) return annotation.values.get(i + 1);
        }
        return null;
    }
}
