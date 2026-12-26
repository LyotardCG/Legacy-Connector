package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.google.gson.Gson;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import org.kylebeep.legacyconnector.util.Declared;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixins into 1.20.1's loot {@code Serializer} classes. A 1.20.1 loot function or condition was written and read as JSON by its own
 * {@code Serializer} ({@code serialize(JsonObject, T, JsonSerializationContext)}, {@code deserialize(JsonObject, JsonDeserializationContext[,
 * LootItemCondition[]])}), and a mod added a JSON field to a vanilla one by injecting into those methods (a map function's extra decoration, say). 1.21.1
 * reads loot through a {@code MapCodec} per type and has no {@code Serializer}, so Mixin cannot apply such a mixin: the loader drops it from its
 * config and lists its handlers ({@link #RESOURCE}; they live in a copy of the class outside the mod's mixin package, which Mixin will not load). Every vanilla loot function and condition codec is wrapped ({@link #wrap},
 * {@code LootCodecLegacySerializerHooks1201Mixin}): after the codec reads an object of a listed class, the read handlers see the object's JSON and may
 * change or replace the object; after it writes one, the save handlers add their fields to its JSON, which the codec writes too.
 *
 * <p>Handler arguments are matched by type: the JSON object, a Gson context, an empty condition array (1.21.1 keeps the conditions on the object,
 * read by the vanilla codec), the loot object, and a fresh {@code CallbackInfo}/{@code CallbackInfoReturnable}. A handler that fails is logged once and
 * skipped; the object stays as the vanilla codec made it.
 */
public final class LootSerializerHooks1201 {
    /** The loader's list: class TAB handler name TAB handler descriptor TAB save|read TAB loot class (binary names). */
    public static final String RESOURCE = "META-INF/legacyconnector/loot-serializer-hooks.txt";

    private static final Logger LOG = LoggerFactory.getLogger("legacyconnector");
    private static final Gson GSON = new Gson();
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();

    private LootSerializerHooks1201() {}

    /** One handler. */
    record Hook(Class<?> lootClass, boolean save, Method method, Object instance) {}

    private static volatile List<Hook> hooks;

    /** Wraps a vanilla loot function or condition codec so the listed handlers run when it reads or writes. */
    public static <T> MapCodec<T> wrap(MapCodec<T> codec) {
        return codec == null || codec instanceof Hooked<?> ? codec : new Hooked<>(codec);
    }

    /** For tests: the handlers to use instead of the loaders' lists. */
    static void use(List<Hook> list) {
        hooks = list;
    }

    private static List<Hook> hooks() {
        List<Hook> h = hooks;
        if (h != null) return h;
        net.neoforged.fml.ModList mods = net.neoforged.fml.ModList.get();
        if (mods == null) return List.of(); // too early: asked again later
        synchronized (LootSerializerHooks1201.class) {
            if (hooks == null) hooks = load(mods);
            return hooks;
        }
    }

    private static List<Hook> load(net.neoforged.fml.ModList mods) {
        List<Hook> out = new ArrayList<>();
        for (net.neoforged.neoforgespi.language.IModFileInfo info : mods.getModFiles()) {
            java.nio.file.Path p = info.getFile().findResource("META-INF", "legacyconnector", "loot-serializer-hooks.txt");
            if (!java.nio.file.Files.isRegularFile(p)) continue;
            try {
                for (String line : java.nio.file.Files.readAllLines(p)) {
                    Hook hook = parse(line);
                    if (hook != null) out.add(hook);
                }
            } catch (java.io.IOException | RuntimeException ex) {
                LOG.warn("Legacy Connector: unreadable loot serializer hook list {}: {}", p, ex.toString());
            }
        }
        if (!out.isEmpty()) LOG.info("Legacy Connector: {} 1.20.1 loot serializer handler(s) run through the 1.21.1 loot codecs", out.size());
        return List.copyOf(out);
    }

    static Hook parse(String line) {
        String[] f = line.split("\t");
        if (f.length < 5) return null;
        try {
            Class<?> owner = load(f[0]);
            Class<?> loot = load(f[4]);
            if (owner == null || loot == null) return null;
            for (Method m : Declared.methods(owner)) {
                if (!m.getName().equals(f[1]) || !org.objectweb.asm.Type.getMethodDescriptor(m).equals(f[2])) continue;
                m.setAccessible(true);
                Object instance = null;
                if (!Modifier.isStatic(m.getModifiers())) {
                    var ctor = Declared.constructor(owner);
                    ctor.setAccessible(true);
                    instance = ctor.newInstance();
                }
                return new Hook(loot, "save".equals(f[3]), m, instance);
            }
        } catch (ReflectiveOperationException | Error | RuntimeException ex) {
            LOG.warn("Legacy Connector: loot serializer handler {}.{} not usable: {}", f[0], f[1], ex.toString());
        }
        return null;
    }

    private static Class<?> load(String className) {
        for (ClassLoader l : new ClassLoader[]{Thread.currentThread().getContextClassLoader(), LootSerializerHooks1201.class.getClassLoader()}) {
            if (l == null) continue;
            try {
                return Class.forName(className, false, l);
            } catch (ClassNotFoundException | LinkageError ex) {
                // the next loader
            } catch (RuntimeException | Error ex) {
                // Mixin refuses classes of a mixin package (IllegalClassLoadError): the handler is skipped, never the game
                LOG.warn("Legacy Connector: loot serializer handler class {} not loadable: {}", className, ex.toString());
                return null;
            }
        }
        return null;
    }

    private static boolean any(Object value, boolean save) {
        if (value == null) return false;
        for (Hook h : hooks()) if (h.save == save && h.lootClass.isInstance(value)) return true;
        return false;
    }

    /** Runs the read handlers on an object the codec read from {@code json}; answers the object they leave. */
    static Object afterRead(Object value, JsonObject json) {
        for (Hook h : hooks()) {
            if (h.save || !h.lootClass.isInstance(value)) continue;
            CallbackInfoReturnable<Object> cir = null;
            Class<?>[] types = h.method.getParameterTypes();
            Object[] args = new Object[types.length];
            for (int i = 0; i < types.length; i++) {
                Class<?> t = types[i];
                if (t == JsonObject.class) args[i] = json;
                else if (t == JsonDeserializationContext.class) args[i] = DESERIALIZE;
                else if (t == CallbackInfoReturnable.class) args[i] = cir = new CallbackInfoReturnable<>("deserialize", true, value);
                else if (t.isArray()) args[i] = java.lang.reflect.Array.newInstance(t.getComponentType(), 0);
                else if (t.isInstance(value)) args[i] = value;
            }
            Object result = call(h, args);
            if (result == FAILED_CALL) continue;
            if (cir != null && cir.getReturnValue() != null) value = cir.getReturnValue();
            else if (h.method.getReturnType() != void.class && h.lootClass.isInstance(result)) value = result;
        }
        return value;
    }

    /** Runs the save handlers on an object whose JSON is {@code json}. */
    static void afterWrite(Object value, JsonObject json) {
        for (Hook h : hooks()) {
            if (!h.save || !h.lootClass.isInstance(value)) continue;
            Class<?>[] types = h.method.getParameterTypes();
            Object[] args = new Object[types.length];
            for (int i = 0; i < types.length; i++) {
                Class<?> t = types[i];
                if (t == JsonObject.class) args[i] = json;
                else if (t == JsonSerializationContext.class) args[i] = SERIALIZE;
                else if (t == CallbackInfo.class) args[i] = new CallbackInfo("serialize", true);
                else if (t.isInstance(value)) args[i] = value;
            }
            call(h, args);
        }
    }

    private static final Object FAILED_CALL = new Object();

    private static Object call(Hook h, Object[] args) {
        try {
            return h.method.invoke(h.instance, args);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            Throwable cause = ex instanceof java.lang.reflect.InvocationTargetException ite && ite.getCause() != null ? ite.getCause() : ex;
            String key = h.method.getDeclaringClass().getName() + "." + h.method.getName();
            if (FAILED.add(key)) LOG.warn("Legacy Connector: 1.20.1 loot serializer handler {} failed: {}", key, cause.toString());
            return FAILED_CALL;
        }
    }

    private static final JsonDeserializationContext DESERIALIZE = new JsonDeserializationContext() {
        @Override
        @SuppressWarnings("unchecked")
        public <R> R deserialize(JsonElement json, Type typeOfT) {
            return (R) GSON.fromJson(json, typeOfT);
        }
    };

    private static final JsonSerializationContext SERIALIZE = new JsonSerializationContext() {
        @Override
        public JsonElement serialize(Object src) {
            return GSON.toJsonTree(src);
        }

        @Override
        public JsonElement serialize(Object src, Type typeOfSrc) {
            return GSON.toJsonTree(src, typeOfSrc);
        }
    };

    /** A loot codec that runs the listed handlers after it reads or writes. */
    static final class Hooked<T> extends MapCodec<T> {
        private final MapCodec<T> inner;

        Hooked(MapCodec<T> inner) {
            this.inner = inner;
        }

        @Override
        public <O> Stream<O> keys(DynamicOps<O> ops) {
            return inner.keys(ops);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <O> DataResult<T> decode(DynamicOps<O> ops, MapLike<O> input) {
            DataResult<T> read = inner.decode(ops, input);
            return read.map(value -> any(value, false) ? (T) afterRead(value, json(ops, input)) : value);
        }

        @Override
        public <O> RecordBuilder<O> encode(T input, DynamicOps<O> ops, RecordBuilder<O> prefix) {
            RecordBuilder<O> out = inner.encode(input, ops, prefix);
            if (!any(input, true)) return out;
            JsonObject json = new JsonObject();
            inner.encoder().encodeStart(ops, input).result()
                    .map(o -> ops.convertTo(JsonOps.INSTANCE, o))
                    .filter(JsonElement::isJsonObject)
                    .ifPresent(o -> o.getAsJsonObject().entrySet().forEach(e -> json.add(e.getKey(), e.getValue())));
            JsonObject before = json.deepCopy();
            afterWrite(input, json);
            for (Map.Entry<String, JsonElement> e : json.entrySet()) {
                if (!e.getValue().equals(before.get(e.getKey()))) out.add(e.getKey(), JsonOps.INSTANCE.convertTo(ops, e.getValue()));
            }
            return out;
        }

        private static <O> JsonObject json(DynamicOps<O> ops, MapLike<O> input) {
            JsonObject json = new JsonObject();
            input.entries().forEach(p -> ops.getStringValue(p.getFirst()).result()
                    .ifPresent(key -> json.add(key, ops.convertTo(JsonOps.INSTANCE, p.getSecond()))));
            return json;
        }

        @Override
        public String toString() {
            return inner.toString();
        }
    }
}
