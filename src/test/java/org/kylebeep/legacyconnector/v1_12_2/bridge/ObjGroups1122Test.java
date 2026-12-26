package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.common.collect.Iterators;
import java.util.Optional;
import javax.vecmath.Vector4f;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelLoader;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.obj.OBJModel;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.IModelState;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.Models;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.TRSRTransformation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The groups of an OBJ model: the faces handed out are copies, and the model state hides a group by its name. */
class ObjGroups1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static OBJModel.Group group(String name, OBJModel.Material material, float z) {
        OBJModel.Vertex[] v = {new OBJModel.Vertex(new Vector4f(0, 0, z, 1), material), new OBJModel.Vertex(new Vector4f(1, 0, z, 1), material),
                new OBJModel.Vertex(new Vector4f(1, 1, z, 1), material), new OBJModel.Vertex(new Vector4f(0, 1, z, 1), material)};
        OBJModel.Group group = new OBJModel.Group(name);
        group.getFaces().add(new OBJModel.Face(v));
        return group;
    }

    @Test
    void theFacesAreCopiesWithoutATransformToo() {
        OBJModel.Material material = new OBJModel.Material();
        OBJModel.Group group = group("a", material, 0.5F);
        OBJModel.Face own = group.getFaces().iterator().next();
        var out = group.applyTransform(Optional.empty());
        assertEquals(1, out.size());
        OBJModel.Face copy = out.iterator().next();
        assertNotSame(own, copy);
        for (int i = 0; i < 4; i++) assertEquals(own.getVertices()[i].getPos(), copy.getVertices()[i].getPos());
        copy.getVertices()[0].setMaterial(new OBJModel.Material());
        assertSame(material, own.getVertices()[0].getMaterial(), "a caller may colour what it was given");
    }

    @Test
    void aStateHidesAGroupByItsName() {
        OBJModel.MaterialLibrary library = new OBJModel.MaterialLibrary();
        library.getGroups().put("a", group("a", null, 0.25F));
        library.getGroups().put("b", group("b", null, 0.75F));
        OBJModel model = new OBJModel(library, new ResourceLocation("objtest", "two"));
        IModelState all = part -> Optional.empty();
        IModelState hidesA = part -> part.isPresent() && Iterators.contains(Models.getParts(part.get()), "a") ? Optional.of(TRSRTransformation.identity()) : Optional.empty();
        assertEquals(2, model.bake(all, DefaultVertexFormats.ITEM, l -> ModelLoader.White.INSTANCE).getQuads(null, null, 0).size());
        var left = model.bake(hidesA, DefaultVertexFormats.ITEM, l -> ModelLoader.White.INSTANCE).getQuads(null, null, 0);
        assertEquals(1, left.size());
        assertEquals(0.75F, Float.intBitsToFloat(left.get(0).getVertexData()[2]));
    }
}
