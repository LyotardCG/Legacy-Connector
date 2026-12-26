package org.kylebeep.legacyconnector.v1_20_1.migrate;

import org.kylebeep.legacyconnector.util.Declared;

/** Whether a mod's mixin reached a stand-in class of the layer: the layer then runs what the stand-in stands for, else the game's own code is enough. */
public final class MixedIn1201 {
    private static final ClassValue<Boolean> ANY = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (var m : Declared.methods(type)) {
                for (var a : m.getDeclaredAnnotations()) if (a.annotationType().getName().endsWith(".MixinMerged")) return true;
            }
            return false;
        }
    };

    private MixedIn1201() {}

    public static boolean any(Class<?> standIn) {
        return ANY.get(standIn);
    }
}
