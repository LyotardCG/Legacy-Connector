package legacyconnector.v1_7_10.net.minecraftforge.common.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** {@code Block.getValidRotations}: the axes a wrench may turn a vanilla block about. */
class RotationAxes1710Test {
    @BeforeAll
    static void boot() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void sixFacingsAndLogsTurnAboutEveryAxis() {
        assertArrayEquals(ForgeDirection.VALID_DIRECTIONS, RotationHelper.mcc$axes(Blocks.DISPENSER.defaultBlockState()));
        assertArrayEquals(ForgeDirection.VALID_DIRECTIONS, RotationHelper.mcc$axes(Blocks.OAK_LOG.defaultBlockState()));
    }

    @Test
    void fourFacingsTurnAboutTheVerticalAxis() {
        ForgeDirection[] vertical = {ForgeDirection.UP, ForgeDirection.DOWN};
        assertArrayEquals(vertical, RotationHelper.mcc$axes(Blocks.FURNACE.defaultBlockState()));
        assertArrayEquals(vertical, RotationHelper.mcc$axes(Blocks.RAIL.defaultBlockState()));
    }

    @Test
    void aBlockWithoutAFacingHasNoAxis() {
        assertArrayEquals(new ForgeDirection[0], RotationHelper.mcc$axes(Blocks.STONE.defaultBlockState()));
        assertArrayEquals(new ForgeDirection[0], RotationHelper.getValidVanillaBlockRotations(null));
    }
}
