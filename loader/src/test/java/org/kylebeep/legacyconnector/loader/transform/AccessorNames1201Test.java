package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** An accessor of a mod does not take the place of a method the game has by now. */
class AccessorNames1201Test implements Opcodes {
    private static final String TARGET = "net/minecraft/world/level/block/entity/BlockEntity", ACCESS = "m/TileEntityAccess";
    private static final String STATE = "Lnet/minecraft/world/level/block/state/BlockState;", SET = "(" + STATE + ")V";

    private static MethodNode accessor(String name, String desc, String value) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, name, desc, null, null);
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        if (value != null) a.values = new ArrayList<>(List.of("value", value));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        return m;
    }

    private static ClassNode access() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT;
        n.name = ACCESS;
        n.superName = "java/lang/Object";
        AnnotationNode mixin = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mixin.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(TARGET)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(mixin));
        n.methods.add(accessor("setBlockState", SET, null));
        n.methods.add(accessor("getCachedBlockStateDirectly", "()" + STATE, "blockState"));
        return n;
    }

    private static ClassNode caller() {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = "addon/Tile";
        c.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC, "f", "()V", null, null);
        m.instructions.add(new MethodInsnNode(INVOKEINTERFACE, ACCESS, "setBlockState", SET, true));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, TARGET, "setBlockState", SET, false));
        m.instructions.add(new MethodInsnNode(INVOKEINTERFACE, ACCESS, "getCachedBlockStateDirectly", "()" + STATE, true));
        m.instructions.add(new InvokeDynamicInsnNode("accept", "()Ljava/lang/Object;", new Handle(H_INVOKESTATIC, "x/Y", "bsm", "()V", false),
                new Handle(H_INVOKEINTERFACE, ACCESS, "setBlockState", SET, true)));
        c.methods.add(m);
        return c;
    }

    private static List<String> names(ClassNode c) {
        List<String> out = new ArrayList<>();
        for (var in : c.methods.get(0).instructions) {
            if (in instanceof MethodInsnNode mi) out.add(mi.name);
            if (in instanceof InvokeDynamicInsnNode indy) out.add(((Handle) indy.bsmArgs[0]).getName());
        }
        return out;
    }

    private static final List<String> EXPECTED = List.of("legacyconnector$setBlockState", "setBlockState", "getCachedBlockStateDirectly", "legacyconnector$setBlockState");

    @Test
    void theAccessorAndItsCallsGetAnotherName() {
        ClassNode n = access();
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertEquals(List.of("setBlockState" + SET), AccessorNames1201.rename(n, List.of(TARGET), new Mc1201Hierarchy(), st.renamedAccessors));
        assertEquals(List.of("legacyconnector$setBlockState", "getCachedBlockStateDirectly"), n.methods.stream().map(m -> m.name).toList());
        assertEquals(List.of("value", "blockState"), n.methods.get(0).visibleAnnotations.get(0).values, "the field it writes, which its name told Mixin");
        ClassNode c = caller();
        assertEquals(2, Mixin1201.redirectStandIns(List.of(c), st));
        assertEquals(EXPECTED, names(c));
    }

    @Test
    void theCallsOfAnotherJarFollow() {
        ClassNode n = access();
        ClassInfo info = ClassInfo.of(n);
        Forge1201Transformer.peerMixinStandIns(n, info, Mc1201Tables.get(), new Mc1201Hierarchy());
        ClassNode c = caller();
        Mixin1201.Stats st = new Mixin1201.Stats();
        Forge1201Transformer.peerStandIns(List.of(c), Set.of(c.name), Map.of(info.name, info), st);
        Mixin1201.redirectStandIns(List.of(c), st);
        assertEquals(EXPECTED, names(c));
    }

    private static ClassNode extending(String name, String parent) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT;
        n.name = name;
        n.superName = "java/lang/Object";
        n.interfaces = new ArrayList<>(List.of(parent));
        return n;
    }

    private static ClassNode callerOf(String owner) {
        ClassNode c = caller();
        c.methods.get(0).instructions.forEach(in -> { if (in instanceof MethodInsnNode mi && mi.owner.equals(ACCESS)) mi.owner = owner; });
        return c;
    }

    @Test
    void aCallThroughAnInterfaceThatExtendsItFollows() {
        ClassNode n = access();
        Mixin1201.Stats st = new Mixin1201.Stats();
        AccessorNames1201.rename(n, List.of(TARGET), new Mc1201Hierarchy(), st.renamedAccessors);
        ClassNode c = callerOf("m/More");
        Mixin1201.redirectStandIns(List.of(c, extending("m/More", ACCESS)), st);
        assertEquals(EXPECTED, names(c));
        // the accessor in another jar, one interface between in a third and one in the caller's own
        ClassInfo info = ClassInfo.of(access());
        Forge1201Transformer.peerMixinStandIns(access(), info, Mc1201Tables.get(), new Mc1201Hierarchy());
        ClassInfo between = ClassInfo.of(extending("b/Between", ACCESS));
        ClassNode mine = extending("addon/Mine", "b/Between"), far = callerOf("addon/Mine");
        Mixin1201.Stats other = new Mixin1201.Stats();
        List<ClassNode> jar = List.of(far, mine);
        Forge1201Transformer.peerStandIns(jar, Set.of(far.name, mine.name), Map.of(info.name, info, between.name, between), other);
        Mixin1201.redirectStandIns(jar, other);
        assertEquals(EXPECTED, names(far));
    }

    @Test
    void aMethodTheTargetInheritsCountsToo() {
        MethodNode set = accessor("setBlockState", SET, null), free = accessor("setBlockStateOfMod", SET, "blockState");
        List<String> chest = List.of("net/minecraft/world/level/block/entity/ChestBlockEntity");
        assertEquals("legacyconnector$setBlockState", AccessorNames1201.newName(set, chest, new Mc1201Hierarchy()));
        assertEquals(null, AccessorNames1201.newName(free, chest, new Mc1201Hierarchy()));
        assertEquals(null, AccessorNames1201.newName(accessor("setBlockState", "(I)V", null), chest, new Mc1201Hierarchy()), "another shape is another method");
    }

    @Test
    void anInvokerOfThatVeryMethodCallsIt() {
        ClassNode n = access();
        n.methods.clear();
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "setBlockState", SET, null, null);
        m.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Invoker;")));
        n.methods.add(m);
        AccessorNames1201.rename(n, List.of(TARGET), new Mc1201Hierarchy(), new java.util.HashMap<>());
        assertEquals("legacyconnector$setBlockState", m.name);
        assertEquals(List.of("value", "setBlockState"), m.visibleAnnotations.get(0).values);
    }
}
