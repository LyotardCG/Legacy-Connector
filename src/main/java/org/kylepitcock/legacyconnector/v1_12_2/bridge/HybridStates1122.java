package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.properties.IProperty;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;

/**
 * The 1.12.2 states of a hybrid block ({@link org.kylepitcock.legacyconnector.core.crossversion.Hybrid}: a 1.12.2 add-on's block extending
 * another version's block). The add-on's code and its blockstate file speak the states its parent's 1.12.2 release defined (Incorporeal's red
 * string liar, a 1.7.10 Botania red string here, has the {@code facing} of 1.12.2 Botania's red string), while the block itself stores the
 * parent's metadata. A parent whose 1.12.2 release defined states is registered here (by the fills of that mod) with the mapping between the
 * two, which its 1.12.2 release made with {@code getStateFromMeta} and {@code getMetaFromState}; a hybrid of a parent with none has the one
 * plain state, as a 1.12.2 block without properties.
 */
public final class HybridStates1122 {
    private HybridStates1122() {
    }

    /** A parent's 1.12.2 states. */
    public interface States {
        BlockStateContainer container(Block view);

        IBlockState fromMeta(Block view, int meta);

        int toMeta(Block view, IBlockState state);
    }

    private static final Map<String, States> BY_PARENT = new ConcurrentHashMap<>();

    /** The states of {@code parentClass} (a binary class name of the other version's mod) and of every block extending it. */
    public static void registerParent(String parentClass, States states) {
        BY_PARENT.put(parentClass, states);
    }

    /** The states of the nearest registered class of {@code hybrid}'s, or null. */
    static States of(Object hybrid) {
        if (BY_PARENT.isEmpty()) return null;
        for (Class<?> c = hybrid.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            States s = BY_PARENT.get(c.getName());
            if (s != null) return s;
        }
        return null;
    }

    /**
     * One property whose values are the metadata in their order ({@code getStateFromMeta}: {@code values[meta % count]}, as
     * {@code EnumFacing.getFront}); the metadata of a state is its value's index.
     */
    public static <T extends Comparable<T>> States byIndex(IProperty<T> property) {
        return new States() {
            private List<T> values() {
                return new ArrayList<>(property.getAllowedValues());
            }

            @Override
            public BlockStateContainer container(Block view) {
                return new BlockStateContainer(view, property);
            }

            @Override
            public IBlockState fromMeta(Block view, int meta) {
                List<T> values = values();
                return view.getDefaultState().withProperty(property, values.get(Math.abs(meta % values.size())));
            }

            @Override
            public int toMeta(Block view, IBlockState state) {
                return Math.max(0, values().indexOf(state.getValue(property)));
            }
        };
    }
}
