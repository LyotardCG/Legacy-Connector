package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.AnnotationNode;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O rows: an @At without an ordinal in a method where 1.21.1 added calls of its target is pinned to the 1.20.1 call. */
class PinnedOrdinal1201Test {
    private static final String COPY_OF = "Lcom/google/common/collect/ImmutableMap;copyOf(Ljava/util/Map;)Lcom/google/common/collect/ImmutableMap;";
    private static final String HOST = "net/minecraft/client/resources/language/ClientLanguage";

    private static AnnotationNode injector(String method) {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/ModifyArg;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(method))));
        return a;
    }

    private static AnnotationNode at(String target) {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        a.values = new ArrayList<>(List.of("value", "INVOKE", "target", target));
        return a;
    }

    private static Object ordinal(AnnotationNode at) {
        for (int i = 0; i + 1 < at.values.size(); i += 2) if ("ordinal".equals(at.values.get(i))) return at.values.get(i + 1);
        return null;
    }

    /** Endergetic's chorus flower: the fourth call of 1.16's canSurvive, the end stone test, by its place alone. */
    @Test
    void aCallNamedByItsPlaceAloneIsNamed() {
        String flower = "net/minecraft/world/level/block/ChorusFlowerBlock";
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "ordinal", 3));
        assertTrue(InjectionRepair.nameCountedCall(injector("canSurvive"), at, List.of(flower), "1.16.5"));
        assertEquals(1, ordinal(at));
        assertEquals("Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z", at.values.get(at.values.indexOf("target") + 1));
        AnnotationNode other = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        other.values = new ArrayList<>(List.of("value", "INVOKE", "ordinal", 2));
        assertFalse(InjectionRepair.nameCountedCall(injector("canSurvive"), other, List.of(flower), "1.16.5"), "no row for that place");
    }

    /** The ninth call of randomTick took the block in 1.16.5 and asks the state itself since 1.17. */
    @Test
    void aPlaceIsAnotherCallInAnotherVersion() {
        String flower = "net/minecraft/world/level/block/ChorusFlowerBlock";
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "ordinal", 8));
        assertFalse(InjectionRepair.nameCountedCall(injector("randomTick"), at, List.of(flower), "1.18.2"));
        assertEquals(8, ordinal(at));
        assertTrue(InjectionRepair.nameCountedCall(injector("randomTick"), at, List.of(flower), "1.16.5"));
        assertEquals("Lnet/minecraft/world/level/block/state/BlockState;getBlock()Lnet/minecraft/world/level/block/Block;", at.values.get(at.values.indexOf("target") + 1));
    }

    @Test
    void anUnpinnedCallInALanguageLoadIsPinnedToTheFirstCopy() {
        AnnotationNode at = at(COPY_OF);
        assertTrue(InjectionRepair.pinOrdinal(injector("loadFrom"), at, List.of(HOST)));
        assertEquals(0, ordinal(at));
    }

    @Test
    void aFullSelectorIsMatchedByName() {
        AnnotationNode at = at(COPY_OF);
        assertTrue(InjectionRepair.pinOrdinal(injector("L" + HOST + ";loadFrom(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/List;Z)Lnet/minecraft/client/resources/language/ClientLanguage;"), at, List.of(HOST)));
        assertEquals(0, ordinal(at));
    }

    @Test
    void anExplicitOrdinalOtherHostsAndOtherTargetsAreLeftAlone() {
        AnnotationNode explicit = at(COPY_OF);
        explicit.values.addAll(List.of("ordinal", 1));
        assertFalse(InjectionRepair.pinOrdinal(injector("loadFrom"), explicit, List.of(HOST)));
        assertEquals(1, ordinal(explicit));
        assertFalse(InjectionRepair.pinOrdinal(injector("loadFrom"), at(COPY_OF), List.of("net/minecraft/locale/Language")));
        assertFalse(InjectionRepair.pinOrdinal(injector("loadFrom"), at("Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"), List.of(HOST)));
        assertFalse(InjectionRepair.pinOrdinal(injector("getOrDefault"), at(COPY_OF), List.of(HOST)));
    }

    /** A @ModifyArg holds one @At, not an array: the repair pass pins it too (Moonlight's language mixin put strings into the component map). */
    @Test
    void theSingleAtOfAModifyArgIsPinned() {
        AnnotationNode injector = injector("loadFrom");
        AnnotationNode at = at(COPY_OF);
        injector.values.add("at");
        injector.values.add(at);
        HostIndex none = new HostIndex() {
            public boolean hasClass(String owner) { return false; }
            public Lookup methods(String owner, String name) { return null; }
            public Boolean isStatic(String owner, String name, String desc) { return null; }
            public Boolean hasField(String owner, String name) { return null; }
        };
        org.objectweb.asm.tree.MethodNode handler = new org.objectweb.asm.tree.MethodNode(0, "addEntries", "(Ljava/util/Map;)Ljava/util/Map;", null, null);
        assertTrue(InjectionRepair.atProof(injector, handler, "test", none, new InjectionRepair.Counts(), List.of(HOST)));
        assertEquals(0, ordinal(at));
    }
}
