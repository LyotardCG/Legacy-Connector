package org.kylebeep.legacyconnector.v1_15_2.migrate;

import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.WallSide;

/**
 * Walls before 1.16: a wall's four sides were the booleans fences have; since 1.16 each is none, low or tall. A state that has no such boolean but has the
 * wall side answers and takes the boolean through it (true: low). Every other property goes straight to the state.
 */
public final class Walls1152 {
    private Walls1152() {}

    private static EnumProperty<WallSide> side(StateHolder<?, ?> state, Property<?> property) {
        EnumProperty<WallSide> side = property == BlockStateProperties.NORTH ? WallBlock.NORTH_WALL : property == BlockStateProperties.EAST ? WallBlock.EAST_WALL
                : property == BlockStateProperties.SOUTH ? WallBlock.SOUTH_WALL : property == BlockStateProperties.WEST ? WallBlock.WEST_WALL : null;
        return side != null && !state.hasProperty(property) && state.hasProperty(side) ? side : null;
    }

    /** A jigsaw block had a front (1.16: a front and a top). */
    private static boolean jigsaw(StateHolder<?, ?> state, Property<?> property) {
        return property == BlockStateProperties.FACING && !state.hasProperty(property) && state.hasProperty(BlockStateProperties.ORIENTATION);
    }

    /** 1.15's {@code state.get(property)}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Comparable getValue(StateHolder state, Property property) {
        EnumProperty<WallSide> side = side(state, property);
        if (side == null && jigsaw(state, property)) return ((net.minecraft.core.FrontAndTop) state.getValue(BlockStateProperties.ORIENTATION)).front();
        return side == null ? state.getValue(property) : (Comparable) (state.getValue(side) != WallSide.NONE);
    }

    /** 1.15's {@code state.with(property, value)}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Object setValue(StateHolder state, Property property, Comparable value) {
        EnumProperty<WallSide> side = side(state, property);
        if (side == null && jigsaw(state, property)) {
            net.minecraft.core.Direction front = (net.minecraft.core.Direction) value;
            return state.setValue(BlockStateProperties.ORIENTATION, net.minecraft.core.FrontAndTop.fromFrontAndTop(front,
                    front.getAxis().isVertical() ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.UP));
        }
        if (side == null) return state.setValue(property, value);
        boolean connected = Boolean.TRUE.equals(value);
        // a tall side stays tall
        return connected == (state.getValue(side) != WallSide.NONE) ? state : state.setValue(side, connected ? WallSide.LOW : WallSide.NONE);
    }
}
