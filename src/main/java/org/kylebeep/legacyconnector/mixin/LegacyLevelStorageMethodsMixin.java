package org.kylebeep.legacyconnector.mixin;

import com.mojang.datafixers.DataFixer;
import java.nio.file.Path;
import java.util.function.BiFunction;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyLevelData1201;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.20.1's {@code LevelStorageSource.readLevelData(levelDirectory, reader)}, put back so 1.20.1 injections into it still have a target ({@code E} row of
 * {@code forward/1.20.1/mixin-targets.tsv}); applied before mods' mixins (priority). It is asked where 1.21.1 reads level.dat
 * ({@code LevelStorageAccessLegacy1201Mixin}); the world itself is read by 1.21.1's own code, so the put-back reads nothing and answers null.
 */
@Mixin(value = LevelStorageSource.class, priority = 100)
public abstract class LegacyLevelStorageMethodsMixin implements LegacyLevelData1201 {
    private <T> T readLevelData(LevelStorageSource.LevelDirectory directory, BiFunction<Path, DataFixer, T> reader) {
        return null;
    }

    @Override
    public void lc$readLevelData(LevelStorageSource.LevelDirectory directory) {
        readLevelData(directory, (path, fixer) -> null);
    }
}
