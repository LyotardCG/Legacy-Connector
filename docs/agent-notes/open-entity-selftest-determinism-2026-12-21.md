# Open task: make the entity self test deterministic (2026-12-21, after the 0.6.1 release)

Finding (V9, smoke-small1122): `entities_alive` is 16..19 of 42 in identical runs (19 on master 9d9a52619, 18 on c7fd30f61, 16 measured by the lead). The types that flip are
the ones another test spawn kills: quark:foxhound and quark:stoneling ("removed (KILLED, damage explosion)", next to quark:arrow_explosive) and botania:vine_ball
(discards itself without a target). tc4 (33..35 of 50) flips on "KILLED, damage mob" (thaumcraft:eldritchcrab, firebat, mindspider, taintacletiny).
For the release the compare got a per-suite slack (`SUITE_SLACK` in tools/dev/verify/verify.py, smoke-small1122 = 3; tc4 keeps its `entities_alive_min` floor).

To do after the release (it moves many suites' baselines, so not before the pre-flight): spawn the test entities apart or one at a time, or make test spawns immune to damage whose
source is another test spawn, then re-record the baselines (`tools/dev/verify.sh --update`) and drop `SUITE_SLACK`.
