package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * An override that {@code mc-overrides.tsv} renames ({@code PackResources.getName()} is {@code packId()}) called from another class of the jar: the call
 * must follow whichever of the two classes is translated first.
 */
class RenamedOverrideCalls1192Test implements Opcodes {
    private static final String PACK = "net/minecraft/server/packs/PackResources", STRING = "()Ljava/lang/String;";

    private static ClassNode type(String name, String superName, String itf) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = name;
        n.superName = superName;
        if (itf != null) n.interfaces.add(itf);
        return n;
    }

    private static void answers(ClassNode n, String method) {
        MethodNode m = new MethodNode(ACC_PUBLIC, method, STRING, null, null);
        m.instructions.add(new LdcInsnNode("x"));
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
    }

    private static ClassNode caller(String owner, String method) {
        ClassNode n = type("test/Caller", "java/lang/Object", null);
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "ask", "(L" + owner + ";)V", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, owner, method, STRING, false));
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new InvokeDynamicInsnNode("get", "(L" + owner + ";)Ljava/util/function/Supplier;",
                new Handle(H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory", "()V", false),
                org.objectweb.asm.Type.getType("()Ljava/lang/Object;"), new Handle(H_INVOKEVIRTUAL, owner, method, STRING, false),
                org.objectweb.asm.Type.getType(STRING)));
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = 1;
        m.maxLocals = 1;
        n.methods.add(m);
        return n;
    }

    /** The name the direct call and the method reference have after the translation. */
    private static String called(ClassNode caller) {
        String call = null, handle = null;
        for (MethodNode m : caller.methods) for (AbstractInsnNode in : m.instructions) {
            if (in instanceof MethodInsnNode c && c.getOpcode() == INVOKEVIRTUAL) call = c.name;
            if (in instanceof InvokeDynamicInsnNode d) handle = ((Handle) d.bsmArgs[1]).getName();
        }
        return call + " " + handle;
    }

    private static String translate(boolean callerFirst, ClassNode caller, ClassNode... others) {
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(caller);
        for (ClassNode o : others) h.add(o);
        Mc1201Tables t = Mc1201Tables.forSource("1.19.2");
        if (callerFirst) Mc1201Migration.apply(caller, h, t);
        for (ClassNode o : others) Mc1201Migration.apply(o, h, t);
        if (!callerFirst) Mc1201Migration.apply(caller, h, t);
        return called(caller);
    }

    @Test
    void theCallFollowsInEitherOrder() {
        for (boolean first : new boolean[] {true, false}) {
            ClassNode pack = type("test/Pack", "java/lang/Object", PACK);
            answers(pack, "getName");
            assertEquals("packId packId", translate(first, caller("test/Pack", "getName"), pack), "caller first: " + first);
            ClassNode base = type("test/Pack", "java/lang/Object", PACK);
            answers(base, "getName");
            assertEquals("packId packId", translate(first, caller("test/Child", "getName"), base, type("test/Child", "test/Pack", null)), "inherited, " + first);
        }
    }

    /** A mod's horse that only calls the method, without an override of its own. */
    @Test
    void aHorseThatOnlyCallsTheSaddleUpdate() {
        ClassNode horse = type("test/Mount", "net/minecraft/world/entity/animal/horse/Horse", null);
        MethodNode m = new MethodNode(ACC_PROTECTED, "createInventory", "()V", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, "test/Mount", "updateContainerEquipment", "()V", false));
        m.instructions.add(new InsnNode(RETURN));
        horse.methods.add(m);
        Mc1201Migration.apply(horse, new Mc1201Hierarchy().add(horse), Mc1201Tables.forSource("1.20.1"));
        assertEquals("syncSaddleToClients", ((MethodInsnNode) m.instructions.get(1)).name);
    }

    @Test
    void aMethodOfAnUnrelatedClassKeepsItsName() {
        ClassNode other = type("test/Other", "java/lang/Object", null);
        answers(other, "getName");
        assertEquals("getName getName", translate(true, caller("test/Other", "getName"), other));
    }

    @Test
    void aClassWithBothMethodsKeepsBoth() {
        ClassNode pack = type("test/Pack", "java/lang/Object", PACK);
        answers(pack, "getName");
        answers(pack, "packId");
        assertEquals("getName getName", translate(true, caller("test/Pack", "getName"), pack));
    }
}
