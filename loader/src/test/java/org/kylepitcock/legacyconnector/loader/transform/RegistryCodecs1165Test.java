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
 * Round 10 (registry statics and own tag loaders): 1.16's Registry.dispatch (a registry as its own codec), Registry.DECORATOR and the surface builder
 * registry keys reach RegistryCodecs1165; 1.16's TagLoader constructor drops the type name, prepare and load reach TagLoaders1165; 1.16/1.17's
 * BlockPredicateArgument.Result.create(tags) reaches BlockPredicates1171.
 */
class RegistryCodecs1165Test {
    private static final String H = "org/kylepitcock/legacyconnector/v1_16_5/migrate/RegistryCodecs1165";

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
    void registryStaticsAndDispatchReachTheHelper() {
        MethodNode m = run("1.16.5", l -> {
            l.add(new FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/core/Registry", "DECORATOR", "Lnet/minecraft/core/Registry;"));
            l.add(new FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/core/Registry", "SURFACE_BUILDER_REGISTRY", "Lnet/minecraft/resources/ResourceKey;"));
            l.add(new FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/core/Registry", "CONFIGURED_SURFACE_BUILDER_REGISTRY", "Lnet/minecraft/resources/ResourceKey;"));
            l.add(new InsnNode(Opcodes.ACONST_NULL));
            l.add(new InsnNode(Opcodes.ACONST_NULL));
            l.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "net/minecraft/core/Registry", "dispatch",
                    "(Ljava/util/function/Function;Ljava/util/function/Function;)Lcom/mojang/serialization/Codec;", true));
        });
        List<String> got = new ArrayList<>();
        for (MethodInsnNode mi : calls(m)) got.add(mi.owner + "." + mi.name);
        assertEquals(List.of(H + ".decorators", H + ".surfaceBuilderKey", H + ".configuredSurfaceBuilderKey", H + ".dispatch"), got);
    }

    @Test
    void ownTagLoadersAndBlockPredicates() {
        MethodNode m = run("1.16.5", l -> {
            l.add(new TypeInsnNode(Opcodes.NEW, "net/minecraft/tags/TagLoader"));
            l.add(new InsnNode(Opcodes.DUP));
            l.add(new InsnNode(Opcodes.ACONST_NULL));
            l.add(new InsnNode(Opcodes.ACONST_NULL));
            l.add(new InsnNode(Opcodes.ACONST_NULL));
            l.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "net/minecraft/tags/TagLoader", "<init>", "(Ljava/util/function/Function;Ljava/lang/String;Ljava/lang/String;)V", false));
            l.add(new InsnNode(Opcodes.POP));
            l.add(virt("net/minecraft/tags/TagLoader", "prepare",
                    "(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/concurrent/Executor;)Ljava/util/concurrent/CompletableFuture;"));
            l.add(virt("net/minecraft/tags/TagLoader", "load", "(Ljava/util/Map;)Lorg/kylepitcock/legacyconnector/v1_17_1/migrate/TagCollection1171;"));
            l.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "net/minecraft/commands/arguments/blocks/BlockPredicateArgument$Result", "create",
                    "(Lorg/kylepitcock/legacyconnector/v1_17_1/migrate/TagCollection1171;)Ljava/util/function/Predicate;".replace("TagCollection1171", "TagContainer1171"), true));
        });
        List<String> got = new ArrayList<>();
        for (MethodInsnNode mi : calls(m)) got.add(mi.owner + "." + mi.name + (mi.name.equals("<init>") ? mi.desc : ""));
        assertEquals(List.of("net/minecraft/tags/TagLoader.<init>(Ljava/util/function/Function;Ljava/lang/String;)V",
                "org/kylepitcock/legacyconnector/v1_16_5/migrate/TagLoaders1165.prepare", "org/kylepitcock/legacyconnector/v1_16_5/migrate/TagLoaders1165.load",
                "org/kylepitcock/legacyconnector/v1_17_1/migrate/BlockPredicates1171.create"), got);
    }
}
