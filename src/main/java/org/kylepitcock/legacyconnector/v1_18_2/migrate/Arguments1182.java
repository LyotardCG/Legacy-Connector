package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.ArgumentType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.ArgumentTypeInfos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegisterEvent;

/**
 * Minecraft 1.18.2's {@code ArgumentTypes.register(name, Class, ArgumentSerializer)}: a mod's command argument type. 1.19 moved them to the
 * {@code command_argument_type} registry with an {@code ArgumentTypeInfo} each; the call is queued and registered during NeoForge's
 * {@code RegisterEvent} through {@link Info}, which answers with the mod's own serializer. A call after that event is reported and left out.
 */
public final class Arguments1182 {
    private record Pending(ResourceLocation name, Class<?> type, ArgumentSerializer1182<?> serializer) {}

    private static final List<Pending> PENDING = new ArrayList<>();
    private static boolean registered;

    private Arguments1182() {}

    public static void install(IEventBus layerBus) {
        layerBus.addListener(Arguments1182::onRegister);
    }

    /** {@code ArgumentTypes.register(String, Class, ArgumentSerializer)}; 1.18.2 read the name as a resource location ("minecraft:" without a namespace). */
    public static synchronized void register(String name, Class<?> type, ArgumentSerializer1182<?> serializer) {
        ResourceLocation id = ResourceLocation.parse(name);
        // a side-by-side copy's argument types (registered later under the layer): the native build registers its own
        if (org.kylepitcock.legacyconnector.v1_20_1.SideBySideRegistry1201.leaveOut(id)) return;
        if (registered) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector").warn("1.18.2 command argument type {} registered after the registries froze; left out", id);
            return;
        }
        PENDING.add(new Pending(id, type, serializer));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static synchronized void onRegister(RegisterEvent e) {
        if (!e.getRegistryKey().equals(Registries.COMMAND_ARGUMENT_TYPE)) return;
        registered = true;
        for (Pending p : PENDING) {
            Info info = new Info(p.serializer());
            e.register(Registries.COMMAND_ARGUMENT_TYPE, p.name(), () -> info);
            ArgumentTypeInfos.registerByClass((Class) p.type(), info);
        }
        PENDING.clear();
    }

    /** An {@code ArgumentTypeInfo} that keeps the argument itself as its template and lets the 1.18.2 serializer write and read it. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final class Info implements ArgumentTypeInfo<ArgumentType<?>, Info.Template> {
        private final ArgumentSerializer1182 serializer;

        Info(ArgumentSerializer1182<?> serializer) {
            this.serializer = serializer;
        }

        @Override
        public void serializeToNetwork(Template template, FriendlyByteBuf buf) {
            serializer.serializeToNetwork(template.argument, buf);
        }

        @Override
        public Template deserializeFromNetwork(FriendlyByteBuf buf) {
            return new Template((ArgumentType<?>) serializer.deserializeFromNetwork(buf));
        }

        @Override
        public void serializeToJson(Template template, JsonObject json) {
            serializer.serializeToJson(template.argument, json);
        }

        @Override
        public Template unpack(ArgumentType<?> argument) {
            return new Template(argument);
        }

        public final class Template implements ArgumentTypeInfo.Template<ArgumentType<?>> {
            final ArgumentType<?> argument;

            Template(ArgumentType<?> argument) {
                this.argument = argument;
            }

            @Override
            public ArgumentType<?> instantiate(CommandBuildContext context) {
                return argument;
            }

            @Override
            public ArgumentTypeInfo<ArgumentType<?>, ?> type() {
                return Info.this;
            }
        }
    }
}
