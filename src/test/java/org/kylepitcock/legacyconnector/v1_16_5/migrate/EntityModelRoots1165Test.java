package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

/** The roots the 1.16 entity model constructors get: vanilla's layers baked with the 1.16 arguments, carrying the parts 1.21.1's models look up. */
class EntityModelRoots1165Test {
    private static void has(ModelPart root, String... parts) {
        for (String p : parts) assertTrue(root.hasChild(p), p);
    }

    @Test
    void eachRootHasThePartsItsModelLooksUp() {
        has(ClientCalls1165.zombieRoot(0.0F, false), "head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg");
        has(ClientCalls1165.zombieRoot(0.5F, 0.0F, 64, 32), "head", "body");
        has(ClientCalls1165.quadrupedRoot(6, 0.0F), "head", "body", "right_hind_leg", "left_hind_leg", "right_front_leg", "left_front_leg");
        has(ClientCalls1165.sheepRoot(), "head", "body");
        has(ClientCalls1165.sheepFurRoot(), "head", "body");
        has(ClientCalls1165.silverfishRoot(), "segment0", "layer0");
        has(ClientCalls1165.witherRoot(0.5F), "center_head", "ribcage");
        has(ClientCalls1165.armorStandArmorRoot(1.0F), "head", "body");
        has(ClientCalls1165.catRoot(0.01F), "head", "body", "tail1");
        has(ClientCalls1165.lavaSlimeRoot(), "inside_cube");
        has(ClientCalls1165.shieldRoot(), "plate", "handle");
        has(ClientCalls1165.shulkerRoot(), "lid", "base", "head");
        has(ClientCalls1165.tropicalFishBRoot(0.008F), "body", "tail");
        has(ClientCalls1165.illagerRoot(0.0F, 0.0F, 64, 64), "head", "body", "arms");
        has(ClientCalls1165.creeperRoot(), "head", "body");
        has(ClientCalls1165.creeperRoot(2.0F), "head", "body");
        has(ClientCalls1165.llamaRoot(0.5F), "head", "body");
        has(ClientCalls1165.villagerRoot(0.0F, 64, 64), "head", "body");
        has(ClientCalls1165.witchRoot(0.0F), "head", "body");
        has(ClientCalls1165.signRoot(), "sign");
        has(ClientCalls1165.parrotRoot(), "head", "body");
        has(ClientCalls1165.chickenRoot(), "head", "body");
        has(ClientCalls1165.hoglinRoot(), "head", "body");
        for (ModelPart root : new ModelPart[] {ClientCalls1165.dragonHeadRoot(0.0F), ClientCalls1165.evokerFangsRoot(), ClientCalls1165.llamaSpitRoot(),
                ClientCalls1165.codRoot(), ClientCalls1165.endermiteRoot(), ClientCalls1165.ghastRoot(), ClientCalls1165.phantomRoot(),
                ClientCalls1165.pufferfishBigRoot(), ClientCalls1165.pufferfishMidRoot(), ClientCalls1165.pufferfishSmallRoot(), ClientCalls1165.squidRoot()}) {
            assertTrue(root.getAllParts().count() > 1);
        }
    }

    @Test
    void aBakedRootPartTakes116Boxes() {
        ModelPart body = ClientCalls1165.quadrupedRoot(6, 0.0F).getChild("body");
        int before = body.cubes.size();
        Parts1165.addBox(body, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        assertTrue(body.cubes.size() == before + 1);
    }

    @Test
    void theHumanoidHeadHasItsHat() {
        assertTrue(new org.kylepitcock.legacyconnector.v1_16_5.client.HumanoidHeadModel1165().hat.cubes.size() == 1);
    }
}
