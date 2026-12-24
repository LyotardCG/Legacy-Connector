package org.kylepitcock.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.block.model.ItemOverride;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/**
 * A 1.16 {@code ItemOverrideList} subclass that fills {@code overrides} and {@code overrideModels} in its constructor (stage A1 rows send the field
 * accesses to {@link RemovedFields1165}): every change rebuilds 1.21.1's baked overrides, in the list's order.
 */
class ItemOverrideLists1165Test {
    private static BakedModel model() {
        return (BakedModel) java.lang.reflect.Proxy.newProxyInstance(BakedModel.class.getClassLoader(), new Class<?>[] {BakedModel.class},
                (proxy, method, args) -> method.getName().equals("hashCode") ? System.identityHashCode(proxy) : method.getName().equals("equals") ? proxy == args[0] : null);
    }

    private static Object bakedModel(ItemOverrides o, int i) throws ReflectiveOperationException {
        var f = ItemOverrides.BakedOverride.class.getDeclaredField("model");
        f.setAccessible(true);
        return f.get(o.getOverrides().get(i));
    }

    @Test
    void aSubclassFillingTheListsGetsBakedOverrides() throws ReflectiveOperationException {
        ItemOverrides sub = new ItemOverrides() {};
        // as the subclass's constructor: overrideModels = new ArrayList(); then for each override: overrides.add(o); overrideModels.add(model)
        RemovedFields1165.setOverrideModels(sub, new ArrayList<>());
        ResourceLocation pull = ResourceLocation.parse("minecraft:pull");
        ResourceLocation pulling = ResourceLocation.parse("minecraft:pulling");
        BakedModel first = model(), second = model();
        RemovedFields1165.overrides(sub).add(new ItemOverride(ResourceLocation.parse("m:a"), List.of(new ItemOverride.Predicate(pulling, 1), new ItemOverride.Predicate(pull, 0.5F))));
        RemovedFields1165.overrideModels(sub).add(first);
        RemovedFields1165.overrides(sub).add(new ItemOverride(ResourceLocation.parse("m:b"), List.of(new ItemOverride.Predicate(pulling, 1))));
        assertEquals(1, sub.getOverrides().size()); // the second override waits for its model
        RemovedFields1165.overrideModels(sub).add(second);

        assertEquals(2, sub.getOverrides().size());
        assertSame(first, bakedModel(sub, 0));
        assertSame(second, bakedModel(sub, 1));
        assertEquals(2, RemovedFields1165.overrides(sub).size());
        assertSame(second, RemovedFields1165.overrideModels(sub).get(1));
    }
}
