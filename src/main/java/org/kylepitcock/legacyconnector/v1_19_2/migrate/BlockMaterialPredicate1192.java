package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.function.Predicate;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Minecraft 1.19.2's {@code BlockMaterialPredicate} (1.16 {@code BlockMaterialMatcher}; removed with materials in 1.20): matches the states whose
 * block was made from the material. Stage C renames the class to this one (forward/1.19.2/mc-classes.tsv); mods use it in block patterns.
 */
public final class BlockMaterialPredicate1192 implements Predicate<BlockState> {
    private final LegacyMaterial1192 material;

    private BlockMaterialPredicate1192(LegacyMaterial1192 material) {
        this.material = material;
    }

    public static BlockMaterialPredicate1192 forMaterial(LegacyMaterial1192 material) {
        return new BlockMaterialPredicate1192(material);
    }

    @Override
    public boolean test(BlockState state) {
        return state != null && Materials1192.getMaterial(state) == material;
    }
}
