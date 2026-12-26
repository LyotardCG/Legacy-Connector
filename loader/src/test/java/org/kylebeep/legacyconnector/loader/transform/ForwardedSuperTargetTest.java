package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A bridge of a method whose super calls go through a helper passes a marked super call on with {@code super.<new method>}. Bridges are added after the
 * method bodies were rewritten, so nothing converts that call any more: the row has to name a method the 1.21.1 class has. A row that stops at a later
 * stage's old shape (1.15.2's {@code isShearable(stack, reader, pos)} to 1.20.1's {@code isShearable(stack, level, pos)}, which stage D bridges once more)
 * links nowhere: NoSuchMethodError on the first super call.
 */
class ForwardedSuperTargetTest {
    private static final List<String> SOURCES = ForwardStage.ALL.stream().map(ForwardStage::dir).toList();

    /** Every chain: a forwarded target exists in 1.21.1, or returns nothing and is bridged no further (the forward then just ends). */
    @Test
    void forwardedTargetsExist() {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        McHostIndex1201 index = new McHostIndex1201(h);
        TreeSet<String> bad = new TreeSet<>();
        for (String source : SOURCES) {
            Mc1201Tables t = Mc1201Tables.forSource(source);
            for (Mc1201Tables.Bridge b : t.bridges) {
                if (b.ret() != null && b.ret().startsWith("mark:") || !t.superCallNeedsMark(b.owner(), b.oldName(), b.oldDesc(), h)) continue;
                var found = index.methods(b.owner(), b.newName());
                if (found == null || !found.chainComplete() || found.chain().contains(b.newDesc())) continue;
                boolean again = t.bridges.stream().anyMatch(o -> o != b && o.oldName().equals(b.newName()) && o.oldDesc().equals(b.newDesc())
                        && (o.owner().equals(b.owner()) || h.isSubclassOf(o.owner(), b.owner()) || h.isSubclassOf(b.owner(), o.owner())));
                if (again || !b.newDesc().endsWith(")V")) bad.add(b.owner() + "." + b.oldName() + b.oldDesc() + " -> " + b.newName() + b.newDesc() + " (from " + source + ")");
            }
        }
        assertTrue(bad.isEmpty(), "bridge rows whose super calls are forwarded to a method 1.21.1 does not have (name the final 1.21.1 form):\n" + String.join("\n", bad));
    }

    @Test
    void shearableSuperCallsReachTheGameClass() {
        String reader = "Lnet/minecraft/world/level/LevelReader;";
        String stack = "Lnet/minecraft/world/item/ItemStack;";
        String pos = "Lnet/minecraft/core/BlockPos;";
        String now = "(Lnet/minecraft/world/entity/player/Player;" + stack + "Lnet/minecraft/world/level/Level;" + pos;
        check("net/minecraft/world/level/block/VineBlock", "isShearable", "(" + stack + reader + pos + ")Z", "isShearable", now + ")Z");
        check("net/minecraft/world/level/block/VineBlock", "onSheared", "(" + stack + "Lnet/minecraft/world/level/LevelAccessor;" + pos + "I)Ljava/util/List;",
                "onSheared", now + ")Ljava/util/List;");
    }

    @Test
    void aBlockEntityLoadSuperCallReachesTheGameClass() {
        check("net/minecraft/world/level/block/entity/BlockEntity", "load", "(Lnet/minecraft/nbt/CompoundTag;)V", "loadAdditional",
                "(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)V");
    }

    @Test
    void aShapeOnlyTranslatedClassesHaveEndsTheForward() {
        ClassNode n = migrated("net/minecraft/client/gui/components/AbstractWidget", "renderToolTip", "(II)V");
        MethodNode bridge = method(n, "renderToolTip", "(Lcom/mojang/blaze3d/vertex/PoseStack;II)V");
        assertNotNull(bridge, "the helpers find the tool tip hook under its 1.16 shape");
        assertEquals(List.of(), supers(n), "AbstractWidget has no renderToolTip in 1.21.1");
    }

    private static void check(String owner, String name, String desc, String newName, String newDesc) {
        ClassNode n = migrated(owner, name, desc);
        assertNotNull(method(n, newName, newDesc), newName + newDesc + " is bridged");
        McHostIndex1201 index = new McHostIndex1201(new Mc1201Hierarchy());
        List<String> calls = supers(n);
        for (String c : calls) {
            int at = c.indexOf('(');
            assertTrue(index.methods(owner, c.substring(0, at)).chain().contains(c.substring(at)), "super." + c + " exists in 1.21.1");
        }
        assertTrue(calls.contains(newName + newDesc), "a super call ends in super." + newName + newDesc + ", got " + calls);
    }

    /** {@code class test.Sub extends owner} with {@code name+desc} overridden as {@code return super.name(...)}, taken from 1.15.2 to 1.21.1. */
    private static ClassNode migrated(String owner, String name, String desc) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V1_8;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = "test/Sub";
        n.superName = owner;
        n.interfaces = new ArrayList<>();
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        int slot = 1;
        for (Type a : Type.getArgumentTypes(desc)) {
            m.instructions.add(new VarInsnNode(a.getOpcode(Opcodes.ILOAD), slot));
            slot += a.getSize();
        }
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, owner, name, desc, false));
        m.instructions.add(new InsnNode(Type.getReturnType(desc).getOpcode(Opcodes.IRETURN)));
        m.maxStack = m.maxLocals = slot;
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.15.2"));
        return n;
    }

    private static MethodNode method(ClassNode n, String name, String desc) {
        for (MethodNode m : n.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
        return null;
    }

    private static List<String> supers(ClassNode n) {
        List<String> out = new ArrayList<>();
        for (MethodNode m : n.methods) {
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof MethodInsnNode c && c.getOpcode() == Opcodes.INVOKESPECIAL && c.owner.equals(n.superName)) out.add(c.name + c.desc);
            }
        }
        return out;
    }
}
