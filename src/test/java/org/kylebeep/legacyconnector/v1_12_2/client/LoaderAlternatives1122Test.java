package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.IBakedModel;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.WeightedBakedModel;
import org.junit.jupiter.api.Test;

/** The weighted alternatives of a variant whose models a mod's own loader makes (The Betweenlands' pebble piles: four turns, each with a part of its own). */
class LoaderAlternatives1122Test {
    private static IBakedModel model(String name) {
        return (IBakedModel) java.lang.reflect.Proxy.newProxyInstance(LoaderAlternatives1122Test.class.getClassLoader(), new Class<?>[] {IBakedModel.class},
                (self, method, args) -> switch (method.getName()) {
                    case "toString" -> name;
                    case "hashCode" -> System.identityHashCode(self);
                    case "equals" -> self == args[0];
                    default -> null;
                });
    }

    /** How often each model is picked over one round of the random's upper bits. */
    private static Map<IBakedModel, Integer> picks(IBakedModel model, int round) {
        Map<IBakedModel, Integer> out = new HashMap<>();
        for (int i = 0; i < round; i++) out.merge(((WeightedBakedModel) model).getRandomModel((long) i << 16), 1, Integer::sum);
        return out;
    }

    @Test
    void oneAlternativeIsDrawnAsItIs() {
        IBakedModel only = model("only");
        assertSame(only, CustomModels1122.weighted(List.of(new CustomModels1122.Weighted(List.of(only), 3))));
        assertNull(CustomModels1122.weighted(List.of()));
    }

    @Test
    void everyAlternativeIsDrawnByItsWeight() {
        IBakedModel a = model("a"), b = model("b");
        var picks = picks(CustomModels1122.weighted(List.of(new CustomModels1122.Weighted(List.of(a), 1), new CustomModels1122.Weighted(List.of(b), 3))), 4);
        assertEquals(1, picks.get(a));
        assertEquals(3, picks.get(b));
    }

    @Test
    void theEntriesOfAListPartShareTheWeightOfTheirAlternative() {
        IBakedModel a = model("a"), b1 = model("b1"), b2 = model("b2"), b3 = model("b3");
        var picks = picks(CustomModels1122.weighted(List.of(new CustomModels1122.Weighted(List.of(a), 1),
                new CustomModels1122.Weighted(List.of(b1, b2, b3), 1))), 6);
        assertEquals(3, picks.get(a));
        for (IBakedModel b : List.of(b1, b2, b3)) assertEquals(1, picks.get(b));
    }
}
