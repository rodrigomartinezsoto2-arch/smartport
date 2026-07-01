
// ── MAPA DE DISPOSITIVOS ──
const DEVICES = [
  // MAQUINARIA
  {id:'pm22', type:'MAQN', status:'aviso', x:33, y:31, icon:'🚜', color:'#D97B0E', label:'PG-48', tip:['PG-48 — Pala grande','MAQN','#D97B0E','Aviso · bat 18%','Ocupada'], panel:'pm22'},
  {id:'pg34', type:'MAQN', status:'ok',    x:8,  y:31, icon:'🚜', color:'#1A9E6D', label:'PG-46b',tip:['PG-46 — Pala grande','MAQN','#1A9E6D','Operativo','Libre'], panel:'pg34'},
  {id:'pg34', type:'MAQN', status:'ok',    x:28, y:38, icon:'🚜', color:'#1A9E6D', label:'PG-44', tip:['PG-44 — Pala grande','MAQN','#1A9E6D','Operativo','Libre'], panel:'pg34'},
  {id:'pg34', type:'MAQN', status:'ok',    x:33, y:43, icon:'🚜', color:'#1A9E6D', label:'PM-25', tip:['PM-25 — Pala mediana','MAQN','#1A9E6D','Operativo','En uso'], panel:'pg34'},
  {id:'pg34', type:'MAQN', status:'ok',    x:8,  y:52, icon:'🚜', color:'#1A9E6D', label:'PG-44b',tip:['PG-44 — Pala grande','MAQN','#1A9E6D','Operativo','Libre'], panel:'pg34'},
  {id:'pg34', type:'MAQN', status:'ok',    x:27, y:63, icon:'🚜', color:'#1A9E6D', label:'PG-35', tip:['PG-35 — Pala grande','MAQN','#1A9E6D','Operativo','Libre'], panel:'pg34'},
  {id:'pg34', type:'MAQN', status:'ok',    x:64, y:69, icon:'🚜', color:'#1A9E6D', label:'PM-11', tip:['PM-11 — Pala mediana','MAQN','#1A9E6D','Operativo','En uso'], panel:'pg34'},

  // PUERTAS — almacenes azules grandes
  {id:'puerta5', type:'PRT', status:'ok',  x:33, y:49, icon:'🚪', color:'#1A9E6D', label:'Puerta Alm.1', tip:['Puerta almacén 1','PRT','#1A9E6D','Cerrada','I/O Digital'], panel:'puerta5'},
  {id:'puerta5', type:'PRT', status:'ok',  x:42, y:49, icon:'🚪', color:'#1A9E6D', label:'Puerta Alm.2', tip:['Puerta almacén 2','PRT','#1A9E6D','Cerrada','I/O Digital'], panel:'puerta5'},

  // ILUMINACIÓN — almacenes azules
  {id:'ilm1', type:'ILM', status:'ok',     x:36, y:55, icon:'💡', color:'#1A9E6D', label:'Luz Alm.1', tip:['Iluminación almacén 1','ILM','#1A9E6D','Encendido','12.4 kWh hoy'], panel:'ilm1'},
  {id:'ilm1', type:'ILM', status:'ok',     x:44, y:55, icon:'💡', color:'#1A9E6D', label:'Luz Alm.2', tip:['Iluminación almacén 2','ILM','#1A9E6D','Encendido','8.1 kWh hoy'], panel:'ilm1'},

  // TEMPERATURA
  {id:'tmp1', type:'TMP', status:'ok',     x:14, y:59, icon:'🌡', color:'#1A9E6D', label:'Temp.1', tip:['Sensor temperatura/humedad','TMP','#1A9E6D','Operativo','24.1°C · 52%'], panel:'tmp1'},
  // Temp cobertizo movida al centro del mapa
  {id:'tmp2', type:'TMP', status:'aviso',  x:45, y:42, icon:'🌡', color:'#D97B0E', label:'Temp.2', tip:['Temp. cobertizo','TMP','#D97B0E','Aviso','11.2°C · Sin bat.'], panel:'tmp2'},

  // CO2
  {id:'co2_1', type:'CO2', status:'ok',    x:51, y:29, icon:'🌬', color:'#1A9E6D', label:'CO₂', tip:['Calidad del aire','CO2','#1A9E6D','Operativo','436 ppm · Bueno'], panel:'co2_1'},
  {id:'co2_1', type:'CO2', status:'alerta',x:26, y:52, icon:'🌬', color:'#D64545', label:'CO₂', tip:['Calidad del aire — Alerta','CO2','#D64545','Alerta','1200 ppm'], panel:'co2_1', pulse:true},
  {id:'co2_1', type:'CO2', status:'alerta',x:37, y:72, icon:'🌬', color:'#D64545', label:'CO₂', tip:['Calidad del aire — Alerta','CO2','#D64545','Alerta','1100 ppm'], panel:'co2_1', pulse:true},

  // EXUTORIOS
  {id:'ext1', type:'EXT', status:'aviso',  x:23, y:69, icon:'△', color:'#D97B0E', label:'Exutorios', tip:['Actuador de exutorios','EXT','#D97B0E','Parcialmente abierto','Alm. 1–5'], panel:'ext1'},

  // BÁSCULA — solo BP1 (BP4 eliminada)
  {id:'bsc1', type:'BSC', status:'ok',     x:26, y:50, icon:'⚖', color:'#1A9E6D', label:'BP1', tip:['BP1 — Báscula entrada','BSC','#1A9E6D','Operativo','14 pesajes hoy'], panel:'bsc1'},

  // BARRERA Y BÁSCULA — a la derecha del punto 5
  {id:'brr1', type:'BRR', status:'ok',     x:37, y:51, icon:'🚧', color:'#1A9E6D', label:'Barrera 1', tip:['Barrera acceso — Entrada','BRR','#1A9E6D','Cerrada','Control vehicular'], panel:'brr1'},
  {id:'bsc1', type:'BSC', status:'ok',     x:40, y:51, icon:'⚖', color:'#1A9E6D', label:'BP2', tip:['BP2 — Báscula entrada','BSC','#1A9E6D','Operativo','8 pesajes hoy'], panel:'bsc1'},
];

