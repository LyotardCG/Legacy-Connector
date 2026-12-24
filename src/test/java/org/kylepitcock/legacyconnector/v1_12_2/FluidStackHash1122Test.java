package org.kylepitcock.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** FluidStack.hashCode includes the tag as 1.12's does: model caches (CoFH tank) key on it to tell potion colours apart. */
class FluidStackHash1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static FluidStack tagged(String potion) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Potion", potion);
        return new FluidStack(FluidRegistry.WATER, 1000, tag);
    }

    @Test
    void tagChangesHashAndEquality() {
        FluidStack mundane = tagged("minecraft:mundane");
        FluidStack strength = tagged("minecraft:strength");
        assertNotEquals(mundane.hashCode(), strength.hashCode());
        assertNotEquals(mundane, strength);
        assertEquals(mundane.hashCode(), tagged("minecraft:mundane").hashCode());
        assertEquals(mundane, tagged("minecraft:mundane"));
        assertNotEquals(mundane.hashCode(), new FluidStack(FluidRegistry.WATER, 1000).hashCode());
    }
}
