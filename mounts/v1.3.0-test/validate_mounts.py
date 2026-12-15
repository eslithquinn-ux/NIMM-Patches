#!/usr/bin/env python3
"""Compare ORIGINAL and CANDIDATE against reference archives ordered low to high. Unified wins last."""
import argparse, copy, csv, hashlib, itertools, json, math, re, sys, zipfile
from collections import Counter, defaultdict
from pathlib import Path, PurePosixPath

def strict(raw):
    def pairs(items):
        d = dict(items)
        if len(d) != len(items):
            raise ValueError('duplicate key')
        return d
    def reject(s):
        raise ValueError(s)
    return json.loads(raw.decode('utf-8-sig'), object_pairs_hook=pairs, parse_constant=reject)

def kind(n):
    if n.startswith('data/'):
        return n.split('/')[2] if n.count('/')>2 else ''
    if n.endswith('.geo.json'): return 'models'
    if '/resolvers/' in n: return 'resolvers'
    if '/posers/' in n: return 'posers'
    if '/animations/' in n: return 'animations'
    return 'other'

def index(file, full=False):
    a = dict(name=Path(file).name, paths={}, obj={}, errors=[], raw={}, digests={}, classes=[])
    with zipfile.ZipFile(file) as z:
        for i in z.infolist():
            n = i.filename
            if i.is_dir(): continue
            if n in a['paths'] or n.startswith('/') or '..' in PurePosixPath(n).parts or '\\' in n:
                a['errors'].append((n,'duplicate or unsafe path'))
            a['paths'][n] = (i.file_size, i.CRC)
            if n.endswith('/VaryingModelRepository.class'):
                a['classes']=re.findall(rb'\x01.([\x02-\x7f])([a-z0-9_-]{2,64})(?=\x08)',z.read(i))
            if not full and not (n.endswith('.json') and (re.match(r'data/[^/]+/species(_additions)?/',n) or
                    re.match(r'assets/[^/]+/bedrock/(?:(?:pokemon/)?(models|resolvers|posers|animations|species)/|generic/models/substitute\.)',n))):
                continue
            raw=z.read(i) # Also verifies the entry CRC
            a['digests'][n]=hashlib.sha256(raw).digest()
            if full: a['raw'][n] = raw
            if n.endswith(('.json','.mcmeta')):
                try:
                    v = strict(raw)
                except (ValueError, UnicodeError) as e:
                    a['errors'].append((n,str(e)))
                    if full: continue
                    try: v=json.loads(raw)
                    except (ValueError, UnicodeError): continue
                if kind(n)=='animations' and not full:
                    v=list(v.get('animations',{})) if isinstance(v,dict) else []
                a['obj'][n]=v
    return a

ZERO=(0,0,0)
E=((1,0,0),(0,1,0),(0,0,1))
def add(a,b):return tuple(x+y for x,y in zip(a,b))
def sub(a,b):return tuple(x-y for x,y in zip(a,b))
def dot(a,b):return sum(x*y for x,y in zip(a,b))
def mv(A,x):return tuple(dot(row,x) for row in A)
def transpose(A):return tuple(zip(*A))
def mul(A,B):return tuple(mv(transpose(B),row) for row in A)
def transform(t,p):return add(mv(t[0],p),t[1])
def inverse(t,p):return mv(transpose(t[0]),sub(p,t[1]))
def compose(parent,b):
    # Cobblemon TexturedModel reflects Y, then ModelPart rotates ZYX.
    if not b.get('rotation') or not any(b['rotation']):return parent
    x,y,z=map(math.radians,b['rotation'])
    s,c=math.sin, math.cos
    r=mul(mul(((c(z),s(z),0),(-s(z),c(z),0),(0,0,1)),
              ((c(y),0,s(y)),(0,1,0),(-s(y),0,c(y)))),
              ((1,0,0),(0,c(x),s(x)),(0,-s(x),c(x))))
    p=b.get('pivot',ZERO)
    return mul(parent[0],r),transform(parent,sub(p,mv(r,p)))
