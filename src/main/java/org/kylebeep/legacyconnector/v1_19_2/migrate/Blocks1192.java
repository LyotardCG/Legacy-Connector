package org.kylebeep.legacyconnector.v1_19_2.migrate;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacySensitivity;

/**
 * Forward stage C (1.19.2 -> 1.20.1): the block constructors 1.19.3 gave a {@link BlockSetType} or {@link WoodType} (sounds, who may open the
 * block, how long a button stays pressed). A 1.19.2 mod named none, so each takes what its 1.19.2 vanilla counterpart did: wooden behaviour for
 * doors, trapdoors and fence gates (an iron-like mod door therefore opens by hand), the old sensitive flag or sensitivity for buttons and plates.
 * Rows: forward/1.19.2/mc-calls.tsv (stage 1, blocks).
 */
public final class Blocks1192 {
    private Blocks1192() {}

    /** The wooden set for a block whose 1.19.2 constructor took only its properties. */
    /** 1.19.2 {@code StandingAndWallBlockItem(Block, Block, Properties)}: the wall block hung on the sides, the attach direction 1.19.3 added is DOWN. */
    public static net.minecraft.core.Direction standingAttach(net.minecraft.world.item.Item.Properties properties) {
        return net.minecraft.core.Direction.DOWN;
    }

    public static BlockSetType oakSet(BlockBehaviour.Properties properties) {
        return BlockSetType.OAK;
    }

    /** {@code FenceGateBlock(Properties)}: the oak wood type (sounds of the 1.19.2 gate). */
    public static WoodType oakWood(BlockBehaviour.Properties properties) {
        return WoodType.OAK;
    }

    /** {@code ButtonBlock(boolean sensitive, Properties)}: a sensitive (arrow-pressable) button was the wooden one. */
    public static BlockSetType buttonSet(boolean sensitive) {
        return sensitive ? BlockSetType.OAK : BlockSetType.STONE;
    }

    /** How long the 1.19.2 button stayed pressed: 30 ticks for wood, 20 for stone. */
    public static int buttonTicks(boolean sensitive) {
        return sensitive ? 30 : 20;
    }

    /**
     * The block set of a 1.19.2 plate made with no sensitivity: a mod plate whose own {@code getSignalStrength} then counts only players (a framed
     * obsidian plate). Stone's sounds and rules; {@code plate.sensitivity} answers null for it again (LinkGaps1192.plateSensitivity).
     */
    public static final BlockSetType NO_SENSITIVITY = new BlockSetType("legacyconnector_no_sensitivity", BlockSetType.STONE.canOpenByHand(),
            BlockSetType.STONE.canOpenByWindCharge(), BlockSetType.STONE.canButtonBeActivatedByArrows(), BlockSetType.STONE.pressurePlateSensitivity(),
            BlockSetType.STONE.soundType(), BlockSetType.STONE.doorClose(), BlockSetType.STONE.doorOpen(), BlockSetType.STONE.trapdoorClose(),
            BlockSetType.STONE.trapdoorOpen(), BlockSetType.STONE.pressurePlateClickOff(), BlockSetType.STONE.pressurePlateClickOn(),
            BlockSetType.STONE.buttonClickOff(), BlockSetType.STONE.buttonClickOn());

    /** {@code PressurePlateBlock(Sensitivity, Properties)}: wooden plates reacted to every entity, stone plates to mobs. */
    public static BlockSetType plateSet(LegacySensitivity sensitivity) {
        if (sensitivity == null) return NO_SENSITIVITY;
        return sensitivity == LegacySensitivity.MOBS ? BlockSetType.STONE : BlockSetType.OAK;
    }

    /** {@code WoodType.create(String)}: a wood type with the oak block set (1.19.3 added the set; the caller registers it as before). */
    public static WoodType createWoodType(String name) {
        return new WoodType(name, BlockSetType.OAK);
    }

    /** The block set of {@code new WoodType(String)}, also as the super call of a mod's own wood type class. */
    public static BlockSetType woodSet(String name) {
        return BlockSetType.OAK;
    }

    /** {@code WoodType.VALUES}, the set of all wood types: 1.19.3 keeps them in a map by name. What a mod adds is registered. */
    public static java.util.Set<WoodType> woodTypes() {
        return new java.util.AbstractSet<>() {
            @Override
            public boolean add(WoodType type) {
                if (contains(type)) return false;
                WoodType.register(type);
                return true;
            }

            @Override
            public boolean contains(Object type) {
                return WoodType.values().anyMatch(t -> t.equals(type));
            }

            @Override
            public java.util.Iterator<WoodType> iterator() {
                return WoodType.values().iterator();
            }

            @Override
            public int size() {
                return (int) WoodType.values().count();
            }
        };
    }

    /** {@code WeightedPressurePlateBlock(int maxWeight, Properties)}: the light (gold, 15) and heavy (iron, 150) plates; 1.19.3 named their set. */
    public static BlockSetType weightedSet(int maxWeight) {
        return maxWeight <= 15 ? BlockSetType.GOLD : BlockSetType.IRON;
    }

    /**
     * {@code BasePressurePlateBlock(Properties)}: a mod's own plate. In 1.19.2 the subclass played its own click sounds ({@code playOnSound}/{@code playOffSound});
     * 1.19.3 takes them from the block set (the stone set's here); a plate that plays its own is asked by {@code PlateSounds1192Mixin}.
     */
    public static BlockSetType basePlateSet(BlockBehaviour.Properties properties) {
        return BlockSetType.STONE;
    }

    /**
     * {@code MushroomBlock(Properties, Supplier<Holder<ConfiguredFeature>>)}: 1.19.3 keys the huge mushroom by its feature's resource key. The supplier is
     * asked once; a holder without a key (or a supplier that cannot answer yet) leaves a key nothing is registered under, so bone meal grows nothing, as a
     * 1.19.2 mushroom whose supplier gave nothing did.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static net.minecraft.resources.ResourceKey mushroomFeature(java.util.function.Supplier supplier) {
        try {
            Object h = supplier == null ? null : supplier.get();
            if (h instanceof net.minecraft.core.Holder<?> holder) {
                var key = holder.unwrapKey();
                if (key.isPresent()) return key.get();
            }
        } catch (RuntimeException | LinkageError ignored) {
            // the feature is not there yet
        }
        return net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("legacyconnector", "no_huge_mushroom"));
    }
}
