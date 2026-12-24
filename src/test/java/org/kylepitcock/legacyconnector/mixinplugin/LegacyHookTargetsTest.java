package org.kylepitcock.legacyconnector.mixinplugin;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Put-backs that differ from 1.21.1 take the 1.20.1 path only when a translated mixin hooks them: without one (a pack with no such mod) the answer
 * is no and 1.21.1's behaviour stays; with one, by exact selector, bare name, owner-qualified selector or overwrite, it is yes.
 */
class LegacyHookTargetsTest {
    private static final String FIVE = "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;I)Ljava/util/List;";

    private static ClassNode mixin(String annotation, String handlerName, String handlerDesc, String... selectors) {
        ClassNode n = new ClassNode();
        n.name = "mod/mixin/SomeMixin";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, handlerName, handlerDesc, null, null);
        AnnotationNode a = new AnnotationNode(annotation);
        if (selectors.length > 0) a.values = new ArrayList<>(List.of("method", List.of(selectors)));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        return n;
    }

    @Test
    void noTranslatedMixinKeepsTheModernPath() {
        assertFalse(LegacyHookTargets.hooked("test/NoHooks", "onSheared", FIVE));
        // a mixin on another method of the class does not count
        LegacyHookTargets.record("test/Other", mixin("Lorg/spongepowered/asm/mixin/injection/Inject;", "h", "()V", "tick()V"));
        assertFalse(LegacyHookTargets.hooked("test/Other", "onSheared", FIVE));
    }

    @Test
    void exactBareQualifiedAndOverwriteSelectorsCount() {
        LegacyHookTargets.record("test/Exact", mixin("Lorg/spongepowered/asm/mixin/injection/Inject;", "h", "()V", "onSheared" + FIVE));
        assertTrue(LegacyHookTargets.hooked("test/Exact", "onSheared", FIVE));
        LegacyHookTargets.record("test/Bare", mixin("Lorg/spongepowered/asm/mixin/injection/ModifyConstant;", "h", "(I)I", "onSheared"));
        assertTrue(LegacyHookTargets.hooked("test/Bare", "onSheared", FIVE));
        LegacyHookTargets.record("test/Qualified", mixin("Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;", "h", "()V",
                "Ltest/Qualified;onSheared" + FIVE));
        assertTrue(LegacyHookTargets.hooked("test/Qualified", "onSheared", FIVE));
        LegacyHookTargets.record("test/Overwrite", mixin("Lorg/spongepowered/asm/mixin/Overwrite;", "onSheared", FIVE));
        assertTrue(LegacyHookTargets.hooked("test/Overwrite", "onSheared", FIVE));
        assertFalse(LegacyHookTargets.hooked("test/Exact", "onSheared", "()V"));
    }

    /**
     * A put-back on another mod's class (JEI's fluid helper) is not applied at all in a pack where no translated mixin hooks the method it
     * restores: JEI's class stays as JEI built it. Once one hooks it, the put-back is kept. Put-backs not in the list are always kept.
     */
    @Test
    void putBackOnAnotherModsClassIsDroppedUntilHooked() throws Exception {
        String jei = "org.kylepitcock.legacyconnector.mixin.JeiFluidHelperTooltipLegacy1201Mixin";
        String[] target = LegacyHookTargets.ONLY_WHEN_HOOKED.get(jei);
        assertTrue(target != null && LegacyHookTargets.watched(target[0]), "the JEI put-back is listed and its class watched");
        assertFalse(LegacyHookTargets.keep(jei), "no translated mixin hooks JEI's old method: the put-back is not applied");
        assertTrue(LegacyHookTargets.keep("org.kylepitcock.legacyconnector.mixin.SheepShearedLegacy1201Mixin"));
        // a translated mixin on another method of the class does not count
        LegacyHookTargets.record(target[0], mixin("Lorg/spongepowered/asm/mixin/injection/Inject;", "h", "()V", "getTooltip(Ljava/util/List;)V"));
        assertFalse(LegacyHookTargets.keep(jei));
        LegacyHookTargets.record(target[0], mixin("Lorg/spongepowered/asm/mixin/injection/Inject;", "h", "()V", target[1] + target[2]));
        assertTrue(LegacyHookTargets.keep(jei), "a translated mixin hooks the old method: the put-back is applied");
        // every listed put-back is a mixin of the layer's config
        String config = new String(LegacyHookTargetsTest.class.getResourceAsStream("/legacyconnector.mixins.json").readAllBytes(),
                java.nio.charset.StandardCharsets.UTF_8);
        for (String name : LegacyHookTargets.ONLY_WHEN_HOOKED.keySet())
            assertTrue(config.contains("\"" + name.substring("org.kylepitcock.legacyconnector.mixin.".length()) + "\""), name + " in legacyconnector.mixins.json");
    }

    /**
     * The zip pack's put-back reads ({@code FilePackResourcesLegacy1201Mixin}) serve 1.16-1.18 and 1.19 mods: a hook of one listing shape lists
     * through that shape only (a 1.18 library's listing quirks stay its own), a hook of the reads alone lists through 1.19's, no hook keeps 1.21.1's.
     */
    @Test
    void zipPackReadsFollowTheHookedListingShape() throws Exception {
        String owner = "net/minecraft/server/packs/FilePackResources";
        String depth = "(Lnet/minecraft/server/packs/PackType;Ljava/lang/String;Ljava/lang/String;ILjava/util/function/Predicate;)Ljava/util/Collection;";
        java.lang.reflect.Method set = Class.forName("org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyPackReads1201")
                .getDeclaredMethod("set", Boolean.class);
        set.setAccessible(true);
        Class<?> reads = set.getDeclaringClass();
        try {
            set.invoke(null, (Boolean) null);
            assertTrue(LegacyHookTargets.watched(owner));
            assertFalse((Boolean) reads.getMethod("hooked").invoke(null));
            LegacyHookTargets.record(owner, mixin("Lorg/spongepowered/asm/mixin/injection/Inject;", "h", "()V", "getResources" + depth));
            set.invoke(null, (Boolean) null);
            assertTrue((Boolean) reads.getMethod("hooked").invoke(null));
            assertTrue((Boolean) reads.getMethod("depthListingHooked").invoke(null));
            assertFalse((Boolean) reads.getMethod("locationListingHooked").invoke(null));
        } finally {
            set.invoke(null, (Boolean) null);
        }
    }

    @Test
    void onlyThePutBackClassesAreRead() {
        assertTrue(LegacyHookTargets.watched("net/minecraft/world/entity/animal/Sheep"));
        assertFalse(LegacyHookTargets.watched("net/minecraft/world/entity/animal/Cow"));
    }
}
