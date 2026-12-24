// #184: a player right-clicks a Jarate: is a projectile entity spawned (item use -> WeaponsCapability state machine -> use())?
// usage: LIBS=lib tools/dev/run-server-script.sh tools/dev/server-scripts/tf2-jarate-184.js 200 100 --fresh
var Vec3 = T("net.minecraft.world.phys.Vec3");
function cmd(c) { var level = server.overworld(); server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level).withPosition(new Vec3(0.5, 150, 0.5)), c); }
function census() { var cnt = {}; server.overworld().getAllEntities().forEach(function (e) { var k = "" + e.getType().builtInRegistryHolder().key().location(); cnt[k] = (cnt[k] || 0) + 1; }); var p = []; for (var k in cnt) p.push(k + "=" + cnt[k]); return p.join(","); }
if (typeof J === "undefined") {
  J = { n: 0 };
  cmd("forceload add -16 -16 16 16"); cmd("fill -16 148 -16 16 148 16 minecraft:stone"); cmd("fill -16 149 -16 16 160 16 minecraft:air"); cmd("kill @e[type=!player]");
  J.player = realPlayer("Tester");
  J.player.teleportTo(0.5, 149, 0.5);
  J.player.setGameMode(T("net.minecraft.world.level.GameType").SURVIVAL);
  cmd("give Tester " + (typeof ITEM === "undefined" ? "rafradek_tf2_weapons:jar[minecraft:custom_data={Type:\"jarate\"}]" : ITEM));
  "setup";
} else {
  J.n++;
  var out = "";
  if (J.n == 40) {
    var inv = J.player.getInventory(); var s = null;
    for (var i = 0; i < inv.getContainerSize(); i++) if (!inv.getItem(i).isEmpty() && ("" + T("net.minecraft.core.registries.BuiltInRegistries").ITEM.getKey(inv.getItem(i).getItem())).indexOf("rafradek") >= 0) { s = inv.getItem(i); inv.selected = i < 9 ? i : 0; if (i >= 9) { inv.setItem(0, s); } break; }
    out += "stack=" + s + " before=" + census();
    if (s) { var r = J.player.gameMode.useItem(J.player, server.overworld(), J.player.getMainHandItem(), T("net.minecraft.world.InteractionHand").MAIN_HAND); out += " use=" + r; }
  }
  if (J.n == 45 || J.n == 60 || J.n == 100) out += "after" + J.n + "=" + census();
  out;
}
