package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Loss row 102: an injection into 1.16's {@code Feature.place(level, generator, random, origin, config)} of a feature (Repurposed Structures keeps lava
 * falls, lakes, jungle bushes and deltas out of its structures that way) moves to 1.17's {@code place(FeaturePlaceContext)}; a wrapper hands the mod's
 * handler the five values read from the context, the configuration cast to the handler's type.
 */
class FeaturePlace1165Test {
    private static final String FEATURE = "net/minecraft/world/level/levelgen/feature/Feature";
    private static final String SPRING = "net/minecraft/world/level/levelgen/feature/SpringFeature";
    private static final String CONFIG = "Lnet/minecraft/world/level/levelgen/feature/configurations/SpringConfiguration;";
    private static final String OLD = "(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Ljava/util/Random;"
            + "Lnet/minecraft/core/BlockPos;" + CONFIG + ")Z";
    private static final String NEW = "(Lnet/minecraft/world/level/levelgen/feature/FeaturePlaceContext;)Z";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";

    private static final HostIndex INDEX = new HostIndex() {
        public boolean hasClass(String owner) {
            return SPRING.equals(owner);
        }

        public List<String> allSupers(String owner) {
            return SPRING.equals(owner) ? List.of(FEATURE, "java/lang/Object") : List.of();
        }

        public Lookup methods(String owner, String name) {
            if (!SPRING.equals(owner)) return null;
            return "place".equals(name) ? new Lookup(List.of(NEW), List.of(NEW), true) : new Lookup(List.of(), List.of(), true);
        }

        public Boolean isStatic(String owner, String name, String desc) {
            return SPRING.equals(owner) ? Boolean.FALSE : null;
        }

        public Boolean hasField(String owner, String name) {
            return null;
        }
    };

    private static MethodNode handler(String selector) {
        String desc = OLD.substring(0, OLD.indexOf(')')) + CIR + ")V";
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "noLavaInStructures", desc, null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(selector)), "at", new ArrayList<>(List.of(at)), "cancellable", true));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxLocals = 7;
        return m;
    }

    private static void check(String selector) {
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/NoLavaFallsInStructuresMixin";
        MethodNode h = handler(selector);
        node.methods.add(h);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        assertTrue(InjectionRepair.run(node, List.of(SPRING), INDEX, Map.of(), counts), counts.notes.toString());
        MethodNode w = null;
        for (MethodNode m : node.methods) if (m.name.equals(h.name + "$mcc1201")) w = m;
        assertNotNull(w, "a wrapper of the 1.17 shape was added: " + counts.notes);
        assertEquals("(Lnet/minecraft/world/level/levelgen/feature/FeaturePlaceContext;" + CIR + ")V", w.desc);
        List<String> called = new ArrayList<>();
        boolean cast = false;
        for (AbstractInsnNode in : w.instructions) {
            if (in instanceof MethodInsnNode c) called.add(c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name);
            if (in instanceof TypeInsnNode t && t.getOpcode() == Opcodes.CHECKCAST) cast |= t.desc.equals(CONFIG.substring(1, CONFIG.length() - 1));
        }
        assertEquals(List.of("FeaturePlace1165.level", "FeaturePlace1165.chunkGenerator", "FeaturePlace1165.javaRandom", "FeaturePlace1165.origin",
                "FeaturePlace1165.config", "NoLavaFallsInStructuresMixin.noLavaInStructures"), called);
        assertTrue(cast, "the configuration is cast to the handler's type");
        List<?> methods = (List<?>) w.visibleAnnotations.get(0).values.get(1);
        assertEquals("place" + NEW, methods.get(0), "the injection moved to the wrapper and the 1.17 method");
    }

    @Test
    void aNameOnlySelectorFollowsToTheContextMethod() {
        check("place");
    }

    @Test
    void aFullSelectorFollowsToTheContextMethod() {
        check("place" + OLD);
    }
}
