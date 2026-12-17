package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A native 1.21.1 class written against a library's 1.21.1 API (modern game types), given the library's hosted 1.12.2 jar (old game types under the
 * same class names): its override gets a bridge in the hosted shape, and its call into the library is linked through the cross-version bootstrap.
 */
class NativeCrossCallsTest {
    private static final String P = "legacyconnector/v1_12_2/";
    private static final String DRIVER = "example/api/driver/DriverBlock";
    private static final String NETWORK = "example/api/Network";
    private static final String OLD_WORKS = "(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/EnumFacing;)Z";
    private static final String NEW_WORKS = "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z";

    @TempDir
    Path dir;

    @Test
    void overrideGetsHostedShapeBridgeAndCallIsLinkedAcrossVersions() throws IOException {
        Path hostedJar = hostedApi(dir.resolve("api-1.12.2.jar"));
        LegacyJar hosted = new LegacyJar(hostedJar);
        hosted.version = LegacyVersion.V1_12_2;

        CrossVersionFit.Result fit = CrossVersionFit.forNative(List.of(hosted), Set.of("example/nativemod"));
        assertEquals(LegacyVersion.V1_12_2, fit.owners().get(DRIVER));
        assertEquals(LegacyVersion.V1_12_2, fit.owners().get(NETWORK));

        ClassNode caller = nativeCaller();
        Hierarchy hierarchy = new Hierarchy(shim(), getClass().getClassLoader(), Map.of(), LegacyVersion.V1_20_1);
        hierarchy.addLocal(ClassInfo.of(caller));
        CrossVersionCalls.Result r = CrossVersionCalls.applyNative(caller, fit, hierarchy, shim(), (v, d) -> d.replace("Lnet/minecraft/", "L" + P + "net/minecraft/"));

        assertTrue(r.changed());
        String hostedShape = "(L" + P + "net/minecraft/world/World;L" + P + "net/minecraft/util/math/BlockPos;L" + P + "net/minecraft/util/EnumFacing;)Z";
        MethodNode bridge = caller.methods.stream().filter(m -> m.name.equals("worksWith") && m.desc.equals(hostedShape)).findFirst().orElse(null);
        assertNotNull(bridge, "the hosted interface's method must reach the native override");
        assertTrue((bridge.access & Opcodes.ACC_SYNTHETIC) != 0);

        MethodNode join = caller.methods.stream().filter(m -> m.name.equals("join")).findFirst().orElseThrow();
        boolean direct = false, linked = false;
        for (AbstractInsnNode insn : join.instructions) {
            if (insn instanceof MethodInsnNode mi && mi.owner.equals(NETWORK)) direct = true;
            if (insn instanceof InvokeDynamicInsnNode indy && indy.bsmArgs.length > 0 && NETWORK.equals(indy.bsmArgs[0])) linked = true;
        }
        assertFalse(direct, "the direct call would end in NoSuchMethodError (the hosted method takes the 1.12.2 TileEntity)");
        assertTrue(linked);
    }

    @Test
    void classesOfAPackageANativeJarDefinesAreLeftOut() throws IOException {
        LegacyJar hosted = new LegacyJar(hostedApi(dir.resolve("api.jar")));
        hosted.version = LegacyVersion.V1_12_2;
        CrossVersionFit.Result fit = CrossVersionFit.forNative(List.of(hosted), Set.of("example/api/driver"));
        assertFalse(fit.owners().containsKey(DRIVER));
        assertTrue(fit.owners().containsKey(NETWORK));
    }

    @Test
    void bundledCopiesOfOtherProjectsAndClassPathClassesAreNotTheHostedJars() throws IOException {
        LegacyJar hosted = new LegacyJar(hostedApi(dir.resolve("mod.jar")));
        hosted.version = LegacyVersion.V1_12_2;
        org.kylepitcock.legacyconnector.loader.LegacyModDecl mod = new org.kylepitcock.legacyconnector.loader.LegacyModDecl();
        mod.legacyId = "othermod";
        mod.mainClass = "other.mod.OtherMod"; // the API above is a bundled copy: example/ is not this mod's root
        hosted.mods.add(mod);
        assertTrue(CrossVersionFit.forNative(List.of(hosted), Set.of()).owners().isEmpty());

        mod.mainClass = "example.ExampleMod"; // root example/
        assertEquals(2, CrossVersionFit.forNative(List.of(hosted), Set.of()).owners().size());
        assertEquals(1, CrossVersionFit.forNative(List.of(hosted), Set.of(), NETWORK::equals).owners().size());
    }

