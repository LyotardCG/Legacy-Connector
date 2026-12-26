package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_20_1.net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraft.core.Direction;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.javafmlmod.FMLModContainer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_16_5.client.pipeline.LightUtil1165;

class ForgeMembers1201Test {
    /** The container of a mod in another language. */
    static class OtherContainer extends ModContainer {
        OtherContainer() {
            super(null);
        }

        @Override
        public net.neoforged.bus.api.IEventBus getEventBus() {
            return null;
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aJavaModsContextIsTheOneItsBusComesFrom() throws ReflectiveOperationException {
        ModLoadingContext context = new ModLoadingContext();
        context.setActiveContainer(Allocated.of(FMLModContainer.class));
        assertSame(FMLJavaModLoadingContext.get(), ForgeMembers1201.contextExtension(context));
        context.setActiveContainer(Allocated.of(OtherContainer.class));
        assertNull(ForgeMembers1201.contextExtension(context));
        context.setActiveContainer(null);
        assertNull(ForgeMembers1201.contextExtension(context), "nothing is loading");
    }

    /** Forge's LightUtil for 1.18.2: the switch of diffuseLight(Direction). */
    @Test
    void sidesHaveForgesShades() {
        float[] shade = {0.5F, 1.0F, 0.8F, 0.8F, 0.6F, 0.6F};
        for (Direction side : Direction.values()) assertEquals(shade[side.get3DDataValue()], LightUtil1165.diffuseLight(side), side.getName());
    }

    @Test
    void theLastLightIsWhatAModWrote() {
        assertEquals(0.0F, ForgeMembers1201.lastBrightnessX());
        ForgeMembers1201.lastBrightnessX(240.0F);
        assertEquals(240.0F, ForgeMembers1201.lastBrightnessX());
        assertEquals(0.0F, ForgeMembers1201.lastBrightnessY());
        ForgeMembers1201.lastBrightnessX(0.0F);
    }
}
