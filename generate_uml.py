import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
import matplotlib.patches as mpatches
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch
import matplotlib.patheffects as pe

fig, ax = plt.subplots(1, 1, figsize=(22, 16))
ax.set_xlim(0, 22)
ax.set_ylim(0, 16)
ax.axis('off')
fig.patch.set_facecolor('#F8F7F3')
ax.set_facecolor('#F8F7F3')

# ── Colors ────────────────────────────────────────────────────────────────────
C_HEADER   = '#1A1916'
C_BLUE     = '#2563EB'
C_GREEN    = '#16A34A'
C_VIOLET   = '#7C3AED'
C_AMBER    = '#D97706'
C_RED      = '#DC2626'
C_SURFACE  = '#FFFFFF'
C_BORDER   = '#E5E3DC'
C_TEXT     = '#1A1916'
C_TEXT2    = '#6B6860'
C_BLUEBG   = '#EFF6FF'
C_GREENBG  = '#F0FDF4'
C_VIOLETBG = '#F5F3FF'
C_AMBERBG  = '#FFFBEB'
C_REDBG    = '#FEF2F2'

def box(ax, x, y, w, h, label, sublabel='', color=C_BLUE, bg=C_BLUEBG, fontsize=9, bold=True):
    rect = FancyBboxPatch((x, y), w, h,
                          boxstyle="round,pad=0.05",
                          linewidth=1.5, edgecolor=color,
                          facecolor=bg, zorder=3)
    ax.add_patch(rect)
    # top color bar
    bar = FancyBboxPatch((x, y+h-0.18), w, 0.18,
                         boxstyle="round,pad=0.02",
                         linewidth=0, edgecolor=color,
                         facecolor=color, zorder=4)
    ax.add_patch(bar)
    weight = 'bold' if bold else 'normal'
    ax.text(x + w/2, y + h - 0.09, label,
            ha='center', va='center', fontsize=fontsize,
            color='white', fontweight='bold', zorder=5)
    if sublabel:
        ax.text(x + w/2, y + h/2 - 0.1, sublabel,
                ha='center', va='center', fontsize=7,
                color=C_TEXT2, zorder=5, style='italic')

def small_box(ax, x, y, w, h, text, color=C_TEXT, bg=C_SURFACE, border=C_BORDER, fontsize=7.5):
    rect = FancyBboxPatch((x, y), w, h,
                          boxstyle="round,pad=0.04",
                          linewidth=1, edgecolor=border,
                          facecolor=bg, zorder=4)
    ax.add_patch(rect)
    ax.text(x + w/2, y + h/2, text,
            ha='center', va='center', fontsize=fontsize,
            color=color, zorder=5, wrap=True)

def arrow(ax, x1, y1, x2, y2, color=C_BORDER, lw=1.5, label='', style='->'):
    ax.annotate('', xy=(x2, y2), xytext=(x1, y1),
                arrowprops=dict(arrowstyle=style, color=color, lw=lw),
                zorder=6)
    if label:
        mx, my = (x1+x2)/2, (y1+y2)/2
        ax.text(mx, my+0.07, label, ha='center', va='bottom',
                fontsize=6.5, color=color, zorder=7,
                bbox=dict(boxstyle='round,pad=0.1', fc='white', ec='none', alpha=0.8))

def section_label(ax, x, y, text, color=C_TEXT):
    ax.text(x, y, text, ha='left', va='bottom', fontsize=8,
            color=color, fontweight='bold', style='italic')

# ══════════════════════════════════════════════════════════════════════════════
# TITLE
# ══════════════════════════════════════════════════════════════════════════════
ax.text(11, 15.6, 'ntech · Terminal SmartPort — Diagrama de Componentes UML',
        ha='center', va='center', fontsize=14, fontweight='bold', color=C_HEADER)
ax.text(11, 15.25, 'Arquitectura del sistema (Frontend · Backend Flask · Backend Node/Express · Base de datos)',
        ha='center', va='center', fontsize=9, color=C_TEXT2)

# ══════════════════════════════════════════════════════════════════════════════
# ZONE BACKGROUNDS
# ══════════════════════════════════════════════════════════════════════════════
# Frontend zone
rect_fe = FancyBboxPatch((0.3, 7.2), 8.2, 7.5, boxstyle="round,pad=0.1",
                         linewidth=2, edgecolor='#93C5FD', facecolor='#EFF6FF', alpha=0.4, zorder=1)
ax.add_patch(rect_fe)
ax.text(0.6, 14.6, '<<Frontend>>  HTML / CSS / JavaScript', fontsize=8, color=C_BLUE,
        fontweight='bold', zorder=2)

