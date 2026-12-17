package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.ArgumentType;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;

/** Minecraft 1.18.2's {@code EmptyArgumentSerializer<T>}: an argument type without parameters (1.19: {@code SingletonArgumentInfo.contextFree}). */
public class EmptyArgumentSerializer1182<T extends ArgumentType<?>> implements ArgumentSerializer1182<T> {
    private final Supplier<T> constructor;

    public EmptyArgumentSerializer1182(Supplier<T> constructor) {
        this.constructor = constructor;
    }

    @Override
    public void serializeToNetwork(T argument, FriendlyByteBuf buf) {
    }

    @Override
    public T deserializeFromNetwork(FriendlyByteBuf buf) {
        return constructor.get();
    }

    @Override
    public void serializeToJson(T argument, JsonObject json) {
    }
}
