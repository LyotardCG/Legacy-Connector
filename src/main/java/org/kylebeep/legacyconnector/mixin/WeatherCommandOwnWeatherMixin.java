package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.commands.WeatherCommand;
import net.minecraft.server.level.ServerLevel;
import org.kylebeep.legacyconnector.core.DimensionWeather;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@code /weather} run in a legacy mod dimension with weather of its own ({@link DimensionWeather}) sets that dimension's weather. */
@Mixin(WeatherCommand.class)
public abstract class WeatherCommandOwnWeatherMixin {
    @ModifyExpressionValue(method = {"setClear", "setRain", "setThunder"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;overworld()Lnet/minecraft/server/level/ServerLevel;"),
            require = 0)
    private static ServerLevel legacyconnector$weatherLevel(ServerLevel overworld, @Local(argsOnly = true) CommandSourceStack source) {
        return DimensionWeather.commandLevel(overworld, source);
    }
}
