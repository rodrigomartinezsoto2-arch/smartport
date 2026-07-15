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

async function apiUpdateManos(buqueId, jornada, palas, gruas) {
  if (!_apiOnline) return null;
  try { return await apiPut(`/buques/${buqueId}/manos/${jornada}`, { palas, gruas }); } catch { return null; }
}

// ─── Maquinaria ───────────────────────────────────────────────────────────────

async function apiGetMaquinaria() {
  if (!_apiOnline) return null;
  try { return await apiGet('/maquinaria'); } catch { return null; }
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

async function apiGetAlmacenes() {
  if (!_apiOnline) return null;
  try { return await apiGet('/almacenes'); } catch { return null; }
}

async function apiGetCampas() {
  if (!_apiOnline) return null;
  try { return await apiGet('/campas'); } catch { return null; }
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

// ─── Buques: resumen (objetivo vs real por jornada) ───────────────────────────

async function apiGetResumen(buqueId) {
  return apiFetch(`/buques/${buqueId}/resumen`);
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

    if (buques) {
      BUQUES_MANUAL = buques
        .filter(b => !BUQUES_STATIC.some(s => s.imo === b.imo))
        .map(b => ({
          id: `db-${b.id}`,
          _dbId: b.id,
          n: b.nombre, imo: b.imo, flag: b.bandera,
          len: b.eslora, beam: b.manga, draft: b.calado,
          cargo: b.tipoCarga, status: b.estado?.toLowerCase() || 'operativo',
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

    if (typeof renderBuques === 'function') renderBuques();

    // Gráfica "T/jornada por buque" con datos reales de /api/buques/{id}/resumen.
    if (typeof buildRendimientoLive === 'function') await buildRendimientoLive();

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
