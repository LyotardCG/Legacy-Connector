package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import net.minecraft.util.valueproviders.ConstantFloat;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.minecraft.world.level.levelgen.heightproviders.UniformHeight;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_18_2.world.carver.Carvers1182;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** A carver a 1.18.2 mod configures in code gets the replaceable-block tag in a form the data encoder accepts (ATM7: Twilight Forest's caves). */
class CarverTagData1182Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        Worldgen1192Test.bootstrap();
    }

    @Test
    void aLegacyCaveCarverIsWrittenWithItsReplaceableTag() {
        var config = Carvers1182.newCave(0.1F, UniformHeight.of(VerticalAnchor.aboveBottom(5), VerticalAnchor.absolute(40)), ConstantFloat.of(0.5F),
                VerticalAnchor.bottom(), false, ConstantFloat.of(1F), ConstantFloat.of(1F), ConstantFloat.of(-0.7F));
        DataResult<JsonElement> json = WorldgenData1192.encode(ConfiguredWorldCarver.DIRECT_CODEC, new ConfiguredWorldCarver<>(WorldCarver.CAVE, config));
        assertTrue(json.result().isPresent(), () -> json.error().map(e -> e.message()).orElse(""));
        assertTrue(json.result().get().toString().contains("#minecraft:overworld_carver_replaceables"), json.result().get().toString());
    }

    /** ATM7: All the Modium widens the game's cave carver with its stone; that carver must be known as the game's own, and the added block carves. */
    @Test
    void aGameCarversWrittenSetAddsToIt() {
        var cave = net.minecraft.world.level.levelgen.carver.WorldCarver.CAVE;
        org.junit.jupiter.api.Assertions.assertTrue(Carvers1182.isGameCarver(cave));
        try {
            Carvers1182.setReplaceableBlocks(cave, java.util.Set.of(net.minecraft.world.level.block.Blocks.OAK_PLANKS));
            org.junit.jupiter.api.Assertions.assertTrue(Carvers1182.canReplaceBlock(cave, net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState()));
        } finally {
            Carvers1182.setReplaceableBlocks(cave, null);
        }
    }
}
