// More Pistons 1.5.0 (1.6.4) + GollumCoreLib: every piston of the mod pushes two stone blocks when powered by a redstone block and retracts when
// it is unpowered (issue 669). Jars in run-subtest/mods/1.6.4. Run: tools/dev/run-server-script.sh more-pistons-164 400 100 --fresh
// 1.6.4 behaviour asserted (the piston facing east, meta 5; Double..Octuple are 2..8 long, the others 1):
//  powered:   rods at 1..n-1, the head (extension) at n, the stones pushed from 1,2 to n+1,n+2 (nothing destroyed or duplicated);
//  unpowered: cells 1..n empty again; a plain piston leaves the stones at n+1,n+2, a sticky one pulls one stone back to cell 1.
// The first run of each piston is east; the Double, Double sticky and Octuple pistons also run in the five other directions (meta 0..4).
// Output: PASS/FAIL lines and a "MOREPISTONS: p passed, f failed" summary.
var X0 = 2600, Y0 = 150, Z0 = 2600, CELL = 24;
var MP = Java.type("mods.morepistons.common.ModMorePistons");
var DIRS = [[0, -1, 0], [0, 1, 0], [0, 0, -1], [0, 0, 1], [-1, 0, 0], [1, 0, 0]];
function wrld() { return Java.type("legacyconnector.v1_7_10.net.minecraft.world.World").mcc$wrap(L.lvl()); }
function kind(x, y, z) {
  var s = L.blk(x, y, z).toLowerCase();
  if (s.indexOf("minecraft:air") >= 0) return "air";
  if (s.indexOf("minecraft:stone") >= 0 && s.indexOf("stone_") < 0) return "stone";
  if (s.indexOf("extension") >= 0) return "head";
  if (s.indexOf("rod") >= 0) return "rod";
  if (s.indexOf("moving_piston") >= 0) return "moving";
  if (s.indexOf("piston") >= 0) return "base";
  return s.replace(/\s+/g, "").substring(0, 30);
}
function lenOf(name) {
  var m = {Quintuple: 5, Quadruple: 4, Sextuple: 6, Septuple: 7, Octuple: 8, Double: 2, Triple: 3};
  for (var k in m) if (name.indexOf(k) >= 0) return m[k];
  return 1;
}
function line(c, n) { var o = []; for (var i = 1; i <= n + 2; i++) o.push(kind(c.x + c.d[0] * i, c.y + c.d[1] * i, c.z + c.d[2] * i)); return o; }
function expectLine(c, phase) {
  var n = c.len, e = [];
  for (var i = 1; i <= n + 2; i++) e.push("air");
  if (phase == "powered") { for (var i = 1; i < n; i++) e[i - 1] = "rod"; e[n - 1] = "head"; e[n] = "stone"; e[n + 1] = "stone"; }
  else if (c.sticky) { e[0] = "stone"; e[n + 1] = "stone"; }
  else { e[n] = "stone"; e[n + 1] = "stone"; }
  return e;
}
function check(phase) {
  G.cells.forEach(function (c) {
    var got = line(c, c.len), exp = expectLine(c, phase);
    var ok = got.join(",") == exp.join(",");
    if (ok) G.pass++; else G.fail++;
    L.say((ok ? "PASS " : "FAIL ") + phase + " " + c.name + " dir" + c.meta + " len" + c.len + (ok ? "" : " expected [" + exp.join(" ") + "] got [" + got.join(" ") + "]"));
  });
}
if (tick == 0) {
  G.pass = 0; G.fail = 0; G.cells = [];
  var blocks = [];
  Java.from(MP.class.getDeclaredFields()).forEach(function (f) {
    if (/PistonBase$/.test(f.getName()) && java.lang.reflect.Modifier.isStatic(f.getModifiers())) { f.setAccessible(true); blocks.push({name: f.getName().replace(/^block/, ""), block: f.get(null)}); }
  });
  L.say("pistons found: " + blocks.length);
  var allDirs = {DoublePistonBase: 1, DoubleStickyPistonBase: 1, OctuplePistonBase: 1};
  var col = 0, row = 0;
  blocks.forEach(function (b) {
    var dirs = allDirs[b.name] ? [5, 0, 1, 2, 3, 4] : [5];
    dirs.forEach(function (m) {
      G.cells.push({name: b.name, block: b.block, meta: m, d: DIRS[m], len: lenOf(b.name), sticky: /Sticky/.test(b.name), x: X0 + (G.cells.length % 8) * CELL + 12, y: Y0 + 10, z: Z0 + Math.floor(G.cells.length / 8) * CELL + 12});
    });
  });
  G.cells.forEach(function (c) { L.platform(c.x - 11, Y0, c.z - 11, 22, 22, 22); });
}
if (tick == 3) {
  var w = wrld();
  G.cells.forEach(function (c) {
    L.lvl().setBlock(new L.BP(c.x + c.d[0], c.y + c.d[1], c.z + c.d[2]), L.Blocks.STONE.defaultBlockState(), 3);
    L.lvl().setBlock(new L.BP(c.x + 2 * c.d[0], c.y + 2 * c.d[1], c.z + 2 * c.d[2]), L.Blocks.STONE.defaultBlockState(), 3);
    w.setBlock(c.x, c.y, c.z, c.block, c.meta, 3);
  });
}
function rsPos(c) { return c.d[1] != 0 ? new L.BP(c.x + 1, c.y, c.z) : new L.BP(c.x, c.y + 1, c.z); }
if (tick == 10) G.cells.forEach(function (c) { L.lvl().setBlock(rsPos(c), L.Blocks.REDSTONE_BLOCK.defaultBlockState(), 3); });
if (tick == 100) check("powered");
if (tick == 102) G.cells.forEach(function (c) { L.lvl().setBlock(rsPos(c), L.Blocks.AIR.defaultBlockState(), 3); });
if (tick == 200) { check("unpowered"); L.say("MOREPISTONS: " + G.pass + " passed, " + G.fail + " failed"); }
L.run(tick);
