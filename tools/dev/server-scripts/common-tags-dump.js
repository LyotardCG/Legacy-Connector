// Counts the members of the common and vanilla category tags that legacy content joins (tags.common.enabled): per tag the number of vanilla
// entries (namespace minecraft: must be the same with the switch off) and of other entries, and the other entries when there are few.
// Run on a headless server with -PserverTickScript=tools/dev/server-scripts/common-tags-dump.js; lines start with SERVERSCRIPT. Optional: -Dlegacyconnector.dumpMax=40.
var R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var Regs = Java.type("net.minecraft.core.registries.Registries");
var TagKey = Java.type("net.minecraft.tags.TagKey");
var RL = Java.type("net.minecraft.resources.ResourceLocation");
function out(s) { log.info("SERVERSCRIPT: " + s); }
function dump(kind, reg, regKey, names) {
  names.forEach(function (n) {
    var key = TagKey.create(regKey, RL.parse(n));
    var opt = reg.getTag(key);
    var vanilla = [], other = [];
    if (opt.isPresent()) opt.get().forEach(function (h) {
      var id = "" + h.unwrapKey().get().location();
      (id.indexOf("minecraft:") == 0 ? vanilla : other).push(id);
    });
    vanilla.sort(); other.sort();
    var max = parseInt("" + (java.lang.System.getProperty("legacyconnector.dumpMax") || "25"));
    out(kind + " " + n + " vanilla=" + vanilla.length + " other=" + other.length + (other.length <= max ? " : " + other.join(" ") : " : " + other.slice(0, max).join(" ") + " ..."));
    out(kind + " " + n + " vanillaDigest=" + java.util.Objects.hash(vanilla.join(",")));
  });
}
if (tick == 5) {
  dump("ENTITY", R.ENTITY_TYPE, Regs.ENTITY_TYPE, ["c:bosses", "c:capturing_not_supported", "c:teleporting_not_supported", "minecraft:undead",
    "minecraft:arthropod", "minecraft:aquatic", "minecraft:can_breathe_under_water", "minecraft:illager", "minecraft:inverted_healing_and_harm", "minecraft:sensitive_to_smite"]);
  dump("ITEM", R.ITEM, Regs.ITEM, ["c:foods", "c:foods/fruit", "c:foods/vegetable", "c:foods/berry", "c:foods/raw_meat", "c:foods/cooked_meat", "c:foods/raw_fish",
    "c:foods/cooked_fish", "c:foods/bread", "c:foods/cookie", "c:foods/dough", "c:foods/soup", "c:foods/candy", "c:foods/pie", "c:tools", "c:tools/shear", "c:tools/bow", "c:tools/fishing_rod",
    "c:tools/igniter", "c:tools/melee_weapon", "c:tools/mining_tool", "c:tools/ranged_weapon", "c:tools/shield", "c:buckets", "c:buckets/milk", "c:armors", "minecraft:swords", "minecraft:pickaxes", "minecraft:axes"]);
  dump("FLUID", R.FLUID, Regs.FLUID, ["c:gaseous", "c:milk", "c:honey", "c:experience", "minecraft:water", "minecraft:lava", "c:water", "c:lava"]);
}
