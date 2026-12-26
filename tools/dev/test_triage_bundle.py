#!/usr/bin/env python3
"""Offline CLI tests for triage_bundle.py using synthetic reports."""
import subprocess
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path


SCRIPT = Path(__file__).with_name("triage_bundle.py")
STUB_HEADING = "call reached a stub or default return of the legacy API"
LEDGER = f"""Degraded behaviour: synthetic fixture
  mod-a
    {STUB_HEADING}: 2 distinct, 13 time(s)
      example/OldApi.first()V x4
      example/OldApi.second()V x9
    exception swallowed by the layer: 1 distinct, 50 time(s)
      unrelated failure x50
  mod-b
    {STUB_HEADING}: 1 distinct, 2 time(s)
      example/OtherApi.call()V x2
"""
SUMMARY = f"""Runtime diagnostics ledgers (per mod)
Degraded behaviour: synthetic fixture
  mod-a
    {STUB_HEADING}: 9 distinct, 900 time(s)
      example/OldApi.first()V x4
      ...(+8 more)
Runtime problems
  not a ledger owner
    {STUB_HEADING}: 1 distinct, 99 time(s)
      example/Unrelated.report()V x99
"""


class TriageBundleTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.folder = Path(folder.name)

    def text_input(self, name, text):
        path = self.folder / name
        path.write_text(text, encoding="utf-8")
        return path

    def run_triage(self, path, *options):
        return subprocess.run([sys.executable, str(SCRIPT), str(path), *options],
                              check=True, capture_output=True, encoding="utf-8").stdout

    def test_stub_view_filters_and_sorts_by_count(self):
        path = self.text_input("legacyconnector-degraded.txt", LEDGER)
        out = self.run_triage(path, "--stubs-only")
        self.assertIn("mod-a: 13 listed hit(s)", out)
        self.assertIn("mod-b: 2 listed hit(s)", out)
        self.assertLess(out.index("mod-a"), out.index("mod-b"))
        self.assertLess(out.index("second()V x9"), out.index("first()V x4"))
        self.assertNotIn("unrelated failure", out)
        self.assertNotIn("mod-b", self.run_triage(path, "--stubs-only", "--top", "1"))

    def test_bundle_prefers_full_ledger_over_summary(self):
        path = self.folder / "legacyconnector-bundle-test.zip"
        with zipfile.ZipFile(path, "w") as bundle:
            bundle.writestr("logs/legacyconnector-report.txt", SUMMARY)
            bundle.writestr("logs/legacyconnector-degraded.txt", LEDGER)
            bundle.writestr("legacyconnector-probe-test.txt", "probe details")
        out = self.run_triage(path, "--stubs-only")
        self.assertIn("mod-a: 13 listed hit(s)", out)
        self.assertNotIn("Report summary", out)
        self.assertNotIn("probe details", out)
        self.assertNotIn("Runtime problems", out)
        default = self.run_triage(path)
        self.assertIn("SUSPECTS", default)
        self.assertIn("[swallowed failure] unrelated failure x50", default)
        self.assertIn("RUNTIME PROBLEMS", default)
        self.assertIn("probe details", default)
        self.assertNotIn("RECORDED RUNTIME STUB HITS", default)

    def test_report_summary_counts_only_visible_stub_rows(self):
        path = self.text_input("legacyconnector-report.txt", SUMMARY)
        out = self.run_triage(path, "--stubs-only")
        self.assertIn("Report summary may omit entries", out)
        self.assertIn("mod-a: 4 listed hit(s)", out)
        self.assertNotIn("900", out)
        self.assertNotIn("Unrelated", out)

    def test_no_recorded_stub_hits_does_not_imply_no_calls(self):
        path = self.text_input("legacyconnector-degraded.txt", """Degraded behaviour: synthetic fixture
  mod-a
    member missing in 1.21.1: 1 distinct, 3 time(s)
      example/LinkOnly.call()V x3
""")
        out = self.run_triage(path, "--stubs-only")
        self.assertIn("This does not establish that no stubs were called.", out)
        self.assertNotIn("LinkOnly", out)


if __name__ == "__main__":
    unittest.main()