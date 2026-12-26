package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

class OptionalModNeedsTest {
    private static Set<OptionalModNeeds.Need> scan(String[] interfaces) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "test/Thing", null, "java/lang/Object", interfaces);
        cw.visitEnd();
        Set<OptionalModNeeds.Need> found = EnumSet.noneOf(OptionalModNeeds.Need.class);
        OptionalModNeeds.scanClass(cw.toByteArray(), EnumSet.allOf(OptionalModNeeds.Need.class), found);
        return found;
    }

    @Test
    void wearableItemsNeedCurios() {
        assertEquals(Set.of(OptionalModNeeds.Need.CURIOS), scan(new String[] {"baubles/api/IBauble"}));
        assertEquals(Set.of(), scan(new String[] {"java/lang/Runnable"}));
    }
}
