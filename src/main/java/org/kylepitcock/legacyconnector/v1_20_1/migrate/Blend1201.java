package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.shaders.BlendMode;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.Reader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraft.util.GsonHelper;

/**
 * The blend state of a 1.20.1 mod's core shader. 1.20.1's {@code ShaderInstance} read the {@code "blend"} object of its definition and applied it
 * every time the shader was bound ({@code apply}); 1.21.1 reads no blend entry. The loader copies a 1.20.1 definition's entry to {@link #KEY}
 * ({@code Shaders1201}); the shader reads it when made and applies it on bind ({@code ShaderInstanceBlend1201Mixin}). Native shaders have no such
 * key and are untouched.
 *
 * <p>One deliberate difference from 1.20.1: there every shader without an entry applied the default (blending off) on bind, cached in a static
 * that render types bypassed, so blending could switch off under a translucent render type drawn after a blending shader. Here a shader without
 * the entry leaves blending to its render type, and a shader with one applies it on every bind (no cache that render types could leave stale).</p>
 */
public final class Blend1201 {
    /** The definition key the loader copies a 1.20.1 core shader's blend object to (same as {@code Shaders1201.BLEND_KEY}). */
    public static final String KEY = "legacyconnector:blend_1201";
    private static final int ADD = 32774, ONE = 1, ZERO = 0;

    private Blend1201() {}

    /** Implemented by ShaderInstance (mixin): the 1.20.1 blend state of the shader, or null for one without. */
    public interface Holder {
        Mode legacyconnector$blend1201();
    }

    /** A blend state as 1.20.1's {@code BlendMode} held it. */
    public record Mode(boolean opaque, boolean separate, int srcColor, int dstColor, int srcAlpha, int dstAlpha, int func) {
        /** 1.20.1's {@code BlendMode.apply} without its cache. Render thread. */
        public void apply() {
            if (opaque) {
                RenderSystem.disableBlend();
                return;
            }
            RenderSystem.enableBlend();
            RenderSystem.blendEquation(func);
            if (separate) RenderSystem.blendFuncSeparate(srcColor, dstColor, srcAlpha, dstAlpha);
            else RenderSystem.blendFunc(srcColor, dstColor);
        }

        /** The same state as a modern {@link BlendMode} (what the 1.20.1 accessor {@code ShaderInstance.blend} answers). */
        public BlendMode toBlendMode() {
            if (opaque) return new BlendMode();
            return separate ? new BlendMode(srcColor, dstColor, srcAlpha, dstAlpha, func) : new BlendMode(srcColor, dstColor, func);
        }
    }

    /** The 1.20.1 blend state of the core shader {@code name} as its definition lists it under {@link #KEY}, or null. */
    public static Mode read(ResourceProvider provider, ResourceLocation name) {
        ResourceLocation definition = ResourceLocation.fromNamespaceAndPath(name.getNamespace(), "shaders/core/" + name.getPath() + ".json");
        try (Reader reader = provider.openAsReader(definition)) {
            JsonElement root = JsonParser.parseReader(reader);
            if (!root.isJsonObject()) return null;
            JsonElement blend = root.getAsJsonObject().get(KEY);
            return blend != null && blend.isJsonObject() ? parse(blend.getAsJsonObject()) : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** 1.20.1's {@code ShaderInstance.parseBlendNode}: the defaults (add, one, zero) mean no blending. */
    static Mode parse(JsonObject json) {
        int func = ADD, srcColor = ONE, dstColor = ZERO, srcAlpha = ONE, dstAlpha = ZERO;
        boolean opaque = true, separate = false;
        if (GsonHelper.isStringValue(json, "func")) {
            func = BlendMode.stringToBlendFunc(json.get("func").getAsString());
            if (func != ADD) opaque = false;
        }
        if (GsonHelper.isStringValue(json, "srcrgb")) {
            srcColor = BlendMode.stringToBlendFactor(json.get("srcrgb").getAsString());
            if (srcColor != ONE) opaque = false;
        }
        if (GsonHelper.isStringValue(json, "dstrgb")) {
            dstColor = BlendMode.stringToBlendFactor(json.get("dstrgb").getAsString());
            if (dstColor != ZERO) opaque = false;
        }
        if (GsonHelper.isStringValue(json, "srcalpha")) {
            srcAlpha = BlendMode.stringToBlendFactor(json.get("srcalpha").getAsString());
            if (srcAlpha != ONE) opaque = false;
            separate = true;
        }
        if (GsonHelper.isStringValue(json, "dstalpha")) {
            dstAlpha = BlendMode.stringToBlendFactor(json.get("dstalpha").getAsString());
            if (dstAlpha != ZERO) opaque = false;
            separate = true;
        }
        return new Mode(opaque, separate, srcColor, dstColor, srcAlpha, dstAlpha, func);
    }
}