# Flask backend zone
rect_flask = FancyBboxPatch((9.0, 9.5), 5.2, 5.1, boxstyle="round,pad=0.1",
                            linewidth=2, edgecolor='#86EFAC', facecolor='#F0FDF4', alpha=0.4, zorder=1)
ax.add_patch(rect_flask)
ax.text(9.2, 14.5, '<<Backend Flask>>  Python · Puerto 5000', fontsize=8, color=C_GREEN,
        fontweight='bold', zorder=2)

# Node backend zone
rect_node = FancyBboxPatch((9.0, 3.8), 5.2, 5.3, boxstyle="round,pad=0.1",
                           linewidth=2, edgecolor='#C4B5FD', facecolor='#F5F3FF', alpha=0.4, zorder=1)
ax.add_patch(rect_node)
ax.text(9.2, 9.0, '<<Backend Node.js>>  Express · Puerto 4000', fontsize=8, color=C_VIOLET,
        fontweight='bold', zorder=2)

# DB zone
rect_db = FancyBboxPatch((15.0, 3.8), 6.5, 5.2, boxstyle="round,pad=0.1",
                         linewidth=2, edgecolor='#FCD34D', facecolor='#FFFBEB', alpha=0.4, zorder=1)
ax.add_patch(rect_db)
ax.text(15.2, 8.9, '<<Persistencia>>  SQLite / Prisma ORM', fontsize=8, color=C_AMBER,
        fontweight='bold', zorder=2)

# External zone
rect_ext = FancyBboxPatch((15.0, 9.5), 6.5, 5.1, boxstyle="round,pad=0.1",
                          linewidth=2, edgecolor='#FCA5A5', facecolor='#FEF2F2', alpha=0.4, zorder=1)
ax.add_patch(rect_ext)
ax.text(15.2, 14.5, '<<Externo>>  Web Scraping', fontsize=8, color=C_RED,
        fontweight='bold', zorder=2)

# ══════════════════════════════════════════════════════════════════════════════
# SIDEBAR (Frontend)
# ══════════════════════════════════════════════════════════════════════════════
box(ax, 0.5, 12.2, 2.4, 2.2, 'Sidebar', 'Navegación', color=C_BLUE, bg='#DBEAFE', fontsize=8)
tabs = ['Mapa', 'Dashboard', 'Dispositivos', 'Maquinaria',
        'Estancias', 'Campas', 'Almacenes', 'Alarmas', 'Mantenimiento', 'Control daños']
for i, t in enumerate(tabs):
    col = i % 2
    row = i // 2
    small_box(ax, 0.55 + col*1.2, 11.75 - row*0.5, 1.1, 0.38, t,
              fontsize=6.5, border=C_BLUE, bg='#EFF6FF')

# ══════════════════════════════════════════════════════════════════════════════
# PAGES (Frontend)
# ══════════════════════════════════════════════════════════════════════════════
box(ax, 3.2, 12.2, 5.0, 2.2, 'Pages (Vistas)', 'SPA sin router — show/hide divs', color=C_BLUE, bg='#DBEAFE', fontsize=8)
pages = [
    ('page-estancias', 'KPIs · tabla camiones · form registro'),
    ('page-campas',    'Grid campas · detalle · timeline'),
    ('page-almacenes', 'Cards almacén · gráfica stock'),
    ('page-mapa',      'Leaflet.js · capas · edición'),
    ('page-ops',       'Dashboard operaciones'),
    ('page-dispositivos', 'Dispositivos IoT'),
    ('page-maquinaria',   'Estado maquinaria · alertas'),
    ('page-alarmas',      'Lista alarmas · badges'),
    ('page-maint',        'Órdenes mantenimiento'),
    ('page-danos',        'Inspecciones · zonas daño'),
]
for i, (pid, desc) in enumerate(pages):
    col = i % 2
    row = i // 2
    small_box(ax, 3.25 + col*2.45, 11.75 - row*0.5, 2.35, 0.38,
              f'{pid}', fontsize=6, border=C_BLUE, bg='#EFF6FF')

# ══════════════════════════════════════════════════════════════════════════════
# TOPBAR
# ══════════════════════════════════════════════════════════════════════════════
box(ax, 0.5, 9.8, 7.7, 1.0, 'TopBar', 'Título · Live pill · botones acción · user badge', color='#0EA5E9', bg='#E0F2FE', fontsize=8)

