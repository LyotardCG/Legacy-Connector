package org.kylebeep.legacyconnector.mixinplugin;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The annotations of a mixin's handler as its author wrote them. Before the mixins of a class apply, MixinExtras puts the injector annotation of a handler with
 * {@code @Local}, {@code @Share} or {@code @Cancellable} parameters, with an {@code @Expression} or with a redirect of {@code NEW} inside an annotation of its own
 * ({@code SugarWrapper}, {@code ExpressionInjectorWrapper}, {@code FactoryRedirectWrapper}: the value {@code original}), and moves the parameters' annotations into the
 * value {@code sugars}. Read as they are, such a handler hooks nothing and reads no local.
 */
final class HandlerAnnotations {
    private HandlerAnnotations() {}

    /** Every annotation of the handler, with those inside a wrapper ({@code original}, {@code sugars}) in the order found. */
    static List<AnnotationNode> of(MethodNode handler) {
        List<AnnotationNode> out = new ArrayList<>();
        if (handler.visibleAnnotations != null) for (AnnotationNode a : handler.visibleAnnotations) add(a, out);
        if (handler.invisibleAnnotations != null) for (AnnotationNode a : handler.invisibleAnnotations) add(a, out);
        return out;
    }

    private static void add(AnnotationNode a, List<AnnotationNode> out) {
        out.add(a);
        if (a.values == null) return;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            Object value = a.values.get(i + 1);
            if ("original".equals(a.values.get(i)) && value instanceof AnnotationNode original) add(original, out);
            else if ("sugars".equals(a.values.get(i)) && value instanceof List<?> sugars) for (Object s : sugars) if (s instanceof AnnotationNode sugar) out.add(sugar);
        }
    }
}
