package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.world.level.WorldDataConfiguration;
import org.kylebeep.legacyconnector.v1_19_2.client.CreateWorldPacks1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** As {@link CreateWorldPacksInvoker1192}, on the screen's state. */
@Mixin(WorldCreationUiState.class)
public interface WorldCreationStateInvoker1192 extends CreateWorldPacks1192.State {
    @Override
    @Invoker("tryUpdateDataConfiguration")
    boolean legacyconnector$tryUpdateDataConfiguration(WorldDataConfiguration config);
}
