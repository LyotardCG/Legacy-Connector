#!/usr/bin/env python3
"""Method-level reachability: which unresolved references of a (translated) jar sit on the LOAD path.

A reference that is unresolved is a stand-in that throws only when executed (SoftLink1201).  `soft_links.py` decides at class level whether anything that
runs holds it.  This tool goes one step finer for the hard ones: it builds a call graph over the methods of the jar and asks whether the holder method is
reachable from the load roots, i.e. code that runs while the game starts and so kills loading when it throws:

  roots   <clinit> and <init> of @Mod classes and service providers, and every @SubscribeEvent method whose event is a lifecycle / registry /
          setup / config / reload-listener / command-registration event (REGISTRY_EVENT below)
  edges   every invoke (owner and its supers/subclasses/implementors inside the jar), every invokedynamic method handle (lambdas, method refs: the
          supplier of DeferredRegister.register, addListener(this::setup)), the static initializer of every class that is `new`ed, read through
          getstatic/putstatic or has a static method called

  python tools/compat/load_path.py <translated-or-original.jar> <symbols.tsv|->   (symbols.tsv: kind TAB symbol per line, as in a gap detail file's last two columns)

`analyse_load_path(jar_path, symbols)` is the API: returns {(kind, symbol): "load" | "runtime" | "dead" | "unknown"} plus {(kind, symbol): [holder methods]}.
"""
import collections, re, struct, sys, zipfile

REGISTRY_EVENT = re.compile(r"(Register|Setup|InterMod|Config|ReloadListener|Registry|CreativeModeTab|EntityAttribute|ParticleFactory|"
                            r"ModelEvent|TextureStitch|ColorHandler|Lifecycle|DataPack|CommandsEvent|ServerStarting|ServerAboutToStart|LoadComplete|"
                            r"AddPackFinders|AddReloadListener|CreateAttributes|SpawnPlacement|ModifyDefaults|BuildContents|EntityRenderers|Layer)", re.I)

# JVM opcode operand sizes (bytes after the opcode); -1 = variable (tableswitch, lookupswitch, wide)
_OPLEN = {}
for _op in range(0x00, 0x10): _OPLEN[_op] = 0
_OPLEN.update({0x10: 1, 0x11: 2, 0x12: 1, 0x13: 2, 0x14: 2})
for _op in range(0x15, 0x1a): _OPLEN[_op] = 1
for _op in range(0x1a, 0x36): _OPLEN[_op] = 0
for _op in range(0x36, 0x3b): _OPLEN[_op] = 1
for _op in range(0x3b, 0x84): _OPLEN[_op] = 0
_OPLEN[0x84] = 2
for _op in range(0x85, 0x99): _OPLEN[_op] = 0
for _op in range(0x99, 0xa9): _OPLEN[_op] = 2
_OPLEN.update({0xa9: 1, 0xaa: -1, 0xab: -1})
for _op in range(0xac, 0xb2): _OPLEN[_op] = 0
for _op in range(0xb2, 0xb9): _OPLEN[_op] = 2
_OPLEN.update({0xb9: 4, 0xba: 4, 0xbb: 2, 0xbc: 1, 0xbd: 2, 0xbe: 0, 0xbf: 0, 0xc0: 2, 0xc1: 2, 0xc2: 0, 0xc3: 0, 0xc4: -1, 0xc5: 3, 0xc6: 2, 0xc7: 2, 0xc8: 4, 0xc9: 4})


