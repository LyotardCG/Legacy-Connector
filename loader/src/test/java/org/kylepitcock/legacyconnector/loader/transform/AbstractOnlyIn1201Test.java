package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * {@code @OnlyIn(CLIENT)} on an abstract method: dropped (so a method reference to it still links on a server) unless the signature names a client-only
 * class, which reflection on the server would then load.
 */
class AbstractOnlyIn1201Test implements Opcodes {
    private static final String ONLY_IN = "Lnet/neoforged/api/distmarker/OnlyIn;";

    private static MethodNode abstractClientMethod(String name, String desc) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, name, desc, null, null);
        AnnotationNode a = new AnnotationNode(ONLY_IN);
        a.values = new ArrayList<>(List.of("value", new String[] {"Lnet/neoforged/api/distmarker/Dist;", "CLIENT"}));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        return m;
    }

    private static boolean marked(MethodNode m) {
        return m.visibleAnnotations != null && m.visibleAnnotations.stream().anyMatch(a -> a.desc.equals(ONLY_IN));
    }

    @Test
    void theMarkerGoesUnlessTheSignatureNamesAClientClass() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT | ACC_INTERFACE;
        n.name = "test/Renderable";
        n.superName = "java/lang/Object";
        MethodNode setup = abstractClientMethod("onClientSetup", "(Lnet/neoforged/fml/event/lifecycle/FMLClientSetupEvent;)V");
        MethodNode layer = abstractClientMethod("constructLayerDefinition", "()Lnet/minecraft/client/model/geom/builders/LayerDefinition;");
        MethodNode pose = abstractClientMethod("render", "(Lcom/mojang/blaze3d/vertex/PoseStack;)V");
        n.methods.addAll(List.of(setup, layer, pose));
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h);
        assertEquals(false, marked(setup));
        assertTrue(marked(layer));
        assertTrue(marked(pose));
    }

    @Test
    void exceptionTypesCount() {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "x", "()V", null, new String[] {"net/minecraft/client/SomeClientException"});
        assertTrue(Mc1201Migration.namesClientClass(m));
        assertEquals(false, Mc1201Migration.namesClientClass(new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "y", "(Lnet/minecraft/world/item/ItemStack;)V", null, null)));
    }
}
