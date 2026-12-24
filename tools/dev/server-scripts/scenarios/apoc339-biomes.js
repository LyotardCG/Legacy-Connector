// #339: share of the overworld (sampled without generating chunks) that each ApocalypseCraft biome and its vanilla analogs cover.
if (tick == 3) {
  try {
    var lvl = server.overworld(), gen = lvl.getChunkSource().getGenerator(), src = gen.getBiomeSource(), samp = lvl.getChunkSource().randomState().sampler();
    var counts = {}, total = 0;
    for (var x = -4096; x < 4096; x += 32) for (var z = -4096; z < 4096; z += 32) {
      var h = src.getNoiseBiome(x >> 2, 16, z >> 2, samp);
      var k = "" + h.unwrapKey().get().location(); counts[k] = (counts[k] || 0) + 1; total++;
    }
    var out = []; for (var k in counts) if (k.indexOf("apocalypse") == 0 || k == "minecraft:plains" || k == "minecraft:dark_forest" || k == "minecraft:forest") out.push(k + "=" + (100 * counts[k] / total).toFixed(2) + "%");
    log.info("APOCB total=" + total + " " + out.join(" "));
  } catch (e) { log.info("APOCB failed " + e); }
}