const PANEL_META = {
  pm22:    {icon:'🚜', iconBg:'#FFF7EA', iconColor:'#C07A0E', title:'PG-48 — Pala grande', sub:'PORTSUR · GPS + Telemetría'},
  pg34:    {icon:'🚜', iconBg:'#EEFAF4', iconColor:'#1A9E6D', title:'Maquinaria — Pala grande', sub:'PORTSUR · GPS + Telemetría'},
  puerta5: {icon:'🚪', iconBg:'#EEFAF4', iconColor:'#1A9E6D', title:'Puerta almacén 5', sub:'PORTSUR · I/O Digital'},
  puerta1: {icon:'🚪', iconBg:'#FDF0F0', iconColor:'#D64545',   title:'Puerta almacén 1', sub:'PORTSUR · 24E1241368503998'},
  tmp1:    {icon:'🌡', iconBg:'#EBF3FC', iconColor:'#2B7CD9',  title:'Temp. y humedad', sub:'24E124445D359012'},
  tmp2:    {icon:'🌡', iconBg:'#FFF7EA', iconColor:'#C07A0E', title:'Temp. cobertizo cemex', sub:'24E124454C148000'},
  co2_1:   {icon:'🌬', iconBg:'#EEFAF4', iconColor:'#1A9E6D', title:'Calidad del aire — Alm. 5', sub:'PORTSUR · Sensor ambiental'},
  ilm1:    {icon:'💡', iconBg:'#EEFAF4', iconColor:'#1A9E6D', title:'Iluminación almacén 8', sub:'Control I/O · PORTSUR'},
  brr1:    {icon:'🚧', iconBg:'#FFF7EA', iconColor:'#C07A0E', title:'Barrera acceso — Entrada', sub:'PORTSUR · Control vehicular'},
  ext1:    {icon:'△',  iconBg:'#FFF7EA', iconColor:'#C07A0E', title:'Actuador de exutorios', sub:'Almacenes 1–5 · Modo automático'},
  bsc1:    {icon:'⚖', iconBg:'#EEFAF4', iconColor:'#1A9E6D', title:'BP1 — Báscula entrada', sub:'PORTSUR · Báscula de entrada'},
  bsc2:    {icon:'⚖', iconBg:'#EEFAF4', iconColor:'#1A9E6D', title:'BP2 — Báscula entrada', sub:'PORTSUR · Báscula de entrada'},
  bsc4:    {icon:'⚖', iconBg:'#FDF0F0', iconColor:'#D64545',   title:'BP4 — Báscula salida', sub:'PORTSUR · Sin comunicación'},
  rgo1:    {icon:'💧', iconBg:'#EBF3FC', iconColor:'#2B7CD9',  title:'Sistema de riego', sub:'PORTSUR · Control automático'},
  cctv1:   {icon:'📹', iconBg:'#EEFAF4', iconColor:'#1A9E6D', title:'Cámara CCTV', sub:'PORTSUR · Videovigilancia'},
};

