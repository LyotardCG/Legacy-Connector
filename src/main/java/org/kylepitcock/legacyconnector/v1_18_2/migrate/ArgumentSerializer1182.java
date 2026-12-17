package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.ArgumentType;
import net.minecraft.network.FriendlyByteBuf;

/** Minecraft 1.18.2's {@code ArgumentSerializer<T>}: the network and JSON form of a command argument type (1.19: {@code ArgumentTypeInfo}). */
public interface ArgumentSerializer1182<T extends ArgumentType<?>> {
    void serializeToNetwork(T argument, FriendlyByteBuf buf);

    T deserializeFromNetwork(FriendlyByteBuf buf);

    void serializeToJson(T argument, JsonObject json);
}
