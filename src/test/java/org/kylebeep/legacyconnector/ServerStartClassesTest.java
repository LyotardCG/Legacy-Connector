package org.kylebeep.legacyconnector;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * The classes the mod's constructor calls on a dedicated server pass Java's verifier without any client class. Handing a client object to a parameter of
 * another client type makes the verifier load both types; on a server that is an error and the server does not start (nightlies 651 to 653).
 */
class ServerStartClassesTest {
    private static final String LAYER = "org/kylebeep/legacyconnector/";

    @Test
    void verifyWithoutClientClasses() throws Exception {
        List<String> failed = new ArrayList<>();
        Set<String> classes = called();
        assertTrue(classes.contains("org.kylebeep.legacyconnector.v1_7_10.bridge.EventBridge1710"), classes.toString());
        for (String name : classes) {
            String client = clientClassNeeded(name);
            if (client != null) failed.add(name + " needs " + client);
        }
        assertTrue(failed.isEmpty(), String.join("\n", failed));
    }

    @Test
    void theCheckSeesSuchACall() {
        assertTrue(clientClassNeeded(Passes.class.getName()) != null);
    }

    /** What must not be in a common class. */
    static final class Passes {
        static void renderer(net.minecraft.client.renderer.entity.EntityRenderer<?> renderer) {}

        static void call(net.minecraft.client.renderer.entity.player.PlayerRenderer renderer) {
            renderer(renderer);
        }
    }

    /** The layer's classes the constructor calls statically, without those it calls on clients only (client packages, checked by their guard). */
    private static Set<String> called() throws IOException {
        Set<String> out = new TreeSet<>();
        try (InputStream in = ServerStartClassesTest.class.getClassLoader().getResourceAsStream(LAYER + "LegacyConnector.class")) {
            new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String method, String desc, String signature, String[] exceptions) {
                    if (!method.equals("<init>")) return null;
                    return new MethodVisitor(Opcodes.ASM9) {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name, String desc, boolean itf) {
                            if (opcode == Opcodes.INVOKESTATIC && owner.startsWith(LAYER) && !owner.contains("/client/")) out.add(owner.replace('/', '.'));
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return out;
    }

    /** The client class the verifier asked for while linking this class, or null. */
    private static String clientClassNeeded(String name) {
        String[] asked = new String[1];
        ClassLoader parent = ServerStartClassesTest.class.getClassLoader();
        ClassLoader server = new ClassLoader(parent) {
            @Override
            protected Class<?> loadClass(String n, boolean resolve) throws ClassNotFoundException {
                if (n.equals(name)) {
                    synchronized (getClassLoadingLock(n)) {
                        Class<?> c = findLoadedClass(n);
                        if (c != null) return c;
                        try (InputStream in = parent.getResourceAsStream(n.replace('.', '/') + ".class")) {
                            byte[] b = in.readAllBytes();
                            return defineClass(n, b, 0, b.length);
                        } catch (IOException e) {
                            throw new ClassNotFoundException(n, e);
                        }
                    }
                }
                if (n.startsWith("net.minecraft.client.") || n.startsWith("com.mojang.blaze3d.")) {
                    if (asked[0] == null) asked[0] = n;
                    throw new ClassNotFoundException(n);
                }
                return super.loadClass(n, resolve);
            }
        };
        try {
            // asking for the constructors links the class (and with it runs the verifier) but not its static initializer, which would register things twice
            Class.forName(name, false, server).getDeclaredConstructors();
        } catch (Throwable e) {
            for (Throwable t = e; t != null; t = t.getCause()) {
                if (asked[0] != null && t instanceof ClassNotFoundException && asked[0].equals(t.getMessage())) return asked[0];
            }
        }
        return null;
    }
}
