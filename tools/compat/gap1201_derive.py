#!/usr/bin/env python3
"""Mechanical answers for the unresolved Minecraft references of a `gap1201` / `probe.py --mc 1.20.1 --detail` report.

  python tools/compat/gap1201_derive.py <detail.tsv>... [--diff build/version-index/diff-1.20.1-1.21.1] [--top 60] [--emit-rows OUT_DIR]

Joins every unresolved Minecraft symbol (net/minecraft, com/mojang) with the version index of `tools/dev/version_index.py diff 1.20.1 1.21.1`
(Mojang's official names of both versions) and classifies it, ranked by the number of jars:
  class-moved     a class with a unique simple name that moved/renamed: row for mc-classes.tsv
  member-renamed  same owner, the unique removed member of the same descriptor was renamed: row for mc-members.tsv
  desc-changed    same name, other descriptor in 1.21.1 (list of the new descriptors: calls/bridges worklist; trailing parameter changes are tagged)
  removed         the member is gone with no candidate (a facade, a data bridge or a registry change is needed)
  class-gone      the owner class does not exist in 1.21.1
  other           the symbol is not in the index (inherited member, another mod's class, ...)
With --emit-rows the unambiguous renames are written as table rows (mc-classes.rows.tsv, mc-members.rows.tsv) that are NOT yet in the committed
tables; `tools/dev/audit_1201_tables.py report` and the probe check them afterwards.
"""
import sys as _sys; [_s.reconfigure(encoding="utf-8", errors="replace") for _s in (_sys.stdout, _sys.stderr) if hasattr(_s, "reconfigure")]  # Windows cp1252 consoles
import argparse, collections, pathlib, re, sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
FWD = ROOT / "loader/src/main/resources/legacyconnector/forward/1.20.1"
MC = ("net/minecraft/", "com/mojang/")


def params(desc):
    """Parameter descriptors of a method descriptor as a list."""
    inner = desc[1:desc.index(")")]
    out, i = [], 0
    while i < len(inner):
        j = i
        while inner[j] == "[":
            j += 1
        j = inner.index(";", j) + 1 if inner[j] == "L" else j + 1
        out.append(inner[i:j])
        i = j
    return out


def ret(desc):
    return desc[desc.index(")") + 1:]


def split_symbol(sym):
    """owner, name, desc, isField from `owner.name(desc)ret` or `owner.name:desc`."""
    if "(" in sym:
        head, rest = sym.split("(", 1)
        owner, name = head.rsplit(".", 1)
        return owner, name, "(" + rest, False
    owner, rest = sym.split(".", 1)
    name, _, desc = rest.partition(":")
    return owner, name, desc, True


def table_keys():
    have_class, have_member, have_call = set(), set(), set()
    for name, dest in (("mc-classes.tsv", have_class), ("lib-classes.tsv", have_class)):
        for l in (FWD / name).read_text(encoding="utf-8").splitlines():
            if l and not l[0] == "#":
                dest.add(l.split("\t")[0])
    for name in ("mc-members.tsv", "mc-fields.tsv"):
        for l in (FWD / name).read_text(encoding="utf-8").splitlines():
            if l and not l[0] == "#":
                p = l.split("\t")
                have_member.add((p[0], p[1]))
    for l in (FWD / "mc-calls.tsv").read_text(encoding="utf-8").splitlines():
        if l and not l[0] == "#":
            p = l.split("\t")
            have_call.add((p[0], p[1]))
    return have_class, have_member, have_call


def load_diff(d):
    d = pathlib.Path(d)
    classes, members, desc_changed, removed = {}, {}, collections.defaultdict(list), collections.defaultdict(list)
    for l in (d / "classes.tsv").read_text(encoding="utf-8").splitlines():
        p = l.split("\t")
        if len(p) >= 4:
            classes[p[0]] = (p[1], p[3])
    for l in (d / "members.tsv").read_text(encoding="utf-8").splitlines():
        p = l.split("\t")
        if len(p) >= 6:
            members[(p[0], p[1], p[2])] = (p[3], p[5])
    for l in (d / "desc-changed.tsv").read_text(encoding="utf-8").splitlines():
        p = l.split("\t")
        if len(p) >= 4:
            desc_changed[(p[0], p[1])].append((p[2], p[3]))
    for l in (d / "removed.tsv").read_text(encoding="utf-8").splitlines():
        p = l.split("\t")
        if len(p) >= 4:
            removed[(p[1], p[2])].append(p[3])
    return classes, members, desc_changed, removed


