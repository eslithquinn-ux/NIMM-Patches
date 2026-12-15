"""Reproduce the v1.3.1 ZIP and audit from the uploaded v1.3.0 test pack and reference stack."""
import argparse
import copy
import hashlib
import json
from pathlib import Path
import re
import sys
import tempfile
import zipfile
from collections import defaultdict, Counter

PREV = Path(__file__).resolve().parents[1] / 'v1.3.0-test'
sys.path.insert(0, str(PREV))
from validate_mounts import Catalog, flat_csv, geometry, index, key, kind, model_kind, require, strict

NAME = 'Nimmerland-Mounts-Unified-v1.3.1.zip'
BASE_HASH = '27b4b6176124e648c82988187f44d4a721258f7458c2ff3aca919b88bb8b9a88'
CRE_HASH = '1d568ae3ec89304996a4682d22eb5f68322dd7db0fa1911eccaf74cb2fda05de'
DUPES = {'dewgong','flygon','drifblim','serperior','noivern','luxray','wailord'}
LUX = 'data/horretsextendedmega/species_additions/generation4/luxray'
# Keep the Mega path to shadow the original Mega form even on loaders ignoring filters.
BLOCKED = {'data/cobblemon/species_additions/luxray.json', LUX+'.json'}
FILTERS = [
    {'namespace': '^cobblemon$', 'path': r'^species_additions/luxray\.json$'},
    {'namespace': '^horretsextendedmega$', 'path': r'^species_additions/generation4/luxray\.json$'}
]


def encode(value):
    return (json.dumps(value, ensure_ascii=False, indent=2, allow_nan=False)+'\n').encode()


def additions(package):
    result = defaultdict(list)
    for path, obj in package['obj'].items():
        if kind(path) == 'species_additions':
            result[obj['target']].append((path, obj))
    return result


def fields(entries):
    combined = {}
    for path, obj in entries:
        for field, value in obj.items():
            require(field not in combined or combined[field] == value, 'Conflicting '+field+' for '+path)
            combined[field] = value
    return combined


def filtered(layers):
    # Minecraft 1.21.1 checks namespace and path independently. Check the cross product too.
    matched = set()
    result = []
    for layer in layers:
        drop = set()
        for path in layer['paths']:
            if not path.startswith('data/') or path.count('/') < 2:
                continue
            _, namespace, inner = path.split('/', 2)
            if (any(re.search(r['namespace'],namespace) for r in FILTERS)
                    and any(re.search(r['path'],inner) for r in FILTERS)):
                drop.add(path)
        matched.update(drop)
        slim = dict(layer)
        for k in ('paths','obj','digests'):
            slim[k] = {n:v for n,v in layer[k].items() if n not in drop}
        result.append(slim)
    require(matched == BLOCKED, 'Unexpected lower Luxray files '+repr(matched))
    return result


def consolidate(old, files, lower):
    groups = additions(old)
    duplicates = {s.split(':')[1] for s,g in groups.items() if len(g)>1}
    require(duplicates == DUPES, 'Unexpected repeated targets')
    lower_paths = set().union(*(a['obj'] for a in lower))
    for target, entries in groups.items():
        if len(entries) == 1:
            continue
        paths = {path for path,_ in entries}
        # Preserve override identity. Wailord has no matching resource below.
        keep = paths & lower_paths
        if target == 'cobblemon:wailord':
            require(not keep, 'A Wailord path needs priority review')
            keep = {n for n in paths if n.startswith('data/nimmerland/')}
        require(len(keep) == 1, 'Check lower providers for '+target)
        for path in paths:
            del files[path]
        files[keep.pop()] = encode(fields(entries))


def locator(model, name):
    hits = [(b['name'],b['locators'][name]) for b in model['minecraft:geometry'][0]['bones']
            if name in b.get('locators',{})]
    require(len(hits) <= 1, 'Ambiguous locator '+name)
    return hits[0] if hits else None


