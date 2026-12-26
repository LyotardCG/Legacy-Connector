package org.kylebeep.legacyconnector.v1_17_1.world;

import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.levelgen.feature.DiskFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.DiskConfiguration;

/**
 * {@code Feature.DISK} up to 1.18.2 ({@code legacyconnector:disk_1182}): it places nothing where its origin is not in water (1.18.2
 * {@code DiskReplaceFeature.place}, 1.16.5 {@code SphereReplaceFeature.place}). 1.19 took the check out of the feature and put it into the placement of the
 * game's own disks; a mod's placement never had one, so its ore and mud disks came out on dry land.
 */
public final class DiskReplaceFeature1182 extends DiskFeature {
    public static final DiskReplaceFeature1182 INSTANCE = new DiskReplaceFeature1182();

    private DiskReplaceFeature1182() {
        super(DiskConfiguration.CODEC);
    }

    /** A read of {@code Feature.DISK}. */
    public static Feature<DiskConfiguration> field(String name) {
        return INSTANCE;
    }

    @Override
    public boolean place(FeaturePlaceContext<DiskConfiguration> context) {
        return context.level().getFluidState(context.origin()).is(FluidTags.WATER) && super.place(context);
    }
}
