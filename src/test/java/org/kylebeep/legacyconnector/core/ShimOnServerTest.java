package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;

/**
 * Shim classes a mod uses on a dedicated server too, loaded as there: no client class of the game, and none of ours that is marked for the client only
 * (FML refuses to load those).
 */
class ShimOnServerTest {
    private static final String DIST = "net/neoforged/api/distmarker/Dist";

    @BeforeAll static void boot(@org.junit.jupiter.api.io.TempDir java.nio.file.Path gameDir) {
        GameForTests.boot();
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(gameDir);
    }

    /** Client mods ask for it in their first event on a server as well. */
    @Test void theClientSingletonOf1122() throws Throwable {
        var loader = new ServerLoader();
        Class<?> type = loader.loadClass("legacyconnector.v1_12_2.net.minecraft.client.Minecraft");
        Object made = assertDoesNotThrow(() -> singleton(type));
        assertNotNull(made);
        Class<?> debug = loader.loadClass("legacyconnector.v1_12_2.net.minecraft.client.renderer.debug.DebugRenderer");
        assertNull(MethodHandles.publicLookup().findGetter(type, "debugRenderer", debug).bindTo(made).invoke());
    }

    /** As a mod's call does: only the one method is looked up. Reflection would load the types of every method the class has. */
    private static Object singleton(Class<?> type) throws Throwable {
        return MethodHandles.publicLookup().findStatic(type, "getMinecraft", MethodType.methodType(type)).invoke();
    }

    private static final class ServerLoader extends ClassLoader {
        ServerLoader() {
            super(ShimOnServerTest.class.getClassLoader());
        }

        @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (name.startsWith("net.minecraft.client.") || name.startsWith("com.mojang.blaze3d.")) throw new ClassNotFoundException(name + " is not in a dedicated server");
            boolean ours = name.startsWith("legacyconnector.") || name.startsWith("org.kylebeep.legacyconnector.") || name.equals("net.neoforged.fml.loading.FMLEnvironment");
            if (!ours) return super.loadClass(name, resolve);
            synchronized (getClassLoadingLock(name)) {
                Class<?> known = findLoadedClass(name);
                return known != null ? known : define(name);
            }
        }

        private Class<?> define(String name) throws ClassNotFoundException {
            byte[] bytes;
            try (var in = getParent().getResourceAsStream(name.replace('.', '/') + ".class")) {
                if (in == null) throw new ClassNotFoundException(name);
                bytes = in.readAllBytes();
            } catch (java.io.IOException e) {
                throw new ClassNotFoundException(name, e);
            }
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, 0);
            if (node.visibleAnnotations != null) {
                for (var a : node.visibleAnnotations) {
                    if (a.desc.equals("Lnet/neoforged/api/distmarker/OnlyIn;") && ((String[]) a.values.get(1))[1].equals("CLIENT")) {
                        throw new RuntimeException("Attempted to load class " + name + " for invalid dist DEDICATED_SERVER");
                    }
                }
            }
            if (name.endsWith(".FMLEnvironment")) {
                for (var m : node.methods) {
                    if (!m.name.equals("<clinit>")) continue;
                    for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
                        if (i.getOpcode() != Opcodes.RETURN) continue;
                        InsnList server = new InsnList();
                        server.add(new FieldInsnNode(Opcodes.GETSTATIC, DIST, "DEDICATED_SERVER", "L" + DIST + ";"));
                        server.add(new FieldInsnNode(Opcodes.PUTSTATIC, node.name, "dist", "L" + DIST + ";"));
                        m.instructions.insertBefore(i, server);
                    }
                }
                ClassWriter out = new ClassWriter(0);
                node.accept(out);
                bytes = out.toByteArray();
            }
            return defineClass(name, bytes, 0, bytes.length);
        }
    }
}
