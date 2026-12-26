package org.kylebeep.legacyconnector.v1_14_4.client.model;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.lang.reflect.Type;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import javax.vecmath.Matrix4f;
import javax.vecmath.Quat4f;
import javax.vecmath.Vector3f;
import net.minecraft.world.item.ItemDisplayContext;

/** The parts of Forge 28's {@code ForgeBlockStateV1} mods use themselves: its named transformations and its JSON form of a transformation. */
public final class ForgeBlockStateV1144 {
    private ForgeBlockStateV1144() {}

    /** Forge 28's {@code ForgeBlockStateV1.Transforms}: the names a Forge blockstate file could give a model's transformations. */
    public static class Transforms {
        private static final TRSRTransformation1144 FLIP_X = new TRSRTransformation1144(null, null, new Vector3f(-1, 1, 1), null);
        /** Built on first use (HelperStaticInitTest). */
        private static final class Table {
            static final ImmutableMap<String, IModelState1144> ALL = all();
        }

        private static ImmutableMap<String, IModelState1144> all() {
            Map<ItemDisplayContext, TRSRTransformation1144> block = new EnumMap<>(ItemDisplayContext.class);
            block.put(ItemDisplayContext.GUI, convert(0, 0, 0, 30, 225, 0, 0.625F));
            block.put(ItemDisplayContext.GROUND, convert(0, 3, 0, 0, 0, 0, 0.25F));
            block.put(ItemDisplayContext.FIXED, convert(0, 0, 0, 0, 0, 0, 0.5F));
            bothHands(block, convert(0, 2.5F, 0, 75, 45, 0, 0.375F));
            block.put(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, convert(0, 0, 0, 0, 45, 0, 0.4F));
            block.put(ItemDisplayContext.FIRST_PERSON_LEFT_HAND, convert(0, 0, 0, 0, 225, 0, 0.4F));

            Map<ItemDisplayContext, TRSRTransformation1144> item = new EnumMap<>(ItemDisplayContext.class);
            item.put(ItemDisplayContext.GROUND, convert(0, 2, 0, 0, 0, 0, 0.5F));
            item.put(ItemDisplayContext.HEAD, convert(0, 13, 7, 0, 180, 0, 1));
            bothHands(item, convert(0, 3, 1, 0, 0, 0, 0.55F));
            TRSRTransformation1144 first = convert(1.13F, 3.2F, 1.13F, 0, -90, 25, 0.68F);
            item.put(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, first);
            item.put(ItemDisplayContext.FIRST_PERSON_LEFT_HAND, leftify(first));
            item.put(ItemDisplayContext.FIXED, convert(0, 0, 0, 0, 180, 0, 1));

            Map<ItemDisplayContext, TRSRTransformation1144> tool = new EnumMap<>(item);
            tool.put(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, convert(0, 4, 0.5F, 0, -90, 55, 0.85F));
            tool.put(ItemDisplayContext.THIRD_PERSON_LEFT_HAND, convert(0, 4, 0.5F, 0, 90, -55, 0.85F));
            tool.put(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, convert(1.13F, 3.2F, 1.13F, 0, -90, 25, 0.68F));
            tool.put(ItemDisplayContext.FIRST_PERSON_LEFT_HAND, convert(1.13F, 3.2F, 1.13F, 0, 90, -25, 0.68F));

            return ImmutableMap.of("identity", TRSRTransformation1144.identity(), "forge:default-block", state(block), "forge:default-item", state(item),
                    "forge:default-tool", state(tool));
        }

        private static void bothHands(Map<ItemDisplayContext, TRSRTransformation1144> map, TRSRTransformation1144 third) {
            map.put(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, third);
            map.put(ItemDisplayContext.THIRD_PERSON_LEFT_HAND, leftify(third));
        }

        private static IModelState1144 state(Map<ItemDisplayContext, TRSRTransformation1144> map) {
            return new SimpleModelState1144(ImmutableMap.copyOf(map));
        }

        public static TRSRTransformation1144 convert(float tx, float ty, float tz, float ax, float ay, float az, float s) {
            return convert(tx, ty, tz, ax, ay, az, s, s, s);
        }

        public static TRSRTransformation1144 convert(float tx, float ty, float tz, float ax, float ay, float az, float sx, float sy, float sz) {
            return TRSRTransformation1144.blockCenterToCorner(new TRSRTransformation1144(new Vector3f(tx / 16.0F, ty / 16.0F, tz / 16.0F),
                    TRSRTransformation1144.quatFromXYZDegrees(new Vector3f(ax, ay, az)), new Vector3f(sx, sy, sz), null));
        }

        public static TRSRTransformation1144 leftify(TRSRTransformation1144 transform) {
            return TRSRTransformation1144.blockCenterToCorner(FLIP_X.compose(TRSRTransformation1144.blockCornerToCenter(transform)).compose(FLIP_X));
        }

        public static Optional<IModelState1144> get(String name) {
            return Optional.ofNullable(Table.ALL.get(name));
        }
    }

