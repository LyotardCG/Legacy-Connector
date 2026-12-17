import sys, re
rows=[l.rstrip('\n').split('\t') for l in open(sys.argv[1]) if l.strip()]
bound={r[2]+'.'+r[3]+r[4] for r in rows if r[0]=='SITE'}
seen=set(); total=0; missing={}; native={}
for r in rows:
    site=re.sub(r'@\d+$','',r[1]); name=r[2]+'.'+r[3]+r[4]
    if (site,name) in seen: continue
    seen.add((site,name)); total+=1
    if name in bound: continue
    if r[0]=='NATIVE': native.setdefault(site,[]).append(name)
    else: missing.setdefault(site,[]).append(name)
print('hooks',total,'replayed methods',len(bound),'no-equivalent places',len(missing),'native places',len(native), 'no-equivalent hooks', sum(len(v) for v in missing.values()))
if len(sys.argv)>2:
    for k in sorted(missing): print('  ',k, missing[k])
