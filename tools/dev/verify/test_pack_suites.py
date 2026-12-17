import os
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import pack_suites


def jar(folder, name, classes):
    path = Path(folder) / name
    with zipfile.ZipFile(path, "w") as z:
        for cls, body in classes.items():
            z.writestr(cls + ".class", body)
    return path


class LibraryUsersTest(unittest.TestCase):
    def test_a_jar_naming_an_id_less_librarys_packages_needs_it(self):
        with tempfile.TemporaryDirectory() as d:
            lib = jar(d, "lib.jar", {"rikka/lib/tile/Base": b"x"})
            mod = jar(d, "mod.jar", {"me/mod/Tile": b"extends rikka/lib/tile/Base"})
            other = jar(d, "other.jar", {"me/other/Thing": b"nothing"})
            users = pack_suites.library_users([lib, mod, other], {"lib.jar"})
            self.assertEqual(users, {"mod.jar": {"lib.jar"}})

    def test_a_package_two_jars_define_points_to_neither(self):
        with tempfile.TemporaryDirectory() as d:
            a = jar(d, "a.jar", {"shared/api/A": b"x"})
            b = jar(d, "b.jar", {"shared/api/B": b"x"})
            mod = jar(d, "mod.jar", {"me/mod/M": b"shared/api/A"})
            self.assertEqual(pack_suites.library_users([a, b, mod], {"a.jar", "b.jar"}), {})


MOD = b"Lnet/minecraftforge/fml/common/Mod;"


class SoftDependencyTest(unittest.TestCase):
    def test_a_load_order_dependency_the_main_class_names_is_needed(self):
        with tempfile.TemporaryDirectory() as d:
            api = jar(d, "api.jar", {"rs/api/Node": b"x"})
            mod = jar(d, "mod.jar", {"me/mod/Main": MOD + b"rs/api/Node"})
            jei = jar(d, "jei.jar", {"jei/api/Plugin": b"x"})
            # named by a plugin class only (it loads beside that mod alone): not needed
            plugin = jar(d, "plugin.jar", {"me/plugin/Main": MOD, "me/plugin/JeiPlugin": b"implements jei/api/Plugin"})
            users = pack_suites.library_users([api, mod, jei, plugin], set(), {"mod.jar": {"api.jar", "jei.jar"}, "plugin.jar": {"jei.jar"}})
            self.assertEqual(users, {"mod.jar": {"api.jar"}})

    def test_after_but_not_required_after_counts_as_soft(self):
        with tempfile.TemporaryDirectory() as d:
            mod = jar(d, "mod.jar", {"me/mod/Main": b"Lnet/minecraftforge/fml/common/Mod;required-after:core;after:storage"})
            self.assertEqual(pack_suites.soft_deps(mod), {"storage"})


if __name__ == "__main__":
    unittest.main()