    /** Forge 28's {@code ForgeBlockStateV1.TRSRDeserializer}: "identity", a 3x4 matrix, or translation, rotation, scale and post-rotation. */
    public static class TRSRDeserializer implements JsonDeserializer<TRSRTransformation1144> {
        public static final TRSRDeserializer INSTANCE = new TRSRDeserializer();

        @Override
        public TRSRTransformation1144 deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
            if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
                if (json.getAsString().equals("identity")) return TRSRTransformation1144.identity();
                throw new JsonParseException("TRSR: unknown default string: " + json.getAsString());
            }
            if (json.isJsonArray()) return new TRSRTransformation1144(parseMatrix(json));
            if (!json.isJsonObject()) throw new JsonParseException("TRSR: expected array or object, got: " + json);
            JsonObject obj = json.getAsJsonObject();
            if (obj.has("matrix")) {
                if (obj.size() > 1) throw new JsonParseException("TRSR: can't combine matrix and other keys");
                return new TRSRTransformation1144(parseMatrix(obj.get("matrix")));
            }
            for (String key : obj.keySet()) {
                if (!key.equals("translation") && !key.equals("rotation") && !key.equals("scale") && !key.equals("post-rotation")) {
                    throw new JsonParseException("TRSR: can either have single 'matrix' key, or a combination of 'translation', 'rotation', 'scale', 'post-rotation'");
                }
            }
            Vector3f translation = obj.has("translation") ? new Vector3f(parseFloatArray(obj.get("translation"), 3, "Translation")) : null;
            Quat4f rotation = obj.has("rotation") ? parseRotation(obj.get("rotation")) : null;
            Vector3f scale = null;
            if (obj.has("scale")) {
                JsonElement s = obj.get("scale");
                scale = s.isJsonPrimitive() ? new Vector3f(number(s, "Scale"), number(s, "Scale"), number(s, "Scale")) : new Vector3f(parseFloatArray(s, 3, "Scale"));
            }
            Quat4f post = obj.has("post-rotation") ? parseRotation(obj.get("post-rotation")) : null;
            return new TRSRTransformation1144(translation, rotation, scale, post);
        }

        private static float number(JsonElement e, String what) {
            try {
                return e.getAsNumber().floatValue();
            } catch (RuntimeException notANumber) {
                throw new JsonParseException(what + ": expected number, got: " + e);
            }
        }

        public static Matrix4f parseMatrix(JsonElement e) {
            if (!e.isJsonArray() || e.getAsJsonArray().size() != 3) throw new JsonParseException("Matrix: expected an array of length 3, got: " + e);
            Matrix4f out = new Matrix4f();
            for (int row = 0; row < 3; row++) {
                float[] values = parseFloatArray(e.getAsJsonArray().get(row), 4, "Matrix row");
                for (int column = 0; column < 4; column++) out.setElement(row, column, values[column]);
            }
            out.setElement(3, 3, 1);
            return out;
        }

        public static float[] parseFloatArray(JsonElement e, int length, String prefix) {
            if (!e.isJsonArray() || e.getAsJsonArray().size() != length) throw new JsonParseException(prefix + ": expected an array of length " + length + ", got: " + e);
            float[] out = new float[length];
            for (int i = 0; i < length; i++) out[i] = number(e.getAsJsonArray().get(i), prefix + " element");
            return out;
        }

        public static Quat4f parseAxisRotation(JsonElement e) {
            if (!e.isJsonObject() || e.getAsJsonObject().size() != 1) throw new JsonParseException("Axis rotation: expected single axis object, got: " + e);
            var entry = e.getAsJsonObject().entrySet().iterator().next();
            float degrees = number(entry.getValue(), "Axis rotation value");
            return switch (entry.getKey()) {
                case "x" -> TRSRTransformation1144.quatFromXYZDegrees(new Vector3f(degrees, 0, 0));
                case "y" -> TRSRTransformation1144.quatFromXYZDegrees(new Vector3f(0, degrees, 0));
                case "z" -> TRSRTransformation1144.quatFromXYZDegrees(new Vector3f(0, 0, degrees));
                default -> throw new JsonParseException("Axis rotation: expected single axis key, got: " + e);
            };
        }

        /** One axis object, an array of them (applied from the last to the first), three angles in degrees, or a quaternion. */
        public static Quat4f parseRotation(JsonElement e) {
            if (e.isJsonObject()) return parseAxisRotation(e);
            if (!e.isJsonArray()) throw new JsonParseException("Rotation: expected array or object, got: " + e);
            if (e.getAsJsonArray().size() > 0 && e.getAsJsonArray().get(0).isJsonObject()) {
                Quat4f out = new Quat4f(0, 0, 0, 1);
                for (JsonElement axis : e.getAsJsonArray()) out.mul(parseAxisRotation(axis));
                return out;
            }
            if (e.getAsJsonArray().size() == 3) return TRSRTransformation1144.quatFromXYZDegrees(new Vector3f(parseFloatArray(e, 3, "Rotation")));
            return new Quat4f(parseFloatArray(e, 4, "Rotation"));
        }
    }
}
