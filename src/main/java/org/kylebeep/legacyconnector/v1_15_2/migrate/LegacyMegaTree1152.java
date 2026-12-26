package org.kylebeep.legacyconnector.v1_15_2.migrate;

/** 1.15's {@code MegaTreeConfiguration} (MCP {@code HugeTreeFeatureConfig}): two by two trunks; {@link TreeParts1152.Shape} gives it the shape of the feature that grows it. */
public class LegacyMegaTree1152 extends LegacySmallTree1152 {
    public final int heightInterval;
    public final int crownHeight;

    LegacyMegaTree1152(LegacyMegaTreeBuilder1152 b) {
        super(b);
        heightInterval = b.heightInterval;
        crownHeight = b.crownHeight;
    }
}
