// Spawns a mod entity (set ENTITY below), asks its navigation to walk 12 blocks away and reports whether it ran, moved and survived.
// Run: ./gradlew runServerSubTest -PautostopTicks=400 -PserverTickScript=<abs path> -PserverTickScriptFrom=120   (output lines start with SERVERSCRIPT:)
var ENTITY = 'monsterexpansion:skrythe';
var T = Java.type;
if (tick == 1) {
    var level = server.overworld();
    var BlockPos = T('net.minecraft.core.BlockPos');
    level.setChunkForced(0, 0, true);
    level.setChunkForced(1, 0, true);
    level.setChunkForced(0, 1, true);
    level.setChunkForced(1, 1, true);
}
if (tick == 20) {
    var level = server.overworld();
    var type = T('net.minecraft.core.registries.BuiltInRegistries').ENTITY_TYPE.get(T('net.minecraft.resources.ResourceLocation').parse(ENTITY));
    var y = level.getHeight(T('net.minecraft.world.level.levelgen.Heightmap').Types.MOTION_BLOCKING, 4, 4);
    mob = type.create(level);
    mob.moveTo(4.5, y, 4.5, 0, 0);
    mob.setPersistenceRequired();
    log.info('NAVPROBE spawn ' + ENTITY + ' at y=' + y + ' added=' + level.addFreshEntity(mob));
}
if (tick == 40 && typeof mob !== 'undefined') {
    var ok = mob.getNavigation().moveTo(16.5, mob.getY(), 4.5, 1.0);
    start = mob.position();
    log.info('NAVPROBE moveTo=' + ok + ' alive=' + mob.isAlive());
}
if (tick == 160 && typeof mob !== 'undefined') {
    log.info('NAVPROBE after: alive=' + mob.isAlive() + ' removed=' + mob.isRemoved() + ' pos=' + mob.position() + ' start=' + start + ' pathing=' + !mob.getNavigation().isDone());
}
