package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.PushReaction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Writes what 1.20 moved from the material into the state, for {@code Materials1192.setStateMaterial}: a mod replaced the material of a state. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public interface BlockStateMaterialAccess1192 {
    @Mutable
    @Accessor("liquid")
    void legacyconnector$setLiquid(boolean value);

    @Mutable
    @Accessor("replaceable")
    void legacyconnector$setReplaceable(boolean value);

    @Mutable
    @Accessor("ignitedByLava")
    void legacyconnector$setIgnitedByLava(boolean value);

    @Mutable
    @Accessor("pushReaction")
    void legacyconnector$setPushReaction(PushReaction value);

    @Mutable
    @Accessor("instrument")
    void legacyconnector$setInstrument(NoteBlockInstrument value);

    /** For the air blocks of 1.13.2 to 1.15.2 mods ({@code BlockAnswers1182}). */
    @Mutable
    @Accessor("isAir")
    void legacyconnector$setAir(boolean value);

    @Accessor("legacySolid")
    void legacyconnector$setLegacySolid(boolean value);

    @org.spongepowered.asm.mixin.gen.Invoker("calculateSolid")
    boolean legacyconnector$calculateSolid();
}
