import os
import sys
import tempfile
import os
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import verify

LOG = """[13Nov2026 13:25:50.000] [main/INFO] [LegacyConnector/]: Legacy mods loaded in 5123 ms (2 failed)
[13Nov2026 13:25:51.000] [main/INFO] [LegacyConnector/Content/]: Legacy content: 3 mods, 120 items, 85 blocks, 12 entity types, 4 spawn eggs
  thaumcraft   100 items    80 blocks    10 entities
[13Nov2026 13:25:52.000] [Server thread/INFO] [x]: 1.12.2 item placement: 70 of 80 placed (3 only while sneaking: [], failing: []
[13Nov2026 13:25:53.000] [Server thread/INFO] [x]: BLOCK SELF TEST: 85 placed, 80 still there after 60 ticks, 10 activated, 3 with problems
  foo: bar
[13Nov2026 13:25:54.000] [Server thread/INFO] [x]: ENTITY SELF TEST: 9 alive, 1 removed, 1 failed, 2 not spawned of 12 types
[13Nov2026 13:25:54.515] [Server thread/INFO] [x]: SILENT FAILURE CHECKS: 6 passed, 1 failed
[13Nov2026 13:25:55.000] [Server thread/INFO] [LegacyConnector/Mixins/]: Legacy Connector mixins: 140 injectors applied, 2 not applied (plus 5 optional coremod hook injectors not applied, by design) (server started)
java.lang.VerifyError: bad
"""


class ParseTest(unittest.TestCase):
    def test_parse(self):
        with tempfile.TemporaryDirectory() as d:
            open(os.path.join(d, "crash-1.txt"), "w").close()
            m = verify.parse_log(LOG, d)
        self.assertEqual(m["mods_failed"], 2)
        self.assertEqual((m["blocks_placed"], m["blocks_ok"], m["blocks_problems"]), (85, 80, 3))
        self.assertEqual((m["entities_alive"], m["entities_failed"], m["entities_not_spawned"]), (9, 1, 2))
        self.assertEqual(m["silent_failed"], 1)
        self.assertEqual((m["mixins_applied"], m["mixins_not_applied"]), (140, 2))
        self.assertEqual((m["placement_placed"], m["placement_total"]), (70, 80))
        self.assertEqual((m["content_items"], m["content_blocks"], m["content_entities"]), (120, 85, 12))
        self.assertEqual((m["crash_reports"], m["verify_errors"], m["reached_selftest"]), (1, 1, 1))

    def test_no_selftest(self):
        m = verify.parse_log("nothing here", None)
        self.assertEqual(m["reached_selftest"], 0)
        self.assertNotIn("blocks_ok", m)


