package legacyconnector.v1_6_4.facade.forestry.api.storage;

import legacyconnector.v1_6_4.net.minecraft.util.Ids;
import legacyconnector.v1_7_10.forestry.api.storage.EnumBackpackType;
import legacyconnector.v1_7_10.forestry.api.storage.IBackpackDefinition;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import org.kylebeep.legacyconnector.compat.forestry.OldBackpackDefinition;
import org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods;

/** Facade of the bridged Forestry API's {@code IBackpackInterface} for 1.4.7 to 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class IBackpackInterface {
    private IBackpackInterface() {}

    /**
     * {@code addBackpack(itemId, definition, type)}: the id went to the backpack item's constructor, so the item sits at {@code 256 + itemId}.
     * An interface of that version's own (the original Forestry hosted) gets the call as is.
     */
    public static Item addBackpack(legacyconnector.v1_7_10.forestry.api.storage.IBackpackInterface self, int itemId, IBackpackDefinition definition, EnumBackpackType type) {
        java.lang.reflect.Method own = OwnLegacyMethods.find(self, "addBackpack", int.class, IBackpackDefinition.class, EnumBackpackType.class);
        if (own != null) return (Item) OwnLegacyMethods.invoke(own, self, itemId, definition, type);
        Item item = self.addBackpack(OldBackpackDefinition.of(definition), type);
        if (item != null) Ids.claimItem(item, itemId);
        return item;
    }
}