def parse_class(b):
    if b[:4] != b"\xca\xfe\xba\xbe":
        return None
    n = struct.unpack(">H", b[8:10])[0]
    cp, i, p = [None] * n, 1, 10
    while i < n:
        t = b[p]
        if t == 1:
            ln = struct.unpack(">H", b[p + 1:p + 3])[0]
            cp[i] = (1, b[p + 3:p + 3 + ln].decode("utf-8", "replace"))
            p += 3 + ln
        elif t in (3, 4):
            p += 5
        elif t in (5, 6):
            p += 9
            i += 1
        elif t in (7, 8, 16, 19, 20):
            cp[i] = (t, struct.unpack(">H", b[p + 1:p + 3])[0])
            p += 3
        elif t in (9, 10, 11, 12, 17, 18):
            cp[i] = (t, struct.unpack(">HH", b[p + 1:p + 5]))
            p += 5
        elif t == 15:
            cp[i] = (15, (b[p + 1], struct.unpack(">H", b[p + 2:p + 4])[0]))
            p += 4
        else:
            return None
        i += 1
    u16 = lambda q: struct.unpack(">H", b[q:q + 2])[0]
    u32 = lambda q: struct.unpack(">I", b[q:q + 4])[0]
    utf = lambda k: cp[k][1]
    cls = lambda k: utf(cp[k][1]) if k and cp[k] and cp[k][0] == 7 else None

    def nat(k):
        e = cp[k]
        return utf(e[1][0]), utf(e[1][1])

    def member(k):
        e = cp[k]
        nm, ds = nat(e[1][1])
        return cls(e[1][0]), nm, ds

    def attrs(q):
        cnt, q = u16(q), q + 2
        out = []
        for _ in range(cnt):
            nm, ln = utf(u16(q)), u32(q + 2)
            out.append((nm, q + 6, ln))
            q += 6 + ln
        return out, q
    p += 2
    this, sup = cls(u16(p)), cls(u16(p + 2))
    ni = u16(p + 4)
    ifs = [cls(u16(p + 6 + 2 * k)) for k in range(ni)]
    p += 6 + 2 * ni
    nf = u16(p)
    p += 2
    for _ in range(nf):              # fields
        _, p = attrs(p + 6)
    nmeth = u16(p)
    p += 2
    raw = []
    for _ in range(nmeth):           # methods
        nm, ds = utf(u16(p + 2)), utf(u16(p + 4))
        al, p2 = attrs(p + 6)
        raw.append((nm, ds, al))
        p = p2
    cattrs, p = attrs(p)
    bootstrap = []
    mod = False
    for an, st, ln in cattrs:
        if an == "BootstrapMethods":
            q = st + 2
            for _ in range(u16(st)):
                nargs = u16(q + 2)
                bootstrap.append([u16(q + 4 + 2 * k) for k in range(nargs)])
                q += 4 + 2 * nargs
    for e in cp:
        if e and e[0] == 1 and (e[1] in ("Lnet/minecraftforge/fml/common/Mod;", "Lnet/neoforged/fml/common/Mod;") or e[1].endswith("Mod$EventBusSubscriber;")):
            mod = True

    methods = {}
    for nm, ds, al in raw:
        m = {"refs": set(), "handles": set(), "news": set(), "events": [], "subscribe": False}
        methods[(nm, ds)] = m
        for an, st, ln in al:
            if an in ("RuntimeVisibleAnnotations", "RuntimeInvisibleAnnotations"):
                q = st + 2
                for _ in range(u16(st)):
                    tname = utf(u16(q))
                    if tname.endswith("/SubscribeEvent;"):
                        m["subscribe"] = True
                    # skip the annotation body conservatively: only the type matters, so stop after the first (elements are rare on SubscribeEvent)
                    break
            if an != "Code":
                continue
            clen = u32(st + 4)
            c0, c1 = st + 8, st + 8 + clen
            q = c0
            while q < c1:
                op = b[q]
                ol = _OPLEN.get(op, 0)
                if op in (0xb2, 0xb3, 0xb4, 0xb5, 0xb6, 0xb7, 0xb8, 0xb9):
                    o, mn, md = member(u16(q + 1))
                    kind = "field" if op <= 0xb5 else "method"
                    m["refs"].add((kind, o, mn, md))
                    if op in (0xb2, 0xb3, 0xb8):
                        m["news"].add(o)
                elif op == 0xba:
                    bi = u16(q + 1)   # InvokeDynamic -> bootstrap index
                    e = cp[bi]
                    if e and e[0] == 18 and e[1][0] < len(bootstrap):
                        for arg in bootstrap[e[1][0]]:
                            a = cp[arg]
                            if a and a[0] == 15:
                                r = cp[a[1][1]]
                                if r and r[0] in (9, 10, 11):
                                    o, mn, md = member(a[1][1])
                                    m["handles"].add((o, mn, md))
                                    m["news"].add(o)
                elif op == 0xbb:
                    m["news"].add(cls(u16(q + 1)))
                if ol == -1:
                    if op == 0xaa:
                        q0 = q + 1
                        q0 += (-(q0 - c0)) % 4
                        lo, hi = struct.unpack(">ii", b[q0 + 4:q0 + 12])
                        q = q0 + 12 + 4 * (hi - lo + 1)
                    elif op == 0xab:
                        q0 = q + 1
                        q0 += (-(q0 - c0)) % 4
                        npairs = struct.unpack(">i", b[q0 + 4:q0 + 8])[0]
                        q = q0 + 8 + 8 * npairs
                    else:   # wide
                        q += 6 if b[q + 1] == 0x84 else 4
                else:
                    q += 1 + ol
        if m["subscribe"]:
            pars = re.findall(r"L([^;]+);", ds.split(")")[0])
            m["events"] = pars
    return {"name": this, "sup": sup, "ifs": [x for x in ifs if x], "mod": mod, "methods": methods}


