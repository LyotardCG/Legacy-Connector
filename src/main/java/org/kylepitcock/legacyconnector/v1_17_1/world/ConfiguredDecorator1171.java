package org.kylepitcock.legacyconnector.v1_17_1.world;

import net.minecraft.world.level.levelgen.placement.PlacementModifier;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.17's {@code ConfiguredDecorator}: where a feature goes, as the 1.21.1 placement modifiers that do the same, in order (the first one's positions feed the
 * next). 1.17 nested one decorator in another ({@code a.decorated(b)}: b's positions, then a's at each of them); here that is one list, b's steps first.
 */
public final class ConfiguredDecorator1171 implements Decoratable1171<ConfiguredDecorator1171> {
    private final List<PlacementModifier> modifiers;

    ConfiguredDecorator1171(List<PlacementModifier> modifiers) {
        this.modifiers = List.copyOf(modifiers);
    }

    public static ConfiguredDecorator1171 of(PlacementModifier... modifiers) {
        return new ConfiguredDecorator1171(List.of(modifiers));
    }

    /** The placement modifiers, outermost first. */
    public List<PlacementModifier> modifiers() {
        return modifiers;
    }

    @Override
    public ConfiguredDecorator1171 decorated(ConfiguredDecorator1171 outer) {
        List<PlacementModifier> all = new ArrayList<>(outer.modifiers);
        all.addAll(modifiers);
        return new ConfiguredDecorator1171(all);
    }

    @Override
    public String toString() {
        return "ConfiguredDecorator1171" + modifiers;
    }
}
