package org.kylepitcock.legacyconnector.core.perf;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** On a dedicated server the preload leaves out classes whose super classes or interfaces reach a client type. */
class ClassPreloaderClientTypesTest {
    @Test
    void followsSuperClassesAndInterfacesOfListedClasses() {
        Map<String, String[]> headers = Map.of(
                "mod/block/TankRenderer", new String[] {"java/lang/Object", "net/minecraft/client/renderer/blockentity/BlockEntityRenderer"},
                "mod/block/FancyTankRenderer", new String[] {"mod/block/TankRenderer"},
                "mod/foundation/gui/BaseScreen", new String[] {"net/minecraft/client/gui/screens/Screen"},
                "mod/foundation/gui/ConfigScreen", new String[] {"mod/foundation/gui/BaseScreen"},
                "mod/block/TankBlock", new String[] {"net/minecraft/world/level/block/Block", "mod/api/Tank"},
                "mod/api/Tank", new String[] {"java/lang/Object"},
                "mod/cycle/A", new String[] {"mod/cycle/B"},
                "mod/cycle/B", new String[] {"mod/cycle/A"});
        var client = new ClassPreloader.ClientTypes(headers);
        assertTrue(client.reaches("mod/block/TankRenderer"), "implements a client interface");
        assertTrue(client.reaches("mod/block/FancyTankRenderer"), "through a listed super class");
        assertTrue(client.reaches("mod/foundation/gui/ConfigScreen"), "a screen outside a client package");
        assertFalse(client.reaches("mod/block/TankBlock"));
        assertFalse(client.reaches("mod/cycle/A"), "a cycle ends");
        assertFalse(client.reaches("mod/unknown/Thing"), "a class without a header is judged by its name");
    }

    /**
     * A parent outside the listed classes (a library that is not translated) is read from the loader's class files: a mod screen whose super class is
     * such a library's screen base reaches {@code Screen} through it. Nothing is loaded.
     */
    @Test
    void followsParentsOutsideTheListedClassesThroughTheirClassFiles() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "lib/gui/ModularScreen", null, "net/minecraft/client/gui/screens/Screen", null);
        w.visitEnd();
        byte[] libScreen = w.toByteArray();
        ClassLoader loader = new ClassLoader(null) {
            @Override
            public java.io.InputStream getResourceAsStream(String name) {
                return name.equals("lib/gui/ModularScreen.class") ? new java.io.ByteArrayInputStream(libScreen) : null;
            }
        };
        Map<String, String[]> listed = Map.of(
                "mod/gui/MachineScreen", new String[] {"lib/gui/ModularScreen"},
                "mod/block/Machine", new String[] {"lib/block/MachineBase"});
        Map<String, String[]> headers = new java.util.HashMap<>(listed);
        var client = new ClassPreloader.ClientTypes(headers).readingParentsFrom(loader);
        assertTrue(client.reaches("mod/gui/MachineScreen"), "through a library class read from its bytes");
        assertFalse(client.reaches("mod/block/Machine"), "a parent with no class file stays a non-client type");
        assertFalse(new ClassPreloader.ClientTypes(listed).reaches("mod/gui/MachineScreen"), "without the loader only the name is judged");
    }

    @Test
    void readsTheHeaderFromBytes() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/X", null, "mod/Base", new String[] {"mod/I", "mod/J"});
        w.visitEnd();
        assertArrayEquals(new String[] {"mod/Base", "mod/I", "mod/J"}, ClassPreloader.header(w.toByteArray()));
    }

    /** A nested class marked @OnlyIn(Dist.CLIENT) (a mod's {@code Foo$Client}) is refused on a server whatever its parents. */
    @Test
    void aClassMarkedClientOnlyIsAClientType() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/Recipes$Client", null, "java/lang/Object", null);
        var a = w.visitAnnotation("Lnet/neoforged/api/distmarker/OnlyIn;", true);
        a.visitEnum("value", "Lnet/neoforged/api/distmarker/Dist;", "CLIENT");
        a.visitEnd();
        w.visitEnd();
        String[] header = ClassPreloader.header(w.toByteArray());
        assertArrayEquals(new String[] {"java/lang/Object", ClassPreloader.CLIENT_ONLY}, header);
        assertTrue(new ClassPreloader.ClientTypes(Map.of("mod/Recipes$Client", header)).reaches("mod/Recipes$Client"));
    }

    /**
     * On a client the dist cleaner refuses a class marked @OnlyIn(Dist.DEDICATED_SERVER) (a library's server event handler); it and classes extending
     * it are left out there, while client types are not (a client has them).
     */
    @Test
    void onAClientServerOnlyClassesAreLeftOut() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "lib/event/EventHandlerImplServer", null, "java/lang/Object", null);
        var a = w.visitAnnotation("Lnet/minecraftforge/api/distmarker/OnlyIn;", true);
        a.visitEnum("value", "Lnet/minecraftforge/api/distmarker/Dist;", "DEDICATED_SERVER");
        a.visitEnd();
        w.visitEnd();
        String[] header = ClassPreloader.header(w.toByteArray());
        assertArrayEquals(new String[] {"java/lang/Object", ClassPreloader.SERVER_ONLY}, header);
        Map<String, String[]> headers = Map.of(
                "lib/event/EventHandlerImplServer", header,
                "lib/event/MoreServerHandlers", new String[] {"lib/event/EventHandlerImplServer"},
                "mod/block/TankRenderer", new String[] {"java/lang/Object", "net/minecraft/client/renderer/blockentity/BlockEntityRenderer"});
        var serverOnly = ClassPreloader.ClientTypes.serverOnly(headers);
        assertTrue(serverOnly.reaches("lib/event/EventHandlerImplServer"));
        assertTrue(serverOnly.reaches("lib/event/MoreServerHandlers"), "through a listed super class");
        assertFalse(serverOnly.reaches("mod/block/TankRenderer"), "a client type is loadable on a client");
        assertFalse(new ClassPreloader.ClientTypes(headers).reaches("lib/event/EventHandlerImplServer"), "a server has it");
    }
}
