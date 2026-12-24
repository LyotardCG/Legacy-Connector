#!/usr/bin/env python3
"""Groups the run-time failures measured by tools/dev/corpus_run_1201.py by cause (not by mod) and ranks the causes by the number of mods they take out.

usage: classify_runtime_1201.py <results.json> [<results.json> ...] [--md out.md] [--top 25]

Per failed mod one class (first matching rule of CLASSES, over `cause` + `trace`) and a symbol key (the missing member / class / mixin target / registry key,
so that one missing member that blocks ten mods shows as one line with ten mods). Output: counts per class, then per class the symbols ranked by mods.
"""
import sys as _sys; [_s.reconfigure(encoding="utf-8", errors="replace") for _s in (_sys.stdout, _sys.stderr) if hasattr(_s, "reconfigure")]  # Windows cp1252 consoles
import collections, json, re, sys

# (class id, title, regex over cause+trace). First match wins; keep the order from the most specific to the most general.
CLASSES = [
    ("missing-dependency", "required mod not present / language provider", re.compile(r"needs |requires|Missing language|missing language", re.I)),
    ("mixin", "mixin could not be applied (target, @Shadow, injection point, accessor)", re.compile(r"Mixin|mixin|InvalidInjection|InvalidMixin|IllegalClassLoadError|Critical injection|MixinTransformer|@Shadow", re.I)),
    ("verify", "bytecode verification / access (VerifyError, IllegalAccessError, protected access)", re.compile(r"VerifyError|IllegalAccessError|Bad access to protected|IncompatibleClassChange|AbstractMethodError|ClassFormatError|ClassCircularity", re.I)),
    ("missing-member", "missing method or field of Minecraft / NeoForge / a library (NoSuchMethodError, NoSuchFieldError)", re.compile(r"NoSuchMethodError|NoSuchFieldError", re.I)),
    ("missing-class", "missing class (NoClassDefFoundError, ClassNotFoundException)", re.compile(r"NoClassDefFoundError|ClassNotFoundException", re.I)),
    ("registry", "registry / lifecycle timing (frozen registry, unbound holder, duplicate key, wrong phase)", re.compile(r"frozen|Registry|registry|unbound|Duplicate|already registered|Holder|DeferredRegister|RegisterEvent", re.I)),
    ("softlink", "soft-linked stand-in executed (UnsupportedOperation / legacy symbol thrown at run time)", re.compile(r"SoftLink|soft[- ]link|Unresolved|unresolved|not available on Minecraft 1\.21", re.I)),
    ("config", "config / spec handling", re.compile(r"ModConfig|ConfigSpec|config|toml", re.I)),
    ("init", "static initializer / constructor error in the mod", re.compile(r"ExceptionInInitializerError|NullPointer|IllegalState|IllegalArgument|ClassCast|UnsupportedOperation|RuntimeException", re.I)),
]


def symbol_of(text):
    """The most specific key of the cause: a class or member name, normalised to dots, with packages kept."""
    m = re.search(r"(NoSuchMethodError|NoSuchFieldError): '?([^\s']+(?: [^\s']+)?)'?", text)
    if m:
        return m.group(1)[:-5] + " " + re.sub(r"\s+", " ", m.group(2).strip("'"))[:140]
    m = re.search(r"(NoClassDefFoundError|ClassNotFoundException): ([\w./$]+)", text)
    if m:
        return m.group(2).replace("/", ".")
    m = re.search(r"VerifyError[^:]*: (.{0,160})", text)
    if m:
        return m.group(1)
    m = re.search(r"(?:Mixin|mixin)[^:]*: (.{0,160})", text)
    if m:
        return m.group(1)
    m = re.search(r"(?:needs|requires|Missing language) ([^\s,]+)", text)
    if m:
        return m.group(1)
    m = re.search(r"([A-Za-z.]+(?:Exception|Error)): (.{0,120})", text)
    if m:
        return m.group(1).rsplit(".", 1)[-1] + ": " + re.sub(r"\d+", "N", m.group(2))
    return text[:100]


def classify(r):
    text = (r.get("cause", "") + " | " + r.get("trace", ""))
    for cid, title, rx in CLASSES:
        if rx.search(text):
            return cid, symbol_of(text)
    return "other", symbol_of(text)


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    top = int(sys.argv[sys.argv.index("--top") + 1]) if "--top" in sys.argv else 25
    md = sys.argv[sys.argv.index("--md") + 1] if "--md" in sys.argv else None
    args = [a for a in args if a not in (str(top), md)]
    results = {}
    for f in args:
        results.update(json.load(open(f, encoding="utf-8")))
    status = collections.Counter(r["status"] for r in results.values())
    classes = collections.defaultdict(lambda: collections.defaultdict(list))
    for jar, r in results.items():
        if r["status"] in ("fails", "stuck"):
            cid, sym = classify(r)
            classes[cid][sym].append(jar)
    native = status.pop("native", 0)   # a NeoForge 1.21.1 build exists: neither pass nor fail, in no percentage
    lines = ["mods measured: %d (without %d with a native 1.21.1 build); %s" % (len(results) - native, native, ", ".join("%d %s" % (v, k) for k, v in status.most_common())), ""]
    titles = {c[0]: c[1] for c in CLASSES}
    ranked = sorted(classes.items(), key=lambda kv: -sum(len(v) for v in kv[1].values()))
    lines.append("| class | mods | distinct causes | meaning |")
    lines.append("|---|---|---|---|")
    for cid, syms in ranked:
        lines.append("| %s | %d | %d | %s |" % (cid, sum(len(v) for v in syms.values()), len(syms), titles.get(cid, "unclassified")))
    for cid, syms in ranked:
        lines.append("")
        lines.append("### %s (%s)" % (cid, titles.get(cid, "unclassified")))
        for sym, jars in sorted(syms.items(), key=lambda kv: -len(kv[1]))[:top]:
            lines.append("- %d x `%s`: %s" % (len(jars), sym, ", ".join(sorted(j[:40] for j in jars)[:6]) + (" ..." if len(jars) > 6 else "")))
    out = "\n".join(lines)
    print(out)
    if md:
        open(md, "w", encoding="utf-8").write(out + "\n")


if __name__ == "__main__":
    main()
