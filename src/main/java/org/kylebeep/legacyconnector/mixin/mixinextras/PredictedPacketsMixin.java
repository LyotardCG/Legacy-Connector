package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.kylebeep.legacyconnector.core.ClickAim;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Marks the three packets whose block changes the client predicts (the ones the server acknowledges by sequence number), so that a legacy mod's silent block
 * writes during them can be confirmed ({@link ClickAim#wrote}). It changes nothing by itself: only translated legacy code asks for the mark.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class PredictedPacketsMixin {
    @WrapMethod(method = "handleUseItemOn", require = 0)
    private void legacyconnector$predictedUseOn(ServerboundUseItemOnPacket packet, Operation<Void> original) {
        ClickAim.predicted(() -> original.call(packet));
    }

    @WrapMethod(method = "handleUseItem", require = 0)
    private void legacyconnector$predictedUse(ServerboundUseItemPacket packet, Operation<Void> original) {
        ClickAim.predicted(() -> original.call(packet));
    }

    @WrapMethod(method = "handlePlayerAction", require = 0)
    private void legacyconnector$predictedAction(ServerboundPlayerActionPacket packet, Operation<Void> original) {
        ClickAim.predicted(() -> original.call(packet));
    }
}
