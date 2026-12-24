// Finds the nearest Extrabiomes XL redwood forest of a fresh world, generates the chunks around it and reports the trunk columns of
// the redwood trees (lowest and highest log per column against the ground below): a trunk that starts above the ground is the defect of #674.
//   LIBS=lib tools/dev/run-server-script.sh extrabiomes-redwood-worldgen 300 60 --fresh
var st = (typeof st === "undefined") ? { phase: 0 } : st;
var BL = T("net.minecraft.core.registries.BuiltInRegistries").BLOCK;
function step(n) {
  var level = server.overworld();
  if (st.phase == 0) {
    var reg = level.registryAccess().registryOrThrow(T("net.minecraft.core.registries.Registries").BIOME);
    var names = [], it = reg.keySet().iterator();
    while (it.hasNext()) { var k = it.next(); if (k.getNamespace() == "extrabiomesxl" || /redwood/.test(k.getPath())) names.push(k.toString()); }
    log.info("SERVERSCRIPT: biomes " + names.join(","));
    var target = names.filter(function (s) { return /redwood/.test(s); });
    var found = null;
    for (var i = 0; i < target.length && !found; i++) {
      var key = target[i];
      found = level.findClosestBiome3d(new (Java.extend(T("java.util.function.Predicate"), { test: function (h) { return h.unwrapKey().get().location().toString() == key; } }))(), bp(0, 80, 0), 6400, 64, 64);
      log.info("SERVERSCRIPT: locate " + key + " -> " + found);
    }
    st.pos = found == null ? null : found.getFirst();
    st.phase = 1;
    return;
  }
  if (st.phase == 1) {
    if (st.pos == null) { st.phase = 9; return; }
    var cx0 = st.pos.getX() >> 4, cz0 = st.pos.getZ() >> 4;
    for (var dx = -3; dx <= 3; dx++) for (var dz = -3; dz <= 3; dz++) level.getChunk(cx0 + dx, cz0 + dz);
    st.phase = 2; st.t = n;
    return;
  }
  if (st.phase == 2 && n - st.t > 40) {
    var cx0 = st.pos.getX() >> 4, cz0 = st.pos.getZ() >> 4, out = "trunk columns near " + st.pos + ":", cnt = 0, bad = 0;
    for (var x = (cx0 - 2) * 16; x < (cx0 + 3) * 16; x++) for (var z = (cz0 - 2) * 16; z < (cz0 + 3) * 16; z++) {
      var lo = -1, hi = -1, nl = 0;
      for (var y = 40; y < 200; y++) {
        var k = BL.getKey(level.getBlockState(bp(x, y, z)).getBlock()).getPath();
        if (k.indexOf("log") >= 0) { if (lo < 0) lo = y; hi = y; nl++; }
      }
      if (lo < 0) continue;
      // ground: highest non-air non-log non-leaves block below the lowest log
      var below = BL.getKey(level.getBlockState(bp(x, lo - 1, z)).getBlock()).getPath();
      cnt++;
      if (!/dirt|grass|podzol|coarse|mud|sand|gravel|clay|stone|mycelium/.test(below)) { bad++; if (bad <= 40) { if (st.cols == null) st.cols = []; if (st.cols.length < 6) st.cols.push([x, z]); } if (bad <= 12) out += "\n  col " + x + "," + z + " logs y" + lo + ".." + hi + " (" + nl + ") below=" + below; }
    }
    log.info("SERVERSCRIPT: " + out + "\n  columns with logs " + cnt + ", with no soil under the lowest log " + bad);
    st.phase = 9;
    // trunk columns = vertical runs of >= 8 log blocks; grounded when soil lies right under the run, floating otherwise
    var grounded = 0, floating = 0, ex = "", names = {};
    for (var x = (cx0 - 2) * 16; x < (cx0 + 3) * 16; x++) for (var z = (cz0 - 2) * 16; z < (cz0 + 3) * 16; z++) {
      var run = 0, start = -1;
      for (var y = 40; y < 200; y++) {
        var k = BL.getKey(level.getBlockState(bp(x, y, z)).getBlock()).getPath();
        if (k.indexOf("log") >= 0) { if (run == 0) start = y; run++; names[k] = (names[k] || 0) + 1; }
        else { if (run >= 8) { var b = BL.getKey(level.getBlockState(bp(x, start - 1, z)).getBlock()).getPath(); if (/dirt|grass_block|podzol|sand|mud|gravel/.test(b)) grounded++; else { floating++; if (floating <= 6) ex += "\n  floating trunk column " + x + "," + z + " y" + start + ".." + (y - 1) + " below=" + b; } } run = 0; }
      }
    }
    log.info("SERVERSCRIPT: trunk columns grounded " + grounded + ", floating " + floating + ex + "\n  log blocks by name " + JSON.stringify(names) + "\n  useLegacyRedwoods=" + T("extrabiomes.lib.GeneralSettings").useLegacyRedwoods);
    st.phase = 9;
  }
}
step(tick);
