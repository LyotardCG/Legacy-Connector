package org.kylebeep.legacyconnector.v1_15_2.migrate;

/**
 * Stands in for {@code net.minecraft.world.entity.projectile.Projectile} up to 1.15.2 (Forge's {@code IProjectile}): an interface with one method, which arrows,
 * throwables, llama spit and firework rockets had; since 1.16 {@code Projectile} is their base class. The game's four classes get this interface
 * ({@code OldProjectile1152Mixin}), so a mod's {@code instanceof}, casts and calls hold for them as for the mod's own entities.
 */
public interface LegacyProjectile1152 {
    void shoot(double x, double y, double z, float velocity, float inaccuracy);
}