// ── MAP STATE ──
let mapScale = 1, mapPanX = 0, mapPanY = 0;
let mapIsDragging = false, mapStartX, mapStartY;
let mapEditMode = false, mapAddingType = null;
let mapEditSnapshot = [], mapDevCounter = 0;

const mapBody = document.getElementById('mapBody');
const mapContainerInner = document.getElementById('mapContainerInner');

function mapUpdateTransform() {
  mapContainerInner.style.transform = `translate(${mapPanX}px,${mapPanY}px) scale(${mapScale})`;
  document.getElementById('mapZoomLevel').textContent = Math.round(mapScale*100)+'%';
}
document.addEventListener('DOMContentLoaded', () => mapUpdateZoomOutBtn());
function mapUpdateZoomOutBtn() {
  const btn = document.getElementById('mapZoomOutBtn');
  if (!btn) return;
  const disabled = mapScale <= 1;
  btn.style.opacity = disabled ? '0.3' : '';
  btn.style.cursor  = disabled ? 'default' : '';
  btn.style.pointerEvents = disabled ? 'none' : '';
}
function mapZoomIn()    { mapScale = Math.min(mapScale*1.25,5); mapUpdateTransform(); mapUpdateZoomOutBtn(); }
function mapZoomOut()   { if(mapScale<=1) return; mapScale = Math.max(mapScale/1.25,1); if(mapScale<=1){mapScale=1;mapPanX=0;mapPanY=0;} mapUpdateTransform(); mapUpdateZoomOutBtn(); }
function mapZoomReset() { mapScale=1;mapPanX=0;mapPanY=0; mapUpdateTransform(); mapUpdateZoomOutBtn(); }

// pan
mapBody.addEventListener('wheel', e=>{
  e.preventDefault();
  const r=mapBody.getBoundingClientRect(), mx=e.clientX-r.left, my=e.clientY-r.top;
  const old=mapScale;
  if(e.deltaY>0 && mapScale<=1) return;
  mapScale = e.deltaY<0 ? Math.min(mapScale*1.12,5) : Math.max(mapScale/1.12,1);
  mapPanX = mx-(mx-mapPanX)*(mapScale/old);
  mapPanY = my-(my-mapPanY)*(mapScale/old);
  if(mapScale<=1){mapScale=1;mapPanX=0;mapPanY=0;}
  mapUpdateTransform();
  mapUpdateZoomOutBtn();
},{passive:false});

mapBody.addEventListener('mousedown', e=>{
  if(e.target.closest('.map-dev-marker')||e.target.closest('.map-zoom-controls')||e.target.closest('.map-legend')||e.target.closest('.map-dev-panel')) return;
  mapIsDragging=true; mapStartX=e.clientX-mapPanX; mapStartY=e.clientY-mapPanY;
  mapBody.classList.add('dragging');
});
window.addEventListener('mousemove', e=>{ if(!mapIsDragging) return; mapPanX=e.clientX-mapStartX; mapPanY=e.clientY-mapStartY; mapUpdateTransform(); });
window.addEventListener('mouseup', ()=>{ mapIsDragging=false; mapBody.classList.remove('dragging'); });

// tooltip
const mapTip = document.getElementById('mapTip');
function mapShowTip(e, name, type, color, status, sub) {
  document.getElementById('mapTipName').textContent = name;
  document.getElementById('mapTipDot').style.background = color;
  document.getElementById('mapTipStatus').textContent = status;
  document.getElementById('mapTipSub').textContent = type+' · '+sub;
  const r = mapBody.getBoundingClientRect();
  let x = e.clientX-r.left+16, y = e.clientY-r.top-70;
  if(x+170>r.width) x=e.clientX-r.left-170;
  if(y<0) y=e.clientY-r.top+20;
  mapTip.style.left=x+'px'; mapTip.style.top=y+'px';
  mapTip.classList.add('show');
}
function mapHideTip() { mapTip.classList.remove('show'); }

