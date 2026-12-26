package org.kylebeep.legacyconnector.mixin;

import com.mojang.datafixers.util.Pair;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.level.WorldDataConfiguration;
import org.kylebeep.legacyconnector.v1_19_2.client.CreateWorldPacks1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The create world screen's own data pack methods, for {@link CreateWorldPacks1192}. */
@Mixin(CreateWorldScreen.class)
public interface CreateWorldPacksInvoker1192 extends CreateWorldPacks1192.Screen {
    @Override
    @Invoker("getDataPackSelectionSettings")
    Pair<Path, PackRepository> legacyconnector$packSettings(WorldDataConfiguration config);

    @Override
    @Invoker("applyNewPackConfig")
    void legacyconnector$applyNewPackConfig(PackRepository repository, WorldDataConfiguration config, Consumer<WorldDataConfiguration> onAbort);

    @Override
    @Invoker("openDataPackSelectionScreen")
    void legacyconnector$openDataPackSelectionScreen(WorldDataConfiguration config);
}
