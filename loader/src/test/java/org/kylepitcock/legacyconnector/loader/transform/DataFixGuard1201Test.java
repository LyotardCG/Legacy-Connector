package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A legacy handler on vanilla data fixing runs in a guard: its exception is reported once and vanilla's value stands (Mixin1201.guardDataFix). */
class DataFixGuard1201Test {
    private static final String GUARD = "org/kylepitcock/legacyconnector/v1_20_1/migrate/DataFixGuard1201";
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";

    private static ClassNode mixin(String name, String target) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    /** A static handler that throws; annotated as an injector. */
    private static MethodNode throwing(ClassNode n, String name, String desc, String injector) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, name, desc, null, null);
        m.instructions.add(new TypeInsnNode(NEW, "java/lang/IllegalStateException"));
        m.instructions.add(new InsnNode(DUP));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, "java/lang/IllegalStateException", "<init>", "()V", false));
        m.instructions.add(new InsnNode(ATHROW));
        AnnotationNode a = new AnnotationNode(injector);
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of("update"))));
        m.invisibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        return m;
    }

    /** A stand-in of the runtime guard that remembers the last handler it was told about. */
    private static ClassNode fakeGuard() {
        ClassNode g = new ClassNode();
        g.version = V17;
        g.access = ACC_PUBLIC;
        g.name = GUARD;
        g.superName = "java/lang/Object";
        g.fields.add(new FieldNode(ACC_PUBLIC | ACC_STATIC, "last", "Ljava/lang/String;", null, null));
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "failed", "(Ljava/lang/Throwable;Ljava/lang/String;)V", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new FieldInsnNode(PUTSTATIC, GUARD, "last", "Ljava/lang/String;"));
        m.instructions.add(new InsnNode(RETURN));
        g.methods.add(m);
        return g;
    }

    private static byte[] write(ClassNode n) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS) {
            @Override
            protected String getCommonSuperClass(String a, String b) {
                return "java/lang/Object";
            }
        };
        n.accept(w);
        return w.toByteArray();
    }

    private static final class Loader extends ClassLoader {
        Loader() {
            super(DataFixGuard1201Test.class.getClassLoader());
        }

        Class<?> define(ClassNode n) {
            byte[] b = write(n);
            return defineClass(n.name.replace('/', '.'), b, 0, b.length);
        }
    }

    @Test
    void aThrowingHandlerOnDataFixingIsReportedAndVanillasValueStands() throws Exception {
        ClassNode n = mixin("m/FixMixin", "net/minecraft/util/datafix/DataFixTypes");
        throwing(n, "onFix", "(Ljava/lang/String;)V", INJECT);
        throwing(n, "modify", "(Ljava/lang/String;)Ljava/lang/String;", "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;");
        assertEquals(2, Mixin1201.guardDataFix(n, new Mixin1201.Stats()));
        Loader l = new Loader();
        Class<?> guard = l.define(fakeGuard());
        Class<?> c = l.define(n);
        c.getMethod("onFix", String.class).invoke(null, "tag");
        assertEquals("m.FixMixin.onFix", guard.getField("last").get(null), "reported");
        assertEquals("vanilla", c.getMethod("modify", String.class).invoke(null, "vanilla"), "the value modifier answers vanilla's value");
        assertEquals("m.FixMixin.modify", guard.getField("last").get(null));
    }

    @Test
    void handlersOnOtherClassesAreNotGuarded() {
        ClassNode n = mixin("m/OtherMixin", "net/minecraft/nbt/NbtUtils");
        MethodNode m = throwing(n, "onRead", "(Ljava/lang/String;)V", INJECT);
        assertEquals(0, Mixin1201.guardDataFix(n, new Mixin1201.Stats()));
        assertTrue(m.tryCatchBlocks == null || m.tryCatchBlocks.isEmpty());
        assertTrue(m.instructions.toArray()[0] instanceof TypeInsnNode, "unchanged");
    }

    @Test
    void the1192TypeGetterHasAHelper() {
        var call = Mc1201Tables.forSource("1.19.2").calls.get("net/minecraft/util/datafix/DataFixTypes.getType()Lcom/mojang/datafixers/DSL$TypeReference;");
        assertEquals("org/kylepitcock/legacyconnector/v1_19_2/migrate/Common1192", call == null ? null : call.helper());
        assertNull(Mc1201Tables.get().calls.get("net/minecraft/util/datafix/DataFixTypes.getType()Lcom/mojang/datafixers/DSL$TypeReference;"),
                "1.20.1 mods never had it");
    }
}
