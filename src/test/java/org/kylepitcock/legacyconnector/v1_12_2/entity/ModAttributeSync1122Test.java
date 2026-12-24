package org.kylepitcock.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.attributes.AttributeMap;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.attributes.AttributeModifier;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.attributes.IAttribute;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.attributes.IAttributeInstance;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.attributes.RangedAttribute;
import org.junit.jupiter.api.Test;

class ModAttributeSync1122Test {
    private static final UUID SPRINT = UUID.fromString("9ec1a5d4-8307-42c7-be99-8b42728af0da");

    @Test
    void aWatchedModAttributeReachesAClientThatNeverRegisteredIt() throws Exception {
        IAttribute speed = new RangedAttribute(null, "test.sprintSpeed", 1.0D, 0.0D, Double.MAX_VALUE).setShouldWatch(true);
        AttributeMap server = new AttributeMap();
        IAttributeInstance instance = server.registerAttribute(speed);
        instance.applyModifier(new AttributeModifier(SPRINT, "power", 1.05D, 0));
        assertTrue(server.getDirtyInstances().contains(instance), "a watched mod attribute that changed is sent");

        List<ModAttributeSync1122.Snapshot> got = new ArrayList<>();
        int id = ModAttributeSync1122.decode(ModAttributeSync1122.encode(42, server.getDirtyInstances()), got);
        assertEquals(42, id);

        AttributeMap client = new AttributeMap();
        ModAttributeSync1122.applyTo(client, got);
        IAttributeInstance mirrored = client.getAttributeInstanceByName("test.sprintSpeed");
        assertNotNull(mirrored, "1.12's client registered an attribute it did not know by name");
        assertEquals(instance.getAttributeValue(), mirrored.getAttributeValue(), 1e-9);
        assertEquals(1.05D, mirrored.getModifier(SPRINT).getAmount(), 1e-9);

        // a later update replaces the modifiers (the server took the power's modifier off)
        instance.removeModifier(SPRINT);
        got.clear();
        ModAttributeSync1122.decode(ModAttributeSync1122.encode(42, List.of(instance)), got);
        ModAttributeSync1122.applyTo(client, got);
        assertEquals(1.0D, client.getAttributeInstanceByName("test.sprintSpeed").getAttributeValue(), 1e-9);
    }

    @Test
    void anUnwatchedAttributeIsNotSent() {
        AttributeMap server = new AttributeMap();
        IAttributeInstance instance = server.registerAttribute(new RangedAttribute(null, "test.private", 0.0D, 0.0D, 10.0D));
        instance.setBaseValue(3.0D);
        assertTrue(server.getDirtyInstances().isEmpty());
    }
}
