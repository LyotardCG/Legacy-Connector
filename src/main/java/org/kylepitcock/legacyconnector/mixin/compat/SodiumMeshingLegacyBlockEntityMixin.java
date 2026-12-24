package org.kylepitcock.legacyconnector.mixin.compat;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyChunkBlockEntities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * PACK COMPAT (Sodium 0.8, mod id "sodium"; not legacy code): Sodium meshes sections in its own task and collects their block entities there
 * ({@code ChunkBuilderMeshingTask.execute}: {@code BuiltSectionInfo.Builder.addBlockEntity(blockEntity, cull)}), so 1.20.1's section block entity step,
 * which legacy mixins hook to take a block entity over (instanced rendering), never ran: such a block entity was drawn by neither renderer. Each block
 * entity Sodium collects goes through that step first ({@link LegacyChunkBlockEntities}); one a legacy hook took over is left out of Sodium's list, as
 * the vanilla task leaves it out. Free unless a legacy mixin applied to the vanilla task; does nothing without Sodium.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask", remap = false)
public abstract class SodiumMeshingLegacyBlockEntityMixin {
    @Unique
    private static volatile MethodHandle legacyconnector$add;

    @Redirect(method = "execute(Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildContext;Lnet/caffeinemc/mods/sodium/client/util/task/CancellationToken;)Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildOutput;",
            at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/data/BuiltSectionInfo$Builder;addBlockEntity(Lnet/minecraft/world/level/block/entity/BlockEntity;Z)V", remap = false),
            remap = false, require = 0)
    private void legacyconnector$legacyBlockEntityStep(@Coerce Object builder, BlockEntity blockEntity, boolean cull) throws Throwable {
        if (!LegacyChunkBlockEntities.keep(blockEntity)) return;
        MethodHandle add = legacyconnector$add;
        if (add == null) {
            // Sodium's builder is not on the layer's compile classpath: its method is looked up once from the object's class
            add = MethodHandles.publicLookup().findVirtual(builder.getClass(), "addBlockEntity", MethodType.methodType(void.class, BlockEntity.class, boolean.class))
                    .asType(MethodType.methodType(void.class, Object.class, BlockEntity.class, boolean.class));
            legacyconnector$add = add;
        }
        add.invokeExact(builder, blockEntity, cull);
    }
}
