// Caveworld lumbering axe with a BaseName tag (#485): its legacy addInformation asks the base tool (a vanilla wrapper) about this very stack; the wrapper
// handed the question back to the axe's own modern item (StackOverflowError on a client). Logs SERVERSCRIPT BASEITEM lines.
var R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var RL = Java.type("net.minecraft.resources.ResourceLocation");
function out(s) { log.info("SERVERSCRIPT: " + s); }
if (tick == 5) {
  try {
    var ids = [];
    R.ITEM.keySet().forEach(function (id) { if (("" + id).indexOf("lumbering") >= 0) ids.push(id); });
    out("BASEITEM candidates " + ids.join(","));
    var DC = Java.type("net.minecraft.core.component.DataComponents");
    var CD = Java.type("net.minecraft.world.item.component.CustomData");
    var CT = Java.type("net.minecraft.nbt.CompoundTag");
    var IS = Java.type("net.minecraft.world.item.ItemStack");
    var TF = Java.type("net.minecraft.world.item.TooltipFlag");
    var Ctx = Java.type("net.minecraft.world.item.Item$TooltipContext");
    ids.forEach(function (id) {
      var st = new IS(R.ITEM.get(id));
      var tag = new CT(); tag.putString("BaseName", "minecraft:diamond_axe");
      st.set(DC.CUSTOM_DATA, CD.of(tag));
      try { var lines = st.getTooltipLines(Ctx.EMPTY, null, TF.ADVANCED); out("BASEITEM " + id + " ok, " + lines.size() + " lines: " + lines); }
      catch (e) { out("BASEITEM " + id + " FAILED " + ("" + e).substring(0, 200)); }
    });
  } catch (e) { out("BASEITEM-SCRIPT-ERROR " + e); }
}
