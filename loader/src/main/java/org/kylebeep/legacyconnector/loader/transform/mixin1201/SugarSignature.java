package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.Type;

/**
 * The generic signature of a handler whose parameters the layer changed (or of the wrapper that takes its place). MixinExtras reads the type of a captured
 * local from it: a {@code @Local LocalRef<Map>} whose method has no signature is refused ("LocalRef must have a concrete type argument"), and with it the
 * whole mixin class. Only the {@code LocalRef} parameters keep their type argument; every other parameter is written raw.
 */
final class SugarSignature {
    private SugarSignature() {}

    private static final String LOCAL_REF = "Lcom/llamalad7/mixinextras/sugar/ref/LocalRef;";

    /** The signature for {@code desc}, its {@code LocalRef} parameters being the first ones of {@code oldDesc}, in order; null when there are none. */
    static String carry(String signature, String oldDesc, String desc) {
        if (signature == null) return null;
        Type[] old = Type.getArgumentTypes(oldDesc), now = Type.getArgumentTypes(desc);
        int[] from = new int[now.length];
        int o = 0;
        for (int i = 0; i < now.length; i++) {
            from[i] = -1;
            if (!now[i].getDescriptor().equals(LOCAL_REF)) continue;
            while (o < old.length && !old[o].getDescriptor().equals(LOCAL_REF)) o++;
            if (o < old.length) from[i] = o++;
        }
        return carry(signature, oldDesc, desc, from);
    }

    /** {@code from}: per parameter of {@code desc}, the index of the old parameter it is, or -1. Null when no {@code LocalRef} carries over. */
    static String carry(String signature, String oldDesc, String desc, int[] from) {
        if (signature == null) return null;
        List<String> old = parameters(signature);
        if (old == null || old.size() != Type.getArgumentTypes(oldDesc).length) return null;
        Type[] now = Type.getArgumentTypes(desc);
        StringBuilder s = new StringBuilder("(");
        boolean any = false;
        for (int i = 0; i < now.length; i++) {
            String generic = from[i] >= 0 && now[i].getDescriptor().equals(LOCAL_REF) ? old.get(from[i]) : null;
            // a type variable of the handler (<T> LocalRef<T>) means nothing here, and MixinExtras refuses it as well
            if (generic != null && generic.startsWith("Lcom/llamalad7/mixinextras/sugar/ref/LocalRef<") && !generic.contains("<T")) {
                s.append(generic);
                any = true;
            } else s.append(now[i].getDescriptor());
        }
        return any ? s.append(')').append(Type.getReturnType(desc).getDescriptor()).toString() : null;
    }

    /** The parameter types of a method signature as written; null when it cannot be read. */
    private static List<String> parameters(String signature) {
        List<String> out = new ArrayList<>();
        int at = signature.indexOf('('); // a formal type parameter's bounds hold no parenthesis
        if (at < 0) return null;
        for (at++; at < signature.length() && signature.charAt(at) != ')'; ) {
            int start = at;
            while (at < signature.length() && signature.charAt(at) == '[') at++;
            char c = at < signature.length() ? signature.charAt(at) : 0;
            if (c == 'L' || c == 'T') {
                int depth = 0;
                for (; at < signature.length(); at++) {
                    char d = signature.charAt(at);
                    if (d == '<') depth++;
                    else if (d == '>') depth--;
                    else if (d == ';' && depth == 0) break;
                }
            }
            if (at >= signature.length()) return null;
            out.add(signature.substring(start, ++at));
        }
        return out;
    }
}
