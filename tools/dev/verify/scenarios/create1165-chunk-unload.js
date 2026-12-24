// helpers of create1165-chunk-unload.txt (loaded with js load(...)); mc, server and log are the control bindings

// on the server thread: chunk lookups answer only there
function chunkOnServer(f) {
    var Supplier = Java.type("java.util.function.Supplier");
    return String(server.submit(new Supplier({ get: function () { try { return String(f()); } catch (e) { return "error: " + e; } } })).join());
}

// whether the overworld holds chunk (cx, cz) as a full chunk
function chunkLoaded(cx, cz) {
    return chunkOnServer(function () {
        var level = server.overworld();
        return "loaded=" + (level.getChunkSource().getChunkNow(cx, cz) != null);
    });
}