class CompareTest(unittest.TestCase):
    BASE = {"mods_failed": 0, "blocks_ok": 100, "blocks_problems": 1, "reached_selftest": 1}

    def test_unstable_metric_is_not_compared(self):
        base = {"village_blocks": 685, "blocks_ok": 100, "reached_selftest": 1}
        self.assertEqual(verify.compare(base, {"village_blocks": 163, "blocks_ok": 100, "reached_selftest": 1}, {"village_blocks"})[0], "PASS")
        # only the named metric: another drop in the same suite still fails
        self.assertEqual(verify.compare(base, {"village_blocks": 163, "blocks_ok": 90, "reached_selftest": 1}, {"village_blocks"})[0], "FAIL")
        self.assertEqual(verify.compare(base, {"village_blocks": 163, "blocks_ok": 100, "reached_selftest": 1})[0], "FAIL")

    def test_unstable_marker_needs_a_reason(self):
        import tempfile
        with tempfile.TemporaryDirectory() as d:
            with open(os.path.join(d, "s.txt"), "w", encoding="utf-8") as f:
                f.write("# unstable: village_blocks \u2014 the mod rolls Math.random() per call\n# unstable: blocks_ok\n1.12.2 x\n")
            self.assertEqual(verify.unstable_metrics("s", d), {"village_blocks"})
            self.assertEqual(verify.unstable_metrics("missing", d), set())

    def test_pass(self):
        self.assertEqual(verify.compare(self.BASE, {"mods_failed": 0, "blocks_ok": 98, "blocks_problems": 1, "reached_selftest": 1})[0], "PASS")

    def test_bad_up(self):
        st, regs = verify.compare(self.BASE, {"mods_failed": 1, "blocks_ok": 100, "blocks_problems": 1, "reached_selftest": 1})
        self.assertEqual(st, "FAIL")
        self.assertIn("mods_failed", regs[0])

    def test_good_down_more_than_two_percent(self):
        self.assertEqual(verify.compare(self.BASE, {"blocks_ok": 97, "reached_selftest": 1})[0], "FAIL")

    def test_entities_alive_is_noisy(self):
        base = {"entities_alive": 100, "reached_selftest": 1}
        self.assertEqual(verify.compare(base, {"entities_alive": 92, "reached_selftest": 1})[0], "PASS")
        self.assertEqual(verify.compare(base, {"entities_alive": 85, "reached_selftest": 1})[0], "FAIL")

    def test_entities_alive_one_entity_slack(self):
        # a small suite: one entity killed by a neighbour's explosion is placement luck, two is a regression
        base = {"entities_alive": 3, "reached_selftest": 1}
        self.assertEqual(verify.compare(base, {"entities_alive": 2, "reached_selftest": 1})[0], "PASS")
        self.assertEqual(verify.compare(base, {"entities_alive": 1, "reached_selftest": 1})[0], "FAIL")

    def test_suite_slack_smoke_small1122(self):
        base = {"entities_alive": 19, "reached_selftest": 1}
        for alive, want in ((19, "PASS"), (18, "PASS"), (16, "PASS"), (15, "FAIL")):
            self.assertEqual(verify.compare(base, {"entities_alive": alive, "reached_selftest": 1}, (), "smoke-small1122")[0], want, alive)
        # other suites keep the global slack
        self.assertEqual(verify.compare(base, {"entities_alive": 16, "reached_selftest": 1}, (), "other")[0], "FAIL")

    def test_entities_alive_floor(self):
        # a measured floor replaces the relative tolerance: anything at or above it passes, below it fails
        base = {"entities_alive": 38, "entities_alive_min": 31, "reached_selftest": 1}
        self.assertEqual(verify.compare(base, {"entities_alive": 32, "reached_selftest": 1})[0], "PASS")
        self.assertEqual(verify.compare(base, {"entities_alive": 31, "reached_selftest": 1})[0], "PASS")
        st, regs = verify.compare(base, {"entities_alive": 30, "reached_selftest": 1})
        self.assertEqual(st, "FAIL")
        self.assertIn("floor 31", regs[0])

    def test_ledger_summary_parsed(self):
        m = verify.parse_log("[x] LEDGER SUMMARY: swallowed=2/40 stub_hit=12/3381 miss_name=300/9000 gen_dropped=1/17 shader=0/0; self-test probes 3\n")
        self.assertEqual((m["ledger_swallowed"], m["ledger_stub_hit"], m["ledger_miss_name"], m["ledger_gen_dropped"], m["selftest_probes"]), (2, 12, 300, 1, 3))

    def test_never_posted_from_the_degraded_file(self):
        log = "[21Dec2026 12:38:00.000] [main/INFO] [x]: start\n[x] LEDGER SUMMARY: event_never_posted=91/127 swallowed=0/0; self-test probes 0\n"
        deg = ("Degraded behaviour (written 2026-12-21T12:40:22): 9 distinct event(s) in 3 place(s)\n"
               "  Baubles\n    legacy event with subscribers that the layer never posted: 4 distinct, 4 time(s)\n"
               "      1.7.10-fml a.B x1: subscribed\n"
               "    swallowed failure: 2 distinct, 3 time(s)\n"
               "  quark\n    legacy event with subscribers that the layer never posted: 23 distinct, 24 time(s)\n")
        m = verify.parse_log(log, None, deg)
        self.assertEqual((m["ledger_event_never_posted_pairs"], m["ledger_event_never_posted"]), (27, 91))
        # a file left from an earlier run in the folder is not read
        self.assertNotIn("ledger_event_never_posted_pairs", verify.parse_log(log, None, deg.replace("12:40:22", "12:30:00")))
        # without a file only the summary's count is measured, as before
        self.assertNotIn("ledger_event_never_posted_pairs", verify.parse_log(log))
        # a run whose final file lists none is 0
        self.assertEqual(verify.parse_log(log, None, "Degraded behaviour (written 2026-12-21T12:40:22): 0 distinct event(s)\n")["ledger_event_never_posted_pairs"], 0)
        # --update stores the pairs and drops the summary count
        self.assertEqual(verify.baseline_entry(m), {k: v for k, v in m.items() if k != "ledger_event_never_posted"})

    def test_old_baseline_compares_the_summary_count(self):
        run = {"ledger_event_never_posted": 97, "ledger_event_never_posted_pairs": 81, "reached_selftest": 1}
        # an old baseline (summary count only) still compares the summary count, and ignores the pairs
        st, regs = verify.compare({"ledger_event_never_posted": 85, "reached_selftest": 1}, run)
        self.assertEqual(st, "FAIL")
        self.assertIn("ledger_event_never_posted: baseline 85, measured 97", regs)
        self.assertEqual(verify.compare({"ledger_event_never_posted": 97, "reached_selftest": 1}, run)[0], "PASS")
        # a new baseline (pairs only) compares the pairs, not the summary count
        self.assertEqual(verify.compare({"ledger_event_never_posted_pairs": 81, "reached_selftest": 1}, run)[0], "PASS")
        st, regs = verify.compare({"ledger_event_never_posted_pairs": 70, "reached_selftest": 1}, run)
        self.assertEqual(st, "FAIL")
        self.assertIn("ledger_event_never_posted_pairs", regs[0])

    def test_ledger_keys_compared_with_slack(self):
        base = {"ledger_swallowed": 2, "ledger_stub_hit": 100, "ledger_miss_name": 10, "reached_selftest": 1}
        self.assertEqual(verify.compare(base, {"ledger_swallowed": 4, "ledger_stub_hit": 105, "ledger_miss_name": 500, "reached_selftest": 1})[0], "PASS")
        st, regs = verify.compare(base, {"ledger_swallowed": 5, "ledger_stub_hit": 100, "reached_selftest": 1})
        self.assertEqual(st, "FAIL")
        self.assertIn("ledger_swallowed", regs[0])
        # a run without the summary line (an older build) is not compared
        self.assertEqual(verify.compare(base, {"reached_selftest": 1})[0], "PASS")

    def test_not_reached(self):
        self.assertEqual(verify.compare(self.BASE, {"reached_selftest": 0})[0], "FAIL")
        self.assertEqual(verify.compare(None, {"reached_selftest": 0})[0], "FAIL")

    def test_new(self):
        self.assertEqual(verify.compare(None, {"reached_selftest": 1})[0], "NEW")

    def test_failed_mods_1201(self):
        log = "[x] Loading errors encountered:" + chr(10) + chr(9) + "- Mekanism (mekanism) has failed to load correctly" + chr(10) + chr(9) + "  java.lang.IncompatibleClassChangeError: boom" + chr(10) + chr(9) + "- Mod foo requires bar 0 or above" + chr(10) * 2 + chr(9) + "at x.y(Z.java)" + chr(10)
        m = verify.parse_log(log)
        self.assertEqual(m["mods_failed_1201"], 2)
        self.assertEqual(m["failed_mods_1201"]["mekanism"], "java.lang.IncompatibleClassChangeError: boom")
        self.assertIn("foo", m["failed_mods_1201"])
        self.assertEqual(verify.parse_log("Legacy 1.20.1 mods: 3 loaded, 0 failed")["mods_loaded_1201"], 3)


