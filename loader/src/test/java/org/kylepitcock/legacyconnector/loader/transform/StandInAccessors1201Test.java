package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A mixin of the loot stand-in casts itself to the mod's accessor of SimpleJsonResourceReloadListener (1.18.2 LootTables' superclass; Enhanced Celestials'
 * getGson): the accessor also targets the stand-in when the stand-in keeps every member it reaches.
 */
class StandInAccessors1201Test {
    private static final String STAND_IN = "org/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyLootData";
    private static final String SJRL = "net/minecraft/server/packs/resources/SimpleJsonResourceReloadListener";
    private static final Map<String, Map<String, Set<String>>> TABLE = Map.of(STAND_IN, Map.of(SJRL, Set.of("gson:Lcom/google/gson/Gson;")));

    private static AnnotationNode mixinOf(String target) {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(target)))));
        return a;
    }

    private static ClassNode accessor(String name, String method, String desc, String field) {
        ClassNode c = new ClassNode();
        c.name = name;
        c.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT;
        c.superName = "java/lang/Object";
        c.invisibleAnnotations = new ArrayList<>(List.of(mixinOf(SJRL)));
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, method, desc, null, null);
        AnnotationNode acc = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        acc.values = new ArrayList<>(List.of("value", field));
        m.visibleAnnotations = new ArrayList<>(List.of(acc));
        c.methods.add(m);
        return c;
    }

    private static ClassNode lootMixin(String castTo) {
        ClassNode c = new ClassNode();
        c.name = "mod/MixinLootTableManager";
        c.superName = SJRL;
        c.invisibleAnnotations = new ArrayList<>(List.of(mixinOf(STAND_IN)));
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "extractPools", "()V", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, castTo));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(m);
        return c;
    }

    @Test
    void theAccessorAlsoTargetsTheStandIn() {
        ClassNode acc = accessor("mod/access/JsonReloadListenerAccess", "getGson", "()Lcom/google/gson/Gson;", "gson");
        List<String> notes = new ArrayList<>();
        assertEquals(1, StandInAccessors1201.apply(List.of(acc, lootMixin(acc.name)), TABLE, notes));
        assertEquals(List.of(SJRL, STAND_IN), Mixin1201.targetsOf(acc));
    }

    @Test
    void anAccessorOfAMemberTheStandInDoesNotKeepStaysAsItWas() {
        ClassNode acc = accessor("mod/access/JsonReloadListenerAccess", "getDirectory", "()Ljava/lang/String;", "directory");
        List<String> notes = new ArrayList<>();
        assertEquals(0, StandInAccessors1201.apply(List.of(acc, lootMixin(acc.name)), TABLE, notes));
        assertEquals(List.of(SJRL), Mixin1201.targetsOf(acc));
        // and an accessor no mixin of the stand-in casts to is left alone
        ClassNode other = accessor("mod/access/OtherAccess", "getGson", "()Lcom/google/gson/Gson;", "gson");
        assertEquals(0, StandInAccessors1201.apply(List.of(other, lootMixin("mod/access/Unrelated")), TABLE, notes));
        assertEquals(List.of(SJRL), Mixin1201.targetsOf(other));
    }
}
