#!/usr/bin/env python3
"""Tests of the per-class multi-loader rule (multiloader_soft.py) and its use in link_rate_1192.py --jars.

run: python tools/compat/test_multiloader_soft.py     (compiles a tiny jar with the javac of JAVA_HOME or PATH; skipped without one)
"""
import os
import pathlib
import shutil
import subprocess
import sys
import tempfile
import unittest
import zipfile

HERE = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import link_rate_1192  # noqa: E402
import multiloader_soft  # noqa: E402
from test_rating import javac  # noqa: E402

SOURCES = {
    # stand-ins compiled against and left out of the jar
    "net/minecraftforge/fml/common/Mod.java": "package net.minecraftforge.fml.common; public @interface Mod { String value(); }",
    "org/spongepowered/asm/mixin/Mixin.java": "package org.spongepowered.asm.mixin; public @interface Mixin { Class<?>[] value(); }",
    "net/minecraft/class_1234.java": "package net.minecraft; public class class_1234 { public static void m() {} }",
    # Forge side: Main -> Common; Common names a.ByName in a string (a version switch Forge may take)
    "a/Main.java": "package a; @net.minecraftforge.fml.common.Mod(\"a\") public class Main { public void go() { new Common().run(); } }",
    "a/Common.java": "package a; public class Common { public void run() { try { Class.forName(\"a.ByName\"); } catch (Exception e) { } } }",
    "a/ByName.java": "package a; public class ByName { public void run() { net.minecraft.class_1234.m(); } }",
    # Fabric side: FabricMain (fabric.mod.json entrypoint) -> FabricOnly; FabricMixin is a mixin only the Fabric config lists
    "a/fabric/FabricMain.java": "package a.fabric; public class FabricMain { public void init() { new FabricOnly().run(); } }",
    "a/fabric/FabricOnly.java": "package a.fabric; public class FabricOnly { public void run() { net.minecraft.class_1234.m(); } }",
    "a/fabric/FabricMixin.java": "package a.fabric; @org.spongepowered.asm.mixin.Mixin(Object.class) public class FabricMixin { void x() { net.minecraft.class_1234.m(); } }",
    # Forge mixin (listed in the Forge config): always runs
    "a/forge/ForgeMixin.java": "package a.forge; @org.spongepowered.asm.mixin.Mixin(Object.class) public class ForgeMixin { void x() { new a.Common(); } }",
    # an unused branch of a multi-version library
    "a/v12/Orphan.java": "package a.v12; public class Orphan { public void run() { net.minecraft.class_1234.m(); } }",
}
MANIFEST = "Manifest-Version: 1.0\r\nMixinConfigs: a.forge.mixins.json\r\n\r\n"
FORGE_CFG = '{"package": "a.forge", "mixins": ["ForgeMixin"]}'
FABRIC_CFG = '{"package": "a.fabric", "mixins": ["FabricMixin"]}'
FABRIC_JSON = '{"schemaVersion": 1, "id": "a", "entrypoints": {"main": ["a.fabric.FabricMain"]}, "mixins": ["a.fabric.mixins.json"]}'
SYM = "net/minecraft/class_1234.m()V"


