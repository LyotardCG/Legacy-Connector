package org.kylebeep.legacyconnector.mixin;

import java.util.function.Consumer;
import net.minecraft.server.packs.repository.FolderRepositorySource;
import net.minecraft.server.packs.repository.Pack;
import org.kylebeep.legacyconnector.v1_19_2.migrate.PackConstructor1192;
import org.kylebeep.legacyconnector.v1_19_2.migrate.RepositorySource1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** The game's folder source in 1.18.2's shape too, so a mod's {@code instanceof FolderRepositorySource} on a source of the old type holds ({@code Packs1192}). */
@Mixin(FolderRepositorySource.class)
public abstract class FolderSourceLegacy1192Mixin implements RepositorySource1192 {
    @Shadow
    public abstract void loadPacks(Consumer<Pack> consumer);

    @Override
    public void loadPacks(Consumer<Pack> consumer, PackConstructor1192 constructor) {
        loadPacks(consumer);
    }
}
