package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native 1.21.1 mods' handlers on {@code MobEffect.applyEffectTick} must not run for poison, wither, regeneration, hunger, saturation or instant
 * health/damage: 1.21.1 ticks those in overrides that never call the base. No mixin of the layer on those overrides calls the base method (which would run
 * every mod's handlers on it); legacy handlers reach them through the loader's per-mod copies instead.
 */
class EffectTickNative1201Test {
    private static final Set<String> OVERRIDES = Set.of(
            "net/minecraft/world/effect/PoisonMobEffect", "net/minecraft/world/effect/WitherMobEffect",
            "net/minecraft/world/effect/RegenerationMobEffect", "net/minecraft/world/effect/HungerMobEffect",
            "net/minecraft/world/effect/SaturationMobEffect", "net/minecraft/world/effect/HealOrHarmMobEffect");

    @Test
    void noLayerMixinRunsTheBaseTickForTheOverridingEffects() throws Exception {
        JsonObject config;
        try (InputStream in = getClass().getResourceAsStream("/legacyconnector.mixins.json")) {
            config = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        String pkg = config.get("package").getAsString().replace('.', '/');
        List<String> offenders = new ArrayList<>();
        int read = 0;
        for (String section : new String[] {"mixins", "client", "server"}) {
            if (!config.has(section)) continue;
            for (JsonElement e : config.getAsJsonArray(section)) {
                String name = pkg + "/" + e.getAsString().replace('.', '/');
                try (InputStream in = getClass().getResourceAsStream("/" + name + ".class")) {
                    if (in == null) continue;
                    read++;
                    ClassReader reader = new ClassReader(in);
                    boolean[] onOverride = {false};
                    boolean[] callsBase = {false};
                    reader.accept(new ClassVisitor(Opcodes.ASM9) {
                        @Override
                        public org.objectweb.asm.AnnotationVisitor visitAnnotation(String desc, boolean visible) {
                            if (!desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) return null;
                            return new org.objectweb.asm.AnnotationVisitor(Opcodes.ASM9) {
                                @Override
                                public org.objectweb.asm.AnnotationVisitor visitArray(String key) {
                                    return new org.objectweb.asm.AnnotationVisitor(Opcodes.ASM9) {
                                        @Override
                                        public void visit(String k, Object value) {
                                            String target = value instanceof org.objectweb.asm.Type t ? t.getInternalName() : String.valueOf(value).replace('.', '/');
                                            if (OVERRIDES.contains(target)) onOverride[0] = true;
                                        }
                                    };
                                }
                            };
                        }

                        @Override
                        public MethodVisitor visitMethod(int access, String n, String desc, String sig, String[] ex) {
                            return new MethodVisitor(Opcodes.ASM9) {
                                @Override
                                public void visitMethodInsn(int op, String owner, String mn, String md, boolean itf) {
                                    if (owner.equals("net/minecraft/world/effect/MobEffect") && mn.equals("applyEffectTick")) callsBase[0] = true;
                                }
                            };
                        }
                    }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                    if (onOverride[0] && callsBase[0]) offenders.add(name);
                }
            }
        }
        assertTrue(read > 100, "the layer's mixin classes are on the test classpath");
        assertEquals(List.of(), offenders, "a mixin on the overriding effects calls MobEffect.applyEffectTick, which runs native mods' handlers for them");
    }

    @Test
    void cancelKeepsTheEffect() {
        CallbackInfoReturnable<Boolean> cancelled = new CallbackInfoReturnable<>("applyEffectTick", true);
        cancelled.cancel();
        MixinTargetCompat.keepEffect(cancelled);
        assertEquals(Boolean.TRUE, cancelled.getReturnValue());
        CallbackInfoReturnable<Boolean> ran = new CallbackInfoReturnable<>("applyEffectTick", true);
        MixinTargetCompat.keepEffect(ran);
        assertFalse(ran.isCancelled());
        assertNull(ran.getReturnValue());
    }
}
