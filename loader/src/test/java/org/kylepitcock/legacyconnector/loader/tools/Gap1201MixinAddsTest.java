package org.kylepitcock.legacyconnector.loader.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The gap survey merges what mixins add into their targets, as the game does when it applies them: a call to a method a mixin adds to a Minecraft class
 * (KubeJS's {@code kjs$} methods on Block) links at run time and is no gap. Shadowed members are not added: they must exist in the target already.
 */
class Gap1201MixinAddsTest {

    private static ClassNode mixin(String name, Object... mixinValues) {
        ClassNode n = new ClassNode();
        n.name = name;
        n.superName = "java/lang/Object";
        n.interfaces = new ArrayList<>(List.of("dev/example/BlockKJS"));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of(mixinValues));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null));
        n.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "kjs$getId", "()Ljava/lang/String;", null, null));
        MethodNode shadow = new MethodNode(Opcodes.ACC_PUBLIC, "getDescriptionId", "()Ljava/lang/String;", null, null);
        shadow.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.methods.add(shadow);
        n.fields.add(new FieldNode(Opcodes.ACC_PRIVATE, "kjs$builder", "Ljava/lang/Object;", null, null));
        return n;
    }

    @Test
    void aMixinAddsItsOwnMethodsFieldsAndInterfacesButNotItsShadows() {
        ClassNode n = mixin("dev/example/mixin/BlockMixin", "value", List.of(Type.getObjectType("net/minecraft/world/level/block/Block")));
        Gap1201.recordMixin(n);
        Gap1201.MixinAdds adds = Gap1201.MIXIN_ADDS.get("dev/example/mixin/BlockMixin");
        assertEquals(List.of("net/minecraft/world/level/block/Block"), adds.targets());
        assertTrue(adds.methods().contains("kjs$getId()Ljava/lang/String;"));
        assertFalse(adds.methods().contains("getDescriptionId()Ljava/lang/String;"), "a shadow must already exist in the target");
        assertFalse(adds.methods().stream().anyMatch(m -> m.startsWith("<init>")));
        assertEquals(List.of("kjs$builder:Ljava/lang/Object;"), adds.fields());
        assertEquals(List.of("dev/example/BlockKJS"), adds.interfaces());
    }

    @Test
    void stringTargetsAreReadToo() {
        ClassNode n = mixin("dev/example/mixin/Hidden", "targets", List.of("net.minecraft.world.level.block.Block$1"));
        assertEquals(List.of("net/minecraft/world/level/block/Block$1"), Gap1201.mixinTargets(n));
    }

    @Test
    void aClassThatIsNoMixinAddsNothing() {
        ClassNode n = new ClassNode();
        n.name = "dev/example/Plain";
        n.interfaces = new ArrayList<>();
        Gap1201.recordMixin(n);
        assertFalse(Gap1201.MIXIN_ADDS.containsKey("dev/example/Plain"));
    }

    /**
     * A mixin into data generators only (an accessor of vanilla's RecipeProvider, a mixin into the model builders under their NeoForge name) applies only in
     * data generation: its references are not counted as the game's. One run-time target among them (or a run-time target alone) keeps it counted.
     */
    @Test
    void aMixinIntoDataGeneratorsOnlyIsDataGeneration() {
        java.util.function.Predicate<String> generator = t -> Gap1201.dataProvider(t, c -> null);
        ClassNode accessor = mixin("dev/example/mixin/RecipeProviderAccessor", "value", List.of(Type.getObjectType("net/minecraft/data/recipes/RecipeProvider")));
        assertTrue(Gap1201.datagenMixin(accessor, generator));
        ClassNode models = mixin("dev/example/mixin/ModelBuilderMixin", "value", List.of(Type.getObjectType("net/neoforged/neoforge/client/model/generators/ModelBuilder")));
        assertTrue(Gap1201.datagenMixin(models, generator));
        ClassNode block = mixin("dev/example/mixin/BlockMixin", "value", List.of(Type.getObjectType("net/minecraft/world/level/block/Block")));
        assertFalse(Gap1201.datagenMixin(block, generator), "a run-time target");
        ClassNode both = mixin("dev/example/mixin/Both", "value", List.of(Type.getObjectType("net/minecraft/data/recipes/RecipeProvider"),
                Type.getObjectType("net/minecraft/world/item/crafting/RecipeManager")));
        assertFalse(Gap1201.datagenMixin(both, generator), "one run-time target among them");
        ClassNode bootstrap = mixin("dev/example/mixin/Placements", "value", List.of(Type.getObjectType("net/minecraft/data/worldgen/placement/VegetationPlacements")));
        assertFalse(Gap1201.datagenMixin(bootstrap, generator), "worldgen bootstrap runs in the game");
        ClassNode plain = new ClassNode();
        plain.name = "dev/example/Plain";
        assertFalse(Gap1201.datagenMixin(plain, generator), "no mixin");
    }

    /**
     * A stand-in (soft link) is judged by where the translation put it, like a reference that linked: listed with data generation when every site is a
     * method of a data generator or a method taking one, counted when one site is run-time code (the same call in a run-time method of the same class, or
     * a site the translation did not name).
     */
    @Test
    void aSoftLinkSitedOnlyInDataGenerationIsDataGeneration() {
        java.util.Set<String> genClasses = java.util.Set.of("m/data/ModLootProvider");
        java.util.Set<String> genMethods = java.util.Set.of("m/client/FontMetrics.measure(Lnet/neoforged/neoforge/common/data/ExistingFileHelper;)F");
        assertTrue(Gap1201.onlyDatagenSites(java.util.Set.of("m/data/ModLootProvider.build()V", "m/data/ModLootProvider.<class>"), genClasses, genMethods));
        assertTrue(Gap1201.onlyDatagenSites(java.util.Set.of("m/client/FontMetrics.measure(Lnet/neoforged/neoforge/common/data/ExistingFileHelper;)F"),
                genClasses, genMethods));
        // the run-time twin: the same class, a method the game calls
        assertFalse(Gap1201.onlyDatagenSites(java.util.Set.of("m/client/FontMetrics.measure(Lnet/neoforged/neoforge/common/data/ExistingFileHelper;)F",
                "m/client/FontMetrics.width(Ljava/lang/String;)F"), genClasses, genMethods));
        assertFalse(Gap1201.onlyDatagenSites(java.util.Set.of("m/client/FontMetrics.<class>"), genClasses, genMethods), "the class itself is run time");
        assertFalse(Gap1201.onlyDatagenSites(java.util.Set.of("m/data/ModLootProviderHelper.build()V"), genClasses, genMethods), "a prefix is no match");
        assertFalse(Gap1201.onlyDatagenSites(java.util.Set.of(), genClasses, genMethods), "no site named");
        assertFalse(Gap1201.onlyDatagenSites(null, genClasses, genMethods));
    }

    private static byte[] classBytes(String name, String superName, String calls, String annotation) {
        org.objectweb.asm.ClassWriter w = new org.objectweb.asm.ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, superName, null);
        if (annotation != null) w.visitAnnotation(annotation, true).visitEnd();
        if (calls != null) {
            var m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "()V", null, null);
            m.visitCode();
            m.visitMethodInsn(Opcodes.INVOKESTATIC, calls, "build", "()V", false);
            m.visitInsn(Opcodes.RETURN);
            m.visitMaxs(0, 0);
            m.visitEnd();
        }
        w.visitEnd();
        return w.toByteArray();
    }

    /**
     * A builder in a data generation package that only data generators call (a recipe builder called from the mod's RecipeProvider) is data generation;
     * the run-time twin (the same builder, also called from a block class) and a builder nothing refers to stay counted, as does an entry point.
     */
    @Test
    void aDataPackageBuilderCalledOnlyFromDataGeneratorsIsDataGeneration() {
        java.util.Map<String, java.util.Set<String>> by = new java.util.HashMap<>();
        java.util.Set<String> excluded = new java.util.HashSet<>();
        Gap1201.referrers(classBytes("m/data/recipe/SeedBuilder", "java/lang/Object", null, null), by, excluded);
        Gap1201.referrers(classBytes("m/data/recipe/SeedBuilder$Result", "java/lang/Object", "m/data/recipe/SeedBuilder", null), by, excluded);
        Gap1201.referrers(classBytes("m/data/gen/Recipes", "net/minecraft/data/recipes/RecipeProvider", "m/data/recipe/SeedBuilder", null), by, excluded);
        Gap1201.referrers(classBytes("m/data/recipe/HelperBuilder", "java/lang/Object", null, null), by, excluded);
        Gap1201.referrers(classBytes("m/data/recipe/Chain", "java/lang/Object", "m/data/recipe/SeedBuilder", null), by, excluded);
        Gap1201.referrers(classBytes("m/data/gen/Recipes$1", "java/lang/Object", "m/data/recipe/Chain", null), by, excluded);
        // the run-time twin: called from a data generator and from a block
        Gap1201.referrers(classBytes("m/data/recipe/SharedBuilder", "java/lang/Object", null, null), by, excluded);
        Gap1201.referrers(classBytes("m/data/gen/Loot", "net/minecraft/data/loot/BlockLootSubProvider", "m/data/recipe/SharedBuilder", null), by, excluded);
        Gap1201.referrers(classBytes("m/block/Machine", "java/lang/Object", "m/data/recipe/SharedBuilder", null), by, excluded);
        // an entry point in a data package: found by the game, not through its callers
        Gap1201.referrers(classBytes("m/data/Handlers", "java/lang/Object", null, "Lnet/neoforged/fml/common/EventBusSubscriber;"), by, excluded);
        Gap1201.referrers(classBytes("m/data/gen/Tags", "net/minecraft/data/tags/TagsProvider", "m/data/Handlers", null), by, excluded);
        // a class outside a data package, called only from a generator: not judged by this rule
        Gap1201.referrers(classBytes("m/util/Strings", "java/lang/Object", null, null), by, excluded);
        Gap1201.referrers(classBytes("m/data/gen/Lang", "net/minecraft/data/LanguageProvider", "m/util/Strings", null), by, excluded);

        java.util.function.Predicate<String> generator = c -> Gap1201.dataProvider(c, x -> x.startsWith("m/data/gen/Recipes") ? List.of("net/minecraft/data/recipes/RecipeProvider")
                : x.equals("m/data/gen/Loot") ? List.of("net/minecraft/data/loot/BlockLootSubProvider")
                : x.equals("m/data/gen/Tags") ? List.of("net/minecraft/data/tags/TagsProvider")
                : x.equals("m/data/gen/Lang") ? List.of("net/minecraft/data/LanguageProvider") : null);
        java.util.Set<String> found = Gap1201.onlyFromDatagen(by, excluded, generator);
        assertTrue(found.contains("m/data/recipe/SeedBuilder"), "called only from a RecipeProvider (its nested class is the same family)");
        assertTrue(found.contains("m/data/recipe/Chain"), "called only from a lambda class nested in the provider");
        assertFalse(found.contains("m/data/recipe/SharedBuilder"), "one run-time caller");
        assertFalse(found.contains("m/data/recipe/HelperBuilder"), "nothing refers to it");
        assertFalse(found.contains("m/data/Handlers"), "an entry point");
        assertFalse(found.contains("m/util/Strings"), "not a data generation package");
        assertTrue(Gap1201.datagenPackage("org/example/lib/datagen/loot/LootBuilders"));
        assertFalse(Gap1201.datagenPackage("net/minecraft/data/worldgen/Pools"));
        assertFalse(Gap1201.datagenPackage("org/example/database/Store"), "a path segment, not a prefix");
    }
}
