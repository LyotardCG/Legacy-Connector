package org.kylepitcock.legacyconnector.mixin;

import java.util.Optional;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.19.2's {@code Items.ifPart2(value)} (the creative tab of the bundle, a "part 2" item: empty unless a mod's injection opens it), put back so 1.19.2 mods'
 * injections into it still have a target ({@code E} row of {@code forward/1.20.1/mixin-targets.tsv}). 1.19.3 replaced it with the bundle feature flag,
 * which only gates the creative listing; the layer asks this method when the tools tab is built ({@code Bundle1192}).
 */
@Mixin(value = Items.class, priority = 100)
public abstract class ItemsIfPart2Legacy1192Mixin {
    private static <T> Optional<T> ifPart2(T value) {
        return Optional.empty();
    }
}
