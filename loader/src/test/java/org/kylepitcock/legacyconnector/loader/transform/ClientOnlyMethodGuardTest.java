package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** {@link ClientOnlyMethodGuard}: a void method that reaches the client on every path returns at once on a dedicated server. */
class ClientOnlyMethodGuardTest implements Opcodes {
    private static final String SHIM = "legacyconnector/v1_12_2/";

    private static ClassNode node() {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "mod/Registrar";
        n.superName = "java/lang/Object";
        return n;
    }

    /** {@code static void register() { new <type>(); registry(); }} */
    private static void method(ClassNode n, String type) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "register", "()V", null, null);
        m.visitTypeInsn(NEW, type);
        m.visitInsn(DUP);
        m.visitMethodInsn(INVOKESPECIAL, type, "<init>", "()V", false);
        m.visitInsn(POP);
        m.visitMethodInsn(INVOKESTATIC, "mod/Registry", "registerAll", "()V", false);
        m.visitInsn(RETURN);
        m.visitMaxs(2, 0);
        n.methods.add(m);
    }

    @Test
    void aMethodThatAlwaysBuildsAClientObjectIsGuarded() {
        ClassNode n = node();
        method(n, SHIM + "net/minecraft/client/renderer/texture/TextureAtlasSprite");
        assertEquals(1, ClientOnlyMethodGuard.apply(n, SHIM));
    }

    @Test
    void aClientPackageClassTheDedicatedServerHadIsNoClientUse() {
        // a registry entry carrying its model location is built on both sides: the registration must still run on a server
        ClassNode n = node();
        method(n, SHIM + "net/minecraft/client/renderer/block/model/ModelResourceLocation");
        assertEquals(0, ClientOnlyMethodGuard.apply(n, SHIM));
    }

    /** {@code void load(FMLInitializationEvent e) { Registry.registerAll(); new <client type>(); }} */
    @Test
    void anInitHandlerRunsItsCommonWorkBeforeTheFirstClientUse() {
        ClassNode n = node();
        MethodNode m = new MethodNode(ACC_PUBLIC, "load", "(L" + SHIM + "cpw/mods/fml/common/event/FMLInitializationEvent;)V", null, null);
        m.visitMethodInsn(INVOKESTATIC, "mod/Registry", "registerAll", "()V", false);
        String client = SHIM + "net/minecraft/client/renderer/texture/TextureAtlasSprite";
        m.visitTypeInsn(NEW, client);
        m.visitInsn(DUP);
        m.visitMethodInsn(INVOKESPECIAL, client, "<init>", "()V", false);
        m.visitInsn(POP);
        m.visitInsn(RETURN);
        m.visitMaxs(2, 2);
        n.methods.add(m);
        assertEquals(1, ClientOnlyMethodGuard.apply(n, SHIM));
        // no dedicatedServer() check at the method start: the registry call is the first instruction that runs
        var first = m.instructions.getFirst();
        while (first != null && first.getOpcode() < 0) first = first.getNext();
        org.junit.jupiter.api.Assertions.assertTrue(first instanceof org.objectweb.asm.tree.MethodInsnNode mi && mi.name.equals("registerAll"));
    }

    /** Opt-in corpus measurement: env GUARD_CORPUS=<dir of jars>; prints the lifecycle handlers the old guard dropped whole. */
    @Test
    void corpusScan() throws Exception {
        String dir = System.getenv("GUARD_CORPUS");
        if (dir == null) return;
        int jars = 0, methods = 0, guardedJars = 0, guarded = 0, scanned = 0;
        try (var files = java.nio.file.Files.list(java.nio.file.Path.of(dir))) {
            for (var f : files.filter(x -> x.toString().endsWith(".jar")).sorted().toList()) {
                int here = 0, hereGuarded = 0;
                try (var zip = new java.util.zip.ZipFile(f.toFile())) {
                    for (var e : java.util.Collections.list(zip.entries())) {
                        if (!e.getName().endsWith(".class")) continue;
                        ClassNode c = new ClassNode();
                        try (var in = zip.getInputStream(e)) {
                            new org.objectweb.asm.ClassReader(in).accept(c, org.objectweb.asm.ClassReader.SKIP_FRAMES);
                        } catch (Exception ex) {
                            continue;
                        }
                        for (MethodNode m : c.methods) {
                            if (m.instructions.size() > 0 && ClientOnlyMethodGuard.lifecycleHandler(m)) {
                                scanned++;
                                for (var insn : m.instructions) {
                                    if (ClientOnlyMethodGuard.touchesClient(insn, new String[] {"net/minecraft/client/", "cpw/mods/fml/client/", "com/mojang/blaze3d/"})) {
                                        hereGuarded++;
                                        break;
                                    }
                                }
                            }
                            if (m.instructions.size() > 0 && m.desc.endsWith(")V") && ClientOnlyMethodGuard.lifecycleHandler(m)
                                    && ClientOnlyMethodGuard.alwaysTouchesClient(m, new String[] {"net/minecraft/client/", "cpw/mods/fml/client/", "com/mojang/blaze3d/"})) here++;
                        }
                    }
                } catch (Exception ex) {
                    // unreadable jar
                }
                if (hereGuarded > 0) {
                    guardedJars++;
                    guarded += hereGuarded;
                }
                if (here > 0) {
                    jars++;
                    methods += here;
                    System.out.println("GUARDCORPUS " + f.getFileName() + " " + here);
                }
            }
        }
        System.out.println("GUARDCORPUS total jars=" + jars + " lifecycle handlers dropped by the old rule=" + methods);
        System.out.println("GUARDCORPUS lifecycle handlers scanned=" + scanned + ", with one or more guarded client uses=" + guarded + " in " + guardedJars + " jars");
    }

    @Test
    void anIconRegistrarThatOnlyAsksTheRegisterForIconsRunsOnAServer() {
        // void registerBlockIcons(IIconRegister r) { this.icon = r.registerIcon("mod:ore"); }
        ClassNode n = node();
        String register = "legacyconnector/v1_7_10/net/minecraft/client/renderer/texture/IIconRegister";
        String icon = "Llegacyconnector/v1_7_10/net/minecraft/util/IIcon;";
        MethodNode m = new MethodNode(ACC_PUBLIC, "registerBlockIcons", "(L" + register + ";)V", null, null);
        m.visitVarInsn(ALOAD, 0);
        m.visitVarInsn(ALOAD, 1);
        m.visitLdcInsn("mod:ore");
        m.visitMethodInsn(INVOKEINTERFACE, register, "registerIcon", "(Ljava/lang/String;)" + icon, true);
        m.visitFieldInsn(PUTFIELD, n.name, "icon", icon);
        m.visitInsn(RETURN);
        m.visitMaxs(3, 2);
        n.methods.add(m);
        assertEquals(0, ClientOnlyMethodGuard.apply(n, "legacyconnector/v1_7_10/"));
    }
}
