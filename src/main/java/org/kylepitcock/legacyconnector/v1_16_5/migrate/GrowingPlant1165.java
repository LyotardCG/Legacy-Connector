package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.core.degraded.Ledgers;

/**
 * 1.16's {@code GrowingPlantBlock.canAttachToBlock(Block)} (forward stage A1): 1.17 made it {@code canAttachTo(BlockState)}, which 1.21.1's
 * {@code canSurvive} asks. A legacy override gets the new method as a bridge (mc-bridges.tsv, {@link #block}); a legacy call of the old method asks
 * the new one, so it lands in the same override, or in the game's answer for the vanilla plant it extends (kelp refuses magma blocks, as 1.16's
 * KelpBlock did). A super call answers what the Minecraft class above the caller answers.
 */
public final class GrowingPlant1165 {
    private GrowingPlant1165() {}

    private static final MethodType CAN_ATTACH = MethodType.methodType(boolean.class, BlockState.class);

    /** The bridge's argument: the block of the state 1.21.1 hands over. */
    public static Block block(BlockState state) {
        return state == null ? null : state.getBlock();
    }

    /** {@code plant.canAttachToBlock(block)}: the plant's own answer for the block's default state. */
    public static boolean canAttachToBlock(GrowingPlantBlock plant, Block block) {
        if (block == null) return false;
        try {
            return (boolean) VIRTUAL.invokeExact(plant, block.defaultBlockState());
        } catch (Throwable t) {
            Ledgers.swallowed("GrowingPlant1165.canAttachToBlock", plant, t);
            return true;
        }
    }

    /** {@code super.canAttachToBlock(block)}: the answer of the first Minecraft class above the caller (1.16's default was {@code true}). */
    public static boolean baseCanAttachToBlock(GrowingPlantBlock plant, Block block) {
        if (block == null) return false;
        try {
            MethodHandle base = BASE.get(plant.getClass());
            return base == null || (boolean) base.invokeExact(plant, block.defaultBlockState());
        } catch (Throwable t) {
            Ledgers.swallowed("GrowingPlant1165.baseCanAttachToBlock", plant, t);
            return true;
        }
    }

    private static final MethodHandle VIRTUAL = virtual();

    private static MethodHandle virtual() {
        try {
            GrowingPlant1165.class.getModule().addReads(GrowingPlantBlock.class.getModule());
            return MethodHandles.privateLookupIn(GrowingPlantBlock.class, MethodHandles.lookup())
                    .findVirtual(GrowingPlantBlock.class, "canAttachTo", CAN_ATTACH)
                    .asType(MethodType.methodType(boolean.class, GrowingPlantBlock.class, BlockState.class));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("GrowingPlantBlock.canAttachTo(BlockState)", e);
        }
    }

    /** Per legacy class: canAttachTo of the nearest Minecraft class above it, called non-virtually (null: none found). */
    private static final ClassValue<MethodHandle> BASE = new ClassValue<>() {
        @Override
        protected MethodHandle computeValue(Class<?> type) {
            Class<?> game = type;
            while (game != null && !game.getName().startsWith("net.minecraft.")) game = game.getSuperclass();
            if (game == null || !GrowingPlantBlock.class.isAssignableFrom(game)) return null;
            try {
                GrowingPlant1165.class.getModule().addReads(game.getModule());
                return MethodHandles.privateLookupIn(game, MethodHandles.lookup()).findSpecial(game, "canAttachTo", CAN_ATTACH, game)
                        .asType(MethodType.methodType(boolean.class, GrowingPlantBlock.class, BlockState.class));
            } catch (ReflectiveOperationException e) {
                Ledgers.swallowed("GrowingPlant1165.base", type, e);
                return null;
            }
        }
    };
}