    @Test
    void onlyAModernJarOfItsOwnIsNothingToDo() throws IOException {
        LegacyJar modern = new LegacyJar(hostedApi(dir.resolve("api-1.20.1.jar")));
        modern.version = LegacyVersion.V1_20_1;
        assertTrue(CrossVersionFit.forNative(List.of(modern), Set.of()).owners().isEmpty());
    }

    @Test
    void classesOfAJarInJarAreScanned() throws IOException {
        ClassWriter w = new ClassWriter(0);
        nativeCaller().accept(w);
        java.io.ByteArrayOutputStream inner = new java.io.ByteArrayOutputStream();
        try (JarOutputStream z = new JarOutputStream(inner)) {
            z.putNextEntry(new ZipEntry("example/nativemod/Driver.class"));
            z.write(w.toByteArray());
            z.closeEntry();
        }
        Path outer = dir.resolve("thin.jar");
        try (OutputStream out = Files.newOutputStream(outer); JarOutputStream z = new JarOutputStream(out)) {
            z.putNextEntry(new ZipEntry("META-INF/jarjar/real.jar"));
            z.write(inner.toByteArray());
            z.closeEntry();
        }
        assertEquals(List.of(), NativeCrossCalls.scan(new NativeCrossCalls.Unit(outer, List.of()), Set.of(DRIVER)));
        assertEquals(List.of("example/nativemod/Driver", "@" + DRIVER), NativeCrossCalls.scan(new NativeCrossCalls.Unit(outer, List.of("META-INF/jarjar/real.jar")), Set.of(DRIVER)));
    }

    @Test
    void constantPoolScanFindsClassAndDescriptorReferences() {
        ClassWriter w = new ClassWriter(0);
        nativeCaller().accept(w);
        byte[] bytes = w.toByteArray();
        assertTrue(NativeCrossCalls.namesAny(bytes, Set.of(DRIVER)));
        assertTrue(NativeCrossCalls.namesAny(bytes, Set.of(NETWORK)));
        assertFalse(NativeCrossCalls.namesAny(bytes, Set.of("example/api/Unrelated")));
    }

    /** The library as its 1.12.2 jar holds it. */
    private static Path hostedApi(Path jar) throws IOException {
        ClassNode driver = new ClassNode();
        driver.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT, DRIVER, null, "java/lang/Object", null);
        driver.methods.add(new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "worksWith", OLD_WORKS, null, null));
        ClassNode network = new ClassNode();
        network.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, NETWORK, null, "java/lang/Object", null);
        MethodNode join = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "joinOrCreateNetwork", "(Lnet/minecraft/tileentity/TileEntity;)V", null, null);
        join.instructions.add(new InsnNode(Opcodes.RETURN));
        join.maxLocals = 1;
        network.methods.add(join);
        try (OutputStream out = Files.newOutputStream(jar); JarOutputStream z = new JarOutputStream(out)) {
            for (ClassNode c : List.of(driver, network)) {
                ClassWriter w = new ClassWriter(0);
                c.accept(w);
                z.putNextEntry(new ZipEntry(c.name + ".class"));
                z.write(w.toByteArray());
                z.closeEntry();
            }
        }
        return jar;
    }

    /** A native class written against the library's 1.21.1 API. */
    private static ClassNode nativeCaller() {
        ClassNode c = new ClassNode();
        c.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "example/nativemod/Driver", null, "java/lang/Object", new String[] {DRIVER});
        MethodNode works = new MethodNode(Opcodes.ACC_PUBLIC, "worksWith", NEW_WORKS, null, null);
        works.instructions.add(new InsnNode(Opcodes.ICONST_1));
        works.instructions.add(new InsnNode(Opcodes.IRETURN));
        works.maxStack = 1;
        works.maxLocals = 4;
        c.methods.add(works);
        MethodNode join = new MethodNode(Opcodes.ACC_PUBLIC, "join", "(Lnet/minecraft/world/level/block/entity/BlockEntity;)V", null, null);
        join.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        join.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, NETWORK, "joinOrCreateNetwork", "(Lnet/minecraft/world/level/block/entity/BlockEntity;)V", false));
        join.instructions.add(new InsnNode(Opcodes.RETURN));
        join.maxStack = 1;
        join.maxLocals = 2;
        c.methods.add(join);
        return c;
    }

    private static ShimIndex shim() {
        Map<String, ClassInfo> classes = new HashMap<>();
        for (String n : List.of("net/minecraft/world/World", "net/minecraft/util/math/BlockPos", "net/minecraft/util/EnumFacing", "net/minecraft/tileentity/TileEntity")) {
            classes.put(P + n, new ClassInfo(P + n, "java/lang/Object", List.of(), Opcodes.ACC_PUBLIC));
        }
        return new ShimIndex(classes);
    }
}
