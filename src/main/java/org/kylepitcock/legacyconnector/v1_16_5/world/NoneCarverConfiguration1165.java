package org.kylepitcock.legacyconnector.v1_16_5.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.valueproviders.ConstantFloat;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.carver.CarverConfiguration;
import net.minecraft.world.level.levelgen.carver.CarverDebugSettings;
import net.minecraft.world.level.levelgen.heightproviders.BiasedToBottomHeight;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.BuiltinRegistries1192;

/**
 * 1.16's {@code NoneCarverConfiguration} (1.17 dropped it), the stand-in of forward stage A1: the configuration of a carver that needs none. 1.21.1's
 * configured carvers take a {@link CarverConfiguration}, so this is one (probability 1: 1.16's empty configuration had none, the mod's carver decides
 * where it starts; the rest as the layer's other 1.16 configurations), and a 1.16 mod's carver casts its configuration to it.
 */
public class NoneCarverConfiguration1165 extends CarverConfiguration {
    public static final NoneCarverConfiguration1165 INSTANCE = new NoneCarverConfiguration1165();
    public static final Codec<NoneCarverConfiguration1165> CODEC = com.mojang.serialization.MapCodec.unit(INSTANCE).codec();

    private NoneCarverConfiguration1165() {
        super(1.0F, BiasedToBottomHeight.of(VerticalAnchor.absolute(0), VerticalAnchor.absolute(127), 8), ConstantFloat.of(1.0F),
                VerticalAnchor.aboveBottom(10), CarverDebugSettings.DEFAULT,
                BuiltinRegistries1192.tag(Registries.BLOCK, BlockTags.OVERWORLD_CARVER_REPLACEABLES));
    }
}
