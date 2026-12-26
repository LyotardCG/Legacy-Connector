package org.kylebeep.legacyconnector.mixinplugin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.flags.Flags;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The mixins that call 1.14.4 renderer parts sit in the render method of every entity. They are off without a mod of those versions, and each of their
 * places is in the 1.21.1 method exactly once (they are optional injectors: a wrong place would be skipped without an error).
 */
class RendererPartMixins1144Test {
    private static final String ENTITY = "net/minecraft/client/renderer/entity/EntityRenderer", LIVING = "net/minecraft/client/renderer/entity/LivingEntityRenderer";
    private static final String REST = "FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    private static MethodNode render(String owner, String entity) throws Exception {
        try (var in = RendererPartMixins1144Test.class.getClassLoader().getResourceAsStream(owner + ".class")) {
            assertNotNull(in, owner);
            ClassNode n = new ClassNode();
            new ClassReader(in).accept(n, 0);
            return n.methods.stream().filter(m -> m.name.equals("render") && m.desc.equals("(L" + entity + ";" + REST)).findFirst().orElseThrow();
        }
    }

    private static long calls(MethodNode m, String owner, String name, String desc) {
        return Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode c && c.owner.equals(owner) && c.name.equals(name)
                && (desc == null || c.desc.equals(desc))).count();
    }

    @Test
    void theModelAndTheLayersAreEachDrawnInOnePlace() throws Exception {
        MethodNode m = render(LIVING, "net/minecraft/world/entity/LivingEntity");
        assertEquals(1, calls(m, "net/minecraft/client/model/EntityModel", "setupAnim", "(Lnet/minecraft/world/entity/Entity;FFFFF)V"));
        assertEquals(1, calls(m, "net/minecraft/client/model/EntityModel", "renderToBuffer",
                "(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"));
        assertEquals(1, calls(m, "java/util/List", "iterator", "()Ljava/util/Iterator;"), "the layer loop is the only loop over a list");
        assertEquals(1, m.localVariables.stream().filter(v -> v.desc.equals("Lnet/minecraft/client/renderer/RenderType;")).count(), "@Local RenderType is one variable");
    }

    @Test
    void thePartialTicksAreTheSecondFloatParameter() throws Exception {
        MethodNode m = render(LIVING, "net/minecraft/world/entity/LivingEntity");
        // getAttackAnim(entity, partialTicks) reads it: slot 3 (this, entity, yaw, partialTicks)
        for (var i : m.instructions.toArray()) {
            if (i instanceof MethodInsnNode c && c.name.equals("getAttackAnim")) {
                assertEquals(3, ((org.objectweb.asm.tree.VarInsnNode) c.getPrevious()).var);
                return;
            }
        }
        throw new AssertionError("no getAttackAnim call");
    }

    @Test
    void theNameIsAskedForAndDrawnInOnePlace() throws Exception {
        MethodNode m = render(ENTITY, "net/minecraft/world/entity/Entity");
        assertEquals(1, calls(m, ENTITY, "shouldShowName", "(Lnet/minecraft/world/entity/Entity;)Z"));
        assertEquals(1, calls(m, ENTITY, "renderNameTag", "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/network/chat/Component;"
                + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IF)V"));
        assertEquals(Type.VOID_TYPE, Type.getReturnType(m.desc));
    }

    @Test
    void theyApplyOnlyWithAModOfTheirVersions() {
        String key = LegacyMixinPlugin.SOURCES_PROPERTY, before = System.getProperty(key);
        assertEquals(Flags.FORGE1201_SOURCES.property(), key);
        try {
            for (String mixin : List.of("LivingRenderParts1144Mixin", "EntityNameParts1144Mixin")) {
                System.clearProperty(key);
                assertTrue(LegacyMixinPlugin.sourceMissing(mixin));
                System.setProperty(key, "quark=1.16.5,jei=1.18.2");
                assertTrue(LegacyMixinPlugin.sourceMissing(mixin));
                System.setProperty(key, "quark=1.16.5,botania=1.14.4");
                assertFalse(LegacyMixinPlugin.sourceMissing(mixin));
                System.setProperty(key, "rats=1.13.2");
                assertFalse(LegacyMixinPlugin.sourceMissing(mixin));
            }
            System.clearProperty(key);
            assertFalse(LegacyMixinPlugin.sourceMissing("LivingRenderLayerGuardMixin"), "no gate");
        } finally {
            if (before == null) System.clearProperty(key); else System.setProperty(key, before);
        }
    }
}
