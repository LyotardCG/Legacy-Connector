package org.kylebeep.legacyconnector.v1_19_2.migrate;

import com.google.common.collect.ImmutableSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.minecraft.advancements.critereon.MobEffectsPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.DataItem;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Vanilla calls of 1.14 to 1.19.2 mods whose method or parameters 1.19.3 to 1.21.1 changed ({@code forward/1.19.2/mc-calls.tsv}). */
public final class RemovedCalls1192 {
    private RemovedCalls1192() {}

    /** {@code Mth.cube(x)}. */
    public static float cube(float x) {
        return x * x * x;
    }

    /**
     * {@code new ClientboundSetEntityDataPacket(id, data, all)}: every value of the entity ({@code all}, as for a client that starts to see it) or the ones
     * that changed. Either way the values count as sent. 1.21.1 takes the values themselves.
     */
    public static ClientboundSetEntityDataPacket entityDataPacket(int id, SynchedEntityData data, boolean all) {
        List<DataValue<?>> changed = data.packDirty();
        List<DataValue<?>> values = new ArrayList<>();
        if (all) for (DataItem<?> item : data.itemsById) if (item != null) values.add(item.value());
        if (!all && changed != null) values.addAll(changed);
        return new ClientboundSetEntityDataPacket(id, values);
    }

    /** {@code MobEffectsPredicate.effects()}: one without a condition, which {@code and(effect)} adds to. */
    public static MobEffectsPredicate effects() {
        return new MobEffectsPredicate(Map.of());
    }

    /** {@code WorldGenSettings.levels()}: the levels of the world's dimensions, the ones mods added among them. */
    public static ImmutableSet<ResourceKey<Level>> levels(WorldGenSettings settings) {
        return RegistryOps1192.dimensions(settings).registryKeySet().stream().map(Registries::levelStemToLevel).collect(ImmutableSet.toImmutableSet());
    }

    /** What {@code BlockCollisions} answered before it took the way to make its results: the shapes. */
    public static BiFunction<BlockPos.MutableBlockPos, VoxelShape, VoxelShape> shapes() {
        return (pos, shape) -> shape;
    }

    /** {@code LongJumpToPreferredBlock}'s test of a landing spot: of the block state's position alone up to 1.19.2, with the jumping mob since. */
    public static <E> BiPredicate<E, BlockPos> landing(Predicate<BlockPos> test) {
        return (mob, pos) -> test.test(pos);
    }
}
