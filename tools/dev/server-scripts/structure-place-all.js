// Dev probe (LIBS="lib"): places each STRUCTS entry 400 blocks apart (one tick each) and logs the census of non-terrain blocks around it (#662).
if (typeof G === "undefined") G = {};
var STRUCTS = ["alienevo:crash_site", "alienevo:galvan_mine", "alienevo:machine_blast_chamber", "alienevo:machine_stronghold", "alienevo:machine_tower", "alienevo:machine_well", "alienevo:pod"];
function cmd(c) { var src = server.createCommandSourceStack().withCallback(function (ok, r) { log.info("SERVERSCRIPT cmd " + c + " -> " + ok + " " + r); }); try { server.getCommands().performPrefixedCommand(src, c); } catch (e) { log.info("SERVERSCRIPT cmd failed " + c + " " + e); } }
var BASE = { }; 
STRUCTS.forEach(function (s, i) {
  var X = 400 * (i + 1), t0 = 5 + i * 120;
  if (tick == t0) cmd("forceload add " + (X - 100) + " -100 " + (X + 100) + " 100");
  if (tick == t0 + 30) cmd("place structure " + s + " " + X + " -60 0");
  if (tick == t0 + 90) {
    var lv = server.overworld(), counts = {}, BP = Java.type("net.minecraft.core.BlockPos"), reg = Java.type("net.minecraft.core.registries.BuiltInRegistries").BLOCK;
    var skip = { "minecraft:air": 1, "minecraft:bedrock": 1, "minecraft:dirt": 1, "minecraft:grass_block": 1, "minecraft:stone": 1, "minecraft:water": 1, "minecraft:deepslate": 1 };
    var tot = 0;
    for (var x = X - 100; x <= X + 100; x++) for (var z = -100; z <= 100; z++) for (var y = -64; y <= 100; y++) {
      var id = "" + reg.getKey(lv.getBlockState(new BP(x, y, z)).getBlock());
      if (skip[id]) continue; counts[id] = (counts[id] || 0) + 1; tot++;
    }
    log.info("SERVERSCRIPT census " + s + " total " + tot + " " + JSON.stringify(counts));
  }
});