def plan(before, layers):
    inherited = defaultdict(set)
    for species, form, model, needs, scale in before.uses:
        if needs == ('middle',):
            inherited[species].add(model)
    providers = {key(n):(a,n) for a in layers for n in a['obj'] if model_kind(n)=='models'}
    reroute, report = {}, []
    for species, models in sorted(inherited.items()):
        path = 'data/cobblemon/species_additions/'+species.split(':')[1]+'.json'
        cre = layers[4]['obj'].get(path)
        if not cre or cre.get('riding',{}).get('seats') != [{'locator':'middle'}]:
            continue
        require(cre['target'] == species and before.objects[path] == cre, 'CRE shadowed for '+species)
        risk, unsafe = [], []
        for model in sorted(models):
            src = providers.get(model)
            if src:
                upstream = src[0]['obj'][src[1]]
                names = geometry(upstream)[2]
                if 'middle' not in names and 'seat_1' in names:
                    risk.append(model)
            if model not in before.models:
                unsafe.append(model)
                continue
            obj = before.objects[before.models[model]]
            if not locator(obj,'middle') or locator(obj,'middle') != locator(obj,'seat_1'):
                unsafe.append(model)
        if not risk:
            continue
        prior = layers[1]['obj'].get(path,{}).get('riding',{}).get('seats')
        reason = 'Mega Showdown seat_1 replaced by CRE' if prior == [{'locator':'seat_1'}] else 'Model lacks explicit middle below Unified'
        if not unsafe:
            require(set(cre) == {'target','riding'}, 'Unexpected CRE fields')
            require(len([v for n,v in before.edits[species] if 'riding' in v]) == 1, 'Other riding rule '+species)
            reroute[species] = path
        report.append((species,'unchanged' if unsafe else 'seat_1',reason,','.join(risk),','.join(unsafe)))
    return reroute, report


