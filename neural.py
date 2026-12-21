"""python3 neural.py ../corpus  (numpy 2.3.5)"""
import numpy as np,struct,collections, pathlib
exec(open('train.py').read().split('counts=c.')[0])
rng=np.random.default_rng(904)
pair=['to too','your you\'re','their there','then than',"its it's",'know no','hear here',"were we're",'right write','by buy','of off','for four','see sea','new knew','think thing','from form']
ids={w:(i,j) for i,p in enumerate(pair) for j,w in enumerate(p.split())}
N=1024; H=32; M=2*N+len(pair)
def collect(books):
 return [(l,r,*ids[w]) for (l,g,r),w in examples(books) if w in ids]
a=collect(train[:-2]);b=collect(train[-2:]);d=collect(test)
vocab=sorted(w for w,n in collections.Counter(w for l,r,*_ in a for w in (l,r)).most_common(N))
index=dict(zip(vocab,range(N)))
def data(rows):
 return np.array([(index[l],index[r]+N,2*N+i,j) for l,r,i,j in rows if l in index and r in index],dtype=np.int32)
x,val,z=map(data,(a,b,d))
print('train/val/test known',len(x),len(val),len(z),'all',len(a),len(b),len(d),flush=True)
def quant(w,bits):
 u=np.empty_like(w);scale=[]
 for sl in (slice(0,2*N),slice(2*N,None)):
  t=w[sl];s=np.std(t)*(0.65 if bits==2 else 3.5/127)
  if bits==2:u[sl]=np.clip(2*np.floor(t/(2*s))+1,-3,3)
  else:u[sl]=np.clip(np.rint(t/s),-127,127)
  scale.append(s)
 return u,scale
def scores(w,rows):
 l,r,g,y=rows.T
 return (np.maximum(0,w[l]+w[r])*w[g]).sum(1)
def fit(w,epochs,lr,qat=False):
 m=np.zeros_like(w);v=m.copy();it=0
 for epoch in range(epochs):
  rng.shuffle(x)
  for start in range(0,len(x),1024):
   l,r,g,y=x[start:start+1024].T
   q=w
   if qat:
    q,s=quant(w,2);q[:2*N]*=s[0];q[2*N:]*=s[1]
   h=np.maximum(0,q[l]+q[r]);logits=(h*q[g]).sum(1)
   delta=(1/(1+np.exp(-logits))-y)[:,None]
   grad=0*w
   dh=delta*q[g]*(h>0)
   for k,f in [(l,dh),(r,dh),(g,delta*h)]:
    np.add.at(grad,k,f)
   it+=1;m*=.9;m+=.1*grad;v*=.999;v+=.001*grad**2
   w-=lr*np.sqrt(1-.999**it)/(1-.9**it)*m/(np.sqrt(v)+1e-6)
   np.clip(w,-1.6,1.6,out=w)
 return w
base=fit(rng.normal(0,.12,(M,H)).astype('f'),10,.018)
qua=fit(base.copy(),5,.003,True)
for bits,raw in [(8,base),(2,qua)]:
 w,sc=quant(raw,bits);w=w.astype('i4')
 valid=scores(w,val);pred=scores(w,z)
 # Choose broadest validation coverage with at most 0.1% clean changes.
 def metrics(p,rows,t):
  correct=(p>0)==rows[:,3];use=abs(p)>=t
  return (correct&(p!=0)).mean(),(correct&use).mean(),(~correct&use).mean()
 wrong=np.sort(abs(valid[(valid>0)!=val[:,3]]))[::-1]
 t=int(wrong[int(len(val)*.001)])+1
 print(bits,'cut',t,'validation',metrics(valid,val,t),'test',metrics(pred,z,t),flush=True)
 if bits==2:
  packed=np.packbits(np.zeros(8,dtype='u1'))
  codes=((w.ravel()+3)//2).astype('u1')
  packed=sum(codes[i::4]<<(2*i) for i in range(4))
  assert np.array_equal(((packed[:,None]>>np.arange(0,8,2))&3).ravel(),codes)
  print('codes',np.bincount(codes),'bytes',packed.size)
 for out in [pathlib.Path('assets/q.bin') if bits==2 else pathlib.Path('tests/int8.bin')]:
  with out.open('wb') as f:
   f.write(struct.pack('>i',t))
   for word in vocab+pair:
    f.write(struct.pack('>H',len(word))+word.encode())
   f.write(packed.tobytes() if bits==2 else w.astype('i1').tobytes())
 with open('tests/scores%d.txt'%bits,'w') as f:
  for row,p in zip(z[:200],pred):print(*row[:3],p,file=f)