def vec(v):
    return isinstance(v,(list,tuple)) and len(v)==3 and all(type(x) in (float,int) and math.isfinite(x) for x in v)
def offset(value):return value.get('offset') if isinstance(value,dict) else value
def seat(k):return k=='middle' or k.lower().startswith(('seat','passenger','rider'))
def geometry(model):
    gs=model.get('minecraft:geometry',[])
    if len(gs)!=1: raise ValueError('geometry count '+str(len(gs)))
    bones=gs[0]['bones']
    B={b['name']:b for b in bones}
    if not B or len(B)!=len(bones):raise ValueError('empty or duplicate bones')
    T={None:(E,ZERO)}
    def visit(name,stack):
        if name in T:return T[name]
        if name in stack:raise ValueError('cycle '+name)
        if name not in B:raise ValueError('missing parent '+name)
        b=B[name]
        if not vec(b.get('pivot',ZERO)) or not vec(b.get('rotation',ZERO)):raise ValueError('bone vectors '+name)
        parent=b.get('parent')
        T[name]=compose(visit(parent,stack|{name}),b) if parent else (E,tuple(-x for x in b.get('pivot',ZERO)))
        return T[name]
    L={}; cubes=[]
    for name,b in B.items():
        t=visit(name,set())
        for k,v in b.get('locators',{}).items():
            if not vec(offset(v)) or (isinstance(v,dict) and not vec(v.get('rotation',ZERO))):raise ValueError('locator vector '+k)
            # Record duplicate names separately, retaining the original definitions.
            L[k]=(name,transform(t,offset(v)))
        for cube in b.get('cubes',[]):
            if not all(vec(cube.get(k,ZERO)) for k in ('rotation','pivot','origin','size')):raise ValueError('cube vector '+name)
            p=cube['origin']; size=cube['size']; f=cube.get('inflate',0)
            # Negative dimensions on inverted shells represent signed extents.
            ct=compose(t,cube)
            center=transform(ct,add(p,[x/2 for x in size]))
            half=tuple(abs(x/2+f) for x in size)
            ext=mv([tuple(map(abs,row)) for row in ct[0]],half)
            cubes.append((name,center,half,ct[0],ext))
    return B,T,L,cubes

def surface(cubes,x,z):
    # Vertical line vs oriented cuboids, in unscaled Bedrock pixels.
    top=-math.inf; part=''
    for name,center,h,r,e in cubes:
        if abs(x-center[0])>e[0]+1e-6 or abs(z-center[2])>e[2]+1e-6: continue
        low,high=-math.inf,math.inf
        for axis,w in zip(transpose(r),h):
            a=dot(axis,sub((x,0,z),center)); d=axis[1]
            if abs(d)<1e-8:
                if abs(a)>w+1e-6:high=-math.inf;break
            else:
                y1,y2=(-w-a)/d,(w-a)/d
                low=max(low,min(y1,y2));high=min(high,max(y1,y2))
        if high>=low-1e-6 and high>top:top=high;part=name
    return top,part

def key(n):return n.split('/')[1]+':'+PurePosixPath(n).stem
def rid(s):return s if ':' in s else 'cobblemon:'+s
def positions(r):return tuple(x.get('locator','?') for x in (r or {}).get('seats',[]))
def label(xs):return ','.join(sorted(set(xs)))
def asps(d):return frozenset(d.get('aspects') or ())
def model_kind(n):
    if n.endswith(('.geo.json','.nimmergeo.json')):return 'models'
    if '/bedrock/species/' in n:return 'resolvers'
    return kind(n)

