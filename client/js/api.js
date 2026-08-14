/* SmartPort API helper — connects to Node/Express backend on port 4000.
   Falls back to in-memory static data when the server is unreachable. */

const API_BASE = 'http://localhost:4000/api';
let _apiToken = localStorage.getItem('sp_token') || null;
let _apiUser  = null;
let _apiOnline = false;

// ─── Low-level fetch ──────────────────────────────────────────────────────────

async function apiFetch(path, opts = {}) {
  const headers = { 'Content-Type': 'application/json' };
  if (_apiToken) headers['Authorization'] = `Bearer ${_apiToken}`;
  const res = await fetch(`${API_BASE}${path}`, { ...opts, headers: { ...headers, ...(opts.headers || {}) } });
  if (!res.ok) {
    const body = await res.json().catch(() => ({}));
    throw Object.assign(new Error(body.error || `HTTP ${res.status}`), { status: res.status });
  }
  return res.json();
}

async function apiGet(path)         { return apiFetch(path); }
async function apiPost(path, data)  { return apiFetch(path, { method: 'POST',   body: JSON.stringify(data) }); }
async function apiPut(path, data)   { return apiFetch(path, { method: 'PUT',    body: JSON.stringify(data) }); }
async function apiDelete(path)      { return apiFetch(path, { method: 'DELETE' }); }

// ─── Auth ─────────────────────────────────────────────────────────────────────

async function apiLogin(email, password) {
  const data = await apiPost('/auth/login', { email, password });
  _apiToken = data.token;
  _apiUser  = data.user;
  localStorage.setItem('sp_token', _apiToken);
  return data;
}

function apiLogout() {
  _apiToken = null;
  _apiUser  = null;
  localStorage.removeItem('sp_token');
}

async function apiCheckAuth() {
  if (!_apiToken) return null;
  try {
    _apiUser = await apiGet('/auth/me');
    return _apiUser;
  } catch {
    apiLogout();
    return null;
  }
}

// ─── Buques ───────────────────────────────────────────────────────────────────

async function apiGetBuques() {
  if (!_apiOnline) return null;
  try { return await apiGet('/buques'); } catch { return null; }
}

async function apiCreateBuque(data) {
  return apiPost('/buques', data);
}

async function apiUpdateBuque(id, data) {
  return apiPut(`/buques/${id}`, data);
}

// Solo ADMIN (@PreAuthorize en BuqueController); con SUPERVISOR devuelve 403.
async function apiDeleteBuque(id) {
  return apiDelete(`/buques/${id}`);
}

async function apiUpdateManos(buqueId, jornada, palas, gruas) {
  if (!_apiOnline) return null;
  try { return await apiPut(`/buques/${buqueId}/manos/${jornada}`, { palas, gruas }); } catch { return null; }
}

// ─── Seguimiento por jornada ─────────────────────────────────────────────────

// Estado completo de la descarga: avance por jornadas CERRADAS, ritmo real, jornada
// activa con el desglose de su objetivo, y las dos fechas de fin con su desviación.
// No hay medición en vivo: durante el turno el backend solo puede dar objetivo.
async function apiGetSeguimiento(buqueId) {
  if (!_apiOnline) return null;
  try { return await apiGet(`/buques/${buqueId}/seguimiento`); } catch { return null; }
}

async function apiGetJornadas(buqueId) {
  if (!_apiOnline) return null;
  try { return await apiGet(`/buques/${buqueId}/jornadas`); } catch { return null; }
}

// Cierra la jornada con las toneladas contadas a mano. Sin `franja` cierra la que esté
// en curso. Es la ÚNICA entrada de datos reales del módulo.
async function apiCerrarJornada(buqueId, realT, extra = {}) {
  return apiPost(`/buques/${buqueId}/jornadas/cierre`, { realT, ...extra });
}

// Declara las manos de UNA jornada concreta (no de la plantilla del buque). La marca
// como fijada: a partir de ahí, cambiar el plan por franja ya no la sobrescribe.
async function apiFijarManosJornada(buqueId, franja, palas, gruas, fecha = null) {
  return apiPut(`/buques/${buqueId}/jornadas/manos`, { franja, palas, gruas, fecha });
}

// ─── Maquinaria ───────────────────────────────────────────────────────────────

async function apiGetMaquinaria() {
  if (!_apiOnline) return null;
  try { return await apiGet('/maquinaria'); } catch { return null; }
}

// Puente entre el catálogo estático de la UI (ids tipo 'PG-25') y la BD:
// `maquinaria.codigo` es único, así que sirve de clave para resolver el id real.
// Sin esto no se pueden crear intervenciones, que exigen `maquinariaId`.
let MAQ_DB_INDEX = {};

function maqDbId(codigo) {
  return MAQ_DB_INDEX[codigo] ?? null;
}

// ─── Intervenciones ──────────────────────────────────────────────────────────

async function apiCreateIntervencion(data) {
  return apiPost('/intervenciones', data);
}

