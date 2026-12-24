#!/usr/bin/env python3
"""Builds the test mod of scenario mixin1201-dimension-swap: a Forge 1.20.1 jar whose mixins answer another destination level from
@ModifyVariable handlers at the head of Entity.changeDimension(ServerLevel) (m_5489_, through a refmap as real mods ship it) and
ServerPlayer.changeDimension(ServerLevel, ITeleporter) (Forge's own method, remap = false).

The handlers answer LcTestDimSwap.target when a scenario has set it (no Minecraft member calls in the mod, so nothing depends on SRG names).

    py -3 tools/dev/verify/gen_dimension_swap_mod.py <out dir>      (writes <out dir>/lctestdim-1.0.jar)

Needs JDK 21's javac and jar (JAVA_HOME or PATH), the merged NeoForge jar of a build (build/moddev/artifacts/neoforge-*-merged.jar) and
Mixin 0.8 from the Gradle cache. The jar is a test fixture: keep it in a gitignored test-mods-* folder, never commit it.
"""
import glob
import json
import os
import shutil
import subprocess
import sys
import tempfile

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", ".."))

SOURCES = {
    "net/minecraftforge/fml/common/Mod.java": """package net.minecraftforge.fml.common;
@java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME)
@java.lang.annotation.Target(java.lang.annotation.ElementType.TYPE)
public @interface Mod { String value(); }
""",
    "net/minecraftforge/common/util/ITeleporter.java": """package net.minecraftforge.common.util;
public interface ITeleporter {}
""",
    "lctest/dim/LcTestDim.java": """package lctest.dim;
@net.minecraftforge.fml.common.Mod("lctestdim")
public class LcTestDim {}
""",
    "lctest/dim/LcTestDimSwap.java": """package lctest.dim;
/** The level the handlers answer instead of the one they are handed; null: the handed one. Set by the scenario. */
public final class LcTestDimSwap {
    public static volatile Object target;
    public static volatile int calls;
    public static net.minecraft.server.level.ServerLevel swap(net.minecraft.server.level.ServerLevel level) {
        calls++;
        Object t = target;
        return t != null ? (net.minecraft.server.level.ServerLevel) t : level;
    }
}
""",
    "lctest/dim/mixin/EntityDimMixin.java": """package lctest.dim.mixin;
@org.spongepowered.asm.mixin.Mixin(net.minecraft.world.entity.Entity.class)
public abstract class EntityDimMixin {
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "changeDimension", at = @org.spongepowered.asm.mixin.injection.At("HEAD"), argsOnly = true)
    private net.minecraft.server.level.ServerLevel lctestdim$swap(net.minecraft.server.level.ServerLevel level) {
        return lctest.dim.LcTestDimSwap.swap(level);
    }
}
""",
    "lctest/dim/mixin/ServerPlayerDimMixin.java": """package lctest.dim.mixin;
@org.spongepowered.asm.mixin.Mixin(net.minecraft.server.level.ServerPlayer.class)
public abstract class ServerPlayerDimMixin {
    @org.spongepowered.asm.mixin.injection.ModifyVariable(
            method = "changeDimension(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraftforge/common/util/ITeleporter;)Lnet/minecraft/world/entity/Entity;",
            at = @org.spongepowered.asm.mixin.injection.At("HEAD"), argsOnly = true, remap = false)
    private net.minecraft.server.level.ServerLevel lctestdim$swap(net.minecraft.server.level.ServerLevel level) {
        return lctest.dim.LcTestDimSwap.swap(level);
    }
}
""",
}

MODS_TOML = """modLoader="javafml"
loaderVersion="[47,)"
license="MIT"
[[mods]]
modId="lctestdim"
version="1.0"
displayName="LC test: changeDimension destination swap"
[[dependencies.lctestdim]]
    modId="forge"
    mandatory=true
    versionRange="[47,)"
    ordering="NONE"
    side="BOTH"
[[dependencies.lctestdim]]
    modId="minecraft"
    mandatory=true
    versionRange="[1.20.1,1.20.2)"
    ordering="NONE"
    side="BOTH"
"""

ENTITY_TARGET = "m_5489_(Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/entity/Entity;"


def tool(name):
    home = os.environ.get("JAVA_HOME")
    if home:
        for ext in ("", ".exe"):
            p = os.path.join(home, "bin", name + ext)
            if os.path.isfile(p):
                return p
    p = shutil.which(name)
    if not p:
        sys.exit(name + " not found: set JAVA_HOME to JDK 21")
    return p


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    out = os.path.abspath(sys.argv[1])
    merged = sorted(glob.glob(os.path.join(ROOT, "build", "moddev", "artifacts", "neoforge-*-merged.jar")))
    mixin = sorted(glob.glob(os.path.join(os.path.expanduser("~"), ".gradle", "caches", "modules-2", "files-2.1", "org.spongepowered", "mixin", "0.8*", "*",
                                          "mixin-0.8*.jar")))
    mixin = [m for m in mixin if not m.endswith("-sources.jar")]
    if not merged or not mixin:
        sys.exit("needs a build's merged NeoForge jar and Mixin 0.8 in the Gradle cache")
    work = tempfile.mkdtemp(prefix="lctestdim-")
    try:
        src, classes = os.path.join(work, "src"), os.path.join(work, "classes")
        for rel, text in SOURCES.items():
            p = os.path.join(src, rel)
            os.makedirs(os.path.dirname(p), exist_ok=True)
            with open(p, "w", encoding="utf-8", newline="\n") as f:
                f.write(text)
        files = [os.path.join(src, rel) for rel in SOURCES]
        subprocess.run([tool("javac"), "--release", "17", "-proc:none", "-nowarn", "-implicit:none", "-sourcepath", src, "-Xprefer:newer", "-cp", os.pathsep.join([merged[-1], mixin[-1]]), "-d", classes] + files,
                       check=True)
        # the stand-ins of Forge's own types stay out of the jar: the game has them
        shutil.rmtree(os.path.join(classes, "net"))
        meta = os.path.join(classes, "META-INF")
        os.makedirs(meta, exist_ok=True)
        with open(os.path.join(meta, "mods.toml"), "w", encoding="utf-8", newline="\n") as f:
            f.write(MODS_TOML)
        with open(os.path.join(classes, "lctestdim.mixins.json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump({"required": True, "minVersion": "0.8", "package": "lctest.dim.mixin", "compatibilityLevel": "JAVA_17",
                       "refmap": "lctestdim.refmap.json", "mixins": ["EntityDimMixin", "ServerPlayerDimMixin"],
                       "injectors": {"defaultRequire": 1}}, f, indent=2)
        mappings = {"lctest/dim/mixin/EntityDimMixin": {"changeDimension": ENTITY_TARGET}}
        with open(os.path.join(classes, "lctestdim.refmap.json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump({"mappings": mappings, "data": {"searge": mappings}}, f, indent=2)
        manifest = os.path.join(work, "MANIFEST.MF")
        with open(manifest, "w", encoding="utf-8", newline="\n") as f:
            f.write("Manifest-Version: 1.0\nMixinConfigs: lctestdim.mixins.json\n")
        os.makedirs(out, exist_ok=True)
        jar = os.path.join(out, "lctestdim-1.0.jar")
        if os.path.exists(jar):
            os.remove(jar)
        subprocess.run([tool("jar"), "cfm", jar, manifest, "-C", classes, "."], check=True)
        print(jar)
    finally:
        shutil.rmtree(work, ignore_errors=True)


if __name__ == "__main__":
    main()
