package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityBoat;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItemFrame;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityXPOrb;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySpellcasterIllager;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.init.MobEffects;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Collector1122;
import testmod1122.HostHooks1122;

/** What a mod's own orb, frame, illager, boat and food get when they call 1.12.2's own methods. */
class OwnMethods1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static <T extends Entity> T in(World world, T entity) throws ReflectiveOperationException {
        Allocated.set(entity, Entity.class, "mcc$local_world", world);
        return entity;
    }

    @Test
    void theFoodsEffectIsGivenByTheHook() throws ReflectiveOperationException {
        var world = new HostHooks1122.OneBiomeWorld();
        var food = new Collector1122.Food();
        food.setPotionEffect(new PotionEffect(MobEffects.NAUSEA, 200, 1), 1.0F);
        var eater = Collector1122.make();
        food.eaten(ItemStack.EMPTY, world, eater);
        assertEquals(1, eater.effects.size());
        assertSame(MobEffects.NAUSEA, eater.effects.get(0).getPotion());
        assertEquals(200, eater.effects.get(0).getDuration());
        assertEquals(1, eater.effects.get(0).getAmplifier());
        assertNotNull(food.mcc$componentEffect(), "nobody overrides the hook: the modern component gives the effect");
        food.setPotionEffect(new PotionEffect(MobEffects.NAUSEA, 200, 1), 0.0F);
        food.eaten(ItemStack.EMPTY, world, eater);
        assertEquals(1, eater.effects.size(), "by chance");
    }

    @Test
    void anOverrideWithoutSuperTakesTheEffectAway() throws ReflectiveOperationException {
        var plain = new Collector1122.PlainFood();
        plain.setPotionEffect(new PotionEffect(MobEffects.NAUSEA, 200, 1), 1.0F);
        assertNull(plain.mcc$componentEffect(), "not given by the modern component either");
        var eater = Collector1122.make();
        plain.eaten(ItemStack.EMPTY, new HostHooks1122.OneBiomeWorld(), eater);
        assertEquals(List.of(), eater.effects);
    }

    private static final class ModOrb extends EntityXPOrb {
        ModOrb() {
            super((World) null);
        }

        boolean dead;

        @Override
        public void setDead() {
            dead = true;
        }
    }

    @Test
    void aModsOrbIsTaken() throws ReflectiveOperationException {
        var orb = in(new HostHooks1122.OneBiomeWorld(), new ModOrb());
        EntityXPOrb.mcc$set$xpValue(orb, 7);
        var player = Collector1122.make();
        EntityXPOrb.mcc$set$delayBeforeCanPickup(orb, 3);
        orb.onCollideWithPlayer(player);
        assertEquals(0, player.experience, "not yet");
        assertFalse(orb.dead);
        EntityXPOrb.mcc$set$delayBeforeCanPickup(orb, 0);
        orb.onCollideWithPlayer(player);
        assertEquals(7, player.experience);
        assertEquals(List.of(orb), player.picked);
        assertTrue(orb.dead);
    }

    private static final class ModFrame extends EntityItemFrame {
        final List<SoundEvent> sounds = new ArrayList<>();

        ModFrame() {
            super((World) null);
        }

        @Override
        public void playSound(SoundEvent sound, float volume, float pitch) {
            sounds.add(sound);
        }
    }

    @Test
    void aModsFrameTakesTheItemAndTurnsIt() throws ReflectiveOperationException {
        var frame = in(new HostHooks1122.OneBiomeWorld(), new ModFrame());
        var player = Collector1122.make();
        assertTrue(frame.processInitialInteract(player, EnumHand.MAIN_HAND));
        assertTrue(frame.getDisplayedItem().isEmpty(), "an empty hand puts nothing in");
        player.held = new ItemStack(Items.STICK, 3);
        assertTrue(frame.processInitialInteract(player, EnumHand.MAIN_HAND));
        assertSame(Items.STICK, frame.getDisplayedItem().getItem());
        assertEquals(1, frame.getDisplayedItem().getCount());
        assertEquals(2, player.held.getCount());
        assertEquals(0, frame.getRotation());
        for (int turn = 1; turn <= 8; turn++) {
            frame.processInitialInteract(player, EnumHand.MAIN_HAND);
            assertEquals(turn % 8, frame.getRotation());
        }
        assertEquals(2, player.held.getCount(), "turning costs nothing");
        assertEquals(9, frame.sounds.size());
    }

    private static final class Caster extends EntitySpellcasterIllager {
        Caster() {
            super((World) null);
        }

        int step(int ticks) {
            spellTicks = ticks;
            updateAITasks();
            return spellTicks;
        }
    }

    @Test
    void aSpellRunsOut() {
        var caster = new Caster();
        assertEquals(1, caster.step(2));
        assertEquals(0, caster.step(1));
        assertEquals(0, caster.step(0));
    }

    @Test
    void aBoatHoldsItsRidersViewWithin105Degrees() {
        var boat = new EntityBoat((World) null);
        var rider = new ModOrb();
        Entity.mcc$set$rotationYaw(boat, 10);
        Entity.mcc$set$rotationYaw(rider, 160);
        Entity.mcc$set$prevRotationYaw(rider, 150);
        boat.applyOrientationToEntity(rider);
        assertEquals(115, Entity.mcc$get$rotationYaw(rider), 1e-3);
        assertEquals(105, Entity.mcc$get$prevRotationYaw(rider), 1e-3);
        Entity.mcc$set$rotationYaw(rider, 50);
        boat.applyOrientationToEntity(rider);
        assertEquals(50, Entity.mcc$get$rotationYaw(rider), 1e-3, "within the range nothing changes");
    }
}
