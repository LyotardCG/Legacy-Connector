package legacyconnector.v1_20_1.net.minecraftforge.network;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyDimensionType1152;

/** PacketDistributor.DIMENSION took a dimension type up to Forge 31 and takes a level key since Forge 32: both name the level. */
class PacketDistributorDimensionTest {
    @Test
    void aDimensionTypeOf1152NamesItsLevel() {
        Object ofType = PacketDistributor.levelKey(() -> LegacyDimensionType1152.OVERWORLD);
        assertSame(Level.OVERWORLD, ofType);
        Object ofKey = PacketDistributor.levelKey(() -> Level.NETHER);
        assertSame(Level.NETHER, ofKey);
        Object none = PacketDistributor.levelKey(() -> null);
        assertNull(none);
    }
}
