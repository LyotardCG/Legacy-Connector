package org.kylebeep.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import com.google.common.collect.ImmutableMap;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import java.util.List;
import java.util.Random;
import net.minecraft.core.Direction;
import net.minecraft.core.FrontAndTop;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_14_4.migrate.Leftovers1144;

/** Structure processors of 1.15 mods are written and read as data; 1.14's noise is not divided by its largest value. */
class Deserialized1152Test {
    @BeforeAll
    static void boot() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** As the loader leaves such a class: marked as one that writes itself. */
    static final class Sink extends StructureProcessor implements Deserialized1152.Written {
        static final Deserialized1152.ProcessorType<Sink> LAMBDA = Sink::new;
        static final StructureProcessorType<?> TYPE = Deserialized1152.register("legacytest:sink", LAMBDA);
        final int depth;

        Sink(int depth) {
            this.depth = depth;
        }

        Sink(Dynamic<?> data) {
            this(data.get("depth").asInt(0));
        }

        @Override
        protected StructureProcessorType<?> getType() {
            return TYPE;
        }

        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public Dynamic<?> getDynamic(DynamicOps<?> ops) {
            DynamicOps raw = ops;
            return depth == 0 ? new Dynamic(raw) : new Dynamic(raw, raw.createMap(ImmutableMap.of(raw.createString("depth"), raw.createInt(depth))));
        }
    }

    @Test
    void aProcessorIsWrittenAndReadWithTheModsOwnMethods() {
        for (int depth : new int[] {3, 0}) {
            Tag tag = StructureProcessorType.SINGLE_CODEC.encodeStart(NbtOps.INSTANCE, new Sink(depth)).getOrThrow();
            StructureProcessor read = StructureProcessorType.SINGLE_CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
            assertEquals(depth, assertInstanceOf(Sink.class, read).depth);
        }
    }

    @Test
    void aRuleTestGoesThroughItsDynamic() {
        Dynamic<Tag> data = Deserialized1152.serialize(new BlockMatchTest(Blocks.STONE), NbtOps.INSTANCE);
        assertInstanceOf(BlockMatchTest.class, LegacyDeserializer1152.deserialize(data, net.minecraft.core.registries.BuiltInRegistries.RULE_TEST, "predicate_type", null));
        assertEquals("none", LegacyDeserializer1152.deserialize(data, net.minecraft.core.registries.BuiltInRegistries.RULE_TEST, "other", "none"));
    }

    @Test
    void aJigsawBlockHasOneFacing() {
        BlockState jigsaw = Blocks.JIGSAW.defaultBlockState();
        for (Direction side : Direction.values()) {
            BlockState turned = (BlockState) Walls1152.setValue(jigsaw, BlockStateProperties.FACING, side);
            assertEquals(side, Walls1152.getValue(turned, BlockStateProperties.FACING));
        }
        assertEquals(FrontAndTop.EAST_UP, ((BlockState) Walls1152.setValue(jigsaw, BlockStateProperties.FACING, Direction.EAST)).getValue(BlockStateProperties.ORIENTATION));
    }

    @Test
    void theOldNoiseIsTheSumOfItsOctaves() {
        var one = Leftovers1144.perlin(new Random(5L), 1);
        var many = Leftovers1144.perlin(new Random(5L), 4);
        double sum = 0.0;
        for (int i = 0; i < 4; i++) sum += many.getOctaveNoise(i).noise(3.3 / (1 << i), 0.7 / (1 << i), 8.1 / (1 << i), 0.0, 0.0) * (1 << i);
        assertEquals(sum, Leftovers1144.getValue(many, 3.3, 0.7, 8.1), 1.0E-9);
        // the first octave made is the finest one, whatever the count
        assertEquals(Leftovers1144.getValue(one, 3.3, 0.7, 8.1), many.getOctaveNoise(0).noise(3.3, 0.7, 8.1, 0.0, 0.0), 1.0E-9);
    }
}
