(function(){
  const menu=document.getElementById('menuBtn'), sidebar=document.getElementById('sidebar');
  if(menu&&sidebar){menu.addEventListener('click',()=>sidebar.classList.toggle('open'));document.addEventListener('click',e=>{if(window.innerWidth<881&&!sidebar.contains(e.target)&&e.target!==menu)sidebar.classList.remove('open')})}
  const clock=document.getElementById('liveClock');
  if(clock){const run=()=>{const d=new Date();clock.textContent=d.toLocaleString('zh-CN',{month:'2-digit',day:'2-digit',weekday:'short',hour:'2-digit',minute:'2-digit'})};run();setInterval(run,30000)}
  document.querySelectorAll('.flash-stack .flash').forEach(el=>setTimeout(()=>{el.style.opacity='0';el.style.transform='translateY(-6px)';setTimeout(()=>el.remove(),250)},4200));
})();

function canvasSetup(id){const c=document.getElementById(id);if(!c)return null;const ratio=window.devicePixelRatio||1;const cssW=c.parentElement.clientWidth-4;const cssH=parseInt(c.getAttribute('height')||260,10);c.width=cssW*ratio;c.height=cssH*ratio;c.style.width=cssW+'px';c.style.height=cssH+'px';const ctx=c.getContext('2d');ctx.scale(ratio,ratio);return{c,ctx,w:cssW,h:cssH}}
function palette(i){const p=['#0e9175','#5d82e2','#d69435','#7a62ce','#63a044','#c66d67','#4a9ea8'];return p[i%p.length]}
function drawDonut(id,values){const s=canvasSetup(id);if(!s)return;const {ctx,w,h}=s,total=values.reduce((a,b)=>a+Number(b),0)||1,cx=w/2,cy=h/2,r=Math.min(w,h)*.35;let a=-Math.PI/2;ctx.lineWidth=Math.min(w,h)*.105;ctx.lineCap='round';values.forEach((v,i)=>{const angle=Number(v)/total*Math.PI*2;ctx.beginPath();ctx.strokeStyle=palette(i);ctx.arc(cx,cy,r,a,a+Math.max(angle-.035,.02));ctx.stroke();a+=angle});}
function drawBars(id,data,labelKey,valueKey){const s=canvasSetup(id);if(!s)return;const {ctx,w,h}=s;const left=34,right=15,top=18,bottom=58;const vals=data.map(x=>Number(x[valueKey])||0);const max=Math.max(...vals,1);const plotW=w-left-right,plotH=h-top-bottom;ctx.font='10px system-ui';ctx.fillStyle='#7b8984';ctx.textAlign='right';for(let i=0;i<=4;i++){const y=top+plotH*i/4;ctx.strokeStyle='#edf1ef';ctx.lineWidth=1;ctx.beginPath();ctx.moveTo(left,y);ctx.lineTo(w-right,y);ctx.stroke();ctx.fillText(Math.round(max*(1-i/4)),left-7,y+3)}const gap=12,bw=Math.max(20,(plotW-gap*(data.length-1))/Math.max(data.length,1));data.forEach((d,i)=>{const val=Number(d[valueKey])||0,x=left+i*(bw+gap),bh=plotH*val/max,y=top+plotH-bh;const grd=ctx.createLinearGradient(0,y,0,top+plotH);grd.addColorStop(0,'#0b7d66');grd.addColorStop(1,'#62d1ad');roundRect(ctx,x,y,bw,bh,7,grd);ctx.save();ctx.translate(x+bw/2,top+plotH+10);ctx.rotate(-.45);ctx.fillStyle='#60706a';ctx.textAlign='right';let lab=String(d[labelKey]);if(lab.length>12)lab=lab.slice(0,12)+'…';ctx.fillText(lab,0,0);ctx.restore();ctx.fillStyle='#33443e';ctx.textAlign='center';ctx.fillText(val,x+bw/2,y-6)});}
function drawLine(id,data,labelKey,valueKey){const s=canvasSetup(id);if(!s)return;const {ctx,w,h}=s;const left=38,right=18,top=24,bottom=42;const vals=data.map(x=>Number(x[valueKey])||0);const max=Math.max(...vals,1);const plotW=w-left-right,plotH=h-top-bottom;ctx.font='10px system-ui';for(let i=0;i<=4;i++){const y=top+plotH*i/4;ctx.strokeStyle='#edf1ef';ctx.beginPath();ctx.moveTo(left,y);ctx.lineTo(w-right,y);ctx.stroke();ctx.fillStyle='#80908a';ctx.textAlign='right';ctx.fillText(Math.round(max*(1-i/4)),left-7,y+3)}if(!data.length)return;const pts=data.map((d,i)=>({x:left+(data.length===1?plotW/2:i*plotW/(data.length-1)),y:top+plotH-(Number(d[valueKey])||0)/max*plotH,d}));const g=ctx.createLinearGradient(0,top,0,top+plotH);g.addColorStop(0,'rgba(14,145,117,.25)');g.addColorStop(1,'rgba(14,145,117,0)');ctx.beginPath();ctx.moveTo(pts[0].x,top+plotH);pts.forEach(p=>ctx.lineTo(p.x,p.y));ctx.lineTo(pts[pts.length-1].x,top+plotH);ctx.closePath();ctx.fillStyle=g;ctx.fill();ctx.beginPath();pts.forEach((p,i)=>i?ctx.lineTo(p.x,p.y):ctx.moveTo(p.x,p.y));ctx.strokeStyle='#0e9175';ctx.lineWidth=2.5;ctx.stroke();pts.forEach((p,i)=>{ctx.beginPath();ctx.arc(p.x,p.y,4,0,Math.PI*2);ctx.fillStyle='#fff';ctx.fill();ctx.strokeStyle='#0e9175';ctx.lineWidth=2;ctx.stroke();if(i===0||i===pts.length-1||i%2===0){ctx.fillStyle='#74837d';ctx.textAlign='center';ctx.fillText(String(p.d[labelKey]).slice(5),p.x,top+plotH+22)}})}
function roundRect(ctx,x,y,w,h,r,fill){if(h<1)return;ctx.beginPath();ctx.moveTo(x+r,y);ctx.arcTo(x+w,y,x+w,y+h,r);ctx.arcTo(x+w,y+h,x,y+h,r);ctx.arcTo(x,y+h,x,y,r);ctx.arcTo(x,y,x+w,y,r);ctx.fillStyle=fill;ctx.fill()}

