package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_20_1.ObjectHolders1201;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/** A 1.18.2 object holder names no registry: its field type picks one, Forge 40's worldgen types included (Cyclops' foliage placer holder). */
class ObjectHolderTypes1182Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        Worldgen1192Test.bootstrap();
    }

    @Test
    void worldgenTypesFindTheirRegistry() {
        assertSame(BuiltInRegistries.FOLIAGE_PLACER_TYPE, ObjectHolders1201.registryForType(FoliagePlacerType.class));
        assertSame(BuiltInRegistries.TREE_DECORATOR_TYPE, ObjectHolders1201.registryForType(TreeDecoratorType.class));
        assertSame(BuiltInRegistries.BLOCK, ObjectHolders1201.registryForType(net.minecraft.world.level.block.Block.class));
        assertNull(ObjectHolders1201.registryForType(String.class));
    }
}