async function apiGetIntervenciones(maquinariaId) {
  const qs = maquinariaId ? `?maquinariaId=${maquinariaId}` : '';
  return apiGet(`/intervenciones${qs}`);
}

// ─── Inspecciones / Daños ────────────────────────────────────────────────────

async function apiCreateInspeccion(data) {
  return apiPost('/inspecciones', data);
}

async function apiAddZona(inspeccionId, data) {
  return apiPost(`/inspecciones/${inspeccionId}/zonas`, data);
}

async function apiResolverZona(zonaId, data) {
  return apiPost(`/inspecciones/zonas/${zonaId}/resolver`, data);
}

async function apiGetInspecciones(buqueId) {
  const qs = buqueId ? `?buqueId=${buqueId}` : '';
  return apiGet(`/inspecciones${qs}`);
}

// ─── Almacenes & Campas ──────────────────────────────────────────────────────

// Últimos almacenes/campas servidos por la API, para los selectores del alta de stock.
let ALMACENES_DB = [];
let CAMPAS_DB    = [];

async function apiGetAlmacenes() {
  if (!_apiOnline) return null;
  try { return await apiGet('/almacenes'); } catch { return null; }
}

async function apiGetCampas() {
  if (!_apiOnline) return null;
  try { return await apiGet('/campas'); } catch { return null; }
}

// Alta/actualización de una línea de stock. El material se manda por nombre
// (`material`), que el backend busca o crea en el catálogo de materiales.
async function apiSaveAlmacenStock(almacenId, data) {
  return apiPost(`/almacenes/${almacenId}/stock`, data);
}

async function apiSaveCampaStock(campaId, data) {
  return apiPost(`/campas/${campaId}/stock`, data);
}

// ─── Materiales ───────────────────────────────────────────────────────────────

// Catálogo de materiales, cacheado: alimenta los datalist de los formularios de stock.
let MATERIALES_DB = [];

async function apiGetMateriales() {
  if (!_apiOnline) return [];
  try {
    MATERIALES_DB = await apiGet('/materiales');
    return MATERIALES_DB;
  } catch {
    return [];
  }
}

// ─── Operaciones (agregados del dashboard) ───────────────────────────────────

// Salidas de material por camión, por franja. Suben en cuanto se registra la salida
// de un camión que pesa más al salir que al entrar.
async function apiGetSalidas(fecha = null) {
  if (!_apiOnline) return null;
  try { return await apiGet('/operaciones/salidas' + (fecha ? `?fecha=${fecha}` : '')); }
  catch { return null; }
}

// Material que queda en muelle = descargado por los buques − retirado por los camiones.
async function apiGetMuelle() {
  if (!_apiOnline) return null;
  try { return await apiGet('/operaciones/muelle'); } catch { return null; }
}

// ─── Estancias ────────────────────────────────────────────────────────────────

async function apiGetEstancias(todas = false) {
  const qs = todas ? '?todas=true' : '';
  return apiFetch(`/estancias${qs}`);
}

async function apiCreateEstancia(data) {
  return apiPost('/estancias', data);
}

async function apiPatch(path, data) {
  return apiFetch(path, { method: 'PATCH', body: JSON.stringify(data) });
}

async function apiUpdateEstancia(id, data) {
  return apiPatch(`/estancias/${id}`, data);
}

// ─── Alarmas ──────────────────────────────────────────────────────────────────

async function apiGetAlarmas(incluirResueltas = false) {
  const qs = incluirResueltas ? '?resuelta=true' : '';
  return apiFetch(`/alarmas${qs}`);
}

async function apiGetAlarmasResumen() {
  return apiFetch('/alarmas/resumen');
}

async function apiAckAlarma(id) {
  return apiPatch(`/alarmas/${id}/reconocer`, {});
}

async function apiResolverAlarma(id) {
  return apiPatch(`/alarmas/${id}/resolver`, {});
}

// ─── Boot ─────────────────────────────────────────────────────────────────────

async function apiProbe() {
  try {
    await fetch(`${API_BASE}/health`, { signal: AbortSignal.timeout(2000) });
    _apiOnline = true;
  } catch {
    _apiOnline = false;
  }
  return _apiOnline;
}

async function apiInit() {
  const online = await apiProbe();
  if (!online) {
    console.info('[API] Backend no disponible — modo offline (datos estáticos)');
    hideLoginOverlay();
    return false;
  }
  const user = await apiCheckAuth();
  if (!user) {
    showLoginOverlay();
    return false;
  }
  hideLoginOverlay();
  updateUserBadge(user);
  // Ya autenticado (token guardado): carga los datos también al recargar la página,
  // no solo tras un login manual, para que las gráficas salgan de la BD.
  await apiLoadAll();
  return true;
}

// ─── Login overlay DOM helpers ────────────────────────────────────────────────

function showLoginOverlay() {
  const el = document.getElementById('loginOverlay');
  if (el) el.style.display = 'flex';
}