class ResumeTest(unittest.TestCase):
    def test_result_files_resume_and_collect(self):
        ok = {"suite": "a", "metrics": {"reached_selftest": 1}}
        with tempfile.TemporaryDirectory() as d:
            verify.write_result(d, "a", "run1", "rev1", ok)
            verify.write_result(d, "b", "run1", "rev1", {"suite": "b", "setup": "x"})
            verify.write_result(d, "c", "run1", "rev1", {"suite": "c", "metrics": {}, "note": "timed out after 900s"})
            verify.write_result(d, "e", "run2", "rev1", {"suite": "e", "metrics": {"reached_selftest": 1}})
            self.assertTrue(verify.reusable(d, "a", "run1", "rev1"))
            self.assertFalse(verify.reusable(d, "a", "run1", "rev2"))   # other revision
            self.assertFalse(verify.reusable(d, "a", "run2", "rev1"))   # other run
            self.assertFalse(verify.reusable(d, "b", "run1", "rev1"))   # SETUP runs again
            self.assertFalse(verify.reusable(d, "c", "run1", "rev1"))   # timeout runs again
            self.assertFalse(verify.reusable(d, "zz", "run1", "rev1"))
            self.assertEqual([r["suite"] for r in verify.collect(d, "run1", ["c", "a", "e"])], ["c", "a"])
            self.assertEqual(sorted(r["suite"] for r in verify.collect(d, "run1")), ["a", "b", "c"])
            with open(os.path.join(d, "verify-bad-result.json"), "w") as f:
                f.write("{half")
            self.assertEqual(len(verify.collect(d, "run1")), 3)

    def test_report_run(self):
        import contextlib
        import io
        with tempfile.TemporaryDirectory() as d:
            verify.write_result(d, "a", "r", "x", {"suite": "a", "metrics": {"reached_selftest": 1, "blocks_ok": 5}})
            base = os.path.join(d, "base.json")
            with open(base, "w") as f:
                f.write('{"a": {"reached_selftest": 1, "blocks_ok": 5}}')
            out = io.StringIO()
            with contextlib.redirect_stdout(out):
                rc = verify.main(["verify.py", "report", base, "--run", "r", "--dir", d])
            self.assertEqual(rc, 0)
            self.assertIn("PASS", out.getvalue())
            with contextlib.redirect_stderr(io.StringIO()):
                self.assertEqual(verify.main(["verify.py", "report", base, "--run", "nope", "--dir", d]), 2)


if __name__ == "__main__":
    unittest.main()
