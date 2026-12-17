// 1.20.1 hook bridges (audit package "item and entity hooks"): for every item and entity type of the listed namespaces, compares what the 1.21.1 route answers
// (use duration, attribute modifiers, rarity, undead inversion, passenger/vehicle attachment, leash, explosion, experience) with what the mod's own 1.20.1-signature
// override answers when called by reflection. Lines start with HOOKPROBE; "MISMATCH" is a defect, "ok" a verified override.
// Run: ./gradlew runServerSubTest -PautostopTicks=400 -PserverTickScript=<abs path> -PserverTickScriptFrom=30   (1.20.1 jars in run-subtest/mods)
var SKIP = ['minecraft', 'neoforge', 'c', 'legacyconnector'];   // every other namespace is a mod under test
var T = Java.type;
function declared(cls, name, argTypes) {
    for (var c = cls; c != null; c = c.getSuperclass()) {
        try {
            var m = c.getDeclaredMethod(name, Java.to(argTypes, 'java.lang.Class[]'));
            m.setAccessible(true);
            return m;
        } catch (e) { /* next */ }
    }
    return null;
}
function call(m, obj, args) { return m.invoke(obj, Java.to(args, 'java.lang.Object[]')); }
function line(s) { log.info('HOOKPROBE ' + s); }
function cmp(what, id, oldV, newV) {
    var same = String(oldV) == String(newV);
    line((same ? 'ok ' : 'MISMATCH ') + what + ' ' + id + ' old=' + oldV + ' new=' + newV);
}
if (tick == 30) {
    var BI = T('net.minecraft.core.registries.BuiltInRegistries');
    var ItemStack = T('net.minecraft.world.item.ItemStack');
    var EquipmentSlot = T('net.minecraft.world.entity.EquipmentSlot');
    var LivingEntity = T('net.minecraft.world.entity.LivingEntity');
    var Player = T('net.minecraft.world.entity.player.Player');
    var BlockState = T('net.minecraft.world.level.block.state.BlockState');
    var Blocks = T('net.minecraft.world.level.block.Blocks');
    var Rarity = T('net.minecraft.world.item.Rarity');
    var level = server.overworld();
    var items = BI.ITEM.keySet().iterator();
    var seen = {};
    while (items.hasNext()) {
        var id = items.next();
        if (SKIP.indexOf(id.getNamespace()) >= 0) continue;
        var item = BI.ITEM.get(id);
        var stack = new ItemStack(item);
        var m = declared(item.getClass(), 'getUseDuration', [ItemStack.class]);
        if (m) cmp('useDuration', id, call(m, item, [stack]), stack.getUseDuration(null));
        m = declared(item.getClass(), 'isCorrectToolForDrops', [BlockState.class]);
        if (m) cmp('correctTool', id, call(m, item, [Blocks.STONE.defaultBlockState()]), item.isCorrectToolForDrops(stack, Blocks.STONE.defaultBlockState()));
        m = declared(item.getClass(), 'getRarity', [ItemStack.class]);
        if (m) cmp('rarity', id, call(m, item, [stack]), stack.getRarity());
        m = declared(item.getClass(), 'getDefaultAttributeModifiers', [EquipmentSlot.class]);
        if (m) {
            var slots = ['MAINHAND', 'OFFHAND', 'FEET', 'LEGS', 'CHEST', 'HEAD'];
            var mods = stack.getAttributeModifiers();
            for (var i = 0; i < slots.length; i++) {
                var slot = EquipmentSlot.valueOf(slots[i]);
                var map = call(m, item, [slot]);
                var oldList = [];
                var it = map.entries().iterator();
                while (it.hasNext()) { var e = it.next(); oldList.push(e.getKey().getDescriptionId() + ':' + e.getValue().amount() + ':' + e.getValue().operation()); }
                var newList = [];
                mods.forEach(slot, function (attr, mod) { newList.push(attr.value().getDescriptionId() + ':' + mod.amount() + ':' + mod.operation()); });
                oldList.sort(); newList.sort();
                if (oldList.length > 0 || newList.length > 0) cmp('attributes ' + slots[i], id, JSON.stringify(oldList), JSON.stringify(newList));
            }
        }
    }
    var types = BI.ENTITY_TYPE.keySet().iterator();
    var vehicleDummy = null;
    while (types.hasNext()) {
        var id = types.next();
        if (SKIP.indexOf(id.getNamespace()) >= 0) continue;
        var type = BI.ENTITY_TYPE.get(id);
        var ent;
        try { ent = type.create(level); } catch (e) { line('create failed ' + id + ' ' + e); continue; }
        if (ent == null) { line('create null ' + id); continue; }
        var cls = ent.getClass();
        line('entity ' + id + ' class=' + cls.getName());
        var m = declared(cls, 'getMobType', []);
        if (m) {
            var old = call(m, ent, []);
            cmp('mobType->invertsHealAndHarm', id, String(old) == 'MobType[undead]', ent instanceof LivingEntity ? ent.isInvertedHealAndHarm() : 'n/a');
        }
        m = declared(cls, 'getPassengersRidingOffset', []);
        var dummy = T('net.minecraft.world.entity.EntityType').PIG.create(level);
        if (m) {
            var off = call(m, ent, []);
            var got = ent.getPassengerRidingPosition(dummy).subtract(ent.position()).y();
            cmp('passengerAttachment', id, off, got);
        }
        m = declared(cls, 'getMyRidingOffset', []);
        if (m) {
            var off2 = call(m, ent, []);
            var veh = ent.getVehicleAttachmentPoint(dummy).y();
            cmp('vehicleAttachment', id, -off2, veh);
        }
        m = declared(cls, 'canBeLeashed', [Player.class]);
        if (m) {
            var o;
            try { o = call(m, ent, [null]); } catch (e) { o = 'threw(null player)'; }
            var nw;
            try { nw = ent.canBeLeashed(); } catch (e) { nw = 'threw ' + e; }
            if (String(o).indexOf('threw') == 0 && (nw === true || nw === false)) line('ok canBeLeashed ' + id + ' old threw on the missing player, new answers the default ' + nw);
            else cmp('canBeLeashed', id, o, nw);
        }
        m = declared(cls, 'ignoreExplosion', []);
        if (m) cmp('ignoreExplosion', id, call(m, ent, []), ent.ignoreExplosion(null));
        m = declared(cls, 'getExperienceReward', []);
        if (m && ent instanceof LivingEntity) cmp('experience', id, call(m, ent, []), ent.getExperienceReward(level, null));
        m = declared(cls, 'lerpTo', [Java.type('double').class, Java.type('double').class, Java.type('double').class, Java.type('float').class, Java.type('float').class, Java.type('int').class, Java.type('boolean').class]);
        if (m) {
            ent.lerpTo(1.0, 64.0, 2.0, 0.0, 0.0, 3);
            line('lerpTo ' + id + ' ran through the bridge (no exception)');
        }
    }
    line('done');
}
