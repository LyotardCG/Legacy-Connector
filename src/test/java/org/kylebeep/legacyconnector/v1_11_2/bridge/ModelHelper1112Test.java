package org.kylebeep.legacyconnector.v1_11_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.common.collect.ImmutableMap;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.IModel;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelProcessingHelper;
import org.junit.jupiter.api.Test;

/** Forge's helper for optional model interfaces (up to 1.11.2) asks the hooks {@code IModel} has since 1.12. */
class ModelHelper1112Test {
    private static IModel model(InvocationHandler h) {
        return (IModel) Proxy.newProxyInstance(IModel.class.getClassLoader(), new Class<?>[] {IModel.class}, h);
    }

    @Test
    void eachValueReachesItsHook() {
        List<String> asked = new ArrayList<>();
        IModel answer = model(InvocationHandler::invokeDefault);
        IModel all = model((p, m, a) -> {
            asked.add(m.getName() + "=" + a[0]);
            return answer;
        });
        ImmutableMap<String, String> values = ImmutableMap.of("k", "v");
        assertSame(answer, ModelProcessingHelper.customData(all, values));
        assertSame(answer, ModelProcessingHelper.retexture(all, values));
        assertSame(answer, ModelProcessingHelper.smoothLighting(all, true));
        assertSame(answer, ModelProcessingHelper.gui3d(all, false));
        assertSame(answer, ModelProcessingHelper.uvlock(all, true));
        assertEquals(List.of("process={k=v}", "retexture={k=v}", "smoothLighting=true", "gui3d=false", "uvlock=true"), asked);
    }

    @Test
    void aModelWithoutTheHooksIsAnsweredItself() {
        IModel none = model(InvocationHandler::invokeDefault);
        ImmutableMap<String, String> values = ImmutableMap.of("k", "v");
        for (IModel m : List.of(ModelProcessingHelper.customData(none, values), ModelProcessingHelper.retexture(none, values), ModelProcessingHelper.smoothLighting(none, true),
                ModelProcessingHelper.gui3d(none, true), ModelProcessingHelper.uvlock(none, true))) assertSame(none, m);
    }
}
