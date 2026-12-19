"""Puts back the Forge 1.20.1 form of lines a merge reverted to the upstream (NeoForge) form.

A line that fails to compile, that upstream did not change (same text in the merge base and in the upstream tip), and that the last
compiling port commit had replaced one-for-one, is taken from that commit. Lines upstream changed are left for a hand edit.

  py -3 tools/forge/restore_ported.py <javac-output> <base-ref> <upstream-ref> <port-ref>
"""
import difflib
import os
import re
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ERR = re.compile(r'^(.*?\.java):(\d+): error:')


def show(ref, rel):
    r = subprocess.run(['git', 'show', f'{ref}:{rel}'], cwd=ROOT, capture_output=True, text=True, encoding='utf-8')
    return r.stdout.splitlines() if r.returncode == 0 else None


def port_line(base, port, i):
    """The port's one-for-one replacement of base line i, or None."""
    for tag, a1, a2, b1, b2 in difflib.SequenceMatcher(None, base, port, autojunk=False).get_opcodes():
        if a1 <= i < a2:
            if tag == 'replace' and a2 - a1 == b2 - b1:
                return port[b1 + i - a1]
            return None
    return None


def main(errfile, base_ref, up_ref, port_ref):
    lines = {}
    for line in open(errfile, encoding='utf-8', errors='replace'):
        m = ERR.match(line.strip())
        if m:
            lines.setdefault(os.path.normpath(m.group(1)), set()).add(int(m.group(2)))
    fixed = 0
    for path, nums in lines.items():
        rel = os.path.relpath(path, ROOT).replace(os.sep, '/')
        base, up, port = show(base_ref, rel), show(up_ref, rel), show(port_ref, rel)
        if not base or not up or not port:
            continue
        up_set = set(up)
        text = open(path, encoding='utf-8').read().split('\n')
        changed = False
        for n in sorted(nums):
            cur = text[n - 1]
            if cur not in up_set:
                continue
            hits = [i for i, b in enumerate(base) if b == cur]
            if len(hits) != 1:
                continue
            new = port_line(base, port, hits[0])
            if new is not None and new != cur:
                text[n - 1] = new
                changed = True
                fixed += 1
                print(f'{rel}:{n}')
        if changed:
            with open(path, 'w', encoding='utf-8', newline='\n') as f:
                f.write('\n'.join(text))
    print(f'{fixed} lines restored')


if __name__ == '__main__':
    main(*sys.argv[1:5])
