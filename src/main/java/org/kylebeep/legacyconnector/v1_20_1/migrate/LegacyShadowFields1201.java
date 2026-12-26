package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import net.minecraft.core.Holder;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.storage.loot.functions.ExplorationMapFunction;

/**
 * Minecraft fields a 1.20.1 mod's mixin {@code @Shadow}s whose type changed by 1.21.1 ({@code $get$} rows of {@code mc-calls.tsv}): the mixin's reads
 * come here and get the old type.
 */
public final class LegacyShadowFields1201 {
    private LegacyShadowFields1201() {}

    private static final VarHandle DECORATION = decoration();

    private static VarHandle decoration() {
        try {
            return MethodHandles.privateLookupIn(ExplorationMapFunction.class, MethodHandles.lookup()).findVarHandle(ExplorationMapFunction.class, "mapDecoration", Holder.class);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("ExplorationMapFunction.mapDecoration", e);
        }
    }

    /** {@code ExplorationMapFunction.mapDecoration}: the marker as the old enum constant (a holder of it since 1.20.5). */
    @SuppressWarnings("unchecked")
    public static LegacyMapDecorationType mapDecoration(ExplorationMapFunction function) {
        return LegacyMapDecorationType.of((Holder<MapDecorationType>) DECORATION.get(function));
    }

    /** {@code ExplorationMapFunction.DEFAULT_DECORATION} as the old enum constant. */
    public static LegacyMapDecorationType defaultDecoration() {
        return LegacyMapDecorationType.of(ExplorationMapFunction.DEFAULT_DECORATION);
    }
}
