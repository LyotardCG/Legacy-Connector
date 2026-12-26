package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.kylebeep.legacyconnector.client.WorldQuestionScreen;
import org.kylebeep.legacyconnector.core.WorldQuestion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@code level.dat} is read and nothing of the world is written yet: where FML asked about blocks and items no mod has any more.
 * 1.20.1 reads it again when the world opens after a yes.
 */
@Mixin(WorldOpenFlows.class)
public abstract class WorldOpenFlowsMissingContentMixin {
    @Unique
    private boolean legacyconnector$answered;

    @Shadow(remap = false)
    private void doLoadLevel(Screen last, String name, boolean safeMode, boolean checkBackup, boolean confirmed) {
        throw new AssertionError();
    }

    @Inject(method = "doLoadLevel(Lnet/minecraft/client/gui/screens/Screen;Ljava/lang/String;ZZZ)V", remap = false, cancellable = true, at = @At(value = "INVOKE",
            shift = At.Shift.AFTER, target = "Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;readAdditionalLevelSaveData()V"))
    private void legacyconnector$ask(Screen last, String name, boolean safeMode, boolean checkBackup, boolean confirmed, CallbackInfo ci,
            @Local LevelStorageSource.LevelStorageAccess world) {
        WorldQuestion question = WorldQuestion.take();
        if (question == null || legacyconnector$answered) return;
        ci.cancel();
        WorldQuestionScreen.ask(question, world, () -> {
            legacyconnector$close(world);
            legacyconnector$answered = true;
            try {
                doLoadLevel(last, name, safeMode, checkBackup, confirmed);
            } finally {
                legacyconnector$answered = false;
            }
        }, () -> {
            legacyconnector$close(world);
            WorldQuestion.closed();
            Minecraft.getInstance().setScreen(last);
        });
    }

    @Unique
    private static void legacyconnector$close(LevelStorageSource.LevelStorageAccess world) {
        try {
            world.close();
        } catch (IOException e) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/MissingMappings").warn("The world did not close", e);
        }
    }
}
