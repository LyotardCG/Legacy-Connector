package org.kylebeep.legacyconnector.mixin.compat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.selectors.ElementNode;
import org.spongepowered.asm.mixin.injection.selectors.MemberMatcher;

/** The mixin names its target by descriptor (a lambda of the Fabric API's listener class). */
class FabricTagsLoadedOnceMixinTest {
    @Test
    void itFindsTheListenerOfTheTagsEventOnly() throws Exception {
        Inject inject = null;
        for (var m : FabricTagsLoadedOnceMixin.class.getDeclaredMethods()) if (m.isAnnotationPresent(Inject.class)) inject = m.getAnnotation(Inject.class);
        MemberMatcher matcher = MemberMatcher.parse(inject.method()[0], null);
        matcher.validate();
        assertTrue(finds(matcher, "lambda$onInitialize$4", "(Lnet/neoforged/neoforge/event/TagsUpdatedEvent;)V"));
        assertFalse(finds(matcher, "lambda$onInitialize$5", "(Lnet/neoforged/neoforge/event/level/ChunkEvent$Load;)V"));
    }

    private static boolean finds(MemberMatcher matcher, String name, String desc) {
        ClassNode owner = new ClassNode();
        owner.name = "x/Impl";
        return matcher.match(ElementNode.of(owner, new MethodNode(Opcodes.ACC_STATIC, name, desc, null, null))).isMatch();
    }
}
