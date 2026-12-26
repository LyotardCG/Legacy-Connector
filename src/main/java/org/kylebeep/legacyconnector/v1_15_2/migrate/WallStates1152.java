package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.WallSide;

/**
 * Wall states written before 1.16, when a wall's sides were {@code true} or {@code false}: what such a value means for the sides of today (none, low, tall).
 * Only values the property itself does not know are translated, so files of today read as before. {@link Walls1152} does the same for a mod's code.
 */
public final class WallStates1152 {
    private static final List<String> SIDES = List.of("north", "east", "south", "west");

    private WallStates1152() {}

    private static boolean old(Property<?> property, String value) {
        return property != null && property.getValueClass() == WallSide.class && (value.equals("true") || value.equals("false"));
    }

    /** {@code true}: a low or a tall side; {@code false}: none; null when {@code value} is not an old wall side. */
    public static Predicate<BlockState> side(Property<?> property, String value) {
        if (!old(property, value)) return null;
        boolean connected = value.equals("true");
        return state -> connected == (state.getValue(property) != WallSide.NONE);
    }

    /** The side a saved state's {@code true} or {@code false} stands for; null when {@code value} is not an old wall side. */
    public static WallSide saved(Property<?> property, String value) {
        return !old(property, value) ? null : value.equals("true") ? WallSide.LOW : WallSide.NONE;
    }

    /** The old sides of a blockstate file's variant ({@code east=true,up=false}); null when it has none. */
    public static Variant variant(StateDefinition<Block, BlockState> states, String variant) {
        Property<?> north = states.getProperty("north");
        if (north == null || north.getValueClass() != WallSide.class) return null;
        List<String> rest = new ArrayList<>();
        Predicate<BlockState> sides = null;
        for (String part : variant.split(",")) {
            int eq = part.indexOf('=');
            Predicate<BlockState> side = eq < 0 || !SIDES.contains(part.substring(0, eq)) ? null
                    : side(states.getProperty(part.substring(0, eq)), part.substring(eq + 1));
            if (side == null) rest.add(part);
            else sides = sides == null ? side : sides.and(side);
        }
        return sides == null ? null : new Variant(String.join(",", rest), sides);
    }

    /** A variant without its old sides, and the test for those. */
    public record Variant(String rest, Predicate<BlockState> sides) {}
}
