package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Rows written from the log and audit of #530 (a Forge 1.20.1 superhero mod; the jar itself was never available, so these tests are the only check):
 * GravelBlock became a ColoredFallingBlock, WorldDimensions.dimensions() returns a Map, EventHooks.canEntityDespawn became an event post. Applied with the
 * real tables to synthetic classes, also inside a mixin class.
 */
class Fisk530RowsTest implements Opcodes {
    private static final String MIGRATE = "org/kylepitcock/legacyconnector/v1_20_1/migrate/";
    private static final String PROPS = "Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;";

    /** The class row maps GravelBlock here before the call rows run (the remapper stage), so the synthetic classes already name it. */
    private static final String COLORED = "net/minecraft/world/level/block/ColoredFallingBlock";

    @Test
    void gravelBlockIsMappedToColoredFallingBlock() throws Exception {
        try (var in = ForwardStage.D_1201.open("mc-classes.tsv")) {
            String t = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            org.junit.jupiter.api.Assertions.assertTrue(t.contains("net/minecraft/world/level/block/GravelBlock\t" + COLORED));
        }
    }

    private static ClassNode cls(String name, String sup) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = sup;
        return n;
    }

    private static MethodNode method(ClassNode n, int access, String name, String desc) {
        MethodNode m = new MethodNode(access, name, desc, null, null);
        n.methods.add(m);
        return m;
    }

    private static MethodInsnNode find(MethodNode m, String owner, String name) {
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof MethodInsnNode c && c.owner.equals(owner) && c.name.equals(name)) return c;
        }
        return null;
    }

    private static void apply(ClassNode n) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h);
    }

    @Test
    void aGravelBlockSubclassCallsTheColoredFallingBlockConstructorWithTheGravelDustColour() {
        ClassNode sub = cls("test/LunarSoil", COLORED);
        MethodNode init = method(sub, ACC_PUBLIC, "<init>", "(" + PROPS + ")V");
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new VarInsnNode(ALOAD, 1));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, COLORED, "<init>", "(" + PROPS + ")V", false));
        init.instructions.add(new InsnNode(RETURN));
        init.maxLocals = 2;
        apply(sub);
        assertEquals(COLORED, sub.superName);
        MethodInsnNode sup = find(init, COLORED, "<init>");
        assertNotNull(sup);
        assertEquals("(Lnet/minecraft/util/ColorRGBA;" + PROPS + ")V", sup.desc);
        assertNotNull(find(init, MIGRATE + "RoundCompat", "gravelDust"));
    }

    @Test
    void newGravelBlockBecomesAColoredFallingBlock() {
        ClassNode user = cls("test/Blocks", "java/lang/Object");
        MethodNode m = method(user, ACC_STATIC, "make", "(" + PROPS + ")Lnet/minecraft/world/level/block/Block;");
        m.instructions.add(new TypeInsnNode(NEW, COLORED));
        m.instructions.add(new InsnNode(DUP));
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, COLORED, "<init>", "(" + PROPS + ")V", false));
        m.instructions.add(new InsnNode(ARETURN));
        apply(user);
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof TypeInsnNode t) assertEquals(COLORED, t.desc);
        }
        MethodInsnNode c = find(m, COLORED, "<init>");
        assertNotNull(c);
        assertEquals("(Lnet/minecraft/util/ColorRGBA;" + PROPS + ")V", c.desc);
    }

    @Test
    void worldDimensionsRegistryCallGoesThroughTheRegistryViewEvenInsideAMixin() {
        String dims = "net/minecraft/world/level/levelgen/WorldDimensions";
        ClassNode c = cls("test/mixin/WorldDimensionsMixin", "java/lang/Object");
        c.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false);
        MethodNode m = method(c, ACC_PUBLIC, "own", "(L" + dims + ";)Lnet/minecraft/core/Registry;");
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, dims, "dimensions", "()Lnet/minecraft/core/Registry;", false));
        m.instructions.add(new InsnNode(ARETURN));
        apply(c);
        assertNull(find(m, dims, "dimensions"));
        MethodInsnNode h = find(m, MIGRATE + "RoundCompat", "worldDimensions");
        assertNotNull(h);
        assertEquals(INVOKESTATIC, h.getOpcode());
        assertEquals("(L" + dims + ";)Lnet/minecraft/core/Registry;", h.desc);
    }

    @Test
    void canEntityDespawnIsAnEventPost() {
        String hooks = "net/neoforged/neoforge/event/EventHooks";
        String desc = "(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/level/ServerLevelAccessor;)Llegacyconnector/v1_20_1/net/minecraftforge/eventbus/api/Event$Result;";
        ClassNode c = cls("test/Creetle", "java/lang/Object");
        MethodNode m = method(c, ACC_PUBLIC, "check", desc);
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new VarInsnNode(ALOAD, 2));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, hooks, "canEntityDespawn", desc, false));
        m.instructions.add(new InsnNode(ARETURN));
        apply(c);
        assertNull(find(m, hooks, "canEntityDespawn"));
        assertNotNull(find(m, MIGRATE + "RoundCompat", "canEntityDespawn"));
    }

    @Test
    void aChunkGeneratorOverridingTheOldFillFromNoiseGetsTheNewShapedBridge() {
        String cf = "Ljava/util/concurrent/CompletableFuture;";
        String oldDesc = "(Ljava/util/concurrent/Executor;Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;"
                + "Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/chunk/ChunkAccess;)" + cf;
        String newDesc = "(Lnet/minecraft/world/level/levelgen/blending/Blender;Lnet/minecraft/world/level/levelgen/RandomState;"
                + "Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/chunk/ChunkAccess;)" + cf;
        ClassNode gen = cls("test/MoonChunkGenerator", "net/minecraft/world/level/chunk/ChunkGenerator");
        MethodNode old = method(gen, ACC_PUBLIC, "fillFromNoise", oldDesc);
        old.instructions.add(new InsnNode(ACONST_NULL));
        old.instructions.add(new InsnNode(ARETURN));
        apply(gen);
        MethodNode bridge = null;
        for (MethodNode m : gen.methods) if (m.name.equals("fillFromNoise") && m.desc.equals(newDesc)) bridge = m;
        assertNotNull(bridge);
        assertNotNull(find(bridge, MIGRATE + "RoundCompat", "backgroundExecutor"));
        assertNotNull(find(bridge, "test/MoonChunkGenerator", "fillFromNoise"));
    }
}
