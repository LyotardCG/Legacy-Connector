package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** Hooks into another translated mod's class, at calls whose translation is a static helper of the layer (the real rewrite tables). */
class ModTargetCalls1201Test implements Opcodes {
    private static final String INJECTION = "Lorg/spongepowered/asm/mixin/injection/";
    private static final String REGISTER = "Lnet/neoforged/neoforge/registries/DeferredRegister;";
    private static final String HOLDER = "Lnet/neoforged/neoforge/registries/DeferredHolder;";
    private static final String OLD = REGISTER + "register(Ljava/lang/String;Ljava/util/function/Supplier;)" + HOLDER;
    private static final String NEW = "Llegacyconnector/v1_20_1/ForgeApi1201;drRegister(" + REGISTER + "Ljava/lang/String;Ljava/util/function/Supplier;)" + HOLDER;
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String TAG = "Lnet/minecraft/nbt/CompoundTag;";

    /** An add-on renames the item its parent mod registers fifth, and registers its own under the old name. */
    @Test
    void anArgumentStandsOnePlaceFurtherInTheHelper() {
        AnnotationNode byIndex = hook("(Ljava/lang/String;)Ljava/lang/String;", INJECTION + "ModifyArg;", OLD, "index", 0);
        assertEquals(1, run("parent/ModItems", byIndex));
        assertEquals(NEW, target(byIndex));
        assertEquals(1, value(byIndex, "index"));
        AnnotationNode byType = hook("(Ljava/util/function/Supplier;)Ljava/util/function/Supplier;", INJECTION + "ModifyArg;", OLD);
        assertEquals(1, run("parent/ModItems", byType));
        assertEquals(2, value(byType, "index"));
    }

    @Test
    void aWrapperTakesTheSameOperands() {
        AnnotationNode wrap = hook("(" + REGISTER + "Ljava/lang/String;Ljava/util/function/Supplier;Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;)" + HOLDER,
                "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;", OLD);
        assertEquals(1, run("parent/ModItems", wrap));
        assertEquals(NEW, target(wrap));
        // the call of a game method, by the table of Minecraft's own changes
        AnnotationNode redirect = hook("(" + STACK + ")" + TAG, INJECTION + "Redirect;", STACK + "getTag()" + TAG);
        assertEquals(1, run("parent/ModItems", redirect));
        assertEquals("Lorg/kylebeep/legacyconnector/v1_20_1/migrate/ItemStackNbt;getTag(" + STACK + ")" + TAG, target(redirect));
    }

    @Test
    void whatTheTranslationLeavesAloneStays() {
        // a natively installed mod, or a class of the game: not translated
        for (String into : List.of("installed/ModItems", "net/minecraft/world/item/ItemStack")) {
            AnnotationNode a = hook("(Ljava/lang/String;)Ljava/lang/String;", INJECTION + "ModifyArg;", OLD, "index", 0);
            assertEquals(0, run(into, a), into);
            assertEquals(OLD, target(a));
            assertEquals(0, value(a, "index"));
        }
        // a call 1.21.1 still has
        String grow = STACK + "grow(I)V";
        AnnotationNode kept = hook("(" + STACK + "I)V", INJECTION + "Redirect;", grow);
        assertEquals(0, run("parent/ModItems", kept));
        assertEquals(grow, target(kept));
    }

    private ClassNode mixin;

    private AnnotationNode hook(String desc, String injector, String target, Object... more) {
        MethodNode m = new MethodNode(ACC_PRIVATE | ACC_STATIC, "hook", desc, null, null);
        AnnotationNode at = new AnnotationNode(INJECTION + "At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", target));
        AnnotationNode a = new AnnotationNode(injector);
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of("<clinit>")), "at", injector.contains("mixinextras") ? new ArrayList<Object>(List.of(at)) : at));
        a.values.addAll(List.of(more));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        mixin = new ClassNode();
        mixin.name = "addon/HookMixin";
        mixin.superName = "java/lang/Object";
        mixin.methods.add(m);
        return a;
    }

    private int run(String into, AnnotationNode injector) {
        AnnotationNode a = new AnnotationNode(Mixin1201.MIXIN);
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(into)))));
        mixin.invisibleAnnotations = new ArrayList<>(List.of(a));
        ClassInfo helpers = new ClassInfo("legacyconnector/v1_20_1/ForgeApi1201", "java/lang/Object", List.of(), ACC_PUBLIC);
        helpers.methods.put(NEW.substring(NEW.indexOf(';') + 1), ACC_PUBLIC | ACC_STATIC);
        return ModTargetCalls1201.apply(mixin, new Mc1201Hierarchy(), "parent/ModItems"::equals, Mc1201Tables.get(), ForgeApiRewrites1201.table(),
                new ShimIndex(Map.of(helpers.name, helpers)), new ArrayList<>());
    }

    private static String target(AnnotationNode injector) {
        Object at = value(injector, "at");
        return (String) value((AnnotationNode) (at instanceof List<?> l ? l.get(0) : at), "target");
    }

    private static Object value(AnnotationNode a, String key) {
        int i = a.values.indexOf(key);
        return i < 0 ? null : a.values.get(i + 1);
    }
}
