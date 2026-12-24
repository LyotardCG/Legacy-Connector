#!/usr/bin/env python3
"""Checks loader/src/main/resources/legacyconnector/forward/1.20.1/mc-field-values.tsv against the game jar: each row's field must be private and final
in its owner, and every store to it in the owner must take a fresh instance of exactly that class (the
instruction before the PUTFIELD is the INVOKESPECIAL <init> of that class, or getModel() of a renderer whose constructor passed a fresh instance of it to
MobRenderer's constructor). Then a getter of the field may cast its value to the class (a renderer subclass overriding getModel aside).

usage: check_field_values.py <merged.jar (build/moddev/artifacts/neoforge-*-merged.jar)> [javap]
Prints one line per row and exits 1 when a row fails.
"""
import sys as _sys; [_s.reconfigure(encoding="utf-8", errors="replace") for _s in (_sys.stdout, _sys.stderr) if hasattr(_s, "reconfigure")]  # Windows cp1252 consoles
import re, subprocess, sys

TABLE = "loader/src/main/resources/legacyconnector/forward/1.20.1/mc-field-values.tsv"


def main():
    jar = sys.argv[1]
    javap = sys.argv[2] if len(sys.argv) > 2 else "javap"
    rows = [l.rstrip("\n").split("\t") for l in open(TABLE, encoding="utf-8") if l.strip() and not l.startswith("#")]
    bad = 0
    for owner, field, value in rows:
        out = subprocess.run([javap, "-p", "-c", "-cp", jar, owner.replace("/", ".")], capture_output=True, text=True).stdout
        decl = re.search(r"^  (.*) " + re.escape(field) + r";$", out, re.M)
        problems = []
        if not decl or "private" not in decl.group(1) or "final" not in decl.group(1):
            problems.append("not a private final field")
        lines = out.splitlines()
        stores = 0
        for i, l in enumerate(lines):
            if re.search(r"putfield .*// Field " + re.escape(field) + r":", l):
                stores += 1
                prev = lines[i - 1] if i else ""
                if "checkcast" in prev and i > 1:  # this.field = (DeclaredType) getModel()
                    prev = lines[i - 2]
                fresh = re.search(r"invokespecial .*// Method " + re.escape(value) + r'\."<init>"', prev)
                # this.field = getModel(): the renderer's model, which its constructor just passed to the super constructor as a fresh instance
                if not fresh and re.search(r"invokevirtual .*// Method getModel:", prev):
                    sup = [k for k in range(i) if re.search(r'invokespecial .*// Method net/minecraft/\S+\."<init>":\(Lnet/minecraft/client/renderer/entity/EntityRendererProvider\$Context;Lnet/minecraft/client/model/EntityModel;F\)V', lines[k])]
                    made = [k for k in range(sup[0]) if 'invokespecial' in lines[k] and '"<init>"' in lines[k]] if sup else []
                    fresh = made and re.search(re.escape(value) + r'\."<init>"', lines[made[-1]])
                if not fresh:
                    problems.append("store at line %d is not a fresh %s" % (i, value))
        if stores == 0:
            problems.append("no store found")
        print(("ok  " if not problems else "BAD ") + owner + "." + field + " -> " + value + ("" if not problems else ": " + "; ".join(problems)))
        bad += bool(problems)
    sys.exit(1 if bad else 0)


main()
