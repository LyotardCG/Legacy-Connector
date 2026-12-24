// worker G probe (issue 662): Palladium's score and property sync on the 1.20.1 lane. Lists the Palladium handlers merged into ServerScoreboard and PlayerList,
// joins a real player (EmbeddedChannel), creates the tracked objective the way AlienEvo does (scoreboard objectives add), sets scores, sets the AlienEvo
// property watch_state, and prints the packets the player receives after each step (score / objective packets in full, Palladium payloads by name).
// Run: LIBS=lib bash tools/dev/run-server-script.sh tools/dev/server-scripts/palladium-scoreboard-sync-662.js 300 100
// The script is evaluated on every tick: state lives in globals that are only initialised once (typeof checks).
if (typeof S662 === "undefined") S662 = { sp: null };
var _o = function (s) { log.info("SERVERSCRIPT: " + s); };
function methodsOf(cls, needle) {
  var found = [];
  var ms = T(cls).class.getDeclaredMethods();
  for (var i = 0; i < ms.length; i++) if (String(ms[i].getName()).toLowerCase().indexOf(needle) >= 0) found.push(String(ms[i].getName()));
  return found.join(",");
}
function describe(o, label) {
  var nm = String(o.getClass().getName());
  if (nm.indexOf("Bundle") >= 0) { o.subPackets().forEach(function (p) { describe(p, label + " (bundled)"); }); return; }
  var text = "";
  if (nm.indexOf("Score") >= 0 || nm.indexOf("Objective") >= 0) text = String(o);
  else if (nm.indexOf("Custom") >= 0) { try { text = String(o.payload().type().id()); } catch (e) { try { text = String(o.payload()); } catch (e2) {} } }
  else return;
  _o(label + " packet " + nm.substring(nm.lastIndexOf(".") + 1) + " " + text);
}
function drain(label) {
  if (!S662.sp) { _o(label + ": no player"); return; }
  var ch = S662.sp.connection.connection.channel();
  var n = 0, o;
  while ((o = ch.readOutbound()) != null) { describe(o, label); n++; }
  _o(label + " total packets " + n);
}
function cmd(c) { server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), c); }
if (tick == 0) {
  _o(P("ServerScoreboard objective methods", function () { return methodsOf("net.minecraft.server.ServerScoreboard", "objective"); }));
  _o(P("ServerScoreboard track/display", function () { return methodsOf("net.minecraft.server.ServerScoreboard", "track") + " | " + methodsOf("net.minecraft.server.ServerScoreboard", "display"); }));
  _o(P("PlayerList scoreboard methods", function () { return methodsOf("net.minecraft.server.players.PlayerList", "scoreboard"); }));
  _o(P("tracked by Palladium", function () { return T("net.threetag.palladium.world.TrackedScoresManager").INSTANCE.getTracked(); }));
  _o(P("Timer objective before", function () { return server.getScoreboard().getObjective("AlienEvo.Timer"); }));
  EXTRA_CH = [];
  for (var attempt = 0; attempt < 8 && !S662.sp; attempt++) {
    try { S662.sp = realPlayer("Pal662" + attempt); } catch (e) {
      var m = /Payload (\S+) may not/.exec(String(e)); if (!m) { _o("join failed: " + e); break; }
      _o("join needed channel " + m[1]); EXTRA_CH.push(m[1]);
    }
  }
  drain("join");
}
if (tick == 5 && S662.sp) {
  var sb = server.getScoreboard();
  cmd("scoreboard objectives add AlienEvo.Timer dummy");
  var obj = sb.getObjective("AlienEvo.Timer");
  _o(P("Timer objective after add, tracked", function () { var f = T("net.minecraft.server.ServerScoreboard").class.getDeclaredField("trackedObjectives"); f.setAccessible(true); return obj + " " + f.get(sb).contains(obj); }));
  drain("after objective add");
  cmd("scoreboard players set " + S662.sp.getScoreboardName() + " AlienEvo.Timer 1200");
  drain("after score set 1200");
  cmd("scoreboard players set " + S662.sp.getScoreboardName() + " AlienEvo.Timer 0");
  drain("after score set 0");
}
if (tick == 10 && S662.sp) {
  _o(P("watch_state", function () {
    var handler = T("net.threetag.palladium.util.property.EntityPropertyHandler").getHandler(S662.sp);
    if (!handler.isPresent()) return "no property handler on the player";
    var h = handler.get();
    var prop = h.getPropertyByName("watch_state");
    if (prop == null) return "property watch_state not registered (registered: " + h.values().keySet() + ")";
    var before = h.get(prop);
    h.set(prop, "timeout");
    return "was " + before + ", set to " + h.get(prop);
  }));
  drain("after watch_state timeout");
  _o(P("watch_state back", function () {
    var h = T("net.threetag.palladium.util.property.EntityPropertyHandler").getHandler(S662.sp).get();
    var prop = h.getPropertyByName("watch_state");
    if (prop == null) return "absent";
    h.set(prop, "default");
    return "set to " + h.get(prop);
  }));
  drain("after watch_state default");
}
if (tick == 15 && S662.sp) {
  // AlienEvo's own path: palladium.scoreboard.setScore from a script (KubeJS), as failsafe.js / recharge.js do
  _o(P("Palladium scoreboard util", function () { return methodsOf("net.threetag.palladium.compat.kubejs.PalladiumKubeJSScoreboard", "score"); }));
  drain("tick 15");
}
