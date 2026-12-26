package org.kylebeep.legacyconnector.compat.forestry;

import java.lang.reflect.Method;
import java.util.List;
import legacyconnector.v1_7_10.forestry.api.storage.IBackpackDefinition;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods;

/**
 * A backpack definition written against Forestry's API of 1.4.7 to 1.6.4 as a 1.7.10 one: its name took no stack ({@code getName()}) and its
 * item check named the player ({@code isValidItem(EntityPlayer, ItemStack)}). The player is null: Forestry's modern filter has none to give.
 */
public final class OldBackpackDefinition implements IBackpackDefinition {
    private final IBackpackDefinition definition;
    private final Method name;
    private final Method valid;

    private OldBackpackDefinition(IBackpackDefinition definition, Method name, Method valid) {
        this.definition = definition;
        this.name = name;
        this.valid = valid;
    }

    /** The definition itself when it is a 1.7.10 one. */
    public static IBackpackDefinition of(IBackpackDefinition definition) {
        Method name = OwnLegacyMethods.find(definition, "getName");
        Method valid = OwnLegacyMethods.find(definition, "isValidItem", EntityPlayer.class, ItemStack.class);
        return name == null && valid == null ? definition : new OldBackpackDefinition(definition, name, valid);
    }

    @Override
    public String getKey() {
        return definition.getKey();
    }

    @Override
    public String getName(ItemStack backpack) {
        return name != null ? (String) OwnLegacyMethods.invoke(name, definition) : definition.getName(backpack);
    }

    @Override
    public int getPrimaryColour() {
        return definition.getPrimaryColour();
    }

    @Override
    public int getSecondaryColour() {
        return definition.getSecondaryColour();
    }

    @Override
    public void addValidItem(ItemStack stack) {
        definition.addValidItem(stack);
    }

    @Override
    @SuppressWarnings("rawtypes")
    public void addValidItems(List stacks) {
        for (Object stack : stacks) definition.addValidItem((ItemStack) stack);
    }

    @Override
    public boolean isValidItem(ItemStack stack) {
        return valid != null ? (Boolean) OwnLegacyMethods.invoke(valid, definition, null, stack) : definition.isValidItem(stack);
    }
}
