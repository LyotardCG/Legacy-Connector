package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Round 10 (packs and resources): 1.16's Pack constructors and pack factory call, 1.16-1.18's PackResources.getResources with a depth and a file
 * filter, new SimpleResource(...), FallbackResourceManager.add (push since 1.19.3) and RegistryWriteOps (RegistryOps since 1.18).
 */
class Packs1165Test {

    static MethodNode run(String source, java.util.function.Consumer<org.objectweb.asm.tree.InsnList> body) {
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "f", "()V", null, null);
        body.accept(m.instructions);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 12;
        m.maxLocals = 4;
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Uses";
        node.superName = "java/lang/Object";
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
        return node.methods.get(0);
    }

    static List<MethodInsnNode> calls(MethodNode m) {
        List<MethodInsnNode> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions.toArray()) if (in instanceof MethodInsnNode mi) out.add(mi);
        return out;
    }

    static MethodInsnNode virt(String owner, String name, String desc) {
        return new MethodInsnNode(Opcodes.INVOKEVIRTUAL, owner, name, desc, false);
    }

    @Test
    void packConstructionReachesThePackHelpers() {
        MethodNode m = run("1.16.5", l -> {
            l.add(new TypeInsnNode(Opcodes.NEW, "net/minecraft/server/packs/repository/Pack"));
            l.add(new InsnNode(Opcodes.DUP));
            l.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "net/minecraft/server/packs/repository/Pack", "<init>", "(Ljava/lang/String;ZLjava/util/function/Supplier;Lnet/minecraft/server/packs/PackResources;Lnet/minecraft/server/packs/metadata/pack/PackMetadataSection;Lnet/minecraft/server/packs/repository/Pack$Position;Lnet/minecraft/server/packs/repository/PackSource;)V", false));
            l.add(new InsnNode(Opcodes.POP));
            l.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "org/kylepitcock/legacyconnector/v1_19_2/migrate/PackConstructor1192", "create", "(Ljava/lang/String;ZLjava/util/function/Supplier;Lnet/minecraft/server/packs/PackResources;Lnet/minecraft/server/packs/metadata/pack/PackMetadataSection;Lnet/minecraft/server/packs/repository/Pack$Position;Lnet/minecraft/server/packs/repository/PackSource;)Lnet/minecraft/server/packs/repository/Pack;", true));
            l.add(new InsnNode(Opcodes.POP));
        });
        List<String> got = new ArrayList<>();
        for (MethodInsnNode mi : calls(m)) got.add(mi.owner + "." + mi.name);
        assertEquals(List.of("org/kylepitcock/legacyconnector/v1_16_5/migrate/Packs1165.newPack", "org/kylepitcock/legacyconnector/v1_16_5/migrate/Packs1165.create"), got);
        for (AbstractInsnNode in : m.instructions.toArray()) assertTrue(in.getOpcode() != Opcodes.NEW, "the NEW of Pack is gone");
    }

    @Test
    void resourcesAndManagersReachTheirHelpers() {
        for (String source : List.of("1.16.5", "1.18.2")) {
            MethodNode m = run(source, l -> {
                l.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "net/minecraft/server/packs/PackResources", "getResources",
                        "(Lnet/minecraft/server/packs/PackType;Ljava/lang/String;Ljava/lang/String;ILjava/util/function/Predicate;)Ljava/util/Collection;", true));
                l.add(new InsnNode(Opcodes.POP));
                l.add(new TypeInsnNode(Opcodes.NEW, "net/minecraft/server/packs/resources/Resource"));
                l.add(new InsnNode(Opcodes.DUP));
                l.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "net/minecraft/server/packs/resources/Resource", "<init>",
                        "(Ljava/lang/String;Lnet/minecraft/resources/ResourceLocation;Ljava/io/InputStream;Ljava/io/InputStream;)V", false));
                l.add(new InsnNode(Opcodes.POP));
                l.add(virt("net/minecraft/server/packs/resources/FallbackResourceManager", "add", "(Lnet/minecraft/server/packs/PackResources;)V"));
            });
            List<String> got = new ArrayList<>();
            for (MethodInsnNode mi : calls(m)) got.add(mi.owner + "." + mi.name);
            assertEquals(List.of("org/kylepitcock/legacyconnector/v1_18_2/migrate/PackListing1182.getResources", "org/kylepitcock/legacyconnector/v1_18_2/migrate/SimpleResource1182.newResource",
                    "net/minecraft/server/packs/resources/FallbackResourceManager.push"), got, source);
            Mc1201Tables t = Mc1201Tables.forSource(source);
            assertEquals("net/minecraft/server/packs/resources/Resource", t.classes.get("net/minecraft/server/packs/resources/SimpleResource"), source);
        }
        assertEquals("net/minecraft/resources/RegistryOps", Mc1201Tables.forSource("1.16.5").classes.get("net/minecraft/resources/RegistryWriteOps"));
    }
}