def load_jar(path):
    out, services = {}, set()
    with zipfile.ZipFile(path) as z:
        for n in z.namelist():
            if n.endswith(".class") and not n.startswith("META-INF/"):
                try:
                    r = parse_class(z.read(n))
                except Exception:
                    r = None
                if r:
                    out[r["name"]] = r
        for n in z.namelist():
            if n.startswith("META-INF/services/") and not n.endswith("/"):
                for line in z.read(n).decode("utf-8", "replace").splitlines():
                    services.add(line.split("#", 1)[0].strip().replace(".", "/"))
    for s in services:
        if s in out:
            out[s]["mod"] = True
    return out


def alt(o):
    return {o, o.replace("net/neoforged/neoforge/", "net/minecraftforge/"), o.replace("net/neoforged/", "net/minecraftforge/")}


def analyse_load_path(jar_path, symbols):
    """symbols: iterable of (kind, symbol) with symbol `owner.name(desc)ret`, `owner.name:desc` or a class name. Returns (verdicts, holders)."""
    cl = load_jar(jar_path)
    supers = {}

    def sup_closure(c, seen=None):
        seen = seen if seen is not None else set()
        d = cl.get(c)
        if d:
            for s in ([d["sup"]] if d["sup"] else []) + d["ifs"]:
                if s not in seen:
                    seen.add(s)
                    sup_closure(s, seen)
        return seen
    subs = collections.defaultdict(set)   # class -> own classes that extend/implement it (transitively)
    for c in cl:
        for s in sup_closure(c):
            subs[s].add(c)
    by_name = collections.defaultdict(list)
    for c, d in cl.items():
        for (nm, ds) in d["methods"]:
            by_name[(nm, ds)].append(c)

    def targets(o, nm, ds):
        fam = {o} | sup_closure(o) | subs.get(o, set())
        return [(c, nm, ds) for c in by_name.get((nm, ds), ()) if c in fam]

    roots = []
    for c, d in cl.items():
        for (nm, ds), m in d["methods"].items():
            if d["mod"] and nm in ("<clinit>", "<init>"):
                roots.append((c, nm, ds))
            elif m["subscribe"] and any(REGISTRY_EVENT.search(e.rsplit("/", 1)[-1]) for e in m["events"]):
                roots.append((c, nm, ds))
    reach, stack = set(roots), list(roots)
    while stack:
        c, nm, ds = stack.pop()
        m = cl[c]["methods"].get((nm, ds))
        if not m:
            continue
        nxt = []
        for kind, o, mn, md in m["refs"]:
            if kind == "method":
                nxt += targets(o, mn, md)
        for o, mn, md in m["handles"]:
            nxt += targets(o, mn, md)
        for o in m["news"]:
            if o in cl and ("<clinit>", "()V") in cl[o]["methods"]:
                nxt.append((o, "<clinit>", "()V"))
        for t in nxt:
            if t not in reach and t[0] in cl:
                reach.add(t)
                stack.append(t)
    # class-level reachability for the "runtime" verdict (classes referenced by any method of a reachable method's class is too loose: use methods of classes new'ed anywhere)
    holders = collections.defaultdict(list)
    for kind, sym in symbols:
        if kind == "class":
            names = alt(sym)
            for c, d in cl.items():
                for key, m in d["methods"].items():
                    if any(o in names for _, o, _, _ in m["refs"]) or any(o in names for o in m["news"]):
                        holders[(kind, sym)].append((c, key[0], key[1]))
        else:
            owner, rest = sym.split(".", 1)
            for o in alt(owner):
                for c, d in cl.items():
                    for key, m in d["methods"].items():
                        for k2, o2, mn, md in m["refs"]:
                            if o2 == o and ((k2 == "method" and rest == mn + md) or (k2 == "field" and rest.split(":", 1)[0] == mn)):
                                holders[(kind, sym)].append((c, key[0], key[1]))
    verdict = {}
    for ks in set(symbols):
        hs = holders.get(ks, [])
        if not hs:
            verdict[ks] = "unknown"
        elif any(h in reach for h in hs):
            verdict[ks] = "load"
        else:
            verdict[ks] = "runtime"
    return verdict, holders


def main():
    jar, symfile = sys.argv[1], sys.argv[2]
    syms = []
    for line in (sys.stdin if symfile == "-" else open(symfile)):
        p = line.rstrip("\n").split("\t")
        if len(p) >= 2 and p[-2] in ("class", "method", "field"):
            syms.append((p[-2], p[-1]))
    verdict, holders = analyse_load_path(jar, syms)
    cnt = collections.Counter(verdict.values())
    print(dict(cnt))
    for ks, v in sorted(verdict.items(), key=lambda kv: kv[1]):
        if v == "load":
            print("load", ks[1], "<-", holders[ks][0])


if __name__ == "__main__":
    main()
