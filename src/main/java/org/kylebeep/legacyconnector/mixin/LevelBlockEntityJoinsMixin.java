package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.Collection;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylebeep.legacyconnector.core.BlockEntityJoins;
import org.kylebeep.legacyconnector.core.JoinOrder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * NeoForge delays {@code onLoad} to the next block entity tick; translated mods' block entities get it when their Forge called it
 * ({@link BlockEntityJoins}). Wrapped where the method fills the list, so everything else that hangs on {@code addFreshBlockEntities}
 * ({@link LevelAddBlockEntity1165Mixin}) still sees every block entity.
 */
@Mixin(Level.class)
public abstract class LevelBlockEntityJoinsMixin implements BlockEntityJoins.Holder {
    /** Made on demand: mods build levels without running a constructor. */
    @Unique
    private JoinOrder<BlockEntity> legacyconnector$joinOrder;

    @Override
    public JoinOrder<BlockEntity> legacyconnector$joinOrder() {
        if (legacyconnector$joinOrder == null) legacyconnector$joinOrder = new JoinOrder<>();
        return legacyconnector$joinOrder;
    }

    @WrapOperation(method = "addFreshBlockEntities", remap = false, at = @At(value = "INVOKE", target = "Ljava/util/ArrayList;addAll(Ljava/util/Collection;)Z"))
    private boolean legacyconnector$joined(ArrayList<BlockEntity> list, Collection<BlockEntity> joining, Operation<Boolean> original) {
        BlockEntityJoins.joined((Level) (Object) this, joining, rest -> original.call(list, rest));
        return true;
    }

    /** Forge 1.11.2 to 1.16.5 added a block entity that joined during the pass after it. */
    @WrapMethod(method = "tickBlockEntities")
    private void legacyconnector$afterPass(Operation<Void> original) {
        BlockEntityJoins.around((Level) (Object) this, false, original::call);
    }
}
