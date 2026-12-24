// Panoptic (a native 1.21.1 inspection mod) reads every registered block, item, entity, fluid and biome the way it shows them in its
// inspector. Run over hosted legacy content, it is a second, independent view of how the layer registers things: names, owning mod,
// tags, properties, attributes. Writes every inspector card of a non-vanilla namespace to <game dir>/panoptic-audit.tsv and returns a
// one-line summary. "untranslated" = the shown name is a translation key; "errors" = Panoptic threw while building the card.
var panopticAudit = function () {
    var IT = Java.type('net.mokich.panoptic.inspect.InspectType');
    var Inspectors = Java.type('net.mokich.panoptic.inspect.Inspectors');
    var skip = {minecraft: 1, neoforge: 1, panoptic: 1, c: 1};
    var reg = mc.level.registryAccess();
    var lines = [], counts = {}, untranslated = 0, zeroStairs = 0, errors = 0, firstErr = '', namespaces = {};
    var types = IT.values();
    for (var t = 0; t < types.length; t++) {
        var units = Inspectors.scanUnits(types[t], reg);
        for (var i = 0; i < units.size(); i++) {
            var e;
            try { e = units.get(i).get(); } catch (x) { errors++; if (!firstErr) firstErr = types[t] + ' ' + x; continue; }
            if (e == null || e.id == null) continue;
            var ns = String(e.id).split(':')[0];
            if (skip[ns]) continue;
            namespaces[ns] = 1;
            var title = String(e.title), key = e.translationKey == null ? '' : String(e.translationKey);
            // Panoptic shows I18n.get(descriptionId) and falls back to the id: title == id means no translation for the description key
            var bad = title == String(e.id) || (key && title == key) || /^(tile|item|entity|block|fluid|biome)\./.test(title) || /\.name$/.test(title);
            if (bad) untranslated++;
            counts[types[t]] = (counts[types[t]] || 0) + 1;
            if (String(types[t]) == 'BLOCK') {
                for (var h = 0; h < e.fields.size(); h++) {
                    var fl = e.fields.get(h);
                    if (String(fl.label) == 'panoptic.field.hardness' && /^0(\.0+)?$/.test(String(fl.value)) && /stairs?$/i.test(String(e.id))) zeroStairs++;
                }
            }
            var f = [];
            for (var j = 0; j < e.fields.size(); j++) f.push(e.fields.get(j).label + '=' + e.fields.get(j).value);
            lines.push([types[t], e.id, title, key, bad ? 'UNTRANSLATED' : 'ok', f.join(' | ').replace(/[\t\n]/g, ' ')].join('\t'));
        }
    }
    var out = mc.gameDirectory.toPath().resolve('panoptic-audit.tsv');
    Java.type('java.nio.file.Files').write(out, Java.type('java.util.Arrays').asList(Java.to(lines, 'java.lang.String[]')));
    var c = [];
    for (var k in counts) c.push(k.toLowerCase() + ' ' + counts[k]);
    var r = 'panoptic ' + c.join(' ') + ' untranslated ' + untranslated + ' zero-hardness-stairs ' + zeroStairs + ' errors ' + errors + ' namespaces ' + Object.keys(namespaces).sort().join(',')
        + (firstErr ? ' first ' + firstErr : '');
    log.info(r);
    return r;
};
