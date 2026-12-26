package org.kylebeep.legacyconnector.compat.unidict;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

class UniDictIeIntegrationCompatTest {
    @Test
    void onlySkipsTheLegacyIeRecipeListIntegrationWhenNativeIeReplacesIt() {
        assertTrue(UniDictIeIntegrationCompat.shouldSkip("wanion.unidict.integration.IEIntegration", true));
        assertFalse(UniDictIeIntegrationCompat.shouldSkip("wanion.unidict.integration.IEIntegration", false));
        assertFalse(UniDictIeIntegrationCompat.shouldSkip("wanion.unidict.integration.MekanismIntegration", true));
    }

    @Test
    void skipsOnlyTheMissingLegacyIeVillagerReflectionBranch() {
        assertTrue(UniDictIeIntegrationCompat.shouldTreatLegacyIeAsUnavailable("immersiveengineering", true));
        assertFalse(UniDictIeIntegrationCompat.shouldTreatLegacyIeAsUnavailable("immersiveengineering", false));
        assertFalse(UniDictIeIntegrationCompat.shouldTreatLegacyIeAsUnavailable("railcraft", true));
    }

    @Test
    void preservesOtherUniDictModuleRegistrations() {
        var manager = new Manager();
        assertTrue(UniDictIeIntegrationCompat.addIntegration(manager, OtherIntegration.class, true));
        assertTrue(manager.integrations.contains(OtherIntegration.class));
    }

    /** Which class of UniDict 3.0.x has each hooked method: a redirect on another class is skipped without a word (require = 0). */
    @Test
    void eachHookSitsOnTheClassThatHasTheMethod() throws Exception {
        assertTrue(hooks("UniDictIeIntegrationGuardMixin").equals(List.of("wanion.unidict.integration.IntegrationModule init()V")));
        assertTrue(hooks("UniDictVillagerTradeGuardMixin")
                .equals(List.of("wanion.unidict.integration.VillagerIntegration prepareReflectionFromMods()V")));
    }

    private static List<String> hooks(String mixin) throws Exception {
        var node = new ClassNode();
        String name = "org/kylebeep/legacyconnector/mixin/compat/" + mixin + ".class";
        try (var in = UniDictIeIntegrationCompatTest.class.getClassLoader().getResourceAsStream(name)) {
            new ClassReader(in).accept(node, ClassReader.SKIP_CODE);
        }
        String target = (String) value(node.invisibleAnnotations.stream().filter(a -> a.desc.endsWith("/Mixin;")).findFirst().orElseThrow(), "targets")
                .get(0);
        List<String> out = new ArrayList<>();
        for (var method : node.methods) {
            if (method.visibleAnnotations == null) continue;
            for (var a : method.visibleAnnotations) {
                if (a.desc.endsWith("/Redirect;")) out.add(target + " " + value(a, "method").get(0));
            }
        }
        return out;
    }

    private static List<?> value(AnnotationNode annotation, String key) {
        return (List<?>) annotation.values.get(annotation.values.indexOf(key) + 1);
    }

    public static final class Manager {
        private final Set<Class<?>> integrations = new HashSet<>();

        public boolean add(Class<?> integration) {
            return integrations.add(integration);
        }
    }

    static final class OtherIntegration {}
}