// panel
const STATUS_LABEL = { ok:'Operativo', aviso:'Aviso', alerta:'Alerta' };
function mapOpenPanel(id, status, machineLabel) {
  window._mapMachineLabel = machineLabel || null;
  const meta = PANEL_META[id];
  const tpl  = document.getElementById('tpl-'+id);
  if(!meta||!tpl) return;
  document.getElementById('mapPanelIcon').style.cssText = `background:${meta.iconBg};color:${meta.iconColor}`;
  document.getElementById('mapPanelIcon').textContent = meta.icon;
  document.getElementById('mapPanelTitle').textContent = meta.title;
  document.getElementById('mapPanelSub').textContent   = meta.sub;
  const badge = document.getElementById('mapPanelStatusBadge');
  if(badge && status) {
    const dot = status==='ok' ? '●' : status==='aviso' ? '▲' : '⚠';
    badge.textContent = dot + ' ' + (STATUS_LABEL[status] || status);
    badge.className = 'map-panel-status-badge ' + status;
  } else if(badge) { badge.textContent = ''; badge.className = 'map-panel-status-badge'; }
  document.getElementById('mapPanelBody').innerHTML = '';
  document.getElementById('mapPanelBody').appendChild(tpl.content.cloneNode(true));
  document.getElementById('mapDevPanel').classList.add('open');
}
function mapClosePanel() { document.getElementById('mapDevPanel').classList.remove('open'); }

// build markers
(function buildMapMarkers(){
  DEVICES.forEach(d => {
    const wrapper = document.createElement('div');
    wrapper.className = 'map-dev-group'+(d.status==='hidden'?' hidden':'');
    wrapper.dataset.type   = d.type;
    wrapper.dataset.status = d.status;
    wrapper.dataset.id     = d.id;

    const marker = document.createElement('div');
    marker.className = 'map-dev-marker';
    marker.style.left = d.x+'%'; marker.style.top = d.y+'%';
    marker.style.marginLeft = '-10px'; marker.style.marginTop = '-26px';

    if(d.pulse){
      const pulse = document.createElement('div');
      pulse.className = 'map-dev-pulse';
      pulse.style.background = d.color;
      marker.appendChild(pulse);
    }

    const pinSvg = `<svg viewBox="0 0 30 38" fill="none"><path d="M15 38C15 38 0 22.5 0 14C0 6.27 6.72 0 15 0C23.28 0 30 6.27 30 14C30 22.5 15 38 15 38Z" fill="${d.color}" opacity="0.9"/><circle cx="15" cy="14" r="10" fill="rgba(0,0,0,0.15)"/><circle cx="15" cy="14" r="9" fill="rgba(255,255,255,0.12)"/></svg>`;
    const pin = document.createElement('div');
    pin.className = 'map-dev-pin';
    pin.innerHTML = `<div class="map-dev-pin-bg">${pinSvg}</div><span class="map-dev-pin-icon">${d.icon}</span>`;
    const lbl = document.createElement('div');
    lbl.className = 'map-dev-label';
    lbl.textContent = d.label;
    marker.appendChild(pin); marker.appendChild(lbl);
    wrapper.appendChild(marker);
    mapContainerInner.appendChild(wrapper);

    marker.addEventListener('mouseenter', e => mapShowTip(e, d.tip[0], d.tip[1], d.tip[2], d.tip[3], d.tip[4]));
    marker.addEventListener('mouseleave', mapHideTip);
    marker.addEventListener('click', e => { e.stopPropagation(); if(d.type === 'MAQN') mapOpenMaqPanel(d); else mapOpenPanel(d.panel, d.status, d.label); });
  });
})();

// ── RESTORE saved positions from localStorage ──
(function restoreMapState() {
  const saved = JSON.parse(localStorage.getItem('spMapState') || 'null');
  if (!saved || !saved.length) return;
  document.querySelectorAll('.map-dev-group').forEach(g => {
    const lbl   = g.querySelector('.map-dev-label')?.textContent || '';
    const match = saved.find(s => s.label === lbl);
    if (match) {
      const m = g.querySelector('.map-dev-marker');
      m.style.left = match.x;
      m.style.top  = match.y;
    }
  });
})();

// ── FILTERS (multi-select + search) ──
function mapFilterChip(el, type) {
  const chips = el.closest('.map-chips');
  if(type === 'all') {
    chips.querySelectorAll('.map-chip').forEach(c => c.classList.remove('on'));
    el.classList.add('on');
  } else {
    chips.querySelector('[data-type="all"]').classList.remove('on');
    el.classList.toggle('on');
    // if nothing selected, fall back to "Todos"
    const anyOn = [...chips.querySelectorAll('.map-chip')].some(c => c.classList.contains('on'));
    if(!anyOn) chips.querySelector('[data-type="all"]').classList.add('on');
  }
  mapApplyFilters();
}

