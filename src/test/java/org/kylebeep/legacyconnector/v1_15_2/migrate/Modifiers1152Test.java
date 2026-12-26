package org.kylebeep.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_13_2.migrate.Entity1132;
import org.kylebeep.legacyconnector.v1_20_1.migrate.HolderCompat;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyAttributeModifier1201;

/** Which attribute modifiers of 1.13.2 to 1.15.2 mods an entity's save keeps. */
class Modifiers1152Test {
    private static final UUID ID = UUID.fromString("0b7e2a1c-5d43-4f0e-9a68-2f1c7d9e4b35");

    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static AttributeModifier hearts() {
        return HolderCompat.newModifier(ID, "hearts", 4, Operation.ADD_VALUE);
    }

    private static AttributeInstance health(AttributeMap map) {
        return map.getInstance(Attributes.MAX_HEALTH);
    }

    private static AttributeMap reloaded(AttributeMap map) {
        AttributeMap loaded = AttributeNames1152.newMap();
        loaded.load(map.save());
        return loaded;
    }

    @Test
    void aModifierIsSavedByDefault() {
        AttributeMap map = AttributeNames1152.newMap();
        AttributeModifier m = hearts();
        assertTrue(Modifiers1152.isSerializable(m));
        Modifiers1152.addModifier(health(map), m);
        assertEquals(24, health(map).getValue());
        AttributeMap loaded = reloaded(map);
        assertEquals(24, health(loaded).getValue());
        assertTrue(Modifiers1152.isSerializable(HolderCompat.getModifier(health(loaded), ID)));
        assertEquals(24, health(reloaded(loaded)).getValue());
    }

    @Test
    void setSerializeFalseKeepsItOutOfTheSave() {
        AttributeMap map = AttributeNames1152.newMap();
        AttributeModifier m = hearts();
        assertSame(m, Modifiers1152.setSerialize(m, false));
        assertFalse(Modifiers1152.isSerializable(m));
        assertTrue(Modifiers1152.isSerializable(hearts()), "an equal modifier has its own flag");
        Modifiers1152.addModifier(health(map), m);
        assertEquals(24, health(map).getValue());
        assertEquals(20, health(reloaded(map)).getValue());
        assertTrue(Modifiers1152.isSerializable(Modifiers1152.setSerialize(m, true)));
    }

    @Test
    void aSecondOneWithTheSameIdIsRefusedAsBefore() {
        AttributeMap map = AttributeNames1152.newMap();
        Modifiers1152.addModifier(health(map), hearts());
        assertThrows(IllegalArgumentException.class, () -> Modifiers1152.addModifier(health(map), hearts()));
        AttributeInstance loaded = health(reloaded(map));
        assertTrue(HolderCompat.hasModifier(loaded, hearts()));
        // what a mod does at login: remove its own, add it again
        HolderCompat.removeModifier(loaded, ID);
        Modifiers1152.addModifier(loaded, hearts());
        assertEquals(24, loaded.getValue());
    }

    @Test
    void aMapByNameReplacesAndIsSaved() {
        AttributeMap map = AttributeNames1152.newMap();
        Multimap<String, AttributeModifier> modifiers = HashMultimap.create();
        modifiers.put("generic.maxHealth", hearts());
        modifiers.put("no.such.attribute", hearts());
        Modifiers1152.addModifiers(map, modifiers);
        Modifiers1152.addModifiers(map, modifiers);
        assertEquals(24, health(map).getValue());
        assertEquals(24, health(reloaded(map)).getValue());
    }

    @Test
    void twoOfTheSameNameLiveSideBySide() {
        AttributeMap map = AttributeNames1152.newMap();
        AttributeModifier a = Modifiers1152.named("bonus", 1, Operation.ADD_VALUE), b = Entity1132.modifier("bonus", 2, 0);
        assertNotEquals(a.id(), b.id());
        Modifiers1152.addModifier(health(map), a);
        Modifiers1152.addModifier(health(map), b);
        assertEquals(23, health(reloaded(map)).getValue());
    }

    /** A mod's own modifier class; the flag set in its constructor, as mods do. */
    private static final class Own extends LegacyAttributeModifier1201 {
        Own(boolean save) {
            super(ID, "own", 6, Operation.ADD_VALUE);
            Modifiers1152.setSerialize(this, save);
        }
    }

    @Test
    void aModsOwnModifierClass() {
        AttributeMap map = AttributeNames1152.newMap();
        AttributeModifier m = LegacyAttributeModifier1201.record(new Own(false));
        assertFalse(Modifiers1152.isSerializable(m));
        Modifiers1152.addModifier(health(map), m);
        assertEquals(26, health(map).getValue());
        assertEquals(20, health(reloaded(map)).getValue());
        HolderCompat.removeModifier(health(map), ID);
        Modifiers1152.addModifier(health(map), Modifiers1152.setSerialize(m, true));
        assertEquals(26, health(reloaded(map)).getValue());
        AttributeModifier never = LegacyAttributeModifier1201.record(new LegacyAttributeModifier1201(ID, "never", 1, Operation.ADD_VALUE) {
            @Override
            public boolean isSerializable() {
                return false;
            }
        });
        assertFalse(Modifiers1152.isSerializable(never));
    }
}
