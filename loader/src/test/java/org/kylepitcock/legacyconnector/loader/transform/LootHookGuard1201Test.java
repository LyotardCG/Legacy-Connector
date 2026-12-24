package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A legacy mixin of the loot stand-in: each @Inject handler runs guarded, with a deep copy of the tables' JSON taken before it (its first parameter) and
 * put back when it throws; a @Redirect (the parse loop) is left as it is.
 */
class LootHookGuard1201Test {
    private static final String LOOT = "org/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyLootData";
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";

    private static MethodNode handler(ClassNode c, String name, String desc, String injector) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, name, desc, null, null);
        m.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode(injector)));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxLocals = Type.getArgumentsAndReturnSizes(desc) >> 2;
        c.methods.add(m);
        return m;
    }

    private static ClassNode mixin(String target) {
        ClassNode c = new ClassNode();
        c.name = "mod/MixinLootTableManager";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(target)))));
        c.invisibleAnnotations = new ArrayList<>(List.of(a));
        return c;
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode mi && mi.owner.endsWith("LootHookGuard1201")) out.add(mi.name);
        return out;
    }

    @Test
    void anInjectIntoTheLootStandInIsGuardedWithASnapshotOfTheJson() {
        ClassNode c = mixin(LOOT);
        MethodNode inject = handler(c, "appendTables", "(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;"
                + "Lnet/minecraft/util/profiling/ProfilerFiller;" + CI + ")V", "Lorg/spongepowered/asm/mixin/injection/Inject;");
        MethodNode noMap = handler(c, "onApply", "(" + CI + ")V", "Lorg/spongepowered/asm/mixin/injection/Inject;");
        MethodNode redirect = handler(c, "eachTable", "(Ljava/util/Map;Ljava/util/function/BiConsumer;)V", "Lorg/spongepowered/asm/mixin/injection/Redirect;");
        assertEquals(2, Mixin1201.guardLootHooks(c, new Mixin1201.Stats()));
        assertEquals(List.of("snapshot", "failed"), calls(inject));
        assertEquals(1, inject.tryCatchBlocks.size());
        assertEquals(List.of("failed"), calls(noMap));
        assertTrue(calls(redirect).isEmpty());
        assertTrue(redirect.tryCatchBlocks == null || redirect.tryCatchBlocks.isEmpty());
    }

    @Test
    void aMixinOfAnotherClassIsLeftAlone() {
        ClassNode c = mixin("net/minecraft/world/level/storage/loot/LootTable");
        handler(c, "onApply", "(" + CI + ")V", "Lorg/spongepowered/asm/mixin/injection/Inject;");
        assertEquals(0, Mixin1201.guardLootHooks(c, new Mixin1201.Stats()));
    }
}
