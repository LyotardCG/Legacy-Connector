package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.InjectionRepair;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** The brightness and the tile size of the old menu dirt, which mods of 1.16.5 to 1.19.2 change as constants of the game's methods: asked of the layer's now. */
class MenuDirtConstants1192Test {
    private static final String SCREEN = "net/minecraft/client/gui/screens/Screen", LIST = "net/minecraft/client/gui/components/AbstractSelectionList";
    private static final String RENDER = "render(Lcom/mojang/blaze3d/vertex/PoseStack;IIF)V", DIRT = "renderDirtBackground(I)V";
    private static final String NOW = "legacyconnector$dirt()Lorg/kylebeep/legacyconnector/v1_20_1/migrate/MenuDirt1192;";

    private static AnnotationNode hook(String target, String method, String key, Object constant, String handler) {
        AnnotationNode k = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Constant;");
        k.values = new ArrayList<>(List.of(key, constant));
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/ModifyConstant;");
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(method)), "constant", new ArrayList<>(List.of(k)),
                "slice", new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Slice;")))));
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "value", handler, null, null);
        boolean decimal = handler.endsWith("F");
        h.instructions.add(new VarInsnNode(decimal ? Opcodes.FLOAD : Opcodes.ILOAD, 1));
        h.instructions.add(new InsnNode(decimal ? Opcodes.FRETURN : Opcodes.IRETURN));
        h.maxLocals = 4;
        h.maxStack = 1;
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/Dirt";
        node.methods.add(h);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        counts.source = "1.19.2";
        InjectionRepair.run(node, List.of(target), new McHostIndex1201(new Mc1201Hierarchy()), Map.of(), counts);
        assertEquals(0, counts.dropped, counts.notes.toString());
        assertTrue(node.methods.contains(h));
        return a;
    }

    private static void moves(String target, String method, String key, Object constant, String handler) {
        AnnotationNode a = hook(target, method, key, constant, handler);
        assertEquals(List.of(NOW), a.values.get(1));
        assertFalse(a.values.contains("slice"), "the places it named are not in the new method");
    }

    @Test
    void theNumbersOfTheDirtAreAskedOfTheLayer() {
        moves(SCREEN, DIRT, "intValue", 64, "(I)I");
        moves(SCREEN, DIRT, "floatValue", 32.0F, "(F)F");
        moves(LIST, RENDER, "intValue", 32, "(I)I");
        moves(LIST, RENDER, "intValue", 64, "(I)I");
        moves(LIST, "L" + LIST + ";" + RENDER, "floatValue", 32.0F, "(F)F");
    }

    @Test
    void anotherConstantOrAHookThatTakesMoreStaysWithTheMethod() {
        assertFalse(hook(LIST, RENDER, "intValue", 7, "(I)I").values.contains(new ArrayList<>(List.of(NOW))));
        assertFalse(hook(SCREEN, DIRT, "intValue", 32, "(I)I").values.contains(new ArrayList<>(List.of(NOW))), "the screen's dirt has no colour 32");
    }
}
