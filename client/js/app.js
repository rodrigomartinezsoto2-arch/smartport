// ── GLOBAL REFERENCE TIME (demo) ──
const DEMO_NOW = new Date(2026, 4, 7, 14, 5); // 07/05/26 14:05

// ── TAB SWITCHING ──
const TABS = ['estancias','campas','maint','ops','mapa','almacenes','dispositivos','maquinaria','alarmas','danos'];
const TITLES = {
  estancias:   ['Estancias','Gestión de estancias de camiones'],
  campas:      ['Campas','Gestión de campas · 8 campas activas'],
  maint:       ['Mantenimiento preventivo','Gestión del mantenimiento'],
  ops:         ['Dashboard — Operaciones','Visualización del dashboard principal'],
  mapa:        ['Mapa de Dispositivos','Vista en tiempo real de sensores y maquinaria'],
  almacenes:   ['Almacenes','Gestión de almacenes PSC y Externos · 39 almacenes activos'],
  dispositivos:['Dispositivos','Inventario y estado de los 83 dispositivos de la terminal'],
  maquinaria:  ['Maquinaria','Estado y telemetría de palas y grúas · 31 unidades'],
  alarmas:     ['Alarmas','Centro de alertas activas · Terminal SmartPort'],
  danos:       ['Control de Daños','Registro de inspecciones visuales · Maquinaria'],
};
const SB_IDS = { estancias:'si-estancias', campas:'si-campas', maint:'si-maint', ops:'si-ops', mapa:'si-mapa', almacenes:'si-almacenes', dispositivos:'si-dispositivos', maquinaria:'si-maquinaria', alarmas:'si-alarmas', danos:'si-danos' };

function switchTab(tab) {
  // Show/hide map edit button
  const meb = document.getElementById('mapEditBtn');
  if(meb) meb.style.display = tab === 'mapa' ? '' : 'none';
  TABS.forEach(t => {
    document.getElementById('page-'+t).classList.toggle('active', t===tab);
    document.getElementById('mtab-'+t)?.classList.toggle('active', t===tab);
    const si = document.getElementById(SB_IDS[t]);
    if (si) si.classList.toggle('active', t===tab);
  });
  const [title,sub] = TITLES[tab];
  document.getElementById('topbar-title').textContent = title;
  document.getElementById('topbar-sub').textContent = sub;
}

// ── ESTANCIAS DATA ──
// tipo: 'graneles' | 'cisterna' | 'portacontenedor'
// pesoSalida: null = sin pesada de salida todavía
const TRUCK_WARN_MIN  = 5;    // amarillo
const TRUCK_ALERT_MIN = 10;   // naranja — genera alarma media
const TRUCK_CRIT_MIN  = 20;   // rojo    — escala a alta

const trucks = [
  { mat:'6403JTZ', art:'Clinker',          cliente:'Cementos Unión',   acceso:'ACCESS_1_2 · 14:45', bascula:'BP2 · 14:44',    minutos:7,   almacen:'ALMACEN_6',  peso:'13.460 kg', estado:'En curso',   tipo:'graneles',        pesoSalida:null },
  { mat:'5537LXJ', art:'Trigo rumano 12%', cliente:'Harinera del Mar', acceso:'ACCESS_1_2 · 14:31', bascula:'BP1 · 14:30',    minutos:21,  almacen:'ALMACEN_10', peso:'13.260 kg', estado:'En curso',   tipo:'graneles',        pesoSalida:null },
  { mat:'2139JLK', art:'Arcilla (AP-5)',   cliente:'Ibero-Clays',      acceso:'ACCESS_1_1 · 14:27', bascula:'BASCULA1 · 14:15',minutos:36, almacen:'C16',        peso:'13.460 kg', estado:'Básculando', tipo:'graneles',        pesoSalida:null },
  { mat:'5613LXJ', art:'Trigo rumano 12%', cliente:'Harinera del Mar', acceso:'ACCESS_3 · 13:29',   bascula:'BP2 · 13:27',    minutos:102, almacen:'ALMACEN_10', peso:'13.440 kg', estado:'Revisar',    tipo:'graneles',        pesoSalida:null },
  { mat:'9045ZBT', art:'Aceite vegetal',   cliente:'Oleoport SL',      acceso:'ACCESS_1_1 · 12:04', bascula:'BP1 · 12:03',    minutos:121, almacen:'CISTERNA_2', peso:'28.100 kg', estado:'Esperando pala', tipo:'cisterna',   pesoSalida:null },
  { mat:'3301FKR', art:'Arcilla variada',  cliente:'Ibero-Clays',      acceso:'ACCESS_3 · 12:08',   bascula:'BP2 · 12:06',    minutos:117, almacen:'C06',        peso:'22.300 kg', estado:'Cargando',   tipo:'graneles',        pesoSalida:null },
  { mat:'4456DEF', art:'Caolín',           cliente:'Pacific Pioneer',  acceso:'ACCESS_1_2 · 11:55', bascula:'BASCULA1 · 11:53',minutos:130, almacen:'C07',       peso:'19.800 kg', estado:'En espera',  tipo:'cisterna',        pesoSalida:null },
  { mat:'1122ABC', art:'Fertilizante',     cliente:'Fertiberia',       acceso:'ACCESS_3 · 14:01',   bascula:'—',              minutos:4,   almacen:'—',          peso:'—',         estado:'Entrando',   tipo:'graneles',        pesoSalida:null },
];

function fmt(m){ return m<60?m+' min':Math.floor(m/60)+'h '+String(m%60).padStart(2,'0')+'m'; }

// Camiones que ya salieron del terminal (historial de la sesión) + vista activa.
let trucksHistory = [];
let estView = 'activos';

// Formatea un número como "13.460 kg"; interpreta un peso (string o número) a número.
function fmtKg(n){ return n==null?'—':Math.round(n).toLocaleString('es-ES')+' kg'; }
function _pesoNum(v){
  if (v==null) return null;
  const n = parseFloat(String(v).replace(/[^\d.,]/g,'').replace(/\./g,'').replace(',','.'));
  return isNaN(n) ? null : n;
}

function _truckColor(t) {
  if (t.pesoSalida) return { c:'#6B7280', bg:'#F3F4F6', bc:'#D1D5DB', tx:'#374151' };
  if (t.minutos < TRUCK_WARN_MIN)  return { c:'#16A34A', bg:'#DCFCE7', bc:'#86EFAC', tx:'#14532D' };
  if (t.minutos < TRUCK_ALERT_MIN) return { c:'#D97706', bg:'#FEF3C7', bc:'#FDE68A', tx:'#92400E' };
  if (t.minutos < TRUCK_CRIT_MIN)  return { c:'#EA580C', bg:'#FFF7ED', bc:'#FED7AA', tx:'#9A3412' };
  return { c:'#DC2626', bg:'#FEE2E2', bc:'#FCA5A5', tx:'#991B1B' };
}

function _truckNote(t) {
  if (t.pesoSalida) return null;
  if (t.minutos < TRUCK_ALERT_MIN) return null;
  if (t.tipo === 'cisterna') return 'Camión cisterna — posiblemente esperando asignación de pala';
  if (t.minutos >= TRUCK_CRIT_MIN) return 'Tiempo crítico sin salida — revisar asignación urgente';
  return 'Sin pesada de salida registrada — verificar estado';
}

function renderEst(data) {
  document.getElementById('estBody').innerHTML = data.map((t,i)=>{
    const sc = _truckColor(t);
    const isAlert = !t.pesoSalida && t.minutos >= TRUCK_ALERT_MIN;
    const note = _truckNote(t);
    const tipoIcon = t.tipo === 'cisterna' ? '<span title="Cisterna" style="font-size:10px;background:#EDE9FE;color:#7C3AED;border:1px solid #C4B5FD;border-radius:4px;padding:1px 5px;margin-left:5px">CST</span>' : '';
    return `<tr class="${isAlert?'row-alert truck-overtime':''}" onclick="toggleEst(${i})">
      <td><span class="matri">${t.mat}</span>${tipoIcon}${isAlert?'<span class="alert-blink"></span>':''}</td>
      <td style="color:var(--text2)">${t.art}</td>
      <td><span class="chip">${t.cliente}</span></td>
      <td class="td-mono">${t.acceso}</td>
      <td class="td-mono">${t.bascula}</td>
      <td><div class="progress-wrap"><span class="badge" style="background:${sc.bg};color:${sc.tx};border:1px solid ${sc.bc}">${fmt(t.minutos)}</span><div class="progress-bg"><div class="progress-fill" style="width:${Math.min(100,t.minutos/150*100)}%;background:${sc.c}"></div></div></div></td>
      <td class="td-mono">${t.almacen}</td>
      <td style="font-family:var(--mono);font-size:12px;font-weight:500">${t.peso}</td>
    </tr>
    <tr id="est-dd-${i}"><td colspan="8" style="padding:0">
      <div class="detail-drawer" id="est-drawer-${i}">
        <div><div class="dd-label">Matrícula</div><div class="dd-val" style="color:${sc.c}">${t.mat}</div></div>
        <div class="dd-sep"></div>
        <div><div class="dd-label">Tiempo en terminal</div><div class="dd-val" style="color:${sc.c}">${fmt(t.minutos)}</div></div>
        <div><div class="dd-label">Tipo vehículo</div><div class="dd-val">${t.tipo.charAt(0).toUpperCase()+t.tipo.slice(1)}</div></div>
        <div><div class="dd-label">Almacén</div><div class="dd-val">${t.almacen}</div></div>
        <div><div class="dd-label">Peso entrada</div><div class="dd-val">${t.peso}</div></div>
        ${note ? `<div class="dd-sep"></div><div style="grid-column:1/-1"><div class="dd-label">Aviso</div><div class="dd-val" style="color:${sc.c};font-weight:600">${note}</div></div>` : ''}
        <div class="dd-sep"></div>
        <div style="grid-column:1/-1;display:flex;gap:8px;align-items:flex-end;flex-wrap:wrap;margin-top:4px" onclick="event.stopPropagation()">
          <div>
            <div class="dd-label">Peso salida (kg)</div>
            <input id="estOut-${t.mat}" class="search" style="width:150px;box-sizing:border-box" placeholder="Ej: 6000" inputmode="numeric">
          </div>
          <button class="btn-primary" style="height:36px" onclick="event.stopPropagation();estRegisterExit('${t.mat}')">Registrar salida →</button>
          <span style="font-size:11px;color:var(--text3)">El camión pasará al historial de completados y se registrará la salida en el sistema.</span>
        </div>
      </div>
    </td></tr>`;
  }).join('');
}
function toggleEst(i) {
  const dd = document.getElementById('est-drawer-'+i);
  if (!dd) return;
  if (dd.classList.contains('open')) { dd.classList.remove('open'); }
  else { document.querySelectorAll('.detail-drawer.open').forEach(el=>el.classList.remove('open')); dd.classList.add('open'); }
}
function filterEst() {
  const q = document.getElementById('estSearch').value.toLowerCase();
  renderEst(trucks.filter(t=>t.mat.toLowerCase().includes(q)||t.art.toLowerCase().includes(q)||t.cliente.toLowerCase().includes(q)));
}
renderEst(trucks);
renderHist(trucksHistory);
estUpdateCounts();

// ── SIMULACIÓN EN VIVO — 1 min demo cada 3 s reales ──
let _simInterval = null;

function estStartClock() {
  if (_simInterval) return;
  _simInterval = setInterval(() => {
    // Pausa la simulación mientras hay un detalle abierto (p. ej. registrando la
    // salida): así el re-render no cierra el desplegable ni borra lo que escribes.
    if (document.querySelector('.detail-drawer.open')) return;
    trucks.forEach(t => { if (!t.pesoSalida && t._live) t.minutos++; });
    renderEst(trucks);
    computeTruckAlerts();
    if (typeof mapSyncAlarms === 'function') mapSyncAlarms();
  }, 1000);
}

function estToggleForm() {
  const f   = document.getElementById('estRegForm');
  const btn = document.getElementById('estRegBtn');
  const open = f.style.display !== 'none';
  f.style.display  = open ? 'none' : 'block';
  btn.textContent  = open ? '+ Registrar camión' : '✕ Cancelar';
}

async function estRegisterTruck() {
  const mat  = (document.getElementById('estRegMat').value  || '').trim().toUpperCase();
  const art  = (document.getElementById('estRegArt').value  || '').trim();
  const tipo = document.getElementById('estRegTipo').value;
  const pesoNum = _pesoNum(document.getElementById('estRegPeso').value);
  if (!mat || !art) { alert('Matrícula y artículo son obligatorios'); return; }

  const now  = new Date(DEMO_NOW);
  const hhmm = `${String(now.getHours()).padStart(2,'0')}:${String(now.getMinutes()).padStart(2,'0')}`;
  const almacen = tipo === 'cisterna' ? 'CISTERNA_3' : 'ALMACEN_X';

  const nuevo = {
    mat, art,
    cliente: 'Demo',
    acceso:  `ACCESS_1_1 · ${hhmm}`,
    bascula: '—',
    minutos: 0,
    almacen,
    peso:    pesoNum != null ? fmtKg(pesoNum) : '—',
    pesoEntradaNum: pesoNum,
    estado:  'Entrando',
    tipo,
    pesoSalida: null,
    _live: true,
  };

  // Guardar en backend si está disponible (y capturar el id para poder cerrar la estancia luego).
  if (typeof _apiOnline !== 'undefined' && _apiOnline) {
    try {
      const creada = await apiCreateEstancia({
        matricula: mat,
        material:  art,
        cliente:   'Demo',
        tipo,
        acceso:    `ACCESS_1_1 · ${hhmm}`,
        almacen,
        pesoEntrada: pesoNum,
      });
      if (creada && creada.id != null) nuevo._dbId = creada.id;
    } catch (e) {
      console.warn('[Estancias] No se pudo guardar en backend:', e.message);
    }
  }

  trucks.unshift(nuevo);
  renderEst(trucks);
  computeTruckAlerts();
  estUpdateCounts();
  estToggleForm();
  estStartClock();
  document.getElementById('estRegMat').value = '';
  document.getElementById('estRegArt').value = '';
  document.getElementById('estRegPeso').value = '';
}

// Registrar la salida de un camión: lo mueve al historial y persiste el cierre en Spring.
async function estRegisterExit(mat) {
  const t = trucks.find(x => x.mat === mat);
  if (!t) return;
  const inp = document.getElementById('estOut-' + mat);
  const salidaNum = _pesoNum(inp ? inp.value : null);
  if (salidaNum == null || salidaNum <= 0) { alert('Introduce un peso de salida válido'); return; }

  const entradaNum = t.pesoEntradaNum != null ? t.pesoEntradaNum : _pesoNum(t.peso);
  const netoNum = entradaNum != null ? Math.abs(entradaNum - salidaNum) : null;

  const now  = new Date(DEMO_NOW);
  const hhmm = `${String(now.getHours()).padStart(2,'0')}:${String(now.getMinutes()).padStart(2,'0')}`;

  // Persistir el cierre en Spring: registra la salida, resuelve la alarma y actualiza stock si procede.
  if (typeof _apiOnline !== 'undefined' && _apiOnline && t._dbId != null) {
    try {
      await apiUpdateEstancia(t._dbId, { estado: 'FINALIZADO', pesoSalida: salidaNum, salidaEn: 'now' });
      // Este camión acaba de mover material: sube en "Salidas de material" y baja del
      // muelle. Se repintan las dos gráficas del dashboard sin esperar al sondeo.
      if (typeof refrescarOperaciones === 'function') await refrescarOperaciones();
    } catch (e) {
      console.warn('[Estancias] No se pudo registrar la salida en backend:', e.message);
    }
  }

  // Mover del listado de activos al historial.
  const idx = trucks.indexOf(t);
  if (idx >= 0) trucks.splice(idx, 1);
  trucksHistory.unshift({
    mat: t.mat, art: t.art, cliente: t.cliente, almacen: t.almacen,
    peso: t.peso, pesoSalida: fmtKg(salidaNum), netoNum, _salidaHora: hhmm,
  });

  renderEst(trucks);
  renderHist(trucksHistory);
  computeTruckAlerts();
  estUpdateCounts();
}

function renderHist(data) {
  const body = document.getElementById('estHistBody');
  if (!body) return;
  if (!data.length) {
    body.innerHTML = '<tr><td colspan="8" style="text-align:center;color:var(--text3);padding:24px">Sin camiones completados todavía</td></tr>';
    return;
  }
  body.innerHTML = data.map(t => `<tr>
    <td><span class="matri">${t.mat}</span></td>
    <td style="color:var(--text2)">${t.art}</td>
    <td><span class="chip">${t.cliente}</span></td>
    <td class="td-mono">${t.almacen}</td>
    <td class="td-mono">${t.peso || '—'}</td>
    <td class="td-mono">${t.pesoSalida || '—'}</td>
    <td class="td-mono" style="font-weight:600">${t.netoNum != null ? fmtKg(t.netoNum) : '—'}</td>
    <td class="td-mono">${t._salidaHora || '—'}</td>
  </tr>`).join('');
}

function estSwitchView(v) {
  estView = v;
  const wa = document.getElementById('estWrapActivos'), wh = document.getElementById('estWrapHist');
  const ba = document.getElementById('estViewActivos'), bh = document.getElementById('estViewHist');
  if (wa) wa.style.display = v === 'activos' ? '' : 'none';
  if (wh) wh.style.display = v === 'hist' ? '' : 'none';
  if (ba) ba.className = v === 'activos' ? 'btn-primary' : 'btn-ghost';
  if (bh) bh.className = v === 'hist' ? 'btn-primary' : 'btn-ghost';
  if (v === 'hist') renderHist(trucksHistory);
}

function estUpdateCounts() {
  const a = document.getElementById('estCountActivos'), h = document.getElementById('estCountHist');
  if (a) a.textContent = '(' + trucks.length + ')';
  if (h) h.textContent = '(' + trucksHistory.length + ')';
}

// ── TRUCK ALERT ENGINE ──
function _demoTimeStr(offsetMin) {
  const d = new Date(DEMO_NOW.getTime() - offsetMin * 60000);
  return `${String(d.getDate()).padStart(2,'0')}/${String(d.getMonth()+1).padStart(2,'0')}/${String(d.getFullYear()).slice(2)} ${String(d.getHours()).padStart(2,'0')}:${String(d.getMinutes()).padStart(2,'0')}`;
}

function computeTruckAlerts() {
  // Remove stale truck alerts first
  for (let i = ALARMAS_DATA.length - 1; i >= 0; i--) {
    if (ALARMAS_DATA[i]._fromTruck) ALARMAS_DATA.splice(i, 1);
  }

  trucks
    .filter(t => !t.pesoSalida && t.minutos >= TRUCK_ALERT_MIN)
    .forEach(t => {
      const sev = t.minutos >= TRUCK_CRIT_MIN ? 'alta' : 'media';
      let susp;
      if (t.tipo === 'cisterna') {
        const alarmedMachines = new Set(
          ALARMAS_DATA.filter(a => a.sev === 'critica' || a.sev === 'alta').map(a => a.maq.toUpperCase())
        );
        const palasDisp = (typeof DEVICES !== 'undefined' ? DEVICES : [])
          .filter(d => d.type === 'MAQN' && !alarmedMachines.has(d.label.toUpperCase()))
          .map(d => d.label)
          .filter((v, i, arr) => arr.indexOf(v) === i);
        const palasStr = palasDisp.length
          ? `Palas operativas sin alerta: ${palasDisp.join(', ')}`
          : 'Sin palas disponibles sin alerta activa';
        susp = `Camión cisterna — posiblemente esperando asignación de pala. ${palasStr}`;
      } else {
        susp = `Sin pesada de salida registrada`;
      }
      const existing = ALARMAS_DATA.find(a => a.id === `TRK-${t.mat}`);
      ALARMAS_DATA.unshift({
        id:  `TRK-${t.mat}`,
        sev,
        tipo: 'Camión',
        maq:  t.mat,
        desc: `${t.cliente} · ${t.art} · ${fmt(t.minutos)} en terminal sin salida. ${susp}.`,
        t:    _demoTimeStr(t.minutos),
        dur:  fmt(t.minutos),
        ack:  false,
        _fromTruck: true,
        _new: !_seenAlarms.has(`TRK-${t.mat}`)
      });
    });

  // Update estancias sidebar badge
  const count = trucks.filter(t => !t.pesoSalida && t.minutos >= TRUCK_ALERT_MIN).length;
  const estBadge = document.querySelector('#si-estancias .sb-badge');
  if (estBadge) { estBadge.textContent = count || ''; estBadge.style.display = count ? '' : 'none'; }

  // Refresh alarms view if visible
  if (typeof alarmasRender === 'function') alarmasRender();
}

// ── CAMPAS DATA ──
const MONTHS=['Ene','Feb','Mar','Abr','May','Jun','Jul','Ago','Sep','Oct','Nov','Dic'];
const CURRENT=2;
const campas=[
  {id:'MUELLE',capM3:150000,capT:150000,ocup:79500,mats:['Arcilla','Coque','Feldespato','Trigo','NPK'],cliente:'—',turno:'Mañana',accesos:'ACC_M1, ACC_M2',hist:[48,51,53,null,null,null,null,null,null,null,null,null]},
  {id:'C06',capM3:185000,capT:150000,ocup:106500,mats:['Arcilla variada','Caolín','Feldespato'],cliente:'Varios',turno:'Mañana',accesos:'ACC_C4',hist:[62,67,71,null,null,null,null,null,null,null,null,null]},
  {id:'C07',capM3:90000,capT:80000,ocup:49600,mats:['Caolín','Arcilla (Pacific Pioneer)'],cliente:'Pacific Pioneer',turno:'Noche',accesos:'ACC_C3',hist:[55,58,62,null,null,null,null,null,null,null,null,null]},
  {id:'C09',capM3:180000,capT:20000,ocup:8800,mats:['Arcilla variada','Feldespato','Caolín'],cliente:'Pacific Pioneer',turno:'Mañana',accesos:'ACC_C2',hist:[36,41,44,null,null,null,null,null,null,null,null,null]},
  {id:'C12',capM3:70410,capT:55000,ocup:48400,mats:['Caolín','Arcilla TT2022','Lady Esma'],cliente:'Ibero-Clays',turno:'Tarde',accesos:'ACC_C1',hist:[77,83,88,null,null,null,null,null,null,null,null,null]},
  {id:'C14',capM3:49000,capT:45000,ocup:40950,mats:['Coque (Action Trader, Montreal)'],cliente:'Cementos Unión',turno:'Tarde',accesos:'ACC_C7',hist:[82,88,91,null,null,null,null,null,null,null,null,null]},
  {id:'C16',capM3:11100,capT:10000,ocup:5500,mats:['Talco','Feldespato F-7000','Arcilla AP-5'],cliente:'Ibero-Clays',turno:'Mañana',accesos:'ACC_C6',hist:[40,48,55,null,null,null,null,null,null,null,null,null]},
  {id:'C17',capM3:28800,capT:35000,ocup:13650,mats:['Arcilla variada','Cielo di Monaco'],cliente:'Ibero-Clays',turno:'Tarde',accesos:'ACC_C5',hist:[null,36,39,null,null,null,null,null,null,null,null,null]},
];

function getCampaColor(v){
  if(v===null) return null;
  if(v<30) return {bar:'#2563EB',bg:'#DBEAFE',text:'#1E40AF',label:'Bajo'};
  if(v<60) return {bar:'#16A34A',bg:'#DCFCE7',text:'#14532D',label:'Normal'};
  if(v<85) return {bar:'#D97706',bg:'#FEF3C7',text:'#92400E',label:'Atención'};
  return   {bar:'#DC2626',bg:'#FEE2E2',text:'#991B1B',label:'Crítico'};
}

function renderCampas(){
  document.getElementById('campaGrid').innerHTML = campas.map(c=>{
    const pct=c.hist[CURRENT]; const s=getCampaColor(pct);
    return `<div class="campa-card" id="camp-${c.id}" onclick="selectCampa('${c.id}')">
      <div style="display:flex;align-items:flex-start;justify-content:space-between;margin-bottom:2px">
        <div class="campa-name">${c.id}</div>
        ${s?`<span class="badge" style="background:${s.bg};color:${s.text}">${s.label}</span>`:''}
      </div>
      <div class="campa-cap">${(c.capM3/1000).toFixed(0)}k m³ · ${(c.capT/1000).toFixed(0)}k T</div>
      <div class="campa-bar-bg"><div class="campa-bar-fill" style="width:${pct??0}%;background:${s?.bar??'var(--surface2)'}"></div></div>
      <div class="campa-footer">
        <span class="campa-pct" style="color:${s?.text??'var(--text3)'}">${pct!=null?pct+'%':'—'}</span>
        <span class="campa-tons">${(c.ocup/1000).toFixed(1)}k T</span>
      </div>
    </div>`;
  }).join('');
}

function selectCampa(id){
  campas.forEach(c=>document.getElementById('camp-'+c.id)?.classList.remove('selected'));
  const panel=document.getElementById('campaDetail');
  const c=campas.find(x=>x.id===id);
  if(!c){panel.className='detail-panel';return}
  document.getElementById('camp-'+id).classList.add('selected');
  const pct=c.hist[CURRENT];const s=getCampaColor(pct);
  const ene=c.hist[0],feb=c.hist[1],mar=c.hist[2];
  const firstVal=ene??feb; const trend=(firstVal!=null&&mar!=null)?(mar-firstVal):null;
  const proj=(trend!=null&&mar!=null)?Math.min(100,mar+Math.round(trend/2)):null;
  panel.innerHTML=`
    <div class="dp-header">
      <div class="dp-badge">${c.id.slice(0,2)}</div>
      <div><div class="dp-title">Campa ${c.id}</div><div class="dp-sub">${c.mats.slice(0,3).join(' · ')}${c.mats.length>3?' …':''}</div></div>
      ${s?`<span class="badge" style="background:${s.bg};color:${s.text};margin-left:4px">${s.label} · ${pct}%</span>`:''}
      <button class="close-btn" onclick="closePanel()">✕ Cerrar</button>
    </div>
    <div class="dp-body">
      <div>
        <div class="dp-col-title">Capacidad</div>
        <div class="dp-row"><span class="dp-label">Superficie</span><span class="dp-val">${(c.capM3/1000).toFixed(0)}k m³</span></div>
        <div class="dp-row"><span class="dp-label">Cap. máxima</span><span class="dp-val">${(c.capT/1000).toFixed(0)}k T</span></div>
        <div class="dp-row"><span class="dp-label">Ocupación actual</span><span class="dp-val">${(c.ocup/1000).toFixed(1)}k T</span></div>
        <div class="dp-row" style="margin-top:6px"><span class="dp-label">% actual</span><span style="font-size:22px;font-weight:700;color:${s?.text??'var(--text3)'};font-family:var(--mono)">${pct!=null?pct+'%':'—'}</span></div>
        <div class="campa-bar-bg" style="margin-top:10px;height:5px"><div class="campa-bar-fill" style="width:${pct??0}%;background:${s?.bar??'var(--surface2)'}"></div></div>
      </div>
      <div>
        <div class="dp-col-title">Operación</div>
        <div class="dp-row"><span class="dp-label">Cliente</span><span class="dp-val">${c.cliente}</span></div>
        <div class="dp-row"><span class="dp-label">Turno</span><span class="dp-val">${c.turno}</span></div>
        <div class="dp-row"><span class="dp-label">Accesos</span><span class="dp-val">${c.accesos}</span></div>
        <div style="margin-top:10px;font-size:10px;font-weight:600;letter-spacing:.07em;text-transform:uppercase;color:var(--text3);margin-bottom:6px">Materiales</div>
        <div>${c.mats.map(m=>`<span class="mat-tag">${m}</span>`).join('')}</div>
      </div>
      <div>
        <div class="dp-col-title">Evolución Q1</div>
        <div class="month-chips">
          ${[{m:'Ene',v:ene},{m:'Feb',v:feb},{m:'Mar',v:mar}].map(x=>{const xs=getCampaColor(x.v);return `<div class="month-chip"><div class="m-label">${x.m}</div><div class="m-pct" style="color:${xs?.text??'var(--text3)'}">${x.v!=null?x.v+'%':'—'}</div></div>`;}).join('')}
        </div>
        <div class="dp-row"><span class="dp-label">Tendencia Q1</span><span style="font-weight:600;color:${trend>0?'var(--red-text)':trend<0?'var(--green-text)':'var(--text2)'}">${trend!=null?(trend>0?'▲ +':'▼ ')+Math.abs(trend)+'pp':'—'}</span></div>
        <div class="dp-row" style="margin-top:3px"><span class="dp-label">Proyección abr.</span><span class="dp-val">${proj!=null?proj+'% est.':'—'}</span></div>
      </div>
    </div>`;
  panel.className='detail-panel open';
  panel.scrollIntoView({behavior:'smooth',block:'nearest'});
}
function closePanel(){
  campas.forEach(c=>document.getElementById('camp-'+c.id)?.classList.remove('selected'));
  document.getElementById('campaDetail').className='detail-panel';
}
function renderTimeline(){
  const headRow=document.querySelector('#tlHead tr');
  MONTHS.forEach(m=>{const th=document.createElement('th');th.textContent=m;headRow.appendChild(th);});
  document.getElementById('tlBody').innerHTML=campas.map(c=>`
    <tr onclick="selectCampa('${c.id}')" style="cursor:pointer">
      <td>${c.id}</td>
      ${c.hist.map((v,i)=>{
        const isFuture=i>CURRENT,isEmpty=v===null&&!isFuture;
        const s=getCampaColor(v);
        const label=v!=null&&!isFuture&&v>=35?v+'%':'';
        let cls='seg'+(isFuture||isEmpty?' empty':'');
        const bg=(!isFuture&&!isEmpty&&s)?`background:${s.bg};color:${s.text};`:'';
        return `<td><span class="${cls}" style="${bg}">${label}</span></td>`;
      }).join('')}
    </tr>`).join('');
  const totals=MONTHS.map((_,i)=>{const vals=campas.map(c=>c.hist[i]).filter(v=>v!=null);return vals.length?Math.round(vals.reduce((a,b)=>a+b,0)/vals.length):null;});
  const tfoot=document.getElementById('tlFoot');
  totals.forEach((v,i)=>{
    const isFuture=i>CURRENT,s=getCampaColor(v);
    const label=v!=null&&!isFuture?v+'%':'';
    const cls='seg seg-total'+(isFuture||v===null?' empty':'');
    const bg=(!isFuture&&v!=null&&s)?`background:${s.bg};color:${s.text}`:'' ;
    const td=document.createElement('td');
    td.innerHTML=`<span class="${cls}" style="${bg}">${label}</span>`;
    tfoot.appendChild(td);
  });
}
renderCampas();
renderTimeline();

// ── BUQUES ──
const BUQUES_STATIC = [
  {n:'MANNA',          sub:'Clinker · N-1',    jornadas:3, pct:34, tons:'8.500', total:'25.000', cls:'bb-red',   fill:'#DC2626', jornadasTotal:15, jornadasDiarias:4, prioridad:true,  manos:['pala','pala','grua']        },
  {n:'SEA BRAVERY',    sub:'Trigo rum. · S-2', jornadas:1, pct:78, tons:'14.040',total:'18.000', cls:'bb-green', fill:'#16A34A', jornadasTotal:9,  jornadasDiarias:3, prioridad:false, manos:['pala','grua']               },
  {n:'SIDER HAR.',     sub:'Feldespato · E-1', jornadas:5, pct:12, tons:'3.600', total:'30.000', cls:'bb-amber', fill:'#D97706', jornadasTotal:18, jornadasDiarias:3, prioridad:false, manos:['grua','grua']               },
  {n:'FEDERAL COL.',   sub:'Trigo can. · S-3', jornadas:4, pct:55, tons:'19.250',total:'35.000', cls:'bb-amber', fill:'#D97706', jornadasTotal:12, jornadasDiarias:4, prioridad:false, manos:['pala','pala','pala','grua']  },
  {n:'WHARFE RIVER',   sub:'Alumina · E-2',    jornadas:2, pct:41, tons:'12.300',total:'30.000', cls:'bb-blue',  fill:'#2563EB', jornadasTotal:10, jornadasDiarias:3, prioridad:false, manos:['grua','grua','grua']        },
  {n:'NEW ISLAND',     sub:'Arcilla · N-2',    jornadas:1, pct:88, tons:'17.600',total:'20.000', cls:'bb-green', fill:'#16A34A', jornadasTotal:8,  jornadasDiarias:4, prioridad:false, manos:['pala','pala']               },
  {n:'ASTRO VEGA',     sub:'Trigo pol. · S-4', jornadas:6, pct:22, tons:'7.700', total:'35.000', cls:'bb-red',   fill:'#DC2626', jornadasTotal:20, jornadasDiarias:4, prioridad:false, manos:['pala','grua','grua']        },
  {n:'JNS PROSPERITY', sub:'Trigo lit. · E-3', jornadas:3, pct:63, tons:'14.490',total:'23.000', cls:'bb-gray',  fill:'#6B7280', jornadasTotal:12, jornadasDiarias:4, prioridad:false, manos:['pala','pala','grua']        },
  {n:'TURGUT SAHIN',   sub:'Azufre · E-4',     jornadas:2, pct:70, tons:'17.500',total:'25.000', cls:'bb-amber', fill:'#D97706', jornadasTotal:8,  jornadasDiarias:4, prioridad:true,  manos:['grua','grua']               },
  {n:'KAREWOOD STAR',  sub:'Arcilla · N-3',    jornadas:2, pct:47, tons:'9.400', total:'20.000', cls:'bb-blue',  fill:'#2563EB', jornadasTotal:9,  jornadasDiarias:3, prioridad:false, manos:['pala','pala','grua']        },
  {n:'LADY ESMA',      sub:'Caolín · S-5',     jornadas:1, pct:91, tons:'27.300',total:'30.000', cls:'bb-green', fill:'#16A34A', jornadasTotal:8,  jornadasDiarias:3, prioridad:true,  manos:['pala','grua','grua']        },
  {n:'NORDIC DALIAN',  sub:'Arcilla · E-5',    jornadas:7, pct:18, tons:'5.400', total:'30.000', cls:'bb-red',   fill:'#DC2626', jornadasTotal:20, jornadasDiarias:4, prioridad:false, manos:['pala','grua']               },
  {n:'ATLANTIC HOR.',  sub:'Caolín · S-6',     jornadas:3, pct:60, tons:'16.200',total:'27.000', cls:'bb-amber', fill:'#D97706', jornadasTotal:12, jornadasDiarias:3, prioridad:false, manos:['pala','pala','grua']        },
];

let BUQUES_MANUAL = [];

// Rendimiento por buque calculado desde la API (/seguimiento). null = usar demo estático.
let REND_DB = null;

const JORNADAS_DEF = [
  { idx:1, label:'1ª Jornada', range:'06:00–12:00', startH:6,  endH:12 },
  { idx:2, label:'2ª Jornada', range:'12:00–18:00', startH:12, endH:18 },
  { idx:3, label:'3ª Jornada', range:'18:00–00:00', startH:18, endH:24 },
  { idx:4, label:'4ª Jornada', range:'00:00–06:00', startH:0,  endH:6  },
];