// CampusFlow UI Upgrade: image upload previews
function bindImagePreview(inputId, previewId){
  const input=document.getElementById(inputId), preview=document.getElementById(previewId);
  if(!input||!preview)return;
  input.addEventListener('change',()=>{
    const file=input.files&&input.files[0]; if(!file)return;
    if(!file.type.startsWith('image/'))return;
    const reader=new FileReader();
    reader.onload=e=>{preview.style.backgroundImage=`url("${e.target.result}")`;preview.classList.add('has-image')};
    reader.readAsDataURL(file);
  });
}
function bindAvatarPreview(inputId, previewId){
  const input=document.getElementById(inputId), preview=document.getElementById(previewId);
  if(!input||!preview)return;
  input.addEventListener('change',()=>{
    const file=input.files&&input.files[0]; if(!file||!file.type.startsWith('image/'))return;
    const reader=new FileReader(); reader.onload=e=>{
      if(preview.tagName==='IMG'){preview.src=e.target.result}else{
        const img=document.createElement('img');img.id=preview.id;img.className=preview.className+' avatar-img';img.src=e.target.result;img.alt='头像预览';preview.replaceWith(img);
      }
    };reader.readAsDataURL(file);
  });
}
function bindDualAvatarPreview(inputId, previewIds){
  const input=document.getElementById(inputId);if(!input)return;
  input.addEventListener('change',()=>{
    const file=input.files&&input.files[0]; if(!file||!file.type.startsWith('image/'))return;
    const reader=new FileReader();reader.onload=e=>previewIds.forEach(id=>{
      const el=document.getElementById(id);if(!el)return;
      if(el.tagName==='IMG'){el.src=e.target.result}else{el.style.backgroundImage=`url("${e.target.result}")`;el.style.backgroundSize='cover';el.textContent='';}
    });reader.readAsDataURL(file);
  });
}