function mapApplyFilters() {
  const chips     = document.querySelectorAll('.map-chip.on');
  const allOn     = [...chips].some(c => c.dataset.type === 'all');
  const alertOn   = [...chips].some(c => c.dataset.type === 'alert');
  const typeSet   = new Set([...chips].map(c => c.dataset.type).filter(t => t !== 'all' && t !== 'alert'));
  const query     = (document.getElementById('mapSearch')?.value || '').toLowerCase().trim();

  document.querySelectorAll('.map-dev-group').forEach(g => {
    const type   = g.dataset.type;
    const status = g.dataset.status;
    const label  = (g.querySelector('.map-dev-label')?.textContent || '').toLowerCase();

    const passType   = allOn || typeSet.has(type);
    const passAlert  = !alertOn || status === 'alerta';
    const passSearch = !query || label.includes(query);

    g.classList.toggle('hidden', !(passType && passAlert && passSearch));
  });
  mapUpdateFilterStatus();
}

function mapUpdateFilterStatus() {
  const vis = document.querySelectorAll('.map-dev-group:not(.hidden)').length;
  const tot = document.querySelectorAll('.map-dev-group').length;
  const el  = document.getElementById('mapFilterStatus');
  if(vis < tot) { el.textContent = 'Mostrando ' + vis + ' de ' + tot + ' dispositivos'; el.style.display = 'flex'; }
  else          { el.style.display = 'none'; }
}

