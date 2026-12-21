import numpy as np, pathlib as P, re, collections, random, json, urllib.request,sys
root=P.Path(sys.argv[1]); root.mkdir(exist_ok=True)
random.seed(402)
def get(path,url):
 if not path.exists():
  path.parent.mkdir(parents=True,exist_ok=True)
  urllib.request.urlretrieve(url,path)
 return path.read_text(encoding='utf-8-sig')
def words(s):return re.findall("[a-z]+(?:'[a-z]+)?",s.lower().replace('’',"'"))
train=[];val=[];test=[]
for f in ['self-dialogs.json','woz-dialogs.json']:
 docs=json.loads(get(root/f,'https://raw.githubusercontent.com/google-research-datasets/Taskmaster/master/TM-1-2019/'+f))
 random.shuffle(docs)
 for i,d in enumerate(docs):
  part=(val if i%10==0 else test if i%10==1 else train)
  for u in d['utterances']:
   t=words(u['text'])
   if 4<=len(t)<=32:part.append(t)
seen=set(' '.join(s) for s in train)
def clean(data):
 out=[]
 for t in data:
  k=' '.join(t)
  if k not in seen:out.append(t);seen.add(k)
 random.shuffle(out)
 return out
val=clean(val);test=clean(test)
print('turns',len(train),len(val),len(test),flush=True)
freq=collections.Counter(w for row in train for w in row)
for n in [1342,1661,76,11,1260,1400,158,120,74,345,514,768,36,174]:
 s=get(root/'corpus'/f'{n}.txt',f'https://www.gutenberg.org/cache/epub/{n}/pg{n}.txt')
 s=re.split(r'\*\*\* START OF .*?\*\*\*',s)[-1].split('*** END OF')[0]
 for t in re.split('[.!?;]',s):
  row=words(t)
  if 4<=len(row)<=32:
   train.append(row);freq.update(row)
N=15625
v=[w for w,c in freq.most_common() if len(w)<=20][:N]
assert len(v)==N
idx={w:i for i,w in enumerate(v)}
xy={c:(x+off,y) for y,(off,row) in enumerate([(0,'qwertyuiop'),(.35,'asdfghjkl'),(.85,'zxcvbnm')]) for x,c in enumerate(row)}
def trace(w):
 p=np.array([xy[c] for c in w if c in xy])
 t=np.r_[0,np.cumsum(np.linalg.norm(np.diff(p,axis=0),axis=1))]
 return np.array([np.interp(np.linspace(0,t[-1],12),t,d) for d in p.T]).ravel()
paths=np.array([trace(w) for w in v],dtype='f')
norm=(paths**2).sum(1)
nbr=np.full((N,10),-1,dtype='i4')
eligible=np.array([len(w)>=3 and w.isalpha() for w in v])
for i in range(0,N,128):
 d=(norm[i:i+128,None]+norm-2*paths[i:i+128]@paths.T)/12
 d[:,~eligible]=1e6
 for j,row in enumerate(d,i):
  if not eligible[j]:continue
  row[j]=1e6
  opts=np.argpartition(row,10)[:10]
  for k,l in enumerate(opts[np.argsort(row[opts])]):
   if row[l]<3.6:nbr[j,k]=l
# Keep high-frequency alternatives as well as geometric neighbors.
for j in range(N):
 if not eligible[j]:continue
 opts=nbr[j][nbr[j]>=0]
 if len(opts):
  dist=((paths[opts]-paths[j])**2).sum(1)/12
  preferred=opts[np.argsort(dist-.055*np.log([1+freq[v[k]] for k in opts]))]
  take=list(dict.fromkeys([*opts[:4],*preferred,*opts]))[:8]
  nbr[j,:]=-1;nbr[j,:len(take)]=take
# Independent perturbed-gesture decoder. Neither uses nor limits search to model neighbor lists.
rng=np.random.default_rng(513)
prior=.055*np.log1p([freq[w] for w in v])
def decode(w):
 t=np.arange(12)
 # variable speed, correlated drift, global offset, local jitter
 u=np.sort(np.clip(t+rng.normal(0,.45,12),0,11));u[0]=0;u[-1]=11
 path=paths[idx[w]].reshape(2,12)
 drift=rng.normal(0,.37,(2,4))
 noisy=np.stack([np.interp(u,t,x)+np.interp(t,[0,4,7,11],d) for x,d in zip(path,drift)])
 noisy+=rng.normal(0,.23,(2,1))+rng.normal(0,.10,(2,12))
 cost=(norm-2*paths@noisy.ravel().astype('f'))/12-prior
 cost[~eligible]=1e6
 return v[np.argmin(cost)]
set_old={line.split(chr(9))[0][:-1] for part in ("val","test") for line in open(part+".tsv")}
for name,rows in [('validation',val),('noisy',test)]:
 with open(name+'.tsv','w') as f:
  count=0
  for row in rows[4000:]:
   if ' '.join(row) in set_old:continue
   options=[j for j,w in enumerate(row) if w in idx and eligible[idx[w]]]
   if not options:continue
   j=random.choice(options);bad=row.copy();bad[j]=decode(row[j])
   if bad[j]==row[j]:continue
   print(' '.join(row)+'.',' '.join(bad)+'.',sep='\t',file=f)
   count+=1
   if count==3500:break
  print(name,count,flush=True)
