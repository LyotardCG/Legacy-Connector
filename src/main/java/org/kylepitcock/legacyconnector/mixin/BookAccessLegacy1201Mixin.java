package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyBookAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.20.1's {@code BookViewScreen.BookAccess} was an interface with a class per book ({@code WrittenBookAccess(stack)}, {@code WritableBookAccess(stack)});
 * 1.21.1's is one record made by {@code BookAccess.fromItem(stack)}. The record is a {@link LegacyBookAccess} here, so mod code that reads a screen's
 * book access gets the object the screen shows (and the interfaces a mod's mixin of the old class added to it). A mixin of the written book class
 * applies to the record ({@code I} row of {@code forward/1.20.1/mixin-targets.tsv}); its constructor work goes to {@link #lc$fromItem}, put back
 * here and called where 1.21.1 makes the access of a written book ({@code K} row). Applied before mods' mixins (priority).
 */
@Mixin(value = BookViewScreen.BookAccess.class, priority = 100)
public abstract class BookAccessLegacy1201Mixin implements LegacyBookAccess, LegacyBookAccess.Made {
    @Override
    public FormattedText getPageRaw(int index) {
        java.util.List<net.minecraft.network.chat.Component> pages = ((BookViewScreen.BookAccess) (Object) this).pages();
        return index >= 0 && index < pages.size() ? pages.get(index) : FormattedText.EMPTY;
    }

    @Override
    public void lc$fromItem(ItemStack stack) {
    }

    @Inject(method = "fromItem", at = @At("RETURN"))
    private static void legacyconnector$made(ItemStack stack, CallbackInfoReturnable<BookViewScreen.BookAccess> cir) {
        Object made = cir.getReturnValue();
        if (made instanceof LegacyBookAccess.Made m && stack.has(DataComponents.WRITTEN_BOOK_CONTENT)) m.lc$fromItem(stack);
    }
}
