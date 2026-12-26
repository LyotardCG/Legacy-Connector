package org.kylebeep.legacyconnector.v1_14_4.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import javax.vecmath.Vector4f;
import net.minecraft.world.item.ItemDisplayContext;
import org.junit.jupiter.api.Test;

/** Forge 28's named transformations and its JSON form of one, as mods read them. */
class ForgeBlockStateV1144Test {
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(TRSRTransformation1144.class, ForgeBlockStateV1144.TRSRDeserializer.INSTANCE).create();

    private static void assertPoint(TRSRTransformation1144 t, float x, float y, float z) {
        Vector4f p = new Vector4f(1, 0, 0, 1);
        t.transformPosition(p);
        assertEquals(x, p.x, 1e-4F);
        assertEquals(y, p.y, 1e-4F);
        assertEquals(z, p.z, 1e-4F);
    }

    private static TRSRTransformation1144 part(String name, ItemDisplayContext context) {
        return States1144.applyPart(ForgeBlockStateV1144.Transforms.get(name).orElseThrow(), context).orElseThrow();
    }

    @Test
    void theNamedTransformationsAreAboutTheBlocksCorner() {
        // half size about the centre, two sixteenths up: (1,0,0) -> (0.75, 0.25 + 2/16, 0.25)
        assertPoint(part("forge:default-item", ItemDisplayContext.GROUND), 0.75F, 0.375F, 0.25F);
        // turned by 180 degrees about y
        assertPoint(part("forge:default-item", ItemDisplayContext.FIXED), 0, 0, 1);
        assertPoint(part("forge:default-block", ItemDisplayContext.FIXED), 0.75F, 0.25F, 0.25F);
        assertTrue(ForgeBlockStateV1144.Transforms.get("identity").isPresent());
        assertTrue(ForgeBlockStateV1144.Transforms.get("forge:default-tool").isPresent());
        assertTrue(ForgeBlockStateV1144.Transforms.get("forge:other").isEmpty());
    }

    @Test
    void theLeftHandIsTheMirrorOfTheRight() {
        Vector4f right = new Vector4f(0.2F, 0.3F, 0.4F, 1), left = new Vector4f(0.8F, 0.3F, 0.4F, 1);
        part("forge:default-block", ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).transformPosition(right);
        part("forge:default-block", ItemDisplayContext.THIRD_PERSON_LEFT_HAND).transformPosition(left);
        assertEquals(right.x, 1 - left.x, 1e-4F);
        assertEquals(right.y, left.y, 1e-4F);
        assertEquals(right.z, left.z, 1e-4F);
    }

    @Test
    void aTransformationIsReadFromEachOfItsForms() {
        assertTrue(GSON.fromJson("\"identity\"", TRSRTransformation1144.class).isIdentity());
        assertPoint(GSON.fromJson("[[1,0,0,2],[0,1,0,3],[0,0,1,4]]", TRSRTransformation1144.class), 3, 3, 4);
        assertPoint(GSON.fromJson("{\"matrix\":[[1,0,0,2],[0,1,0,3],[0,0,1,4]]}", TRSRTransformation1144.class), 3, 3, 4);
        assertPoint(GSON.fromJson("{\"translation\":[0,1,0],\"rotation\":{\"y\":90},\"scale\":2}", TRSRTransformation1144.class), 0, 1, -2);
        // the axes of a list: about z first, then about y
        assertPoint(GSON.fromJson("{\"rotation\":[{\"y\":90},{\"z\":90}]}", TRSRTransformation1144.class), 0, 1, 0);
        assertThrows(JsonParseException.class, () -> GSON.fromJson("{\"offset\":[0,1,0]}", TRSRTransformation1144.class));
        assertThrows(JsonParseException.class, () -> GSON.fromJson("[[1,0,0],[0,1,0],[0,0,1]]", TRSRTransformation1144.class));
    }
}
