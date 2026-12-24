package org.kylepitcock.legacyconnector.v1_16_5.client.model;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Forge 36's model manager held the new bake while {@code ModelBakeEvent} ran: the answers that would be null come from it, on that thread only. */
class BakeView1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static BakedModel model() {
        return (BakedModel) Proxy.newProxyInstance(BakedModel.class.getClassLoader(), new Class<?>[] {BakedModel.class}, (p, m, a) -> null);
    }

    @Test
    void theBakeAnswersWhileItsEventRuns() throws Exception {
        BakedModel missing = model();
        BakedModel stone = model();
        ModelResourceLocation stoneLocation = new ModelResourceLocation(ResourceLocation.withDefaultNamespace("stone"), "");
        Map<ModelResourceLocation, BakedModel> bake = new HashMap<>();
        bake.put(ModelBakery.MISSING_MODEL_VARIANT, missing);
        bake.put(stoneLocation, stone);
        assertNull(BakeView1165.missing(), "no event: the manager's own answer");
        AtomicReference<BakedModel> otherThread = new AtomicReference<>(stone);
        BakeView1165.during(bake, () -> {
            assertSame(missing, BakeView1165.missing());
            assertSame(stone, BakeView1165.model(stoneLocation));
            assertSame(missing, BakeView1165.model(new ModelResourceLocation(ResourceLocation.withDefaultNamespace("nothing"), "")));
            Thread t = new Thread(() -> otherThread.set(BakeView1165.missing()));
            t.start();
            try {
                t.join();
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        });
        assertNull(otherThread.get(), "another thread (the render thread during a reload) keeps the manager's answers");
        assertNull(BakeView1165.model(stoneLocation), "after the event");
    }
}
