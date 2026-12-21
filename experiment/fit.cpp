#include <bits/stdc++.h>
using namespace std;
const int N=7812,D=128;
alignas(64) float w[N][512],q[N][512];
float cutoff=0,skip=0,shrink=0;
float quant(float x){if(fabs(x)<cutoff)return 0;return (x<0?-1.f:1.f)*(fabs(x)>.18f?.27f:.09f);}
void adjust(int id,int offset,const float* grad,float rate,bool qat){
 if(id<0)return;
 for(int k=0;k<D;k++){
  float &x=w[id][offset+k];
  x=min(.36f,max(-.36f,x+grad[k]*rate));
  q[id][offset+k]=qat?quant(x):x;
 }
}
int main(int argc,char**argv){
 if(argc!=5)return 1;
 skip=stof(argv[1]); shrink=stof(argv[2]);cutoff=stof(argv[3]);
 mt19937 rng(412);
 normal_distribution<float> init(0,.065);
 for(auto &row:w)for(float&x:row)x=init(rng);
 memcpy(q,w,sizeof w);
 ifstream words("vocab.txt"),data("rows.txt");
 vector<vector<int>> nb(N),rows;
 vector<string> names(N);
 for(int i=0;i<N;i++){
  words>>names[i];for(int k=0,j;k<4;k++){words>>j;if(j>=0){nb[i].push_back(j);nb[j].push_back(i);}}
 }
 for(auto& a:nb){sort(a.begin(),a.end());a.erase(unique(a.begin(),a.end()),a.end());}
 string line;
 while(getline(data,line)){istringstream r(line);vector<int> a;int j;while(r>>j)a.push_back(j);rows.push_back(a);}
 for(int epoch=0;epoch<5;epoch++){
  shuffle(rows.begin(),rows.end(),rng);bool qat=epoch>=3;
  if(epoch>0 && shrink>0)for(int i=0;i<N;i++)for(int k=0;k<512;k++){
    w[i][k]*=1-shrink;
    q[i][k]=qat?quant(w[i][k]):w[i][k];
  }
  if(epoch==3)for(int i=0;i<N;i++)for(int k=0;k<512;k++)q[i][k]=quant(w[i][k]);
  float lr=vector<float>{.035,.024,.014,.006,.003}[epoch];long cnt=0,good=0;
  for(auto &row:rows){
   int n=row.size();
   float state[32][256]={};
   for(int dir=0;dir<2;dir++){
    int step=dir?-1:1,o=dir*D;
    for(int t=1;t<n;t++){
     int j=dir?n-1-t:t,a=row[j-step];
     for(int k=o;k<o+D;k++)state[j][k]=.375f*state[j-step][k]+(a<0?0:q[a][k]);
    }
   }
   for(int j=0;j<n;j++){
    int a=row[j];if(a<0||nb[a].empty())continue;
    if(skip>0)for(int o:{0,D}){
       int i=j+(o?1:-1);
       if(i>=0&&i<n&&row[i]>=0)for(int k=o;k<o+D;k++)state[j][k]+=skip*q[row[i]][k];
    }
    int b=nb[a][rng()%nb[a].size()];
    float g[256],s=0;
    for(int k=0;k<256;k++){g[k]=q[a][256+k]-q[b][256+k];s+=state[j][k]*g[k];}
    good+=s>0;cnt++;if(s>8)continue;
    float rate=lr/(1+expf(s));
    for(int o:{0,D}){
     adjust(a,256+o,state[j]+o,rate,qat);adjust(b,256+o,state[j]+o,-rate,qat);
     float h=rate;int step=o?1:-1;
     for(int i=j+step;i>=0&&i<n&&abs(i-j)<=3;i+=step){
      adjust(row[i],o,g+o,h*(abs(i-j)==1?1+skip:1),qat);h*=.375f;
     }
    }
   }
  }
  cerr<<epoch<<" "<<cnt<<" "<<double(good)/cnt<<endl;
 }
 ofstream out(argv[4],ios::binary);
 double rms=0; int zeros=0,outer=0;float mx=0;
 for(auto &row:w)for(float x:row){
   rms+=x*x;mx=max(mx,fabs(x));zeros+=quant(x)==0;outer+=fabs(quant(x))>.18f;
 }
 cerr<<"RMS "<<sqrt(rms/(N*512))<<" max "<<mx<<" zero "<<zeros<<" outer "<<outer<<endl;
 out.put(round(skip*100));
 auto put=[&](int n){out.put(n>>8);out.put(n&255);};
 for(int i=0;i<N;i++){
  put(names[i].size());out<<names[i];put(nb[i].size());for(int j:nb[i])put(j);
  int byte=0,used=0;
  for(int k=0;k<512;k+=8){
    int mask=0;
    for(int t=0;t<8;t++)if(quant(w[i][k+t])!=0)mask|=1<<t;
    out.put(mask);
  }
  for(int k=0;k<512;k++){
   float v=quant(w[i][k]);if(!v)continue;
   byte|=((int(round(v/.09f))+3)/2)<<(2*used);
   if(++used==4){out.put(byte);byte=0;used=0;}
  }
  if(used)out.put(byte);
 }
}
