// #485: a Caveworld Rope Ladder must be climbable: LivingEntity.onClimbable() true for a mob standing in the block, and the block's shapes sane.
var res = "";
function P(label, fn) { try { res += label + ": " + fn() + "\n"; } catch (e) { res += label + " FAILED " + e + "\n"; } }
var BI = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var RL = Java.type("net.minecraft.resources.ResourceLocation");
var BP = Java.type("net.minecraft.core.BlockPos");
var ET = Java.type("net.minecraft.world.entity.EntityType");
var level = server.overworld();
var block = BI.BLOCK.get(RL.parse("caveworld:rope_ladder"));
res += "block: " + block + "\n";
var states = block.getStateDefinition().getPossibleStates();
res += "states: " + states.size() + "\n";
var pos = new BP(8, 120, 8);
level.getChunk(pos);
for (var i = 0; i < states.size(); i++) {
  var st = states.get(i);
  level.setBlock(pos, st, 3);
  var z = ET.ZOMBIE.create(level);
  z.setPos(8.5, 120.0, 8.5);
  var s = level.getBlockState(pos);
  P("state " + s, function () {
    return "isLadder=" + s.isLadder(level, pos, z) + " onClimbable=" + z.onClimbable() + " collision=" + s.getCollisionShape(level, pos).isEmpty()
      + " shape=" + s.getShape(level, pos).isEmpty() + " inBlock=" + z.getInBlockState().getBlock();
  });
}
level.setBlock(pos, Java.type("net.minecraft.world.level.block.Blocks").AIR.defaultBlockState(), 3);
res;
