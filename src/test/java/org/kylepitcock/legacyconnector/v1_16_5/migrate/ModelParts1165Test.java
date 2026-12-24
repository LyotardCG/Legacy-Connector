package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.ObjectList;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

/**
 * Loss rows 19, 20 and 21 (1.16.5): a baked vanilla part takes 1.16 edits of its cube list and children (anywhere in the list), and the vanilla models
 * 1.16 built in code keep their inflation and texture offset.
 */
class ModelParts1165Test {
    /** Draws one part's own cubes (not its children) and keeps the vertex positions and texture coordinates. */
    private static List<float[]> draw(ModelPart part) {
        List<float[]> out = new ArrayList<>();
        ModelPart alone = new ModelPart(part.cubes, Map.of());
        alone.copyFrom(part);
        alone.x = alone.y = alone.z = 0;
        alone.xRot = alone.yRot = alone.zRot = 0;
        alone.render(new PoseStack(), new VertexConsumer() {
            float[] at;

            @Override public VertexConsumer addVertex(float x, float y, float z) { at = new float[] {x, y, z, 0, 0}; out.add(at); return this; }
            @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
            @Override public VertexConsumer setUv(float u, float v) { at[3] = u; at[4] = v; return this; }
            @Override public VertexConsumer setUv1(int u, int v) { return this; }
            @Override public VertexConsumer setUv2(int u, int v) { return this; }
            @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
        }, 0xF000F0, 0);
        return out;
    }

    private static float max(List<float[]> vertices, int index) {
        float m = -Float.MAX_VALUE;
        for (float[] v : vertices) m = Math.max(m, v[index]);
        return m;
    }

    private static float min(List<float[]> vertices, int index) {
        float m = Float.MAX_VALUE;
        for (float[] v : vertices) m = Math.min(m, v[index]);
        return m;
    }

    // ---- row 19

