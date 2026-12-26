package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentHelper;
import legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentProtection;
import legacyconnector.v1_12_2.net.minecraft.enchantment.EnumEnchantmentType;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.EnchantmentCalls;
import org.kylebeep.legacyconnector.v1_12_2.entity.LivingSteps1122;

/** Protection and after-hit effects of mods' own enchantments, and the armour step of a hit, as the engine asks for them (#717). */
class EnchantmentCombat1122Test {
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

    private static class Ench extends Enchantment {
        private final String name;

        Ench(String id) {
            super(Rarity.COMMON, EnumEnchantmentType.ALL, EntityEquipmentSlot.values());
            name = id.substring(id.indexOf(':') + 1);
            setRegistryName(new ResourceLocation(id));
            Registries1122.ENCHANTMENTS.register(this);
        }

        @Override
        public int calcModifierDamage(int level, DamageSource source) {
            return level * 2;
        }

        @Override
        public void onUserHurt(EntityLivingBase user, Entity attacker, int level) {
            LOG.add(name + " hurt " + level);
        }

        @Override
        public void onEntityDamaged(EntityLivingBase user, Entity target, int level) {
            LOG.add(name + " hits " + level);
        }
    }

    private static class Fighter extends EntityZombie {
        Map<EntityEquipmentSlot, ItemStack> gear;

        Fighter() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }

        @Override
        public ItemStack getItemStackFromSlot(EntityEquipmentSlot slot) {
            return gear.getOrDefault(slot, ItemStack.EMPTY);
        }
    }

    private static ItemStack with(Enchantment e, int level) {
        ItemStack s = new ItemStack(Items.DIAMOND_SWORD);
        s.addEnchantment(e, level);
        return s;
    }

    @Test
    void armourAddsTheModsPointsAndNotVanillas() {
        Enchantment ward = new Ench("combattest:ward");
        Enchantment shell = new EnchantmentProtection(Enchantment.Rarity.COMMON, EnchantmentProtection.Type.ALL, EntityEquipmentSlot.CHEST);
        shell.setRegistryName(new ResourceLocation("combattest", "shell"));
        Registries1122.ENCHANTMENTS.register(shell);
        Enchantment replaced = new Ench("minecraft:combattest_replaced");
        assertEquals(6 + 4, Enchantments1122.protection(List.of(with(ward, 3), with(shell, 4), with(replaced, 5)), DamageSource.GENERIC),
                "vanilla's come from 1.21.1's data, a mod's subclass of a vanilla class counts once");
        assertEquals(10, EnchantmentHelper.getEnchantmentModifierDamage(List.of(with(replaced, 5)), DamageSource.GENERIC), "a mod's own call hears them all");
    }

    @Test
    void bothSidesAnswerOnceTheHurtOneFirst() throws Exception {
        Enchantment first = new Ench("combattest:first"), broken = new Ench("combattest:broken") {
            @Override
            public void onUserHurt(EntityLivingBase user, Entity attacker, int level) {
                throw new IllegalStateException("mod bug");
            }
        };
        Fighter hurt = bare(Fighter.class), attacker = bare(Fighter.class);
        hurt.gear = Map.of(EntityEquipmentSlot.MAINHAND, with(broken, 1), EntityEquipmentSlot.CHEST, with(first, 2));
        attacker.gear = Map.of(EntityEquipmentSlot.MAINHAND, with(first, 3));
        LOG.clear();
        Enchantments1122.afterHit(hurt, attacker);
        assertEquals(List.of("first hurt 2", "first hits 3"), LOG);
        LOG.clear();
        assertThrows(IllegalStateException.class, () -> EnchantmentHelper.applyThornEnchantments(hurt, attacker), "a mod's own call keeps its exception");
    }

    /** A view made before the item was enchanted shows the enchantment in its list. */
    @Test
    void theListOfAViewIsRefreshed() {
        new Ench("combattest:late");
        var modern = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD);
        ItemStack view = Stacks1122.view(modern);
        assertEquals(0, view.getEnchantmentTagList().tagCount());
        for (var e : EnchantmentRules1122Test.enchanted("combattest:late", 2).getTagEnchantments().entrySet()) modern.enchant(e.getKey(), e.getIntValue());
        assertEquals(1, view.getEnchantmentTagList().tagCount());
    }

    @Test
    void anUnhookedArmourStepKeepsTheModernResult() throws Exception {
        assertEquals(4.0F, LivingSteps1122.armour(bare(Fighter.class), DamageSource.GENERIC, 10.0F, 4.0F), 1.0E-5F);
        assertEquals(4.0F, LivingSteps1122.armour(bare(testentries.ToughZombie1122.class), DamageSource.GENERIC, 10.0F, 4.0F), "a mob's own armour rule already counted");
        assertEquals(10.0F, LivingSteps1122.armour(bare(Fighter.class), DamageSource.GENERIC, 10.0F, 10.0F), "nothing was left");
        assertTrue(Float.isNaN(LivingSteps1122.knownArmour(bare(Fighter.class), 5.0F)), "nothing stays behind after a step");
    }

    @Test
    void theOldRoll() {
        assertEquals(25, EnchantmentCalls.roll(40, n -> n - 1));
        assertEquals(13, EnchantmentCalls.roll(40, n -> 0));
        assertEquals(5, EnchantmentCalls.roll(10, n -> 0));
        assertEquals(0, EnchantmentCalls.roll(-3, n -> n - 1));
    }
}
