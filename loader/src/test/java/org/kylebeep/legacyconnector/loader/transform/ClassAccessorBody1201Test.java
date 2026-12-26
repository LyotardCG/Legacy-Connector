package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.junit.jupiter.api.Test;

/**
 * An abstract mixin class implements its mod's own interface through abstract {@code @Accessor} methods of {@code RecipeManager.recipes}, a 1.16 map
 * 1.21.1 does not have; the call tables keep it as a view ({@code $get$recipes}/{@code $set$recipes}). Callers go through the interface, so the accessors
 * get bodies calling those helpers instead of being removed (which left AbstractMethodError at every call).
 */
class ClassAccessorBody1201Test {
    private static final String TARGET = "net/minecraft/world/item/crafting/RecipeManager";

    private static MethodNode accessor(String name, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, name, desc, null, null);
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        a.values = new ArrayList<>(List.of("value", "recipes"));
        m.invisibleAnnotations = new ArrayList<>(List.of(a));
        return m;
    }

    private static MethodInsnNode call(MethodNode m) {
        for (AbstractInsnNode in : m.instructions.toArray()) if (in instanceof MethodInsnNode mi) return mi;
        return null;
    }

    @Test
    void abstractClassAccessorsOfAnEmulatedFieldCallItsHelpers() {
        ClassNode mixin = new ClassNode();
        mixin.name = "mod/mixin/RecipeManagerMixin";
        mixin.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT;
        MethodNode get = accessor("getRecipesKJS", "()Ljava/util/Map;");
        MethodNode set = accessor("setRecipesKJS", "(Ljava/util/Map;)V");
        mixin.methods.add(get);
        mixin.methods.add(set);
        List<String> done = Mixin1201.classAccessorBodies(mixin, List.of(TARGET), Mc1201Tables.get());
        assertEquals(List.of("getRecipesKJS()Ljava/util/Map;", "setRecipesKJS(Ljava/util/Map;)V"), done);
        for (MethodNode m : List.of(get, set)) {
            assertEquals(0, m.access & Opcodes.ACC_ABSTRACT, m.name);
            assertTrue(m.invisibleAnnotations.isEmpty(), m.name);
            assertEquals(Opcodes.INVOKESTATIC, call(m).getOpcode());
        }
        assertEquals("recipes", call(get).name);
        assertEquals("setRecipes", call(set).name);
    }

    @Test
    void aKeptFieldWithAnotherMeaningAndAFieldWithoutCounterpartCallTheirHelpers() {
        // 1.16's TagLoader.directory ("tags/items", 1.21.1 keeps the field as "tags/item") and TagLoader.name ("item", gone)
        ClassNode mixin = new ClassNode();
        mixin.name = "mod/mixin/TagLoaderMixin";
        mixin.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT;
        MethodNode dir = accessor("getDirectoryX", "()Ljava/lang/String;");
        dir.invisibleAnnotations.get(0).values = new ArrayList<>(List.of("value", "directory"));
        MethodNode name = accessor("getNameX", "()Ljava/lang/String;");
        name.invisibleAnnotations.get(0).values = new ArrayList<>(List.of("value", "name"));
        mixin.methods.add(dir);
        mixin.methods.add(name);
        List<String> done = Mixin1201.classAccessorBodies(mixin, List.of("net/minecraft/tags/TagLoader"), Mc1201Tables.forSource("1.16.5"));
        assertEquals(List.of("getDirectoryX()Ljava/lang/String;", "getNameX()Ljava/lang/String;"), done);
        assertEquals("tagLoaderDirectory", call(dir).name);
        assertEquals("tagLoaderName", call(name).name);
    }

    /** 1.18.2 and later read it too: a script mod names its tag events after the folder ("tags.items"). */
    @Test
    void theTagFolderReadsAsItsVersionNamedIt() {
        for (String version : List.of("1.18.2", "1.19.2", "1.20.1")) {
            ClassNode mixin = new ClassNode();
            mixin.name = "mod/mixin/TagLoaderMixin";
            mixin.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT;
            MethodNode dir = accessor("getDirectory", "()Ljava/lang/String;");
            dir.invisibleAnnotations.get(0).values = new ArrayList<>(List.of("value", "directory"));
            mixin.methods.add(dir);
            Mixin1201.classAccessorBodies(mixin, List.of("net/minecraft/tags/TagLoader"), Mc1201Tables.forSource(version));
            assertEquals("tagLoaderDirectory", call(dir).name, version);
            assertTrue(call(dir).owner.endsWith("Round11Compat"), version);
        }
    }

    @Test
    void anInterfaceAccessorIsLeftToTheCallSiteRedirect() {
        ClassNode mixin = new ClassNode();
        mixin.name = "mod/mixin/RecipeManagerAccessor";
        mixin.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE;
        MethodNode get = accessor("getRecipes", "()Ljava/util/Map;");
        mixin.methods.add(get);
        assertTrue(Mixin1201.classAccessorBodies(mixin, List.of(TARGET), Mc1201Tables.get()).isEmpty());
        assertNull(call(get));
    }
}
