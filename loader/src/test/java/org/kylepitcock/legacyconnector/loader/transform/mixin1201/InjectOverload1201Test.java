package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.MethodNode;

/**
 * A name-only {@code @Inject} into a method the host overloads (the loot stand-in keeps 1.19.2's apply(json, resources, profiler) beside 1.20.1's
 * apply(collected)): the handler's arguments before its CallbackInfo name the overload; Mixin would take the first one.
 */
class InjectOverload1201Test {
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String NEW = "(Ljava/util/Map;)V";
    private static final String OLD = "(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V";
    private static final List<String> APPLY = List.of(NEW, OLD);

    private static MethodNode handler(String desc) {
        return new MethodNode(Opcodes.ACC_PRIVATE, "appendTables", desc, null, null);
    }

    @Test
    void theCapturedArgumentsPickTheOverload() {
        assertEquals(OLD, InjectionRepair.overloadOfCallback(handler("(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;"
                + "Lnet/minecraft/util/profiling/ProfilerFiller;" + CI + ")V"), APPLY));
        assertEquals(NEW, InjectionRepair.overloadOfCallback(handler("(Ljava/util/Map;" + CI + ")V"), APPLY));
        // captured locals after the callback do not count
        assertEquals(NEW, InjectionRepair.overloadOfCallback(handler("(Ljava/util/Map;" + CIR + "Ljava/lang/String;)V"), APPLY));
    }

    @Test
    void aHandlerWithoutArgumentsOrAnAmbiguousOneIsLeftAlone() {
        assertNull(InjectionRepair.overloadOfCallback(handler("(" + CI + ")V"), APPLY));
        assertNull(InjectionRepair.overloadOfCallback(handler("(Ljava/util/Map;" + CI + ")V"), List.of(NEW, "(Ljava/util/Map;)Z")));
        assertNull(InjectionRepair.overloadOfCallback(handler("(Ljava/lang/String;" + CI + ")V"), APPLY));
    }

    /** End to end: the stand-in LegacyLootData is outside the 1.21.1 index; the refmap's descriptor, confirmed by the handler, pins the selector. */
    @Test
    void aNameOnlyInjectIntoALayerStandInTakesTheRefmapDescriptor() {
        String host = "org/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyLootData";
        org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
        node.name = "mod/MixinLootTableManager";
        MethodNode h = handler("(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;" + CI + ")V");
        org.objectweb.asm.tree.AnnotationNode at = new org.objectweb.asm.tree.AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new java.util.ArrayList<>(List.of("value", "HEAD"));
        org.objectweb.asm.tree.AnnotationNode inject = new org.objectweb.asm.tree.AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.values = new java.util.ArrayList<>(List.of("method", new java.util.ArrayList<>(List.of("apply")), "at", at));
        h.visibleAnnotations = new java.util.ArrayList<>(List.of(inject));
        node.methods.add(h);
        HostIndex idx = new HostIndex() {
            public boolean hasClass(String owner) { return false; }
            public Lookup methods(String owner, String name) { return null; }
            public Boolean isStatic(String owner, String name, String d) { return null; }
            public Boolean hasField(String owner, String name) { return null; }
        };
        InjectionRepair.run(node, List.of(host), idx, java.util.Map.of(inject, List.of(OLD)), new InjectionRepair.Counts());
        assertEquals(List.of("apply" + OLD), inject.values.get(1));

        // a hint the handler does not capture (no arguments before the callback) is not trusted
        MethodNode bare = handler("(" + CI + ")V");
        org.objectweb.asm.tree.AnnotationNode inject2 = new org.objectweb.asm.tree.AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject2.values = new java.util.ArrayList<>(List.of("method", new java.util.ArrayList<>(List.of("apply")), "at", at));
        bare.visibleAnnotations = new java.util.ArrayList<>(List.of(inject2));
        bare.name = "other";
        node.methods.add(bare);
        InjectionRepair.run(node, List.of(host), idx, java.util.Map.of(inject2, List.of(OLD)), new InjectionRepair.Counts());
        assertEquals(List.of("apply"), inject2.values.get(1));
    }

    /**
     * A name-only {@code @Inject} into a constructor of a layer class (Forge 36's {@code ModFileResourcePack(ModFile)} is the layer's PathPackResources,
     * which also has (String, Path) constructors) without a refmap descriptor: the arguments the callback captures pick the constructor.
     */
    @Test
    void aNameOnlyConstructorInjectIntoALayerClassTakesTheCapturedArguments() {
        String host = "legacyconnector/v1_20_1/net/minecraftforge/resource/PathPackResources";
        String modFile = "Lnet/neoforged/fml/loading/moddiscovery/ModFile;";
        HostIndex idx = new HostIndex() {
            public boolean hasClass(String owner) { return false; }
            public Lookup methods(String owner, String name) { return null; }
            public Boolean isStatic(String owner, String name, String d) { return null; }
            public Boolean hasField(String owner, String name) { return null; }
        };
        org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
        node.name = "mod/ModFileResourcePackMixin";
        org.objectweb.asm.tree.AnnotationNode at = new org.objectweb.asm.tree.AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new java.util.ArrayList<>(List.of("value", "RETURN"));
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "init", "(" + modFile + CI + ")V", null, null);
        org.objectweb.asm.tree.AnnotationNode inject = new org.objectweb.asm.tree.AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.values = new java.util.ArrayList<>(List.of("method", new java.util.ArrayList<>(List.of("<init>")), "at", at));
        h.visibleAnnotations = new java.util.ArrayList<>(List.of(inject));
        node.methods.add(h);
        // a callback that captures nothing fits every constructor and stays as written
        MethodNode bare = new MethodNode(Opcodes.ACC_PRIVATE, "any", "(" + CI + ")V", null, null);
        org.objectweb.asm.tree.AnnotationNode inject2 = new org.objectweb.asm.tree.AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject2.values = new java.util.ArrayList<>(List.of("method", new java.util.ArrayList<>(List.of("<init>")), "at", at));
        bare.visibleAnnotations = new java.util.ArrayList<>(List.of(inject2));
        node.methods.add(bare);
        InjectionRepair.run(node, List.of(host), idx, java.util.Map.of(), new InjectionRepair.Counts());
        assertEquals(List.of("<init>(" + modFile + ")V"), inject.values.get(1));
        assertEquals(List.of("<init>"), inject2.values.get(1));
    }
}
