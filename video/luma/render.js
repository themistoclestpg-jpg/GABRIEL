// uso: node render.js folha <saida.jpg> [inicio fim passo]  |  node render.js video <pasta-saida> [processos]
const {chromium}=require('playwright'),fs=require('fs'),path=require('path'),{spawn}=require('child_process');
const T=JSON.parse(fs.readFileSync(__dirname+'/tempos.json')),F=process.env.FONTES,FPS=30;
async function pagina(b){const p=await b.newPage();p.on('pageerror',e=>{console.log('ERRO',e.stack);process.exitCode=1});await p.setContent('<canvas id=c width=1080 height=1920></canvas>');
 for(const f of['motor','cenarios','cenas'])await p.addScriptTag({content:fs.readFileSync(`${__dirname}/${f}.js`,'utf8')});
 const b64=f=>fs.readFileSync(f).toString('base64');
 await p.evaluate(async([T,n,r])=>{for(const[k,d]of[['Nunito',n],['RC',r]]){const f=new FontFace(k,`url(data:font/woff2;base64,${d})`,{weight:k=='RC'?'800':'900'});await f.load();document.fonts.add(f)}window.G=document.getElementById('c').getContext('2d');iniciar(T);
  window.jpg=(t,q)=>{quadro(G,t);return document.getElementById('c').toDataURL('image/jpeg',q).slice(23)}},[T,b64(F+'/nunito/files/nunito-latin-900-normal.woff2'),b64(F+'/roboto-condensed/files/roboto-condensed-latin-800-normal.woff2')]);return p}
(async()=>{const[,,m,out,a,z,st]=process.argv;const b=await chromium.launch();
 if(m=='folha'){const p=await pagina(b);const url=await p.evaluate(([a,z,st])=>{const c0=CENAS.filter(c=>c.b>a&&c.a<z);const ts=st?[]:c0.flatMap(c=>[c.a+(c.b-c.a)*.72]);if(st)for(let t=a;t<z;t+=st)ts.push(t);const n=6,w=330,h=587,R=Math.ceil(ts.length/n),o=cv(n*w,R*h),q=o.getContext('2d');ts.forEach((t,i)=>{quadro(G,t);q.drawImage(G.canvas,i%n*w,(i/n|0)*h,w,h);q.fillStyle='#0f0';q.font='22px sans-serif';q.fillText(t.toFixed(1),i%n*w+6,(i/n|0)*h+24)});return o.toDataURL('image/jpeg',.88)},[+a||0,+z||T.dur,+st||0]);fs.writeFileSync(out,Buffer.from(url.slice(23),'base64'))}
 else{const N=+a||4,tot=Math.round(T.dur*FPS),t0=Date.now();
  await Promise.all([...Array(N)].map(async(_,k)=>{const b2=k?await chromium.launch():b,p=await pagina(b2),i0=Math.round(tot*k/N),i1=Math.round(tot*(k+1)/N);
   const ff=spawn('ffmpeg',['-v','error','-y','-f','image2pipe','-c:v','mjpeg','-r',FPS,'-i','-','-vf','scale=out_color_matrix=bt709:out_range=tv,format=yuv420p','-c:v','libx264','-preset','veryfast','-crf','17','-threads','1','-colorspace','bt709','-color_primaries','bt709','-color_trc','bt709',`${out}/p${k}.mp4`],{stdio:['pipe',1,2]});
   for(let i=i0;i<i1;i++){const d=await p.evaluate(t=>jpg(t,.93),i/FPS);if(!ff.stdin.write(Buffer.from(d,'base64')))await new Promise(r=>ff.stdin.once('drain',r))}
   ff.stdin.end();await new Promise(r=>ff.on('close',r));if(k)await b2.close()}));
  console.log(tot,'quadros',(Date.now()-t0)/1e3,'s')}
 await b.close()})();