# ══════════════════════════════════════════════════════════════════════════════
# API.JS (Frontend)
# ══════════════════════════════════════════════════════════════════════════════
box(ax, 0.5, 7.4, 7.7, 2.0, 'api.js  (HTTP Client)', '', color=C_VIOLET, bg='#EDE9FE', fontsize=8)
api_items = [
    'apiFetch() — JWT Bearer token',
    'apiLogin() / apiLogout() / apiCheckAuth()',
    'apiGetBuques() / apiCreateBuque()',
    'apiGetMaquinaria() / apiUpdateManos()',
    'apiGetAlmacenes() / apiGetCampas()',
    'apiCreateIntervencion() / apiGetIntervenciones()',
    'apiCreateInspeccion() / apiAddZona()',
    'apiProbe() — health check / offline fallback',
]
for i, item in enumerate(api_items):
    small_box(ax, 0.6, 9.2 - i*0.22, 7.5, 0.18, item, fontsize=6, border='#C4B5FD', bg='#F5F3FF')

# ══════════════════════════════════════════════════════════════════════════════
# FLASK BACKEND
# ══════════════════════════════════════════════════════════════════════════════
box(ax, 9.2, 13.0, 4.8, 1.2, 'app.py  (Flask)', 'Servidor estático + API REST', color=C_GREEN, bg='#DCFCE7', fontsize=8)
flask_routes = [
    'GET  /api/buques',
    'POST /api/buques   (scraping → DB)',
    'GET  /api/buques/<imo>',
    'DELETE /api/buques/<imo>',
    'POST /api/buques/<imo>/refresh',
]
for i, r in enumerate(flask_routes):
    small_box(ax, 9.3, 12.55 - i*0.32, 4.6, 0.28, r, fontsize=6.5, border='#86EFAC', bg='#F0FDF4')

# ══════════════════════════════════════════════════════════════════════════════
# SCRAPING.PY
# ══════════════════════════════════════════════════════════════════════════════
box(ax, 9.2, 9.7, 4.8, 1.4, 'scraping.py', 'cloudscraper · BeautifulSoup', color=C_GREEN, bg='#DCFCE7', fontsize=8)
scrape_items = [
    'scrape_vessel(imo) — extrae datos AIS',
    'screenshot_vessel_map(imo)',
    'init_db() / save_vessel() / get_vessel()',
    'delete_vessel() / get_all_vessels()',
]
for i, s in enumerate(scrape_items):
    small_box(ax, 9.3, 10.85 - i*0.28, 4.6, 0.24, s, fontsize=6.5, border='#86EFAC', bg='#F0FDF4')

# ══════════════════════════════════════════════════════════════════════════════
# NODE/EXPRESS BACKEND
# ══════════════════════════════════════════════════════════════════════════════
box(ax, 9.2, 8.0, 4.8, 0.85, 'server/  (Node.js + Express)', 'JWT Auth · API REST · Puerto 4000', color=C_VIOLET, bg='#EDE9FE', fontsize=8)
node_routes = [
    'POST /api/auth/login   · GET /api/auth/me',
    'GET/POST/PUT /api/buques · /api/buques/:id/manos/:j',
    'GET/POST /api/maquinaria · /api/intervenciones',
    'GET/POST /api/inspecciones · /zonas · /resolver',
    'GET /api/almacenes · /api/campas · /api/health',
]
for i, r in enumerate(node_routes):
    small_box(ax, 9.3, 7.65 - i*0.3, 4.6, 0.26, r, fontsize=6.2, border='#C4B5FD', bg='#F5F3FF')

# Prisma ORM label
box(ax, 9.2, 4.0, 4.8, 0.85, 'Prisma ORM', 'Schema · Migrations · Client', color=C_VIOLET, bg='#EDE9FE', fontsize=8)
small_box(ax, 9.3, 4.1, 4.6, 0.65, 'Modelos: Buque · Maquinaria · Intervencion\nInspeccion · Zona · Almacen · Campa · User', fontsize=6.5, border='#C4B5FD', bg='#F5F3FF')

# ══════════════════════════════════════════════════════════════════════════════
# DB
# ══════════════════════════════════════════════════════════════════════════════
box(ax, 15.2, 7.8, 5.8, 1.2, 'puerto_tfg.db  (SQLite)', 'Base de datos local', color=C_AMBER, bg='#FEF9C3', fontsize=8)
db_tables = [
    'buques  (imo PK · nombre · tipo · bandera · mmsi',
    '         gt · dwt · loa · beam · year_built · estado',
    '         lat · lon · calado · destino · eta · foto_url)',
    'users   (id · email · password_hash · role)',
    'maquinaria · intervencion · inspeccion · zona',
    'almacen · campa',
]
for i, t in enumerate(db_tables):
    small_box(ax, 15.3, 7.42 - i*0.25, 5.6, 0.22, t, fontsize=6, border='#FCD34D', bg='#FFFBEB')

