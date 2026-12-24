package org.kylepitcock.legacyconnector.mixin;

import net.neoforged.neoforge.internal.RegistrationEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * NeoForge's window for changing an item's default components ({@code Item.modifyDefaultComponentsFrom}, open while ModifyDefaultComponentsEvent
 * runs), for a 1.20.1 mod that changes an item property stored there after that event ({@code DiggerSpeed1201}).
 */
@Mixin(RegistrationEvents.class)
public interface RegistrationEventsAccess {
    @Accessor("canModifyComponents")
    static void legacyconnector$setCanModifyComponents(boolean open) {
        throw new AssertionError();
    }
}
