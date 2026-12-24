#!/usr/bin/env python3
"""Fails when the runtime reads a resource that the SHIPPED runtime jar does not hold.

The shipped runtime is extracted from the bundle and runs in its own class loader; the loader jar's resources (forward tables, legacy name tables, generated
mapping tables) are invisible to it. A table the runtime reads by name must be a resource of the runtime itself (src/main/resources, or copied there by
processResources in build.gradle). A development classpath sees both, so such a defect only shows in a released jar (issue 659: the access rows).

Checks (1) every string literal "legacyconnector/....<tsv|txt|csv|json|png|properties>" in the runtime sources (shim excluded) and (2) a list of the tables whose names
are built at run time. Run after processResources (the check task does): files are looked up in build/resources/main and src/main/resources.
"""
import os
import re
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
RESOURCE_DIRS = [os.path.join(ROOT, 'build', 'resources', 'main'), os.path.join(ROOT, 'src', 'main', 'resources')]
# literal paths produced inside translated mod jars or optional by design
IGNORE = {
    'META-INF/legacyconnector/custom-stats.txt', 'META-INF/legacyconnector/map-decorations.txt', 'META-INF/legacyconnector/milk-fluid.txt',
    'META-INF/legacyconnector/mixin-dropped.txt', 'META-INF/legacyconnector/original-files.tsv', 'META-INF/legacyconnector/provenance.json',
    'legacyconnector/native_items.png', 'META-INF/legacyconnector/loot-serializer-hooks.txt',
}
# names built at run time: SrgNames / NotchNames (1.7.10, 1.12.2, 1.6.4 .. 1.4.7), Vanilla1122, BlockBridge, Frames1192, LegacyGson
DYNAMIC = (
    ['legacyconnector/legacy/%s/notch.txt' % v for v in ('1.4.7', '1.5.2', '1.6.4')]
    + ['legacyconnector/mappings/%s/%s.csv' % (v, f) for v in ('1.4.7', '1.5.2', '1.6.4', '1.7.10', '1.12.2') for f in ('fields', 'methods')]
    + ['legacyconnector/mappings/1.7.10/fallback-fields.csv', 'legacyconnector/mappings/1.7.10/fallback-methods.csv']
    + ['legacyconnector/legacy/%s/fields.txt' % v for v in ('1.4.7', '1.5.2', '1.6.4')]
    + ['legacyconnector/forward-names/%s/%s' % (v, f) for v in ('1.4.7', '1.5.2', '1.6.4')
       for f in ('class-renames.tsv', 'member-heuristic.tsv', 'member-renames.tsv', 'member-manual.tsv')]
)
# tables read by a literal path the regex below also finds; listed so a rename of the pattern cannot silently drop them
FORCED = ['legacyconnector/legacy/1.12.2/fields.txt', 'legacyconnector/legacy/1.7.10/hierarchy.txt',
          'legacyconnector/mappings/1.19.2/srg-mojang.tsv', 'legacyconnector/mappings/1.20.1/srg-mojang.tsv',
          'legacyconnector/access-rows/1.16.5/mc-fields.tsv', 'legacyconnector/access-rows/1.16.5/mc-calls.tsv']


def exists(path):
    return any(os.path.isfile(os.path.join(d, path)) for d in RESOURCE_DIRS)


def main():
    refs = {}
    pat = re.compile(r'"/?((?:legacyconnector|META-INF/legacyconnector)/[A-Za-z0-9_.\-]+(?:/[A-Za-z0-9_.\-]+)*\.(?:tsv|txt|csv|json|png|properties|index))"')
    java = os.path.join(ROOT, 'src', 'main', 'java')
    for base, dirs, files in os.walk(java):
        rel = os.path.relpath(base, java).replace('\\', '/')
        if rel == 'legacyconnector' or rel.startswith('legacyconnector/'):
            dirs[:] = []  # the shim
            continue
        for f in files:
            if not f.endswith('.java'):
                continue
            text = open(os.path.join(base, f), encoding='utf-8', errors='replace').read()
            for m in pat.finditer(text):
                refs.setdefault(m.group(1), f)
    for p in DYNAMIC + FORCED:
        refs.setdefault(p, '(table list)')
    missing = sorted((p, f) for p, f in refs.items() if p not in IGNORE and not exists(p))
    if missing:
        print('The runtime reads resources that the runtime jar does not hold (copy them in build.gradle processResources):')
        for p, f in missing:
            print('  %s  (%s)' % (p, f))
        return 1
    print('check_runtime_resources: ok (%d resources)' % len(refs))
    return 0


if __name__ == '__main__':
    sys.exit(main())
