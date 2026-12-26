package legacyconnector.v1_12_2.net.minecraft.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** An unknown block name is null in 1.12.2 and 1.7.10, not air; a number written as text is an id. */
class BlockFromNameTest {
    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void unknownNameIsNull() {
        assertNull(Block.getBlockFromName("nosuchmod:nothing"));
        assertNull(Block.getBlockFromName("minecraft:no_such_block"));
        assertNotNull(Block.getBlockFromName("minecraft:air"));
        assertNotNull(Block.getBlockFromName("air"));
        assertEquals("minecraft:stone", Block.getBlockFromName("stone").getRegistryName().toString());
        assertSame(Block.getBlockFromName("stone"), Block.getBlockFromName(String.valueOf(Block.getIdFromBlock(Block.getBlockFromName("stone")))));
    }

    @Test
    void numbersOf1710() {
        var stone = legacyconnector.v1_7_10.net.minecraft.block.Block.getBlockFromName("stone");
        assertNotNull(stone);
        assertSame(stone, legacyconnector.v1_7_10.net.minecraft.block.Block.getBlockFromName("1"));
        assertNull(legacyconnector.v1_7_10.net.minecraft.block.Block.getBlockFromName("nosuchmod:nothing"));
    }
}
