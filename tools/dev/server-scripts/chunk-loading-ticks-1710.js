// Legacy chunk loaders keep a level ticking with no player in it (issue #501). 1.7.10 ForgeChunkManager through the shim, no player.
// Needs a 1.7.10 mod that registers a loading callback: ChickenChunks (with CodeChickenCore + CodeChickenLib) in run-subtest/mods/1.7.10.
// Run: ./gradlew runServerSubTest -PsubTestDir=run-subtest -PserverTickScript=<abs path of this file> -PserverTickScriptFrom=1 -PautostopTicks=1500
// The overworld has no player: NeoForge stops ticking a level 300 ticks after its last player left unless it has forced chunks.
var CFM = Java.type('legacyconnector.v1_7_10.net.minecraftforge.common.ForgeChunkManager');
var WB = { wrap: function (l) { return Java.type('legacyconnector.v1_7_10.net.minecraft.world.World').mcc$wrap(l); } };
var LPos = Java.type('legacyconnector.v1_7_10.net.minecraft.world.ChunkCoordIntPair');
var BlockPos = Java.type('net.minecraft.core.BlockPos');
var Blocks = Java.type('net.minecraft.world.level.block.Blocks');
var TicketType = Java.type('net.minecraft.server.level.TicketType');
var MCChunkPos = Java.type('net.minecraft.world.level.ChunkPos');
var FCM = Java.type('net.neoforged.neoforge.common.world.chunk.ForcedChunkManager');
var Files = Java.type('java.nio.file.Files');
var Paths = Java.type('java.nio.file.Paths');
var Loader = Java.type('legacyconnector.v1_7_10.cpw.mods.fml.common.Loader');
function modObj(id) { var l = Loader.instance().getActiveModList(); for (var i = 0; i < l.size(); i++) if (l.get(i).getModId() == id) return l.get(i).getMod(); return null; }
var T = typeof T === 'undefined' ? {} : T;
function out(s) { log.info('CHUNKTEST ' + s); }
function ow() { return server.overworld(); }
function emptyTime(level) { var f = level.getClass().getDeclaredField('emptyTime'); f.setAccessible(true); return f.get(level); }
function placeFurnace(level, x, y, z) {
    var pos = new BlockPos(x, y, z);
    level.setBlock(pos, Blocks.FURNACE.defaultBlockState(), 3);
    var be = level.getBlockEntity(pos);
    var tag = be.saveWithoutMetadata(level.registryAccess());
    tag.putShort('BurnTime', 3000);
    be.loadWithComponents(tag, level.registryAccess());
    return pos;
}
function lit(level, pos) { var be = level.getBlockEntity(pos); return be == null ? -1 : be.saveWithoutMetadata(level.registryAccess()).getShort('BurnTime'); }
function loaded(level, cx, cz) { return level.getChunkSource().getChunkNow(cx, cz) != null; }
function ticket(mod, type) { return CFM.requestTicket(modObj('ChickenChunks'), WB.wrap(ow()), type || CFM.Type.NORMAL); }
function expect(name, cond, detail) { out((cond ? 'PASS ' : 'FAIL ') + name + (detail === undefined ? '' : ' (' + detail + ')')); }
var T = typeof T === 'undefined' ? {} : T;
var level = ow();

    if (tick == 5) {
        // the old shim's way: a private region ticket, which the level's "has forced chunks" check does not count
        level.getChunkSource().addRegionTicket(TicketType.FORCED, new MCChunkPos(40, 40), 2, new MCChunkPos(40, 40), true);
    }
    if (tick == 10) { T.fA = placeFurnace(level, 40 * 16 + 8, 70, 40 * 16 + 8); T.litA0 = lit(level, T.fA); }
    if (tick == 420) {
        T.litA1 = lit(level, T.fA);
        out('baseline (private region ticket): emptyTime=' + emptyTime(level) + ' hasForcedChunks=' + FCM.hasForcedChunks(level) + ' furnace burned ' + (T.litA0 - T.litA1) + ' of 410 ticks');
        expect('baseline: level idles with only a private ticket', emptyTime(level) > 300 && (T.litA0 - T.litA1) < 330);
        level.getChunkSource().removeRegionTicket(TicketType.FORCED, new MCChunkPos(40, 40), 2, new MCChunkPos(40, 40), true);
    }
    if (tick == 430) {
        T.t1 = ticket('chunktest');
        CFM.forceChunk(T.t1, new LPos(41, 41));
    }
    if (tick == 450) {
        expect('forced chunk 41,41 loaded', loaded(level, 41, 41));
        expect('level counts as having forced chunks', FCM.hasForcedChunks(level));
        T.fB = placeFurnace(level, 41 * 16 + 8, 70, 41 * 16 + 8); T.litB0 = lit(level, T.fB);
    }
    if (tick == 900) {
        T.litB1 = lit(level, T.fB);
        expect('forced chunk ticks its block entity with no player (idle level kept alive)', T.litB0 - T.litB1 >= 400, 'burned ' + (T.litB0 - T.litB1) + ' of 450 ticks, emptyTime=' + emptyTime(level));
        expect('overworld emptyTime stays low', emptyTime(level) < 300, emptyTime(level));
        T.t2 = ticket('chunktest2');
        CFM.forceChunk(T.t2, new LPos(41, 41));
        CFM.unforceChunk(T.t1, new LPos(41, 41));
    }
    if (tick == 920) {
        expect('chunk held by a second ticket stays forced after the first unforces it', loaded(level, 41, 41) && FCM.hasForcedChunks(level));
        T.litB2 = lit(level, T.fB);
    }
    if (tick == 960) {
        expect('...and keeps ticking', T.litB2 - lit(level, T.fB) >= 35, T.litB2 - lit(level, T.fB));
        CFM.releaseTicket(T.t2);
    }
    if (tick == 970) {
        expect('after the last ticket is released nothing is forced', !FCM.hasForcedChunks(level));
        out('permanent chunks: ' + CFM.getPersistentChunksFor(WB.wrap(level)).size());
    }
    if (tick == 1300) expect('level idles again once no ticket is left', emptyTime(level) > 300, emptyTime(level));