def desc_shape(old, new):
    """Tag the kind of descriptor change of a method (old and new descriptor of the same name)."""
    po, pn = params(old), params(new)
    if ret(old) != ret(new) and po == pn:
        return "return-type"
    if po != pn and ret(old) == ret(new):
        if pn[:len(po)] == po:
            return f"param-added+{len(pn) - len(po)}"
        if po[:len(pn)] == pn:
            return f"param-dropped-{len(po) - len(pn)}"
        if len(po) == len(pn):
            return "param-type"
        return "params"
    return "params+return"


RL = "Lnet/minecraft/resources/ResourceLocation;"


def drop_alignment(old, new, droppable=(RL,)):
    """Indices of the OLD parameters that are the NEW ones when the new descriptor is the old one with only `droppable` parameter types removed
    (same relative order, same return type); None when it is not, or when the alignment is ambiguous."""
    if not (old.startswith("(") and new.startswith("(") and ")" in old and ")" in new):
        return None
    po, pn = params(old), params(new)
    if ret(old) != ret(new) or len(pn) >= len(po):
        return None
    keep = [i for i, t in enumerate(po) if t not in droppable]
    if [po[i] for i in keep] != pn:
        return None   # something other than a droppable type disappeared (or changed)
    return keep


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("detail", nargs="+")
    ap.add_argument("--diff", default=str(ROOT / "build/version-index/diff-1.20.1-1.21.1"))
    ap.add_argument("--top", type=int, default=60)
    ap.add_argument("--emit-rows")
    ap.add_argument("--droppable", default=RL, help="parameter descriptors that may be dropped by an emitted =args row (default: ResourceLocation, the id 1.21.1 moved into RecipeHolder/registries)")
    ap.add_argument("--all-diff", metavar="OWNER_PREFIX", help="with --emit-rows: also emit =args rows for EVERY changed constructor/method of the version diff under this owner prefix whose new descriptor is the old one minus droppable parameters (not only the symbols of the report), e.g. net/minecraft/world/item/crafting/")
    ap.add_argument("--json", help="write the classification of every symbol here (jar counts included)")
    a = ap.parse_args()
    classes, members, desc_changed, removed = load_diff(a.diff)
    have_class, have_member, have_call = table_keys()
    sym_jars = collections.defaultdict(set)
    jars = set()
    for f in a.detail:
        for line in open(f, encoding="utf-8"):
            p = line.rstrip("\n").split("\t", 2)
            if len(p) < 3:
                continue
            jars.add(p[0])
            if p[1] in ("class", "method", "field") and p[2].startswith(MC) and not re.search(r"/(class|method|field)_\d+", p[2]):   # Fabric intermediary names: not a Forge jar
                sym_jars[(p[1], p[2])].add(p[0])
    rows = []
    for (kind, sym), js in sym_jars.items():
        if kind == "class":
            base = sym.split("$")[0]
            if sym in classes:
                tag, info = "class-moved", classes[sym][0] + f" ({classes[sym][1]})"
            elif base in classes:
                tag, info = "class-moved", classes[base][0] + sym[len(base):] + " (outer moved)"
            else:
                tag, info = "class-gone", ""
            rows.append((len(js), tag, kind, sym, info))
            continue
        owner, name, desc, is_field = split_symbol(sym)
        key = (owner, name, desc)
        if is_field:
            fkey = (owner, name, desc)
        if (owner, name) in have_member or (owner, name) in have_call:
            tag, info = "in-table-other-shape", ""
        elif key in members:
            tag, info = "member-renamed", f"{members[key][0]} ({members[key][1]})"
        elif (owner, name) in desc_changed and not is_field:
            news = desc_changed[(owner, name)]
            shapes = sorted({desc_shape(o, n) for o, n in news if o == desc} or {desc_shape(news[0][0], news[0][1])})
            info = ";".join(shapes) + " -> " + " | ".join(n for o, n in news if o == desc or len(news) == 1)[:160]
            tag = "desc-changed"
        elif (owner, name) in removed:
            tag, info = "removed", ""
        elif owner in classes or (owner not in classes and any(owner == k for k in classes)):
            tag, info = "class-moved-member", classes.get(owner, ("", ""))[0]
        else:
            tag, info = "other", ""
        rows.append((len(js), tag, kind, sym, info))
    rows.sort(key=lambda r: (-r[0], r[3]))
    tot = collections.Counter()
    tot_jars = collections.defaultdict(set)
    for n, tag, kind, sym, info in rows:
        tot[tag] += 1
        tot_jars[tag] |= sym_jars[(kind, sym)]
    print(f"## Minecraft symbols: {len(rows)} distinct unresolved in {len(jars)} jars\n\n| Class | Symbols | Jars touched |\n|---|---|---|")
    for tag, n in tot.most_common():
        print(f"| {tag} | {n} | {len(tot_jars[tag])} |")
    print(f"\n### Top {a.top}\n\n| Jars | Class | Kind | Symbol | Answer |\n|---|---|---|---|---|")
    for n, tag, kind, sym, info in rows[:a.top]:
        print(f"| {n} | {tag} | {kind} | `{sym}` | {info} |")
    if a.json:
        import json
        json.dump([{"jars": n, "class": tag, "kind": kind, "symbol": sym, "answer": info} for n, tag, kind, sym, info in rows], open(a.json, "w", encoding="utf-8"), indent=0)
    if a.emit_rows:
        out = pathlib.Path(a.emit_rows)
        out.mkdir(parents=True, exist_ok=True)
        droppable = tuple(a.droppable.split(","))
        with open(out / "mc-classes.rows.tsv", "w", encoding="utf-8") as fc, open(out / "mc-members.rows.tsv", "w", encoding="utf-8") as fm, \
                open(out / "mc-calls.rows.tsv", "w", encoding="utf-8") as fk:
            seen, seen_calls = set(), set()
            if a.all_diff:
                for (owner, name), lst in sorted(desc_changed.items()):
                    if not owner.startswith(a.all_diff) or (owner, name) in have_call:
                        continue
                    for od, nd in lst:
                        k = drop_alignment(od, nd, droppable)
                        if k and (owner, name, od) not in seen_calls:
                            seen_calls.add((owner, name, od))
                            fk.write(f"{owner}\t{name}\t{od}\t=args\t{','.join(map(str, k))}\t{nd}\n")
            for n, tag, kind, sym, info in rows:
                if tag == "class-moved" and "(outer moved)" not in info and sym not in have_class and sym not in seen \
                        and sym.rsplit("/", 1)[-1] == info.split(" ")[0].rsplit("/", 1)[-1]:   # a pure package move: same simple name (a changed simple name needs a look)
                    seen.add(sym)
                    fc.write(f"{sym}\t{info.split(' ')[0]}\n")
                elif tag == "desc-changed" and kind == "method":
                    owner, name, desc, _ = split_symbol(sym)
                    news = [nd for od, nd in desc_changed[(owner, name)] if od == desc]
                    keeps = [drop_alignment(desc, nd, droppable) for nd in news]
                    keeps = [(k, nd) for k, nd in zip(keeps, news) if k is not None]
                    if len(keeps) == 1 and keeps[0][0] and (owner, name) not in seen_calls and (owner, name, desc) not in seen_calls:
                        seen_calls.add((owner, name, desc))
                        k, nd = keeps[0]
                        fk.write(f"{owner}\t{name}\t{desc}\t=args\t{','.join(map(str, k))}\t{nd}\n")
                elif tag == "member-renamed" and info.endswith("(high))") or tag == "member-renamed" and info.endswith("(high)"):
                    owner, name, desc, is_field = split_symbol(sym)
                    new = info.split(" ")[0]
                    fm.write(f"{owner}\t{name}\t{':' + desc if is_field else desc}\t{new}\n")


main()