// ── EDIT MODE ──
function mapToggleEdit() {
  if(mapEditMode) mapCancelEdit(); else mapEnterEdit();
}
function mapEnterEdit() {
  mapEditMode = true;
  mapEditSnapshot = [];
  document.querySelectorAll('.map-dev-group').forEach(g=>{
    const m = g.querySelector('.map-dev-marker');
    mapEditSnapshot.push({wrapper:g, marker:m, left:m.style.left, top:m.style.top, isNew:false});
  });
  mapBody.classList.add('map-edit-active');
  document.getElementById('mapEditToolbar').style.display = 'flex';
  document.getElementById('mapEditBtn').classList.add('active');
  document.getElementById('mapEditBtn').textContent = '✕ Salir edición';
  document.querySelectorAll('.map-dev-marker').forEach(mapAttachDeleteBtn);
}
function mapCancelEdit() {
  mapStopAdd();
  mapEditSnapshot.filter(s=>s.isNew).forEach(s=>s.wrapper.remove());
  mapEditSnapshot.filter(s=>!s.isNew).forEach(s=>{ s.marker.style.left=s.left; s.marker.style.top=s.top; });
  mapExitEdit();
}
function mapSavePositions() {
  mapStopAdd();

  // Persist all marker positions to localStorage
  const state = [];
  document.querySelectorAll('.map-dev-group').forEach(g => {
    const m   = g.querySelector('.map-dev-marker');
    const lbl = g.querySelector('.map-dev-label')?.textContent || '';
    state.push({ label: lbl, x: m.style.left, y: m.style.top, type: g.dataset.type, status: g.dataset.status });
  });
  localStorage.setItem('spMapState', JSON.stringify(state));

  mapExitEdit();
  const t=document.createElement('div');
  t.textContent='✅ Posiciones guardadas';
  t.style.cssText='position:fixed;bottom:22px;right:22px;background:var(--green);color:#fff;padding:10px 20px;border-radius:10px;font-size:13px;font-weight:600;z-index:9999;box-shadow:0 4px 16px rgba(0,0,0,.15)';
  document.body.appendChild(t); setTimeout(()=>t.remove(),2600);
}
function mapExitEdit() {
  mapEditMode=false; mapEditSnapshot=[];
  mapBody.classList.remove('map-edit-active');
  document.getElementById('mapEditToolbar').style.display='none';
  document.getElementById('mapEditBtn').classList.remove('active');
  document.getElementById('mapEditBtn').textContent='✏️ Editar mapa';
  document.querySelectorAll('.map-dev-delete-btn').forEach(b=>b.remove());
  mapStopAdd();
}
function mapStartAdd(type,icon,color,label,btn) {
  if(mapAddingType&&mapAddingType.type===type) { mapStopAdd(); return; }
  mapStopAdd();
  mapAddingType={type,icon,color,label};
  btn.classList.add('active-add');
  document.getElementById('mapEtHint').textContent='Haz clic en el mapa para colocar "'+label+'"';
  mapBody.classList.add('adding-device-mode');
}
function mapStopAdd() {
  mapAddingType=null;
  document.querySelectorAll('.map-add-btn[id^="mapAddBtn-"]').forEach(b=>b.classList.remove('active-add'));
  document.getElementById('mapEtHint').textContent='Arrastra · Pasa el ratón para eliminar';
  mapBody.classList.remove('adding-device-mode');
}
// place on click
mapBody.addEventListener('click', e=>{
  if(!mapEditMode||!mapAddingType) return;
  if(e.target.closest('.map-dev-marker')||e.target.closest('.map-toolbar')||e.target.closest('.map-zoom-controls')||e.target.closest('.map-legend')||e.target.closest('.map-dev-panel')||e.target.closest('.map-dev-delete-btn')) return;
  const r=mapBody.getBoundingClientRect();
  const pctX = Math.max(0,Math.min(100,((e.clientX-r.left-mapPanX)/mapScale/mapContainerInner.offsetWidth)*100));
  const pctY = Math.max(0,Math.min(100,((e.clientY-r.top -mapPanY)/mapScale/mapContainerInner.offsetHeight)*100));
  mapDevCounter++;
  const d=mapAddingType, newLabel=d.label+'-'+mapDevCounter;
  const wrapper=document.createElement('div');
  wrapper.className='map-dev-group'; wrapper.dataset.type=d.type; wrapper.dataset.status='ok';
  const marker=document.createElement('div');
  marker.className='map-dev-marker';
  marker.style.left=pctX.toFixed(2)+'%'; marker.style.top=pctY.toFixed(2)+'%';
  marker.style.marginLeft='-10px'; marker.style.marginTop='-26px';
  const ps=`<svg viewBox="0 0 30 38" fill="none"><path d="M15 38C15 38 0 22.5 0 14C0 6.27 6.72 0 15 0C23.28 0 30 6.27 30 14C30 22.5 15 38 15 38Z" fill="${d.color}" opacity="0.9"/><circle cx="15" cy="14" r="10" fill="rgba(0,0,0,0.15)"/><circle cx="15" cy="14" r="9" fill="rgba(255,255,255,0.12)"/></svg>`;
  const pin=document.createElement('div'); pin.className='map-dev-pin';
  pin.innerHTML=`<div class="map-dev-pin-bg">${ps}</div><span class="map-dev-pin-icon">${d.icon}</span>`;
  const lbl=document.createElement('div'); lbl.className='map-dev-label'; lbl.textContent=newLabel;
  marker.appendChild(pin); marker.appendChild(lbl); wrapper.appendChild(marker);
  mapContainerInner.appendChild(wrapper);
  mapAttachDeleteBtn(marker);
  mapEditSnapshot.push({wrapper,marker,left:marker.style.left,top:marker.style.top,isNew:true});
  marker.addEventListener('mouseenter', ev=>mapShowTip(ev,newLabel,d.type,d.color,'Nuevo',d.type));
  marker.addEventListener('mouseleave', mapHideTip);
});
function mapAttachDeleteBtn(marker) {
  if(marker.querySelector('.map-dev-delete-btn')) return;
  const btn=document.createElement('div'); btn.className='map-dev-delete-btn'; btn.textContent='✕';
  btn.addEventListener('mousedown',e=>{e.stopPropagation();e.preventDefault();});
  btn.addEventListener('click',e=>{
    e.stopPropagation();
    const w=marker.closest('.map-dev-group'); if(w) w.remove();
    const idx=mapEditSnapshot.findIndex(s=>s.wrapper===w);
    if(idx>-1) mapEditSnapshot.splice(idx,1);
  });
  if(getComputedStyle(marker).position==='static') marker.style.position='relative';
  marker.appendChild(btn);
}
// drag
mapBody.addEventListener('mousedown', e=>{
  if(!mapEditMode) return;
  if(mapAddingType) return;
  if(e.target.closest('.map-dev-delete-btn')) return;
  const marker=e.target.closest('.map-dev-marker'); if(!marker) return;
  e.preventDefault(); e.stopImmediatePropagation(); mapHideTip();
  marker.classList.add('dragging');
  const W=mapContainerInner.offsetWidth, H=mapContainerInner.offsetHeight;
  const areaRect=mapBody.getBoundingClientRect();
  function onMove(ev) {
    const nx=(ev.clientX-areaRect.left-mapPanX)/mapScale;
    const ny=(ev.clientY-areaRect.top -mapPanY)/mapScale;
    marker.style.left=Math.max(0,Math.min(100,(nx/W)*100)).toFixed(2)+'%';
    marker.style.top =Math.max(0,Math.min(100,(ny/H)*100)).toFixed(2)+'%';
  }
  function onUp() { marker.classList.remove('dragging'); document.removeEventListener('mousemove',onMove); document.removeEventListener('mouseup',onUp); }
  document.addEventListener('mousemove',onMove); document.addEventListener('mouseup',onUp);
},true);

