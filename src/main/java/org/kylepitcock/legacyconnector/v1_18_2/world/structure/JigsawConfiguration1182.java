package org.kylepitcock.legacyconnector.v1_18_2.world.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

/**
 * Minecraft 1.18.2's {@code JigsawConfiguration} (start pool and depth of a jigsaw structure; 1.19 moved both into {@code JigsawStructure}). A class,
 * not a record, as in 1.18.2: mods extend it.
 */
public class JigsawConfiguration1182 implements FeatureConfiguration {
    public static final Codec<JigsawConfiguration1182> CODEC = RecordCodecBuilder.create(i -> i.group(
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(JigsawConfiguration1182::startPool),
            Codec.intRange(0, 7).fieldOf("size").forGetter(JigsawConfiguration1182::maxDepth)
    ).apply(i, JigsawConfiguration1182::new));

    private final Holder<StructureTemplatePool> startPool;
    private final int maxDepth;

    public JigsawConfiguration1182(Holder<StructureTemplatePool> startPool, int maxDepth) {
        this.startPool = startPool;
        this.maxDepth = maxDepth;
    }

    public int maxDepth() {
        return maxDepth;
    }

    public Holder<StructureTemplatePool> startPool() {
        return startPool;
    }
}