    @Test
    void aBakedVanillaPartTakesBoxesAndLosesThem() {
        ModelPart head = ClientCalls1165.villagerRoot(0.0F).getChild("head");
        ObjectList<ModelPart.Cube> cubes = Parts1165.cubes(head);
        assertSame(head.cubes, cubes, "the field read is the part's own list, live");
        ModelPart.Cube vanilla = cubes.get(0);
        cubes.clear();
        assertTrue(head.cubes.isEmpty(), "an armor model empties the vanilla part");
        Parts1165.addBox(head, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        cubes.add(0, vanilla);
        assertEquals(2, head.cubes.size());
        assertSame(vanilla, head.cubes.get(0));
    }

    @Test
    void childrenGoInAnywhereAndNeverReplaceOne() {
        ModelPart head = ClientCalls1165.villagerRoot(0.0F).getChild("head");
        // the baked order follows vanilla's definition map, so take it from the part
        List<ModelPart> baked = new ArrayList<>(head.children.values());
        assertEquals(2, baked.size());
        ModelPart hat = baked.get(0);
        ModelPart nose = baked.get(1);
        ObjectList<ModelPart> children = Parts1165.children(head);
        assertEquals(List.of(hat, nose), new ArrayList<>(children));

        ModelPart first = Parts1165.create(64, 64, 0, 0);
        children.add(0, first);
        assertEquals(List.of(first, hat, nose), new ArrayList<>(head.children.values()), "the part draws the new order");
        assertTrue(head.hasChild("hat") && head.hasChild("nose"), "vanilla's names still find their parts");

        children.remove(0);
        ModelPart a = Parts1165.create(64, 64, 0, 0);
        ModelPart b = Parts1165.create(64, 64, 0, 0);
        Parts1165.addChild(head, a);
        children.add(1, b);
        assertEquals(List.of(hat, b, nose, a), new ArrayList<>(head.children.values()));
        assertEquals(4, head.children.size(), "a generated name never replaces a child");
    }

    @Test
    void aBakedPartKeepsTheMirrorFlagA116ModSets() {
        ModelPart leg = ClientCalls1165.quadrupedRoot(6, 0.0F).getChild("left_front_leg");
        Parts1165.setMirror(leg, true);
        assertTrue(Parts1165.getMirror(leg));
    }

    // ---- row 20

    @Test
    void villagerSkeletonAndEndermanKeepTheirInflation() {
        float plain = max(draw(ClientCalls1165.villagerRoot(0.0F).getChild("head")), 0);
        float inflated = max(draw(ClientCalls1165.villagerRoot(0.5F, 64, 64).getChild("head")), 0);
        assertEquals(4.0F / 16, plain, 1.0E-5F);
        assertEquals(4.5F / 16, inflated, 1.0E-5F);

        assertEquals(1.25F / 16, max(draw(ClientCalls1165.skeletonRoot(0.25F, false).getChild("right_arm")), 0) - 0.0F, 1.0E-5F,
                "the thin arm (-1 .. 1) grows by the inflation");

        ModelPart enderman = ClientCalls1165.endermanRoot(1.0F);
        assertEquals(4.0F / 16, max(draw(enderman.getChild("head")), 0), 1.0E-5F, "1.16's enderman head was built without inflation");
        assertEquals(5.0F / 16, max(draw(enderman.getChild("body")), 0), 1.0E-5F);
        assertEquals((4.0F + 1.0F - 0.5F) / 16, max(draw(enderman.getChild("hat")), 0), 1.0E-5F, "the hat keeps its own -0.5 on top");
    }

    @Test
    void theSlimeCubeTakesAnyTextureOffset() {
        assertEquals(0.0F, min(draw(ClientCalls1165.slimeRoot(0).getChild("cube")), 4), 1.0E-6F);
        assertEquals(16.0F / 32, min(draw(ClientCalls1165.slimeRoot(16).getChild("cube")), 4), 1.0E-6F, "vanilla's inner body");
        assertEquals(8.0F / 32, min(draw(ClientCalls1165.slimeRoot(8).getChild("cube")), 4), 1.0E-6F);
        assertTrue(ClientCalls1165.slimeRoot(8).hasChild("right_eye"), "an offset above 0 is the inner body with its eyes");
    }

    // ---- row 21

    @Test
    void theIllagerRootIsVanillasMovedByTheOffset() {
        ModelPart vanilla = ClientCalls1165.illagerRoot(0.0F, 0.0F, 64, 64);
        assertEquals(0.0F, vanilla.getChild("head").y);
        assertEquals(-2.0F, vanilla.getChild("head").getChild("nose").y);
        assertTrue(vanilla.getChild("head").hasChild("hat"));

        ModelPart moved = ClientCalls1165.illagerRoot(0.5F, 2.0F, 64, 64);
        assertEquals(2.0F, moved.getChild("head").y);
        assertEquals(14.0F, moved.getChild("right_leg").y);
        assertEquals(0.0F, moved.getChild("head").getChild("nose").y, "1.16 placed the nose at yOffset - 2 below the moved head");
        assertEquals(4.5F / 16, max(draw(moved.getChild("head")), 0), 1.0E-5F);
        moved.getChild("head").resetPose();
        assertEquals(2.0F, moved.getChild("head").y, "the moved pivot is the pose the part resets to");
    }

    @Test
    void chickenArmorStandAndDrownedConstructorsGetVanillasRoots() {
        assertTrue(ClientCalls1165.chickenRoot().hasChild("beak"));

        assertEquals(6.0F / 16, max(draw(ClientCalls1165.armorStandRoot().getChild("body")), 0), 1.0E-5F);
        assertEquals(6.5F / 16, max(draw(ClientCalls1165.armorStandRoot(0.5F).getChild("body")), 0), 1.0E-5F, "1.16 inflated every box");
        assertTrue(ClientCalls1165.armorStandRoot().hasChild("base_plate"));
        assertEquals(16.0F / 64, max(draw(ClientCalls1165.armorStandArmorRoot(0.0F, 64, 64).getChild("head")), 4), 1.0E-6F, "the subclass's texture size");
        ModelPart standArmor = ClientCalls1165.armorStandArmorRoot(1.0F);
        assertEquals(3.0F / 16, max(draw(standArmor.getChild("left_leg")), 0), 1.0E-5F, "1.16's armour-stand legs carry the inflation only");
        assertEquals(11.0F, standArmor.getChild("left_leg").y, "the pivot 1.16's setupAnim set");
        assertEquals(1.0F, standArmor.getChild("head").y);

        ModelPart armor = ClientCalls1165.drownedRoot(0.5F, true);
        assertEquals(16.0F / 32, max(draw(armor.getChild("head")), 4), 1.0E-6F, "armor drowned use a 64 x 32 texture");
        assertEquals(4.5F / 16, max(draw(armor.getChild("head")), 0), 1.0E-5F);
        assertEquals(16.0F / 64, max(draw(ClientCalls1165.drownedRoot(0.0F, false).getChild("head")), 4), 1.0E-6F);

        assertEquals(32.0F / 32, max(draw(armor.getChild("left_arm")), 4), 1.0E-6F, "the armour drowned is a plain zombie: no arm from v 48");
        assertEquals(32.0F / 32, max(draw(armor.getChild("right_arm")), 4), 1.0E-6F);

        ModelPart moved = ClientCalls1165.drownedRoot(0.0F, 2.0F, 64, 64);
        assertEquals(4.0F, moved.getChild("right_arm").y, "1.16 placed the drowned arm at 2 + yOffset");
        assertEquals(-5.0F, moved.getChild("right_arm").x, "1.16 rebuilt the right arm");
        assertEquals(14.0F, moved.getChild("right_leg").y);
        assertEquals(2.0F, moved.getChild("head").y);
        assertEquals(48.0F / 64, min(draw(moved.getChild("right_arm")), 4), 1.0E-6F, "the drowned's own arm texture");
        assertEquals(-3.0F / 16, min(draw(moved.getChild("right_arm")), 0), 1.0E-5F, "1.16's box: x -3 to 1");
        assertEquals(48.0F / 64, min(draw(moved.getChild("right_leg")), 4), 1.0E-6F);
        assertEquals(32.0F / 64, max(draw(moved.getChild("left_arm")), 4), 1.0E-6F, "the left arm stays the biped's (texture 40, 16)");
    }
}
