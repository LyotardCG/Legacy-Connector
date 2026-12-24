package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;

/**
 * Host Minecraft classes the shim names but the legacy hierarchy does not know are served to coremods as stubs. The hosted World catches
 * the host's ReportedException: as an interface stub the World failed to verify in the coremod loader ("Catch type is not a subclass of
 * Throwable"), and CoFH's WorldProxy writer, which reads World's methods, failed with it.
 */
class CoremodUnknownMinecraftStubTest {
    private static ClassReader stub(String name) {
        return new ClassReader(LegacyCoreModTransformers.ShimLoader.unknownMinecraftStub(name));
    }

    @Test
    void exceptionsAreThrowables() {
        ClassReader r = stub("net/minecraft/ReportedException");
        assertEquals("java/lang/RuntimeException", r.getSuperName());
        assertEquals(0, r.getAccess() & Opcodes.ACC_INTERFACE);
        assertEquals("java/lang/Error", stub("net/minecraft/SomeError").getSuperName());
    }

    @Test
    void otherNamesStayEmptyInterfaces() {
        ClassReader r = stub("net/minecraft/core/BlockPos");
        assertNotEquals(0, r.getAccess() & Opcodes.ACC_INTERFACE);
        assertTrue(r.getInterfaces().length == 0);
    }
}
