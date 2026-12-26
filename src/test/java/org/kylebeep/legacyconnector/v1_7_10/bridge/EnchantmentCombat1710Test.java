package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_7_10.net.minecraft.enchantment.EnumEnchantmentType;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.DamageSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Protection and after-hit effects of 1.7.10 mods' own enchantments as the engine asks for them (#717). */
class EnchantmentCombat1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @SuppressWarnings("unchecked")
    private static <T> T bare(Class<T> type) throws Exception {
        var unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        return (T) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(type); // an entity without a world
    }

    private static final List<String> LOG = new ArrayList<>();

    private static final class Ench extends Enchantment {
        Ench(int id) {
            super(id, 1, EnumEnchantmentType.all);
        }

        @Override
        public int calcModifierDamage(int level, DamageSource source) {
            return level * 2;
        }

        @Override
        public void func_151367_b(EntityLivingBase user, Entity attacker, int level) {
            LOG.add("hurt " + level);
        }

        @Override
        public void func_151368_a(EntityLivingBase user, Entity target, int level) {
            LOG.add("hits " + level);
        }
    }

    private static final class Mob extends EntityZombie {
        ItemStack[] gear;

        Mob() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }

        @Override
        public ItemStack getEquipmentInSlot(int slot) {
            return gear[slot];
        }
    }

    private static final class Fighter extends EntityPlayer {
        ItemStack[] gear;

        Fighter() {
            super(null, null);
        }

        @Override
        public ItemStack getEquipmentInSlot(int slot) {
            return gear[slot];
        }

        @Override
        public ItemStack getHeldItem() {
            return gear[0];
        }
    }

    private static ItemStack with(Enchantment e, int level) {
        ItemStack s = ItemStack.mcc$wrap(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
        s.addEnchantment(e, level);
        return s;
    }

    @Test
    void armourAddsTheModsPointsRolledAndNotVanillas() {
        Enchantment ward = new Ench(210);
        for (int i = 0; i < 200; i++) {
            int points = Enchantments1710.protection(new ItemStack[] {with(ward, 5), null, with(Enchantment.protection, 4)}, DamageSource.generic);
            assertTrue(points >= 5 && points <= 10, "10 points roll between half and all: " + points);
        }
        assertEquals(0, Enchantments1710.protection(new ItemStack[] {with(Enchantment.protection, 4)}, DamageSource.generic));
    }

    @Test
    void eachPieceAnswersOnceTheHurtSideFirst() throws Exception {
        Enchantment e = new Ench(211);
        Mob mob = bare(Mob.class);
        mob.gear = new ItemStack[] {with(e, 1), null, null, with(e, 2), null};
        Fighter player = bare(Fighter.class);
        player.gear = new ItemStack[] {with(e, 3), null, null, null, with(e, 4)};
        LOG.clear();
        Enchantments1710.afterHit(mob, player);
        assertEquals(List.of("hurt 1", "hurt 2", "hits 4", "hits 3"), LOG);
        LOG.clear();
        Enchantments1710.afterHit(player, mob);
        assertEquals(List.of("hurt 4", "hits 1", "hits 2"), LOG, "a player's held item answers only a player's hit");
        assertEquals(4, player.getLastActiveItems().length);
    }
}
