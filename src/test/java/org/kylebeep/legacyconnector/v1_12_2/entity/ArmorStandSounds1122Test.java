package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityArmorStand;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** EntityArmorStand of 1.12.2 answers with the stand's own sounds, for any height of the fall. */
class ArmorStandSounds1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void aStandHasItsOwnSounds() throws ReflectiveOperationException {
        var stand = new EntityArmorStand(new ArmorStand(EntityType.ARMOR_STAND, BlocksLevel.of(Map.of()))) {};
        assertSame(SoundEvents.ARMOR_STAND_HIT, Sounds1122.modern(stand.mcc$hurtSound(DamageSource.GENERIC)));
        assertSame(SoundEvents.ARMOR_STAND_BREAK, Sounds1122.modern(stand.mcc$deathSound()));
        assertSame(SoundEvents.ARMOR_STAND_FALL, Sounds1122.modern(stand.mcc$fallSound(4)));
        assertSame(SoundEvents.ARMOR_STAND_FALL, Sounds1122.modern(stand.mcc$fallSound(5)));
    }
}
