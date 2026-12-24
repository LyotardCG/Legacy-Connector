package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.Mth;
import net.minecraft.util.SimpleBitStorage;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.16's {@code PalettedContainer.read(paletteList, longs)}: a section packed as 1.16 saved it reads back block for block. */
class PaletteRead1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void smallPalette() {
        roundTrip(List.of(Blocks.AIR.defaultBlockState(), Blocks.STONE.defaultBlockState(), Blocks.DIAMOND_BLOCK.defaultBlockState()));
    }

    @Test
    void singleState() {
        roundTrip(List.of(Blocks.STONE.defaultBlockState()));
    }

    @Test
    void eightBitPalette() {
        List<BlockState> states = new ArrayList<>();
        for (Block block : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                if (states.size() < 200) states.add(state);
            }
        }
        roundTrip(states);
    }

    /** Packs 4096 blocks the way 1.16's BlockStateContainer.writeChunkPalette did and reads them through the bridged call. */
    private static void roundTrip(List<BlockState> palette) {
        int bits = Math.max(4, Mth.ceillog2(palette.size()));
        SimpleBitStorage storage = new SimpleBitStorage(bits, 4096);
        for (int i = 0; i < 4096; i++) storage.set(i, (i * 7 + i / 256) % palette.size());
        ListTag list = new ListTag();
        for (BlockState state : palette) list.add(NbtUtils.writeBlockState(state));
        PalettedContainer<BlockState> container = new PalettedContainer<>(Block.BLOCK_STATE_REGISTRY, Blocks.AIR.defaultBlockState(),
                PalettedContainer.Strategy.SECTION_STATES);
        Palettes1165.readContainer(container, list, storage.getRaw());
        for (int i = 0; i < 4096; i++) {
            int x = i & 15, z = (i >> 4) & 15, y = i >> 8;
            assertEquals(palette.get(storage.get(i)), container.get(x, y, z), "block " + i);
        }
    }
}