def verify(old, new, layers, lower, before, changes):
    require(not new['errors'], str(new['errors'][:3]))
    require(len(set(n.casefold() for n in new['paths'])) == len(new['paths']), 'Duplicate path')
    original, final = additions(old), additions(new)
    require(set(final) == set(original) | set(changes), 'Unexpected target change')
    require(all(len(g)==1 for g in final.values()), 'Repeated species target')
    require(not (set(original) & set(changes)), 'Override collision')
    for s, g in original.items():
        require(fields(g) == fields(final[s]), 'Changed species data '+s)
    for s, path in changes.items():
        v = copy.deepcopy(new['obj'][path])
        require(v['riding']['seats']==[{'locator':'seat_1'}], 'Seat count or definition '+s)
        v['riding']['seats'][0]['locator']='middle'
        require(v==layers[4]['obj'][path], 'Changed CRE stats or fields '+s)
    for package in (old,new):
        for k in ('models','resolvers','species','species_additions'):
            ids = [key(n) for n in package['obj'] if kind(n)==k]
            require(len(ids)==len(set(ids)), 'Duplicate '+k+' key')
    def untouched(package):
        return {p:b for p,b in package['raw'].items() if kind(p)!='species_additions'
                and p not in {'pack.mcmeta','README.txt','NIMMERLAND-MOUNTS-REPORT.txt'}}
    require(untouched(old)==untouched(new),'Modified assets or unrelated files')
    meta = new['obj']['pack.mcmeta']
    require(meta['filter']['block']==FILTERS and meta['pack']['pack_format']==48,'Pack metadata')
    after = Catalog(lower+[new])
    require(len(final)==171 and len(new['paths'])==859,'Unexpected pack contents')
    require(sum(n.endswith('.geo.json') for n in new['paths'])==680,'Missing geometry')
    require(before.seats==after.seats and before.models==after.models,'Changed geometry or seats')
    require(before.species==after.species and before.form_keys==after.form_keys,'Species or form drift')
    # Compare every riding definition, passenger count, form, scale and transformed rider point.
    expected=set()
    for s,form,m,req,scale in before.uses:
        new_req=('seat_1',) if s in changes and req==('middle',) else req
        expected.add((s,form,m,new_req,scale))
        if new_req!=req:
            require(before.seats[m]['middle']==after.seats[m]['seat_1'],'Moved seat '+m)
    require(after.uses==expected, 'Changed form or riding coverage')
    require(not any(k in ('gap','id_collision','seat_list','parse') for k,s,t in after.issues),'Invalid mount entry')
    require(not (after.issues-before.issues), 'New findings '+str(sorted(after.issues-before.issues)[:3]))
    require('cobblemon:luxray' in final,'Luxray missing')
    require(len(after.edits['cobblemon:luxray'])==1,'Luxray priority')
    for s in changes:
        require(all('middle' not in r for sp,f,m,r,a in after.uses if sp==s),'Unconverted '+s)
    with zipfile.ZipFile(PREV/'Nimmerland-Lunala-Seat-Test.zip') as test:
        n = changes['cobblemon:lunala']
        require(new['raw'][n]==test.read(n),'Lunala differs from standalone test')
    return after


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('references',nargs=7,type=Path,help='Archives in README order')
    parser.add_argument('--original',type=Path,default=PREV/'Nimmerland-Mounts-Unified-v1.3.0-test.zip')
    parser.add_argument('--out',type=Path,required=True)
    opt = parser.parse_args()
    require(hashlib.sha256(opt.original.read_bytes()).hexdigest()==BASE_HASH,'Unexpected v1.3.0 build')
    require(hashlib.sha256(opt.references[4].read_bytes()).hexdigest()==CRE_HASH,'Unexpected CRE build')
    layers=[index(p) for p in opt.references]
    old=index(opt.original,True)
    require(not any(a['errors'] for a in layers+[old]), 'Invalid inputs')
    before=Catalog(layers+[old])
    changes,report=plan(before,layers)
    require(len(changes)==34 and len(report)==48, 'Reference profile changed. Review mappings before proceeding.')
    print('Redirects',len(changes),'Reviewed',len(report),flush=True)
    lower=filtered(layers)
    files=old['raw'].copy()
    consolidate(old,files,lower)
    with zipfile.ZipFile(opt.references[4]) as source:
        for s,path in changes.items():
            raw=source.read(path)
            require(path not in files and raw.count(b'"middle"')==1, 'Unexpected input '+path)
            files[path]=raw.replace(b'"middle"',b'"seat_1"')
    meta=copy.deepcopy(old['obj']['pack.mcmeta'])
    meta['pack']['description']='Nimmerland Mounts Unified v1.3.1 | Cobblemon 1.8.4'
    meta['filter']={'block':FILTERS}
    files['pack.mcmeta']=encode(meta)
    files['README.txt']=(
        'Nimmerland Mounts Unified v1.3.1 | Minecraft 1.21.1 | NeoForge | Cobblemon 1.8.4\n'
        'Replace previous Unified packs and remove the standalone Lunala test. Keep CRE v0.0.5 V2 and Nimm Resources v1.10-test.\n'
        'Load this ZIP at higher priority in Paxi datapacks and on each client in Paxi resourcepacks. Restart and remount.\n'
        'Validated against reference files only. Test before live use.\n\n'
        'This update preserves the existing style-based speed ranges, stamina, acceleration, sounds, passenger counts and shoulder settings.\n'
        'SPEED_CHANGES.csv records the older speed tuning. Its multipliers apply to speed stats, which cap at 100. Actual travel speed can differ.\n'
        'Koraidon and Miraidon now use the same seat lookup correction as Lunala. No speed changes were made in v1.3.1.\n').encode()
    files['NIMMERLAND-MOUNTS-REPORT.txt']=(
        'Nimmerland Mounts Unified v1.3.1\n'
        f'{len(changes)} CRE seat bindings use the existing equivalent seat_1. No geometry changes.\n'
        'Merged base, form and shoulder data for seven repeated targets. See the accompanying audit for exceptions.\n\n'
        'Historical notes for earlier builds\n').encode()+old['raw']['NIMMERLAND-MOUNTS-REPORT.txt']
    opt.out.mkdir(exist_ok=True,parents=True)
    dest=opt.out/NAME
    require(not dest.exists(), 'Choose a new output directory')
    with tempfile.TemporaryDirectory(dir=opt.out) as tmp:
        candidate=Path(tmp)/NAME
        with zipfile.ZipFile(candidate,'x') as z:
            for n,raw in sorted(files.items()):
                entry=zipfile.ZipInfo(n,(2026,1,1,0,0,0))
                entry.external_attr=0o100644<<16
                z.writestr(entry,raw,compress_type=zipfile.ZIP_DEFLATED,compresslevel=9)
        new=index(candidate,True)
        after=verify(old,new,layers,lower,before,changes)
        candidate.rename(dest)
    flat_csv(opt.out/'seat-audit.csv',['species','binding','finding','models_at_risk','models_blocking_species_wide_change'],report)
    digest=hashlib.sha256(dest.read_bytes()).hexdigest()
    (opt.out/'SHA256SUMS.txt').write_text(digest+'  '+NAME+'\n')
    print(digest, len(files),'members',len(additions(new)),'unique additions', len(after.uses),'checks')
    print('Skipped',sorted(r[0] for r in report if r[1]=='unchanged'))
    print('Review',dict(Counter(k for k,s,d in after.issues)))


if __name__=='__main__':
    main()