@unittest.skipUnless(javac(), "no javac")
class PerClassRule(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tmp = pathlib.Path(tempfile.mkdtemp(prefix="multiloader-test-"))
        src, out = cls.tmp / "src", cls.tmp / "classes"
        files = []
        for name, text in SOURCES.items():
            f = src / name
            f.parent.mkdir(parents=True, exist_ok=True)
            f.write_text(text, encoding="utf-8")
            files.append(str(f))
        subprocess.run([javac(), "-d", str(out), "-proc:none", *files], check=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        cls.jars = cls.tmp / "jars"
        cls.jars.mkdir()
        cls.jar = cls.jars / "multi.jar"
        with zipfile.ZipFile(cls.jar, "w") as z:
            for f in out.rglob("*.class"):
                rel = f.relative_to(out).as_posix()
                if rel.startswith("a/"):
                    z.write(f, rel)
            z.writestr("META-INF/MANIFEST.MF", MANIFEST)
            z.writestr("META-INF/mods.toml", 'modLoader="javafml"\n[[mods]]\nmodId="a"\n')
            z.writestr("a.forge.mixins.json", FORGE_CFG)
            z.writestr("a.fabric.mixins.json", FABRIC_CFG)
            z.writestr("fabric.mod.json", FABRIC_JSON)
        cls.scan = multiloader_soft.scan(str(cls.jar))

    @classmethod
    def tearDownClass(cls):
        shutil.rmtree(cls.tmp, ignore_errors=True)

    def test_forge_reach(self):
        r = self.scan["reach"]
        self.assertIn("a/Common", r)
        self.assertIn("a/forge/ForgeMixin", r)       # listed in the Forge mixin config: an entry point
        self.assertIn("a/ByName", r)                 # named in a string by a reachable class: counted as reachable
        self.assertNotIn("a/fabric/FabricOnly", r)
        self.assertNotIn("a/fabric/FabricMixin", r)  # only the Fabric config lists it
        self.assertNotIn("a/v12/Orphan", r)

    def test_guards(self):
        self.assertIn("a.fabric.FabricMain (Fabric/Quilt entrypoint)", multiloader_soft.guard(self.scan, "a/fabric/FabricOnly"))
        self.assertIn("a.fabric.FabricMixin (mixin no Forge config lists)", multiloader_soft.guard(self.scan, "a/fabric/FabricMixin"))
        self.assertIn("no entry point", multiloader_soft.guard(self.scan, "a/v12/Orphan"))

    def test_a_symbol_forge_can_reach_stays_hard(self):
        (kind, sym, soft, holders, guard), = multiloader_soft.verdict(self.scan, [("method", SYM)])
        self.assertFalse(soft)                       # a/ByName holds it too, and Forge may load that class by name
        self.assertIn("a/ByName", holders)
        self.assertIn("a.ByName", guard)

    def test_one_reachable_holder_is_enough(self):
        (kind, sym, soft, holders, guard), = multiloader_soft.verdict(self.scan, [("class", "net/minecraft/class_1234")])
        self.assertEqual(set(holders), {"a/ByName", "a/fabric/FabricOnly", "a/fabric/FabricMixin", "a/v12/Orphan"})
        self.assertFalse(soft)

    def test_a_symbol_nothing_holds_is_hard(self):
        lone = multiloader_soft.verdict(self.scan, [("method", "net/minecraft/Absent.m()V")])[0]
        self.assertFalse(lone[2])                    # no class holds it: proves nothing, hard
        self.assertEqual(lone[4], "no class holds it")

    def test_link_rate_counts_reachable_intermediary_as_a_gap(self):
        lines = [f"multi.jar\tmethod\t{SYM}\n", "multi.jar\trefs\t10\n"]
        unchecked = link_rate_1192.rate_lines(lines)
        self.assertEqual(unchecked["links"], 1)      # old rule: intermediary left out
        checked = link_rate_1192.rate_lines(lines, jar_dirs=[str(self.jars)])
        self.assertEqual(checked["links"], 0)        # held by a class Forge may reach: a real gap
        self.assertEqual(checked["softJars"], 0)


@unittest.skipUnless(javac(), "no javac")
class SoftJar(unittest.TestCase):
    """A jar whose intermediary reference only the Fabric side holds links, as a soft jar."""

    @classmethod
    def setUpClass(cls):
        cls.tmp = pathlib.Path(tempfile.mkdtemp(prefix="multiloader-soft-"))
        src, out = cls.tmp / "src", cls.tmp / "classes"
        keep = {k: v for k, v in SOURCES.items() if not k.startswith("a/") or k in ("a/Main.java", "a/fabric/FabricMain.java", "a/fabric/FabricOnly.java")}
        keep["a/Main.java"] = "package a; @net.minecraftforge.fml.common.Mod(\"a\") public class Main { }"
        files = []
        for name, text in keep.items():
            f = src / name
            f.parent.mkdir(parents=True, exist_ok=True)
            f.write_text(text, encoding="utf-8")
            files.append(str(f))
        subprocess.run([javac(), "-d", str(out), "-proc:none", *files], check=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        cls.jars = cls.tmp / "jars"
        cls.jars.mkdir()
        with zipfile.ZipFile(cls.jars / "soft.jar", "w") as z:
            for f in out.rglob("*.class"):
                rel = f.relative_to(out).as_posix()
                if rel.startswith("a/"):
                    z.write(f, rel)
            z.writestr("fabric.mod.json", FABRIC_JSON)

    @classmethod
    def tearDownClass(cls):
        shutil.rmtree(cls.tmp, ignore_errors=True)

    def test_soft(self):
        lines = [f"soft.jar\tmethod\t{SYM}\n", "soft.jar\trefs\t10\n"]
        r = link_rate_1192.rate_lines(lines, jar_dirs=[str(self.jars)])
        self.assertEqual((r["links"], r["fully"], r["softJars"], r["intermediarySymbols"]), (1, 0, 1, 1))


class LauncherServiceJars(unittest.TestCase):
    """A jar with no mod metadata whose only entry is a modlauncher service is engine, not gaps; a mod that also ships such a service stays a mod."""

    def _jar(self, d, name, files):
        p = os.path.join(d, name)
        with zipfile.ZipFile(p, "w") as z:
            for n, body in files.items():
                z.writestr(n, body)
        return p

    def test_service_only_jar_is_engine_and_left_out(self):
        svc = "META-INF/services/cpw.mods.modlauncher.api.ITransformationService"
        with tempfile.TemporaryDirectory() as d:
            boot = self._jar(d, "boot.jar", {svc: "a.boot.MixinTransformationService\n", "a/boot/X.class": b""})
            mod = self._jar(d, "mod.jar", {svc: "b.Svc\n", "META-INF/mods.toml": "modLoader=\"javafml\"\n"})
            plain = self._jar(d, "plain.jar", {"c/Y.class": b""})
            self.assertEqual("ITransformationService a.boot.MixinTransformationService", multiloader_soft.launcher_service(boot))
            self.assertIsNone(multiloader_soft.launcher_service(mod))
            self.assertIsNone(multiloader_soft.launcher_service(plain))
            lines = ["boot.jar\tclass\tnet/minecraft/launchwrapper/Launch\n", "mod.jar\tclass\tnet/minecraft/world/Gone\n",
                     "plain.jar\tclass\tnet/minecraft/world/Gone\n"]
            r = link_rate_1192.rate_lines(lines, jar_dirs=[d])
            self.assertEqual(1, r["engineJars"])
            self.assertEqual(2, r["jars"])            # the launcher jar is in no percentage
            self.assertEqual(0, r["links"])
            self.assertEqual(0, link_rate_1192.rate_lines(lines)["engineJars"])   # unchecked counting is unchanged


if __name__ == "__main__":
    unittest.main()
