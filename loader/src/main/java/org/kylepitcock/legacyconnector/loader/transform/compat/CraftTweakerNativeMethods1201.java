package org.kylepitcock.legacyconnector.loader.transform.compat;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

/**
 * CraftTweaker's {@code @NativeMethod} (expansion of a type it does not own): in the 1.20.1 API its {@code parameters} element is a {@code Class<?>[]}; in
 * 1.21.1 it is a {@code MethodParameter[]} ({@code @MethodParameter(type = X.class, name = "...")}). A 1.20.1 registration read by the native CraftTweaker
 * build failed with an {@code AnnotationTypeMismatchException} while CraftTweaker gathered its integration data, and that stopped every mod. Each class
 * becomes a {@code MethodParameter} of that type, named {@code arg0, arg1...} (the 1.20.1 API had no names).
 */
public final class CraftTweakerNativeMethods1201 {
    private static final String NATIVE_METHOD = "Lcom/blamejared/crafttweaker_annotations/annotations/NativeMethod;";
    private static final String HOLDER = "Lcom/blamejared/crafttweaker_annotations/annotations/NativeMethod$Holder;";
    private static final String PARAMETER = "Lcom/blamejared/crafttweaker_annotations/annotations/NativeMethod$MethodParameter;";

    private CraftTweakerNativeMethods1201() {}

    /** Converts the class's {@code @NativeMethod} parameters; the number of annotations changed. */
    public static int apply(ClassNode node) {
        int n = 0;
        for (List<AnnotationNode> list : new List[] {node.visibleAnnotations, node.invisibleAnnotations}) {
            if (list == null) continue;
            for (AnnotationNode a : list) {
                if (NATIVE_METHOD.equals(a.desc)) n += convert(a);
                else if (HOLDER.equals(a.desc) && a.values != null) {
                    for (int i = 0; i + 1 < a.values.size(); i += 2) {
                        if (!"value".equals(a.values.get(i)) || !(a.values.get(i + 1) instanceof List<?> methods)) continue;
                        for (Object m : methods) if (m instanceof AnnotationNode method && NATIVE_METHOD.equals(method.desc)) n += convert(method);
                    }
                }
            }
        }
        return n;
    }

    static int convert(AnnotationNode method) {
        if (method.values == null) return 0;
        for (int i = 0; i + 1 < method.values.size(); i += 2) {
            if (!"parameters".equals(method.values.get(i)) || !(method.values.get(i + 1) instanceof List<?> params)) continue;
            if (params.isEmpty() || !(params.get(0) instanceof Type)) return 0;   // empty, or already 1.21.1's form
            List<AnnotationNode> converted = new ArrayList<>();
            for (int p = 0; p < params.size(); p++) {
                if (!(params.get(p) instanceof Type type)) return 0;
                AnnotationNode parameter = new AnnotationNode(PARAMETER);
                parameter.visit("type", type);
                parameter.visit("name", "arg" + p);
                converted.add(parameter);
            }
            method.values.set(i + 1, converted);
            return 1;
        }
        return 0;
    }
}