// ── DYNAMIC PANEL FOR MAQN DEVICES ──
function mapOpenMaqPanel(d) {
  // Consistent demo values derived from label
  const h = d.label.split('').reduce((acc, c) => acc + c.charCodeAt(0), 0);
  const horasHoy  = ((h % 30 + 15) / 10).toFixed(1);
  const distHoy   = ((h % 80 + 60) / 10).toFixed(1);
  const consumo   = (18 + (h % 7)).toFixed(1);
  const proxMant  = 40 + (h % 160);
  const lat = (39.9520 + (h % 60) / 10000).toFixed(4);
  const lon = (0.0100  + (h % 40) / 10000).toFixed(4);

  const alarms = (typeof ALARMAS_DATA !== 'undefined')
    ? ALARMAS_DATA.filter(a => a.maq.toUpperCase() === d.label.toUpperCase())
    : [];

  const hasFuelCrit = alarms.some(a => a.tipo === 'Combustible' && a.sev === 'critica');
  const hasFuelMed  = alarms.some(a => a.tipo === 'Combustible');
  const fuel = hasFuelCrit ? 8 : hasFuelMed ? 22 : (45 + (h % 48));
  const fuelColor = fuel < 15 ? 'var(--red)' : fuel < 30 ? 'var(--amber)' : 'var(--green)';

  const name = d.tip[0];
  const occ  = d.tip[4];
  const statusClass = d.status === 'ok' ? 'closed' : d.status === 'aviso' ? 'warn' : 'open';
  const statusText  = d.status === 'ok' ? 'Operativo' : d.status === 'aviso' ? 'Aviso' : 'Alerta';
  const iconBg  = d.status === 'ok' ? '#EEFAF4' : d.status === 'aviso' ? '#FFF7EA' : '#FDF0F0';

  const alarmBadge = alarms.length === 0
    ? `<span class="p-badge p-badge-green">0 — Todo ok</span>`
    : `<span class="p-badge p-badge-red">${alarms.length} activa${alarms.length > 1 ? 's' : ''}</span>`;

  const alertsHtml = alarms.map(a => {
    const cls = a.sev === 'critica' ? 'p-alert-red' : 'p-alert-amber';
    return `<div class="p-alert ${cls}">⚠ ${a.tipo} — ${a.desc}</div>`;
  }).join('');

  window._mapMachineLabel = d.label;
  document.getElementById('mapPanelIcon').style.cssText = `background:${iconBg};color:${d.color}`;
  document.getElementById('mapPanelIcon').textContent = '🚜';
  document.getElementById('mapPanelTitle').textContent = name;
  document.getElementById('mapPanelSub').textContent   = 'PORTSUR · GPS + Telemetría';
  const badge = document.getElementById('mapPanelStatusBadge');
  if (badge) {
    badge.textContent = (d.status === 'ok' ? '● ' : d.status === 'aviso' ? '▲ ' : '⚠ ') + statusText;
    badge.className   = 'map-panel-status-badge ' + d.status;
  }
  document.getElementById('mapPanelBody').innerHTML = `
    <div class="p-big-status ${statusClass}">🚜 <span>${name} — ${statusText}</span><span class="p-aside">${occ}</span></div>
    <div class="p-metric-grid">
      <div class="p-metric-tile"><div class="p-metric-label">Horas usadas hoy</div><div class="p-metric-val">${horasHoy}<span class="p-metric-unit"> h</span></div></div>
      <div class="p-metric-tile"><div class="p-metric-label">Distancia hoy</div><div class="p-metric-val">${distHoy}<span class="p-metric-unit"> km</span></div></div>
      <div class="p-metric-tile"><div class="p-metric-label">Consumo medio</div><div class="p-metric-val">${consumo}<span class="p-metric-unit"> l/h</span></div></div>
      <div class="p-metric-tile" style="background:${d.status==='ok'?'var(--green-bg)':'var(--amber-bg)'};border-color:${d.status==='ok'?'var(--green-bd)':'var(--amber-bd)'}">
        <div class="p-metric-label" style="color:${d.status==='ok'?'var(--green)':'var(--amber)'}">${occ === 'Libre' ? 'Estado' : 'Ocupación'}</div>
        <div class="p-metric-val" style="font-size:15px;color:${d.status==='ok'?'var(--green)':'var(--amber)'}">${occ}</div>
      </div>
    </div>
    <div class="p-row"><span class="p-label">Combustible</span><div class="p-fuel-wrap"><span class="p-val" style="color:${fuelColor}">${fuel}%</span><div class="p-fuel-bar"><div class="p-fuel-fill" style="width:${fuel}%;background:${fuelColor}"></div></div></div></div>
    <div class="p-row"><span class="p-label">Ubicación GPS</span><span class="p-val" style="font-family:var(--mono);font-size:11px">${lat}, ${lon}</span></div>
    <div class="p-row"><span class="p-label">Alarmas activas</span><span class="p-val">${alarmBadge}</span></div>
    <div class="p-row"><span class="p-label">Próx. mantenimiento</span><span class="p-val">En ${proxMant} h</span></div>
    ${alertsHtml}
    <div class="p-btn-row">
      <button class="p-btn p-btn-blue">Forzar actualización</button>
      <button class="p-btn p-btn-green" onclick="maqVerFichaFromMap('${d.label}')">🔍 Ver ficha</button>
      <button class="p-btn p-btn-violet" onclick="maqOpenFromMap('${d.label}')">📊 Medidas</button>
    </div>`;
  document.getElementById('mapDevPanel').classList.add('open');
}

