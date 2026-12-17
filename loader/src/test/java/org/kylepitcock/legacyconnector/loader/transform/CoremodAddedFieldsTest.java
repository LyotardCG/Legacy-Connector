package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

class CoremodAddedFieldsTest {
    private static final String SECTION = "net/minecraft/client/renderer/chunk/RenderChunk";

    private static ClassNode section(boolean patched) {
        ClassNode c = new ClassNode();
        c.name = SECTION;
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        if (patched) {
            init.visitVarInsn(Opcodes.ALOAD, 0);
            init.visitTypeInsn(Opcodes.NEW, "java/util/ArrayList");
            init.visitInsn(Opcodes.DUP);
            init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/util/ArrayList", "<init>", "()V", false);
            init.visitFieldInsn(Opcodes.PUTFIELD, SECTION, "tiles", "Ljava/util/List;");
            init.visitVarInsn(Opcodes.ALOAD, 0);
            init.visitIntInsn(Opcodes.BIPUSH, 50);
            init.visitFieldInsn(Opcodes.PUTFIELD, SECTION, "queue", "I");
            c.fields.add(new FieldNode(Opcodes.ACC_PUBLIC, "tiles", "Ljava/util/List;", null, null));
            c.fields.add(new FieldNode(Opcodes.ACC_PUBLIC, "queue", "I", null, null));
            c.fields.add(new FieldNode(Opcodes.ACC_PUBLIC, "flag", "Z", null, null));
            c.fields.add(new FieldNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "shared", "I", null, null));
        }
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(3, 1);
        c.methods.add(init);
        return c;
    }

    @Test
    void addedInstanceFieldsWithTheirConstructorInitialisers() {
        var change = new CoremodHookScan.Change("t", SECTION, false, section(false), section(true));
        Map<String, Map<String, CoremodAddedFields.Added>> fields = CoremodAddedFields.of(List.of(change));
        Map<String, CoremodAddedFields.Added> own = fields.get(SECTION);
        assertEquals(3, own.size(), "static fields are not per-object state");
        assertEquals("new:java/util/ArrayList", own.get("tiles:Ljava/util/List;").init());
        assertEquals("=50", own.get("queue:I").init());
        assertEquals("", own.get("flag:Z").init());
        assertEquals("RenderChunk.tiles", own.get("tiles:Ljava/util/List;").key());
        assertEquals(Map.of(SECTION + ".tiles:Ljava/util/List;", "new:java/util/ArrayList", SECTION + ".queue:I", "=50"),
                CoremodAddedFields.initializers(List.of(change)));
    }

    @Test
    void constantsAreReadPerFieldType() {
        assertEquals("1", CoremodAddedFields.constant("iconst_1", "Z"));
        assertEquals("-1", CoremodAddedFields.constant("iconst_m1", "I"));
        assertEquals("2.0", CoremodAddedFields.constant("fconst_2", "F"));
        assertEquals("text", CoremodAddedFields.constant("ldc \"text\"", "Ljava/lang/String;"));
        assertEquals(null, CoremodAddedFields.constant("fconst_1", "I"));
        assertEquals(null, CoremodAddedFields.constant("aload 1", "I"));
    }

    @Test
    void hookResultStoredIntoAFieldOfThePatchedClass() {
        String site = "net/minecraft/inventory/ContainerWorkbench.<init>(Lnet/minecraft/world/World;)V#after:aload 0";
        var stored = new CoremodHookDiscovery.Hook(site, "mod/Hooks", "tile", "(Lnet/minecraft/world/World;)Lmod/Tile;",
                List.of("aload 2", "invokestatic mod/Hooks.tile(Lnet/minecraft/world/World;)Lmod/Tile;", "putfield net/minecraft/inventory/ContainerWorkbench.tile Lmod/Tile;"),
                List.of());
        assertEquals("ContainerWorkbench.tile", stored.store());
        var used = new CoremodHookDiscovery.Hook(site, "mod/Hooks", "tile", "(Lnet/minecraft/world/World;)Lmod/Tile;",
                List.of("aload 2", "invokestatic mod/Hooks.tile(Lnet/minecraft/world/World;)Lmod/Tile;", "pop"), List.of());
        assertEquals("", used.store());
    }

    @Test
    void accessesBecomeStateCallsWithTheSameStackShape() {
        InsnList get = CoremodAddedFields.access(new FieldInsnNode(Opcodes.GETFIELD, SECTION, "tiles", "Ljava/util/List;"), SECTION);
        AbstractInsnNode[] g = get.toArray();
        assertEquals("RenderChunk.tiles", ((LdcInsnNode) g[0]).cst);
        assertEquals("java/util/List", ((LdcInsnNode) g[1]).cst);
        assertEquals(CoremodAddedFields.FIELDS, ((MethodInsnNode) g[2]).owner);
        assertEquals("(Ljava/lang/Object;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/Object;", ((MethodInsnNode) g[2]).desc);
        assertEquals("java/util/List", ((TypeInsnNode) g[3]).desc);
        InsnList put = CoremodAddedFields.access(new FieldInsnNode(Opcodes.PUTFIELD, SECTION, "flag", "Z"), SECTION);
        MethodInsnNode call = (MethodInsnNode) put.getLast();
        assertEquals("putInt", call.name);
        assertEquals("(Ljava/lang/Object;ILjava/lang/String;)V", call.desc);
        InsnList getLong = CoremodAddedFields.access(new FieldInsnNode(Opcodes.GETFIELD, SECTION, "time", "J"), SECTION);
        assertTrue(((MethodInsnNode) getLong.getLast()).desc.endsWith(")J"));
    }
}
