"""Member renames of forward stage A0 (1.15.2 -> 1.16.5) that the SRG ids prove: a method or field whose SRG id both versions have, under another
Mojang name in 1.16.5 (Entity.getRidingHeight -> getMyRidingOffset, Path.getIndex -> getNextNodeIndex, ...). The name step gives a 1.15.2 jar its
1.15.2 names (the 1.15.2 table wins), so without these rows a call keeps a name 1.16.5 no longer has. Same id = same member: a rename, never a change
of behaviour. Writes a BEGIN/END block of gen rows into forward/1.15.2/mc-members.tsv (hand rows of the file win).

    py -3 tools/dev/gen_member_renames_1152.py --work <cache dir of tools/compat/forward_delta_mojang.py>

Owners and descriptors are written in final host names (the chain's class renames composed: A0, then the 1.16.5 to 1.20.1 stages).
"""
import argparse, pathlib, re, sys, zipfile

ROOT = pathlib.Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools/compat"))
import forward_delta_mojang as fd  # noqa: E402

FWD = ROOT / "loader/src/main/resources/legacyconnector/forward"
OUT = FWD / "1.15.2/mc-members.tsv"
BEGIN, END = "# BEGIN gen_member_renames_1152.py", "# END gen_member_renames_1152.py"
CHAIN = ["1.15.2", "1.16.5", "1.17.1", "1.18.2", "1.19.2", "1.20.1"]


def members_by_srg(work, ver):
    """SRG id -> [(kind, Mojang owner, Mojang name, Mojang descriptor)] of one version, one per class that declares it (an override keeps the id)."""
    src = fd.SOURCES[ver]
    meta = fd.json.loads(fd.fetch(src["meta"], work / ver / "meta.json").read_text())
    moj = fd.Mojang(fd.fetch(meta["downloads"]["client_mappings"]["url"], work / ver / "client.txt").read_text(encoding="utf-8"))
    tsrg = zipfile.ZipFile(fd.fetch(src["mcp"], work / ver / "mcp.zip")).read("config/joined.tsrg").decode("utf-8")
    look = {}
    for mc, items in moj.members.items():
        o = moj.moj2obf[mc]
        for kind, nm, desc, on in items:
            look[(o, on, desc if kind == "M" else None)] = (mc, nm, desc)
    out, cur = {}, None
    for line in tsrg.splitlines():
        if not line.strip() or line.startswith("tsrg"):
            continue
        if line[0] != "\t":
            cur = line.split(" ")[0]
            continue
        p = line.strip().split(" ")
        if len(p) == 2 and p[1].startswith("field_"):
            hit = look.get((cur, p[0], None))
            if hit:
                out.setdefault(p[1], []).append(("F",) + hit)
        elif len(p) == 3 and p[2].startswith("func_"):
            hit = look.get((cur, p[0], fd.map_desc(p[1], moj.obf2moj)))
            if hit:
                out.setdefault(p[2], []).append(("M",) + hit)
    return out


def class_chain():
    """The chain's class renames composed: a 1.15.2 Mojang name -> its final host name."""
    maps = []
    for v in CHAIN:
        m = {}
        f = FWD / v / "mc-classes.tsv"
        if f.exists():
            for line in f.read_text(encoding="utf-8").splitlines():
                c = line.split("\t")
                if line.startswith("#") or len(c) < 2:
                    continue
                m[c[0].strip()] = c[1].strip()
        maps.append(m)

    def final(name):
        for m in maps:
            name = m.get(name, name)
        return name
    return final


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--work", required=True)
    work = pathlib.Path(ap.parse_args().work)
    old, new = members_by_srg(work, "1.15.2"), members_by_srg(work, "1.16.5")
    final = class_chain()
    hand = set()
    text = OUT.read_text(encoding="utf-8")
    if BEGIN in text:
        text = text[:text.index(BEGIN)] + text[text.index(END) + len(END) + 1:]
    for line in text.splitlines():
        c = line.split("\t")
        if not line.startswith("#") and len(c) >= 4:
            hand.add((c[0], c[1], c[2]))
    rows = []
    for sid, declared in sorted(old.items()):
        to = new.get(sid, [None])[0]
        for kind, owner, name, desc in declared:
            if to is None or to[0] != kind or to[2] == name or name.startswith("lambda$"):
                continue
            host_desc = re.sub(r"L([^;]+);", lambda m: "L" + final(m.group(1)) + ";", desc)
            key = (final(owner), name, host_desc if kind == "M" else ":" + host_desc)
            if key not in hand:
                rows.append("\t".join([key[0], key[1], key[2], to[2], "gen"]))
    block = (BEGIN + " (SRG ids both versions have under another name; --work " + str(work.name) + ")\n" + "\n".join(sorted(set(rows))) + "\n" + END + "\n")
    OUT.write_text(text.rstrip("\n") + "\n" + block, encoding="utf-8")
    print(len(set(rows)), "rows written to", OUT.relative_to(ROOT))


if __name__ == "__main__":
    main()