// ── SYNC ALARMS → MAP MARKERS ──
function mapSyncAlarms() {
  if (typeof ALARMAS_DATA === 'undefined') return;
  const priority = { critica: 3, alta: 2, media: 1 };
  const alarmMap = {};
  ALARMAS_DATA.forEach(a => {
    const key = a.maq.toUpperCase();
    if (!alarmMap[key] || priority[a.sev] > priority[alarmMap[key]]) {
      alarmMap[key] = a.sev;
    }
  });
  document.querySelectorAll('.map-dev-group').forEach(g => {
    const lbl = (g.querySelector('.map-dev-label')?.textContent || '').toUpperCase();
    const marker = g.querySelector('.map-dev-marker');
    if (!marker) return;
    const sev = alarmMap[lbl];
    if (!sev) return;
    const color = sev === 'critica' ? '#D64545' : sev === 'alta' ? '#D97B0E' : '#3B82F6';
    const pinBg = marker.querySelector('.map-dev-pin-bg');
    if (pinBg) {
      pinBg.innerHTML = `<svg viewBox="0 0 30 38" fill="none"><path d="M15 38C15 38 0 22.5 0 14C0 6.27 6.72 0 15 0C23.28 0 30 6.27 30 14C30 22.5 15 38 15 38Z" fill="${color}" opacity="0.9"/><circle cx="15" cy="14" r="10" fill="rgba(0,0,0,0.15)"/><circle cx="15" cy="14" r="9" fill="rgba(255,255,255,0.12)"/></svg>`;
    }
    if (!marker.querySelector('.map-dev-pulse')) {
      const pulse = document.createElement('div');
      pulse.className = 'map-dev-pulse';
      pulse.style.background = color;
      marker.insertBefore(pulse, marker.firstChild);
    } else {
      marker.querySelector('.map-dev-pulse').style.background = color;
    }
    g.dataset.status = (sev === 'critica' || sev === 'alta') ? 'alerta' : 'aviso';
  });
}

// ── CHIP COUNTS ──
(function mapInitChipCounts() {
  const counts = {}, alertsPerType = {};
  DEVICES.forEach(d => {
    counts[d.type] = (counts[d.type] || 0) + 1;
    if(d.status === 'alerta') alertsPerType[d.type] = (alertsPerType[d.type] || 0) + 1;
    else if(d.status === 'aviso' && !alertsPerType[d.type]) alertsPerType[d.type] = -1; // -1 = warning only
  });
  const totalAlerts = DEVICES.filter(d => d.status === 'alerta').length;
  const totalWarn   = DEVICES.filter(d => d.status === 'aviso').length;

  document.querySelectorAll('.map-chip[data-type]').forEach(chip => {
    const type = chip.dataset.type;
    if(type === 'all') {
      const hasBad = totalAlerts > 0 || totalWarn > 0;
      chip.innerHTML = 'Todos' + (hasBad ? `<span class="chip-count${totalAlerts>0?' chip-count-red':' chip-count-amber'}">${DEVICES.length}</span>` : `<span class="chip-count">${DEVICES.length}</span>`);
      return;
    }
    if(type === 'alert') {
      chip.innerHTML = `Alertas<span class="chip-count chip-count-red">${totalAlerts}</span>`;
      return;
    }
    const n = counts[type] || 0;
    if(!n) return;
    const hasAlert = alertsPerType[type] > 0;
    const hasWarn  = alertsPerType[type] === -1;
    const cls = hasAlert ? ' chip-count-red' : hasWarn ? ' chip-count-amber' : '';
    chip.innerHTML = chip.textContent + `<span class="chip-count${cls}">${n}</span>`;
  });
})();