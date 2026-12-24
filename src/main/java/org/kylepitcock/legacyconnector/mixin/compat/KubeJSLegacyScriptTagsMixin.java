package org.kylepitcock.legacyconnector.mixin.compat;

import org.kylepitcock.legacyconnector.compat.kubejs.LegacyScriptTags;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * KubeJS 2001 and 1902 (hosted 1.20.1 and 1.19.2 KubeJS): a script's source lines, once read, get their Forge tag literals in the converted data's spelling
 * ({@link LegacyScriptTags}; in memory only, the file is never written). Only while the hosted 1.20.1 KubeJS is loaded: a native KubeJS is never touched.
 * The lines are read by reflection, not shadowed: KubeJS 1802 has the 1902 preload shape but keeps no lines (a shadow failed the whole mixin there); its
 * source is translated as it is evaluated ({@link KubeJSLegacyScriptSourceMixin}).
 */
@Pseudo
@Mixin(targets = "dev.latvian.mods.kubejs.script.ScriptFileInfo", remap = false)
public abstract class KubeJSLegacyScriptTagsMixin {
    @Shadow(remap = false)
    @Final
    public String location;

    // one handler per version's shape, each pinned by its descriptor: 2001's preload returns nothing, 1902's returns the read error (null when the lines
    // were read), and a name-only selector met the other shape ("CallbackInfoReturnable is required")
    @Inject(method = "preload(Ldev/latvian/mods/kubejs/script/ScriptSource;)V", at = @At("TAIL"), remap = false, require = 0)
    private void legacyconnector$translateForgeTags(CallbackInfo ci) {
        legacyconnector$translate();
    }

    @Inject(method = "preload(Ldev/latvian/mods/kubejs/script/ScriptSource;)Ljava/lang/Throwable;", at = @At("TAIL"), remap = false, require = 0)
    private void legacyconnector$translateForgeTags1902(CallbackInfoReturnable<Throwable> ci) {
        legacyconnector$translate();
    }

    private void legacyconnector$translate() {
        if (org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime.modIds().contains("kubejs")) LegacyScriptTags.translate(location, LegacyScriptTags.linesOf(this));
    }
}
