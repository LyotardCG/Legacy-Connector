"""Checks the name mapping lists (docs/wiki/Name-Mappings.md); part of ./gradlew check.

Every list: three tab-separated columns (modid, legacy id or name, readable name), sorted by mod then key (numbers numerically), a valid
resource path as the name, numeric keys for dimensions, no mod and key twice and no mod with one name twice across the shared list and
the mod-specific (compat) lists of a kind; every compat list is named in compat/index.txt and exists.
"""
import sys as _sys; [_s.reconfigure(encoding="utf-8", errors="replace") for _s in (_sys.stdout, _sys.stderr) if hasattr(_s, "reconfigure")]  # Windows cp1252 consoles
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import names_list as nl  # noqa: E402


def main():
    errors = []
    for f in nl.compat_files():
        if not f.exists():
            errors.append(f"compat/index.txt names {f.name}, which does not exist")
    listed = {f.name for f in nl.compat_files()}
    if nl.COMPAT.exists():
        for f in nl.COMPAT.glob("*.tsv"):
            if f.name not in listed:
                errors.append(f"compat/{f.name} is not named in compat/index.txt (the layer would not read it)")
    total = 0
    for kind in nl.KINDS:
        keys, names = {}, {}
        for path in nl.list_files(kind):
            if not path.exists():
                continue
            _, rows = nl.read(path)
            rel = path.relative_to(nl.NAMES)
            if rows != sorted(rows, key=nl.sort_key):
                errors.append(f"{rel}: not sorted by mod, then key (python tools/dev/names_add.py --sort fixes it)")
            for r in rows:
                total += 1
                if len(r) != 3:
                    errors.append(f"{rel}: '{chr(9).join(r)}' is not modid<TAB>key<TAB>name")
                    continue
                mod, key, name = r
                if mod != mod.lower() or not mod:
                    errors.append(f"{rel}: mod '{mod}' is not lower case")
                if kind in ("dimension", "effect"):
                    try:
                        int(key)
                    except ValueError:
                        errors.append(f"{rel}: {kind} key '{key}' is not a number")
                    if kind == "dimension" and name.startswith("dim_"):
                        errors.append(f"{rel}: '{name}' uses the reserved dim_ prefix")
                if not nl.NAME_RE.fullmatch(name):
                    errors.append(f"{rel}: '{name}' is not a resource path (a-z 0-9 / . _ -)")
                k = (mod, key.lower())
                if k in keys:
                    errors.append(f"{rel}: {mod} {key} is listed twice (also in {keys[k]})")
                keys[k] = rel
                n = (mod, name)
                if n in names:
                    errors.append(f"{rel}: {mod}:{name} is given twice (also in {names[n]})")
                names[n] = rel
    if errors:
        print("name mapping lists:")
        for e in errors:
            print("  " + e)
        return 1
    print(f"ok: {total} name mappings, sorted, no duplicates")
    return 0


if __name__ == "__main__":
    sys.exit(main())
