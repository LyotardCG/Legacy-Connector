package org.kylebeep.legacyconnector.v1_15_2.world;

import java.util.function.BiFunction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyDimension1152;
import org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyDimensionType1152;

/** Forge 28-31's {@code ModDimension}: the registered factory of a mod's dimensions ({@link ModDimensions1152} asks it). */
public abstract class LegacyModDimension1152 {
    public abstract BiFunction<Level, LegacyDimensionType1152, ? extends LegacyDimension1152> getFactory();

    public void write(FriendlyByteBuf buffer, boolean network) {}

    public void read(FriendlyByteBuf buffer, boolean network) {}
}
