package legacyconnector.v1_12_2.net.minecraftforge.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.common.collect.ImmutableMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ItemOverrideList;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.SimpleBakedModel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A json model baked with a model state that has views of its own: those replace the model's, the others stay. */
class StateViews1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aViewOfTheStateReplacesTheModelsAndTheRestStays() {
        var own = ItemCameraTransforms.mcc$of(net.minecraft.client.renderer.block.model.BlockModel.fromString(
                "{\"display\": {\"gui\": {\"scale\": [0.25, 0.25, 0.25]}, \"ground\": {\"scale\": [0.75, 0.75, 0.75]}}}").getTransforms());
        var plain = new SimpleBakedModel(List.of(), Map.of(), true, true, null, own, ItemOverrideList.NONE);
        var state = new SimpleModelState(ImmutableMap.of(TransformType.GUI, ForgeBlockStateV1.Transforms.DEFAULT_BLOCK.apply(java.util.Optional.of(TransformType.GUI)).get()));
        var model = new ModelLoaderRegistry.StateViews(plain, PerspectiveMapWrapper.getTransforms(state));
        var gui = model.handlePerspective(TransformType.GUI);
        assertSame(model, gui.getLeft());
        assertEquals(0.625, new org.joml.Vector3f(gui.getRight().m00, gui.getRight().m10, gui.getRight().m20).length(), 1.0E-4);
        var ground = model.handlePerspective(TransformType.GROUND);
        assertSame(model, ground.getLeft(), "the wrapper stays the model that is drawn");
        assertEquals(0.75, ground.getRight().m00, 1.0E-4);
    }
}
