"""Private dead code: a soft symbol held only by private methods nothing in the jar reaches gets a note; the rating stays.

run: python tools/compat/test_dead_code.py     (compiles a tiny jar with the javac of JAVA_HOME or PATH; skipped without one)
"""
import pathlib
import shutil
import subprocess
import sys
import tempfile
import unittest
import zipfile

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import load_path  # noqa: E402
import probe  # noqa: E402
from test_rating import javac  # noqa: E402

SOURCES = {
    "ext/Gone.java": "package ext; public interface Gone { int amount(); }",
    "ext/Api.java": "package ext; public class Api { public static void call() {} }",
    "a/Widget.java": """package a;
public class Widget {
    public static Object live(Object o) { return o instanceof ext.Gone ? null : o; }
    private static long deadBranch(Object o) { return o instanceof ext.Gone g ? g.amount() : 0; }
    private static void deadCall() { ext.Api.call(); }
    private static void namedCall() { ext.Api.call(); }
    private static void lambdaCall() { ext.Api.call(); }
    private static void calledCall() { ext.Api.call(); }
    public static void entry() { calledCall(); Runnable r = Widget::lambdaCall; r.run(); }
    public static String name() { return "namedCall"; }
}""",
    "a/Holder.java": """package a;
public class Holder {
    private ext.Gone field;
    private static int deadUse(Object o) { return ((ext.Gone) o).amount(); }
}""",
}


@unittest.skipUnless(javac(), "no javac")
class PrivateDeadCode(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tmp = pathlib.Path(tempfile.mkdtemp(prefix="dead-code-"))
        src, out = cls.tmp / "src", cls.tmp / "classes"
        files = []
        for name, text in SOURCES.items():
            f = src / name
            f.parent.mkdir(parents=True, exist_ok=True)
            f.write_text(text, encoding="utf-8")
            files.append(str(f))
        subprocess.run([javac(), "-d", str(out), "-proc:none", *files], check=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        cls.jar = cls.tmp / "a.jar"
        with zipfile.ZipFile(cls.jar, "w") as z:
            for f in out.rglob("*.class"):
                rel = f.relative_to(out).as_posix()
                if rel.startswith("a/"):
                    z.write(f, rel)

    @classmethod
    def tearDownClass(cls):
        shutil.rmtree(cls.tmp, ignore_errors=True)

    def dead(self, *syms):
        return load_path.private_dead_symbols(self.jar, list(syms))

    def test_a_call_held_only_by_an_uncalled_private_method_is_dead(self):
        self.assertEqual(self.dead(("method", "ext/Api.call()V")), set(), "called, method reference and name in a string keep three holders alive")
        self.assertEqual(self.dead(("method", "ext/Gone.amount()I")), {("method", "ext/Gone.amount()I")}, "both holders (Widget.deadBranch, Holder.deadUse) are dead")
        self.assertEqual(self.dead(("method", "ext/Api.call()V"), ("method", "ext/Gone.amount()I")), {("method", "ext/Gone.amount()I")})

    def test_a_class_used_in_live_code_or_a_field_type_is_not_dead(self):
        self.assertEqual(self.dead(("class", "ext/Gone")), set())

    def test_only_dead_private_holders(self):
        jar = self.tmp / "b.jar"
        with zipfile.ZipFile(self.jar) as src, zipfile.ZipFile(jar, "w") as z:
            for n in src.namelist():
                if n != "a/Holder.class":
                    z.writestr(n, src.read(n))
        # Widget.live uses Gone through instanceof: the class stays alive, its member read sits only in deadBranch
        self.assertEqual(load_path.private_dead_symbols(jar, [("class", "ext/Gone"), ("method", "ext/Gone.amount()I")]), {("method", "ext/Gone.amount()I")})

    def test_the_note_keeps_the_rating(self):
        rec = {"jar": "a.jar", "mc": "1.20.1", "result": "unresolved", "soft": True, "unresolved": 1, "missing": ["ext.Gone"], "deadCode": ["ext.Gone"]}
        self.assertEqual(probe.kind(rec), "soft")
        self.assertIn("Dead code (Gone): held only by private methods that nothing in the jar calls", probe.note_links(rec, ""))


if __name__ == "__main__":
    unittest.main()
