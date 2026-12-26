package legacyconnector.v1_12_2.net.minecraftforge.common.capabilities;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.event.AttachCapabilitiesEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.junit.jupiter.api.Test;

/**
 * Forge 1.12's Chunk constructor gathered the chunk's capabilities, so a generator that builds its chunk from a primer finds them at once
 * (a generator that keeps per-chunk data writes it there before returning the chunk). The same providers then go with the native chunk.
 */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class PrimerChunkCapabilities1122Test {
    @org.junit.jupiter.api.BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final Capability<Object> DATA = new Capability<>("test_chunk_data", null, Object::new);
    private static final ResourceLocation KEY = new ResourceLocation("legacytest", "chunk_data");

    public static final class Attacher {
        Object last;
        int attached;

        @SubscribeEvent
        public void attach(AttachCapabilitiesEvent<Chunk> event) {
            Object data = new Object();
            last = data;
            attached++;
            event.addCapability(KEY, new ICapabilityProvider() {
                @Override
                public boolean hasCapability(Capability<?> capability, EnumFacing facing) {
                    return capability == DATA;
                }

                @Override
                @SuppressWarnings("unchecked")
                public <T> T getCapability(Capability<T> capability, EnumFacing facing) {
                    return capability == DATA ? (T) data : null;
                }
            });
        }
    }

    @Test
    void aGeneratedChunkHasItsCapabilities() {
        Attacher attacher = new Attacher();
        MinecraftForge.EVENT_BUS.register(attacher);
        try {
            Chunk generated = new Chunk(null, new ChunkPrimer(), 4, -2);
            assertTrue(generated.hasCapability(DATA, null));
            Object data = generated.getCapability(DATA, null);
            assertNotNull(data);
            assertSame(attacher.last, data);
            // asked again, the same providers answer (gathered once, as in the constructor)
            assertSame(data, generated.getCapability(DATA, EnumFacing.UP));
            org.junit.jupiter.api.Assertions.assertEquals(1, attacher.attached);
            assertNotNull(generated.mcc$primerCapabilities(false));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(attacher);
        }
    }

    @Test
    void aStandInForAnUnloadedChunkHasNone() {
        Attacher attacher = new Attacher();
        MinecraftForge.EVENT_BUS.register(attacher);
        try {
            Chunk standIn = new Chunk(null, 1, 1);
            assertFalse(standIn.hasCapability(DATA, null));
            assertNull(standIn.getCapability(DATA, null));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(attacher);
        }
    }
}