class Catalog:
    def __init__(self,layers):
        self.layers=layers;self.files={};self.objects={};self.issues=set()
        self.models={};self.posers={};self.variations=defaultdict(list)
        self.species={};self.edits=defaultdict(list);self.forms=defaultdict(list)
        self.needs=defaultdict(set);self.uses=set();self.form_keys=set();self.scales={}
        self.seats={};self.providers=defaultdict(list);self.stats=Counter()
        self.class_strings=set()
        self.animations=set()
        for i,a in enumerate(layers):
            self.class_strings.update(token.decode() for length,token in a['classes'] if length[0]==len(token))
            for n in a['paths']:
                self.files[n]=i
                if n in a['obj']:
                    self.objects[n]=a['obj'][n]
                    self.providers[n].append(i)
                elif n in self.objects:del self.objects[n]
            for n,why in a['errors']: self.warn('parse',n,why)
        # Match resource path precedence first. Registration keys are namespace + file stem.
        regs={}
        for n,v in sorted(self.objects.items()):
            if '/' not in n:continue
            k=model_kind(n); id=key(n)
            if k in ('species','species_additions','models','posers'):
                if (k,id) in regs:self.warn('id_collision',id,regs[k,id]+' and '+n)
                regs[k,id]=n
            if k=='animations':
                self.animations.update(v.get('animations',{}) if isinstance(v,dict) else v)
            if k=='resolvers':
                if not isinstance(v,dict) or not v.get('species') or not isinstance(v.get('variations'),list):
                    self.warn('resolver',n,'not a species variation set');continue
                for j,t in enumerate(v['variations']):
                    self.variations[rid(v['species'])].append((v.get('order',0),n,j,t))
        for (k,id),n in regs.items():
            v=self.objects[n]
            if k=='models':
                self.models[id]=n
                try:
                    b,t,l,c=geometry(v)
                    self.seats[id]={j:p for j,p in l.items() if seat(j)}
                    g=v['minecraft:geometry'][0]
                    if any(g.get('description',{}).get(q,0)<=0 for q in ('texture_width','texture_height')):
                        self.warn('geometry',id,'invalid texture dimensions')
                    if len([j for j in b.values() if not j.get('parent')])!=1:self.warn('geometry',id,'multiple roots')
                    if not c:self.warn('geometry',id,'no cuboids')
                    seen=set()
                    for bone in b.values():
                        if bone.get('parent') and bone['parent'] not in seen:self.warn('geometry',id,'late parent '+bone['parent'])
                        seen.add(bone['name'])
                    if any(x<0 for part in b.values() for cube in part.get('cubes',[]) for x in cube.get('size',())):
                        self.stats['signed_cube_models']+=1
                    dup=Counter(name for bone in b.values() for name in bone.get('locators',{}))
                    if max(dup.values(),default=1)>1:self.warn('duplicate_locator',id,label(j for j in dup if dup[j]>1))
                except (KeyError,ValueError,TypeError,IndexError,RecursionError) as err:self.warn('geometry',id,str(err))
            if k=='posers':self.posers[id]=n
            if k in ('species','species_additions') and not id.startswith('pixelmon:'):
                if k=='species':
                    self.species[id]=v
                    if not v.get('name') or not v.get('primaryType') or not all(isinstance(v.get('baseStats',{}).get(q),int) for q in ('hp','attack','defence','special_attack','special_defence','speed')):self.warn('species',id,'missing core fields')
                else:
                    if not v.get('target'): self.warn('target',n,'missing target');continue
                    id=rid(v['target'].lower())
                    self.edits[id].append((n,v))
                for f in v.get('forms',[]):
                    if not isinstance(f,dict) or not f.get('name'):self.warn('form',id,n);continue
                    self.forms[id].append(f)
                for w in [v]+v.get('forms',[]):
                    if 'riding' not in w:continue
                    r=w['riding']; seats=positions(r)
                    if len(seats)!=len(set(seats)) or '?' in seats:self.warn('seat_list',id,n)
                    if not seats:self.stats['empty_seat_arrays']+=1
                    if 'behaviours' not in r and 'behaviour' in r:self.warn('legacy_riding',id,n)
                    for style in r.get('behaviours',{}).values():
                        if not style.get('key'):self.warn('style',id,n)
                        for val in style.get('stats',{}).values():
                            if isinstance(val,str) and re.fullmatch(r'\d+-\d+',val):
                                a,b=map(int,val.split('-'))
                                if not 0<=a<=b<=100:self.warn('balance_range',id,str(val))
        for s in self.edits.keys()-self.species.keys():self.warn('missing_target',s,'no base in references')
        for s,edits in self.edits.items():
            byfield=defaultdict(list)
            for n,d in edits:
                for k in ('riding','shoulderMountable','baseScale'):
                    if k in d:byfield[k].append((n,d[k]))
            for k,ops in byfield.items():
                if len(ops)>1:
                    equal=all(v==ops[0][1] for n,v in ops)
                    self.warn('parallel_equal' if equal else 'parallel_changes',s,k+' '+label(n for n,v in ops))
        for poser,n in self.posers.items():
            body=json.dumps(self.objects[n],ensure_ascii=False)
            for group,clip in re.findall(r"(?:q|query)\.bedrock\(\s*'([^']+)'\s*,\s*'([^']+)'",body):
                self.stats['animation_refs']+=1
                anim='animation.'+group+'.'+clip
                if anim not in self.animations:self.warn('animation_unverified',poser,anim)
        for s,vs in self.variations.items():
            vs.sort(key=lambda t:t[:3])
            if s not in self.species:self.warn('resolver_no_species',s,'no definition in reference set')
            for order,n,j,t in vs:
                if t.get('condition'):self.stats['conditional_variants']+=1
                m=t.get('model')
                if m and m not in self.models:self.warn('missing_model',m,s)
                p=t.get('poser')
                if p and p not in self.posers:
                    if p.startswith('cobblemon:') and p.split(':')[-1] in self.class_strings:
                        self.stats['likely_builtin_poser_refs']+=1
                    else:self.warn('external_poser',p,'may be code-defined')
                for layer in [t]+t.get('layers',[]):
                    texture=layer.get('texture')
                    if isinstance(texture,dict):textures=texture.get('frames',[])
                    elif isinstance(texture,str):textures=[texture]
                    else:continue
                    for tex in textures:
                        if not isinstance(tex,str) or not tex.endswith('.png') or ':' not in tex:continue
                        self.stats['texture_refs']+=1
                        if 'assets/'+tex.replace(':','/',1) not in self.files:
                            self.warn('missing_texture',s,tex)
        for s,b in self.species.items():self.evaluate(s,b)
        self.stats.update(species=len(self.species),forms=len(self.form_keys),models=len(self.models),
                          resolvers=sum(model_kind(n)=='resolvers' for n in self.objects),posers=len(self.posers),
                          variants=sum(map(len,self.variations.values())),checks=len(self.uses))
    def warn(self,k,s,detail):self.issues.add((k,s,detail))
    def evaluate(self,s,b):
        base=[d['riding'] for n,d in self.edits[s] if 'riding' in d] or [b.get('riding')]
        scale=b.get('baseScale',1)
        scales=[d['baseScale'] for n,d in self.edits[s] if 'baseScale' in d]
        if scales:scale=min(scales)
        forms=self.forms[s];vs=self.variations[s]
        if not vs:self.warn('no_resolver',s,'no available variations')
        for f in [None]+forms:
            if f:
                self.form_keys.add((s,f['name'].lower(),tuple(sorted(asps(f)))))
            a=asps(f or b)
            # A form with an explicit zero-seat array does not inherit the base seats.
            rlist=[f['riding']] if f and f.get('riding') is not None else base
            amt=(f or {}).get('baseScale',scale)
            if type(amt) not in (int,float) or not amt>0:self.warn('scale',s,str(amt));amt=1
            name=f['name'] if f else 'base'
            if not any(positions(r) for r in rlist):self.warn('no_seats',s,name)
            if not vs:continue
            # Probe the exact form and compatible declared variants, avoiding unrelated forms.
            trials={a}
            for order,n,j,w in vs:
                if not w.get('model'):continue
                aa=asps(w)
                if any(asps(other) and asps(other)<=aa and not asps(other)<=a for other in forms):continue
                if not f or a<=aa:trials.add(a|aa)
            models=set()
            for probe in trials:
                for _,n,j,w in reversed(vs):
                    if not w.get('model') or not asps(w)<=probe:continue
                    models.add(w['model'])
                    if not w.get('condition'):break
            if not models:self.warn('no_model_match',s,name)
            for m in models:
                for r in rlist:
                    required=positions(r)
                    self.uses.add((s,name,m,required,amt))
                    self.needs[m].update(required)
                    if not required:continue
                    self.scales[m]=min(amt,self.scales.get(m,amt))
                    if m in self.seats:
                        locs=self.seats[m]
                        for k in set(required)-locs.keys():self.warn('gap',m,k+' '+s+'#'+name)
                        for j,k in enumerate(required):
                            if k not in locs:continue
                            for q in required[:j]:
                                if q not in locs:continue
                                p1,p2=locs[k][1],locs[q][1]
                                d=math.hypot(p1[0]-p2[0],p1[2]-p2[2])*amt/16
                                if d<.6 and abs(p1[1]-p2[1])*amt/16<1.4:
                                    self.warn('close_pair',m,f'{q}/{k} {d:.2f} blocks horizontal')

