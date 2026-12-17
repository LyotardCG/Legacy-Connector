// #485: the boxes of every Rope Ladder state (collision, outline) and whether a mob walking into the cell from each side stays inside it.
var res = "";
var BI = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var RL = Java.type("net.minecraft.resources.ResourceLocation");
var BP = Java.type("net.minecraft.core.BlockPos");
var block = BI.BLOCK.get(RL.parse("caveworld:rope_ladder"));
var states = block.getStateDefinition().getPossibleStates();
var level = server.overworld();
var CC = Java.type("net.minecraft.world.phys.shapes.CollisionContext");
var zombie = Java.type("net.minecraft.world.entity.EntityType").ZOMBIE.create(level);
zombie.setPos(8.5, 121, 8.5);
var pos = new BP(8, 120, 8);
level.getChunk(pos);
function box(s) { if (s.isEmpty()) return "-"; var l = s.toAabbs(), o = ""; for (var i = 0; i < l.size(); i++) { var b = l.get(i); o += "[" + b.minX.toFixed(2) + "," + b.minY.toFixed(2) + "," + b.minZ.toFixed(2) + " .. " + b.maxX.toFixed(2) + "," + b.maxY.toFixed(2) + "," + b.maxZ.toFixed(2) + "] "; } return o; }
for (var i = 0; i < states.size(); i++) {
  level.setBlock(pos, states.get(i), 3);
  var s = level.getBlockState(pos);
  res += "" + s + " collision=" + box(s.getCollisionShape(level, pos)) + " withZombie=" + box(s.getCollisionShape(level, pos, CC.of(zombie))) + " outline=" + box(s.getShape(level, pos)) + "\n";
}
level.setBlock(pos, Java.type("net.minecraft.world.level.block.Blocks").AIR.defaultBlockState(), 3);
res;
