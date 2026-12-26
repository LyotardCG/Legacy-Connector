package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** An {@code @ObjectHolder} on a class fills its public static finals and leaves the mod's other statics alone, in both versions. */
class HolderFieldsTest {
    public static class Base {
        public static final Object INHERITED = null;
        protected static final Object HIDDEN_BASE = null;
    }

    public static class Content extends Base {
        public static final Object HOLDER = null;
        public static Object own;
        static final Object HIDDEN = null;
        public final Object instance = null;
        @legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.GameRegistry.ObjectHolder("other:name")
        public static final Object NAMED_1122 = null;
        @legacyconnector.v1_7_10.cpw.mods.fml.common.registry.GameRegistry.ObjectHolder("other:name")
        public static final Object NAMED_1710 = null;
    }

    @Test
    void onlyPublicStaticFinalsWithoutTheirOwnNameAreFilled() {
        assertEquals(Set.of("HOLDER", "INHERITED", "NAMED_1710"),
                filled(legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.GameRegistry.ObjectHolder.class));
        assertEquals(Set.of("HOLDER", "INHERITED", "NAMED_1122"),
                filled(legacyconnector.v1_7_10.cpw.mods.fml.common.registry.GameRegistry.ObjectHolder.class));
    }

    private static Set<String> filled(Class<? extends Annotation> holder) {
        return HolderFields.ofClass(Content.class, holder).stream().map(Field::getName).collect(Collectors.toSet());
    }
}
