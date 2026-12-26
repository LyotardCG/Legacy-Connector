
// ---- Legacy Connector: guard for a Forge 1.20.1 coremod patch on 1.21.1 code (appended to the converted script) ----
// A patch that loads a local by its slot number (new VarInsnNode(ALOAD, 2)) and hands it to its own hook was written against the 1.20.1 method; in
// 1.21.1 the same slot often holds a different type (ItemStack NBT became data components) and the patched game class fails verification, which stops
// the game before any mod loads. A patch that wants the tag of a stack, where the slot now holds a component of that stack,
// gets the tag from the stack; any other such patch is undone here and logged; every other patch runs as written.
// A patch that inserts a call to a mod's own hook names the hook's 1.20.1 parameter types; where the layer gave a 1.20.1 game class a stand-in in
// translated code (Enchantment is LegacyEnchantment there), the translated hook takes the stand-in. Handed a stand-in value (the patched class is
// translated code), the call takes the stand-in too; handed anything else (a 1.21.1 game class), the call cannot link and the patch is undone.
// the game classes below each game type the script names (the patch-snapshot guard appended after this one reads it too)
var lcSubtypeTable = __LC_SUBTYPES__;
(function () {
    var LC_Op = Java.type('org.objectweb.asm.Opcodes');
    var LC_Type = Java.type('org.objectweb.asm.Type');
    var LC_MethodNode = Java.type('org.objectweb.asm.tree.MethodNode');
    var LC_Call = Java.type('org.objectweb.asm.tree.MethodInsnNode');
    var LC_Identity = Java.type('java.util.IdentityHashMap');
    var LC_ArrayList = Java.type('java.util.ArrayList');
    var LC_SUBTYPES = lcSubtypeTable;
    var LC_RENAMES = __LC_RENAMES__;

    function real(i) { while (i != null && i.getOpcode() < 0) i = i.getNext(); return i; }
    function realBack(i) { while (i != null && i.getOpcode() < 0) i = i.getPrevious(); return i; }
    function objectName(t) { return t.getSort() == LC_Type.OBJECT ? t.getInternalName() : null; }
    function isInvoke(op) { return op >= LC_Op.INVOKEVIRTUAL && op <= LC_Op.INVOKEINTERFACE; }

    // the type a value-producing instruction leaves on the stack, or null
    function produced(p) {
        if (p == null) return null;
        var op = p.getOpcode();
        if (op == LC_Op.CHECKCAST) return p.desc;
        if (isInvoke(op)) return p.name == '<init>' ? null : objectName(LC_Type.getReturnType(p.desc));
        if (op == LC_Op.GETFIELD || op == LC_Op.GETSTATIC) return objectName(LC_Type.getType(p.desc));
        return null;
    }

    // the one type every store of the original method puts in the slot (a parameter slot: its declared type), or null when unknown or mixed
    function slotType(m, owner, slot, old) {
        var idx = 0;
        if ((m.access & LC_Op.ACC_STATIC) == 0) { if (slot == 0) return owner; idx = 1; }
        var args = LC_Type.getArgumentTypes(m.desc);
        for (var a = 0; a < args.length; a++) {
            if (idx == slot) return objectName(args[a]);
            idx += args[a].getSize();
        }
        var found = null;
        for (var i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            if (!old.containsKey(i) || i.getOpcode() != LC_Op.ASTORE || i['var'] != slot) continue;
            var t = produced(realBack(i.getPrevious()));
            if (t == null || (found != null && found != t)) return null;
            found = t;
        }
        return found;
    }

    // the type the inserted code right after the load expects the loaded value to be (an argument of the call that takes it), or null
    function expected(ld, old) {
        var depth = 0;
        for (var j = real(ld.getNext()); j != null && !old.containsKey(j); j = real(j.getNext())) {
            var op = j.getOpcode();
            if ((op >= LC_Op.ACONST_NULL && op <= LC_Op.LDC) || (op >= LC_Op.ILOAD && op <= LC_Op.ALOAD) || op == LC_Op.GETSTATIC) { depth++; continue; }
            if (!isInvoke(op)) return null;
            var args = LC_Type.getArgumentTypes(j.desc);
            var k = args.length - 1 - depth;
            if (k >= 0) return objectName(args[k]);
            return k == -1 && op != LC_Op.INVOKESTATIC ? j.owner : null;
        }
        return null;
    }

    function vanilla(n) { return n != null && (n.indexOf('net/minecraft/') == 0 || n.indexOf('com/mojang/') == 0); }

    // labels a jump, a switch or an exception handler can enter: a path other than the straight one reaches the code after them
    function entered(m) {
        var t = new LC_Identity();
        for (var i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            var k = i.getType();
            if (k == 7) t.put(i.label, true);                       // JUMP_INSN
            else if (k == 11 || k == 12) {                          // TABLESWITCH_INSN, LOOKUPSWITCH_INSN
                t.put(i.dflt, true);
                for (var a = 0; a < i.labels.size(); a++) t.put(i.labels.get(a), true);
            }
        }
        if (m.tryCatchBlocks != null) for (var b = 0; b < m.tryCatchBlocks.size(); b++) { t.put(m.tryCatchBlocks.get(b).start, true); t.put(m.tryCatchBlocks.get(b).handler, true); }
        return t;
    }

    // the method's own store to the slot that the load follows on a straight path (no other way in between), or null
    function storedStraight(m, ld, slot, old, targets) {
        for (var i = ld.getPrevious(); i != null; i = i.getPrevious()) {
            if (targets.containsKey(i)) return null;
            if (!old.containsKey(i)) continue;
            var op = i.getOpcode();
            if (op == LC_Op.ASTORE && i['var'] == slot) return i;
            if (op == LC_Op.GOTO || op == LC_Op.ATHROW || (op >= LC_Op.IRETURN && op <= LC_Op.RETURN)) return null;
        }
        return null;
    }

    // a 1.20.1 slot number that holds another type in 1.21.1: the one local of the method the hook can take (every store of it a type the hook
    // takes) that was stored on the straight path right before the patch is the value the patch meant; -1 when there is not exactly one
    function carried(m, owner, ld, subs, old) {
        var targets = entered(m), found = -1, seenSlots = {};
        for (var i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            if (!old.containsKey(i) || i.getOpcode() != LC_Op.ASTORE || seenSlots[i['var']]) continue;
            var slot = i['var'];
            seenSlots[slot] = true;
            var t = slotType(m, owner, slot, old);
            if (t == null || subs.indexOf(t) < 0) continue;
            if (found >= 0) return -1;
            found = slot;
        }
        if (found < 0 || storedStraight(m, ld, found, old, targets) == null) return -1;
        return found;
    }

    // what 1.20.1 read from a stack's tag, 1.21.1 reads as a data component: the parameter slot of the one stack whose component every store of the
    // slot holds (slot = (Type) stack.get(DataComponents.X)), or -1. The tag the 1.20.1 method kept in the slot is that stack's.
    function componentStack(m, owner, slot, old) {
        var params = (LC_Type.getArgumentsAndReturnSizes(m.desc) >> 2) - ((m.access & LC_Op.ACC_STATIC) != 0 ? 1 : 0), found = -1;
        for (var i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            if (!old.containsKey(i) || i.getOpcode() != LC_Op.ASTORE || i['var'] != slot) continue;
            var cast = realBack(i.getPrevious());
            var get = cast == null || cast.getOpcode() != LC_Op.CHECKCAST ? null : realBack(cast.getPrevious());
            if (get == null || !isInvoke(get.getOpcode()) || get.owner != 'net/minecraft/world/item/ItemStack' || get.name != 'get') return -1;
            var type = realBack(get.getPrevious());
            var ld = type == null || type.getOpcode() != LC_Op.GETSTATIC ? null : realBack(type.getPrevious());
            if (ld == null || ld.getOpcode() != LC_Op.ALOAD || ld['var'] >= params || slotType(m, owner, ld['var'], old) != 'net/minecraft/world/item/ItemStack') return -1;
            if (found >= 0 && found != ld['var']) return -1;
            found = ld['var'];
        }
        if (found < 0) return -1;
        // the parameter still holds that stack where the patch runs
        for (var i = m.instructions.getFirst(); i != null; i = i.getNext()) if (i.getOpcode() == LC_Op.ASTORE && i['var'] == found) return -1;
        return found;
    }

    function misfit(m, owner, old, name) {
        for (var i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            if (old.containsKey(i) || i.getOpcode() != LC_Op.ALOAD) continue;
            var want = expected(i, old);
            var subs = want == null ? null : LC_SUBTYPES[want];
            if (subs == null) continue;
            var have = slotType(m, owner, i['var'], old);
            if (!vanilla(have) || subs.indexOf(have) >= 0) continue;
            var to = carried(m, owner, i, subs, old);
            if (to >= 0) {
                note(name, 'local ' + i['var'] + ' of ' + owner + '.' + m.name + ' is a ' + have + ' on 1.21.1; the ' + want + ' the patch passes is local ' + to + ' there, which it now loads');
                i['var'] = to;
                continue;
            }
            var stack = want == 'net/minecraft/nbt/CompoundTag' ? componentStack(m, owner, i['var'], old) : -1;
            if (stack >= 0) {
                note(name, 'local ' + i['var'] + ' of ' + owner + '.' + m.name + ' is a ' + have + ' read from the stack in local ' + stack + '; the patch gets that stack\'s tag');
                i['var'] = stack;
                m.instructions.insert(i, new LC_Call(LC_Op.INVOKESTATIC, 'org/kylebeep/legacyconnector/v1_20_1/migrate/ItemStackNbt', 'getTag',
                        '(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/nbt/CompoundTag;', false));
                continue;
            }
            return 'local ' + i['var'] + ' of ' + owner + '.' + m.name + ' is a ' + have + ' on 1.21.1, the patch passes it as ' + want;
        }
        return null;
    }

    // the 1.20.1 game class with a stand-in that a descriptor names, or null
    function renamedIn(desc) {
        for (var r in LC_RENAMES) if (String(desc).indexOf('L' + r + ';') >= 0) return r;
        return null;
    }

    // the type the value-producing instruction at or before p leaves on the stack, or null
    function valueType(m, owner, p, old) {
        p = realBack(p);
        if (p == null) return null;
        if (p.getOpcode() == LC_Op.ALOAD) return slotType(m, owner, p['var'], old);
        return produced(p);
    }

    function callMisfit(m, owner, old) {
        for (var i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            if (old.containsKey(i) || !isInvoke(i.getOpcode()) || vanilla(i.owner)) continue;
            var r = renamedIn(i.desc);
            if (r == null) continue;
            var stand = LC_RENAMES[r];
            var args = LC_Type.getArgumentTypes(i.desc);
            var tag = 'L' + r + ';';
            var once = String(i.desc).split(tag).length == 2;
            var have = once && args.length > 0 && String(objectName(args[args.length - 1])) == r ? valueType(m, owner, i.getPrevious(), old) : null;
            if (have != null && String(have) == stand) {
                i.desc = String(i.desc).split(tag).join('L' + stand + ';');
                continue;
            }
            return 'it calls ' + i.owner + '.' + i.name + i.desc + ' with the 1.20.1 ' + r + ', which translated code knows as ' + stand
                    + (have == null ? '' : ' (the value there is a ' + have + ')');
        }
        return null;
    }

    function seen(m) {
        var s = new LC_Identity();
        for (var i = m.instructions.getFirst(); i != null; i = i.getNext()) s.put(i, true);
        return s;
    }

    function copy(m) {
        var c = new LC_MethodNode(m.access, m.name, m.desc, m.signature, null);
        if (m.exceptions != null) c.exceptions = new LC_ArrayList(m.exceptions);
        m.accept(c);
        return c;
    }

    function warn(name, why) {
        try {
            Java.type('net.neoforged.coremod.api.ASMAPI').log('WARN', 'Legacy Connector: coremod patch {} not applied: {}', name, why);
        } catch (e) {
            print('Legacy Connector: coremod patch ' + name + ' not applied: ' + why);
        }
    }

    function note(name, what) {
        try {
            Java.type('net.neoforged.coremod.api.ASMAPI').log('INFO', 'Legacy Connector: coremod patch {} carried over: {}', name, what);
        } catch (e) {
            print('Legacy Connector: coremod patch ' + name + ' carried over: ' + what);
        }
    }

    function guardMethod(name, owner, fn) {
        return function (m) {
            var old = seen(m), before = copy(m);
            var out = fn(m);
            var node = out == null ? m : out;
            var why = misfit(node, owner, old, name);
            if (why == null) why = callMisfit(node, owner, old);
            if (why == null) return out;
            warn(name, why);
            return before;
        };
    }

    function guardClass(name, fn) {
        return function (cn) {
            var olds = [], befores = [];
            for (var k = 0; k < cn.methods.size(); k++) { olds.push(seen(cn.methods.get(k))); befores.push(copy(cn.methods.get(k))); }
            var methods = [];
            for (var k = 0; k < cn.methods.size(); k++) methods.push(cn.methods.get(k));
            var out = fn(cn);
            var node = out == null ? cn : out;
            for (var k = 0; k < methods.length; k++) {
                var idx = node.methods.indexOf(methods[k]);
                if (idx < 0) continue;
                var why = misfit(methods[k], node.name, olds[k], name);
                if (why == null) why = callMisfit(methods[k], node.name, olds[k]);
                if (why == null) continue;
                warn(name, why);
                node.methods.set(idx, befores[k]);
            }
            return out;
        };
    }

    var LC_init = initializeCoreMod;
    initializeCoreMod = function () {
        var mods = LC_init.apply(this, arguments);
        for (var name in mods) {
            var t = mods[name];
            if (t == null || typeof t.transformer !== 'function' || t.target == null) continue;
            var type = String(t.target.type);
            if (type == 'METHOD' && t.target['class'] != null) t.transformer = guardMethod(name, String(t.target['class']).replace(/\./g, '/'), t.transformer);
            else if (type == 'CLASS') t.transformer = guardClass(name, t.transformer);
        }
        return mods;
    };
})();
