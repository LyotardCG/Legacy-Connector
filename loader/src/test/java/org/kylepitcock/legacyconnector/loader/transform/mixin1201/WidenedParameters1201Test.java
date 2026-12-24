package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A target whose parameters 1.21.1 widened to a supertype: an injector working on an inner call follows the overload ({@code ThrownPotion.applySplash(List, Entity)}
 * became {@code (Iterable, Entity)}); an {@code @Inject} that captures the parameter gets it converted back on entry ({@code getResultItem(RegistryAccess)}
 * became {@code (HolderLookup.Provider)}).
 */
class WidenedParameters1201Test {
    private static final String POTION = "net/minecraft/world/entity/projectile/ThrownPotion";
    private static final String SPLASH_NEW = "(Ljava/lang/Iterable;Lnet/minecraft/world/entity/Entity;)V";
    private static final String SPLASH_OLD = "(Ljava/util/List;Lnet/minecraft/world/entity/Entity;)V";
    private static final String RECIPE = "net/minecraft/world/item/crafting/ShapedRecipe";
    private static final String RESULT_NEW = "(Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;";
    private static final String RESULT_OLD = "(Lnet/minecraft/core/RegistryAccess;)Lnet/minecraft/world/item/ItemStack;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";

    private static HostIndex index(String host, String name, String declared) {
        return new HostIndex() {
            public boolean hasClass(String owner) { return host.equals(owner); }
            public Lookup methods(String owner, String n) {
                if (!host.equals(owner)) return null;
                return name.equals(n) ? new Lookup(List.of(declared), List.of(declared), true) : new Lookup(List.of(), List.of(), true);
            }
            public Boolean isStatic(String owner, String n, String d) { return Boolean.FALSE; }
            public Boolean hasField(String owner, String n) { return null; }
            public List<String> allSupers(String owner) {
                return switch (owner) {
                    case "java/util/List" -> List.of("java/util/Collection", "java/lang/Iterable", "java/lang/Object");
                    case "net/minecraft/core/RegistryAccess" -> List.of("net/minecraft/core/HolderLookup$Provider", "java/lang/Object");
                    default -> List.of("java/lang/Object");
                };
            }
        };
    }

    private static ClassNode mixin(MethodNode h) {
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/PotionMixin";
        node.methods.add(h);
        return node;
    }

    @Test
    void anInnerCallInjectorFollowsTheWidenedOverload() {
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "expand", "(D)D", null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "CONSTANT"));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/ModifyArg;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("applySplash" + SPLASH_OLD)), "at", at, "index", 0));
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        h.instructions.add(new VarInsnNode(Opcodes.DLOAD, 1));
        h.instructions.add(new InsnNode(Opcodes.DRETURN));
        h.maxLocals = 3;
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        InjectionRepair.run(mixin(h), List.of(POTION), index(POTION, "applySplash", SPLASH_NEW), Map.of(), counts);
        assertEquals("applySplash" + SPLASH_NEW, ((List<?>) a.values.get(1)).get(0));
    }

    @Test
    void anInjectThatCapturesTheRegistryAccessGetsItConvertedBack() {
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "result", "(Lnet/minecraft/core/RegistryAccess;" + CIR + ")V", null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("getResultItem" + RESULT_OLD)), "at", new ArrayList<>(List.of(at)), "cancellable", Boolean.TRUE));
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        h.instructions.add(new InsnNode(Opcodes.POP));
        h.instructions.add(new InsnNode(Opcodes.RETURN));
        h.maxLocals = 3;
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        InjectionRepair.run(mixin(h), List.of(RECIPE), index(RECIPE, "getResultItem", RESULT_NEW), Map.of(), counts);
        assertEquals("getResultItem" + RESULT_NEW, ((List<?>) a.values.get(1)).get(0));
        assertEquals("(Lnet/minecraft/core/HolderLookup$Provider;" + CIR + ")V", h.desc);
        assertTrue(h.instructions.getFirst().getNext() != null);
    }
}
