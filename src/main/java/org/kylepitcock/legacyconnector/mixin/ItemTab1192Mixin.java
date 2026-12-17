package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.item.Item;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.LegacyCreativeModeTab1192;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.Tabs1192;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.19.2 items took their creative tab from {@code Item.Properties.tab(...)}; 1.21.1 items do not keep their Properties. The tab a translated
 * 1.19.2 mod set on the properties ({@link Tabs1192#tab}) is passed to the item made from them here. Returns at once when no 1.19.2 mod set a tab.
 * The item keeps it in 1.19.2's {@code category} field, typed with the legacy tab class 1.19.2 mods' {@code CreativeModeTab} becomes, so a mod that
 * finds that field by reflection (by its type or name) and sets it after construction moves the item into the tab like it did on 1.19.2.
 */
@Mixin(Item.class)
public abstract class ItemTab1192Mixin implements Tabs1192.Category {
    @Unique
    private LegacyCreativeModeTab1192 category;

    @Override
    public LegacyCreativeModeTab1192 legacyconnector$category() {
        return category;
    }

    @Override
    public void legacyconnector$setCategory(LegacyCreativeModeTab1192 tab) {
        category = tab;
    }

    @Inject(method = "<init>", at = @At("TAIL"), require = 0)
    private void legacyconnector$legacyTab(Item.Properties properties, CallbackInfo ci) {
        Tabs1192.onItemCreated((Item) (Object) this, properties);
    }
}
