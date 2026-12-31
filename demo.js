'use strict';

// All artwork and interactions are local to this file and its companion page.
const view = document.getElementById('view');
const hint = document.getElementById('hint');
const statusLine = document.getElementById('status');
const power = document.querySelector('[data-key=power]');
const icons = name => '<svg aria-hidden="true"><use href="#'+name+'"/></svg>';
const titles = {memories:'Memories', kinora:'kinora', hum:'hum', sprint:'Lapline', moon:'Moonday', all:'All apps', return:'Home', edit:'Edit favorites', kite:'Kitebay', mint:'Snapmint', pixel:'Pixeldot'};
const samples = [
  ['Peach Ridge', '#b492f4', '#ffca87', '#fffade', '#dc7b6e', '#ab4b69', '#632e58', '#29294b'],
  ['Cedar Lake', '#258bb5', '#c9f7de', '#fffbd5', '#65b3b7', '#2c8a8f', '#046571', '#08384e'],
  ['Midnight Peak', '#19245b', '#ed8dc4', '#fcf6ff', '#905ecd', '#4a438b', '#2e396d', '#101a42']
];

function landscape(index) {
  const night = index === -1;
  const [,top,bottom,sun,...layers] = night
    ? ['', '#0c1931', '#377486', '', '#37637a', '#234965', '#132f4b', '#071e37']
    : samples[index];
  const start = night ? 410 : 180;
  const id = night ? 'sky' : 'scene';
  let svg = '<svg class="'+id+'" viewBox="0 0 960 540" aria-hidden="true" preserveAspectRatio="xMidYMid slice">';
  svg += '<defs><linearGradient id="'+id+'-fill" x2="0" y2="1"><stop stop-color="'+top+'"/><stop offset="1" stop-color="'+bottom+'"/></linearGradient></defs>';
  svg += '<path fill="url(#'+id+'-fill)" d="M0 0h960v540H0z"/>';
  if (night || index === 2) {
    for (let i=0; i<64; i++) {
      svg += '<circle cx="'+(i*397%960)+'" cy="'+(i*i*79%240)+'" r="'+(.8+i%4*.25)+'" fill="#ffffff" opacity="'+(.14+i%4*.09)+'"/>';
    }
  }
  if (!night) {
    const x = [655,335,735][index];
    svg += '<circle fill="'+sun+'" cx="'+x+'" cy="174" r="78"/>';
    const cloud = '<path d="M0 162q45-12 100-12q68-18 148 0l125 12ZM550 114q130-11 221-4l189-1v5Z" fill="#fff" opacity=".25"/>';
    svg += cloud;
  }
  const slopes = [
    [0,-18,27,-14,45,-3,66,21,82,-4,46,5,67,22,5,37,-3],
    [33,48,1,31,6,56,49,59,86,34,50,18,12,39,60,16,27],
    [33,15,47,69,37,68,78,46,85,59,80,100,38,56,24,74,29],
    [34,68,88,62,78,98,72,88,109,85,93,49,57,72,51,9,52]
  ];
  let seed = 103 + index;
  const random = () => (seed=seed*16807%2147483647) / 2147483647;
  for (let k=0;k<4;k++) {
    const slope = slopes[k].slice();
    if (index === 1 || (index === 2 && k%2)) slope.reverse();
    let path='M0 540';
    const reach=night ? .68 : 1.2;
    for (let x=0;x<960;x+=3) {
      const section = Math.floor(x/60), a = x%60 / 60;
      const y = start + reach*(k*27 + slope[section]*(1-a) + slope[section+1]*a)
        + random()*(k===3?9:4);
      path+='L'+x+' '+Math.round(y);
    }
    svg+='<path d="'+path+'H960V540Z" fill="'+layers[k]+'"/>';
    if (index===1 && k===2) svg+='<path d="M0 347h960v193H0Z" fill="#80d7ce"/><path d="M95 352h551M48 360h664M80 368h166" stroke="#d7ffda" stroke-width="3"/>';
  }
  return svg+'</svg>';
}

const art = [0,1,2].map(landscape);
const backdrop = landscape(-1);
let mode='home', selected=0, opened='', slide=0, paused=false, timer;
const favorites = ['memories','kinora','hum','sprint','moon'];
const library = ['hum','kinora','kite','sprint','memories','moon','pixel','mint','return'];
let items = [], slot=0;
const timeLabel = () => new Date().toLocaleTimeString('en-US',{hour:'numeric',minute:'2-digit'});
function label(id) {
  if (id==='edit') return '☆ '+titles.edit;
  if (id==='memories') return art[0]+icons('photos')+titles[id];
  if (id==='all'||id==='return') return icons(id==='all'?'grid':'home')+titles[id];
  const bars=id==='hum'?'<i></i>'.repeat(5):'';
  return '<span class="logo" aria-hidden="true">'+bars+'</span>'+titles[id];
}

function highlight() {
  [...view.querySelectorAll('.tile')].forEach((tile,i) => {
    tile.classList.toggle('current',i===selected);
    tile.tabIndex= i===selected ? 0 : -1;
  });
  statusLine.textContent=titles[items[selected]]+' selected';
}

function grid(all=false,cursor=0) {
  menu(all?'apps':'home',cursor);
}

