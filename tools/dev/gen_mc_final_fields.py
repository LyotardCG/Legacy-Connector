#!/usr/bin/env python3
"""Writes loader/src/main/resources/legacyconnector/forward/1.20.1/mc-public-final-fields.txt.gz: the public final fields of the Minecraft 1.21.1 +
NeoForge classes (private, package-private and protected fields are in mc-private.index.gz, final ones marked #f). A legacy mixin that writes one
(an @Accessor setter, a @Shadow assigned outside a constructor) gets Mixin's @Mutable (Mixin1201.markFinalWritesMutable): the legacy game's Java 8
class files let such a write through, 1.21.1's Java 21 class files throw IllegalAccessError.

One line per class: owner TAB name:desc SPACE name:desc...

usage: gen_mc_final_fields.py <merged.jar> [out.txt.gz]
"""
import sys as _sys; [_s.reconfigure(encoding="utf-8", errors="replace") for _s in (_sys.stdout, _sys.stderr) if hasattr(_s, "reconfigure")]  # Windows cp1252 consoles
import gzip, struct, sys, zipfile

PREFIXES = ("net/minecraft/", "net/neoforged/neoforge/", "com/mojang/blaze3d/", "com/mojang/math/")
ACC_PUBLIC, ACC_FINAL, ACC_SYNTHETIC = 0x1, 0x10, 0x1000


def parse(data):
    pos = 8
    n = struct.unpack_from(">H", data, pos)[0]; pos += 2
    utf = {}; cls = {}
    i = 1
    while i < n:
        t = data[pos]
        if t == 1:
            ln = struct.unpack_from(">H", data, pos + 1)[0]
            utf[i] = data[pos + 3:pos + 3 + ln].decode("utf-8", "replace"); pos += 3 + ln
        elif t == 7: cls[i] = struct.unpack_from(">H", data, pos + 1)[0]; pos += 3
        elif t in (3, 4, 9, 10, 11, 12, 17, 18): pos += 5
        elif t in (5, 6): pos += 9; i += 1
        elif t in (8, 16, 19, 20): pos += 3
        elif t == 15: pos += 4
        else: raise ValueError(t)
        i += 1
    acc, this, sup = struct.unpack_from(">HHH", data, pos); pos += 6
    nif = struct.unpack_from(">H", data, pos)[0]; pos += 2 + 2 * nif
    count = struct.unpack_from(">H", data, pos)[0]; pos += 2
    fields = []
    for _ in range(count):
        facc, name, desc, nattr = struct.unpack_from(">HHHH", data, pos); pos += 8
        for _ in range(nattr):
            ln = struct.unpack_from(">I", data, pos + 2)[0]; pos += 6 + ln
        fields.append((facc, utf[name], utf[desc]))
    return utf[cls[this]], fields


def main():
    src = sys.argv[1]
    out = sys.argv[2] if len(sys.argv) > 2 else "loader/src/main/resources/legacyconnector/forward/1.20.1/mc-public-final-fields.txt.gz"
    lines = []
    total = 0
    with zipfile.ZipFile(src) as z:
        for nm in z.namelist():
            if not nm.endswith(".class") or not nm.startswith(PREFIXES): continue
            try: name, fields = parse(z.read(nm))
            except Exception: continue
            finals = [f + ":" + d for acc, f, d in fields if acc & ACC_PUBLIC and acc & ACC_FINAL and not acc & ACC_SYNTHETIC]
            if finals:
                lines.append(name + "\t" + " ".join(finals))
                total += len(finals)
    lines.sort()
    with gzip.open(out, "wt", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines) + "\n")
    print(total, "public final fields in", len(lines), "classes ->", out)


main()