// Puente con el enum `franja_horaria` del backend. El orden del enum es el de trabajo
// dentro del día, así que coincide con el índice de JORNADAS_DEF.
const FRANJA_A_SLOT = { MANANA:1, TARDE:2, NOCHE:3, MADRUGADA:4 };
const SLOT_A_FRANJA = ['MANANA', 'TARDE', 'NOCHE', 'MADRUGADA'];

// Colores de la desviación entre fin previsto y proyectado, según el nivel que calcula
// el backend: adelantado o en plazo, +1 jornada, +2 o más.
const NIVEL_DESVIACION = {
  ADELANTADO: { color:'#16A34A', bg:'#DCFCE7', label:'En plazo' },
  AJUSTADO:   { color:'#B45309', bg:'#FEF3C7', label:'+1 jornada' },
  RETRASADO:  { color:'#DC2626', bg:'#FEE2E2', label:'Retrasado' },
};

/** Fecha (YYYY-MM-DD) sin pasar por UTC: toISOString desplazaría el día. */
function ymdLocal(d) {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

/** Formatea un ISO del backend como "jue 14 may · 18:00". */
function fmtFinJornada(iso) {
  if (!iso) return '—';
  const d = new Date(iso);
  if (isNaN(d)) return '—';
  const dia = d.toLocaleDateString('es-ES', { weekday:'short', day:'numeric', month:'short' });
  const hora = String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0');
  return `${dia} · ${hora}`;
}

/**
 * Jornada que corre AHORA, con el reloj real del navegador.
 *
 * <p>Antes salía de DEMO_NOW (una fecha fija del demo), así que el turno "en curso"
 * era siempre el mismo y no coincidía con el que calcula el backend, que sí usa la hora
 * real. El resto del demo (tiempos de camiones) sigue con DEMO_NOW a propósito: eso son
 * datos de atrezo, pero la jornada activa tiene que ser la de verdad.
 */
function getCurrentJornada() {
  const ahora = new Date();
  const h = ahora.getHours(), m = ahora.getMinutes();
  const totalMin = h * 60 + m;
  const ordered = [
    { idx:1, startMin:6*60,  endMin:12*60 },
    { idx:2, startMin:12*60, endMin:18*60 },
    { idx:3, startMin:18*60, endMin:24*60 },
    { idx:4, startMin:0,     endMin:6*60  },
  ];
  for (const s of ordered) {
    if (totalMin >= s.startMin && totalMin < s.endMin) {
      const elapsed = totalMin - s.startMin;
      return { idx:s.idx, elapsed, total:360, pct:Math.round(elapsed/360*100) };
    }
  }
  return { idx:4, elapsed:totalMin, total:360, pct:Math.round(totalMin/360*100) };
}

let _selectedBuqueImo = null;

function _flagEmoji(iso2) {
  if (!iso2 || iso2.length !== 2) return '🏳';
  return String.fromCodePoint(...[...iso2.toUpperCase()].map(c => 0x1F1E6 - 65 + c.charCodeAt(0)));
}

function renderAllBuques() {
  const strip = document.getElementById('buqueStrip');
  if (!strip) return;

  // Con backend disponible, las tarjetas muestran los MISMOS buques que la gráfica
  // T/jornada: los de la base de datos (BUQUES_MANUAL). Nada de demo estático.
  if (typeof _apiOnline !== 'undefined' && _apiOnline && BUQUES_MANUAL.length) {
    const items = BUQUES_MANUAL.slice().sort((a, b) => (b.pct || 0) - (a.pct || 0));
    strip.innerHTML = items.map(b => {
      const nombre = b.n || b.nombre || '—';
      const cargo  = b.cargo || b.carga || '—';
      const berth  = b.berth || b.muelle || '';
      const manos  = b.manos || [];
      const mp = manos.filter(m => m === 'pala').length;
      const mg = manos.filter(m => m === 'grua').length;
      const manosLine = (mp || mg)
        ? `<div class="buque-manos">${[mp ? `${mp} pala${mp > 1 ? 's' : ''}` : null, mg ? `${mg} grúa${mg > 1 ? 's' : ''}` : null].filter(Boolean).join(' · ')}</div>`
        : '';
      const pct   = b.pct != null ? b.pct : 0;
      const done  = Math.round(b.doneTons || 0);
      const total = Math.round(b.totalTons || 0);
      const clr   = pct >= 85 ? '#16A34A' : pct >= 60 ? '#2563EB' : pct >= 30 ? '#D97706' : '#DC2626';
      // Pasarse del manifiesto tiene color propio para que no se confunda con "terminado".
      const barra = b.sobrecumple ? '#7C3AED' : clr;
      const badge = b.jornadasEst != null
        ? `~${b.jornadasEst} jornada${b.jornadasEst !== 1 ? 's' : ''} rest.`
        : 'Pendiente 1ª jornada';
      return `<div class="buque-cell" onclick="openManualBuque('${b.id}')" style="position:relative">
        <button class="buque-del-btn" title="Eliminar buque"
                onclick="event.stopPropagation();deleteBuqueDb(${b._dbId},'${String(nombre).replace(/'/g, "\\'")}')">×</button>
        <div class="buque-name">${nombre}</div>
        <div class="buque-sub">${cargo}${berth ? ' · ' + berth : ''}</div>
        ${manosLine}
        <div class="buque-badge bb-blue">${badge}</div>
        <div class="buque-prog-bg"><div class="buque-prog-fill" style="width:${Math.min(100, pct)}%;background:${barra}"></div></div>
        <div class="buque-tons">${done.toLocaleString('es-ES')} T / ${total.toLocaleString('es-ES')} T</div>
        <div class="buque-pct" style="color:${barra}">${pct}%${b.sobrecumple ? ' ↑' : ''}</div>
      </div>`;
    }).join('');
    return;
  }

  // Modo offline / demo: comportamiento original (estáticos + manuales).
  const allItems = [
    ...BUQUES_STATIC.map((b, i) => ({ type:'static', key:i, prioridad:b.prioridad, pct:b.pct })),
    ...BUQUES_MANUAL.map(b => ({
      type:'manual', key:b.id, prioridad:b.prioridad,
      pct: Math.round(b.jornadasCompletadas / b.jornadasTotal * 100),
    })),
  ].sort((a, b) => (b.prioridad ? 1:0) - (a.prioridad ? 1:0) || b.pct - a.pct);

  strip.innerHTML = allItems.map(item => {
    if (item.type === 'static') {
      const b = BUQUES_STATIC[item.key];
      const prioClass = b.prioridad ? ' buque-cell-priority' : '';
      const curJ = getCurrentJornada();
      const jm = b.manosPorJornada?.[curJ.idx] || null;
      const baseManos = b.manos || [];
      const mp = jm ? jm.palas : baseManos.filter(m=>m==='pala').length;
      const mg = jm ? jm.gruas : baseManos.filter(m=>m==='grua').length;
      const manosLine = (mp||mg) ? `<div class="buque-manos">${[mp?`${mp} pala${mp>1?'s':''}`:null, mg?`${mg} grúa${mg>1?'s':''}`:null].filter(Boolean).join(' · ')}</div>` : '';
      return `<div class="buque-cell${prioClass}" onclick="openStaticBuque(${item.key})">
        ${b.prioridad ? '<div class="buque-prioridad">⚡ PRIORIDAD</div>' : ''}
        <div class="buque-name">${b.n}</div>
        <div class="buque-sub">${b.sub}</div>
        ${manosLine}
        <div class="buque-badge ${b.cls}">${b.jornadas} jornada${b.jornadas>1?'s':''} rest.</div>
        <div class="buque-prog-bg"><div class="buque-prog-fill" style="width:${b.pct}%;background:${b.fill}"></div></div>
        <div class="buque-tons">${b.tons} T / ${b.total} T</div>
        <div class="buque-pct" style="color:${b.fill}">${b.pct}%</div>
      </div>`;
    } else {
      const b = BUQUES_MANUAL.find(x => x.id === item.key);
      if (!b) return '';
      const pct = Math.round(b.jornadasCompletadas / b.jornadasTotal * 100);
      const doneTons = Math.round(b.toneladas * pct / 100);
      const clr = b.prioridad ? '#DC2626' : '#2563EB';
      const prioClass = b.prioridad ? ' buque-cell-priority' : '';
      const curJ = getCurrentJornada();
      const jm = b.manosPorJornada?.[curJ.idx] || null;
      const baseManos = b.manos || [];
      const mp = jm ? jm.palas : baseManos.filter(m=>m==='pala').length;
      const mg = jm ? jm.gruas : baseManos.filter(m=>m==='grua').length;
      const manosLine = (mp||mg) ? `<div class="buque-manos">${[mp?`${mp} pala${mp>1?'s':''}`:null, mg?`${mg} grúa${mg>1?'s':''}`:null].filter(Boolean).join(' · ')}</div>` : '';
      return `<div class="buque-cell${prioClass}" onclick="openManualBuque('${b.id}')">
        ${b.prioridad ? '<div class="buque-prioridad">⚡ PRIORIDAD</div>' : ''}
        <div class="buque-name">${b.nombre}</div>
        <div class="buque-sub">${b.carga} · ${b.muelle}</div>
        ${manosLine}
        <div class="buque-badge ${b.prioridad?'bb-red':'bb-blue'}">${b.jornadasTotal - b.jornadasCompletadas} jornadas rest.</div>
        <div class="buque-prog-bg"><div class="buque-prog-fill" style="width:${pct}%;background:${clr}"></div></div>
        <div class="buque-tons">${doneTons.toLocaleString('es-ES')} T / ${b.toneladas.toLocaleString('es-ES')} T</div>
        <div class="buque-pct" style="color:${clr}">${pct}%</div>
      </div>`;
    }
  }).join('');
}

async function loadBuques() {
  try {
    const resp = await fetch('/api/buques', { signal: AbortSignal.timeout(2500) });
    if (!resp.ok) throw new Error('no api');
    const list = await resp.json();
    // API available: show api vessels + static
    renderAllBuques();
  } catch {
    renderAllBuques();
  }
}

function toggleBuqueForm() {
  const form = document.getElementById('buqueAddForm');
  const btn  = document.getElementById('buqueAddBtn');
  const open = form.style.display !== 'none' && form.style.display !== '';
  form.style.display = open ? 'none' : 'block';
  btn.textContent = open ? '+ Añadir buque en puerto' : '✕ Cerrar';
  if (!open) {
    toggleBuqueTab('manual');
    setTimeout(() => document.getElementById('bqNombre')?.focus(), 50);
  }
}

function toggleBuqueTab(tab) {
  const isManual = tab === 'manual';
  document.getElementById('bqFormManual').style.display = isManual ? '' : 'none';
  document.getElementById('bqFormImo').style.display    = isManual ? 'none' : '';
  document.getElementById('bqTabManual').classList.toggle('active', isManual);
  document.getElementById('bqTabImo').classList.toggle('active', !isManual);
  if (!isManual) setTimeout(() => document.getElementById('bqImoInput')?.focus(), 50);
}

function searchBuqueByImo() {
  const imo = (document.getElementById('bqImoInput')?.value || '').trim().replace(/\D/g, '');
  if (!imo) { alert('Introduce un número IMO válido (solo dígitos).'); return; }
  toggleBuqueForm();
  // Try the API first; if unavailable, show VesselFinder map directly
  _selectedBuqueImo = imo;
  fetch('/api/buques/' + imo, { signal: AbortSignal.timeout(2500) })
    .then(r => { if (!r.ok) throw new Error(); return r.json(); })
    .then(showBuqueDetail)
    .catch(() => showBuqueDetailByImo(imo));
}

function showBuqueDetailByImo(imo) {
  document.getElementById('opsMainView').style.display = 'none';
  const view = document.getElementById('opsVesselView');
  view.style.display = 'flex';
  view.innerHTML = `
    <div class="card">
      <div class="card-header">
        <div style="display:flex;align-items:center;gap:8px">
          <button class="btn-ghost" onclick="closeBuqueDetail()" style="font-size:12px;padding:5px 13px">← Buques en puerto</button>
          <span style="font-size:11px;color:var(--text3)">Consulta en tiempo real · VesselFinder</span>
        </div>
        <span style="font-family:var(--mono);font-size:11px;color:var(--text2);background:var(--surface2);border:1px solid var(--border);border-radius:6px;padding:3px 10px">IMO ${imo}</span>
      </div>
      <div style="padding:0 16px 16px">
        <iframe
          src="https://www.vesselfinder.com/aismap?zoom=8&imo=${imo}&names=true&show_track=true&fleet_hide_old_positions=true"
          width="100%" height="580"
          style="border:none;border-radius:10px;border:1px solid var(--border);display:block"
          loading="lazy" allowfullscreen></iframe>
      </div>
    </div>`;
}

async function addBuqueManual() {
  const nombre = (document.getElementById('bqNombre')?.value || '').trim().toUpperCase();
  const carga  = (document.getElementById('bqCarga')?.value  || '').trim();
  const muelle = (document.getElementById('bqMuelle')?.value || '').trim();
  const toneladas     = parseInt(document.getElementById('bqToneladas')?.value)     || 0;
  const jornadasTotal = parseInt(document.getElementById('bqJornadasTotal')?.value) || 0;
  const jornadasDiarias = parseInt(document.getElementById('bqJornadasDia')?.value) || 3;
  const prioridad  = document.getElementById('bqPrioridad')?.checked || false;
  const numPalas   = Math.max(0, parseInt(document.getElementById('bqNumPalas')?.value) || 0);
  const numGruas   = Math.max(0, parseInt(document.getElementById('bqNumGruas')?.value) || 0);
  const manos      = [...Array(numPalas).fill('pala'), ...Array(numGruas).fill('grua')];
  if (!nombre || !carga || !muelle || !toneladas || !jornadasTotal) {
    alert('Completa los campos obligatorios: nombre, carga, muelle, toneladas y jornadas.');
    return;
  }
  // Persistir en Spring. Sin esto el buque solo vivía en memoria y el sondeo de
  // apiLoadAll (que reasigna BUQUES_MANUAL con lo que hay en BD) lo borraba a los 30 s.
  if (typeof _apiOnline !== 'undefined' && _apiOnline) {
    try {
      const creado = await apiCreateBuque({
        nombre, tipoCarga: carga, muelle, jornadasDiarias, estado: 'OPERATIVO',
        // El campo "toneladas" del formulario ya tiene destino en BD (buque.total_ton),
        // que es el total contra el que se calcula pendiente y % de avance.
        totalTon: toneladas || null,
      });
      // Manos declaradas en el alta: se imputan a cada jornada del buque.
      if (manos.length) {
        const palas = numPalas, gruas = numGruas;
        await Promise.all(
          JORNADAS_DEF.slice(0, jornadasDiarias).map(s =>
            apiUpdateManos(creado.id, s.idx, palas, gruas))
        );
      }
      toggleBuqueForm();
      ['bqNombre','bqCarga','bqMuelle','bqToneladas','bqJornadasTotal'].forEach(id => { const el=document.getElementById(id); if(el) el.value=''; });
      document.getElementById('bqPrioridad').checked = false;
      document.getElementById('bqJornadasDia').value = '3';
      document.getElementById('bqNumPalas').value = '0';
      document.getElementById('bqNumGruas').value = '0';
      // Recarga desde BD: repuebla BUQUES_MANUAL con la forma que espera el render.
      await apiLoadAll();
      return;
    } catch (e) {
      alert('No se pudo guardar el buque: ' + e.message);
      return;
    }
  }

  const id = 'BMAN-' + String(BUQUES_MANUAL.length + 1).padStart(3, '0');
  BUQUES_MANUAL.push({ id, nombre, carga, muelle, toneladas, jornadasTotal, jornadasDiarias, prioridad, manos, jornadasCompletadas:0 });
  toggleBuqueForm();
  ['bqNombre','bqCarga','bqMuelle','bqToneladas','bqJornadasTotal'].forEach(id => { const el=document.getElementById(id); if(el) el.value=''; });
  document.getElementById('bqPrioridad').checked = false;
  document.getElementById('bqJornadasDia').value = '3';
  document.getElementById('bqNumPalas').value = '0';
  document.getElementById('bqNumGruas').value = '0';
  renderAllBuques();
}

// Keep addBuque as no-op (legacy, API not used in offline mode)
async function addBuque() { addBuqueManual(); }

// Borra un buque de la BD y repinta desde la API. Requiere rol ADMIN.
async function deleteBuqueDb(dbId, nombre) {
  if (dbId == null) return;
  if (!confirm(`¿Eliminar el buque ${nombre}?\n\nSe borrarán también sus manos y descargas por jornada. Esta acción no se puede deshacer.`)) return;
  try {
    await apiDeleteBuque(dbId);
  } catch (e) {
    if (e.status === 403)      alert('Necesitas rol ADMIN para eliminar buques. Entra como admin@psc.es.');
    else if (e.status === 409) alert(e.message);   // p. ej. tiene inspecciones asociadas
    else                       alert('No se pudo eliminar el buque: ' + e.message);
    return;
  }
  await apiLoadAll();
}

let _openBuqueRef = null;

function _initMPJ(b) {
  if (b.manosPorJornada) return;
  const mp = (b.manos||[]).filter(m=>m==='pala').length;
  const mg = (b.manos||[]).filter(m=>m==='grua').length;
  b.manosPorJornada = {};
  JORNADAS_DEF.slice(0, b.jornadasDiarias||4).forEach(s => { b.manosPorJornada[s.idx] = {palas:mp, gruas:mg}; });
}

function openStaticBuque(idx) {
  const b = BUQUES_STATIC[idx];
  if (!b) return;
  _openBuqueRef = { type:'static', key:idx };
  _initMPJ(b);
  const totalTons = parseInt(b.total.replace(/\./g, '')) || 0;
  const doneTons  = parseInt(b.tons.replace(/\./g, ''))  || 0;
  const jornadasDone = b.jornadasTotal - b.jornadas;
  const tonsPerJornada = Math.round(totalTons / b.jornadasTotal);
  renderBuqueDetailView({
    nombre: b.n, carga: b.sub.split('·')[0].trim(),
    muelle: (b.sub.split('·')[1] || '').trim(),
    totalTons, doneTons, remainTons: totalTons - doneTons, pct: b.pct,
    tonsPerJornada, jornadasTotal: b.jornadasTotal, jornadasDone,
    jornadasRestantes: b.jornadas, jornadasDiarias: b.jornadasDiarias,
    prioridad: b.prioridad, fill: b.fill, manosPorJornada: b.manosPorJornada,
  });
}

async function openManualBuque(id) {
  const b = BUQUES_MANUAL.find(x => x.id === id);
  if (!b) return;
  _openBuqueRef = { type:'manual', key:id };
  _initMPJ(b);

  const jornadasDiarias = b.jornadasDiarias || 4;
  let data;
  if (b._dbId != null) {
    // Buque de la base de datos: el estado completo viene de /seguimiento. Se relee al
    // abrir la ficha para no pintar lo que quedó cacheado en el último sondeo.
    const seg = await apiGetSeguimiento(b._dbId) || b.seg || null;
    if (seg) b.seg = seg;

    const totalTons = Math.round(seg?.totalTon || b.totalTons || 0);
    const doneTons  = Math.round(seg?.descargadoT ?? b.doneTons ?? 0);
    const remainTons = Math.max(0, totalTons - doneTons);
    const jornadasRestantes = seg?.jornadasRestantes ?? 0;
    const jornadasDone = seg?.jornadasCerradas ?? 0;
    data = {
      nombre: b.n || '—', carga: b.cargo || '—', muelle: b.berth || '—',
      totalTons, doneTons, remainTons,
      pct: seg?.avancePct != null ? Math.round(seg.avancePct) : (b.pct || 0),
      // El objetivo de la jornada ya NO es "total ÷ jornadas": lo calcula el backend
      // desde el rendimiento del material y las manos asignadas.
      tonsPerJornada: Math.round(seg?.jornadaActiva?.objetivoT || 0),
      jornadasTotal: jornadasDone + jornadasRestantes, jornadasDone,
      jornadasRestantes, jornadasDiarias, prioridad: false,
      fill: '#2563EB', manosPorJornada: b.manosPorJornada,
      seg, dbId: b._dbId,
    };
  } else {
    // Buque añadido a mano por el formulario (demo/offline).
    const pct = Math.round(b.jornadasCompletadas / b.jornadasTotal * 100) || 0;
    const doneTons = Math.round((b.toneladas || 0) * pct / 100);
    const total = b.toneladas || 0;
    data = {
      nombre: b.nombre, carga: b.carga, muelle: b.muelle,
      totalTons: total, doneTons, remainTons: total - doneTons, pct,
      tonsPerJornada: Math.round(total / (b.jornadasTotal || 1)),
      jornadasTotal: b.jornadasTotal, jornadasDone: b.jornadasCompletadas,
      jornadasRestantes: b.jornadasTotal - b.jornadasCompletadas,
      jornadasDiarias, prioridad: b.prioridad,
      fill: b.prioridad ? '#DC2626' : '#2563EB', manosPorJornada: b.manosPorJornada,
    };
  }
  renderBuqueDetailView(data);
}

/**
 * Palas y grúas de la jornada EN CURSO. Son las de este turno concreto, no las del plan:
 * al guardarlas quedan declaradas y un cambio de plantilla ya no las pisa.
 *
 * <p>Cada cambio hace que el backend recalcule el objetivo de la jornada y, con él, las
 * jornadas que faltan y la fecha proyectada de fin. Va con un pequeño retardo para no
 * lanzar una petición por cada clic cuando se pulsa varias veces seguidas.
 */
let _manosDebounce = null;

function ajustarManosActiva(tipo, delta) {
  if (_openBuqueRef?.type !== 'manual') return;
  const b = BUQUES_MANUAL.find(x => x.id === _openBuqueRef.key);
  const activa = b?.seg?.jornadaActiva;
  if (!b || b._dbId == null || !activa) return;

  const manos = {
    palas: activa.palas || 0,
    gruas: activa.gruas || 0,
  };
  manos[tipo] = Math.max(0, manos[tipo] + delta);
  // Se refleja ya en la jornada activa en memoria para que clics seguidos se acumulen.
  activa.palas = manos.palas;
  activa.gruas = manos.gruas;

  const el = document.getElementById(`activa-${tipo}`);
  if (el) {
    el.textContent = manos[tipo];
    el.style.color = manos[tipo] > 0 ? (tipo === 'palas' ? '#1D4ED8' : '#C2410C') : 'var(--text3)';
  }

  clearTimeout(_manosDebounce);
  _manosDebounce = setTimeout(async () => {
    try {
      await apiFijarManosJornada(b._dbId, activa.franja, manos.palas, manos.gruas, activa.fecha);
    } catch (e) {
      alert('No se pudieron guardar las manos: ' + (e.message || e));
    }
    // Repinta la ficha con el objetivo y las jornadas restantes ya recalculados, y
    // refresca la gráfica del dashboard, que también depende de la estimación.
    if (typeof buildRendimientoLive === 'function') await buildRendimientoLive();
    if (_openBuqueRef?.type === 'manual') await openManualBuque(_openBuqueRef.key);
  }, 450);
}

/**
 * Tarjeta con las dos fechas de fin de descarga.
 *
 * - Previsto: el plan que se fijó al dar de alta el buque. No se mueve.
 * - Proyectado: recalculado con el ritmo real cada vez que se cierra una jornada.
 *
 * Mientras no haya ninguna jornada cerrada no hay ritmo real, así que no se inventa una
 * proyección: se dice explícitamente que está pendiente de la primera jornada.
 */
function renderFinDescargaCard(seg) {
  if (!seg) return '';

  const bloque = (titulo, sub, fin, acento) => `
    <div style="padding:16px;flex:1;min-width:200px">
      <div style="font-size:9px;font-weight:700;color:var(--text3);text-transform:uppercase;letter-spacing:.06em;margin-bottom:6px">${titulo}</div>
      <div style="font-size:19px;font-weight:700;color:${acento};line-height:1.2">${fin ? fmtFinJornada(fin.fin) : '—'}</div>
      <div style="font-size:10px;color:var(--text3);margin-top:4px">${fin
        ? `Jornada ${fin.numeroJornada} de ${fin.jornadasTotales} · franja ${fin.rango}`
        : sub}</div>
    </div>`;

  const nivel = NIVEL_DESVIACION[seg.nivelDesviacion] || null;
  const desv = seg.desviacionJornadas;
  const chip = nivel && desv != null
    ? `<span style="background:${nivel.bg};color:${nivel.color};border-radius:10px;padding:3px 10px;font-size:10.5px;font-weight:700">
         ${desv > 0 ? '+' : ''}${desv} jornada${Math.abs(desv) === 1 ? '' : 's'} · ${nivel.label}
       </span>`
    : '';

  return `
    <div class="card">
      <div class="card-header">
        <div class="card-title"><span class="card-title-bar" style="background:#7C3AED"></span>Fin de descarga</div>
        ${chip}
      </div>
      <div style="display:flex;flex-wrap:wrap;border-top:1px solid var(--border)">
        ${bloque('Fin previsto', 'Sin plan: falta el total del buque o las manos', seg.finPrevisto, 'var(--text)')}
        <div style="width:1px;background:var(--border)"></div>
        ${bloque('Fin proyectado', 'Pendiente de la primera jornada', seg.finProyectado,
                 nivel ? nivel.color : 'var(--text3)')}
        <div style="width:1px;background:var(--border)"></div>
        <div style="padding:16px;flex:1;min-width:180px">
          <div style="font-size:9px;font-weight:700;color:var(--text3);text-transform:uppercase;letter-spacing:.06em;margin-bottom:6px">Ritmo real</div>
          <div style="font-size:19px;font-weight:700;font-family:var(--mono);color:var(--text);line-height:1.2">
            ${seg.ritmoRealT != null ? Math.round(seg.ritmoRealT).toLocaleString('es-ES') + ' T/j' : '—'}
          </div>
          <div style="font-size:10px;color:var(--text3);margin-top:4px">
            ${seg.jornadasCerradas} jornada${seg.jornadasCerradas === 1 ? '' : 's'} cerrada${seg.jornadasCerradas === 1 ? '' : 's'}
          </div>
        </div>
      </div>
      ${seg.notaProyeccion ? `<div style="padding:10px 16px;border-top:1px solid var(--border);font-size:10.5px;color:var(--text3);background:var(--surface2)">${seg.notaProyeccion}</div>` : ''}
    </div>`;
}

// ── Reloj de la jornada en curso ─────────────────────────────────────────────
//
// La ficha de un buque tiene que envejecer sola: el cronómetro avanza y, cuando dan las
// 12:00 o las 18:00, la jornada activa pasa a ser la siguiente. Sin esto había que
// recargar para que la pantalla dejara de mentir sobre qué turno se está trabajando.

let _jornadaTicker = null;
let _jornadaSlotVisible = null;

function iniciarRelojJornada() {
  _jornadaSlotVisible = getCurrentJornada().idx;
  if (_jornadaTicker) return;
  _jornadaTicker = setInterval(async () => {
    const view = document.getElementById('opsVesselView');
    if (!_openBuqueRef || !view || view.style.display === 'none') return;

    const idx = getCurrentJornada().idx;
    if (idx !== _jornadaSlotVisible) {
      // Cambio de turno: la jornada activa es otra, hay que rehacer la ficha entera.
      _jornadaSlotVisible = idx;
      if (_openBuqueRef.type === 'manual') await openManualBuque(_openBuqueRef.key);
      else openStaticBuque(_openBuqueRef.key);
      return;
    }
    actualizarCronometroJornada();
  }, 60000);
}

/**
 * Refresca solo el cronómetro, sin repintar la ficha. Repintarla entera cada minuto
 * borraría el formulario de cierre a medio rellenar, que es justo lo que alguien puede
 * estar tecleando al final del turno.
 */
function actualizarCronometroJornada() {
  const cur = getCurrentJornada();
  const crono = document.getElementById('jornadaCrono');
  if (crono) {
    crono.innerHTML = `${Math.floor(cur.elapsed/60)}<span style="font-size:14px">h</span> `
      + `${String(cur.elapsed%60).padStart(2,'0')}<span style="font-size:14px">m</span>`;
  }
  const pct = document.getElementById('jornadaCronoPct');
  if (pct) pct.textContent = `${cur.pct}% de la jornada (6 horas)`;
  const bar = document.getElementById('jornadaCronoBar');
  if (bar) bar.style.width = `${cur.pct}%`;
}

/**
 * Manos que el trabajador declara al cerrar. Arrancan en las planificadas para esa
 * franja y se corrigen si el turno acabó trabajando con otras, que es lo habitual.
 */
let _cierreManos = { palas: 0, gruas: 0 };

/**
 * Historial de jornadas: SOLO las cerradas, que son las únicas con toneladas reales.
 * Las pendientes y la que está en curso no tienen nada medido que enseñar aquí — su
 * sitio es el calendario de arriba, con su objetivo.
 */
function renderHistorialJornadas(seg) {
  if (!seg) return '';
  const cerradas = (seg.jornadas || []).filter(j => j.estado === 'CERRADA')
    .sort((a, b) => b.numero - a.numero); // la más reciente arriba

  if (!cerradas.length) {
    return `<div class="card">
      <div class="card-header">
        <div class="card-title"><span class="card-title-bar" style="background:#16A34A"></span>Historial de jornadas</div>
      </div>
      <div style="padding:22px 16px;text-align:center;font-size:11.5px;color:var(--text3)">
        Todavía no se ha cerrado ninguna jornada de este buque.
      </div>
    </div>`;
  }

  const totalReal = cerradas.reduce((s, j) => s + (j.realT || 0), 0);
  const filas = cerradas.map(j => {
    const c = j.cumplimientoPct;
    const col = c == null ? 'var(--text3)' : c >= 110 ? '#16A34A' : c >= 90 ? '#2563EB' : c >= 70 ? '#D97706' : '#DC2626';
    const bg  = c == null ? 'var(--surface2)' : c >= 110 ? '#DCFCE7' : c >= 90 ? '#DBEAFE' : c >= 70 ? '#FEF3C7' : '#FEE2E2';
    const fecha = new Date(j.fecha + 'T00:00:00').toLocaleDateString('es-ES', { day:'numeric', month:'short' });
    return `<tr style="border-top:1px solid var(--border)">
      <td style="padding:9px 10px;font-family:var(--mono);font-size:11.5px;font-weight:700">#${j.numero}</td>
      <td style="padding:9px 10px;font-size:11.5px">${fecha}<span style="color:var(--text3)"> · ${j.rango}</span></td>
      <td style="padding:9px 10px;font-size:11px;color:var(--text3)">${j.palas}P · ${j.gruas}G</td>
      <td style="padding:9px 10px;font-family:var(--mono);font-size:11.5px;color:var(--text3);text-align:right">${
        j.objetivoT ? Math.round(j.objetivoT).toLocaleString('es-ES') : '—'}</td>
      <td style="padding:9px 10px;font-family:var(--mono);font-size:12px;font-weight:700;text-align:right">${
        Math.round(j.realT || 0).toLocaleString('es-ES')} T</td>
      <td style="padding:9px 10px;text-align:right"><span style="background:${bg};color:${col};padding:2px 9px;border-radius:20px;font-size:10.5px;font-weight:700">${
        c != null ? c + '%' : '—'}</span></td>
      <td style="padding:9px 10px;font-size:10.5px;color:var(--text3)">${j.cerradaPor || '—'}</td>
    </tr>
    ${j.nota ? `<tr><td colspan="7" style="padding:0 10px 9px 42px">
      <div style="font-size:10.5px;color:var(--text2);background:#FEF9C3;border-left:3px solid #EAB308;border-radius:0 4px 4px 0;padding:6px 10px">
        <strong style="color:#854D0E">Relevo:</strong> ${j.nota}
      </div></td></tr>` : ''}`;
  }).join('');

  return `<div class="card">
    <div class="card-header">
      <div class="card-title"><span class="card-title-bar" style="background:#16A34A"></span>Historial de jornadas</div>
      <span style="font-size:11px;color:var(--text3)">${cerradas.length} cerrada${cerradas.length === 1 ? '' : 's'} · ${
        Math.round(totalReal).toLocaleString('es-ES')} T descargadas</span>
    </div>
    <div style="overflow-x:auto">
      <table style="width:100%;border-collapse:collapse">
        <thead><tr style="background:var(--surface2)">
          ${['Jornada','Fecha y franja','Manos','Objetivo','Real','Cumplim.','Cerrada por']
            .map((h, i) => `<th style="padding:8px 10px;font-size:9.5px;font-weight:700;color:var(--text3);text-transform:uppercase;letter-spacing:.05em;text-align:${i >= 3 && i <= 5 ? 'right' : 'left'}">${h}</th>`).join('')}
        </tr></thead>
        <tbody>${filas}</tbody>
      </table>
    </div>
  </div>`;
}

/** Muestra/oculta el formulario de cierre de la jornada en curso. */
function cerrarJornadaToggle(mostrar) {
  const form = document.getElementById('cierreJornadaForm');
  const btn  = document.getElementById('cierreJornadaBtn');
  if (!form || !btn) return;
  form.style.display = mostrar ? 'flex' : 'none';
  btn.style.display  = mostrar ? 'none' : '';
  if (mostrar) {
    // Parte de lo que muestra la tarjeta, que ya son las manos de la jornada activa.
    _cierreManos = {
      palas: parseInt(document.getElementById('cierre-palas')?.textContent) || 0,
      gruas: parseInt(document.getElementById('cierre-gruas')?.textContent) || 0,
    };
    document.getElementById('cierreJornadaInput')?.focus();
  }
}

/** Stepper de manos del formulario de cierre. Solo toca esta jornada, no la plantilla. */
function cierreAjustarManos(tipo, delta) {
  _cierreManos[tipo] = Math.max(0, (_cierreManos[tipo] || 0) + delta);
  const el = document.getElementById(`cierre-${tipo}`);
  if (el) el.textContent = _cierreManos[tipo];
}

/**
 * Cierra la jornada en curso con las toneladas contadas a mano. El backend calcula el
 * cumplimiento, actualiza el acumulado y recalcula ritmo, jornadas restantes y fin
 * proyectado; aquí basta con releer el seguimiento y repintar.
 */
async function cerrarJornadaSubmit(buqueId, slotIdx) {
  const input = document.getElementById('cierreJornadaInput');
  const realT = parseFloat(input?.value);
  if (!(realT >= 0)) {
    alert('Introduce las toneladas reales descargadas en la jornada.');
    input?.focus();
    return;
  }
  if (buqueId == null) return;

  try {
    // Se mandan las manos declaradas: el backend recalcula con ellas el objetivo contra
    // el que se mide el cumplimiento de esta jornada.
    await apiCerrarJornada(buqueId, realT, {
      franja: SLOT_A_FRANJA[slotIdx - 1],
      palas: _cierreManos.palas,
      gruas: _cierreManos.gruas,
      nota: document.getElementById('cierreJornadaNota')?.value || null,
    });
  } catch (e) {
    alert('No se pudo cerrar la jornada: ' + (e.message || e));
    return;
  }

  // Rehace el seguimiento de todos los buques (ritmo y gráfica cambian) y vuelve a
  // abrir la ficha para que se vea ya el fin proyectado nuevo.
  if (typeof buildRendimientoLive === 'function') await buildRendimientoLive();
  if (_openBuqueRef?.type === 'manual') await openManualBuque(_openBuqueRef.key);
}

function renderBuqueDetailView(data) {
  const { nombre, carga, muelle, totalTons, doneTons, remainTons, pct,
          tonsPerJornada, jornadasTotal, jornadasDone, jornadasRestantes,
          jornadasDiarias, prioridad, fill, manosPorJornada = {}, seg = null, dbId = null } = data;

  const cur = getCurrentJornada();
  const activeSlots = JORNADAS_DEF.slice(0, jornadasDiarias);
  const curSlotActive = activeSlots.some(s => s.idx === cur.idx);
  const daysLeft = Math.max(1, Math.ceil(jornadasRestantes / jornadasDiarias));

  // ── Jornada activa: objetivo, manos y desglose del cálculo ──────────────────
  // El objetivo lo calcula el backend (rendimiento del material × factores de manos);
  // en modo offline no hay de dónde sacarlo y se cae al valor que traiga el demo.
  const activa = seg?.jornadaActiva || null;
  const desglose = activa?.desglose || null;
  const objetivoJornada = activa?.objetivoT ?? (tonsPerJornada || null);
  const objetivoEstimado = !!desglose?.estimado;
  const manosActivas = {
    palas: activa?.palas ?? (manosPorJornada[cur.idx]?.palas || 0),
    gruas: activa?.gruas ?? (manosPorJornada[cur.idx]?.gruas || 0),
  };
  const desgloseTexto = desglose
    ? (desglose.fuente === 'SIN_DATOS'
        ? 'Sin histórico ni referencia: no se puede calcular objetivo'
        : `${Math.round(desglose.tJornadaBase).toLocaleString('es-ES')} T base`
          + ` × ${desglose.factorManos} (${desglose.manos} manos`
          + ` vs ${desglose.manosReferencia} de referencia)`
          + (objetivoEstimado ? ' · sin histórico del material' : ` · ${desglose.nMuestras} jornadas`))
    // Sin backend no hay desglose que enseñar; se evita además dividir por cero cuando
    // el buque todavía no tiene ninguna jornada planificada.
    : (jornadasTotal > 0
        ? `media: ${totalTons.toLocaleString('es-ES')} T ÷ ${jornadasTotal} jorn.`
        : 'sin jornadas planificadas todavía');

  // ── Fechas de fin: prevista (fija) vs proyectada (ritmo real) ───────────────
  const cardFinDescarga = renderFinDescargaCard(seg);
  const cardHistorial = renderHistorialJornadas(seg);

  // Relevo que dejó por escrito el turno anterior. Va arriba, en la jornada en curso:
  // es información que hay que leer AL EMPEZAR, no enterrada en el historial.
  const avisoRelevo = seg?.relevoTurnoAnterior ? `
    <div style="margin:0 16px 12px;padding:9px 12px;background:#FEF9C3;border-left:3px solid #EAB308;border-radius:0 6px 6px 0">
      <div style="font-size:9px;font-weight:700;color:#854D0E;text-transform:uppercase;letter-spacing:.06em;margin-bottom:3px">Relevo del turno anterior</div>
      <div style="font-size:11.5px;color:var(--text2)">${seg.relevoTurnoAnterior}</div>
    </div>` : '';

  // Sobrecumplimiento: el % que se muestra es el real (puede pasar de 100), pero la
  // barra se recorta al 100 % porque no hay más carril que pintar. El exceso se dice
  // aparte en vez de capar el número y hacerlo parecer un empate justo.
  const sobrecumple = seg ? !!seg.sobrecumplimiento : (totalTons > 0 && doneTons > totalTons);
  const anchoBarra = Math.min(100, Math.max(0, pct));
  const colorBarra = sobrecumple ? '#7C3AED' : fill;

  iniciarRelojJornada();

  document.getElementById('opsMainView').style.display = 'none';
  const view = document.getElementById('opsVesselView');
  view.style.display = 'flex';
  view.innerHTML = `
    <!-- ── Card 1: Cabecera + KPIs ── -->
    <div class="card" style="overflow:hidden">
      ${prioridad ? `<div class="bq-priority-banner">
        <span style="font-size:14px">⚡</span>
        BUQUE CON PRIORIDAD DE DESCARGA
        <span style="font-weight:400;margin-left:4px">— Atención preferente en el muelle</span>
      </div>` : ''}
      <!-- Top strip accent -->
      <div style="height:4px;background:linear-gradient(90deg,${fill},${fill}88)"></div>

      <div class="card-header" style="padding:14px 16px 10px">
        <button class="btn-ghost" onclick="closeBuqueDetail()" style="font-size:12px;padding:5px 13px">← Buques en puerto</button>
      </div>

      <div class="bq-detail-header" style="padding-bottom:18px">
        <div class="bq-ship-icon" style="background:${fill}18;color:${fill}">🚢</div>
        <div style="flex:1;min-width:0">
          <div style="font-size:24px;font-weight:800;color:var(--text);line-height:1.15;letter-spacing:-.02em">${nombre}</div>
          <div style="font-size:12px;color:var(--text3);margin-top:5px;display:flex;flex-wrap:wrap;gap:12px">
            <span>📦 ${carga}</span>
            <span>⚓ Atraque <strong style="color:var(--text)">${muelle}</strong></span>
            <span>🔄 ${jornadasDiarias} jornadas/día</span>
            <span style="color:var(--text2)">${jornadasDone} / ${jornadasTotal} jornadas completadas</span>
          </div>
        </div>
      </div>

      <!-- KPI tiles -->
      <div style="display:grid;grid-template-columns:repeat(4,1fr);gap:1px;background:var(--border);border-top:1px solid var(--border)">
        <div style="background:var(--surface);padding:14px 16px">
          <div style="font-size:9px;font-weight:700;color:var(--text3);text-transform:uppercase;letter-spacing:.06em;margin-bottom:6px">Total a descargar</div>
          <div style="font-size:22px;font-weight:700;font-family:var(--mono);color:var(--text);line-height:1">${totalTons.toLocaleString('es-ES')}</div>
          <div style="font-size:10px;color:var(--text3);margin-top:2px">toneladas</div>
        </div>
        <div style="background:var(--surface);padding:14px 16px">
          <div style="font-size:9px;font-weight:700;color:var(--text3);text-transform:uppercase;letter-spacing:.06em;margin-bottom:6px">Descargado</div>
          <div style="font-size:22px;font-weight:700;font-family:var(--mono);color:#16A34A;line-height:1">${doneTons.toLocaleString('es-ES')}</div>
          <div style="font-size:10px;color:var(--text3);margin-top:2px">${pct}% completado${sobrecumple
            ? ' <span style="color:#7C3AED;font-weight:700">· sobrecumplimiento</span>' : ''}</div>
        </div>
        <div style="background:var(--surface);padding:14px 16px">
          <div style="font-size:9px;font-weight:700;color:var(--text3);text-transform:uppercase;letter-spacing:.06em;margin-bottom:6px">Pendiente</div>
          <div style="font-size:22px;font-weight:700;font-family:var(--mono);color:${prioridad?'#DC2626':'#D97706'};line-height:1">${remainTons.toLocaleString('es-ES')}</div>
          <div style="font-size:10px;color:var(--text3);margin-top:2px">toneladas</div>
        </div>
        <div style="background:var(--surface);padding:14px 16px">
          <div style="font-size:9px;font-weight:700;color:var(--text3);text-transform:uppercase;letter-spacing:.06em;margin-bottom:6px">Jornadas restantes</div>
          <div style="font-size:22px;font-weight:700;font-family:var(--mono);color:#7C3AED;line-height:1">${jornadasRestantes}</div>
          <div style="font-size:10px;color:var(--text3);margin-top:2px">~${daysLeft} día${daysLeft!==1?'s':''}</div>
        </div>
      </div>

      <!-- Global progress bar -->
      <div style="padding:14px 16px">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px">
          <span style="font-size:10px;font-weight:700;color:var(--text3);text-transform:uppercase;letter-spacing:.05em">Progreso global de descarga</span>
          <span style="font-size:11px;font-family:var(--mono);color:var(--text2)">${doneTons.toLocaleString('es-ES')} T / ${totalTons.toLocaleString('es-ES')} T</span>
        </div>
        <div style="height:14px;background:var(--surface2);border-radius:7px;overflow:hidden;border:1px solid var(--border);position:relative">
          <div style="height:100%;width:${anchoBarra}%;background:linear-gradient(90deg,${colorBarra},${colorBarra}cc);border-radius:7px;transition:width .4s"></div>
          <div style="position:absolute;inset:0;display:flex;align-items:center;justify-content:center;font-size:9.5px;font-weight:700;color:${anchoBarra>45?'#fff':colorBarra}">${pct}%</div>
        </div>
        ${sobrecumple ? `<div style="font-size:10px;color:#7C3AED;margin-top:5px;font-weight:600">
          Se han descargado ${(doneTons - totalTons).toLocaleString('es-ES')} T más de las declaradas en el manifiesto.
        </div>` : ''}
      </div>
    </div>

    <!-- ── Card 2: Jornada actual ── -->
    <div class="card" style="${curSlotActive?'border-top:3px solid '+fill:''}">
      <div class="card-header">
        <div class="card-title">
          <span class="card-title-bar" style="background:${curSlotActive?fill:'var(--text3)'}"></span>
          ${curSlotActive
            ? `Jornada ${cur.idx} activa &nbsp;·&nbsp; <span style="font-family:var(--mono);font-size:12px">${JORNADAS_DEF[cur.idx-1].range}</span>`
            : 'Sin jornada activa ahora mismo'}
        </div>
        ${curSlotActive ? `<div style="display:flex;align-items:center;gap:6px">
          <span style="width:7px;height:7px;border-radius:50%;background:${fill};display:inline-block;animation:pulse 1.4s infinite"></span>
          <span style="font-size:10.5px;font-weight:600;color:${fill}">En curso</span>
        </div>` : ''}
      </div>
      ${avisoRelevo}
      <div style="display:grid;grid-template-columns:1fr 1fr 1fr;gap:0;border-top:1px solid var(--border)">
        <div style="padding:16px;border-right:1px solid var(--border)">
          <div style="font-size:9px;font-weight:700;color:var(--text3);text-transform:uppercase;letter-spacing:.06em;margin-bottom:6px">Tiempo transcurrido</div>
          <div id="jornadaCrono" style="font-size:26px;font-weight:700;font-family:var(--mono);color:var(--text);line-height:1">${Math.floor(cur.elapsed/60)}<span style="font-size:14px">h</span> ${String(cur.elapsed%60).padStart(2,'0')}<span style="font-size:14px">m</span></div>
          <div id="jornadaCronoPct" style="font-size:10px;color:var(--text3);margin-top:4px">${cur.pct}% de la jornada (6 horas)</div>
          ${curSlotActive ? `<div style="margin-top:8px;height:6px;background:var(--surface2);border-radius:3px;overflow:hidden">
            <div id="jornadaCronoBar" style="height:100%;width:${cur.pct}%;background:${fill};border-radius:3px"></div>
          </div>` : ''}
        </div>
        <div style="padding:16px;border-right:1px solid var(--border)">
          <div style="font-size:9px;font-weight:700;color:var(--text3);text-transform:uppercase;letter-spacing:.06em;margin-bottom:6px">Manos en esta jornada</div>
          <!-- Editables en vivo: son las de ESTE turno, no las del plan. Cada cambio
               recalcula el objetivo y, con él, las jornadas que faltan. -->
          <div style="display:flex;align-items:center;gap:14px">
            ${[['palas','P','#1D4ED8'], ['gruas','G','#C2410C']].map(([tipo, letra, color]) => {
              const val = manosActivas[tipo];
              const btn = 'border:1px solid var(--border);background:var(--surface);cursor:pointer;border-radius:5px;width:22px;height:22px;font-size:13px;font-weight:700;color:var(--text2);line-height:1;padding:0;font-family:var(--font)';
              return `<div style="display:flex;align-items:center;gap:5px">
                <button style="${btn}" ${dbId == null ? 'disabled' : ''} onclick="ajustarManosActiva('${tipo}',-1)">−</button>
                <div style="text-align:center;min-width:34px">
                  <div id="activa-${tipo}" style="font-size:24px;font-weight:700;font-family:var(--mono);color:${val>0?color:'var(--text3)'};line-height:1">${val}</div>
                  <div style="font-size:9px;color:var(--text3);font-weight:700">${letra}</div>
                </div>
                <button style="${btn}" ${dbId == null ? 'disabled' : ''} onclick="ajustarManosActiva('${tipo}',1)">+</button>
              </div>`;
            }).join('')}
          </div>
          <div style="font-size:10px;color:var(--text3);margin-top:6px">${
            activa?.manosFijadas ? '<span style="color:#7C3AED;font-weight:700">•</span> declaradas para este turno' : 'según el plan de la franja'}</div>
        </div>
        <div style="padding:16px">
          <div style="font-size:9px;font-weight:700;color:var(--text3);text-transform:uppercase;letter-spacing:.06em;margin-bottom:6px">
            Objetivo de la jornada${objetivoEstimado ? ' <span style="color:#B45309">· estimado</span>' : ''}
          </div>
          <div style="font-size:26px;font-weight:700;font-family:var(--mono);line-height:1;${objetivoEstimado
              ? 'color:#B45309;border-bottom:2px dashed #FCD34D;display:inline-block;padding-bottom:2px'
              : 'color:var(--text)'}">${objetivoJornada != null ? Math.round(objetivoJornada).toLocaleString('es-ES') : '—'}<span style="font-size:14px"> T</span></div>
          <div style="font-size:10px;color:var(--text3);margin-top:4px">${desgloseTexto}</div>
        </div>
      </div>

      ${curSlotActive ? `
      <!-- Cierre de jornada: la ÚNICA entrada de toneladas reales del sistema. -->
      <div style="border-top:1px solid var(--border);padding:12px 16px;display:flex;align-items:center;gap:12px;flex-wrap:wrap;background:var(--surface2)">
        <div style="flex:1;min-width:220px;font-size:10.5px;color:var(--text3);line-height:1.5">
          Durante el turno no hay medición: las toneladas se anotan al terminar.
        </div>
        <div id="cierreJornadaForm" style="display:none;align-items:center;gap:14px;flex-wrap:wrap">
          <div style="display:flex;align-items:center;gap:8px">
            <label style="font-size:10.5px;color:var(--text2);font-weight:600">Toneladas reales</label>
            <input type="number" id="cierreJornadaInput" min="0" step="0.01" placeholder="0"
                   style="width:110px;padding:6px 9px;border:1px solid var(--border);border-radius:6px;font-family:var(--mono);font-size:12px">
          </div>
          <!-- Las manos se corrigen aquí porque varían de una jornada a otra: lo que se
               planificó no tiene por qué ser lo que acabó trabajando el turno. Al guardar,
               el objetivo se recalcula con estas para que el cumplimiento sea honesto. -->
          <div style="display:flex;align-items:center;gap:10px">
            <span style="font-size:10.5px;color:var(--text2);font-weight:600">Manos reales</span>
            ${['palas','gruas'].map(t => {
              const ini = t === 'palas' ? '#1D4ED8' : '#C2410C';
              const letra = t === 'palas' ? 'P' : 'G';
              const val = t === 'palas' ? manosActivas.palas : manosActivas.gruas;
              const sb = 'border:1px solid var(--border);background:var(--surface);cursor:pointer;border-radius:4px;width:20px;height:20px;font-size:12px;font-weight:700;color:var(--text2);line-height:1;padding:0';
              return `<div style="display:flex;align-items:center;gap:3px">
                <span style="font-size:9px;font-weight:700;color:${ini};width:12px">${letra}</span>
                <button style="${sb}" onclick="cierreAjustarManos('${t}',-1)">−</button>
                <span id="cierre-${t}" style="font-family:var(--mono);font-size:12px;font-weight:700;width:18px;text-align:center;color:${ini}">${val}</span>
                <button style="${sb}" onclick="cierreAjustarManos('${t}',1)">+</button>
              </div>`;
            }).join('')}
          </div>
          <div style="display:flex;align-items:center;gap:8px;flex:1;min-width:260px">
            <label style="font-size:10.5px;color:var(--text2);font-weight:600;white-space:nowrap">Nota de relevo</label>
            <input type="text" id="cierreJornadaNota" maxlength="2000"
                   placeholder="Para el turno siguiente: incidencias, tajo, averías…"
                   style="flex:1;padding:6px 9px;border:1px solid var(--border);border-radius:6px;font-size:11.5px">
          </div>
          <button class="btn-primary" style="font-size:11.5px;padding:6px 14px"
                  onclick="cerrarJornadaSubmit(${dbId}, ${cur.idx})">Guardar cierre</button>
          <button class="btn-ghost" style="font-size:11.5px;padding:6px 12px" onclick="cerrarJornadaToggle(false)">Cancelar</button>
        </div>
        <button id="cierreJornadaBtn" class="btn-primary" style="font-size:11.5px;padding:7px 16px"
                onclick="cerrarJornadaToggle(true)" ${dbId == null ? 'disabled title="Solo para buques de la base de datos"' : ''}>
          Cerrar jornada ${cur.idx} →
        </button>
      </div>` : ''}
    </div>

    ${cardFinDescarga}

    ${cardHistorial}`;
}

let _bqMapInst = null;

function selectBuque(imo) {
  _selectedBuqueImo = imo;
  fetch('/api/buques/' + imo).then(r => r.json()).then(showBuqueDetail).catch(() => {});
}

function closeBuqueDetail() {
  if (_bqMapInst) { _bqMapInst.remove(); _bqMapInst = null; }
  _selectedBuqueImo = null;
  document.getElementById('opsVesselView').style.display = 'none';
  document.getElementById('opsMainView').style.display = '';
  renderAllBuques();
}

async function refreshBuque(imo) {
  const btn = document.getElementById('buqueRefreshBtn');
  if (btn) { btn.textContent = 'Actualizando…'; btn.disabled = true; }
  try {
    const resp = await fetch('/api/buques/' + imo + '/refresh', { method: 'POST' });
    const data = await resp.json();
    if (!resp.ok) { alert('Error: ' + (data.error || '')); return; }
    showBuqueDetail(data);
  } finally {
    const b = document.getElementById('buqueRefreshBtn');
    if (b) { b.textContent = '↻ Actualizar'; b.disabled = false; }
  }
}

async function deleteBuque(imo) {
  if (!confirm('¿Eliminar este buque de la base de datos?')) return;
  await fetch('/api/buques/' + imo, { method: 'DELETE' });
  closeBuqueDetail();
}

function showBuqueDetail(d) {
  const flag      = _flagEmoji(d.bandera_iso);
  const mmsiClean = (d.mmsi || '').split('/').pop().trim().replace(/\D/g, '');
  const hasPos  = d.lat && d.lon && !isNaN(parseFloat(d.lat)) && !isNaN(parseFloat(d.lon));

  const tile = (l, v, u = '') => !v ? '' : `
    <div class="bq-tile">
      <div class="bq-tile-label">${l}</div>
      <div class="bq-tile-val">${v}${u ? `<span class="bq-tile-unit"> ${u}</span>` : ''}</div>
    </div>`;
  const row = (l, v) => !v ? '' : `
    <div class="bq-row"><span class="bq-label">${l}</span><span class="bq-val">${v}</span></div>`;

  document.getElementById('opsMainView').style.display = 'none';
  const view = document.getElementById('opsVesselView');
  view.style.display = 'flex';

  view.innerHTML = `
    <div class="card">
      <div class="card-header">
        <div style="display:flex;align-items:center;gap:8px">
          <button class="btn-ghost" onclick="closeBuqueDetail()" style="font-size:12px;padding:5px 13px">← Buques en puerto</button>
        </div>
        <div style="display:flex;gap:6px">
          <button id="buqueRefreshBtn" onclick="refreshBuque('${d.imo}')" class="btn-ghost" style="font-size:11.5px;padding:5px 12px">↻ Actualizar</button>
          <button onclick="deleteBuque('${d.imo}')" class="btn-ghost" style="font-size:11.5px;padding:5px 12px;color:var(--red)">🗑 Eliminar</button>
        </div>
      </div>
      <div style="padding:20px">

        <!-- Layout: columna izquierda (foto+info+specs) | columna derecha (mapa) -->
        <div style="display:grid;grid-template-columns:320px 1fr;gap:20px;align-items:start">

          <!-- Columna izquierda -->
          <div style="display:flex;flex-direction:column;gap:14px">

            <!-- Identidad -->
            <div>
              <div style="display:flex;align-items:center;gap:10px;flex-wrap:wrap;margin-bottom:8px">
                <span style="font-size:32px;line-height:1">${flag}</span>
                <div>
                  <div style="font-size:20px;font-weight:700;color:var(--text);line-height:1.2">${d.nombre}</div>
                  <div style="font-size:11px;color:var(--text3);margin-top:2px;font-family:var(--mono)">
                    IMO ${d.imo}${mmsiClean ? ' · MMSI ' + mmsiClean : ''}${d.indicativo ? ' · ' + d.indicativo : ''}
                  </div>
                </div>
                ${d.estado ? `<span style="display:inline-flex;align-items:center;gap:4px;background:var(--blue-light);color:var(--blue-text);border:1px solid #93C5FD;border-radius:12px;font-size:11px;font-weight:600;padding:3px 10px">● ${d.estado}</span>` : ''}
              </div>
              <div style="display:flex;gap:7px;flex-wrap:wrap">
                ${tile('Velocidad', d.velocidad, d.velocidad && !d.velocidad.includes('kn') ? 'kn' : '')}
                ${tile('Rumbo',     d.rumbo,     d.rumbo     && !d.rumbo.includes('°')     ? '°'  : '')}
                ${tile('Calado',    d.calado,    d.calado    && !d.calado.includes('m')    ? 'm'  : '')}
                ${tile('Destino',   d.destino)}
                ${tile('ETA',       d.eta)}
              </div>
            </div>

            <!-- Especificaciones -->
            <div>
              <div style="font-size:10px;font-weight:700;color:var(--text3);text-transform:uppercase;letter-spacing:.06em;margin-bottom:8px">Especificaciones</div>
              ${row('Tipo',       d.tipo)}
              ${row('Bandera',    d.bandera ? flag + ' ' + d.bandera : '')}
              ${row('Indicativo', d.indicativo)}
              ${row('GT',         d.gt)}
              ${row('DWT',        d.dwt)}
              ${row('Eslora',     d.loa  ? d.loa  + (d.loa.includes('m')  ? '' : ' m') : '')}
              ${row('Manga',      d.beam ? d.beam + (d.beam.includes('m') ? '' : ' m') : '')}
              ${row('Año const.', d.year_built)}
            </div>

            <div style="font-size:10px;color:var(--text3)">Actualizado: ${d.updated_at || '—'}</div>
          </div>

          <!-- Columna derecha: mapa grande -->
          <div>
            <div style="font-size:10px;font-weight:700;color:var(--text3);text-transform:uppercase;letter-spacing:.06em;margin-bottom:8px">Posición en tiempo real</div>
            ${d.map_img
              ? `<img src="${d.map_img}" alt="Mapa ${d.nombre}"
                   style="width:100%;border-radius:10px;border:1px solid var(--border);display:block"
                   onerror="this.style.display='none'">`
              : (mmsiClean
                ? `<iframe
                     src="https://www.vesselfinder.com/aismap?zoom=7&mmsi=${mmsiClean}&names=true&show_track=true"
                     width="100%" height="420"
                     style="border:none;border-radius:10px;border:1px solid var(--border);display:block"
                     loading="lazy"></iframe>`
                : `<div style="height:420px;border-radius:10px;border:1px solid var(--border);background:var(--surface2);display:flex;align-items:center;justify-content:center">
                     <span style="font-size:11px;color:var(--text3)">MMSI no disponible</span>
                   </div>`)
            }
          </div>

        </div>
      </div>
    </div>`;

  if (_bqMapInst) { _bqMapInst.remove(); _bqMapInst = null; }
}

loadBuques();

// ── MAQUINARIA ────────────────────────────────────────────────────────────────

const MAQUINARIA_DATA = [
  // PALAS GRANDES (19)
  {id:'PG-35',  cat:'Pala grande',  st:'ok',    loc:'Campa C07',               bat:72,  last:'22/04/26 12:34', zone:'Campas',   x:{op:'Libre',    fuel:78, horas:3.5, oper:'—'}},
  {id:'PG-35B', cat:'Pala grande',  st:'ok',    loc:'Campa C06',               bat:68,  last:'22/04/26 12:33', zone:'Campas',   x:{op:'Ocupada',  fuel:62, horas:5.2, oper:'J. Martínez'}},
  {id:'PG-36',  cat:'Pala grande',  st:'ok',    loc:'Muelle Norte',            bat:81,  last:'22/04/26 12:32', zone:'Muelle',   x:{op:'Libre',    fuel:85, horas:2.1, oper:'—'}},
  {id:'PG-37',  cat:'Pala grande',  st:'aviso', loc:'Campa C08',               bat:24,  last:'22/04/26 12:28', zone:'Campas',   x:{op:'Parada',   fuel:24, horas:0,   oper:'—'}},
  {id:'PG-38',  cat:'Pala grande',  st:'ok',    loc:'Campa C09',               bat:55,  last:'22/04/26 12:30', zone:'Campas',   x:{op:'Ocupada',  fuel:55, horas:6.8, oper:'R. García'}},
  {id:'PG-39',  cat:'Pala grande',  st:'ok',    loc:'Campa MUELLE',            bat:63,  last:'22/04/26 12:31', zone:'Muelle',   x:{op:'Libre',    fuel:63, horas:4.3, oper:'—'}},
  {id:'PG-40',  cat:'Pala grande',  st:'ok',    loc:'Zona EXTERNOS',           bat:77,  last:'22/04/26 12:33', zone:'EXTERNOS', x:{op:'Ocupada',  fuel:77, horas:7.1, oper:'M. López'}},
  {id:'PG-41',  cat:'Pala grande',  st:'ok',    loc:'Campa C06',               bat:88,  last:'22/04/26 12:34', zone:'Campas',   x:{op:'Libre',    fuel:88, horas:1.5, oper:'—'}},
  {id:'PG-42',  cat:'Pala grande',  st:'ok',    loc:'Muelle Sur',              bat:45,  last:'22/04/26 12:25', zone:'Muelle',   x:{op:'Ocupada',  fuel:45, horas:8.3, oper:'F. Ruiz'}},
  {id:'PG-43',  cat:'Pala grande',  st:'aviso', loc:'Campa C10',               bat:17,  last:'22/04/26 12:22', zone:'Campas',   x:{op:'Parada',   fuel:17, horas:0,   oper:'—'}},
  {id:'PG-44',  cat:'Pala grande',  st:'ok',    loc:'Campa C06',               bat:84,  last:'22/04/26 12:34', zone:'Campas',   x:{op:'Ocupada',  fuel:84, horas:4.7, oper:'A. Sánchez'}},
  {id:'PG-44B', cat:'Pala grande',  st:'ok',    loc:'Campa C07',               bat:79,  last:'22/04/26 12:33', zone:'Campas',   x:{op:'Libre',    fuel:79, horas:3.1, oper:'—'}},
  {id:'PG-45',  cat:'Pala grande',  st:'ok',    loc:'Muelle Norte',            bat:61,  last:'22/04/26 12:31', zone:'Muelle',   x:{op:'Libre',    fuel:61, horas:5.0, oper:'—'}},
  {id:'PG-46',  cat:'Pala grande',  st:'ok',    loc:'Campa C06',               bat:73,  last:'22/04/26 12:34', zone:'Campas',   x:{op:'Ocupada',  fuel:73, horas:6.2, oper:'C. Pérez'}},
  {id:'PG-46B', cat:'Pala grande',  st:'ok',    loc:'Muelle Norte',            bat:66,  last:'22/04/26 12:33', zone:'Muelle',   x:{op:'Libre',    fuel:66, horas:2.8, oper:'—'}},
  {id:'PG-47',  cat:'Pala grande',  st:'ok',    loc:'Campa C08',               bat:51,  last:'22/04/26 12:30', zone:'Campas',   x:{op:'Ocupada',  fuel:51, horas:7.4, oper:'D. Fernández'}},
  {id:'PG-48',  cat:'Pala grande',  st:'aviso', loc:'Campa C06',               bat:18,  last:'22/04/26 12:31', zone:'Campas',   x:{op:'Parada',   fuel:18, horas:1.2, oper:'—'}},
  {id:'PG-49',  cat:'Pala grande',  st:'ok',    loc:'Zona EXTERNOS',           bat:92,  last:'22/04/26 12:35', zone:'EXTERNOS', x:{op:'Libre',    fuel:92, horas:0.5, oper:'—'}},
  {id:'PG-50',  cat:'Pala grande',  st:'ok',    loc:'Muelle Sur',              bat:47,  last:'22/04/26 12:27', zone:'Muelle',   x:{op:'Ocupada',  fuel:47, horas:8.9, oper:'E. González'}},
  // PALAS MEDIANAS (11)
  {id:'PM-11',  cat:'Pala mediana', st:'ok',    loc:'Campa MUELLE',            bat:83,  last:'22/04/26 12:34', zone:'Muelle',   x:{op:'En uso',   fuel:83, horas:5.5, oper:'J. Díaz'}},
  {id:'PM-12',  cat:'Pala mediana', st:'ok',    loc:'Campa C06',               bat:71,  last:'22/04/26 12:33', zone:'Campas',   x:{op:'Libre',    fuel:71, horas:3.2, oper:'—'}},
  {id:'PM-13',  cat:'Pala mediana', st:'ok',    loc:'Almacén 3',               bat:64,  last:'22/04/26 12:32', zone:'PSC',      x:{op:'En uso',   fuel:64, horas:4.8, oper:'P. Torres'}},
  {id:'PM-14',  cat:'Pala mediana', st:'ok',    loc:'Muelle Norte',            bat:88,  last:'22/04/26 12:35', zone:'Muelle',   x:{op:'Libre',    fuel:88, horas:1.1, oper:'—'}},
  {id:'PM-15',  cat:'Pala mediana', st:'aviso', loc:'Campa C09',               bat:22,  last:'22/04/26 12:26', zone:'Campas',   x:{op:'Parada',   fuel:22, horas:0,   oper:'—'}},
  {id:'PM-16',  cat:'Pala mediana', st:'ok',    loc:'Zona EXTERNOS',           bat:57,  last:'22/04/26 12:30', zone:'EXTERNOS', x:{op:'En uso',   fuel:57, horas:6.3, oper:'I. Romero'}},
  {id:'PM-17',  cat:'Pala mediana', st:'ok',    loc:'Campa C07',               bat:75,  last:'22/04/26 12:33', zone:'Campas',   x:{op:'Libre',    fuel:75, horas:2.6, oper:'—'}},
  {id:'PM-18',  cat:'Pala mediana', st:'ok',    loc:'Muelle Sur',              bat:43,  last:'22/04/26 12:28', zone:'Muelle',   x:{op:'En uso',   fuel:43, horas:7.8, oper:'A. Molina'}},
  {id:'PM-19',  cat:'Pala mediana', st:'ok',    loc:'Campa C06',               bat:66,  last:'22/04/26 12:31', zone:'Campas',   x:{op:'Libre',    fuel:66, horas:3.9, oper:'—'}},
  {id:'PM-20',  cat:'Pala mediana', st:'ok',    loc:'Almacén 5',               bat:82,  last:'22/04/26 12:34', zone:'PSC',      x:{op:'En uso',   fuel:82, horas:5.1, oper:'V. Blanco'}},
  {id:'PM-25',  cat:'Pala mediana', st:'ok',    loc:'Campa C06',               bat:79,  last:'22/04/26 12:33', zone:'Campas',   x:{op:'Libre',    fuel:79, horas:4.4, oper:'—'}},
  // GRÚA (1)
  {id:'GRU-01', cat:'Grúa',         st:'ok',    loc:'Muelle Norte · Puerto 2', bat:null,last:'22/04/26 12:34', zone:'Muelle',   x:{op:'Operativa',carga:45200,horas:3.2,oper:'J. Navarro'}},
];

const maqState = { q:'', cat:'Todas', page:0, selected:null, dtab:'estado' };
const MAQ_PAGE = 20;
let maqMedidasCharts = [];

const MAQ_METRICS = [
  { key:'horas',     label:'Horas de funcionamiento', unit:'h',  color:'#2563EB' },
  { key:'comb_util', label:'Combustible utilizado',   unit:'L',  color:'#DC2626' },
  { key:'comb_rest', label:'Combustible restante',    unit:'L',  color:'#16A34A' },
  { key:'carga',     label:'Carga total',             unit:'T',  color:'#D97706' },
  { key:'dist',      label:'Distancia recorrida',     unit:'km', color:'#7C3AED' },
];

function maqFiltered() {
  const q = maqState.q.toLowerCase();
  return MAQUINARIA_DATA.filter(d => {
    const mq = !q || d.id.toLowerCase().includes(q) || d.cat.toLowerCase().includes(q) || d.loc.toLowerCase().includes(q);
    const mc = maqState.cat === 'Todas' || d.cat === maqState.cat;
    return mq && mc;
  });
}


function maqDetailHtml(d) {
  const x = d.x || {};
  const mt  = (l,v,u='') => `<div class="dev-metric-tile"><div class="dev-metric-label">${l}</div><div class="dev-metric-val">${v}${u?`<span class="dev-metric-unit"> ${u}</span>`:''}</div></div>`;
  const mth = (l,v,u='',c) => `<div class="dev-metric-tile" style="background:${c}18;border-color:${c}50"><div class="dev-metric-label">${l}</div><div class="dev-metric-val" style="color:${c}">${v}${u?`<span class="dev-metric-unit"> ${u}</span>`:''}</div></div>`;
  const rf  = (l,v) => `<div class="dev-detail-field"><span class="dev-detail-label">${l}</span><span class="dev-detail-val">${v}</span></div>`;
  const rows = (...fs) => `<div class="dev-detail-rows">${fs.join('')}</div>`;
  const fc = v => v>=50?'#16A34A':v>=25?'#D97706':'#DC2626';
  if (d.cat === 'Pala grande' || d.cat === 'Pala mediana') {
    const oc = x.op==='Libre'?'#16A34A':x.op==='Parada'?'#DC2626':'#2563EB';
    return `<div class="dev-metrics">${mth('Combustible',x.fuel,'%',fc(x.fuel||0))}${mth('Estado',x.op,'',oc)}${mt('Horas hoy',x.horas,'h')}</div>${rows(rf('Operador',`<strong>${x.oper||'—'}</strong>`),rf('Última señal',`<span style="font-family:var(--mono);font-size:11px">${d.last}</span>`))}`;
  }
  if (d.cat === 'Grúa') {
    const oc = x.op==='Operativa'?'#16A34A':'#6B7280';
    return `<div class="dev-metrics">${mth('Estado',x.op,'',oc)}${mt('Carga actual',(x.carga||0).toLocaleString('es-ES'),'kg')}${mt('Horas hoy',x.horas,'h')}</div>${rows(rf('Operador',`<strong>${x.oper||'—'}</strong>`),rf('Última señal',`<span style="font-family:var(--mono);font-size:11px">${d.last}</span>`))}`;
  }
  return rows(rf('Última señal',d.last));
}

function maqRender() {
  if (maqState.selected) { maqRenderDetail(MAQUINARIA_DATA.find(d => d.id === maqState.selected)); return; }

  document.getElementById('maqListView').style.display = '';
  document.getElementById('maqDetailView').style.display = 'none';

  const total   = MAQUINARIA_DATA.length;
  const enUso   = MAQUINARIA_DATA.filter(d => d.x?.op && d.x.op !== 'Libre' && d.x.op !== 'Parada' && d.st !== 'offline').length;
  const fuera   = MAQUINARIA_DATA.filter(d => d.st === 'aviso' || d.x?.op === 'Parada').length;
  const fList   = MAQUINARIA_DATA.filter(d => d.x?.fuel != null);
  const avgFuel = fList.length ? Math.round(fList.reduce((s,d)=>s+d.x.fuel,0)/fList.length) : 0;
  document.getElementById('maqKpiTotal').textContent = total;
  document.getElementById('maqKpiEnUso').textContent = enUso;
  document.getElementById('maqKpiFuera').textContent = fuera;
  document.getElementById('maqKpiFuel').textContent  = avgFuel + '%';

  const data  = maqFiltered();
  const pages = Math.max(1, Math.ceil(data.length / MAQ_PAGE));
  maqState.page = Math.min(maqState.page, pages - 1);
  const slice = data.slice(maqState.page * MAQ_PAGE, (maqState.page + 1) * MAQ_PAGE);

  document.getElementById('maqCount').textContent = `${data.length} de ${MAQUINARIA_DATA.length}`;
  document.getElementById('maqTbody').innerHTML = slice.map(d => {
    const fuelStr = d.x?.fuel != null
      ? `<div style="display:flex;align-items:center;gap:5px">
           <div style="width:48px;height:5px;border-radius:3px;background:var(--border);overflow:hidden;flex-shrink:0">
             <div style="height:100%;width:${d.x.fuel}%;background:${d.x.fuel>=50?'#16A34A':d.x.fuel>=25?'#D97706':'#DC2626'};border-radius:3px"></div>
           </div>
           <span style="font-size:11px;font-family:var(--mono);color:${d.x.fuel>=50?'#16A34A':d.x.fuel>=25?'#D97706':'#DC2626'}">${d.x.fuel}%</span>
         </div>`
      : '<span style="color:var(--text3);font-size:11px">—</span>';
    return `<tr class="dev-row" onclick="maqSelectDevice('${d.id}')">
      <td><span class="dev-id">${d.id}</span></td>
      <td>${devCatBadge(d.cat)}</td>
      <td>${devStBadge(d.st)}</td>
      <td style="color:var(--text2);font-size:12px">${d.loc}</td>
      <td style="font-family:var(--mono);font-size:11px;color:var(--text2)">${d.last}</td>
      <td>${fuelStr}</td>
    </tr>`;
  }).join('');

  const pgEl = document.getElementById('maqPagination');
  if (pages <= 1) { pgEl.innerHTML = ''; return; }
  pgEl.innerHTML = `<span class="dev-pg-info">Pág. ${maqState.page + 1} / ${pages}</span>` +
    [...Array(pages).keys()].map(p =>
      `<button class="dev-pg-btn${p === maqState.page ? ' active' : ''}" onclick="maqSetPage(${p})">${p + 1}</button>`
    ).join('');
}

function maqRenderDetail(d) {
  if (!d) { maqState.selected = null; maqRender(); return; }
  document.getElementById('maqListView').style.display = 'none';
  const el = document.getElementById('maqDetailView');
  el.style.display = '';

  const cfg = DEV_CATS_CFG[d.cat] || { icon:'⚙', bg:'#F3F4F6', c:'#6B7280', tx:'#374151' };
  const activeTab = maqState.dtab || 'estado';

  el.innerHTML = `
    <div class="card dev-dv-header">
      <div style="display:flex;align-items:center;gap:10px;flex-wrap:wrap">
        <button class="btn-ghost" onclick="maqBackToList()" style="font-size:12px;padding:5px 12px;flex-shrink:0">← Volver</button>
        <div style="background:${cfg.bg};width:42px;height:42px;font-size:19px;border-radius:10px;display:flex;align-items:center;justify-content:center;flex-shrink:0">${cfg.icon}</div>
        <div style="flex:1;min-width:0">
          <div style="font-weight:700;font-size:16px;font-family:var(--mono)">${d.id}</div>
          <div style="font-size:11.5px;color:var(--text2)">${d.loc}</div>
        </div>
        <div style="display:flex;gap:7px;align-items:center;flex-wrap:wrap">${devCatBadge(d.cat)} ${devStBadge(d.st)}</div>
      </div>
    </div>
    <div class="maq-tab-bar">
      <button class="maq-dtab${activeTab==='estado'?' active':''}" data-tab="estado" onclick="maqSwitchDTab('estado')">Estado actual</button>
      <button class="maq-dtab${activeTab==='medidas'?' active':''}" data-tab="medidas" onclick="maqSwitchDTab('medidas')">📊 Medidas</button>
    </div>
    <div id="maqDtabContent"></div>`;

  maqRenderDtabContent(d, activeTab);
}

function maqSelectDevice(id) { maqState.selected = id; maqRender(); }
function maqBackToList()     { maqState.selected = null; maqState.dtab = 'estado'; maqRender(); }
function maqSetPage(p)       { maqState.page = p; maqRender(); }
function maqSetCat(cat) {
  maqState.cat = cat; maqState.page = 0;
  document.querySelectorAll('.maq-chip').forEach(el => el.classList.toggle('active', el.dataset.cat === cat));
  maqRender();
}
function maqSearch(v) { maqState.q = v.toLowerCase(); maqState.page = 0; maqRender(); }

// ── MAQ MEDIDAS ──

function maqGenHourlyPoints(startStr, endStr) {
  const start = new Date(startStr + 'T00:00:00');
  const end   = new Date(endStr   + 'T23:00:00');
  const allPoints = [];
  const cur = new Date(start);
  while (cur <= end && allPoints.length < 24 * 90) {
    allPoints.push(new Date(cur));
    cur.setHours(cur.getHours() + 1);
  }
  const days = Math.ceil(allPoints.length / 24);
  const stepH = days <= 1 ? 1 : days <= 3 ? 3 : days <= 7 ? 6 : days <= 14 ? 12 : 24;
  const displayPoints = [], labels = [];
  for (let i = 0; i < allPoints.length; i += stepH) {
    const pt = allPoints[i];
    displayPoints.push(pt);
    const h = pt.getHours();
    if (h === 0) {
      labels.push(pt.toLocaleDateString('es-ES', {day:'2-digit', month:'short'}).replace('.',''));
    } else {
      labels.push(h.toString().padStart(2,'0') + ':00');
    }
  }
  return { allPoints, displayPoints, labels, stepH };
}

function maqSimMetricHourly(d, metricKey, points) {
  const h = d.id.split('').reduce((a,c) => (a*31 + c.charCodeAt(0)) & 0xffff, 0);
  const rand = (i, s=1) => Math.abs(Math.sin((h + i*127 + s*31))) % 1;
  const working = (pt, i) => { const hr = pt.getHours(); return hr >= 6 && hr <= 22 && rand(i,7) > 0.15; };

  switch (metricKey) {
    case 'horas': {
      let cum = 190 + rand(0,13) * 60;
      return points.map((pt,i) => { if (working(pt,i)) cum += rand(i,17)*0.85+0.05; return +cum.toFixed(1); });
    }
    case 'comb_util': {
      const rph = d.cat==='Pala grande'?22:d.cat==='Pala mediana'?15:35;
      let cum = 2600 + rand(0,19) * 500;
      return points.map((pt,i) => { if (working(pt,i)) cum += rph*(0.6+rand(i,23)*0.8); return Math.round(cum); });
    }
    case 'comb_rest': {
      const cap = d.cat==='Pala grande'?800:d.cat==='Pala mediana'?500:1200;
      const rph = d.cat==='Pala grande'?22:d.cat==='Pala mediana'?15:35;
      let lv = cap * (0.5 + rand(0,31) * 0.4);
      return points.map((pt,i) => {
        if (working(pt,i)) lv -= rph*(0.6+rand(i,29)*0.8);
        if (lv < cap * 0.08) lv = cap * (0.75 + rand(i,41) * 0.2);
        return Math.round(Math.max(0, Math.min(cap, lv)));
      });
    }
    case 'carga': {
      const rph = d.cat==='Pala grande'?55:d.cat==='Pala mediana'?35:180;
      let cum = 0;
      return points.map((pt,i) => { if (working(pt,i)) cum += rph*(rand(i,41)*0.9+0.1); return Math.round(cum); });
    }
    case 'dist': {
      let cum = 0;
      return points.map((pt,i) => { if (working(pt,i)) cum += rand(i,53)*1.4+0.05; return +cum.toFixed(1); });
    }
  }
  return [];
}

function maqMedidasHTML(d) {
  const today = new Date();
  const dfEnd   = today.toISOString().split('T')[0];
  const dfStart = new Date(today - 7*864e5).toISOString().split('T')[0];
  return `
    <div class="card" style="margin-top:10px">
      <div class="card-header">
        <div class="card-title"><span class="card-title-bar" style="background:var(--blue)"></span>Configurar medidas</div>
      </div>
      <div style="padding:12px 14px">
        <div style="display:flex;flex-wrap:wrap;gap:12px;align-items:center;margin-bottom:12px">
          <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap">
            <label style="font-size:11px;color:var(--text2);font-weight:600">Fecha inicio</label>
            <input type="date" id="maqMedStart" value="${dfStart}" class="maq-med-input">
            <label style="font-size:11px;color:var(--text2);font-weight:600">Fecha fin</label>
            <input type="date" id="maqMedEnd" value="${dfEnd}" class="maq-med-input">
          </div>
          <button class="btn-primary" onclick="maqGenMedidas('${d.id}')" style="padding:6px 18px;font-size:12px">Generar gráficos</button>
        </div>
        <div style="display:flex;flex-wrap:wrap;gap:8px">
          ${MAQ_METRICS.map(m => `
            <label class="maq-med-chk-label">
              <input type="checkbox" id="maqMedChk-${m.key}" checked>
              <span style="width:8px;height:8px;border-radius:50%;background:${m.color};display:inline-block;flex-shrink:0"></span>
              ${m.label}
            </label>`).join('')}
        </div>
      </div>
    </div>
    <div id="maqMedidasCharts" style="display:flex;flex-direction:column;gap:10px;margin-top:10px"></div>`;
}

function maqGenMedidas(id) {
  const d = MAQUINARIA_DATA.find(m => m.id === id);
  if (!d) return;
  const startEl = document.getElementById('maqMedStart');
  const endEl   = document.getElementById('maqMedEnd');
  if (!startEl || !endEl) return;
  const startStr = startEl.value, endStr = endEl.value;
  if (!startStr || !endStr || startStr > endStr) { alert('Rango de fechas inválido'); return; }

  maqMedidasCharts.forEach(c => { try { c.destroy(); } catch(e) {} });
  maqMedidasCharts = [];

  const { allPoints, displayPoints, labels, stepH } = maqGenHourlyPoints(startStr, endStr);
  const container = document.getElementById('maqMedidasCharts');
  if (!container) return;

  const selected = MAQ_METRICS.filter(m => {
    const chk = document.getElementById('maqMedChk-' + m.key);
    return chk && chk.checked;
  });
  if (!selected.length) {
    container.innerHTML = '<div style="padding:24px;text-align:center;color:var(--text3);font-size:12px">Selecciona al menos una métrica</div>';
    return;
  }

  const startFmt = new Date(startStr + 'T00:00:00').toLocaleDateString('es-ES', {day:'2-digit', month:'short'}).replace('.','');
  const endFmt   = new Date(endStr   + 'T00:00:00').toLocaleDateString('es-ES', {day:'2-digit', month:'short'}).replace('.','');

  container.innerHTML = selected.map(m =>
    `<div class="card">
       <div class="card-header">
         <div class="card-title">
           <span class="card-title-bar" style="background:${m.color}"></span>
           ${m.label}
           <span style="font-size:10px;color:var(--text3);margin-left:6px;font-weight:400">${startFmt} → ${endFmt}</span>
         </div>
         <div style="font-size:10px;color:var(--text3)">Unidad: ${m.unit}</div>
       </div>
       <div style="padding:12px 14px"><div class="chart-wrap" style="height:180px"><canvas id="maqMedChart-${m.key}"></canvas></div></div>
     </div>`
  ).join('');

  selected.forEach(m => {
    const allData = maqSimMetricHourly(d, m.key, allPoints);
    const data = allData.filter((_, i) => i % stepH === 0);
    const canvas = document.getElementById('maqMedChart-' + m.key);
    if (!canvas) return;
    const chart = new Chart(canvas, {
      type: 'line',
      data: {
        labels,
        datasets: [{
          label: m.label, data,
          borderColor: m.color, backgroundColor: m.color + '18',
          borderWidth: 1.5,
          pointRadius: 0,
          pointHoverRadius: 4,
          fill: true, tension: 0.3,
        }]
      },
      options: {
        responsive: true, maintainAspectRatio: false,
        plugins: { legend:{display:false}, tooltip:{callbacks:{label:ctx=>` ${ctx.raw} ${m.unit}`}} },
        scales: {
          x: {
            grid: {display:false},
            ticks: { autoSkip: true, maxTicksLimit: 12, maxRotation: 0, font: {size:9} }
          },
          y: { grid, ticks:{callback:v=>v+' '+m.unit, font:{size:9}} }
        }
      }
    });
    maqMedidasCharts.push(chart);
  });
}

function maqSwitchDTab(tab) {
  maqState.dtab = tab;
  document.querySelectorAll('.maq-dtab').forEach(el => el.classList.toggle('active', el.dataset.tab === tab));
  const d = MAQUINARIA_DATA.find(m => m.id === maqState.selected);
  if (d) maqRenderDtabContent(d, tab);
}

function maqRenderDtabContent(d, tab) {
  const el = document.getElementById('maqDtabContent');
  if (!el) return;
  maqMedidasCharts.forEach(c => { try { c.destroy(); } catch(e) {} });
  maqMedidasCharts = [];

  if (tab === 'medidas') { el.innerHTML = maqMedidasHTML(d); return; }

  const cfg = DEV_CATS_CFG[d.cat] || { icon:'⚙', bg:'#F3F4F6', c:'#6B7280', tx:'#374151' };
  const m = devMaint(d);
  const alerts = devAlerts(d);
  const sevCfg = { aviso:['#D97706','#FEF3C7'], alerta:['#DC2626','#FEE2E2'], info:['#2563EB','#DBEAFE'] };
  const maintRow = (l,v) => `<div class="dev-maint-row"><span class="dev-maint-label">${l}</span><span class="dev-maint-val">${v}</span></div>`;

  el.innerHTML = `
    <div class="card" style="margin-top:10px">
      <div class="card-header"><div class="card-title"><span class="card-title-bar" style="background:${cfg.c||'var(--blue)'}"></span>Estado actual</div></div>
      <div style="padding:10px 14px 12px">${maqDetailHtml(d)}</div>
    </div>

    <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-top:10px">
      <div class="card">
        <div class="card-header"><div class="card-title"><span class="card-title-bar" style="background:var(--text3)"></span>Ficha técnica</div></div>
        <div style="padding:10px 14px">
          ${maintRow('Nº serie', `<span style="font-family:var(--mono);font-size:11.5px">${m.serial}</span>`)}
          ${maintRow('Firmware', `<span style="font-family:var(--mono);font-size:11.5px">${m.fw}</span>`)}
          ${maintRow('Instalación', m.inst)}
          ${maintRow('Días en servicio', `<strong>${m.dias}</strong> días`)}
          ${maintRow('Último mant.', m.ultimaMant)}
          ${maintRow('Próx. mant.', `<strong style="color:var(--blue)">${m.proxMant}</strong>`)}
          ${maintRow('Garantía hasta', m.gar)}
        </div>
      </div>
      <div class="card">
        <div class="card-header"><div class="card-title"><span class="card-title-bar" style="background:var(--amber)"></span>Historial de alertas</div></div>
        <div style="padding:10px 14px">
          ${alerts.map(a => {
            const [c,bg] = sevCfg[a.sev] || sevCfg.info;
            return `<div class="dev-alert-row" style="border-left:3px solid ${c};background:${bg}30">
              <span class="dev-alert-time">${a.t}</span>
              <span class="dev-alert-msg">${a.msg}</span>
            </div>`;
          }).join('')}
        </div>
      </div>
    </div>`;
}

function maqOpenFromMap(machineId) {
  const d = MAQUINARIA_DATA.find(m => m.id.toLowerCase() === (machineId || '').toLowerCase());
  mapClosePanel();
  switchTab('maquinaria');
  if (d) {
    maqState.selected = d.id;
    maqState.dtab = 'medidas';
    maqRender();
  }
}

function maqVerFichaFromMap(machineId) {
  const d = MAQUINARIA_DATA.find(m => m.id.toLowerCase() === (machineId || '').toLowerCase());
  mapClosePanel();
  switchTab('maquinaria');
  if (d) {
    maqState.selected = d.id;
    maqState.dtab = 'estado';
    maqRender();
  }
}

// ── CHARTS ──
Chart.defaults.font.family = "'Outfit', sans-serif";
Chart.defaults.font.size = 10;
Chart.defaults.color = '#A8A49C';
Chart.defaults.plugins.legend.display = false;
const grid = { color: 'rgba(0,0,0,0.05)', drawBorder: false };
const CHART_PALETTE = ['#2563EB','#16A34A','#D97706','#7C3AED','#DC2626','#0891B2','#EA580C','#059669','#DB2777','#4F46E5','#0369A1','#15803D'];

function legendIsolateClick(_e, item, legend) {
  const idx = item.datasetIndex;
  const chart = legend.chart;
  const n = chart.data.datasets.length;
  const alreadyIsolated = [...Array(n).keys()].filter(i=>i!==idx).every(i=>!chart.isDatasetVisible(i));
  for(let i=0;i<n;i++) chart.setDatasetVisibility(i, alreadyIsolated || i===idx);
  chart.update();
}

function isolateDataset(chart, idx) {
  const n = chart.data.datasets.length;
  const alreadyIsolated = [...Array(n).keys()].filter(i=>i!==idx).every(i=>!chart.isDatasetVisible(i));
  for(let i=0;i<n;i++) chart.setDatasetVisibility(i, alreadyIsolated || i===idx);
  chart.update();
  const items = chart.canvas.closest('.card')?.querySelectorAll('.cl-item');
  if(items) items.forEach((el,i)=>el.classList.toggle('cl-muted', !chart.isDatasetVisible(i)));
}

const SALIDAS_DS = [
  { label:'ALUMINA (WHARFE RIVER 17/12/25)',           cliente:'MSC Lines',       data:[0,  670, 0,  0] },
  { label:'ARCILLA (LUVIA 16/04/26 ARC)',              cliente:'Ibero-Clays',     data:[50, 840, 0,  0] },
  { label:'CLINKER (NOOTKA ISLAND 02/04/26)',          cliente:'Cementos Unión',  data:[0,   85, 0,  0] },
  { label:'ESCORIA (METIS SPIRIT 08/04/26)',           cliente:'Fertiberia',      data:[0, 2100, 0,  0] },
  { label:'TRIGO CANADIENSE (60919362-30 CONQUENSE)',  cliente:'Harinera del Mar',data:[0, 1000, 0, 30] },
  { label:'TRIGO SERBIO (VIENNA 20/04/26)',            cliente:'Harinera del Mar',data:[0,    0, 0,  0] },
  { label:'UREA (SAHIN 20/04/26)',                     cliente:'Fertiberia',      data:[0,    0, 0,  0] },
];

// Las series de arriba son el demo estático. Con backend, `refrescarOperaciones()`
// las sustituye por las salidas reales de báscula (ver más abajo).
//
// Ancho de barra fijo, el mismo con 7 materiales que con 1: Chart.js reparte el hueco
// de cada franja entre las series que haya, así que sin grosor fijo la gráfica pasaría
// de barras finas a barrotes en cuanto un día tuviera pocas salidas.
const ANCHO_BARRA_SALIDAS = 15;

const salidaChart = new Chart(document.getElementById('chartSalidas'), {
  type: 'bar',
  data: {
    labels: ['Madrugada','Mañana','Tarde','Noche'],
    datasets: SALIDAS_DS.map((d,i)=>({
      label: d.label, cliente: d.cliente,
      data: d.data, backgroundColor: CHART_PALETTE[i % CHART_PALETTE.length],
      borderRadius: 3, barThickness: ANCHO_BARRA_SALIDAS
    }))
  },
  options: {
    responsive:true, maintainAspectRatio:false,
    plugins: {
      legend: {
        display: true,
        position: 'bottom',
        labels: { boxWidth:8, boxHeight:8, usePointStyle:true, pointStyle:'circle', padding:10, font:{size:10} },
        onClick: legendIsolateClick
      },
      tooltip: {
        callbacks: {
          label: ctx => ` ${ctx.dataset.label}: ${(ctx.raw||0).toLocaleString('es-ES')} T`,
          afterLabel: ctx => `   Cliente: ${ctx.dataset.cliente}`
        }
      }
    },
    scales: { x:{grid:{display:false}}, y:{grid, ticks:{callback:v=>v.toLocaleString('es-ES')+'T'}} }
  }
});

const campaOpsChart = new Chart(document.getElementById('chartCampasOps'), {
  type: 'bar',
  data: {
    labels: ['C06','C07','C09','C12','C14','C16','C17'],
    datasets: [
      {label:'Arcilla',    data:[0,0,0,5000,0,0,0],         backgroundColor:'#D97706', barPercentage:0.7},
      {label:'Caolín',     data:[0,2600,0,0,0,0,0],         backgroundColor:'#F59E0B', barPercentage:0.7},
      {label:'Feldespato', data:[29000,0,16000,55000,0,8000,9000], backgroundColor:'#FCD34D', barPercentage:0.7},
      {label:'Otros',      data:[0,0,0,0,45000,0,0],        backgroundColor:'#A8A49C', barPercentage:0.7}
    ]
  },
  options: { responsive:true, maintainAspectRatio:false, scales: { x:{grid:{display:false},stacked:true}, y:{grid,stacked:true,ticks:{callback:v=>(v/1000)+'k'}} } }
});

const muelleChart = new Chart(document.getElementById('chartMuelle'), {
  type: 'bar',
  data: {
    labels: ['MUELLE'],
    datasets: [
      {label:'Coque (Residuo)',data:[12622],backgroundColor:'#1A1A1A',barThickness:90},
      {label:'Carga General',data:[27],backgroundColor:'#888',barThickness:90},
      {label:'Coque (Enero 25)',data:[10887],backgroundColor:'#444',barThickness:90},
      {label:'Coque (Marzo 26)',data:[3550],backgroundColor:'#2d2d2d',barThickness:90},
      {label:'Feldespato Samca',data:[3550],backgroundColor:'#B45309',barThickness:90,borderWidth:1,borderColor:'#fff',borderSkipped:false},
      {label:'Feldespato 30/03',data:[23029],backgroundColor:'#F59E0B',barThickness:90,borderWidth:1,borderColor:'#fff',borderSkipped:false},
      {label:'Arcilla 27/03',data:[1557],backgroundColor:'#FDE68A',barThickness:90,borderWidth:1,borderColor:'#fff',borderSkipped:false}
    ]
  },
  options: {
    responsive:true, maintainAspectRatio:false,
    plugins:{ legend:{display:false}, tooltip:{callbacks:{
      label: ctx => `${ctx.dataset.label}: ${ctx.raw.toLocaleString('es-ES')} T`,
      // De dónde sale la cifra: nadie pesa el montón, se deduce del balance.
      afterLabel: ctx => {
        const d = ctx.dataset;
        if (d.descargado == null) return '';
        return `  Descargado ${d.descargado.toLocaleString('es-ES')} T`
             + ` − retirado ${d.retirado.toLocaleString('es-ES')} T`;
      }
    }} },
    scales: { x:{stacked:true,grid:{display:false}}, y:{stacked:true,grid,ticks:{callback:v=>(v/1000).toFixed(0)+'k T'}} }
  }
});

// ── OPERACIONES EN VIVO ──────────────────────────────────────────────────────
//
// Las dos gráficas de arriba nacen con datos de demo. Con backend disponible se
// sustituyen por movimientos reales, y las dos se mueven con el mismo hecho: registrar
// la salida de un camión sube "Salidas de material" y baja lo que queda en el muelle.

const PALETA_MATERIAL = ['#D97706','#2563EB','#16A34A','#7C3AED','#DC2626','#0891B2','#DB2777','#65A30D'];

/** Color estable por material: el mismo montón conserva su color entre refrescos. */
function colorMaterial(nombre, i) {
  const mapa = { clinker:'#6B7280', arcilla:'#D97706', caolin:'#F59E0B', feldespato:'#FCD34D',
                 trigo:'#CA8A04', soja:'#65A30D', coque:'#1A1A1A', cemento:'#9CA3AF' };
  const clave = (nombre || '').toLowerCase();
  for (const k in mapa) if (clave.includes(k)) return mapa[k];
  return PALETA_MATERIAL[i % PALETA_MATERIAL.length];
}

async function refrescarOperaciones() {
  if (typeof _apiOnline === 'undefined' || !_apiOnline) return;

  const [salidas, muelle] = await Promise.all([apiGetSalidas(), apiGetMuelle()]);

  // ── Salidas de material: una serie por material, un valor por franja ──
  if (salidas && salidaChart) {
    salidaChart.data.labels = salidas.franjas;
    salidaChart.data.datasets = salidas.series.map((s, i) => ({
      label: s.material,
      cliente: (s.clientes || []).join(', ') || '—',
      data: s.toneladas,
      backgroundColor: colorMaterial(s.material, i),
      borderRadius: 3,
      // Grosor fijo: si se dejara al reparto automático, la barra engordaría al haber
      // pocos materiales y la gráfica cambiaría de aspecto según el día.
      barThickness: ANCHO_BARRA_SALIDAS,
    }));
    // Sin salidas, el eje se queda sin escala y la tarjeta parece rota. Se le da un
    // techo mínimo para que conserve la rejilla y el mismo alto de siempre.
    salidaChart.options.scales.y.suggestedMax = salidas.series.length ? undefined : 100;
    salidaChart.update();

    const sub = document.getElementById('salidasSubtitulo');
    if (sub) {
      sub.textContent = salidas.camiones
        ? `Hoy · ${salidas.totalT.toLocaleString('es-ES')} T en ${salidas.camiones} ${salidas.camiones === 1 ? 'camión' : 'camiones'}`
        : 'Hoy · sin salidas registradas';
    }
  }

  // ── Muelle: lo descargado que todavía no se han llevado los camiones ──
  if (muelle && muelleChart) {
    const conStock = muelle.materiales.filter(m => m.enMuelleT > 0);
    muelleChart.data.datasets = conStock.map((m, i) => ({
      label: m.material,
      data: [m.enMuelleT],
      descargado: m.descargadoT,
      retirado: m.retiradoT,
      backgroundColor: colorMaterial(m.material, i),
      barThickness: 90,
    }));
    muelleChart.update();

    const sub = document.getElementById('muelleSubtitulo');
    if (sub) {
      sub.textContent = conStock.length
        ? `${muelle.totalT.toLocaleString('es-ES')} T en ${conStock.length} material${conStock.length === 1 ? '' : 'es'}`
        : 'Muelle vacío';
    }
  }
}

new Chart(document.getElementById('chartOcup'), {
  type: 'bar',
  data: {
    labels: ['Ext.','Int.'],
    datasets: [
      {label:'EXTERNO',data:[51.07,null],backgroundColor:'#2563EB',borderRadius:4,barThickness:36},
      {label:'INTERNO',data:[null,53.07],backgroundColor:'#D97706',borderRadius:4,barThickness:36}
    ]
  },
  options: {
    responsive:true, maintainAspectRatio:false,
    plugins:{ tooltip:{ callbacks:{ label:ctx=>`${ctx.dataset.label}: ${ctx.raw}%` } } },
    scales: { x:{grid:{display:false}}, y:{grid,min:49,max:56,ticks:{callback:v=>v+'%',stepSize:1}} }
  }
});

// ── ALMACENES PSC ──
const PSC_LABELS = [
  'ALMACEN_1','ALMACEN_2','ALMACEN_3','ALMACEN_4','ALMACEN_5',
  'ALMACEN_6','ALMACEN_7','ALMACEN_8','ALMACEN_9','ALMACEN_10','ALMACEN_11'
];
const PSC_DS = [
  //                                                           1     2     3     4     5     6     7     8     9    10    11
  { label:'AZUFRE (RECEP TURGUT SAHIN)',                data:[4991,    0,    0,    0,    0,    0,    0,    0,    0,    0,    0] },
  { label:'AZUFRE (RECEP AZUFRE JULIO 25)',             data:[   0,    0,    0,    0,    0,    0,    0,    0,    0,    0,    0] },
  { label:'CLINKER (NOOTKA ISLAND 02/04/26)',           data:[   0, 4444,    0,    0,    0,    0,    0,    0,    0,    0,    0] },
  { label:'TRIGO BULGARO MF (SUNDA 23/03/26)',          data:[   0,    0,    0, 4169,    0,    0,    0,    0,    0,    0,    0] },
  { label:'TRIGO CANADIENSE (FEDERAL COLUMBIA 28/08/25)',data:[  0,    0,    0,    0,  851,    0,    0,    0,    0,    0,    0] },
  { label:'TRIGO BULGARO E (SUNDA 23/03/26)',           data:[   0,    0,    0,    0,    0,    0, 3856,    0,    0,    0,    0] },
  { label:'TRIGO RUMANO 12% (SEA BRAVERY 12/02/26)',    data:[   0,    0,    0,    0,    0,    0,    0,  620,    0, 2349,    0] },
  { label:'TRIGO SERBIO (VIENNA 20/04/26)',             data:[   0,    0,    0,    0,    0,    0,    0,    0,  769,    0,  693] },
];
const legendBottomOpts = {
  display: true, position: 'bottom',
  labels: { boxWidth:8, boxHeight:8, usePointStyle:true, pointStyle:'circle', padding:10, font:{size:10} },
  onClick: legendIsolateClick
};
new Chart(document.getElementById('chartAlmPSC'), {
  type: 'bar',
  data: {
    labels: PSC_LABELS,
    datasets: PSC_DS.map((d,i)=>({ label:d.label, data:d.data, backgroundColor:CHART_PALETTE[i % CHART_PALETTE.length], borderRadius:3, barPercentage:0.8, stack:'psc' }))
  },
  options: {
    responsive:true, maintainAspectRatio:false,
    plugins: { legend: legendBottomOpts, tooltip:{ callbacks:{ label:ctx=>` ${ctx.dataset.label}: ${(ctx.raw||0).toLocaleString('es-ES')} T` } } },
    scales: { x:{grid:{display:false},stacked:true}, y:{grid,stacked:true,ticks:{callback:v=>v.toLocaleString('es-ES')+' T'}} }
  }
});

// ── ALMACENES EXTERNOS ──
const EXT_LABELS = [
  'ALMACEN-SATO_1','ALMACEN-SATO_2','ALMACEN-SATO_3',
  'FERTUSA_1','FERTUSA_2','FERTUSA_3','FERTUSA_4',
  'HORBAGON_1','HORBAGON_2','HORBAGON_3','HORBAGON_4','HORBAGON_5',
  'LEATRANSA-SUR_3','LEATRANSA-SUR_4',
  'RALLO_1','RALLO_2','RALLO_3','RALLO_4','RALLO_6','RALLO_7','RALLO_8',
  'RALLO_9','RALLO_10','RALLO_11','RALLO_12','RALLO_13','RALLO_14',
  'VILLAMARGO_1'
];
// helper: sparse array for 28 labels
function ext(vals) {
  const a = new Array(28).fill(0);
  Object.entries(vals).forEach(([i,v]) => { a[+i] = v; });
  return a;
}
const EXT_DS = [
  { label:'PHOSPHOACTIVE 01.35.00 (RECEP PHOSPHOACTIVE 01.35.00 LEATRANSA)', color:'#DC2626', data: ext({12:5530}) },
  { label:'ARCILLA (IBSB-010)',                                               color:'#D97706', data: ext({1:1295, 2:1867}) },
  { label:'ALUMINA (RECEP. ALUMINA SG70F ALEMANIA)',                          color:'#2563EB', data: ext({27:2190}) },
  { label:'UBESOL (RECEPCION UBESOL PLUS EN FERTUSA)',                        color:'#16A34A', data: ext({3:0, 4:4629, 5:4177, 6:1418}) },
  { label:'TRIGO LITUANO (JNS PROSPERITY 05/01/26)',                          color:'#7C3AED', data: ext({7:6400, 8:884, 9:447}) },
  { label:'TRIGO POLACO 14 (ASTRO VEGA 04/11/25)',                            color:'#0891B2', data: ext({}) },
  { label:'FELDESPATO (RECEPCION FELDESPATO)',                                 color:'#EA580C', data: ext({0:32, 1:3632}) },
  { label:'TRIGO RUMANO 12% (SEA BRAVERY 12/02/26)',                          color:'#059669', data: ext({13:11014}) },
  { label:'TRIGO SERBIO (VIENNA 20/04/26)',                                   color:'#DB2777', data: ext({}) },
  { label:'ARCILLA (IBAP-05)',                                                 color:'#4F46E5', data: ext({}) },
  { label:'ALUMINA (WHARFE RIVER. 17/12/25)',                                  color:'#0369A1', data: ext({27:247}) },
  { label:'SULFATO AMONICO (RECEP. SULFATO LEATRANSA)',                        color:'#15803D', data: ext({}) },
];
new Chart(document.getElementById('chartAlmExt'), {
  type: 'bar',
  data: {
    labels: EXT_LABELS,
    datasets: EXT_DS.map(d=>({ label:d.label, data:d.data, backgroundColor:d.color, borderRadius:3, barPercentage:0.8, stack:'ext' }))
  },
  options: {
    responsive:true, maintainAspectRatio:false,
    plugins: { legend: legendBottomOpts, tooltip:{ callbacks:{ label:ctx=>` ${ctx.dataset.label}: ${(ctx.raw||0).toLocaleString('es-ES')} T` } } },
    scales: { x:{grid:{display:false},stacked:true}, y:{grid,stacked:true,ticks:{callback:v=>v.toLocaleString('es-ES')+' T'}} }
  }
});

// ── ALMACENES TAB ──
const almPSCMeta = [
  {id:'ALMACEN_1',  capT:6000,  cliente:'Fertiberia',       turno:'Mañana',  acceso:'ACC_PSC1'},
  {id:'ALMACEN_2',  capT:6000,  cliente:'Cementos Unión',   turno:'Tarde',   acceso:'ACC_PSC2'},
  {id:'ALMACEN_3',  capT:5000,  cliente:'—',                turno:'—',       acceso:'ACC_PSC3'},
  {id:'ALMACEN_4',  capT:5500,  cliente:'Harinera del Mar', turno:'Mañana',  acceso:'ACC_PSC4'},
  {id:'ALMACEN_5',  capT:1500,  cliente:'Harinera del Mar', turno:'Mañana',  acceso:'ACC_PSC5'},
  {id:'ALMACEN_6',  capT:5000,  cliente:'—',                turno:'—',       acceso:'ACC_PSC6'},
  {id:'ALMACEN_7',  capT:5000,  cliente:'Harinera del Mar', turno:'Tarde',   acceso:'ACC_PSC7'},
  {id:'ALMACEN_8',  capT:1200,  cliente:'Harinera del Mar', turno:'Mañana',  acceso:'ACC_PSC8'},
  {id:'ALMACEN_9',  capT:1200,  cliente:'Harinera del Mar', turno:'Tarde',   acceso:'ACC_PSC9'},
  {id:'ALMACEN_10', capT:4000,  cliente:'Harinera del Mar', turno:'Mañana',  acceso:'ACC_PSC10'},
  {id:'ALMACEN_11', capT:1200,  cliente:'Harinera del Mar', turno:'Tarde',   acceso:'ACC_PSC11'},
];

const almExtMeta = [
  {id:'ALMACEN-SATO_1',  capT:5000,  cliente:'Samca',            turno:'Mañana',  acceso:'ACC_S1'},
  {id:'ALMACEN-SATO_2',  capT:8000,  cliente:'Samca',            turno:'Tarde',   acceso:'ACC_S2'},
  {id:'ALMACEN-SATO_3',  capT:3000,  cliente:'Ibero-Clays',      turno:'Mañana',  acceso:'ACC_S3'},
  {id:'FERTUSA_1',        capT:5000,  cliente:'—',                turno:'—',       acceso:'ACC_F1'},
  {id:'FERTUSA_2',        capT:6000,  cliente:'Fertiberia',       turno:'Mañana',  acceso:'ACC_F2'},
  {id:'FERTUSA_3',        capT:5000,  cliente:'Fertiberia',       turno:'Tarde',   acceso:'ACC_F3'},
  {id:'FERTUSA_4',        capT:2500,  cliente:'Fertiberia',       turno:'Mañana',  acceso:'ACC_F4'},
  {id:'HORBAGON_1',       capT:8000,  cliente:'Harinera del Mar', turno:'Mañana',  acceso:'ACC_H1'},
  {id:'HORBAGON_2',       capT:1000,  cliente:'Harinera del Mar', turno:'Tarde',   acceso:'ACC_H2'},
  {id:'HORBAGON_3',       capT:300,   cliente:'Harinera del Mar', turno:'Mañana',  acceso:'ACC_H3'},
  {id:'HORBAGON_4',       capT:1000,  cliente:'—',                turno:'—',       acceso:'ACC_H4'},
  {id:'HORBAGON_5',       capT:1000,  cliente:'—',                turno:'—',       acceso:'ACC_H5'},
  {id:'LEATRANSA-SUR_3',  capT:8000,  cliente:'Leatransa',        turno:'Mañana',  acceso:'ACC_L3'},
  {id:'LEATRANSA-SUR_4',  capT:13000, cliente:'Leatransa',        turno:'Tarde',   acceso:'ACC_L4'},
  {id:'RALLO_1',          capT:2000,  cliente:'—',                turno:'—',       acceso:'ACC_R1'},
  {id:'RALLO_2',          capT:2000,  cliente:'—',                turno:'—',       acceso:'ACC_R2'},
  {id:'RALLO_3',          capT:2000,  cliente:'—',                turno:'—',       acceso:'ACC_R3'},
  {id:'RALLO_4',          capT:2000,  cliente:'—',                turno:'—',       acceso:'ACC_R4'},
  {id:'RALLO_6',          capT:2000,  cliente:'—',                turno:'—',       acceso:'ACC_R6'},
  {id:'RALLO_7',          capT:2000,  cliente:'—',                turno:'—',       acceso:'ACC_R7'},
  {id:'RALLO_8',          capT:2000,  cliente:'—',                turno:'—',       acceso:'ACC_R8'},
  {id:'RALLO_9',          capT:2000,  cliente:'—',                turno:'—',       acceso:'ACC_R9'},
  {id:'RALLO_10',         capT:2000,  cliente:'—',                turno:'—',       acceso:'ACC_R10'},
  {id:'RALLO_11',         capT:2000,  cliente:'—',                turno:'—',       acceso:'ACC_R11'},
  {id:'RALLO_12',         capT:2000,  cliente:'—',                turno:'—',       acceso:'ACC_R12'},
  {id:'RALLO_13',         capT:2000,  cliente:'—',                turno:'—',       acceso:'ACC_R13'},
  {id:'RALLO_14',         capT:2000,  cliente:'—',                turno:'—',       acceso:'ACC_R14'},
  {id:'VILLAMARGO_1',     capT:3500,  cliente:'Villamargo SA',    turno:'Mañana',  acceso:'ACC_V1'},
];

function almOcup(datasets, idx) {
  return datasets.reduce((s, ds) => s + (ds.data[idx] || 0), 0);
}
function almMats(datasets, idx) {
  return datasets.filter(ds => (ds.data[idx] || 0) > 0).map(ds => ds.label);
}
function almColor(pct) {
  if(pct > 100) return {bar:'#DC2626', bg:'#FEE2E2', text:'#991B1B', label:'Sobrecap.'};
  return getCampaColor(pct);
}

function almFriendlyName(id) {
  const prefixes = [
    ['ALMACEN-SATO', 'SATO'],
    ['LEATRANSA-SUR', 'Leatransa Sur'],
    ['ALMACEN', 'Almacén'],
    ['FERTUSA', 'Fertusa'],
    ['HORBAGON', 'Horbagón'],
    ['RALLO', 'Rallo'],
    ['VILLAMARGO', 'Villamargo'],
  ];
  for (const [key, val] of prefixes) {
    if (id.startsWith(key)) return val + ' ' + id.slice(key.length + 1);
  }
  return id.replace(/_/g, ' ');
}

function renderAlmCards(meta, datasets, gridId, selectFn) {
  document.getElementById(gridId).innerHTML = meta.map((a, i) => {
    const ocup = almOcup(datasets, i);
    const pct  = Math.round(ocup / a.capT * 100);
    const s    = almColor(pct);
    const name = almFriendlyName(a.id);
    const sub  = a.cliente !== '—' ? a.cliente : `${(a.capT / 1000).toFixed(1)}k T cap.`;
    return `<div class="campa-card" id="almcard-${a.id}" onclick="${selectFn}('${a.id}')">
      <div style="display:flex;align-items:flex-start;justify-content:space-between;margin-bottom:2px">
        <div class="campa-name">${name}</div>
        ${s ? `<span class="badge" style="background:${s.bg};color:${s.text};font-size:9px">${s.label}</span>` : ''}
      </div>
      <div class="campa-cap">${sub}</div>
      <div class="campa-bar-bg"><div class="campa-bar-fill" style="width:${Math.min(100,pct)}%;background:${s?.bar??'var(--surface2)'}"></div></div>
      <div class="campa-footer">
        <span class="campa-pct" style="color:${s?.text??'var(--text3)'}">${pct}%</span>
        <span class="campa-tons">${ocup.toLocaleString('es-ES')} T</span>
      </div>
    </div>`;
  }).join('');
}

function selectAlm(id, meta, datasets, _gridId, panelId, closeFn) {
  meta.forEach(a => document.getElementById('almcard-'+a.id)?.classList.remove('selected'));
  const panel = document.getElementById(panelId);
  const idx   = meta.findIndex(a => a.id === id);
  const a     = meta[idx];
  if(!a) { panel.className = 'detail-panel'; return; }
  document.getElementById('almcard-'+id).classList.add('selected');
  const ocup = almOcup(datasets, idx);
  const pct  = Math.round(ocup / a.capT * 100);
  const s    = almColor(pct);
  const mats = almMats(datasets, idx);
  panel.innerHTML = `
    <div class="dp-header">
      <div class="dp-badge" style="background:${s?.bg??'var(--surface2)'};color:${s?.text??'var(--text2)'}">${id.slice(0,3)}</div>
      <div>
        <div class="dp-title">${id}</div>
        <div class="dp-sub">${mats.length ? mats[0].split('(')[0].trim() : 'Sin stock'}</div>
      </div>
      ${s ? `<span class="badge" style="background:${s.bg};color:${s.text};margin-left:4px">${s.label} · ${pct}%</span>` : ''}
      <button class="close-btn" onclick="${closeFn}()">✕ Cerrar</button>
    </div>
    <div class="dp-body">
      <div>
        <div class="dp-col-title">Capacidad</div>
        <div class="dp-row"><span class="dp-label">Capacidad máx.</span><span class="dp-val">${a.capT.toLocaleString('es-ES')} T</span></div>
        <div class="dp-row"><span class="dp-label">Ocupación actual</span><span class="dp-val">${ocup.toLocaleString('es-ES')} T</span></div>
        <div class="dp-row" style="margin-top:6px"><span class="dp-label">% ocupación</span><span style="font-size:22px;font-weight:700;color:${s?.text??'var(--text3)'};font-family:var(--mono)">${pct}%</span></div>
        <div class="campa-bar-bg" style="margin-top:10px;height:5px"><div class="campa-bar-fill" style="width:${Math.min(100,pct)}%;background:${s?.bar??'var(--surface2)'}"></div></div>
      </div>
      <div>
        <div class="dp-col-title">Operación</div>
        <div class="dp-row"><span class="dp-label">Cliente</span><span class="dp-val">${a.cliente}</span></div>
        <div class="dp-row"><span class="dp-label">Turno</span><span class="dp-val">${a.turno}</span></div>
        <div class="dp-row"><span class="dp-label">Acceso</span><span class="dp-val">${a.acceso}</span></div>
        ${pct > 100 ? '<div class="maint-alert urgent" style="margin-top:8px;padding:8px 12px;border-radius:8px"><div class="maint-icon maint-icon-red">⚠</div><div style="font-size:11px"><div class="maint-title" style="font-size:11px">Sobrecapacidad — revisar urgente</div></div></div>' : ''}
      </div>
      <div>
        <div class="dp-col-title">Materiales almacenados</div>
        ${mats.length ? mats.map(m => `<span class="mat-tag">${m}</span>`).join('') : '<span style="font-size:11px;color:var(--text3)">Sin stock actualmente</span>'}
      </div>
    </div>`;
  panel.className = 'detail-panel open';
  panel.scrollIntoView({ behavior:'smooth', block:'nearest' });
}

function selectAlmPSC(id) { selectAlm(id, almPSCMeta, PSC_DS, 'almPSCGrid', 'almPSCDetail', 'closeAlmPSC'); }
function selectAlmExt(id) { selectAlm(id, almExtMeta, EXT_DS, 'almExtGrid', 'almExtDetail', 'closeAlmExt'); }
function closeAlmPSC() { almPSCMeta.forEach(a => document.getElementById('almcard-'+a.id)?.classList.remove('selected')); document.getElementById('almPSCDetail').className = 'detail-panel'; }
function closeAlmExt() { almExtMeta.forEach(a => document.getElementById('almcard-'+a.id)?.classList.remove('selected')); document.getElementById('almExtDetail').className = 'detail-panel'; }

let almExtTabChart;
function switchAlmSec(sec) {
  document.getElementById('alm-sec-psc').style.display = sec === 'psc' ? '' : 'none';
  document.getElementById('alm-sec-ext').style.display = sec === 'ext' ? '' : 'none';
  document.getElementById('ast-psc').classList.toggle('active', sec === 'psc');
  document.getElementById('ast-ext').classList.toggle('active', sec === 'ext');
  if(sec === 'ext') setTimeout(() => almExtTabChart?.resize(), 20);
}

function renderAlmExtCards(gridId, selectFn) {
  const items    = almExtMeta.map((a,i) => ({a, i, ocup: almOcup(EXT_DS,i)}));
  const active   = items.filter(x => x.ocup > 0);
  const inactive = items.filter(x => x.ocup === 0);

  const activeCard = ({a, ocup}) => {
    const pct = Math.round(ocup / a.capT * 100);
    const s   = almColor(pct);
    return `<div class="campa-card" id="almcard-${a.id}" onclick="${selectFn}('${a.id}')">
      <div style="display:flex;align-items:flex-start;justify-content:space-between;margin-bottom:2px">
        <div class="campa-name" style="font-size:12px">${a.id}</div>
        ${s ? `<span class="badge" style="background:${s.bg};color:${s.text};font-size:9px">${s.label}</span>` : ''}
      </div>
      <div class="campa-cap" style="font-size:10px">${(a.capT/1000).toFixed(1)}k T cap.</div>
      <div class="campa-bar-bg" style="margin:5px 0"><div class="campa-bar-fill" style="width:${Math.min(100,pct)}%;background:${s?.bar??'var(--surface2)'}"></div></div>
      <div class="campa-footer">
        <span class="campa-pct" style="color:${s?.text??'var(--text3)'}">${pct}%</span>
        <span class="campa-tons">${ocup.toLocaleString('es-ES')} T</span>
      </div>
    </div>`;
  };

  const inactiveCard = ({a}) => `
    <div class="alm-empty-card" id="almcard-${a.id}" onclick="${selectFn}('${a.id}')">
      <div class="alm-empty-id">${a.id}</div>
      <div class="alm-empty-cap">${(a.capT/1000).toFixed(1)}k T cap.</div>
      <div class="alm-empty-status">Sin stock</div>
    </div>`;

  document.getElementById(gridId).innerHTML = `
    <div class="alm-ext-track" style="margin-bottom:14px">
      <div class="alm-ext-inner">
        <div class="alm-ext-active-grid">
          ${active.map(activeCard).join('')}
        </div>
        <div class="alm-ext-divider">
          <span class="alm-ext-divider-label">Sin stock · ${inactive.length}</span>
        </div>
        <div class="alm-ext-inactive-grid">
          ${inactive.map(inactiveCard).join('')}
        </div>
      </div>
    </div>`;
}

renderAlmCards(almPSCMeta, PSC_DS, 'almPSCGrid', 'selectAlmPSC');
renderAlmExtCards('almExtGrid', 'selectAlmExt');

const almChartOpts = () => ({
  responsive: true, maintainAspectRatio: false,
  plugins: { legend: legendBottomOpts, tooltip: { callbacks: { label: ctx => ` ${ctx.dataset.label}: ${(ctx.raw||0).toLocaleString('es-ES')} T` } } },
  scales: { x:{grid:{display:false},stacked:true}, y:{grid,stacked:true,ticks:{callback:v=>v.toLocaleString('es-ES')+' T'}} }
});

new Chart(document.getElementById('chartAlmPSCtab'), {
  type: 'bar',
  data: { labels: PSC_LABELS, datasets: PSC_DS.map(d=>({ label:d.label, data:d.data, backgroundColor:'#DC2626', borderRadius:3, barPercentage:0.8, stack:'psc2' })) },
  options: almChartOpts()
});

almExtTabChart = new Chart(document.getElementById('chartAlmExttab'), {
  type: 'bar',
  data: { labels: EXT_LABELS, datasets: EXT_DS.map(d=>({ label:d.label, data:d.data, backgroundColor:d.color, borderRadius:3, barPercentage:0.8, stack:'ext2' })) },
  options: almChartOpts()
});

// ── DISPOSITIVOS ──
const DEV_CATS_CFG = {
  'Báscula':               { icon:'⚖',  c:'#2563EB', bg:'#DBEAFE', tx:'#1E40AF' },
  'Nodo IoT':              { icon:'📡', c:'#8B5CF6', bg:'#EDE9FE', tx:'#5B21B6' },
  'Calidad del aire':      { icon:'🌬', c:'#0891B2', bg:'#CFFAFE', tx:'#164E63' },
  'Actuador de luz':       { icon:'💡', c:'#D97706', bg:'#FEF3C7', tx:'#92400E' },
  'Barrera de acceso':     { icon:'🚧', c:'#DC2626', bg:'#FEE2E2', tx:'#991B1B' },
  'Temperatura y humedad': { icon:'🌡', c:'#0284C7', bg:'#E0F2FE', tx:'#075985' },
  'Temperatura':           { icon:'🌡', c:'#0284C7', bg:'#E0F2FE', tx:'#075985' },
  'Monitor de puerta':     { icon:'🚪', c:'#059669', bg:'#D1FAE5', tx:'#065F46' },
  'Limnímetro':            { icon:'💧', c:'#2563EB', bg:'#DBEAFE', tx:'#1E40AF' },
  'Pala grande':           { icon:'🚜', c:'#D97706', bg:'#FEF3C7', tx:'#92400E' },
  'Pala mediana':          { icon:'🚜', c:'#B45309', bg:'#FEF9C3', tx:'#713F12' },
  'Estación met.':         { icon:'🌤', c:'#0891B2', bg:'#CFFAFE', tx:'#164E63' },
  'Camión':                { icon:'🚛', c:'#16A34A', bg:'#DCFCE7', tx:'#14532D' },
  'Grúa':                  { icon:'🏗',  c:'#7C3AED', bg:'#EDE9FE', tx:'#4C1D95' },
  'Actuador de puerta':    { icon:'🚪', c:'#059669', bg:'#D1FAE5', tx:'#065F46' },
  'Actuador de exutorios': { icon:'△',  c:'#D97706', bg:'#FEF3C7', tx:'#92400E' },
};

const DEV_DATA = [
  // BÁSCULAS (4)
  {id:'BP1',        cat:'Báscula',               st:'ok',     loc:'Acceso Norte · Entrada',      bat:100, last:'22/04/26 12:33', zone:'Zona A',   x:{bruto:38200,neto:23700,tara:14500,pesajes:14,mat:'1234-GHL'}},
  {id:'BP2',        cat:'Báscula',               st:'ok',     loc:'Acceso Norte · Salida',       bat:100, last:'22/04/26 12:33', zone:'Zona A',   x:{bruto:43560,neto:28360,tara:15200,pesajes:18,mat:'5591-HTV'}},
  {id:'BASCULA1',   cat:'Báscula',               st:'ok',     loc:'Acceso Sur',                  bat:100, last:'22/04/26 12:15', zone:'Zona C',   x:{bruto:27340,neto:13240,tara:14100,pesajes:9, mat:'2139-JLK'}},
  {id:'BP4',        cat:'Báscula',               st:'offline',loc:'Acceso Este',                 bat:null,last:'12/03/26 08:37', zone:'Zona B',   x:{}},
  // NODO IoT (6)
  {id:'IOT-N01',    cat:'Nodo IoT',              st:'ok',     loc:'Almacén 1',                   bat:87,  last:'22/04/26 12:34', zone:'PSC',      x:{señal:94, uptime:312,tx:1240}},
  {id:'IOT-N02',    cat:'Nodo IoT',              st:'ok',     loc:'Almacén 3',                   bat:72,  last:'22/04/26 12:34', zone:'PSC',      x:{señal:87, uptime:285,tx:870}},
  {id:'IOT-N03',    cat:'Nodo IoT',              st:'aviso',  loc:'Almacén 5',                   bat:21,  last:'22/04/26 12:30', zone:'PSC',      x:{señal:32, uptime:8,  tx:120}},
  {id:'IOT-N04',    cat:'Nodo IoT',              st:'ok',     loc:'Campa C06',                   bat:91,  last:'22/04/26 12:34', zone:'Campas',   x:{señal:91, uptime:456,tx:2100}},
  {id:'IOT-N05',    cat:'Nodo IoT',              st:'ok',     loc:'Muelle Norte',                bat:65,  last:'22/04/26 12:33', zone:'Muelle',   x:{señal:78, uptime:198,tx:950}},
  {id:'IOT-N06',    cat:'Nodo IoT',              st:'ok',     loc:'Zona EXTERNOS',               bat:58,  last:'22/04/26 12:32', zone:'EXTERNOS', x:{señal:83, uptime:144,tx:680}},
  // CALIDAD DEL AIRE (8)
  {id:'CO2-ALM01',  cat:'Calidad del aire',      st:'ok',     loc:'Almacén 1',                   bat:95,  last:'22/04/26 12:35', zone:'PSC',      x:{co2:436, pm25:3, pm10:9,  tvoc:21, temp:22.3,hum:58}},
  {id:'CO2-ALM02',  cat:'Calidad del aire',      st:'alerta', loc:'Almacén 2',                   bat:88,  last:'22/04/26 12:35', zone:'PSC',      x:{co2:1180,pm25:45,pm10:82, tvoc:110,temp:24.1,hum:62}},
  {id:'CO2-ALM03',  cat:'Calidad del aire',      st:'ok',     loc:'Almacén 3',                   bat:77,  last:'22/04/26 12:34', zone:'PSC',      x:{co2:528, pm25:6, pm10:14, tvoc:31, temp:21.8,hum:55}},
  {id:'CO2-ALM04',  cat:'Calidad del aire',      st:'alerta', loc:'Almacén 4',                   bat:82,  last:'22/04/26 12:33', zone:'PSC',      x:{co2:1320,pm25:58,pm10:97, tvoc:145,temp:25.2,hum:66}},
  {id:'CO2-ALM05',  cat:'Calidad del aire',      st:'ok',     loc:'Almacén 5 · Muelle',          bat:91,  last:'22/04/26 12:35', zone:'Muelle',   x:{co2:389, pm25:2, pm10:7,  tvoc:15, temp:20.1,hum:51}},
  {id:'CO2-EXT01',  cat:'Calidad del aire',      st:'ok',     loc:'Ext. HORBAGON',               bat:63,  last:'22/04/26 12:31', zone:'EXTERNOS', x:{co2:445, pm25:8, pm10:22, tvoc:28, temp:16.2,hum:71}},
  {id:'CO2-EXT02',  cat:'Calidad del aire',      st:'ok',     loc:'Ext. ALASTOR',                bat:71,  last:'22/04/26 12:30', zone:'EXTERNOS', x:{co2:412, pm25:5, pm10:18, tvoc:22, temp:15.8,hum:73}},
  {id:'CO2-EXT03',  cat:'Calidad del aire',      st:'aviso',  loc:'Ext. Zona Sur',               bat:19,  last:'22/04/26 12:28', zone:'EXTERNOS', x:{co2:580, pm25:12,pm10:31, tvoc:42, temp:17.4,hum:69}},
  // ACTUADOR DE LUZ (1)
  {id:'ILM-ALM01',  cat:'Actuador de luz',       st:'ok',     loc:'Almacén 8',                   bat:null,last:'22/04/26 12:34', zone:'PSC',      x:{on:true,consumo:12.4,horas:6.5,modo:'Manual',presencia:true,luzNat:'Insuficiente',mant:'15/05/26'}},
  // BARRERAS (3)
  {id:'ACCESS_1_1', cat:'Barrera de acceso',     st:'ok',     loc:'Acceso 1 · Carril 1',         bat:null,last:'22/04/26 12:31', zone:'Zona A',   x:{open:false,dir:'Entrada',lastMat:'5594-LCB',camiones:34}},
  {id:'ACCESS_1_2', cat:'Barrera de acceso',     st:'ok',     loc:'Acceso 1 · Carril 2',         bat:null,last:'22/04/26 12:31', zone:'Zona A',   x:{open:false,dir:'Salida', lastMat:'3301-FKR',camiones:34}},
  {id:'ACCESS_3',   cat:'Barrera de acceso',     st:'aviso',  loc:'Acceso 3 · Sur',              bat:null,last:'22/04/26 11:45', zone:'Zona C',   x:{open:false,dir:'Entrada',lastMat:'8821-XPQ',camiones:34}},
  // TEMPERATURA Y HUMEDAD (3)
  {id:'TH-01',      cat:'Temperatura y humedad', st:'ok',     loc:'Almacén 1 Interior',          bat:84,  last:'22/04/26 12:36', zone:'PSC',      x:{temp:24.1,hum:52}},
  {id:'TH-02',      cat:'Temperatura y humedad', st:'ok',     loc:'Almacén 3 Interior',          bat:69,  last:'22/04/26 12:35', zone:'PSC',      x:{temp:22.8,hum:49}},
  {id:'TH-03',      cat:'Temperatura y humedad', st:'aviso',  loc:'Cobertizo Cemex',             bat:15,  last:'22/04/26 12:20', zone:'Zona B',   x:{temp:11.2,hum:71}},
  // TEMPERATURA (4)
  {id:'TMP-01',     cat:'Temperatura',           st:'ok',     loc:'Campa C07',                   bat:78,  last:'22/04/26 12:34', zone:'Campas',   x:{temp:19.4}},
  {id:'TMP-02',     cat:'Temperatura',           st:'ok',     loc:'Campa C06',                   bat:62,  last:'22/04/26 12:33', zone:'Campas',   x:{temp:18.7}},
  {id:'TMP-03',     cat:'Temperatura',           st:'ok',     loc:'Ext. CEMEX_2',                bat:55,  last:'22/04/26 12:30', zone:'EXTERNOS', x:{temp:14.2}},
  {id:'TMP-04',     cat:'Temperatura',           st:'aviso',  loc:'Ext. Zona Norte',             bat:23,  last:'22/04/26 12:25', zone:'EXTERNOS', x:{temp:12.8}},
  // MONITOR DE PUERTA (9)
  {id:'MPT-ALM01',  cat:'Monitor de puerta',     st:'ok',     loc:'Almacén 1 · Puerta Norte',    bat:91,  last:'22/04/26 12:35', zone:'PSC',      x:{open:false,tiempo:'—'}},
  {id:'MPT-ALM02',  cat:'Monitor de puerta',     st:'ok',     loc:'Almacén 2 · Puerta Sur',      bat:88,  last:'22/04/26 12:34', zone:'PSC',      x:{open:false,tiempo:'—'}},
  {id:'MPT-ALM03',  cat:'Monitor de puerta',     st:'ok',     loc:'Almacén 3 · Puerta Este',     bat:76,  last:'22/04/26 12:34', zone:'PSC',      x:{open:true, tiempo:'1h 14m'}},
  {id:'MPT-ALM04',  cat:'Monitor de puerta',     st:'ok',     loc:'Almacén 4 · Puerta Principal',bat:83,  last:'22/04/26 12:33', zone:'PSC',      x:{open:false,tiempo:'—'}},
  {id:'MPT-ALM05',  cat:'Monitor de puerta',     st:'ok',     loc:'Almacén 5 · Acceso Muelle',   bat:71,  last:'22/04/26 12:33', zone:'PSC',      x:{open:true, tiempo:'0h 37m'}},
  {id:'MPT-EXT01',  cat:'Monitor de puerta',     st:'ok',     loc:'Ext. HORBAGON_3',             bat:67,  last:'22/04/26 12:31', zone:'EXTERNOS', x:{open:false,tiempo:'—'}},
  {id:'MPT-EXT02',  cat:'Monitor de puerta',     st:'aviso',  loc:'Ext. ALASTOR_1',              bat:18,  last:'22/04/26 12:20', zone:'EXTERNOS', x:{open:true, tiempo:'2h 08m'}},
  {id:'MPT-EXT03',  cat:'Monitor de puerta',     st:'ok',     loc:'Ext. CEMEX_1 · Lateral',      bat:82,  last:'22/04/26 12:32', zone:'EXTERNOS', x:{open:false,tiempo:'—'}},
  {id:'MPT-EXT04',  cat:'Monitor de puerta',     st:'ok',     loc:'Ext. DANONE · Entrada',       bat:74,  last:'22/04/26 12:30', zone:'EXTERNOS', x:{open:true, tiempo:'0h 51m'}},
  // LIMNÍMETRO (1)
  {id:'LMN-01',     cat:'Limnímetro',            st:'ok',     loc:'Dársena Norte · Nivel',       bat:93,  last:'22/04/26 12:35', zone:'Muelle',   x:{nivel:3.42,dvar:+0.12,marea:'Subiendo'}},
  // ESTACIÓN MET. (1)
  {id:'MET-01',     cat:'Estación met.',         st:'ok',     loc:'Torre Central · Cubierta',    bat:null,last:'22/04/26 12:35', zone:'Zona A',   x:{temp:16.2,viento:18,dir:'NW',hum:73,lluvia:0,presion:1013}},
  // CAMIONES (10)
  {id:'CAM-6403JTZ',cat:'Camión',               st:'ok',     loc:'Almacén 6 · En carga',        bat:null,last:'22/04/26 14:45', zone:'PSC',      x:{estado:'En curso',    tiempo:'7 min', carga:'13.460 kg'}},
  {id:'CAM-5537LXJ',cat:'Camión',               st:'ok',     loc:'Almacén 10 · En carga',       bat:null,last:'22/04/26 14:31', zone:'PSC',      x:{estado:'En curso',    tiempo:'21 min',carga:'13.260 kg'}},
  {id:'CAM-2139JLK',cat:'Camión',               st:'ok',     loc:'Campa C16 · Básculando',      bat:null,last:'22/04/26 14:27', zone:'Campas',   x:{estado:'Básculando',  tiempo:'36 min',carga:'13.460 kg'}},
  {id:'CAM-5613LXJ',cat:'Camión',               st:'aviso',  loc:'Almacén 10 · Revisar',        bat:null,last:'22/04/26 13:29', zone:'PSC',      x:{estado:'Revisar',     tiempo:'102 min',carga:'13.440 kg'}},
  {id:'CAM-7823MNP',cat:'Camión',               st:'ok',     loc:'Zona pesaje · BP2',           bat:null,last:'22/04/26 12:21', zone:'Zona A',   x:{estado:'Pesado',      tiempo:'51 min',carga:'25.850 kg'}},
  {id:'CAM-3301FKR',cat:'Camión',               st:'ok',     loc:'Acceso Norte · Cola',         bat:null,last:'22/04/26 12:08', zone:'Zona A',   x:{estado:'Pesado',      tiempo:'64 min',carga:'22.300 kg'}},
  {id:'CAM-9045ZBT',cat:'Camión',               st:'ok',     loc:'Muelle Norte · Espera',       bat:null,last:'22/04/26 12:04', zone:'Muelle',   x:{estado:'En espera',   tiempo:'78 min',carga:'28.100 kg'}},
  {id:'CAM-1122ABC',cat:'Camión',               st:'ok',     loc:'Acceso 3 · Entrada',          bat:null,last:'22/04/26 12:01', zone:'Zona C',   x:{estado:'Entrando',    tiempo:'12 min',carga:'—'}},
  {id:'CAM-4456DEF',cat:'Camión',               st:'ok',     loc:'Campa C06 · Descarga',        bat:null,last:'22/04/26 11:55', zone:'Campas',   x:{estado:'Descargando', tiempo:'47 min',carga:'19.800 kg'}},
  {id:'CAM-7789GHI',cat:'Camión',               st:'ok',     loc:'Zona EXTERNOS · Cola',        bat:null,last:'22/04/26 11:48', zone:'EXTERNOS', x:{estado:'Esperando',   tiempo:'28 min',carga:'—'}},
  // ACTUADOR DE PUERTA (1)
  {id:'APT-ALM01',  cat:'Actuador de puerta',    st:'ok',     loc:'Almacén Principal · Entrada', bat:null,last:'22/04/26 12:33', zone:'PSC',      x:{open:false,modo:'Auto',ultima:'22/04/26 09:14'}},
  // ACTUADOR DE EXUTORIOS (1)
  {id:'AEX-ALM01',  cat:'Actuador de exutorios', st:'aviso',  loc:'Almacenes 1–5 · Cubierta',   bat:null,last:'22/04/26 12:30', zone:'PSC',      x:{estadoG:'Parcial',abiertos:2,cerrados:2,errores:1}},
];

const devState = { q:'', cat:'Todos', sort:'id', asc:true, page:0, selected:null };
const DEV_PAGE = 20;
let devHistChartInst = null;

function devStBadge(st) {
  const m = { ok:['#16A34A','#DCFCE7','#166534','Online'], aviso:['#D97706','#FEF3C7','#92400E','Aviso'], alerta:['#DC2626','#FEE2E2','#991B1B','Alerta'], offline:['#6B7280','#F3F4F6','#374151','Sin conexión'] };
  const [dot, bg, tx, label] = m[st] || m.offline;
  return `<span style="display:inline-flex;align-items:center;gap:4px;padding:2px 9px;border-radius:20px;font-size:10.5px;font-weight:600;background:${bg};color:${tx}"><span style="width:6px;height:6px;border-radius:50%;background:${dot};flex-shrink:0"></span>${label}</span>`;
}
function devBatBadge(bat) {
  if (bat === null) return '<span style="color:var(--text3);font-size:11px">—</span>';
  const c = bat >= 50 ? '#16A34A' : bat >= 20 ? '#D97706' : '#DC2626';
  return `<span style="color:${c};font-weight:600;font-size:11px;font-family:var(--mono)">${bat}%</span>`;
}
function devCatBadge(cat) {
  const cfg = DEV_CATS_CFG[cat] || { icon:'📦', bg:'#F3F4F6', tx:'#374151' };
  return `<span style="display:inline-flex;align-items:center;gap:4px;padding:2px 9px;border-radius:20px;font-size:10.5px;font-weight:500;background:${cfg.bg};color:${cfg.tx}">${cfg.icon} ${cat}</span>`;
}

function devDetailHtml(d) {
  const x = d.x || {};
  const pc = v => v>=50?'#16A34A':v>=20?'#D97706':'#DC2626';
  const mt = (l,v,u='') => `<div class="dev-metric-tile"><div class="dev-metric-label">${l}</div><div class="dev-metric-val">${v}${u?`<span class="dev-metric-unit"> ${u}</span>`:''}</div></div>`;
  const mth = (l,v,u='',c) => `<div class="dev-metric-tile" style="background:${c}18;border-color:${c}50"><div class="dev-metric-label">${l}</div><div class="dev-metric-val" style="color:${c}">${v}${u?`<span class="dev-metric-unit"> ${u}</span>`:''}</div></div>`;
  const rf = (l,v) => `<div class="dev-detail-field"><span class="dev-detail-label">${l}</span><span class="dev-detail-val">${v}</span></div>`;
  const rows = (...fs) => `<div class="dev-detail-rows">${fs.join('')}</div>`;
  const mono = v => `<span style="font-family:var(--mono);font-size:11px">${v}</span>`;

  switch(d.cat) {
    case 'Báscula':
      if(d.st==='offline') return `<div class="dev-metrics">${mt('Peso bruto','—')}${mt('Carga neta','—')}${mt('Pesajes hoy','—')}</div>${rows(rf('Estado','Sin comunicación'),rf('Sin datos desde',mono(d.last)))}`;
      return `<div class="dev-metrics">${mt('Peso bruto',(x.bruto||0).toLocaleString('es-ES'),'kg')}${mth('Carga neta',(x.neto||0).toLocaleString('es-ES'),'kg','#2563EB')}${mt('Tara est.',(x.tara||0).toLocaleString('es-ES'),'kg')}${mt('Pesajes hoy',x.pesajes)}</div>${rows(rf('Matrícula',`<span style="font-family:var(--mono);font-weight:700">${x.mat||'Libre'}</span>`),rf('Última pesada',mono(d.last)))}`;
    case 'Nodo IoT': {
      const sc = pc(x.señal||0);
      return `<div class="dev-metrics">${mth('Señal',x.señal,'%',sc)}${mt('Uptime',x.uptime,'h')}${mt('TX hoy',x.tx,'kb')}</div>${rows(rf('Batería',devBatBadge(d.bat)),rf('Última sincr.',mono(d.last)))}`;
    }
    case 'Calidad del aire': {
      const cc = (x.co2||0)>1000?'#DC2626':(x.co2||0)>700?'#D97706':'#16A34A';
      return `<div class="dev-metrics">${mth('CO₂',x.co2,'ppm',cc)}${mt('PM2.5',x.pm25,'µg/m³')}${mt('PM10',x.pm10,'µg/m³')}${mt('VOC',x.tvoc,'ppb')}</div>${rows(rf('Temperatura',`${x.temp} °C`),rf('Humedad',`${x.hum}%`),rf('Batería',devBatBadge(d.bat)),rf('Lectura',mono(d.last)))}`;
    }
    case 'Actuador de luz': {
      const oc = x.on?'#16A34A':'#6B7280';
      return `<div class="dev-metrics">${mth('Estado',x.on?'ON':'OFF','',oc)}${mt('Consumo hoy',x.consumo,'kWh')}${mt('Horas enc.',x.horas,'h')}</div>${rows(rf('Modo',x.modo),rf('Presencia',x.presencia?'Ocupado':'Libre'),rf('Luz natural',x.luzNat),rf('Próx. mant.',x.mant))}`;
    }
    case 'Barrera de acceso': {
      const bc = x.open?'#16A34A':'#6B7280';
      return `<div class="dev-metrics">${mth('Estado',x.open?'Abierta':'Cerrada','',bc)}${mt('Camiones dentro',x.camiones)}${mt('Dirección',x.dir)}</div>${rows(rf('Última matrícula',`<span style="font-family:var(--mono);font-weight:700">${x.lastMat||'—'}</span>`),rf('Última señal',mono(d.last)))}`;
    }
    case 'Temperatura y humedad': {
      const tc = (x.temp||0)<10?'#2563EB':(x.temp||0)>30?'#DC2626':'#16A34A';
      return `<div class="dev-metrics">${mth('Temperatura',x.temp,'°C',tc)}${mt('Humedad',x.hum,'%')}</div>${rows(rf('Batería',devBatBadge(d.bat)),rf('Última lectura',mono(d.last)))}`;
    }
    case 'Temperatura': {
      const tc = (x.temp||0)<10?'#2563EB':(x.temp||0)>30?'#DC2626':'#16A34A';
      return `<div class="dev-metrics">${mth('Temperatura',x.temp,'°C',tc)}</div>${rows(rf('Batería',devBatBadge(d.bat)),rf('Última lectura',mono(d.last)))}`;
    }
    case 'Monitor de puerta': {
      const oc = x.open?'#D97706':'#16A34A';
      return `<div class="dev-metrics">${mth('Estado',x.open?'Abierta':'Cerrada','',oc)}${mt('Tiempo abierta',x.tiempo||'—')}</div>${rows(rf('Batería',devBatBadge(d.bat)),rf('Última señal',mono(d.last)))}`;
    }
    case 'Limnímetro': {
      const vc = (x.dvar||0)>0?'#16A34A':(x.dvar||0)<0?'#DC2626':'#6B7280';
      const varStr = (x.dvar||0)>0 ? '+'+x.dvar : String(x.dvar||0);
      return `<div class="dev-metrics">${mth('Nivel',x.nivel,'m','#2563EB')}${mth('Variación',varStr,'m/h',vc)}${mt('Estado',x.marea||'—')}</div>${rows(rf('Batería',devBatBadge(d.bat)),rf('Última lectura',mono(d.last)))}`;
    }
    case 'Pala grande':
    case 'Pala mediana': {
      const opc = {Libre:'#16A34A','En uso':'#2563EB',Ocupada:'#2563EB',Parada:'#D97706'}[x.op]||'#6B7280';
      const fc = pc(x.fuel||0);
      return `<div class="dev-metrics">${mth('Estado',x.op||'—','',opc)}${mth('Combustible',x.fuel,'%',fc)}${mt('Horas hoy',x.horas,'h')}</div>${rows(rf('Operador',x.oper||'—'),rf('Zona',d.zone),rf('GPS batería',devBatBadge(d.bat)),rf('Última señal',mono(d.last)))}`;
    }
    case 'Estación met.':
      return `<div class="dev-metrics">${mth('Temperatura',x.temp,'°C','#0891B2')}${mt('Viento',x.viento,'km/h')}${mt('Humedad',x.hum,'%')}${mt('Presión',x.presion,'hPa')}</div>${rows(rf('Dirección viento',x.dir||'—'),rf('Lluvia hoy',`${x.lluvia||0} mm`),rf('Última lectura',mono(d.last)))}`;
    case 'Camión': {
      const ec = d.st==='aviso'?'#DC2626':d.st==='ok'?'#16A34A':'#D97706';
      return `<div class="dev-metrics">${mth('Estado',x.estado||'—','',ec)}${mt('Terminal',x.tiempo||'—')}</div>${rows(rf('Matrícula',`<span style="font-family:var(--mono);font-weight:700">${d.id.replace('CAM-','')}</span>`),rf('Carga',x.carga||'—'),rf('Ubicación',d.loc),rf('Última señal',mono(d.last)))}`;
    }
    case 'Grúa': {
      const oc = x.op==='Operativa'?'#16A34A':'#D97706';
      return `<div class="dev-metrics">${mth('Estado',x.op||'—','',oc)}${mt('Carga',(x.carga||0).toLocaleString('es-ES'),'kg')}${mt('Horas hoy',x.horas,'h')}</div>${rows(rf('Operador',x.oper||'—'),rf('Ubicación',d.loc),rf('Última señal',mono(d.last)))}`;
    }
    case 'Actuador de puerta': {
      const oc = x.open?'#D97706':'#16A34A';
      return `<div class="dev-metrics">${mth('Estado',x.open?'Abierta':'Cerrada','',oc)}${mt('Modo',x.modo||'—')}</div>${rows(rf('Última apertura',mono(x.ultima||'—')),rf('Última señal',mono(d.last)))}`;
    }
    case 'Actuador de exutorios': {
      const ec = (x.errores||0)>0?'#DC2626':(x.abiertos||0)>0?'#D97706':'#16A34A';
      return `<div class="dev-metrics">${mth('Estado',x.estadoG||'—','',ec)}${mt('Abiertos',x.abiertos??'—')}${mt('Cerrados',x.cerrados??'—')}${(x.errores||0)>0?mth('Sin com.',x.errores,'','#DC2626'):mt('Errores',0)}</div>${rows(rf('Última señal',mono(d.last)))}`;
    }
    default:
      return rows(rf('Ubicación',d.loc),rf('Batería',devBatBadge(d.bat)),rf('Última lectura',mono(d.last)));
  }
}

function devFiltered() {
  const q = devState.q.toLowerCase();
  const cat = devState.cat;
  return DEV_DATA.filter(d => {
    const mq = !q || d.id.toLowerCase().includes(q) || d.cat.toLowerCase().includes(q) || d.loc.toLowerCase().includes(q) || d.zone.toLowerCase().includes(q);
    const mc = cat === 'Todos' || (cat === 'Palas' ? d.cat.startsWith('Pala') : d.cat === cat);
    return mq && mc;
  }).sort((a, b) => {
    const k = devState.sort;
    const va = k === 'bat' ? (a.bat ?? -1) : (a[k] ?? '');
    const vb = k === 'bat' ? (b.bat ?? -1) : (b[k] ?? '');
    const cmp = typeof va === 'number' ? va - vb : String(va).localeCompare(String(vb), 'es');
    return devState.asc ? cmp : -cmp;
  });
}

// ── Maintenance metadata (generated deterministically from device id) ──
function devMaint(d) {
  const h = d.id.split('').reduce((a,c) => (a*31 + c.charCodeAt(0)) & 0xffff, 0);
  const yr = 2023 + (h % 2);
  const mo = String((h % 12) + 1).padStart(2,'0');
  const dy = String((h % 28) + 1).padStart(2,'0');
  const inst = `${dy}/${mo}/${yr}`;
  const dias = Math.floor((Date.now() - new Date(`${yr}-${mo}-${dy}`)) / 86400000);
  const lm = new Date(2026, 3 - (h%3) - 1, 22 - (h%10));
  const pm = new Date(2026, 3 + (h%4) + 2, (h%25)+1);
  const fmt = dt => `${String(dt.getDate()).padStart(2,'0')}/${String(dt.getMonth()+1).padStart(2,'0')}/${dt.getFullYear()}`;
  const garYr = yr + 3;
  return {
    serial: `NT-${d.cat.replace(/\s+/g,'').substring(0,4).toUpperCase()}-${String(h).padStart(4,'0').slice(-4)}`,
    fw: `v${(h%3)+1}.${(h%9)}.${(h%5)}`,
    inst, dias,
    ultimaMant: fmt(lm),
    proxMant: fmt(pm),
    gar: `${dy}/${mo}/${garYr}`,
    calibracion: (h%4)===0 ? 'Pendiente' : fmt(pm),
  };
}

// ── Historical data (last 7 days, generated from id) ──
function devHistData(d) {
  const h = d.id.split('').reduce((a,c) => (a*31 + c.charCodeAt(0)) & 0xffff, 0);
  const gen = (base, amp, decimals=0) => [...Array(7)].map((_,i) => {
    const v = base + amp * Math.sin((h + i*47) % 360 * Math.PI/180) * 0.7 + ((h*i*7)%amp) - amp*0.3;
    return +Math.max(0, v).toFixed(decimals);
  });
  const labels = ['L','M','X','J','V','S','D'];
  const cfg = {
    'Báscula':               { data:gen(12,6),         label:'Pesajes/día',      unit:'',    color:'#2563EB' },
    'Nodo IoT':              { data:gen(d.x?.señal||80,20), label:'Señal',        unit:'%',   color:'#8B5CF6' },
    'Calidad del aire':      { data:gen(d.x?.co2||450,150), label:'CO₂',          unit:'ppm', color:'#0891B2' },
    'Actuador de luz':       { data:gen(8,5,1),         label:'kWh/día',          unit:'kWh', color:'#D97706' },
    'Barrera de acceso':     { data:gen(42,20),         label:'Vehículos/día',    unit:'',    color:'#DC2626' },
    'Temperatura y humedad': { data:gen(d.x?.temp||20,5,1), label:'Temperatura', unit:'°C',  color:'#D97706' },
    'Temperatura':           { data:gen(d.x?.temp||18,5,1), label:'Temperatura', unit:'°C',  color:'#D97706' },
    'Monitor de puerta':     { data:gen(3,3),           label:'Aperturas/día',    unit:'',    color:'#059669' },
    'Limnímetro':            { data:gen(d.x?.nivel||3.5,0.5,2), label:'Nivel',    unit:'m',   color:'#2563EB' },
    'Pala grande':           { data:gen(6,3,1),         label:'Horas operación',  unit:'h',   color:'#D97706' },
    'Pala mediana':          { data:gen(5,3,1),         label:'Horas operación',  unit:'h',   color:'#B45309' },
    'Estación met.':         { data:gen(d.x?.temp||15,6,1), label:'Temperatura', unit:'°C',  color:'#0891B2' },
    'Camión':                { data:gen(2,2),           label:'Estancias/día',    unit:'',    color:'#16A34A' },
    'Grúa':                  { data:gen(5,3,1),         label:'Horas operación',  unit:'h',   color:'#7C3AED' },
  };
  return { labels, ...(cfg[d.cat] || { data:gen(80,15), label:'Batería', unit:'%', color:'#16A34A' }) };
}

// ── Alert history (generated from id) ──
function devAlerts(d) {
  const h = d.id.split('').reduce((a,c) => (a*31 + c.charCodeAt(0)) & 0xffff, 0);
  const pool = [
    { t:'14/04/26 09:22', msg:'Batería baja (<20%)', sev:'aviso' },
    { t:'08/04/26 14:15', msg:'Sin comunicación >5 min', sev:'aviso' },
    { t:'03/04/26 11:30', msg:'Valor fuera de rango configurado', sev:'alerta' },
    { t:'28/03/26 16:45', msg:'Reinicio automático del módulo', sev:'info' },
    { t:'21/03/26 08:10', msg:'Firmware actualizado a '+`v${(h%3)+1}.${(h%9)}.${(h%5)+1}`, sev:'info' },
    { t:'15/03/26 12:00', msg:'Calibración completada', sev:'info' },
    { t:'02/03/26 07:33', msg:'Temperatura interna elevada', sev:'aviso' },
  ];
  const n = (h % 4) + 2;
  const idxs = [...Array(pool.length).keys()].sort(() => ((h * 1103515245) & 0x7fffffff) % 2 - 0.5).slice(0, n);
  return idxs.sort((a,b) => a-b).map(i => pool[i]);
}

// ── Render functions ──
function devRender() {
  if (devState.selected) { devRenderDetail(DEV_DATA.find(d => d.id === devState.selected)); return; }

  document.getElementById('devListView').style.display = '';
  document.getElementById('devDetailView').style.display = 'none';
  if (devHistChartInst) { devHistChartInst.destroy(); devHistChartInst = null; }

  const data = devFiltered();
  const pages = Math.max(1, Math.ceil(data.length / DEV_PAGE));
  devState.page = Math.min(devState.page, pages - 1);
  const slice = data.slice(devState.page * DEV_PAGE, (devState.page + 1) * DEV_PAGE);

  document.getElementById('devCount').textContent = `${data.length} de ${DEV_DATA.length}`;
  document.getElementById('devTbody').innerHTML = slice.map(d => `
    <tr class="dev-row" onclick="devSelectDevice('${d.id}')">
      <td><span class="dev-id">${d.id}</span></td>
      <td>${devCatBadge(d.cat)}</td>
      <td>${devStBadge(d.st)}</td>
      <td style="color:var(--text2);font-size:12px">${d.loc}</td>
      <td style="font-family:var(--mono);font-size:11px;color:var(--text2)">${d.last}</td>
      <td>${devBatBadge(d.bat)}</td>
    </tr>`).join('');

  const pgEl = document.getElementById('devPagination');
  if (pages <= 1) { pgEl.innerHTML = ''; return; }
  pgEl.innerHTML = `<span class="dev-pg-info">Pág. ${devState.page + 1} / ${pages}</span>` +
    [...Array(pages).keys()].map(p =>
      `<button class="dev-pg-btn${p === devState.page ? ' active' : ''}" onclick="devSetPage(${p})">${p + 1}</button>`
    ).join('');
}

function devRenderDetail(d) {
  if (!d) { devState.selected = null; devRender(); return; }
  document.getElementById('devListView').style.display = 'none';
  const el = document.getElementById('devDetailView');
  el.style.display = '';

  const cfg = DEV_CATS_CFG[d.cat] || { icon:'📦', bg:'#F3F4F6', c:'#6B7280', tx:'#374151' };
  const m = devMaint(d);
  const alerts = devAlerts(d);
  const sevCfg = { aviso:['#D97706','#FEF3C7'], alerta:['#DC2626','#FEE2E2'], info:['#2563EB','#DBEAFE'] };

  const maintRow = (l,v) => `<div class="dev-maint-row"><span class="dev-maint-label">${l}</span><span class="dev-maint-val">${v}</span></div>`;

  el.innerHTML = `
    <div class="card dev-dv-header">
      <div style="display:flex;align-items:center;gap:10px;flex-wrap:wrap">
        <button class="btn-ghost" onclick="devBackToList()" style="font-size:12px;padding:5px 12px;flex-shrink:0">← Volver</button>
        <div class="dev-detail-icon" style="background:${cfg.bg};width:42px;height:42px;font-size:19px;border-radius:10px;display:flex;align-items:center;justify-content:center;flex-shrink:0">${cfg.icon}</div>
        <div style="flex:1;min-width:0">
          <div style="font-weight:700;font-size:16px;font-family:var(--mono)">${d.id}</div>
          <div style="font-size:11.5px;color:var(--text2)">${d.loc}</div>
        </div>
        <div style="display:flex;gap:7px;align-items:center;flex-wrap:wrap">${devCatBadge(d.cat)} ${devStBadge(d.st)}</div>
      </div>
    </div>

    <div class="card" style="margin-top:10px">
      <div class="card-header"><div class="card-title"><span class="card-title-bar" style="background:${cfg.c||'var(--blue)'}"></span>Estado actual</div></div>
      <div style="padding:10px 14px 12px">${devDetailHtml(d)}</div>
    </div>

    <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-top:10px">
      <div class="card">
        <div class="card-header"><div class="card-title"><span class="card-title-bar" style="background:var(--text3)"></span>Ficha técnica</div></div>
        <div style="padding:10px 14px">
          ${maintRow('Nº serie', `<span style="font-family:var(--mono);font-size:11.5px">${m.serial}</span>`)}
          ${maintRow('Firmware', `<span style="font-family:var(--mono);font-size:11.5px">${m.fw}</span>`)}
          ${maintRow('Instalación', m.inst)}
          ${maintRow('Días en servicio', `<strong>${m.dias}</strong> días`)}
          ${maintRow('Último mant.', m.ultimaMant)}
          ${maintRow('Próx. mant.', `<strong style="color:var(--blue)">${m.proxMant}</strong>`)}
          ${maintRow('Garantía hasta', m.gar)}
        </div>
      </div>
      <div class="card">
        <div class="card-header"><div class="card-title"><span class="card-title-bar" style="background:var(--amber)"></span>Historial de alertas</div></div>
        <div style="padding:10px 14px">
          ${alerts.map(a => {
            const [c,bg] = sevCfg[a.sev] || sevCfg.info;
            return `<div class="dev-alert-row" style="border-left:3px solid ${c};background:${bg}30">
              <span class="dev-alert-time">${a.t}</span>
              <span class="dev-alert-msg">${a.msg}</span>
            </div>`;
          }).join('')}
        </div>
      </div>
    </div>

    <div class="card" style="margin-top:10px">
      <div class="card-header"><div class="card-title"><span class="card-title-bar" style="background:var(--green)"></span>Historial últimos 7 días</div></div>
      <div style="padding:12px 14px"><div class="chart-wrap" style="height:180px"><canvas id="devHistChart"></canvas></div></div>
    </div>`;

  if (devHistChartInst) devHistChartInst.destroy();
  const hist = devHistData(d);
  devHistChartInst = new Chart(document.getElementById('devHistChart'), {
    type: 'line',
    data: {
      labels: hist.labels,
      datasets: [{ label: hist.label, data: hist.data, borderColor: hist.color, backgroundColor: hist.color+'22', borderWidth: 2, pointRadius: 4, pointBackgroundColor: hist.color, tension: 0.35, fill: true }]
    },
    options: {
      responsive: true, maintainAspectRatio: false,
      plugins: { legend: { display: false }, tooltip: { callbacks: { label: ctx => ` ${ctx.raw} ${hist.unit}` } } },
      scales: { x: { grid: { display: false } }, y: { grid, ticks: { callback: v => v + (hist.unit ? ' '+hist.unit : '') } } }
    }
  });
}

function devSelectDevice(id) { devState.selected = id; devRender(); }
function devBackToList() { devState.selected = null; devRender(); }
function devSetPage(p) { devState.page = p; devRender(); }
function devSetCat(cat) {
  devState.cat = cat; devState.page = 0;
  document.querySelectorAll('.dev-chip').forEach(el => el.classList.toggle('active', el.dataset.cat === cat));
  devRender();
}
function devSetSort(col) {
  devState.asc = devState.sort === col ? !devState.asc : true;
  devState.sort = col; devState.page = 0;
  document.querySelectorAll('.dev-th').forEach(el => {
    const active = el.dataset.sort === col;
    el.classList.toggle('sort-active', active);
    el.classList.toggle('asc', active && devState.asc);
    el.classList.toggle('desc', active && !devState.asc);
  });
  devRender();
}
function devSearch(q) { devState.q = q; devState.page = 0; devRender(); }

devRender();
maqRender();

// ── ALARMAS ──
const ALARMAS_DATA = [
  { id:'ALM-001', sev:'critica', tipo:'Temperatura',   maq:'PG-25',         desc:'Temperatura de motor por encima del límite crítico (118°C)', t:'07/05/26 13:42', dur:'23 min', ack:false },
  { id:'ALM-002', sev:'critica', tipo:'Combustible',   maq:'PG-48',         desc:'Nivel de combustible crítico — 8% restante en depósito',     t:'07/05/26 13:15', dur:'50 min', ack:false },
  { id:'ALM-003', sev:'critica', tipo:'Hidráulico',    maq:'MHC_36258000',  desc:'Fallo en sistema hidráulico principal — presión insuficiente',t:'07/05/26 12:31', dur:'1h 34min',ack:true },
  { id:'ALM-004', sev:'alta',    tipo:'Mantenimiento', maq:'PG-25',         desc:'Revisión de aceite vencida — 50 horas de exceso',            t:'07/05/26 10:00', dur:'3h 45min',ack:true },
  { id:'ALM-005', sev:'alta',    tipo:'GPS',           maq:'PM-11',         desc:'Sin señal GPS desde hace 48 minutos — posición desconocida',  t:'07/05/26 12:54', dur:'48 min', ack:false },
  { id:'ALM-006', sev:'alta',    tipo:'Neumático',     maq:'PG-44',         desc:'Presión de neumático delantero izquierdo baja (1.8 bar)',     t:'07/05/26 11:20', dur:'2h 25min',ack:true },
  { id:'ALM-007', sev:'alta',    tipo:'Batería',       maq:'PG-44b',        desc:'Batería auxiliar al 15% — requiere carga antes del turno',   t:'07/05/26 09:45', dur:'4h 00min',ack:true },
  { id:'ALM-008', sev:'alta',    tipo:'Carga',         maq:'PM-25',         desc:'Pala detenida por exceso de carga — 128% de capacidad',      t:'07/05/26 13:01', dur:'1h 04min',ack:false },
  { id:'ALM-009', sev:'media',   tipo:'Sensor',        maq:'GR-01',         desc:'Sensor de viento con lecturas inestables — calibración pdte.',t:'07/05/26 08:30', dur:'5h 15min',ack:true },
  { id:'ALM-010', sev:'media',   tipo:'Mantenimiento', maq:'PG-35',         desc:'Próxima revisión programada en 12 horas — planificar',       t:'06/05/26 16:00', dur:'22h',     ack:true },
  { id:'ALM-011', sev:'media',   tipo:'Combustible',   maq:'PG-32',         desc:'Consumo un 20% superior a la media de la semana pasada',     t:'07/05/26 07:00', dur:'6h 45min',ack:true },
  { id:'ALM-012', sev:'media',   tipo:'Conectividad',  maq:'PM-25',         desc:'Latencia de comunicación elevada (>5 s) en módulo IoT',      t:'07/05/26 11:00', dur:'2h 45min',ack:true },
  { id:'ALM-013', sev:'media',   tipo:'Temperatura',   maq:'PG-46B',        desc:'Temperatura de frenos elevada (82°C) — dejar enfriar',       t:'07/05/26 12:00', dur:'1h 45min',ack:true },
];
let ALARMAS_HIST = [
  { id:'ALM-H01', sev:'critica', maq:'PG-48',         desc:'Fallo sensor temperatura — unidad reiniciada',           resolv:'07/05/26 08:30', tec:'J. Martínez' },
  { id:'ALM-H02', sev:'alta',    maq:'PG-25',         desc:'GPS sin señal — antena exterior reemplazada',            resolv:'06/05/26 17:45', tec:'A. García' },
  { id:'ALM-H03', sev:'alta',    maq:'MHC_36258000',  desc:'Nivel de aceite bajo — rellenado al 100%',               resolv:'06/05/26 14:20', tec:'R. López' },
  { id:'ALM-H04', sev:'media',   maq:'PM-11',         desc:'Sobrecarga temporal — carga reducida, normalizado',      resolv:'06/05/26 10:15', tec:'J. Martínez' },
  { id:'ALM-H05', sev:'media',   maq:'PG-35b',        desc:'Temperatura elevada en frenos — sistema refrigerado',    resolv:'05/05/26 16:30', tec:'A. García' },
];

const ALARM_SCFG = {
  critica: { c:'#DC2626', bg:'#FEE2E2', bc:'#FCA5A5', tx:'#991B1B', label:'Crítica' },
  alta:    { c:'#D97706', bg:'#FEF3C7', bc:'#FDE68A', tx:'#92400E', label:'Alta' },
  media:   { c:'#2563EB', bg:'#DBEAFE', bc:'#93C5FD', tx:'#1E40AF', label:'Media' },
};

let alarmasFilter = 'todas';

// DEMO_NOW defined at top of file

function alarmasRelTime(t) {
  const m = t.match(/(\d{2})\/(\d{2})\/(\d{2})\s+(\d{2}):(\d{2})/);
  if (!m) return t;
  const dt = new Date(2000 + +m[3], +m[2] - 1, +m[1], +m[4], +m[5]);
  const diff = Math.floor((DEMO_NOW - dt) / 60000);
  if (diff < 1) return 'ahora mismo';
  if (diff < 60) return `hace ${diff} min`;
  const h = Math.floor(diff / 60), min = diff % 60;
  if (h < 24) return min > 0 ? `hace ${h}h ${min}min` : `hace ${h}h`;
  return `hace ${Math.floor(h / 24)}d`;
}

function alarmasUpdateBadge() {
  const unack = ALARMAS_DATA.filter(a => !a.ack).length;
  const badge = document.querySelector('#si-alarmas .sb-badge');
  if (badge) badge.textContent = unack || '';
}

function alarmasUpdateChips() {
  const counts = {
    todas: ALARMAS_DATA.length,
    critica: ALARMAS_DATA.filter(a => a.sev === 'critica').length,
    alta:    ALARMAS_DATA.filter(a => a.sev === 'alta').length,
    media:   ALARMAS_DATA.filter(a => a.sev === 'media').length,
    noack:   ALARMAS_DATA.filter(a => !a.ack).length,
  };
  const icons   = { critica:'🔴 ', alta:'🟡 ', media:'🔵 ', todas:'', noack:'' };
  const labels  = { todas:'Todas', critica:'Críticas', alta:'Altas', media:'Medias', noack:'Sin reconocer' };
  document.querySelectorAll('[data-af]').forEach(c => {
    const f = c.dataset.af;
    if (f && counts[f] !== undefined) c.innerHTML = `${icons[f]}${labels[f]} · ${counts[f]}`;
  });
}

function alarmasAckTodas() {
  ALARMAS_DATA.filter(a => !a.ack).forEach(a => a.ack = true);
  alarmasRender();
}

function alarmasFiltrar(f) {
  alarmasFilter = f;
  document.querySelectorAll('[data-af]').forEach(el => el.classList.toggle('active', el.dataset.af === f));
  alarmasRender();
}

function alarmasFilteredData() {
  let data;
  if (alarmasFilter === 'noack') data = ALARMAS_DATA.filter(a => !a.ack);
  else if (alarmasFilter === 'todas') data = ALARMAS_DATA;
  else data = ALARMAS_DATA.filter(a => a.sev === alarmasFilter);
  return [...data].sort((a, b) => (b._fromTruck ? 1 : 0) - (a._fromTruck ? 1 : 0));
}

const _seenAlarms = new Set();

function alarmasClearNew(id) {
  _seenAlarms.add(id);
  const a = ALARMAS_DATA.find(a => a.id === id);
  if (a) { a._new = false; alarmasRender(); }
}

function alarmasAck(id) {
  const a = ALARMAS_DATA.find(a => a.id === id);
  if (a) { a.ack = true; a._new = false; alarmasRender(); }
  if (typeof mapSyncAlarms === 'function') mapSyncAlarms();
  renderPalasStatus();
}

function alarmasResolve(id) {
  const idx = ALARMAS_DATA.findIndex(a => a.id === id);
  if (idx === -1) return;
  const [a] = ALARMAS_DATA.splice(idx, 1);
  const now = new Date();
  const fmt = `${String(now.getDate()).padStart(2,'0')}/${String(now.getMonth()+1).padStart(2,'0')}/${String(now.getFullYear()).slice(2)} ${String(now.getHours()).padStart(2,'0')}:${String(now.getMinutes()).padStart(2,'0')}`;
  ALARMAS_HIST.unshift({ id:a.id, sev:a.sev, maq:a.maq, desc:a.desc, resolv:fmt, tec:'Usuario' });
  alarmasRender();
  alarmasRenderHist();
  if (typeof mapSyncAlarms === 'function') mapSyncAlarms();
  renderPalasStatus();
  const badge = document.querySelector('#si-alarmas .sb-badge');
  if (badge) badge.textContent = ALARMAS_DATA.filter(a => !a.ack).length || '';
}

function alarmasRender() {
  const el = document.getElementById('alarmasActiveList');
  if (!el) return;
  const data = alarmasFilteredData();
  el.innerHTML = data.length ? data.map(a => {
    const sc = ALARM_SCFG[a.sev];
    const newStyle = a._new
      ? 'border-left:3px solid #3B82F6;background:linear-gradient(90deg,#EFF6FF 0%,var(--surface) 60%);cursor:pointer;'
      : '';
    const newBadge = a._new
      ? `<span style="background:#DBEAFE;color:#1D4ED8;border:1px solid #93C5FD;padding:1px 7px;border-radius:20px;font-size:10px;font-weight:700;animation:pulse 1s infinite">● NUEVA</span>`
      : '';
    return `<div class="alarm-row" id="alarm-row-${a.id}" style="${newStyle}" onclick="alarmasClearNew('${a.id}')">
      <div class="alarm-sev-dot ${a.sev}"></div>
      <div class="alarm-body">
        <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap">
          <span class="alarm-maq">${a.maq}</span>
          <span style="background:${sc.bg};color:${sc.tx};border:1px solid ${sc.bc};padding:1px 7px;border-radius:20px;font-size:10px;font-weight:500">${sc.label}</span>
          <span style="background:var(--surface2);color:var(--text2);border:1px solid var(--border);padding:1px 7px;border-radius:20px;font-size:10px">${a.tipo}</span>
          ${newBadge}
          ${a.ack ? '<span style="font-size:10.5px;color:var(--text3)">✓ Reconocida</span>' : ''}
        </div>
        <div class="alarm-desc">${a.desc}</div>
        <div class="alarm-meta">
          <span title="${a.t}">🕐 ${alarmasRelTime(a.t)}</span>
          <span>⏱ Activa ${a.dur}</span>
          <span style="font-family:var(--mono);font-size:10px">${a.id}</span>
        </div>
      </div>
      <div class="alarm-actions">
        ${!a.ack ? `<button class="alarm-btn ack-btn" onclick="event.stopPropagation();alarmasAck('${a.id}')">Reconocer</button>` : ''}
        <button class="alarm-btn resolve-btn" onclick="event.stopPropagation();alarmasResolve('${a.id}')">Resolver ✓</button>
      </div>
    </div>`;
  }).join('') : '<div style="padding:28px;text-align:center;color:var(--text3);font-size:12px">No hay alarmas activas en esta categoría</div>';
  const badgeEl = document.getElementById('alarmaBadge');
  if (badgeEl) badgeEl.textContent = ALARMAS_DATA.length;
  alarmasUpdateBadge();
  alarmasUpdateChips();
}

function alarmasRenderHist() {
  const el = document.getElementById('alarmasHistTbody');
  if (!el) return;
  el.innerHTML = ALARMAS_HIST.map(a => {
    const sc = ALARM_SCFG[a.sev];
    return `<tr>
      <td><span style="font-family:var(--mono);font-size:11px;color:var(--text3)">${a.id}</span></td>
      <td><span style="font-weight:700;font-family:var(--mono);font-size:12px">${a.maq}</span></td>
      <td><span style="background:${sc.bg};color:${sc.tx};border:1px solid ${sc.bc};padding:1px 8px;border-radius:20px;font-size:10px;font-weight:500">${sc.label}</span></td>
      <td style="font-size:12px;color:var(--text2);max-width:300px">${a.desc}</td>
      <td class="td-mono" style="font-size:11px">${a.resolv}</td>
      <td style="font-size:12px">${a.tec}</td>
    </tr>`;
  }).join('');
}

alarmasRender();
alarmasRenderHist();
if (typeof mapSyncAlarms === 'function') mapSyncAlarms();

// ── WIDGET ESTADO DE PALAS ──
function renderPalasStatus() {
  const el = document.getElementById('palasStatusWidget');
  if (!el || typeof DEVICES === 'undefined') return;

  const palas = DEVICES.filter(d => d.type === 'MAQN')
    .filter((d, i, arr) => arr.findIndex(x => x.label === d.label) === i);

  const alarmedHigh = new Set(
    ALARMAS_DATA.filter(a => a.sev === 'critica' || a.sev === 'alta').map(a => a.maq.toUpperCase())
  );

  const libre    = palas.filter(d => !alarmedHigh.has(d.label.toUpperCase()) && d.tip[4] === 'Libre');
  const ocupada  = palas.filter(d => !alarmedHigh.has(d.label.toUpperCase()) && d.tip[4] !== 'Libre');
  const enAlerta = palas.filter(d =>  alarmedHigh.has(d.label.toUpperCase()));
  const total    = palas.length;

  const pct = n => Math.round(n / total * 100);

  const pill = (d, color, bg) =>
    `<span style="display:inline-flex;align-items:center;gap:4px;background:${bg};border:1px solid ${color}33;border-radius:20px;padding:3px 9px;font-size:10.5px;font-weight:600;color:${color}">
      <span style="width:7px;height:7px;border-radius:50%;background:${color};flex-shrink:0"></span>${d.label}
    </span>`;

  el.innerHTML = `
    <div style="display:grid;grid-template-columns:1fr 1fr 1fr;gap:8px;margin-bottom:14px">
      <div style="text-align:center;padding:10px 6px;background:var(--green-bg);border:1px solid var(--green-bd);border-radius:8px">
        <div style="font-size:24px;font-weight:800;color:var(--green-text);font-family:var(--mono)">${libre.length}</div>
        <div style="font-size:10px;color:var(--green-text);font-weight:600;margin-top:2px">Libres</div>
      </div>
      <div style="text-align:center;padding:10px 6px;background:var(--amber-light);border:1px solid var(--amber-mid);border-radius:8px">
        <div style="font-size:24px;font-weight:800;color:var(--amber-text);font-family:var(--mono)">${ocupada.length}</div>
        <div style="font-size:10px;color:var(--amber-text);font-weight:600;margin-top:2px">Ocupadas</div>
      </div>
      <div style="text-align:center;padding:10px 6px;background:var(--red-light);border:1px solid #FCA5A5;border-radius:8px">
        <div style="font-size:24px;font-weight:800;color:var(--red-text);font-family:var(--mono)">${enAlerta.length}</div>
        <div style="font-size:10px;color:var(--red-text);font-weight:600;margin-top:2px">En alerta</div>
      </div>
    </div>
    <div style="display:flex;height:8px;border-radius:6px;overflow:hidden;margin-bottom:14px;gap:2px">
      ${libre.length    ? `<div style="flex:${libre.length};background:#16A34A;border-radius:6px"></div>` : ''}
      ${ocupada.length  ? `<div style="flex:${ocupada.length};background:#D97706;border-radius:6px"></div>` : ''}
      ${enAlerta.length ? `<div style="flex:${enAlerta.length};background:#DC2626;border-radius:6px"></div>` : ''}
    </div>
    <div style="display:flex;flex-wrap:wrap;gap:5px;margin-bottom:16px">
      ${libre.map(d    => pill(d, '#16A34A', '#DCFCE7')).join('')}
      ${ocupada.map(d  => pill(d, '#D97706', '#FEF3C7')).join('')}
      ${enAlerta.map(d => pill(d, '#DC2626', '#FEE2E2')).join('')}
    </div>
    <div style="border-top:1px solid var(--border);padding-top:12px">
      <div style="font-size:9.5px;font-weight:700;text-transform:uppercase;letter-spacing:.07em;color:var(--text3);margin-bottom:8px">Detalle de alertas activas</div>
      ${enAlerta.length === 0
        ? `<div style="font-size:12px;color:var(--text3);text-align:center;padding:10px 0">Sin alertas activas en maquinaria</div>`
        : enAlerta.map(d => {
            const alarms = ALARMAS_DATA.filter(a => a.maq.toUpperCase() === d.label.toUpperCase() && (a.sev === 'critica' || a.sev === 'alta'));
            return alarms.map(a => {
              const sevColor = a.sev === 'critica' ? '#DC2626' : '#D97706';
              const sevBg    = a.sev === 'critica' ? '#FEE2E2' : '#FEF3C7';
              return `<div style="display:flex;align-items:center;gap:8px;padding:6px 0;border-bottom:1px solid var(--border)">
                <span style="font-weight:700;font-size:11px;font-family:var(--mono);min-width:52px">${d.label}</span>
                <span style="background:${sevBg};color:${sevColor};border-radius:4px;font-size:9.5px;font-weight:600;padding:1px 6px">${a.sev.toUpperCase()}</span>
                <span style="font-size:11px;color:var(--text2);flex:1;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${a.tipo} — ${a.desc.split('—')[1]?.trim() || a.tipo}</span>
              </div>`;
            }).join('');
          }).join('')
      }
    </div>`;
}

renderPalasStatus();

let alarmasBarChart = null;
function alarmasRenderChart() {
  const ctx = document.getElementById('alarmasChartCanvas');
  if (!ctx) return;
  if (alarmasBarChart) { alarmasBarChart.destroy(); alarmasBarChart = null; }
  alarmasBarChart = new Chart(ctx, {
    type: 'bar',
    data: {
      labels: ['02/05', '03/05', '04/05', '05/05', '06/05', '07/05', '08/05'],
      datasets: [
        { label:'Críticas', data:[0, 1, 1, 0, 1, 3, 2], backgroundColor:'#DC2626', borderRadius:3 },
        { label:'Altas',    data:[2, 1, 3, 2, 3, 5, 2], backgroundColor:'#D97706', borderRadius:3 },
        { label:'Medias',   data:[3, 2, 3, 4, 3, 5, 3], backgroundColor:'#2563EB', borderRadius:3 },
      ],
    },
    options: {
      responsive: true, maintainAspectRatio: false,
      plugins: {
        legend: { position:'top', labels:{ font:{size:10}, boxWidth:10, padding:8 } },
        tooltip: { mode:'index', intersect:false },
      },
      scales: {
        x: { stacked:true, grid:{display:false}, ticks:{font:{size:10}} },
        y: { stacked:true, beginAtZero:true, grid:{color:'rgba(0,0,0,0.04)'}, ticks:{font:{size:10}, stepSize:2} },
      },
    },
  });
}
alarmasRenderChart();
setInterval(() => alarmasRender(), 60000);

// ── CONTROL DE DAÑOS ──
const DANO_ZONES_DEF = [
  { key:'cabina',       label:'Cabina',       icon:'🏗' },
  { key:'cristales',    label:'Cristales',    icon:'🪟' },
  { key:'guardabarros', label:'Guardabarros', icon:'🛡' },
  { key:'carroceria',   label:'Carrocería',   icon:'🚜' },
  { key:'iluminacion',  label:'Iluminación',  icon:'💡' },
  { key:'neumaticos',   label:'Neumáticos',   icon:'⭕' },
  { key:'hidraulicos',  label:'Hidráulicos',  icon:'⚙️' },
];
const DANO_SEV_LABELS  = ['Sin daño','Leve','Moderado','Grave'];
const DANO_SEV_COLORS  = ['#16A34A','#D97706','#EA580C','#DC2626'];
const DANO_ESTADO_CFG  = {
  ok:      { bg:'#F0FDF4', tx:'#14532D', bc:'#BBF7D0', label:'Sin incidencias' },
  revision:{ bg:'#FEF3C7', tx:'#92400E', bc:'#FDE68A', label:'Requiere revisión' },
  urgente: { bg:'#FEF2F2', tx:'#991B1B', bc:'#FCA5A5', label:'Intervención urgente' },
};

let DANOS_DATA = [
  { id:'INSP-0047', maq:'PG-48',  tec:'J. Martínez', fecha:'07/05/26', zones:{ cabina:2, cristales:1, guardabarros:3, carroceria:1, iluminacion:0, neumaticos:1, hidraulicos:0 }, notas:'Golpe en guardabarros trasero derecho, cristal con fisura pequeña', estado:'urgente' },
  { id:'INSP-0046', maq:'PG-25',  tec:'A. García',   fecha:'06/05/26', zones:{ cabina:0, cristales:0, guardabarros:1, carroceria:0, iluminacion:1, neumaticos:0, hidraulicos:0 }, notas:'Luz trasera izquierda con micro-fisura en carcasa', estado:'revision' },
  { id:'INSP-0045', maq:'PM-11',  tec:'R. López',    fecha:'06/05/26', zones:{ cabina:1, cristales:0, guardabarros:0, carroceria:0, iluminacion:0, neumaticos:2, hidraulicos:0 }, notas:'Desgaste acelerado en neumático trasero derecho', estado:'revision' },
  { id:'INSP-0044', maq:'PG-44',  tec:'J. Martínez', fecha:'05/05/26', zones:{ cabina:0, cristales:0, guardabarros:0, carroceria:0, iluminacion:0, neumaticos:0, hidraulicos:0 }, notas:'Sin incidencias', estado:'ok' },
  { id:'INSP-0043', maq:'GR-01',  tec:'A. García',   fecha:'05/05/26', zones:{ cabina:0, cristales:1, guardabarros:0, carroceria:2, iluminacion:0, neumaticos:0, hidraulicos:1 }, notas:'Arañazos en carrocería superior, manguera hidráulica en revisión', estado:'revision' },
  { id:'INSP-0042', maq:'PG-35',  tec:'R. López',    fecha:'04/05/26', zones:{ cabina:0, cristales:0, guardabarros:0, carroceria:0, iluminacion:0, neumaticos:0, hidraulicos:0 }, notas:'Sin incidencias', estado:'ok' },
  { id:'INSP-0041', maq:'PG-32',  tec:'J. Martínez', fecha:'03/05/26', zones:{ cabina:0, cristales:0, guardabarros:1, carroceria:0, iluminacion:0, neumaticos:1, hidraulicos:0 }, notas:'Neumático delantero rozado', estado:'revision' },
  { id:'INSP-0040', maq:'PM-25',  tec:'A. García',   fecha:'03/05/26', zones:{ cabina:0, cristales:0, guardabarros:0, carroceria:0, iluminacion:0, neumaticos:0, hidraulicos:0 }, notas:'Sin incidencias', estado:'ok' },
];

const DANO_ZONE_PARTS = {
  cabina:       ['Interior cabina', 'Asiento operador', 'Panel de control', 'Cinturón de seguridad', 'Climatizador/ventilación', 'Visibilidad reducida'],
  cristales:    ['Parabrisas frontal', 'Parabrisas trasero', 'Ventana lateral izquierda', 'Ventana lateral derecha', 'Luna superior', 'Espejo izquierdo', 'Espejo derecho'],
  guardabarros: ['Guardabarros del. izquierdo', 'Guardabarros del. derecho', 'Guardabarros tras. izquierdo', 'Guardabarros tras. derecho'],
  carroceria:   ['Panel frontal', 'Panel trasero', 'Lateral izquierdo', 'Lateral derecho', 'Capó motor', 'Puerta cabina', 'Techo'],
  iluminacion:  ['Faro delantero derecho', 'Faro delantero izquierdo', 'Faros superiores delanteros', 'Faro trasero derecho', 'Faro trasero izquierdo', 'Faros superiores traseros', 'Luz de trabajo'],
  neumaticos:   ['Neumático del. izquierdo', 'Neumático del. derecho', 'Neumático tras. izquierdo', 'Neumático tras. derecho'],
  hidraulicos:  ['Cilindro del brazo', 'Cilindro del cazo', 'Manguera principal', 'Manguera de retorno', 'Bomba hidráulica', 'Válvula de control'],
};

let danosZoneState = {};
DANO_ZONES_DEF.forEach(z => danosZoneState[z.key] = { sev: 0, parts: [] });

function buildZoneCardHTML(z) {
  const st = danosZoneState[z.key];
  const sev = st.sev;
  const parts = DANO_ZONE_PARTS[z.key] || [];
  return `<div class="dano-zone-card${sev > 0 ? ' sev-' + sev : ''}" id="dano-zone-${z.key}">
    <div class="dano-zone-hdr">
      <div class="dano-zone-ico">${z.icon}</div>
      <div class="dano-zone-lbl">${z.label}</div>
      <div class="dano-sev-group">
        ${DANO_SEV_LABELS.map((l, i) => `<button class="dano-sev-opt${sev === i ? ' s' + i : ''}" onclick="danosSevSet('${z.key}',${i})">${l}</button>`).join('')}
      </div>
    </div>
    ${sev > 0 && parts.length ? `<div class="dano-parts-list">
      <div class="dano-parts-chips">
        <span class="dano-parts-header">Partes:</span>
        ${parts.map((p, i) => `<label class="dano-part-item">
          <input type="checkbox" ${st.parts.includes(p) ? 'checked' : ''} onchange="danosTogglePart('${z.key}',${i},this.checked)">
          <span>${p}</span>
        </label>`).join('')}
        <label class="dano-part-item">
          <input type="checkbox" ${st.customPart !== null ? 'checked' : ''} onchange="danosToggleCustomPart('${z.key}',this.checked)">
          <span>Otro</span>
        </label>
      </div>
      ${st.customPart !== null ? `<input type="text" class="dano-form-input" style="margin-top:5px;font-size:11px" placeholder="Especifica la parte afectada..." value="${st.customPart || ''}" oninput="danosSetCustomPart('${z.key}',this.value)">` : ''}
    </div>` : ''}
  </div>`;
}

function danosSevSet(zone, sev) {
  danosZoneState[zone].sev = sev;
  if (sev === 0) { danosZoneState[zone].parts = []; danosZoneState[zone].customPart = null; }
  danosBuildZones();
}

function danosToggleCustomPart(zone, checked) {
  danosZoneState[zone].customPart = checked ? '' : null;
  danosBuildZones();
}

function danosSetCustomPart(zone, value) {
  danosZoneState[zone].customPart = value;
}

function danosTogglePart(zone, idx, checked) {
  const part = (DANO_ZONE_PARTS[zone] || [])[idx];
  if (!part) return;
  const st = danosZoneState[zone];
  if (checked) { if (!st.parts.includes(part)) st.parts.push(part); }
  else { st.parts = st.parts.filter(p => p !== part); }
}

function danosBuildZones() {
  const el = document.getElementById('danoZonesGrid');
  if (!el) return;
  el.innerHTML = DANO_ZONES_DEF.map(z => buildZoneCardHTML(z)).join('');
}

function danosBuildMaqSelect() {
  const sel = document.getElementById('danoMaqSel');
  if (!sel) return;
  sel.innerHTML = '<option value="">Seleccionar máquina...</option>' +
    MAQUINARIA_DATA.map(d => `<option value="${d.id}">${d.id} — ${d.cat}</option>`).join('') +
    '<option value="otro">🔧 Otra máquina...</option>';
}

function danoMaqSelChange() {
  const val = document.getElementById('danoMaqSel')?.value;
  const wrap = document.getElementById('danoMaqOtroWrap');
  if (wrap) wrap.style.display = val === 'otro' ? '' : 'none';
}

// `inspeccion.buque_id` es NOT NULL en el esquema, así que una inspección solo se
// puede persistir si se indica el buque de la operación. Se rellena con los buques
// de la BD (BUQUES_MANUAL); en modo offline el select queda vacío y no estorba.
function danosBuildBuqueSelect() {
  const sel = document.getElementById('danoBuqueSel');
  if (!sel) return;
  const prev = sel.value;
  const buques = (typeof BUQUES_MANUAL !== 'undefined' ? BUQUES_MANUAL : []).filter(b => b._dbId != null);
  sel.innerHTML = '<option value="">Sin buque (solo local)</option>' +
    buques.map(b => `<option value="${b._dbId}">${b.n || b.nombre || 'Buque ' + b._dbId}</option>`).join('');
  if (prev) sel.value = prev;
}

// UI: 0 sin daño · 1 leve · 2 moderado · 3 grave → enum severidad_dano (sin 'sin daño').
const DANO_SEV_ENUM = [null, 'LEVE', 'MODERADO', 'GRAVE'];

function danosInitForm() {
  const fechaEl = document.getElementById('danoFechaInput');
  if (fechaEl) fechaEl.value = new Date().toISOString().split('T')[0];
  const horaEl = document.getElementById('danoHoraInput');
  if (horaEl) { const now = new Date(); horaEl.value = `${String(now.getHours()).padStart(2,'0')}:${String(now.getMinutes()).padStart(2,'0')}`; }
  DANO_ZONES_DEF.forEach(z => danosZoneState[z.key] = { sev: 0, parts: [], customPart: null });
  danosBuildZones();
  danosBuildMaqSelect();
  danosBuildBuqueSelect();
}

function danosResetForm() {
  const maqEl   = document.getElementById('danoMaqSel');
  const tecEl   = document.getElementById('danoTecInput');
  const notasEl = document.getElementById('danoNotas');
  if (maqEl)   maqEl.value   = '';
  if (tecEl)   tecEl.value   = '';
  if (notasEl) notasEl.value = '';
  const otroWrap = document.getElementById('danoMaqOtroWrap');
  if (otroWrap) otroWrap.style.display = 'none';
  const otroEl = document.getElementById('danoMaqOtro');
  if (otroEl) otroEl.value = '';
  const horaEl = document.getElementById('danoHoraInput');
  if (horaEl) horaEl.value = '';
  DANO_ZONES_DEF.forEach(z => danosZoneState[z.key] = { sev: 0, parts: [], customPart: null });
  danosBuildZones();
}

async function danosSubmit() {
  let   maq   = document.getElementById('danoMaqSel')?.value;
  const tec   = document.getElementById('danoTecInput')?.value?.trim();
  const fecha = document.getElementById('danoFechaInput')?.value;
  const hora  = document.getElementById('danoHoraInput')?.value || '';
  const notas = document.getElementById('danoNotas')?.value?.trim();
  if (maq === 'otro') maq = document.getElementById('danoMaqOtro')?.value?.trim() || 'otro';
  if (!maq) { alert('Selecciona una máquina'); return; }
  if (!tec) { alert('Introduce el nombre del técnico'); return; }
  const maxSev = Math.max(...Object.values(danosZoneState).map(z => z.sev));
  const estado = maxSev === 0 ? 'ok' : maxSev >= 3 ? 'urgente' : 'revision';
  const newId = 'INSP-' + String(DANOS_DATA.length + 49).padStart(4, '0');
  const d = fecha ? new Date(fecha + 'T12:00:00') : new Date();
  const fechaFmt = `${String(d.getDate()).padStart(2,'0')}/${String(d.getMonth()+1).padStart(2,'0')}/${String(d.getFullYear()).slice(2)}`;
  const zonesObj = {}, partsObj = {};
  DANO_ZONES_DEF.forEach(z => {
    zonesObj[z.key] = danosZoneState[z.key].sev;
    const parts = [...danosZoneState[z.key].parts];
    if (danosZoneState[z.key].customPart !== null && danosZoneState[z.key].customPart !== '') parts.push(danosZoneState[z.key].customPart);
    partsObj[z.key] = parts;
  });
  // Persistir en Spring. Solo se mandan las zonas con daño: el enum severidad_dano
  // es LEVE|MODERADO|GRAVE y no contempla "sin daño".
  const rec = { id:newId, maq, tec, fecha:fechaFmt, hora, zones:zonesObj, zonesParts:partsObj, notas:notas||'—', estado, resolucion:null };
  const buqueId = parseInt(document.getElementById('danoBuqueSel')?.value) || null;
  if (typeof _apiOnline !== 'undefined' && _apiOnline) {
    if (!buqueId) {
      alert('Selecciona el buque de la operación para guardar la inspección en la base de datos. Se registra solo en la vista.');
    } else {
      try {
        const zonasReq = DANO_ZONES_DEF
          .filter(z => danosZoneState[z.key].sev > 0)
          .map(z => ({
            zona: z.label,
            partes: partsObj[z.key],
            severidad: DANO_SEV_ENUM[danosZoneState[z.key].sev],
            hora: hora || null,
            notas: notas || null,
            maquinariaId: typeof maqDbId === 'function' ? maqDbId(maq) : null,
          }));
        const creada = await apiCreateInspeccion({
          buqueId,
          titulo: `Inspección ${maq}${tec ? ' · ' + tec : ''}`,
          zonas: zonasReq,
        });
        // Guardamos los ids de BD para poder resolver las zonas más tarde.
        rec._dbId = creada.id;
        rec._dbZonas = (creada.zonas || []).map(z => z.id);
      } catch (e) {
        alert('No se pudo guardar la inspección: ' + e.message);
        return;
      }
    }
  }

  DANOS_DATA.unshift(rec);
  danosResetForm();
  danosRenderHistList();
  danosRenderHistTable();
  const nextEl = document.getElementById('danoNextId');
  if (nextEl) nextEl.textContent = 'INSP-' + String(DANOS_DATA.length + 49).padStart(4,'0');
}

function danosRenderHistList() {
  const el = document.getElementById('danosHistList');
  if (!el) return;
  el.innerHTML = DANOS_DATA.slice(0, 8).map(insp => {
    const maxSev = Math.max(...Object.values(insp.zones));
    const res = insp.resolucion ?? null;
    const ec  = res ? { bg:'#F0FDF4', tx:'#14532D', bc:'#BBF7D0', label:'Resuelto' } : DANO_ESTADO_CFG[insp.estado];
    const dots = Object.values(insp.zones).map(s => `<div class="dano-dot" style="background:${DANO_SEV_COLORS[s]}"></div>`).join('');
    const canResolve = insp.estado !== 'ok' && !res;
    const horaStr = insp.hora ? ` · ${insp.hora}` : '';
    return `<div class="dano-hist-row">
      <div style="flex:1;min-width:0">
        <div style="display:flex;align-items:center;gap:7px">
          <span style="font-weight:700;font-family:var(--mono);font-size:12px;color:var(--text)">${insp.maq}</span>
          <span style="background:${ec.bg};color:${ec.tx};border:1px solid ${ec.bc};padding:1px 7px;border-radius:20px;font-size:10px;font-weight:500">${ec.label}</span>
        </div>
        <div style="font-size:11px;color:var(--text3);margin-top:2px">${insp.fecha}${horaStr} · ${insp.tec}</div>
        ${res ? `<div style="font-size:11px;color:#16A34A;margin-top:2px">✓ Cerrado ${res.fecha} por ${res.tec}</div>` : ''}
        <div style="display:flex;gap:3px;margin-top:5px;flex-wrap:wrap">${dots}</div>
      </div>
      <div style="display:flex;flex-direction:column;align-items:flex-end;gap:5px">
        <div style="font-size:11px;color:var(--text3)">${DANO_SEV_LABELS[maxSev]}</div>
        ${canResolve ? `<button class="btn-ghost" style="font-size:10px;padding:3px 9px;color:#16A34A;border-color:#BBF7D0" onclick="danosOpenResolve('${insp.id}')">Resolver →</button>` : ''}
      </div>
    </div>`;
  }).join('');
}

function danosRenderHistTable(filter) {
  const el = document.getElementById('danoHistTbody');
  if (!el) return;
  const q = (filter || '').toLowerCase();
  const data = q ? DANOS_DATA.filter(d => d.maq.toLowerCase().includes(q) || d.tec.toLowerCase().includes(q) || d.id.toLowerCase().includes(q)) : DANOS_DATA;
  const dot = s => `<td style="text-align:center"><div class="dano-dot" style="background:${DANO_SEV_COLORS[s]};margin:0 auto" title="${DANO_SEV_LABELS[s]}"></div></td>`;
  el.innerHTML = data.map(insp => {
    const res = insp.resolucion ?? null;
    const ec  = res ? { bg:'#F0FDF4', tx:'#14532D', bc:'#BBF7D0', label:'Resuelto' } : DANO_ESTADO_CFG[insp.estado];
    const canResolve = insp.estado !== 'ok' && !res;
    const fechaHora = insp.hora ? `${insp.fecha} ${insp.hora}` : insp.fecha;
    return `<tr>
      <td><span style="font-family:var(--mono);font-size:11px;color:var(--text3)">${insp.id}</span></td>
      <td><span style="font-weight:700;font-family:var(--mono);font-size:12px">${insp.maq}</span></td>
      <td style="font-size:12px">${insp.tec}</td>
      <td class="td-mono" style="font-size:11px">${fechaHora}</td>
      ${dot(insp.zones.cabina)}${dot(insp.zones.cristales)}${dot(insp.zones.guardabarros)}
      ${dot(insp.zones.carroceria)}${dot(insp.zones.iluminacion)}${dot(insp.zones.neumaticos)}${dot(insp.zones.hidraulicos)}
      <td><span style="background:${ec.bg};color:${ec.tx};border:1px solid ${ec.bc};padding:1px 8px;border-radius:20px;font-size:10px;font-weight:500">${ec.label}</span></td>
      <td>${canResolve
        ? `<button class="btn-ghost" style="font-size:10px;padding:2px 9px;color:#16A34A;border-color:#BBF7D0" onclick="danosOpenResolve('${insp.id}')">Resolver →</button>`
        : res ? `<span style="font-size:11px;color:var(--text3)">${res.fecha}</span>` : '—'}</td>
    </tr>`;
  }).join('');
}

function danosFiltrar(v) { danosRenderHistTable(v); }

let _danoResolvingId = null;

function danosOpenResolve(id) {
  _danoResolvingId = id;
  const overlay = document.getElementById('danoResolveOverlay');
  document.getElementById('danoResolveId').textContent = id;
  document.getElementById('danoResolveFecha').value = '2026-05-13';
  document.getElementById('danoResolveTec').value = '';
  document.getElementById('danoResolveNotas').value = '';
  if (overlay) { overlay.style.display = 'flex'; setTimeout(() => document.getElementById('danoResolveTec')?.focus(), 50); }
}

function danosCloseResolve() {
  _danoResolvingId = null;
  const overlay = document.getElementById('danoResolveOverlay');
  if (overlay) overlay.style.display = 'none';
}

async function danosSubmitResolve() {
  const tec   = document.getElementById('danoResolveTec')?.value?.trim();
  const fecha = document.getElementById('danoResolveFecha')?.value;
  const notas = document.getElementById('danoResolveNotas')?.value?.trim();
  if (!tec || !fecha) { alert('Introduce el técnico y la fecha de cierre.'); return; }
  const insp = DANOS_DATA.find(d => d.id === _danoResolvingId);
  if (!insp) return;

  // En BD la resolución es por zona (resolucion 1–1 con inspeccion_zona), así que
  // cerrar una inspección desde la UI resuelve todas sus zonas abiertas.
  if (typeof _apiOnline !== 'undefined' && _apiOnline && insp._dbZonas?.length) {
    try {
      await Promise.all(insp._dbZonas.map(zonaId => apiResolverZona(zonaId, {
        tecnico: tec,
        fecha: new Date(fecha + 'T12:00:00').toISOString(),
        notas: notas || null,
      })));
    } catch (e) {
      alert('No se pudo registrar la resolución: ' + e.message);
      return;
    }
  }

  const d = new Date(fecha + 'T12:00:00');
  const fechaFmt = `${String(d.getDate()).padStart(2,'0')}/${String(d.getMonth()+1).padStart(2,'0')}/${String(d.getFullYear()).slice(2)}`;
  insp.resolucion = { tec, fecha: fechaFmt, notas: notas || '—' };
  danosCloseResolve();
  danosRenderHistList();
  danosRenderHistTable();
}

// ── MANTENIMIENTO ──
const MAINT_TYPES = [
  { key:'aceite',     label:'Cambio de aceite',    icon:'🛢',  intervalH:400  },
  { key:'frenos',     label:'Revisión de frenos',  icon:'🛑',  intervalH:500  },
  { key:'hidraulica', label:'Insp. hidráulica',    icon:'⚙️', intervalH:600  },
  { key:'neumaticos', label:'Insp. neumáticos',    icon:'⭕',  intervalH:300  },
  { key:'filtros',    label:'Cambio de filtros',   icon:'🔧',  intervalH:500  },
  { key:'cabina',     label:'Insp. de cabina',     icon:'🏗',  intervalH:1000 },
  { key:'electrica',  label:'Revisión eléctrica',  icon:'⚡',  intervalH:800  },
  { key:'general',    label:'Revisión general',    icon:'🔍',  intervalH:250  },
];

const MAINT_STATUS_CFG = {
  urgente:  { label:'⚠ Urgente', bg:'var(--red-light)',   tx:'var(--red-text)',   bc:'#FCA5A5',          sort:0 },
  proximo:  { label:'Próximo',   bg:'var(--amber-light)', tx:'var(--amber-text)', bc:'var(--amber-mid)', sort:1 },
  atencion: { label:'Atención',  bg:'#FFF7ED',            tx:'#9A3412',           bc:'#FED7AA',          sort:2 },
  ok:       { label:'Al día',    bg:'var(--green-light)', tx:'var(--green-text)', bc:'#BBF7D0',          sort:3 },
};

const MAINT_HIST = [
  { id:'INT-0041', maqId:'PG-25',  tipo:'aceite',     tec:'J. Martínez', fecha:'30/04/26', horasEn:450,  notas:'Aceite 15W-40 renovado, filtro sustituido' },
  { id:'INT-0040', maqId:'PM-15',  tipo:'general',    tec:'R. García',   fecha:'29/04/26', horasEn:255,  notas:'Revisión completa realizada, todo OK' },
  { id:'INT-0039', maqId:'PG-37',  tipo:'neumaticos', tec:'A. López',    fecha:'28/04/26', horasEn:302,  notas:'Presión correcta, sin desgaste anormal' },
  { id:'INT-0038', maqId:'PG-43',  tipo:'frenos',     tec:'C. Ruiz',     fecha:'25/04/26', horasEn:505,  notas:'Zapatas sustituidas, líquido de frenos renovado' },
  { id:'INT-0037', maqId:'PM-18',  tipo:'hidraulica', tec:'M. Pérez',    fecha:'22/04/26', horasEn:612,  notas:'Sin fugas detectadas, presión nominal correcta' },
  { id:'INT-0036', maqId:'GRU-01', tipo:'electrica',  tec:'J. Martínez', fecha:'20/04/26', horasEn:805,  notas:'Cableado revisado, conexiones ajustadas' },
  { id:'INT-0035', maqId:'PG-48',  tipo:'cabina',     tec:'R. García',   fecha:'15/04/26', horasEn:1010, notas:'Cinturón sustituido, panel de control limpiado' },
];

let maintFilter = 'todas';
let maintSearchQ = '';
let maintRecords = null;

function maintSeedH(id) {
  return id.split('').reduce((a, c) => (a * 31 + c.charCodeAt(0)) & 0xffff, 0);
}

function maintGenRecords() {
  const techs = ['J. Martínez', 'R. García', 'A. López', 'C. Ruiz', 'M. Pérez'];
  const fmt = dt => `${String(dt.getDate()).padStart(2,'0')}/${String(dt.getMonth()+1).padStart(2,'0')}/${dt.getFullYear()}`;
  const today = new Date(2026, 4, 7);
  return MAQUINARIA_DATA.map(maq => {
    const h = maintSeedH(maq.id);
    const tipo = MAINT_TYPES[h % MAINT_TYPES.length];
    const pct = 0.40 + (h % 75) / 100; // 0.40 – 1.15
    const horasDesde = Math.round(tipo.intervalH * pct);
    const horasAct = 200 + (h % 700);
    const horasRest = tipo.intervalH - horasDesde;
    const daysAgo = Math.max(1, Math.round(horasDesde / 5));
    const lm = new Date(today); lm.setDate(lm.getDate() - daysAgo);
    const pm = new Date(today); if (horasRest > 0) pm.setDate(pm.getDate() + Math.round(horasRest / 5));
    const estado = pct > 1.0 ? 'urgente' : pct > 0.90 ? 'proximo' : pct > 0.75 ? 'atencion' : 'ok';
    return {
      maqId: maq.id, maqCat: maq.cat,
      tipoKey: tipo.key, tipoLabel: tipo.label, tipoIcon: tipo.icon,
      intervalH: tipo.intervalH,
      horasDesde, horasAct, horasRest,
      barPct: Math.min(100, Math.round(pct * 100)),
      ultimaDate: fmt(lm),
      proximaDate: horasRest > 0 ? fmt(pm) : 'Vencida',
      estado,
      tecnico: techs[h % techs.length],
    };
  });
}

function maintFilteredRecords() {
  if (!maintRecords) maintRecords = maintGenRecords();
  const q = maintSearchQ.toLowerCase();
  return maintRecords
    .filter(r => {
      const mf = maintFilter === 'todas' || r.estado === maintFilter;
      const sq = !q || r.maqId.toLowerCase().includes(q) || r.maqCat.toLowerCase().includes(q) || r.tipoLabel.toLowerCase().includes(q);
      return mf && sq;
    })
    .sort((a, b) => MAINT_STATUS_CFG[a.estado].sort - MAINT_STATUS_CFG[b.estado].sort);
}

let maintExpandedRows = new Set();

function maintGenAllTypesForMaq(maqId) {
  const h = maintSeedH(maqId);
  const fmt = dt => `${String(dt.getDate()).padStart(2,'0')}/${String(dt.getMonth()+1).padStart(2,'0')}/${dt.getFullYear()}`;
  const today = new Date(2026, 4, 7);
  return MAINT_TYPES.map((tipo, idx) => {
    const h2 = (h * 17 + idx * 31) & 0xffff;
    const pct = 0.40 + (h2 % 75) / 100;
    const horasDesde = Math.round(tipo.intervalH * pct);
    const horasRest = tipo.intervalH - horasDesde;
    const lm = new Date(today); lm.setDate(lm.getDate() - Math.max(1, Math.round(horasDesde / 5)));
    const pm = new Date(today); if (horasRest > 0) pm.setDate(pm.getDate() + Math.round(horasRest / 5));
    const estado = pct > 1.0 ? 'urgente' : pct > 0.90 ? 'proximo' : pct > 0.75 ? 'atencion' : 'ok';
    return { tipoKey:tipo.key, tipoLabel:tipo.label, tipoIcon:tipo.icon, intervalH:tipo.intervalH,
             horasDesde, horasRest, ultimaDate:fmt(lm), proximaDate:horasRest>0?fmt(pm):'Vencida', estado };
  });
}

function maintToggleExpand(maqId) {
  if (maintExpandedRows.has(maqId)) maintExpandedRows.delete(maqId);
  else maintExpandedRows.add(maqId);
  maintRenderTable();
}

function maintRenderKPIs() {
  if (!maintRecords) maintRecords = maintGenRecords();
  const urgCount = maintRecords.filter(r => r.estado === 'urgente').length;
  const proxCount = maintRecords.filter(r => r.estado === 'proximo').length;
  const atCount   = maintRecords.filter(r => r.estado === 'atencion').length;
  const okCount   = maintRecords.filter(r => r.estado === 'ok').length;
  document.getElementById('maintKpiUrgente').textContent = urgCount;
  document.getElementById('maintKpiProximo').textContent = proxCount + atCount;
  document.getElementById('maintKpiOk').textContent = okCount;
  document.getElementById('maintKpiTotal').textContent = maintRecords.length;
  // Update chip counters
  const chips = document.querySelectorAll('#maintFilterChips .maq-chip');
  const texts  = ['Todas', '⚠ Urgentes', 'Próximas', 'Atención', 'Al día'];
  const counts = [maintRecords.length, urgCount, proxCount, atCount, okCount];
  chips.forEach((c, i) => { if (texts[i] !== undefined) c.innerHTML = `${texts[i]} <span style="opacity:.65;font-size:10px">(${counts[i]})</span>`; });
}

function maintRenderAlertas() {
  if (!maintRecords) maintRecords = maintGenRecords();
  const el = document.getElementById('maintAlertasList');
  if (!el) return;
  const alertas = maintRecords.filter(r => r.estado === 'urgente' || r.estado === 'proximo');
  if (!alertas.length) {
    el.innerHTML = '<div style="padding:14px 16px;color:var(--text3);font-size:13px">Sin alertas activas</div>';
    return;
  }
  el.innerHTML = alertas.map(r => {
    const isU = r.estado === 'urgente';
    const descTxt = isU
      ? `Última intervención hace ${r.horasDesde}h · Límite: ${r.intervalH}h · ${Math.abs(r.horasRest)}h de exceso`
      : `Próxima revisión: ${r.proximaDate} · Horas restantes: ${r.horasRest}h`;
    return `<div class="maint-alert ${isU ? 'urgent' : 'warn'}">
      <div class="maint-icon maint-icon-${isU ? 'red' : 'amber'}">${isU ? '⚠' : '⏱'}</div>
      <div style="flex:1;min-width:0">
        <div class="maint-title">${r.maqId} — ${r.tipoLabel}${isU ? ' VENCIDA' : ' próxima'}</div>
        <div class="maint-desc">${descTxt}</div>
      </div>
      <button class="maint-action-btn" onclick="maintScrollToForm('${r.maqId}')">Registrar →</button>
    </div>`;
  }).join('');
}

function maintRenderTable() {
  const el = document.getElementById('maintTbody');
  if (!el) return;
  const data = maintFilteredRecords();
  if (!data.length) {
    el.innerHTML = '<tr><td colspan="7" style="text-align:center;color:var(--text3);padding:24px">Sin resultados</td></tr>';
    return;
  }
  el.innerHTML = data.map(r => {
    const sc = MAINT_STATUS_CFG[r.estado];
    const barColor = r.estado === 'urgente' ? 'var(--red)' : r.estado === 'proximo' ? 'var(--amber)' : r.estado === 'atencion' ? '#F97316' : 'var(--green)';
    const rowBg = r.estado === 'urgente' ? 'background:rgba(220,38,38,0.03)' : r.estado === 'proximo' ? 'background:rgba(217,119,6,0.02)' : '';
    const restColor = r.horasRest < 0 ? 'color:var(--red-text)' : r.horasRest < 50 ? 'color:var(--amber-text)' : 'color:var(--green-text)';
    const proxStyle = r.horasRest < 0 ? 'color:var(--red-text);font-weight:600' : r.horasRest < 50 ? 'color:var(--amber-text)' : '';
    const alarmCount = ALARMAS_DATA.filter(a => a.maq.toUpperCase() === r.maqId.toUpperCase()).length;
    const alarmBadge = alarmCount > 0
      ? `<span style="background:#FEE2E2;color:#991B1B;border:1px solid #FCA5A5;border-radius:20px;font-size:9px;font-weight:600;padding:1px 5px;cursor:pointer;margin-left:5px" onclick="event.stopPropagation();switchTab('alarmas')" title="${alarmCount} alarma(s) activa(s)">🔔 ${alarmCount}</span>`
      : '';
    const isExp = maintExpandedRows.has(r.maqId);
    const chevron = `<span style="font-size:8px;color:var(--text3);margin-right:5px;display:inline-block;transform:${isExp?'rotate(90deg)':'rotate(0deg)'};transition:transform .15s">▶</span>`;
    let rows = `<tr style="${rowBg}" class="maint-main-row" onclick="maintToggleExpand('${r.maqId}')">
      <td>${chevron}<span style="font-weight:600;color:var(--text)">${r.maqId}</span>${alarmBadge}</td>
      <td><span class="td-mono">${r.maqCat}</span></td>
      <td style="font-size:12px">${r.tipoIcon} ${r.tipoLabel}</td>
      <td class="td-mono">${r.ultimaDate}</td>
      <td class="td-mono" style="${proxStyle}">${r.proximaDate}</td>
      <td><div style="display:flex;align-items:center;gap:6px"><span style="font-weight:600;font-size:12px;${restColor}">${r.horasRest < 0 ? '−'+Math.abs(r.horasRest) : '+'+r.horasRest}h</span><div class="progress-mini"><div class="progress-mini-fill" style="width:${r.barPct}%;background:${barColor}"></div></div></div></td>
      <td><span class="badge" style="background:${sc.bg};color:${sc.tx};border:1px solid ${sc.bc}">${sc.label}</span></td>
    </tr>`;
    if (isExp) {
      const allTypes = maintGenAllTypesForMaq(r.maqId);
      rows += `<tr class="maint-expand-tr"><td colspan="7"><div class="maint-expand-body">
        <table class="maint-exp-table"><thead><tr>
          <th>Tipo de mantenimiento</th><th>Última intervención</th><th>Próxima revisión</th><th>Horas rest.</th><th>Estado</th>
        </tr></thead><tbody>
          ${allTypes.map(t => {
            const tsc = MAINT_STATUS_CFG[t.estado];
            const trc = t.horasRest < 0 ? 'color:var(--red-text)' : t.horasRest < 50 ? 'color:var(--amber-text)' : 'color:var(--green-text)';
            const tpx = t.horasRest < 0 ? 'color:var(--red-text);font-weight:600' : t.horasRest < 50 ? 'color:var(--amber-text)' : '';
            return `<tr>
              <td>${t.tipoIcon} ${t.tipoLabel}</td>
              <td class="td-mono" style="font-size:11px">${t.ultimaDate}</td>
              <td class="td-mono" style="font-size:11px;${tpx}">${t.proximaDate}</td>
              <td style="font-weight:600;${trc}">${t.horasRest < 0 ? '−'+Math.abs(t.horasRest) : '+'+t.horasRest}h</td>
              <td><span class="badge" style="background:${tsc.bg};color:${tsc.tx};border:1px solid ${tsc.bc};font-size:10px">${tsc.label}</span></td>
            </tr>`;
          }).join('')}
        </tbody></table>
      </div></td></tr>`;
    }
    return rows;
  }).join('');
}

function maintFilterBy(f) {
  maintFilter = f;
  document.querySelectorAll('#maintFilterChips .maq-chip').forEach(c => c.classList.toggle('active', c.dataset.f === f));
  maintRenderTable();
}

function maintSearch(q) {
  maintSearchQ = q;
  maintRenderTable();
}

function toggleFormCard(bodyId, btnId) {
  const body = document.getElementById(bodyId);
  const btn  = document.getElementById(btnId);
  if (!body) return;
  const willCollapse = body.style.display !== 'none';
  body.style.display = willCollapse ? 'none' : '';
  if (btn) btn.classList.toggle('collapsed', willCollapse);
}

function maintScrollToForm(maqId) {
  const el = document.getElementById('maintFormCard');
  if (el) el.scrollIntoView({ behavior:'smooth', block:'start' });
  if (maqId) {
    const sel = document.getElementById('maintFormMaq');
    if (sel) sel.value = maqId;
  }
}

function maintBuildSelects() {
  const sel = document.getElementById('maintFormMaq');
  if (sel) sel.innerHTML = '<option value="">— Seleccionar máquina —</option>' +
    MAQUINARIA_DATA.map(m => `<option value="${m.id}">${m.id} · ${m.cat}</option>`).join('') +
    '<option value="otro">🔧 Otra máquina...</option>';
  const selT = document.getElementById('maintFormTipo');
  if (selT) selT.innerHTML = '<option value="">— Tipo de intervención —</option>' +
    MAINT_TYPES.map(t => `<option value="${t.key}">${t.icon} ${t.label}</option>`).join('') +
    '<option value="otro">🔧 Otro tipo...</option>';
  const fechaEl = document.getElementById('maintFormFecha');
  if (fechaEl) fechaEl.value = '2026-05-07';
}

function maintMaqSelChange() {
  const val = document.getElementById('maintFormMaq')?.value;
  const wrap = document.getElementById('maintFormMaqOtroWrap');
  if (wrap) wrap.style.display = val === 'otro' ? '' : 'none';
}

function maintHoraChange() {
  const ini = document.getElementById('maintFormHoraInicio')?.value;
  const fin = document.getElementById('maintFormHoraFin')?.value;
  const wrap = document.getElementById('maintDurWrap');
  const val  = document.getElementById('maintDurVal');
  if (!wrap || !val) return;
  if (ini && fin) {
    const [h1, m1] = ini.split(':').map(Number);
    const [h2, m2] = fin.split(':').map(Number);
    let mins = (h2 * 60 + m2) - (h1 * 60 + m1);
    if (mins < 0) mins += 24 * 60;
    const hh = Math.floor(mins / 60), mm = mins % 60;
    val.textContent = `${hh}h ${mm.toString().padStart(2,'0')}min`;
    wrap.style.display = 'flex';
  } else {
    wrap.style.display = 'none';
  }
}

function maintTipoChange() {
  const val = document.getElementById('maintFormTipo')?.value;
  const wrap = document.getElementById('maintFormTipoOtroWrap');
  if (wrap) wrap.style.display = val === 'otro' ? '' : 'none';
}

function maintResetForm() {
  ['maintFormMaq','maintFormTipo','maintFormTec','maintFormHoras'].forEach(id => {
    const el = document.getElementById(id);
    if (el) el.value = '';
  });
  const notasEl = document.getElementById('maintFormNotas');
  if (notasEl) notasEl.value = '';
  [['maintFormMaqOtro','maintFormMaqOtroWrap'],['maintFormTipoOtro','maintFormTipoOtroWrap']].forEach(([inp, wrap]) => {
    const el = document.getElementById(inp); if (el) el.value = '';
    const wr = document.getElementById(wrap); if (wr) wr.style.display = 'none';
  });
  ['maintFormHoraInicio','maintFormHoraFin'].forEach(id => { const el = document.getElementById(id); if (el) el.value = ''; });
  const durWrap = document.getElementById('maintDurWrap'); if (durWrap) durWrap.style.display = 'none';
  const fechaEl = document.getElementById('maintFormFecha');
  if (fechaEl) fechaEl.value = '2026-05-07';
}

async function maintSubmit() {
  let   maqId   = document.getElementById('maintFormMaq')?.value;
  let   tipoKey = document.getElementById('maintFormTipo')?.value;
  const tec     = document.getElementById('maintFormTec')?.value?.trim();
  const fecha   = document.getElementById('maintFormFecha')?.value;
  const horas      = parseInt(document.getElementById('maintFormHoras')?.value) || 0;
  const horaInicio = document.getElementById('maintFormHoraInicio')?.value || '';
  const horaFin    = document.getElementById('maintFormHoraFin')?.value    || '';
  const notas      = document.getElementById('maintFormNotas')?.value?.trim();
  if (maqId  === 'otro') maqId   = document.getElementById('maintFormMaqOtro')?.value?.trim()  || 'otro';
  if (tipoKey === 'otro') tipoKey = document.getElementById('maintFormTipoOtro')?.value?.trim() || 'otro';
  if (!maqId || !tipoKey || !tec || !fecha) {
    alert('Completa los campos obligatorios: máquina, tipo, técnico y fecha.');
    return;
  }
  const d = new Date(fecha + 'T12:00:00');
  const fechaFmt = `${String(d.getDate()).padStart(2,'0')}/${String(d.getMonth()+1).padStart(2,'0')}/${String(d.getFullYear()).slice(2)}`;
  const newId = 'INT-' + String(MAINT_HIST.length + 35).padStart(4,'0');
  let duracion = '';
  if (horaInicio && horaFin) {
    const [h1,m1] = horaInicio.split(':').map(Number), [h2,m2] = horaFin.split(':').map(Number);
    let mins = (h2*60+m2)-(h1*60+m1); if (mins < 0) mins += 1440;
    duracion = `${Math.floor(mins/60)}h ${String(mins%60).padStart(2,'0')}min`;
  }
  // Persistir en Spring. El técnico responsable en BD es el usuario del token
  // (intervencion.usuario_id), así que el nombre tecleado va en la descripción.
  const dbId = typeof maqDbId === 'function' ? maqDbId(maqId) : null;
  if (typeof _apiOnline !== 'undefined' && _apiOnline) {
    if (dbId == null) {
      alert(`La máquina ${maqId} no existe en la base de datos: la intervención solo se guarda en la vista.`);
    } else {
      try {
        let mins = null;
        if (horaInicio && horaFin) {
          const [h1,m1] = horaInicio.split(':').map(Number), [h2,m2] = horaFin.split(':').map(Number);
          mins = (h2*60+m2)-(h1*60+m1); if (mins < 0) mins += 1440;
        }
        await apiCreateIntervencion({
          maquinariaId: dbId,
          tipo: tipoKey,
          descripcion: [notas, tec ? `Técnico: ${tec}` : null].filter(Boolean).join(' · ') || null,
          horaInicio: horaInicio || null,
          horaFin: horaFin || null,
          duracionMin: mins,
          horasMaq: horas || null,
          fecha: new Date(fecha + 'T12:00:00').toISOString(),
        });
      } catch (e) {
        alert('No se pudo guardar la intervención: ' + e.message);
        return;
      }
    }
  }

  MAINT_HIST.unshift({ id:newId, maqId, tipo:tipoKey, tec, fecha:fechaFmt, horaInicio, horaFin, duracion, horasEn:horas, notas:notas||'—' });
  maintRecords = null;
  maintRender();
  maintResetForm();
}

let _maintHistQ = '';

function maintHistSearch(q) {
  _maintHistQ = q;
  maintRenderHist();
}

function maintRenderHist() {
  const el = document.getElementById('maintHistList');
  if (!el) return;
  const q = _maintHistQ.toLowerCase();
  const data = q
    ? MAINT_HIST.filter(r => {
        const tipoLabel = (MAINT_TYPES.find(t => t.key === r.tipo)?.label || r.tipo).toLowerCase();
        return r.maqId.toLowerCase().includes(q) || r.tec.toLowerCase().includes(q) || tipoLabel.includes(q) || r.id.toLowerCase().includes(q);
      })
    : MAINT_HIST;
  if (!data.length) {
    el.innerHTML = `<div style="padding:24px;text-align:center;color:var(--text3);font-size:12px">Sin resultados para "${_maintHistQ}"</div>`;
    return;
  }
  el.innerHTML = data.map(r => {
    const tipo = MAINT_TYPES.find(t => t.key === r.tipo);
    return `<div class="maint-hist-row">
      <div style="font-size:18px;line-height:1;flex-shrink:0;margin-top:1px">${tipo?.icon || '🔧'}</div>
      <div style="flex:1;min-width:0">
        <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap">
          <span style="font-weight:700;font-family:var(--mono);font-size:12px;color:var(--text)">${r.maqId}</span>
          <span style="font-size:11.5px;color:var(--text2)">${tipo?.label || r.tipo}</span>
        </div>
        <div style="font-size:11px;color:var(--text3);margin-top:2px">${r.fecha}${r.horaInicio ? ' · ' + r.horaInicio + (r.horaFin ? '–' + r.horaFin : '') : ''}${r.duracion ? ' (' + r.duracion + ')' : ''} · ${r.tec}</div>
        <div style="font-size:11.5px;color:var(--text2);margin-top:3px">${r.notas}</div>
      </div>
      <span style="font-family:var(--mono);font-size:10px;color:var(--text3);flex-shrink:0;padding-top:2px">${r.id}</span>
    </div>`;
  }).join('');
}

function maintRender() {
  if (!maintRecords) maintRecords = maintGenRecords();
  maintRenderKPIs();
  maintRenderAlertas();
  maintRenderTable();
  maintRenderHist();
}

// ── STOCK (almacenes y campas) ──
// Alta/actualización de una línea de stock. Un único formulario cubre los dos
// destinos: el valor del select lleva prefijo 'a-'/'c-' para elegir endpoint.

function stockBuildSelects() {
  const sel = document.getElementById('stockDestino');
  if (sel) {
    const prev = sel.value;
    const almacenes = typeof ALMACENES_DB !== 'undefined' ? ALMACENES_DB : [];
    const campas    = typeof CAMPAS_DB    !== 'undefined' ? CAMPAS_DB    : [];
    sel.innerHTML = '<option value="">Seleccionar destino...</option>' +
      almacenes.map(a => `<option value="a-${a.id}">🏬 ${a.nombre}</option>`).join('') +
      campas.map(c => `<option value="c-${c.id}">🗻 ${c.nombre}</option>`).join('');
    if (prev) sel.value = prev;
  }
  const dl = document.getElementById('stockMaterialList');
  if (dl) {
    const mats = typeof MATERIALES_DB !== 'undefined' ? MATERIALES_DB : [];
    dl.innerHTML = mats.map(m => `<option value="${m.nombre}"></option>`).join('');
  }
}

function stockResetForm() {
  ['stockDestino','stockMaterial','stockCantidad','stockMinimo'].forEach(id => {
    const el = document.getElementById(id); if (el) el.value = '';
  });
}

async function stockSubmit() {
  const destino  = document.getElementById('stockDestino')?.value;
  const material = document.getElementById('stockMaterial')?.value?.trim();
  const cantidad = parseFloat(document.getElementById('stockCantidad')?.value);
  const minimoIn = document.getElementById('stockMinimo')?.value;
  const minimo   = minimoIn === '' || minimoIn == null ? null : parseFloat(minimoIn);

  if (typeof _apiOnline === 'undefined' || !_apiOnline) {
    alert('El registro de stock necesita el backend en marcha.');
    return;
  }
  if (!destino)  { alert('Selecciona el almacén o la campa de destino.'); return; }
  if (!material) { alert('Indica el material.'); return; }
  if (!isFinite(cantidad) || cantidad < 0) { alert('Introduce una cantidad válida.'); return; }

  // El backend acepta el material por nombre: lo busca en el catálogo o lo crea.
  const body = { material, cantidad, unidad: 't' };
  if (minimo != null && isFinite(minimo)) body.minimo = minimo;

  const id = parseInt(destino.slice(2));
  try {
    if (destino.startsWith('a-')) await apiSaveAlmacenStock(id, body);
    else                          await apiSaveCampaStock(id, body);
  } catch (e) {
    alert('No se pudo guardar el stock: ' + e.message);
    return;
  }
  stockResetForm();
  await apiLoadAll();   // repinta almacenes/campas con el stock ya actualizado
}

danosInitForm();
danosRenderHistList();
danosRenderHistTable();
maintBuildSelects();
maintRender();
stockBuildSelects();

// El formulario "Registrar descarga de jornada" se retiró: había dos vías para meter
// toneladas reales y la de aquí creaba la jornada sin manos, así que su objetivo salía 0
// y el cumplimiento era inventado. La única entrada es ahora "Cerrar jornada" en la ficha
// del buque, que hereda las manos del turno y refresca la proyección de fin.

// ── PLAN DE DESCARGA POR JORNADAS ────────────────────────────────────────────
//
// Este bloque NO mide toneladas descargadas: no existe forma de saberlas durante el
// turno. Lo único que se puede afirmar es cuántas jornadas se estima que quedan —
// a partir del rendimiento histórico del material y de las manos asignadas — y en qué
// día y franja cae la última. Las toneladas que aparecen son siempre objetivo
// (total ÷ jornadas estimadas), nunca medición.

/**
 * Proyecta la jornada nº n sobre el calendario de franjas, replicando lo que hace
 * CalendarioJornadas en el backend. Hace falta aquí para el modo demo/offline, donde
 * no hay servidor que dé las fechas.
 */
function proyectarJornada(desde, jornadasDia, n) {
  const porDia = jornadasDia === 3 ? 3 : 4;
  const h = desde.getHours();
  // Índice de franja: 0 mañana (06-12), 1 tarde (12-18), 2 noche (18-00), 3 madrugada.
  let slot = h < 6 ? 3 : h < 12 ? 0 : h < 18 ? 1 : 2;
  const fecha = new Date(desde.getFullYear(), desde.getMonth(), desde.getDate());
  // La madrugada del día D se trabaja en el día natural D+1: su fecha operativa es D−1.
  if (slot === 3) fecha.setDate(fecha.getDate() - 1);
  if (slot >= porDia) { fecha.setDate(fecha.getDate() + 1); slot = 0; }

  const absoluto = slot + Math.max(1, n) - 1;
  fecha.setDate(fecha.getDate() + Math.floor(absoluto / porDia));
  const franja = absoluto % porDia;

  // Hora de FIN de esa franja. Noche y madrugada terminan ya en el día siguiente.
  const finHoras = [12, 18, 24, 30][franja];
  const fin = new Date(fecha);
  fin.setHours(finHoras, 0, 0, 0);
  return { fin, franja, rango: ['06:00–12:00','12:00–18:00','18:00–00:00','00:00–06:00'][franja] };
}

/**
 * Una fila por buque con su plan de jornadas. Con backend, sale de /seguimiento;
 * sin él, se estima sobre el demo estático para que la gráfica no quede vacía.
 */
function getRendimientoData() {
  if (Array.isArray(REND_DB) && REND_DB.length) return REND_DB.slice();

  return BUQUES_STATIC.map(b => {
    const totalTons  = parseFloat(b.total.replace(/\./g,'').replace(',','.')) || 0;
    const cerradas   = Math.max(0, b.jornadasTotal - b.jornadas);
    const restantes  = Math.max(0, b.jornadas);
    const jornadasDia = b.jornadasDiarias || 4;
    const totalJornadas = cerradas + restantes;
    const proy = restantes > 0 ? proyectarJornada(new Date(DEMO_NOW), jornadasDia, restantes) : null;
    return {
      nombre: b.n,
      material: (b.sub.split('·')[0] || '').trim(),
      totalTons,
      cerradas, restantes, totalJornadas,
      // Objetivo por jornada = total ÷ jornadas estimadas. Es una expectativa repartida,
      // no algo que se haya contado.
      objetivoPorJornada: totalJornadas > 0 ? Math.round(totalTons / totalJornadas) : 0,
      palas: (b.manos || []).filter(m => m === 'pala').length,
      gruas: (b.manos || []).filter(m => m === 'grua').length,
      finPrevistoISO: proy ? proy.fin.toISOString() : null,
      finProyectadoISO: null,
      rangoFin: proy ? proy.rango : null,
      desviacion: null, nivel: null,
      estimado: true,
      fill: b.fill,
    };
  });
}

// Construye el rendimiento por buque desde la API (/seguimiento de cada buque de BD)
// y redibuja la gráfica + KPIs. Se llama al cargar/refrescar datos.
async function buildRendimientoLive() {
  if (typeof _apiOnline === 'undefined' || !_apiOnline) return;
  if (!Array.isArray(BUQUES_MANUAL) || !BUQUES_MANUAL.length) {
    // Al borrar el último buque hay que repintar igualmente: si se saliera aquí sin
    // hacerlo, la gráfica y las tarjetas se quedarían mostrando el buque ya eliminado.
    REND_DB = null;
    if (typeof initRendimiento === 'function') initRendimiento();
    if (typeof renderAllBuques === 'function') renderAllBuques();
    return;
  }
  try {
    // /seguimiento trae en una sola llamada lo que antes había que componer: avance por
    // jornadas CERRADAS, ritmo real, jornadas restantes y las dos fechas de fin.
    const segs = await Promise.all(
      BUQUES_MANUAL.map(b => apiGetSeguimiento(b._dbId).catch(() => null))
    );
    const rows = [];
    BUQUES_MANUAL.forEach((b, i) => {
      const seg = segs[i];
      if (!seg) return;
      b.seg = seg;

      // Datos para la tarjeta "Buques en puerto". El avance es sobre el total declarado
      // del buque y NO se capa a 100: pasarse del manifiesto es información real.
      b.doneTons = seg.descargadoT || 0;
      b.totalTons = seg.totalTon || 0;
      b.pct = seg.avancePct != null ? Math.round(seg.avancePct) : 0;
      b.sobrecumple = !!seg.sobrecumplimiento;
      b.jornadasEst = seg.jornadasRestantes ?? null;

      // Plan de jornadas: lo cerrado (hecho) más lo que se estima que queda.
      const cerradas = seg.jornadasCerradas || 0;
      // Sin ritmo real todavía, lo que queda sale del plan inicial; si tampoco hay
      // plan, no se dibuja el buque en vez de inventar una duración.
      const restantes = seg.jornadasRestantes
        ?? (seg.finPrevisto ? Math.max(0, seg.finPrevisto.jornadasTotales - cerradas) : null);
      if (restantes == null) return;

      const activa = seg.jornadaActiva || null;
      const totalJornadas = cerradas + restantes;
      rows.push({
        nombre: b.n,
        material: seg.material || b.cargo || '—',
        totalTons: seg.totalTon || 0,
        cerradas, restantes, totalJornadas,
        // La cifra que se enseña por jornada es el reparto del total entre las jornadas
        // estimadas. Si el backend ya calculó el objetivo de la jornada en curso, ese
        // manda: incorpora las manos concretas de ese turno.
        objetivoPorJornada: activa?.objetivoT
          ? Math.round(activa.objetivoT)
          : (totalJornadas > 0 && seg.totalTon ? Math.round(seg.totalTon / totalJornadas) : 0),
        palas: activa?.palas ?? 0,
        gruas: activa?.gruas ?? 0,
        finPrevistoISO: seg.finPrevisto?.fin || null,
        finProyectadoISO: seg.finProyectado?.fin || null,
        rangoFin: (seg.finProyectado || seg.finPrevisto)?.rango || null,
        desviacion: seg.desviacionJornadas ?? null,
        nivel: seg.nivelDesviacion || null,
        // Sin jornadas cerradas no hay ritmo real: el plan es pura estimación histórica.
        estimado: cerradas === 0 || !!activa?.desglose?.estimado,
        ritmoReal: seg.ritmoRealT ?? null,
        fill: NIVEL_DESVIACION[seg.nivelDesviacion]?.color || '#2563EB',
      });
    });
    REND_DB = rows;
    if (typeof initRendimiento === 'function') initRendimiento();
    if (typeof renderAllBuques === 'function') renderAllBuques(); // tarjetas = mismos buques de BD
  } catch (e) {
    console.warn('[Rendimiento] No se pudo construir desde la API:', e.message);
  }
}

let _rendChart = null;

function initRendimientoChart() {
  const canvas = document.getElementById('chartRendimiento');
  if (!canvas) return;
  if (_rendChart) { _rendChart.destroy(); _rendChart = null; }

  // Orden por fecha de fin: arriba el que antes libera atraque. Es el orden con el que
  // se planifica el muelle; ordenar por tamaño solo diría cuál es el barco más grande.
  const data = getRendimientoData().sort((a, b) => {
    const fa = a.finProyectadoISO || a.finPrevistoISO;
    const fb = b.finProyectadoISO || b.finPrevistoISO;
    if (!fa && !fb) return a.restantes - b.restantes;
    if (!fa) return 1;
    if (!fb) return -1;
    return new Date(fa) - new Date(fb);
  });

  const labels    = data.map(d => d.nombre);
  const cerradas  = data.map(d => d.cerradas);
  const restantes = data.map(d => d.restantes);

  // Etiqueta al final de cada barra con la fecha prevista de fin: es el dato accionable.
  // Plugin inline porque el proyecto no carga chartjs-plugin-datalabels y no compensa
  // añadir una dependencia solo para esto.
  const etiquetasFin = {
    id: 'etiquetasFinDescarga',
    afterDatasetsDraw(chart) {
      const meta = chart.getDatasetMeta(1); // el tramo estimado es el que cierra la barra
      if (!meta) return;
      const ctx = chart.ctx;
      ctx.save();
      ctx.font = '700 10px ' + (getComputedStyle(document.body).fontFamily || 'sans-serif');
      ctx.textBaseline = 'middle';
      meta.data.forEach((barra, i) => {
        const d = data[i];
        if (!d) return;
        const iso = d.finProyectadoISO || d.finPrevistoISO;
        ctx.fillStyle = d.fill;
        ctx.fillText(iso ? fmtFinJornada(iso) : 'sin plan', barra.x + 8, barra.y);
      });
      ctx.restore();
    }
  };

  _rendChart = new Chart(canvas, {
    type: 'bar',
    plugins: [etiquetasFin],
    data: {
      labels,
      datasets: [
        {
          label: 'Jornadas cerradas',
          data: cerradas,
          backgroundColor: '#16A34A',
          borderRadius: { topLeft: 5, bottomLeft: 5 },
          borderSkipped: false,
          barThickness: 18,
          stack: 'jornadas',
        },
        {
          // Tramo estimado: se dibuja translúcido porque no ha ocurrido todavía.
          label: 'Jornadas estimadas restantes',
          data: restantes,
          backgroundColor: data.map(d => (d.fill || '#2563EB') + '55'),
          borderColor: data.map(d => d.fill || '#2563EB'),
          borderWidth: { top: 1, right: 1, bottom: 1, left: 0 },
          borderRadius: { topRight: 5, bottomRight: 5 },
          borderSkipped: false,
          barThickness: 18,
          stack: 'jornadas',
        }
      ]
    },
    options: {
      indexAxis: 'y',
      responsive: true,
      maintainAspectRatio: false,
      // Hueco a la derecha para la fecha de fin al final de la barra.
      layout: { padding: { right: 110 } },
      plugins: {
        legend: { display: true, position: 'top', labels: { font: { size: 11 }, boxWidth: 12, padding: 12 } },
        tooltip: {
          callbacks: {
            title: items => {
              const d = data[items[0].dataIndex];
              return `${d.nombre} · ${d.material}`;
            },
            label: ctx => {
              const d = data[ctx.dataIndex];
              return ctx.datasetIndex === 0
                ? ` ${d.cerradas} jornada${d.cerradas === 1 ? '' : 's'} cerrada${d.cerradas === 1 ? '' : 's'}`
                : ` ~${d.restantes} jornada${d.restantes === 1 ? '' : 's'} por delante (de ${d.totalJornadas})`;
            },
            afterBody: items => {
              const d = data[items[0].dataIndex];
              if (!d) return '';
              const l = [];
              if (d.objetivoPorJornada) {
                l.push(`Objetivo ${d.objetivoPorJornada.toLocaleString('es-ES')} T/jornada`
                  + (d.totalTons ? ` (${d.totalTons.toLocaleString('es-ES')} T ÷ ${d.totalJornadas} j)` : ''));
              }
              if (d.palas || d.gruas) l.push(`Manos: ${d.palas}P · ${d.gruas}G`);
              const iso = d.finProyectadoISO || d.finPrevistoISO;
              if (iso) l.push(`Fin ${d.finProyectadoISO ? 'proyectado' : 'previsto'}: ${fmtFinJornada(iso)}${d.rangoFin ? ` (${d.rangoFin})` : ''}`);
              if (d.desviacion != null) {
                const n = NIVEL_DESVIACION[d.nivel];
                l.push(`Desviación: ${d.desviacion > 0 ? '+' : ''}${d.desviacion} jornadas${n ? ` · ${n.label}` : ''}`);
              }
              if (d.estimado) l.push('Estimado por histórico: aún sin ritmo real');
              return l.join('\n');
            }
          }
        }
      },
      scales: {
        x: {
          stacked: true,
          grid: { color: 'rgba(0,0,0,.06)' },
          // Jornadas enteras: media jornada no significa nada operativamente.
          ticks: { font: { size: 11 }, precision: 0, stepSize: 1, callback: v => v + ' j' }
        },
        y: {
          stacked: true,
          grid: { display: false },
          ticks: { font: { size: 11, family: 'JetBrains Mono' } }
        }
      }
    }
  });
}

// La gráfica de "T/hora promedio por número de manos" se ha eliminado: medía una
// magnitud que no existe. Nunca se sabe cuántas toneladas salen por hora; lo que el
// número de manos determina es el objetivo de la jornada, y eso ya se ve en la ficha
// del buque con su desglose.

function renderRendimientoKPIs() {
  const data = getRendimientoData();
  if (!data.length) return;

  const jornadasRestantes = data.reduce((s, d) => s + d.restantes, 0);
  const conFin = data.filter(d => d.finProyectadoISO || d.finPrevistoISO);
  // El buque que antes libera atraque: es lo que condiciona la siguiente entrada.
  const proximo = conFin.length
    ? conFin.reduce((a, b) => new Date(a.finProyectadoISO || a.finPrevistoISO)
        <= new Date(b.finProyectadoISO || b.finPrevistoISO) ? a : b)
    : null;
  const retrasados = data.filter(d => (d.desviacion ?? 0) >= 1).length;
  const sinRitmo = data.filter(d => d.estimado).length;

  const el = document.getElementById('rendKPIRow');
  if (!el) return;
  el.innerHTML = `
    <div class="rend-kpi">
      <div class="rend-kpi-label">Jornadas por delante</div>
      <div class="rend-kpi-val" style="color:var(--blue)">${jornadasRestantes}<span class="rend-kpi-unit"> j</span></div>
      <div class="rend-kpi-sub">${data.length} buque${data.length === 1 ? '' : 's'} en descarga</div>
    </div>
    <div class="rend-kpi">
      <div class="rend-kpi-label">Próximo atraque libre</div>
      <div class="rend-kpi-val" style="font-size:15px;font-family:var(--mono);color:${proximo ? proximo.fill : 'var(--text3)'}">${
        proximo ? proximo.nombre : '—'}</div>
      <div class="rend-kpi-sub">${proximo
        ? fmtFinJornada(proximo.finProyectadoISO || proximo.finPrevistoISO)
        : 'sin plan de descarga'}</div>
    </div>
    <div class="rend-kpi">
      <div class="rend-kpi-label">Buques con retraso</div>
      <div class="rend-kpi-val" style="color:${retrasados ? 'var(--red)' : 'var(--green)'}">${retrasados}</div>
      <div class="rend-kpi-sub">proyectado por encima del previsto</div>
    </div>
    <div class="rend-kpi">
      <div class="rend-kpi-label">Solo estimación</div>
      <div class="rend-kpi-val" style="color:var(--amber)">${sinRitmo}</div>
      <div class="rend-kpi-sub">sin jornadas cerradas todavía</div>
    </div>`;
}

function renderRendimientoTable() {
  const el = document.getElementById('rendTableBody');
  if (!el) return;
  const data = getRendimientoData().sort((a, b) => a.restantes - b.restantes);
  el.innerHTML = data.map((d, i) => {
    const n = NIVEL_DESVIACION[d.nivel];
    const manosStr = [d.palas ? `${d.palas}P` : null, d.gruas ? `${d.gruas}G` : null].filter(Boolean).join('+');
    const iso = d.finProyectadoISO || d.finPrevistoISO;
    const chip = d.desviacion != null && n
      ? `<span style="background:${n.bg};color:${n.color};padding:2px 9px;border-radius:20px;font-size:11px;font-weight:700">${d.desviacion > 0 ? '+' : ''}${d.desviacion} j</span>`
      : '<span style="color:var(--text3);font-size:11px">—</span>';
    return `<tr>
      <td style="font-weight:700;font-size:11.5px;color:var(--text)">#${i+1}</td>
      <td style="font-weight:700;font-family:var(--mono);font-size:12px">${d.nombre}${d.estimado
        ? ' <span style="color:#B45309;font-weight:400;font-size:10.5px" title="Sin jornadas cerradas: plan estimado por histórico">· est.</span>' : ''}</td>
      <td style="font-size:11px;color:var(--text3)">${d.material || '—'}</td>
      <td style="font-family:var(--mono);font-size:12px">${d.cerradas} / ${d.totalJornadas}</td>
      <td style="font-family:var(--mono);font-size:12px;color:var(--blue)">~${d.restantes}</td>
      <td style="font-family:var(--mono);font-size:12px;color:var(--text3)">${d.objetivoPorJornada
        ? d.objetivoPorJornada.toLocaleString('es-ES') + ' T' : '—'}</td>
      <td style="font-size:11px;color:var(--text3)">${manosStr || '—'}</td>
      <td style="font-size:11.5px">${iso ? fmtFinJornada(iso) : '—'}</td>
      <td>${chip}</td>
    </tr>`;
  }).join('');
}

function initRendimiento() {
  renderRendimientoKPIs();
  renderRendimientoTable();
  initRendimientoChart();
}

// ── TRUCK ALERTS INIT + RENDIMIENTO INIT ─────────────────────────────────────
computeTruckAlerts();
initRendimiento();