function hideLoginOverlay() {
  const el = document.getElementById('loginOverlay');
  if (el) el.style.display = 'none';
}

function updateUserBadge(user) {
  const el = document.getElementById('userBadge');
  if (!el || !user) return;
  el.textContent = user.nombre;
  el.title = `${user.email} · ${user.rol}`;
  el.style.display = '';
}

async function loginSubmit() {
  const email = document.getElementById('loginEmail')?.value?.trim();
  const pass  = document.getElementById('loginPass')?.value;
  const errEl = document.getElementById('loginError');
  if (!email || !pass) { if (errEl) errEl.textContent = 'Introduce email y contraseña'; return; }
  if (errEl) errEl.textContent = '';
  try {
    const data = await apiLogin(email, pass);
    hideLoginOverlay();
    updateUserBadge(data.user);
    await apiLoadAll();
  } catch (e) {
    if (errEl) errEl.textContent = e.message || 'Error al iniciar sesión';
  }
}

function logoutAction() {
  apiLogout();
  showLoginOverlay();
  const el = document.getElementById('userBadge');
  if (el) el.style.display = 'none';
}

// ─── Load all data on login ───────────────────────────────────────────────────

async function apiLoadAll() {
  if (!_apiOnline) return;
  try {
    const [buques, maquinaria, almacenes, campas] = await Promise.all([
      apiGetBuques(), apiGetMaquinaria(), apiGetAlmacenes(), apiGetCampas()
    ]);

    // Índice codigo → id: lo consumen los formularios que necesitan `maquinariaId`.
    if (maquinaria) {
      MAQ_DB_INDEX = {};
      maquinaria.forEach(m => { if (m.codigo) MAQ_DB_INDEX[m.codigo] = m.id; });
    }

    // Cacheados para poder rellenar los selectores del formulario de stock.
    if (almacenes) ALMACENES_DB = almacenes;
    if (campas)    CAMPAS_DB    = campas;

    if (buques) {
      // Deduplicación contra el demo estático: solo puede decidir cuando AMBOS lados
      // tienen IMO. Hoy ningún objeto de BUQUES_STATIC lo lleva (son buques de demo
      // sin IMO real), así que no descarta nada — pero sin el guardián la comparación
      // era `undefined === b.imo`, siempre falsa, y parecía funcionar sin hacerlo.
      BUQUES_MANUAL = buques
        .filter(b => !(b.imo && BUQUES_STATIC.some(s => s.imo && s.imo === b.imo)))
        .map(b => ({
          id: `db-${b.id}`,
          _dbId: b.id,
          n: b.nombre, imo: b.imo,
          cargo: b.tipoCarga, totalTon: b.totalTon,
          status: b.estado?.toLowerCase() || 'operativo',
          jornadasDiarias: b.jornadasDiarias, berth: b.muelle,
          manos: (b.manos || []).reduce((acc, m) => {
            const count = m.cantidad;
            const tipo  = m.tipo === 'PALA' ? 'pala' : 'grua';
            for (let i = 0; i < count; i++) acc.push(tipo);
            return acc;
          }, [])
        }));
    }

    if (almacenes && typeof renderAlmacenes === 'function') renderAlmacenes(almacenes);
    if (campas    && typeof renderCampas    === 'function') renderCampas(campas);

    // Catálogo de materiales + selectores del formulario de stock.
    await apiGetMateriales();
    if (typeof stockBuildSelects === 'function') stockBuildSelects();

    // Selector de buque del formulario de daños (una inspección exige buqueId).
    if (typeof danosBuildBuqueSelect === 'function') danosBuildBuqueSelect();

    if (typeof renderAllBuques === 'function') renderAllBuques();

    // Gráfica de jornadas y fin previsto, desde /api/buques/{id}/seguimiento.
    if (typeof buildRendimientoLive === 'function') await buildRendimientoLive();

    // Salidas de báscula y material en muelle, desde /api/operaciones.
    if (typeof refrescarOperaciones === 'function') await refrescarOperaciones();

    startLivePolling();
  } catch (e) {
    console.warn('[API] apiLoadAll error:', e.message);
  }
}

// ─── Refresco manual (botón) y sondeo "En vivo" ───────────────────────────────

let _livePoll = null;
const LIVE_POLL_MS = 30000; // el sondeo "En vivo" recarga los datos cada 30 s

/** Handler del botón Refrescar: recarga todos los datos de la API. */
function dashboardRefresh() {
  if (_apiOnline) apiLoadAll();
}

/** Arranca (una sola vez) el sondeo periódico que mantiene las gráficas al día. */
function startLivePolling() {
  if (_livePoll || !_apiOnline) return;
  _livePoll = setInterval(() => { if (_apiOnline) apiLoadAll(); }, LIVE_POLL_MS);
}

// ─── Init on DOMContentLoaded ─────────────────────────────────────────────────

document.addEventListener('DOMContentLoaded', () => {
  apiInit();
});