function menu(next,cursor=0) {
  clearInterval(timer);
  mode=next;
  selected=cursor;
  const many=mode==='apps'||mode==='pick';
  items=many ? library : mode==='edit' ? [...favorites,'return'] : [...favorites,'all','edit'];
  const headings={home:'Home', apps:'All apps', edit:'Choose a favorite to change', pick:'Pick its replacement'};
  const hints={
    home:'Try the remote, or tap Memories to play a sample slideshow.',
    apps:'Pick an app or use Back to return home.',
    edit:'Pick one of the five favorites. Your changes last until you refresh.',
    pick:'Choose a new favorite, or swap places with an existing favorite.'
  };
  view.innerHTML=backdrop+'<div class="tv-heading">'+headings[mode]+
    '<small>'+timeLabel()+'</small></div><div class="tiles'+(many?' many':'')+'"></div>';
  for (const [i,id] of items.entries()) {
    const button=document.createElement('button');
    button.className='tile '+id;
    button.innerHTML=label(id);
    button.onclick=()=>{selected=i;activate()};
    button.onfocus=()=>{selected=i;highlight()};
    view.querySelector('.tiles').append(button);
  }
  highlight();
  hint.textContent=hints[mode];
}

function picture() {
  clearInterval(timer);
  view.innerHTML='<div class="picture">'+art[slide]+'<span>'+samples[slide][0]+'</span>'+
    '<button>' + icons(paused?'play':'pause')+(paused?'Play':'Pause')+'</button></div>';
  view.querySelector('button').onclick=activate;
  statusLine.textContent=samples[slide][0]+(paused?' paused':' playing');
  hint.textContent='Use left and right to change scenes, OK to pause or play, and Back to exit.';
  if(!paused)timer=setInterval(()=>stepSlide(1),6000);
}

function stepSlide(step) {
  slide=(slide+step+art.length)%art.length;
  picture();
}

let fromApps=false;
function openApp(id) {
  fromApps=mode==='apps';
  clearInterval(timer);
  opened=id;
  if(id==='memories'){
    mode='show';slide=0;paused=false;
    picture();
    return;
  }
  mode='app';
  view.innerHTML=backdrop+'<div class="open"><div class="feature '+id+'">'+label(id)+'</div>'+
    'Sample app launched<button>'+icons('back')+'Go back</button></div>';
  view.querySelector('button').onclick=back;
  statusLine.textContent=titles[id]+' launched';
  hint.textContent='These sample apps are fictional. Press Back to try another.';
}

function activate() {
  if(mode==='show'){paused=!paused;picture();return}
  if(mode==='app'||mode==='off'){back();return}
  const id=items[selected];
  if(id==='edit')menu('edit');
  else if(mode==='edit'&&id!=='return'){slot=selected;menu('pick',library.indexOf(id))}
  else if(mode==='pick'&&id!=='return'){
    const previous=favorites.indexOf(id);
    if(previous!==-1)favorites[previous]=favorites[slot];
    favorites[slot]=id;
    grid(false,slot);
  }
  else if(id==='all')grid(true);
  else if(id==='return')grid(false,5);
  else openApp(id);
}

function wake(){
  power.setAttribute('aria-label','Turn TV off');
  grid();
}

function back() {
  if(mode==='off'){wake();return}
  if(mode==='app'||mode==='show'){grid(fromApps,Math.max(0,(fromApps?library:favorites).indexOf(opened)));return}
  if(mode==='pick'){menu('edit',slot);return}
  if(mode==='edit'){grid(false,6);return}
  grid(false,mode==='apps'?5:0);
}

function press(key) {
  if(mode==='off'){wake();return}
  if(key==='power'){
    clearInterval(timer);
    mode='off';
    power.setAttribute('aria-label','Turn TV on');
    view.innerHTML='<div class="open">Standby<button>'+icons('power')+'Wake screen</button></div>';
    view.querySelector('button').onclick=wake;
    statusLine.textContent='Standby';
    hint.textContent='Press any remote button to wake the simulated TV.';
  }else if(key==='home')grid();
  else if(key==='apps')grid(true);
  else if(key==='photos')openApp('memories');
  else if(key==='back')back();
  else if(key==='ok')activate();
  else if(mode==='show')stepSlide(['left','up'].includes(key)?-1:1);
  else if(mode!=='app') {
    if(key==='left'&&selected%3)selected--;
    if(key==='right'&&selected%3!==2&&selected+1<items.length)selected++;
    if(key==='up'&&selected>=3)selected-=3;
    if(key==='down'&&selected+3<items.length)selected+=3;
    else if(key==='down'&&mode==='home')selected=6;
    highlight();
    if(view.contains(document.activeElement))view.querySelector('.current').focus();
  }
}

for(const button of document.querySelectorAll('[data-key]')){
  button.onclick=()=>press(button.dataset.key);
}
const keys={ArrowLeft:'left',ArrowRight:'right',ArrowUp:'up',ArrowDown:'down',Enter:'ok',Escape:'back',Home:'home',' ':'ok'};
document.addEventListener('keydown',event=>{
  if(event.target.closest('#setup'))return;
  const key=keys[event.key];
  if(!key||event.altKey||event.metaKey||event.ctrlKey)return;
  if(key==='ok'&&event.target.closest('button:focus-visible'))return;
  event.preventDefault();
  if(key!=='ok'&&document.activeElement.closest('.phone'))document.activeElement.blur();
  if(!event.repeat||key!=='ok')press(key);
});
grid();

const copy=document.getElementById('copy');
const promptBox=document.getElementById('prompt');
const copyStatus=document.getElementById('copy-status');
let resetCopy;
copy.onclick=async()=>{
  clearTimeout(resetCopy);
  try{
    await navigator.clipboard.writeText(promptBox.textContent);
    copy.textContent='Prompt copied';
    copyStatus.textContent='Paste it into a coding agent on your computer.';
    resetCopy=setTimeout(()=>{copy.textContent='Copy AI prompt';copyStatus.textContent=''},3200);
  }catch{
    promptBox.hidden=false;
    const range=document.createRange();
    range.selectNodeContents(promptBox);
    const selection=window.getSelection();
    selection.removeAllRanges();
    selection.addRange(range);
    copyStatus.textContent='Copy the selected text below.';
  }
};