def require(condition,message):
    if not condition:raise ValueError(message)

def flat_csv(path,columns,rows):
    with open(path,'w',encoding='utf-8-sig',newline='') as f:
        writer=csv.writer(f)
        writer.writerow(columns)
        writer.writerows(rows)

def baseline(lower,old,new):
    require(not old['errors'] and not new['errors'],'Archive structure or JSON errors '+str((old['errors']+new['errors'])[:4]))
    require('pack.mcmeta' in old['obj'] and 'pack.mcmeta' in new['obj'],'missing root pack.mcmeta')
    md=copy.deepcopy(new['obj']['pack.mcmeta'])
    md['pack']['description']=old['obj']['pack.mcmeta']['pack']['description']
    require(md==old['obj']['pack.mcmeta'],'pack format changed')
    ref={p:a for a in lower for p in a['paths']}
    original=old['raw'];updated=new['raw'];dropped=original.keys()-updated.keys()
    for n in dropped:
        require(kind(n) in ('posers','resolvers') and n in ref and ref[n]['digests'].get(n)==old['digests'][n],
                'Removed file lacks identical lower provider: '+n)
    for n in original.keys() & updated.keys():
        require(n=='pack.mcmeta' or original[n]==updated[n],'changed existing member: '+n)
    changes=[]
    for n in sorted(updated.keys()-original.keys()):
        require(n.endswith('.geo.json') and n in ref and n in ref[n]['obj'],'not a known model override: '+n)
        v=ref[n]['obj'][n]
        clone=copy.deepcopy(new['obj'][n])
        oldbones,_,before,_=geometry(v)
        bones,t,after,cubes=geometry(clone)
        require(before.keys()<=after.keys(),'locator disappeared: '+n)
        require(len(after)>len(before),'redundant new model: '+n)
        for k in sorted(after.keys()-before.keys()):
            require(re.fullmatch('middle|seat_[1-9][0-9]*',k),'new non-seat '+k)
            b,pos=after[k]
            raw=bones[b]['locators'].pop(k)
            if not bones[b]['locators'] and 'locators' not in oldbones[b]:del bones[b]['locators']
            changes.append((key(n),k,b,raw,pos,ref[n]['name']))
        require(clone==v,'base model, bone or existing locator changed: '+n)
        require(all(after[k]==point for k,point in before.items()),'locator transform changed: '+n)
    return changes,sorted(dropped)

