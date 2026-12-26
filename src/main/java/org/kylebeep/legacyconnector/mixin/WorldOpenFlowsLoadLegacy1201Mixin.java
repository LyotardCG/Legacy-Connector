package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.WorldStem;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.kylebeep.legacyconnector.v1_18_2.client.WorldLoads1182;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ConnectionCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.19 to 1.20.1's private {@code WorldOpenFlows.doLoadLevel(lastScreen, levelId, safeMode, askForBackup)}, for mods that open a world without the
 * "experimental settings" question. 1.21.1 splits the opening into steps and always asks; the steps are the same, so a world opened this way takes them
 * and answers that one question with "continue".
 *
 * <p>Forge 1.20.1 had {@code doLoadLevel(lastScreen, levelId, safeMode, askForBackup, confirmWarning)} behind it, which every opened world passed and
 * whose arguments mods change (a mod that shows a world behind the title screen sets {@code confirmWarning}). It is here again, asked at the same place
 * with the arguments {@code loadLevel} gave it. Difference: 1.21.1 chooses safe mode itself, from what failed to load, so a changed {@code safeMode} does
 * nothing. Merged before the mods' own mixins (priority).
 */
@Mixin(value = WorldOpenFlows.class, priority = 100)
public abstract class WorldOpenFlowsLoadLegacy1201Mixin implements ConnectionCompat.LegacyWorldOpener {
    @Unique
    private boolean legacyconnector$noBackupQuestion;
    @Unique
    private boolean legacyconnector$confirmWarning;
    /** The body of {@code doLoadLevel} ran: no hook at its head cancelled it. */
    @Unique
    private boolean legacyconnector$loads;
    /** The screen the world was opened from (1.21.1 takes an action for the way back instead). */
    @Unique
    private Screen legacyconnector$lastScreen;

    @Shadow
    private LevelStorageSource.LevelStorageAccess createWorldAccess(String levelName) {
        throw new AssertionError();
    }

    @Shadow
    private void openWorldLoadLevelData(LevelStorageSource.LevelStorageAccess levelStorage, Runnable onFail) {
        throw new AssertionError();
    }

    @SuppressWarnings("SameParameterValue")
    private void doLoadLevel(Screen lastScreen, String levelId, boolean safeMode, boolean askForBackup, boolean confirmWarning) {
        this.legacyconnector$noBackupQuestion = !askForBackup;
        this.legacyconnector$confirmWarning = confirmWarning;
        this.legacyconnector$loads = true;
    }

    @Inject(method = "openWorld", at = @At("HEAD"))
    private void legacyconnector$rememberScreen(String levelId, Runnable onFail, CallbackInfo ci) {
        this.legacyconnector$lastScreen = Minecraft.getInstance().screen;
    }

    @Inject(method = "openWorld", cancellable = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/worldselection/WorldOpenFlows;createWorldAccess(Ljava/lang/String;)Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;"))
    private void legacyconnector$passDoLoadLevel(String levelId, Runnable onFail, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        Screen message = minecraft.screen;
        this.legacyconnector$loads = false;
        // 1.18.2's Minecraft.doLoadLevel first, whose hooks can also turn the question off
        Screen lastScreen = this.legacyconnector$lastScreen;
        WorldLoads1182.Host host = (WorldLoads1182.Host) minecraft;
        WorldLoads1182 loads = host.legacyconnector$worldLoads();
        if (loads.pass(host, levelId, false, asks -> this.legacyconnector$open(lastScreen, levelId, false, asks, onFail))) {
            this.doLoadLevel(lastScreen, levelId, false, loads.asks(), false);
        }
        if (this.legacyconnector$loads) return;
        // 1.21.1's openWorld has put its "reading world data" message up by now. In 1.20.1 only the world list did that, before it asked for the world
        // (WorldListEntry.loadWorld); every other caller kept its screen when a hook stopped the opening. A screen the hook opened stays.
        if (minecraft.screen == message && !(this.legacyconnector$lastScreen instanceof SelectWorldScreen)) minecraft.setScreen(this.legacyconnector$lastScreen);
        ci.cancel();
    }

    /** A world made without the create screen (a mod's {@code createLevel}, the demo) passed 1.18.2's method too, before its folder is made. */
    @Inject(method = "createFreshLevel", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$passCreation(String levelId, LevelSettings settings, WorldOptions options, Function<RegistryAccess, WorldDimensions> dimensions,
            Screen lastScreen, CallbackInfo ci) {
        WorldLoads1182.Host host = (WorldLoads1182.Host) Minecraft.getInstance();
        if (!host.legacyconnector$worldLoads().pass(host, levelId, true,
                asks -> ((WorldOpenFlows) (Object) this).createFreshLevel(levelId, settings, options, dimensions, lastScreen))) ci.cancel();
    }

    /** Forge 1.20.1 marked the loaded world data as confirmed, which skips the question now and is saved with the world. */
    @Inject(method = "openWorldCheckWorldStemCompatibility", at = @At("HEAD"))
    private void legacyconnector$confirmWarning(LevelStorageSource.LevelStorageAccess levelStorage, WorldStem worldStem, PackRepository packRepository, Runnable onFail,
            CallbackInfo ci) {
        if (this.legacyconnector$confirmWarning && worldStem.worldData() instanceof PrimaryLevelData data) data.withConfirmedWarning(true);
    }

    /** What {@code openWorld} does, without its head, where the mods' own {@code loadLevel} hooks sit: they are the callers. */
    @Override
    public void legacyconnector$open(Screen lastScreen, String levelId, boolean safeMode, boolean askForBackup, Runnable onFail) {
        this.legacyconnector$loads = false;
        this.doLoadLevel(lastScreen, levelId, safeMode, askForBackup, false);
        if (!this.legacyconnector$loads) return;
        LevelStorageSource.LevelStorageAccess access = this.createWorldAccess(levelId);
        if (access != null) this.openWorldLoadLevelData(access, onFail);
    }

    @WrapOperation(method = "openWorldCheckWorldStemCompatibility", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/worldselection/WorldOpenFlows;askForBackup(Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;ZLjava/lang/Runnable;Ljava/lang/Runnable;)V"))
    private void legacyconnector$askForBackup(WorldOpenFlows self, LevelStorageSource.LevelStorageAccess levelStorage, boolean customized, Runnable loadLevel,
            Runnable onCancel, Operation<Void> original) {
        if (this.legacyconnector$noBackupQuestion) loadLevel.run();
        else original.call(self, levelStorage, customized, loadLevel, onCancel);
    }
}
