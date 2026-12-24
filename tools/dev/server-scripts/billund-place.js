// #680 Billund: place a brick through the real item use with a player looking down at the ground (server script, run after lib.js)
if (typeof G === "undefined") G = {};
function say(s) { log.info("SERVERSCRIPT: " + s); }
if (tick == 0) {
  var RL = T("net.minecraft.resources.ResourceLocation");
  var BI = T("net.minecraft.core.registries.BuiltInRegistries");
  var names = [];
  Java.from(BI.ITEM.keySet().toArray()).forEach(function (k) { if (("" + k).indexOf("billund") >= 0) names.push("" + k); });
  say("items " + names.slice(0, 5) + " n=" + names.length);
  var blocks = [];
  Java.from(BI.BLOCK.keySet().toArray()).forEach(function (k) { if (("" + k).indexOf("billund") >= 0) blocks.push("" + k); });
  say("blocks " + blocks);
  G.names = names;
  G.level = server.overworld();
  G.sp = realPlayer("Tester");
  server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "forceload add 0 0 40 40");
}
if (tick == 20) {
  var lv = G.level, sp = G.sp;
  var HM = T("net.minecraft.world.level.levelgen.Heightmap");
  var gy = lv.getHeight(HM.Types.MOTION_BLOCKING, 8, 8);
  say("ground y=" + gy + " below=" + lv.getBlockState(bp(8, gy - 1, 8)));
  var Hand = T("net.minecraft.world.InteractionHand");
  var BHR = T("net.minecraft.world.phys.BlockHitResult");
  var Vec3 = T("net.minecraft.world.phys.Vec3");
  var Dir = T("net.minecraft.core.Direction");
  var GM = T("net.minecraft.world.level.GameType");
  sp.setGameMode(GM.CREATIVE);
  var name = null; G.names.forEach(function (n) { if (n.indexOf("brick") >= 0 && !name) name = n; });
  say("using " + name);
  var st = byName(name, 5);
  sp.setItemInHand(Hand.MAIN_HAND, st);
  sp.teleportTo(8.5, gy + 0.0, 10.5);
  sp.setXRot(60); sp.setYRot(180);
  sp.xRotO = 60; sp.yRotO = 180;
  say("player y=" + sp.getY() + " eye=" + sp.getEyeY() + " look=" + sp.getLookAngle());
  var hit = new BHR(new Vec3(8.5, gy, 8.5), Dir.UP, bp(8, gy - 1, 8), false);
  var r1 = sp.gameMode.useItemOn(sp, lv, st, Hand.MAIN_HAND, hit);
  say("useItemOn -> " + r1);
  var r2 = sp.gameMode.useItem(sp, lv, st, Hand.MAIN_HAND);
  say("useItem -> " + r2);
  var found = 0;
  for (var x = 4; x < 14; x++) for (var y = gy - 1; y <= gy + 3; y++) for (var z = 4; z < 14; z++) {
    var s = lv.getBlockState(bp(x, y, z));
    if (("" + s).indexOf("billund") >= 0) { found++; say("billund block at " + x + "," + y + "," + z + " " + s + " be=" + lv.getBlockEntity(bp(x, y, z))); }
  }
  say("billund blocks found " + found);
  var IB = T("dan200.billund.shared.ItemBrick");
  var TB = T("dan200.billund.shared.TileEntityBillund");
  var lw = lworld(lv), lp = legacy(sp);
  
  var rc = IB.raycastFromPlayer(lw, lp, 1.0);
  say("raycast -> " + (rc == null ? "null" : ("hit " + rc.hitX + "," + rc.hitY + "," + rc.hitZ + " side " + rc.hitSide)));
}