def probe(obj,k,scale,bone=None,degrees=0):
    v=copy.deepcopy(obj)
    if bone:
        part=next(b for b in v['minecraft:geometry'][0]['bones'] if b['name']==bone)
        part['rotation']=add(part.get('rotation',ZERO),(degrees,0,0))
    _,_,L,cubes=geometry(v)
    x,y,z=L[k][1]
    near=[math.hypot(x-p[0],z-p[2])*scale/16 for q,(b,p) in L.items() if q!=k and re.fullmatch('seat_[0-9]+',q)]
    radius=4.8/scale
    hits=[surface(cubes,x+radius*i/5,z+radius*j/5) for i in range(-5,6) for j in range(-5,6) if i*i+j*j<=25]
    center,part=hits[len(hits)//2]
    bumps=[(h-y)*scale/16 for h,b in hits if .125<(h-y)*scale/16<1.50]
    supported=sum(abs(h-y)*scale/16<=.20 for h,b in hits)
    return (round(min(near),3) if near else '',part,round((y-center)*scale/16,3) if part else 'gap',
            supported,len(bumps),round(max(bumps,default=0),3))

def run(layers,old,new,out,missing):
    out.mkdir(exist_ok=True,parents=True)
    changes,dropped=baseline(layers,old,new)
    cat=Catalog(layers+[new])
    require(not any(a['errors'] for a in layers),'invalid JSON or paths in a reference archive')
    for n in new['obj']:
        if n.endswith('.geo.json'):
            require(cat.models.get(key(n))==n and key(n) in cat.seats,'invalid or shadowed geometry: '+n)
    additions=defaultdict(set)
    scans=[]
    stress={'hydreigon':('body',[37.5,42.5,60,75]),'blastoise_mega':('body',[40,65]),
            'tyrantrum':('torso',[18,30]),'gmax_corviknight':('torso',[25,40])}
    for m,k,b,raw,pos,provider in changes:
        require(k in cat.needs[m],'no matching active seat requirement for '+m+' '+k)
        additions[m].add(k)
        obj=cat.objects[cat.models[m]]
        joint,pitches=stress.get(m.split(':')[1][:-4],(None,[]))
        for angle in [0]+pitches:
            row=probe(obj,k,cat.scales[m],joint,angle)
            scans.append((m,k,b,json.dumps(raw,separators=(',',':')),provider,cat.scales[m],
                          (joint+' '+str(angle)) if angle else 'bind',*row))
    flat_csv(out/'new-seat-probes.csv',['model','locator','bone','local_definition','provider','base_scale',
             'pose_x_degrees','closest_passenger_blocks_xz','center_surface','center_gap_blocks','supported_of_81',
             'possible_intersections_of_81','highest_flag_blocks'],scans)
    if missing:
        with open(missing,encoding='utf-8-sig',newline='') as f: rows=list(csv.DictReader(f))
        for r in rows:
            m=r['model']
            if r['status']=='added estimated seat':
                require(set(r['candidate_locators'].split(','))<=cat.seats.get(m,{}).keys(),'prior CSV seat missing '+m)
        flat_csv(out/'csv-reconciliation.csv',['model','requested','new','required_by_static_probes','still_missing','source_available'],
            [(r['model'],r['candidate_locators'],label(additions.get(r['model'],set())),label(cat.needs.get(r['model'],set())),
              label(cat.needs.get(r['model'],set())-cat.seats.get(r['model'],{}).keys()),r['model'] in cat.models) for r in rows])
    uses=[]; seen=set()
    for s,f,m,req,scale in sorted(cat.uses):
        seen.add((s,f.lower()))
        found=cat.seats.get(m,{})
        status='missing_model' if m not in cat.models else 'no_seats' if not req else 'gap' if set(req)-found.keys() else 'present'
        uses.append((s,f,m,scale,label(req),label(found),label(set(req)-found.keys()),status))
    for s,f in {(s,k) for s,k,a in cat.form_keys}|{(s,'base') for s in cat.species}:
        if (s,f) not in seen:uses.append((s,f,'','','','','','unresolved'))
    flat_csv(out/'coverage.csv',['species','form','model','scale','needs','seen','missing','result'],sorted(uses))
    overlaps=[]
    for n,providers in sorted(cat.providers.items()):
        if len(providers)<2 and n not in dropped:continue
        prov=[cat.layers[i] for i in providers]
        overlaps.append((n,' < '.join(a['name'] for a in prov),prov[-1]['name'],
            'removed identical copy' if n in dropped else 'identical' if len({a['digests'][n] for a in prov})==1 else 'override'))
    flat_csv(out/'priority.csv',['path','low_to_high','winner','comparison'],overlaps)
    flat_csv(out/'review.csv',['finding','subject','details'],sorted(cat.issues))
    # Bind-pose heuristic for all usable seats. Does not simulate animations or MoLang.
    checked=set();flags=[]
    for s,f,m,req,scale in sorted(cat.uses):
        if m not in cat.seats:continue
        for k in req:
            if k not in cat.seats[m] or (m,k,scale) in checked:continue
            checked.add((m,k,scale))
            name,point=cat.seats[m][k]
            if m not in cat.models:continue
            _,_,_,cubes=geometry(cat.objects[cat.models[m]])
            x,y,z=point
            ds=[(surface(cubes,x+i*4/scale,z+j*4/scale)[0]-y)*scale/16 for i,j in [(0,0),(1,0),(-1,0),(0,1),(0,-1)]]
            if max(ds)<-.25 or any(.20<h<1.5 for h in ds):
                flags.append((m,k,scale,'low support' if max(ds)<-.25 else 'possible intrusion'))
    flat_csv(out/'bind-review.csv',['model','locator','scale','rough_flag'],flags)
    old_seats=sum(seat(k) for n,v in old['obj'].items() if n.endswith('.geo.json')
                  for g in v['minecraft:geometry'] for b in g['bones'] for k in b.get('locators',{}))
    summary=dict(cat.stats,archive_entries=len(new['paths']),parsed_pack_json=len(new['obj']),
        unchanged_files=len(old['raw'])-len(dropped)-1,original_model_files=sum(n.endswith('.geo.json') for n in old['obj']),
        original_seat_like_locators=old_seats,removed_identical=len(dropped),new_seats=len(changes),new_models=len(additions),
        bind_probes=len(checked),bind_flags=len(flags),issues=Counter(k for k,s,d in cat.issues),
        priority=[a['name'] for a in cat.layers])
    (out/'results.json').write_text(json.dumps(summary,indent=2,sort_keys=True)+'\n')
    print('Archive, JSON and preservation checks passed. Added',len(changes),'locators in',len(additions),'models.')
    print('Review',out,'for static coverage, load order and open findings. No game runtime tested.')
    return cat

if __name__=='__main__':
    cli=argparse.ArgumentParser(description=__doc__)
    cli.add_argument('original',type=Path)
    cli.add_argument('candidate',type=Path)
    cli.add_argument('references',nargs='+',type=Path,help='JARs and ZIPs, lowest priority first')
    cli.add_argument('--csv',type=Path,help='original missing-seat CSV')
    cli.add_argument('--out',type=Path,default=Path('mount-validation'))
    args=cli.parse_args()
    refs=[index(p) for p in args.references]
    old,new=index(args.original,True),index(args.candidate,True)
    result=run(refs,old,new,args.out,args.csv)
    if any(k=='gap' for k,s,d in result.issues):
        sys.exit('Unresolved locator gaps in the supplied reference profile. See review.csv.')
