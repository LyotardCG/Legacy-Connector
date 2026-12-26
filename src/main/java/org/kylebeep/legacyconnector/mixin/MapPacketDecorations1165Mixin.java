package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import org.kylebeep.legacyconnector.v1_16_5.migrate.MapPackets1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Icons a 1.16 mod replaced in the packet's array reach the map ({@link MapPackets1165#decorations}). */
@Mixin(ClientboundMapItemDataPacket.class)
public abstract class MapPacketDecorations1165Mixin {
    @ModifyExpressionValue(method = "applyToMap", at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.GETFIELD,
            target = "Lnet/minecraft/network/protocol/game/ClientboundMapItemDataPacket;decorations:Ljava/util/Optional;"), require = 0)
    private Optional<List<MapDecoration>> legacyconnector$replacedIcons(Optional<List<MapDecoration>> decorations) {
        return MapPackets1165.applied((ClientboundMapItemDataPacket) (Object) this, decorations);
    }
}
