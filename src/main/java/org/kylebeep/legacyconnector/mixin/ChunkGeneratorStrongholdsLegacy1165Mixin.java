package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.chunk.ChunkGenerator;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;
import org.kylebeep.legacyconnector.v1_16_5.migrate.Strongholds1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * 1.16.5's {@code ChunkGenerator.generateStrongholds()}: chose the places of the vanilla strongholds. Mods with their own stronghold cancel it. 1.18.2 and
 * later choose them per level in the structure state, so the method is put back ({@code E} row of {@code mixin-targets.tsv}) and asked, only when a mixin
 * hooks it, before a level's state places any ({@link ChunkMapStrongholdsLegacy1165Mixin}): a hook that cancels it leaves the level without them.
 */
@Mixin(value = ChunkGenerator.class, priority = 100)
public abstract class ChunkGeneratorStrongholdsLegacy1165Mixin implements Strongholds1165.Source {
    @Unique
    private boolean legacyconnector$placed1165;

    private void generateStrongholds() {
        this.legacyconnector$placed1165 = true;
    }

    @Override
    public boolean legacyconnector$places1165() {
        if (!LegacyHookTargets.hooked("net/minecraft/world/level/chunk/ChunkGenerator", "generateStrongholds", "()V")) return true;
        this.legacyconnector$placed1165 = false;
        this.generateStrongholds();
        return this.legacyconnector$placed1165;
    }
}
