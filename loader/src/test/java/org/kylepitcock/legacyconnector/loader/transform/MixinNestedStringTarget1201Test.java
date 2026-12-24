package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.AnnotationNode;

/**
 * A mixin may name a nested game class in {@code targets} with dots only ({@code ...SkyLightSectionStorage.SkyDataLayerStorageMap}), which Mixin reads as
 * the binary name with {@code $}. The translation must read it the same way, or it drops the mixin as aimed at a class 1.21.1 lacks.
 */
class MixinNestedStringTarget1201Test {
    @Test
    void dottedNestedTargetReadsAsTheNestedClass() {
        AnnotationNode mixin = mixin("net.minecraft.world.level.lighting.SkyLightSectionStorage.SkyDataLayerStorageMap");
        assertEquals(1, Mixin1201.nestedStringTargets(mixin, new Mc1201Hierarchy()));
        assertEquals(List.of("net.minecraft.world.level.lighting.SkyLightSectionStorage$SkyDataLayerStorageMap"), mixin.values.get(1));
    }

    @Test
    void plainAndForeignTargetsStay() {
        AnnotationNode mixin = mixin("net.minecraft.world.level.lighting.SkyLightSectionStorage", "net.minecraft.world.level.lighting.NoSuchThing.Inner",
                "com.example.Outer.Inner");
        assertEquals(0, Mixin1201.nestedStringTargets(mixin, new Mc1201Hierarchy()));
        assertEquals(List.of("net.minecraft.world.level.lighting.SkyLightSectionStorage", "net.minecraft.world.level.lighting.NoSuchThing.Inner",
                "com.example.Outer.Inner"), mixin.values.get(1));
    }

    private static AnnotationNode mixin(String... targets) {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("targets", new ArrayList<>(List.of((Object[]) targets))));
        return a;
    }
}
