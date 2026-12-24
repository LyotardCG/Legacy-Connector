"""Server baseline of the Forge 1.20.1 port: same mods, configs and seed on a new world, results as JSON to compare between branches.

usage: py -3 tools/forge/baseline.py run <out.json>        copies run/{mods,config,eula.txt} to run-baseline/, runs runServerSubTest, summarises
       py -3 tools/forge/baseline.py compare <old> <new>   exit 1 when something got worse
       py -3 tools/forge/baseline.py --selftest
"""
import json, pathlib, re, shutil, subprocess, sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
DIR = ROOT / 'run-baseline'
LINE = re.compile(r'^\[[^\]]+\] \[(.*?)/(INFO|WARN|ERROR|FATAL)\] \[([^\]]*)\]: (.*)')
CONTENT = re.compile(r'^\s+(\S+)\s+(\d+) items\s+(\d+) blocks\s+(\d+) entities\s+(\d+) eggs')


# (what, pattern over the self test lines, +1 when more is better / -1 when less is)
METRICS = [('blockstates translated', r'blockstates: (\d+) translated', 1), ('items placed', r'item placement: (\d+) of', 1),
           ('dimensions generated', r'DIMENSION SELF TEST: (\d+) of', 1), ('blocks with problems', r'BLOCK SELF TEST: .* (\d+) with problems', -1),
           ('items with problems', r'ITEM SELF TEST: (\d+) items', -1), ('tooltips failing', r'TOOLTIP SELF TEST: .* (\d+) failing', -1),
           ('entities failed', r'ENTITY SELF TEST: .* (\d+) failed', -1), ('entities not spawned', r'ENTITY SELF TEST: .* (\d+) not spawned', -1)]


def metric(result, pattern):
    return next((int(m[1]) for m in (re.search(pattern, t) for t in result['selftests']) if m), None)


def norm(text):
    """The message without what changes from run to run (ids, coordinates, times)."""
    return re.sub(r'\d+', '#', re.sub(r'@[0-9a-f]{5,}|0x[0-9a-f]+', '@', text))[:240]


def summarise(text, exit_code=0):
    content, errors, warns, selftests = {}, {}, {}, []
    for line in text.splitlines():
        c = CONTENT.match(line)
        if c:
            content[c[1]] = dict(zip(('items', 'blocks', 'entities', 'eggs'), map(int, c.groups()[1:])))
        m = LINE.match(line)
        if not m:
            continue
        if m[2] != 'INFO':
            into = warns if m[2] == 'WARN' else errors
            key = f'[{m[3]}] {norm(m[4])}'
            into[key] = into.get(key, 0) + 1
        if re.search(r'self[- ]?test|placement: \d+|blockstates: \d+|injectors applied|problems \(|failed to load', m[4], re.I):
            selftests.append(m[4])
    return {'started': 'Done (' in text, 'stopped': 'Test autostop after' in text, 'exit': exit_code,
            'content': content, 'errors': errors, 'warnings': warns, 'selftests': selftests}


def worse(old, new):
    out = [f'{k}: {old[k]} -> {new[k]}' for k in ('started', 'stopped') if old[k] and not new[k]]
    if new['exit'] and not old['exit']:
        out.append(f"exit: {old['exit']} -> {new['exit']}")
    for mod, counts in old['content'].items():
        for kind, n in counts.items():
            now = new['content'].get(mod, {}).get(kind, 0)
            if now < n:
                out.append(f'{mod} {kind}: {n} -> {now}')
    for what, pattern, sign in METRICS:
        a, b = metric(old, pattern), metric(new, pattern)
        if a is not None and (b is None or (b - a) * sign < 0):
            out.append(f'{what}: {a} -> {b}')
    return out + [f'new error x{n}: {e}' for e, n in new['errors'].items() if e not in old['errors']]


def run(out):
    DIR.mkdir(exist_ok=True)
    for name in ('world', 'mods', 'config', 'logs', 'crash-reports'):
        shutil.rmtree(DIR / name, ignore_errors=True)
    for name in ('mods', 'config'):
        shutil.copytree(ROOT / 'run' / name, DIR / name)
    shutil.copy(ROOT / 'run/eula.txt', DIR / 'eula.txt')
    (DIR / 'server.properties').write_text('level-seed=20261223\nlevel-name=world\nserver-ip=127.0.0.1\nserver-port=25599\nview-distance=6\nmax-tick-time=-1\n')
    code = subprocess.run([str(ROOT / 'gradlew.bat'), 'runServerSubTest', '-PsubTestDir=run-baseline', '-PserverHeap=6G', '--console=plain'],
                          cwd=ROOT, stdin=subprocess.DEVNULL).returncode
    log = DIR / 'logs/latest.log'
    result = summarise(log.read_text(encoding='utf-8', errors='replace') if log.exists() else '', code)
    pathlib.Path(out).write_text(json.dumps(result, indent=1, ensure_ascii=False), encoding='utf-8')
    print({k: len(v) if hasattr(v, '__len__') else v for k, v in result.items()})


def selftest():
    a = summarise('[1] [Server thread/INFO] [x/]: Done (3s)\n  foo   2 items   1 blocks    0 entities    0 eggs\n[1] [a/ERROR] [x/]: bad 12')
    b = summarise('[1] [a/ERROR] [x/]: bad 99\n[1] [a/ERROR] [x/]: other\n  foo   1 items   1 blocks    0 entities    0 eggs')
    assert worse(a, a) == [] and worse(a, b) == ['started: True -> False', 'foo items: 2 -> 1', 'new error x1: [x/] other'], worse(a, b)
    c, d = ({**a, 'selftests': [f'ENTITY SELF TEST: 5 alive, 0 removed, {n} failed, 2 not spawned of 9 types']} for n in (0, 3))
    assert worse(d, c) == [] and worse(c, d) == ['entities failed: 0 -> 3'], worse(c, d)
    print('ok')


if __name__ == '__main__':
    if sys.argv[1:] == ['--selftest']:
        selftest()
    elif sys.argv[1:2] == ['run'] and len(sys.argv) == 3:
        run(pathlib.Path(sys.argv[2]).resolve())
    elif sys.argv[1:2] == ['compare'] and len(sys.argv) == 4:
        found = worse(*(json.loads(pathlib.Path(p).read_text(encoding='utf-8')) for p in sys.argv[2:4]))
        print('\n'.join(found) or 'nothing worse')
        sys.exit(bool(found))
    else:
        sys.exit(__doc__)
