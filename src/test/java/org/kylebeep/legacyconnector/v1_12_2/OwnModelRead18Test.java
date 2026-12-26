package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelBlock;
import org.junit.jupiter.api.Test;

/** A 1.8 mod's model loader that parses its own json gets the hand transforms at the size the game draws them with now. */
class OwnModelRead18Test {
    private static final String MODEL = "{\"parent\":\"builtin/generated\",\"textures\":{\"layer0\":\"m:items/a\"},\"display\":{"
            + "\"firstperson\":{\"rotation\":[135,-60,-180],\"translation\":[1,5,0],\"scale\":[1.7,1.7,1.7]}}}";

    private static float firstPersonScale(byte[] json) {
        return ModelBlock.deserialize(new StringReader(new String(json, StandardCharsets.UTF_8))).getAllTransforms()
                .getTransform(TransformType.FIRST_PERSON_RIGHT_HAND).scale.x;
    }

    @Test
    void theHandTransformHasTodaysScale() {
        byte[] raw = MODEL.getBytes(StandardCharsets.UTF_8);
        assertEquals(1.7F, firstPersonScale(raw), 1e-4F);
        assertEquals(0.68F, firstPersonScale(Assets1122.display18(raw, parent -> null)), 1e-4F);
    }

    @Test
    void aFileWithoutTransformsOrThatIsNoJsonIsUntouched() {
        byte[] plain = "{\"parent\":\"m:item/base\"}".getBytes(StandardCharsets.UTF_8), broken = "{\"display\":".getBytes(StandardCharsets.UTF_8);
        assertSame(plain, Assets1122.display18(plain, parent -> null));
        assertSame(broken, Assets1122.display18(broken, parent -> null));
    }

    @Test
    void filesOfOtherModsAndOtherFilesAreUntouched() {
        byte[] raw = MODEL.getBytes(StandardCharsets.UTF_8);
        assertArrayEquals(raw, Assets1122.ownModelRead("no_such_mod", "models/item/a.json", raw));
        assertSame(raw, Assets1122.ownModelRead("no_such_mod", "lang/en_us.json", raw));
    }
}
