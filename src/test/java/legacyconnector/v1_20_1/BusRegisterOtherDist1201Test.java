package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.IEventBus;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * {@code bus.register(listener)} lists the listener's methods, which resolves every signature: a 1.20.1 listener with a method typed with a class of the
 * other side (Cyclops Core's particle configs return a client-only {@code ParticleEngine$SpriteParticleRegistration}; on a dedicated server that class
 * cannot load) failed the whole registration. {@link ForgeApi1201#busRegister} binds its handlers from the class file instead.
 */
class BusRegisterOtherDist1201Test {
    public static class Ping extends Event {
        public int hits;

        public void hit() {
            hits++;
        }
    }

    private static final String NAME = "test/otherdist/Listener";

    /** {@code public class Listener { public test.otherdist.Missing clientOnly(); @SubscribeEvent public void on(Ping e) { e.hit(); } }} */
    private static byte[] listener() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, NAME, null, "java/lang/Object", null);
        MethodVisitor init = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        init.visitEnd();
        MethodVisitor missing = cw.visitMethod(Opcodes.ACC_PUBLIC, "clientOnly", "()Ltest/otherdist/Missing;", null, null);
        missing.visitCode();
        missing.visitInsn(Opcodes.ACONST_NULL);
        missing.visitInsn(Opcodes.ARETURN);
        missing.visitMaxs(0, 0);
        missing.visitEnd();
        String ping = Ping.class.getName().replace('.', '/');
        MethodVisitor on = cw.visitMethod(Opcodes.ACC_PUBLIC, "on", "(L" + ping + ";)V", null, null);
        on.visitAnnotation("Lnet/neoforged/bus/api/SubscribeEvent;", true).visitEnd();
        on.visitCode();
        on.visitVarInsn(Opcodes.ALOAD, 1);
        on.visitMethodInsn(Opcodes.INVOKEVIRTUAL, ping, "hit", "()V", false);
        on.visitInsn(Opcodes.RETURN);
        on.visitMaxs(0, 0);
        on.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static Object newListener() throws Exception {
        byte[] bytes = listener();
        ClassLoader loader = new ClassLoader(BusRegisterOtherDist1201Test.class.getClassLoader()) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                if (name.equals(NAME.replace('/', '.'))) return defineClass(name, bytes, 0, bytes.length);
                throw new ClassNotFoundException(name);
            }

            @Override
            public InputStream getResourceAsStream(String name) {
                return name.equals(NAME + ".class") ? new ByteArrayInputStream(bytes) : super.getResourceAsStream(name);
            }
        };
        return loader.loadClass(NAME.replace('/', '.')).getConstructor().newInstance();
    }

    @Test
    void neoForgeRefusesTheListener() throws Exception {
        IEventBus bus = BusBuilder.builder().build();
        Object listener = newListener();
        assertThrows(NoClassDefFoundError.class, () -> bus.register(listener));
    }

    @Test
    void itsHandlersAreBoundFromTheClassFile() throws Exception {
        IEventBus bus = BusBuilder.builder().build();
        ForgeApi1201.busRegister(bus, newListener());
        Ping ping = new Ping();
        bus.post(ping);
        assertEquals(1, ping.hits);
    }

    @Test
    void otherDistIsAMissingOrRefusedClass() {
        assertTrue(ForgeApi1201.otherDist(new NoClassDefFoundError("x")));
        assertTrue(ForgeApi1201.otherDist(new RuntimeException("Attempted to load class a/B for invalid dist DEDICATED_SERVER")));
        assertTrue(!ForgeApi1201.otherDist(new IllegalStateException("something else")));
    }
}
