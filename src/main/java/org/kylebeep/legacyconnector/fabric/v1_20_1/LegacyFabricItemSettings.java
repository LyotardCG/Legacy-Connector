package org.kylebeep.legacyconnector.fabric.v1_20_1;

import net.fabricmc.fabric.api.item.v1.CustomDamageHandler;
import net.fabricmc.fabric.api.item.v1.EquipmentSlotProvider;
import net.fabricmc.fabric.api.item.v1.FabricItem;
import net.minecraft.world.flag.FeatureFlag;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MiscCompat;

/**
 * Fabric API's {@code FabricItemSettings}, removed in 1.20.5 (its two own settings are methods of {@code Item.Properties} there). Its methods keep Fabric's
 * names; the vanilla ones return this type as they did, so a mod's subclass may override either.
 */
public class LegacyFabricItemSettings extends Item.Properties implements FabricItem.Settings {
    @Override
    public LegacyFabricItemSettings equipmentSlot(EquipmentSlotProvider provider) {
        FabricItem.Settings.super.equipmentSlot(provider);
        return this;
    }

    @Override
    public LegacyFabricItemSettings customDamage(CustomDamageHandler handler) {
        FabricItem.Settings.super.customDamage(handler);
        return this;
    }

    @Override
    public LegacyFabricItemSettings food(FoodProperties food) {
        super.food(food);
        return this;
    }

    public LegacyFabricItemSettings maxCount(int count) {
        super.stacksTo(count);
        return this;
    }

    @Override
    public LegacyFabricItemSettings stacksTo(int count) {
        return maxCount(count);
    }

    /** Only when no durability was set, as the vanilla {@code defaultDurability} did. */
    public LegacyFabricItemSettings maxDamageIfAbsent(int damage) {
        MiscCompat.defaultDurability(this, damage);
        return this;
    }

    public LegacyFabricItemSettings maxDamage(int damage) {
        if (damage > 0) super.durability(damage);
        else MiscCompat.durability(this, damage); // 0 meant no durability and a stack size of one
        return this;
    }

    @Override
    public LegacyFabricItemSettings durability(int damage) {
        return maxDamage(damage);
    }

    public LegacyFabricItemSettings recipeRemainder(Item remainder) {
        super.craftRemainder(remainder);
        return this;
    }

    @Override
    public LegacyFabricItemSettings craftRemainder(Item remainder) {
        return recipeRemainder(remainder);
    }

    @Override
    public LegacyFabricItemSettings rarity(Rarity rarity) {
        super.rarity(rarity);
        return this;
    }

    public LegacyFabricItemSettings fireproof() {
        super.fireResistant();
        return this;
    }

    @Override
    public LegacyFabricItemSettings fireResistant() {
        return fireproof();
    }

    public LegacyFabricItemSettings requires(FeatureFlag... features) {
        super.requiredFeatures(features);
        return this;
    }

    @Override
    public LegacyFabricItemSettings requiredFeatures(FeatureFlag... features) {
        return requires(features);
    }
}
