package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A 1.12.2 add-on's class whose superclass is a 1.7.10 mod's class (Incorporeal's red string block extending 1.7.10 Botania's) is marked
 * {@code Hybrid}, so its objects keep their identity in 1.12.2 code; the add-on's other classes, and a class that only implements another
 * version's interface, are not.
 */
class CrossVersionHybridTest {
    private static final String PARENT = "vazkii/botania/common/block/string/BlockRedString";
    private static final String API = "vazkii/botania/api/lexicon/ILexiconable";

    private static CrossVersionFit.Result fit() {
        Map<String, LegacyVersion> owners = new HashMap<>();
        owners.put(PARENT, LegacyVersion.V1_7_10);
        owners.put(API, LegacyVersion.V1_7_10);
        return new CrossVersionFit.Result(Set.of(), owners, List.of(), Set.of(PARENT, API), new CrossVersionFit.Classes(Map.of()), Map.of());
    }

    private static ClassNode addonClass(String name, String superName, String... interfaces) {
        ClassNode c = new ClassNode();
        c.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, name, null, superName, interfaces);
        return c;
    }

    private static ClassNode translate(ClassNode c, ClassNode... others) {
        Hierarchy hierarchy = new Hierarchy(new ShimIndex(new HashMap<String, ClassInfo>()), CrossVersionHybridTest.class.getClassLoader(), Map.of(),
                LegacyVersion.V1_12_2);
        hierarchy.addLocal(ClassInfo.of(c));
        for (ClassNode o : others) hierarchy.addLocal(ClassInfo.of(o));
        CrossVersionCalls.apply(c, LegacyVersion.V1_12_2, fit(), hierarchy, hierarchy.shim(), (v, d) -> d);
        return c;
    }

    @Test
    void aClassExtendingAnotherVersionsClassIsMarked() {
        ClassNode liar = translate(addonClass("addon/BlockRedStringLiar", PARENT, API));
        assertTrue(liar.interfaces.contains(CrossVersionCalls.HYBRID));
    }

    private static ClassNode castingTo(String type) {
        ClassNode c = addonClass("addon/Blocks", "java/lang/Object");
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "named", "(Ljava/lang/Object;)Ljava/lang/Object;", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, type));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = 1;
        m.maxLocals = 1;
        c.methods.add(m);
        return c;
    }

    private static boolean castsThroughViews(ClassNode c) {
        for (MethodNode m : c.methods) {
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof MethodInsnNode mi && mi.owner.equals(CrossVersionCalls.CONVERT_OWNER) && mi.name.equals("cast")) return true;
            }
        }
        return false;
    }

    @Test
    void aCastToTheAddonsHybridClassGetsTheObjectBackFromItsView() {
        ClassNode liar = addonClass("addon/BlockRedStringLiar", PARENT, API);
        assertTrue(castsThroughViews(translate(castingTo("addon/BlockRedStringLiar"), liar)));
        ClassNode plain = addonClass("addon/BlockPlain", "java/lang/Object");
        assertFalse(castsThroughViews(translate(castingTo("addon/BlockPlain"), plain)), "a cast to a plain own class stays as it is");
    }

    @Test
    void theAddonsHybridStoredInAnArrayOfItsVersionsBlocksTravelsAsItsView() {
        String block = "legacyconnector/v1_12_2/net/minecraft/block/Block";
        ClassNode c = addonClass("addon/Blocks", "java/lang/Object");
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "all", "(Laddon/BlockRedStringLiar;)[L" + block + ";", null, null);
        m.instructions.add(new InsnNode(Opcodes.ICONST_1));
        m.instructions.add(new TypeInsnNode(Opcodes.ANEWARRAY, block));
        m.instructions.add(new InsnNode(Opcodes.DUP));
        m.instructions.add(new InsnNode(Opcodes.ICONST_0));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new InsnNode(Opcodes.AASTORE));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = 4;
        m.maxLocals = 1;
        c.methods.add(m);
        translate(c, addonClass("addon/BlockRedStringLiar", PARENT, API));
        boolean converted = false;
        for (AbstractInsnNode insn : m.instructions) {
            if (insn instanceof MethodInsnNode mi && mi.owner.equals(CrossVersionCalls.CONVERT_OWNER) && mi.name.equals("convert")) converted = true;
        }
        assertTrue(converted, "the block is converted before the array store");
    }

    @Test
    void aCastToItsVersionsBlockInAMethodThatMakesAHybridSeesThroughTheView() {
        String block = "legacyconnector/v1_12_2/net/minecraft/block/Block";
        ClassNode c = addonClass("addon/Replacements", "java/lang/Object");
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "make", "(Ljava/lang/Object;)Ljava/lang/Object;", null, null);
        m.instructions.add(new TypeInsnNode(Opcodes.NEW, "addon/BlockRedStringLiar"));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, block));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = 1;
        m.maxLocals = 1;
        c.methods.add(m);
        assertTrue(castsThroughViews(translate(c, addonClass("addon/BlockRedStringLiar", PARENT, API))));
    }

    @Test
    void ownClassesAndInterfaceOnlyClassesAreNotMarked() {
        ClassNode plain = translate(addonClass("addon/BlockPlain", "legacyconnector/v1_12_2/net/minecraft/block/Block"));
        assertFalse(plain.interfaces.contains(CrossVersionCalls.HYBRID), "a plain 1.12.2 block keeps the wrapper path");
        ClassNode lexicon = translate(addonClass("addon/LexiconHolder", "java/lang/Object", API));
        assertFalse(lexicon.interfaces.contains(CrossVersionCalls.HYBRID), "implementing another version's interface is no hybrid");
    }

    @Test
    void aHybridsOwnVersionsVanillaMethodsAnswerToItsParentVersionsNames() {
        ClassNode c = addonClass("addon/TileLiar", PARENT);
        MethodNode update = new MethodNode(Opcodes.ACC_PUBLIC, "update", "()V", null, null);
        update.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        update.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESPECIAL, PARENT, "update", "()V", false));
        update.instructions.add(new InsnNode(Opcodes.RETURN));
        update.maxStack = 1;
        update.maxLocals = 1;
        c.methods.add(update);
        String create = "(Lnet/minecraft/world/World;Lnet/minecraft/block/state/IBlockState;)Lnet/minecraft/tileentity/TileEntity;";
        MethodNode tile = new MethodNode(Opcodes.ACC_PUBLIC, "createTileEntity", create, null, null);
        tile.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        tile.instructions.add(new InsnNode(Opcodes.ARETURN));
        tile.maxStack = 1;
        tile.maxLocals = 3;
        c.methods.add(tile);
        translate(c);
        java.util.Set<String> methods = new java.util.HashSet<>();
        for (MethodNode m : c.methods) methods.add(m.name + m.desc);
        assertTrue(methods.contains("updateEntity()V"), "the 1.7.10 world ticks updateEntity: " + methods);
        assertTrue(methods.contains("createNewTileEntity(Lnet/minecraft/world/World;I)Lnet/minecraft/tileentity/TileEntity;"), methods.toString());
        assertTrue(methods.contains("createTileEntity(Lnet/minecraft/world/World;I)Lnet/minecraft/tileentity/TileEntity;"), methods.toString());
        boolean superUpdate = false;
        for (var insn : update.instructions) {
            if (insn instanceof org.objectweb.asm.tree.MethodInsnNode mi && mi.getOpcode() == Opcodes.INVOKESPECIAL) superUpdate |= mi.name.equals("updateEntity");
        }
        assertTrue(superUpdate, "super.update() is the parent's updateEntity()");
    }
}
