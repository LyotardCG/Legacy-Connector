package org.kylebeep.legacyconnector.mixin;

import legacyconnector.v1_20_1.net.minecraftforge.common.util.INBTSerializable;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge's {@code ItemStackHandler} and {@code EnergyStorage} implemented Forge's {@code INBTSerializable}; NeoForge's implement its own, whose methods take
 * the registries. A mod that keeps a plain handler and saves it through a cast ({@code ((INBTSerializable) handler).serializeNBT()}) finds Forge's interface
 * on it again; its old methods answer through the new ones. Subclasses in mods had it already ({@code Forge1201Transformer.addLegacySerializable}).
 */
@Mixin({ItemStackHandler.class, EnergyStorage.class})
public abstract class ForgeSerializable1201Mixin implements INBTSerializable<Tag> {
}
