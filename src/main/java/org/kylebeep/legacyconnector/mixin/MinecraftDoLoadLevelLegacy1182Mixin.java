package org.kylebeep.legacyconnector.mixin;

import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.kylebeep.legacyconnector.v1_18_2.client.ExperimentalDialogType1182;
import org.kylebeep.legacyconnector.v1_18_2.client.WorldLoads1182;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ConnectionCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Forge 1.18.2's private {@code Minecraft.doLoadLevel}, for mods that check something before a world opens, stop it and go on later (a mod's screen about
 * its broken configs): {@link WorldLoads1182}. Merged before the mods' own mixins (priority).
 */
@Mixin(value = Minecraft.class, priority = 100)
public abstract class MinecraftDoLoadLevelLegacy1182Mixin implements WorldLoads1182.Host {
    @Unique
    private final WorldLoads1182 legacyconnector$worldLoads = new WorldLoads1182();

    private void doLoadLevel(String levelId, Function<?, ?> dataPacks, Function<?, ?> worldData, boolean safeMode, ExperimentalDialogType1182 dialog, boolean creating) {
        Minecraft self = (Minecraft) (Object) this;
        // a world that cannot be opened went back to setScreen(null), which is the title screen without a level
        Runnable back = () -> self.setScreen(new TitleScreen());
        this.legacyconnector$worldLoads.body(levelId, dialog, creating, asks -> ((ConnectionCompat.LegacyWorldOpener) self.createWorldOpenFlows())
                .legacyconnector$open(self.screen, levelId, safeMode, asks, back));
    }

    @Override
    public WorldLoads1182 legacyconnector$worldLoads() {
        return this.legacyconnector$worldLoads;
    }

    @Override
    public void legacyconnector$doLoadLevel(String levelId, Function<?, ?> dataPacks, Function<?, ?> worldData, boolean safeMode, ExperimentalDialogType1182 dialog,
            boolean creating) {
        this.doLoadLevel(levelId, dataPacks, worldData, safeMode, dialog, creating);
    }
}