# ══════════════════════════════════════════════════════════════════════════════
# EXTERNAL (VesselFinder)
# ══════════════════════════════════════════════════════════════════════════════
box(ax, 15.2, 13.0, 5.8, 1.2, 'VesselFinder.com', 'Fuente AIS externa (scraping)', color=C_RED, bg='#FEE2E2', fontsize=8)
small_box(ax, 15.3, 12.0, 5.6, 0.85, 'Datos AIS en tiempo real:\nPosición GPS · Velocidad · Rumbo\nDestino · ETA · Foto buque · Mapa', fontsize=7, border='#FCA5A5', bg='#FEF2F2')

# docker-compose label
box(ax, 15.2, 10.2, 5.8, 1.4, 'docker-compose.yml', 'Orquestación de servicios', color=C_RED, bg='#FEE2E2', fontsize=8)
small_box(ax, 15.3, 10.3, 5.6, 1.1, 'services:\n  flask-app  (Python · puerto 5000)\n  node-server  (Node.js · puerto 4000)\n  volumes: sqlite db mount', fontsize=7, border='#FCA5A5', bg='#FEF2F2')

# ══════════════════════════════════════════════════════════════════════════════
# ARROWS
# ══════════════════════════════════════════════════════════════════════════════
# Sidebar → Pages (tab switch)
arrow(ax, 2.9, 12.9, 3.2, 12.9, color=C_BLUE, lw=1.5, label='switchTab()')

# Pages → TopBar
arrow(ax, 4.35, 12.2, 4.35, 10.8, color='#0EA5E9', lw=1.2, label='actualiza título')

# api.js → Node backend
arrow(ax, 8.2, 8.4, 9.2, 8.4, color=C_VIOLET, lw=2, label='fetch :4000/api')

# api.js → Flask backend
arrow(ax, 8.2, 9.3, 9.2, 13.3, color=C_GREEN, lw=1.5, label='fetch :5000/api/buques')

# Flask → scraping
arrow(ax, 11.6, 9.7, 11.6, 10.0, color=C_GREEN, lw=1.5, label='llama')

# scraping → VesselFinder
arrow(ax, 14.0, 11.0, 15.2, 13.2, color=C_RED, lw=1.5, label='HTTP cloudscraper')

# scraping → SQLite
arrow(ax, 14.0, 10.2, 15.2, 8.4, color=C_AMBER, lw=1.5, label='sqlite3')

# Node → Prisma
arrow(ax, 11.6, 4.85, 11.6, 5.1, color=C_VIOLET, lw=1.5, label='')
ax.annotate('', xy=(11.6, 4.85), xytext=(11.6, 5.1),
            arrowprops=dict(arrowstyle='->', color=C_VIOLET, lw=1.5), zorder=6)

# Prisma → SQLite
arrow(ax, 14.0, 4.42, 15.2, 8.0, color=C_AMBER, lw=1.8, label='Prisma Client')

# Pages → api.js
arrow(ax, 4.35, 7.4, 4.35, 7.2, color=C_VIOLET, lw=1.2)

# ══════════════════════════════════════════════════════════════════════════════
# LEGEND
# ══════════════════════════════════════════════════════════════════════════════
leg_items = [
    (C_BLUE,   '#DBEAFE', 'Frontend (HTML/CSS/JS)'),
    (C_GREEN,  '#DCFCE7', 'Backend Flask (Python)'),
    (C_VIOLET, '#EDE9FE', 'Backend Node.js (Express)'),
    (C_AMBER,  '#FEF9C3', 'Persistencia (SQLite)'),
    (C_RED,    '#FEE2E2', 'Externo / Infraestructura'),
]
ax.text(0.5, 3.5, 'Leyenda:', fontsize=8, fontweight='bold', color=C_HEADER)
for i, (ec, fc, lbl) in enumerate(leg_items):
    rx = 0.5 + i * 4.2
    r = FancyBboxPatch((rx, 2.8), 0.45, 0.32, boxstyle="round,pad=0.03",
                       linewidth=1.5, edgecolor=ec, facecolor=fc, zorder=3)
    ax.add_patch(r)
    ax.text(rx + 0.55, 2.96, lbl, va='center', fontsize=7.5, color=C_TEXT)

# note
ax.text(11, 2.2, '* Modo offline: api.js detecta si el backend Node está disponible (apiProbe) y usa datos estáticos en memoria si no responde.',
        ha='center', fontsize=7, color=C_TEXT2, style='italic')
ax.text(11, 1.85, '* Flask sirve también los archivos estáticos (HTML, CSS, JS) desde el mismo proceso Python.',
        ha='center', fontsize=7, color=C_TEXT2, style='italic')

plt.tight_layout(pad=0.3)
plt.savefig('uml_smartport.png', dpi=150, bbox_inches='tight',
            facecolor=fig.get_facecolor())
print('Guardado: uml_smartport.png')
