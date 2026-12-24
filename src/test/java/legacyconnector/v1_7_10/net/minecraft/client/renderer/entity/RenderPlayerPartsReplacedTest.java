package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.client.model.ModelBiped;
import legacyconnector.v1_7_10.net.minecraft.client.model.ModelRenderer;
import org.junit.jupiter.api.Test;

/** Which player models are drawn through the legacy renderer (#151: a replaced hat layer alone must keep the modern renderer). */
class RenderPlayerPartsReplacedTest {
    private static final class Custom extends ModelRenderer {
        Custom(ModelBiped model) {
            super(model);
        }
    }

    @Test
    void stockModelKeepsTheModernRenderer() {
        assertFalse(RenderPlayer.mcc$partsReplaced(new ModelBiped(0.0F)));
    }

    @Test
    void aReplacedHatLayerAloneKeepsTheModernRenderer() {
        ModelBiped model = new ModelBiped(0.0F);
        model.bipedHeadwear = new Custom(model);
        assertFalse(RenderPlayer.mcc$partsReplaced(model));
    }

    @Test
    void aReplacedBodyPartIsDrawnThroughTheLegacyRenderer() {
        ModelBiped model = new ModelBiped(0.0F);
        model.bipedRightArm = new Custom(model);
        assertTrue(RenderPlayer.mcc$partsReplaced(model));
        ModelBiped head = new ModelBiped(0.0F);
        head.bipedHead = new Custom(head);
        assertTrue(RenderPlayer.mcc$partsReplaced(head));
    }
}
