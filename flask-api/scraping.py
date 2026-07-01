import cloudscraper
from bs4 import BeautifulSoup
import sqlite3
import json
import re
import os
import requests as req_lib
from datetime import datetime

DB_PATH = 'puerto_tfg.db'
IMG_DIR  = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'static', 'img')

HEADERS = {
    'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36',
    'Accept': 'text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8',
    'Accept-Language': 'es-ES,es;q=0.9,en;q=0.8',
    'Accept-Encoding': 'gzip, deflate, br',
    'Connection': 'keep-alive',
    'Sec-Fetch-Dest': 'document',
    'Sec-Fetch-Mode': 'navigate',
    'Sec-Fetch-Site': 'none',
    'Cache-Control': 'max-age=0',
}

# ── Database ──────────────────────────────────────────────────────────────────

def init_db():
    conn = sqlite3.connect(DB_PATH)
    conn.execute('''CREATE TABLE IF NOT EXISTS buques (
        imo          TEXT PRIMARY KEY,
        nombre       TEXT,
        tipo         TEXT,
        bandera      TEXT,
        bandera_iso  TEXT,
        mmsi         TEXT,
        indicativo   TEXT,
        gt           TEXT,
        dwt          TEXT,
        loa          TEXT,
        beam         TEXT,
        year_built   TEXT,
        estado       TEXT,
        velocidad    TEXT,
        rumbo        TEXT,
        lat          TEXT,
        lon          TEXT,
        calado       TEXT,
        destino      TEXT,
        eta          TEXT,
        foto_url     TEXT,
        map_img      TEXT,
        raw_specs    TEXT,
        updated_at   TEXT,
        added_at     TEXT
    )''')
    # Add map_img column to existing databases without it
    try:
        conn.execute('ALTER TABLE buques ADD COLUMN map_img TEXT')
    except Exception:
        pass
    conn.commit()
    conn.close()

def save_vessel(data):
    conn = sqlite3.connect(DB_PATH)
    fields = [
        'imo','nombre','tipo','bandera','bandera_iso','mmsi','indicativo',
        'gt','dwt','loa','beam','year_built','estado','velocidad','rumbo',
        'lat','lon','calado','destino','eta','foto_url','map_img','raw_specs',
        'updated_at','added_at',
    ]
    vals = [data.get(f, '') or '' for f in fields]
    cols  = ','.join(fields)
    ph    = ','.join(['?'] * len(fields))
    upd   = ','.join(f'{f}=excluded.{f}' for f in fields if f not in ('imo', 'added_at'))
    conn.execute(
        f'INSERT INTO buques ({cols}) VALUES ({ph}) ON CONFLICT(imo) DO UPDATE SET {upd}',
        vals,
    )
    conn.commit()
    conn.close()
    return data

def get_all_vessels():
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    rows = conn.execute('SELECT * FROM buques ORDER BY added_at DESC').fetchall()
    conn.close()
    return [dict(r) for r in rows]

def get_vessel(imo):
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    row = conn.execute('SELECT * FROM buques WHERE imo = ?', (str(imo),)).fetchone()
    conn.close()
    return dict(row) if row else None

def delete_vessel(imo):
    conn = sqlite3.connect(DB_PATH)
    conn.execute('DELETE FROM buques WHERE imo = ?', (str(imo),))
    conn.commit()
    conn.close()

# ── Scraper ───────────────────────────────────────────────────────────────────

def _extract_specs(soup):
    """Pull all key-value pairs from tables, dl/dt/dd and labelled divs."""
    specs = {}

    # Tables
    for row in soup.find_all('tr'):
        cells = row.find_all(['td', 'th'])
        if len(cells) >= 2:
            key = cells[0].get_text(' ', strip=True).rstrip(':').lower().strip()
            val = cells[1].get_text(' ', strip=True)
            if key and val and len(key) < 50:
                specs[key] = val

    # Definition lists
    for dl in soup.find_all('dl'):
        for dt, dd in zip(dl.find_all('dt'), dl.find_all('dd')):
            key = dt.get_text(' ', strip=True).rstrip(':').lower().strip()
            val = dd.get_text(' ', strip=True)
            if key:
                specs[key] = val

    # Divs with two-part text (label|value)
    for div in soup.find_all('div', class_=re.compile(r'param|spec|row|info|ppe', re.I)):
        parts = [p.strip() for p in div.get_text('|', strip=True).split('|') if p.strip()]
        if len(parts) == 2 and len(parts[0]) < 35:
            specs[parts[0].rstrip(':').lower()] = parts[1]

    return specs

_KEY_MAP = {
    'vessel type': 'tipo', 'type': 'tipo', 'ship type': 'tipo', 'class': 'tipo',
    'flag': 'bandera', 'flag state': 'bandera', 'country': 'bandera',
    'mmsi': 'mmsi',
    'call sign': 'indicativo', 'callsign': 'indicativo', 'itu': 'indicativo',
    'gross tonnage': 'gt', 'gt': 'gt', 'grt': 'gt',
    'summer dwt': 'dwt', 'deadweight': 'dwt', 'dwt': 'dwt',
    'length overall': 'loa', 'loa': 'loa', 'length': 'loa',
    'beam': 'beam', 'breadth': 'beam', 'width': 'beam',
    'year of build': 'year_built', 'year built': 'year_built', 'built': 'year_built',
    'status': 'estado', 'nav status': 'estado',
    'speed': 'velocidad', 'speed over ground': 'velocidad',
    'course': 'rumbo', 'heading': 'rumbo',
    'current draught': 'calado', 'draught': 'calado',
    'destination': 'destino',
    'eta': 'eta', 'estimated time of arrival': 'eta',
    'latitude': 'lat', 'longitude': 'lon',
}

def _map_specs(raw):
    result = {}
    for raw_key, val in raw.items():
        for pattern, field in _KEY_MAP.items():
            if pattern in raw_key and field not in result:
                result[field] = val
                break
    return result

def _abs_url(src):
    if src.startswith('//'):
        return 'https:' + src
    if src.startswith('/'):
        return 'https://www.vesselfinder.com' + src
    return src

def scrape_vessel(imo):
    """Scrape vessel details from VesselFinder. Returns dict with vessel data or {'error': ...}."""
    scraper = cloudscraper.create_scraper(
        browser={'browser': 'chrome', 'platform': 'windows', 'mobile': False}
    )
    url = f'https://www.vesselfinder.com/vessels/details/{imo}'

    try:
        resp = scraper.get(url, headers=HEADERS, timeout=25)
        if resp.status_code == 404:
            return {'error': f'Buque IMO {imo} no encontrado en VesselFinder', 'imo': str(imo)}
        resp.raise_for_status()
    except Exception as e:
        return {'error': f'Error de conexión: {e}', 'imo': str(imo)}

    soup = BeautifulSoup(resp.text, 'html.parser')
    data = {'imo': str(imo)}

    # 1. og:title / og:description for name
    og_title = soup.find('meta', property='og:title')
    if og_title and og_title.get('content'):
        txt = re.sub(r'\s*[-|]?\s*VesselFinder.*', '', og_title['content'], flags=re.I)
        txt = re.sub(r'\s*IMO\s*\d+', '', txt, flags=re.I).strip()
        if txt:
            data['nombre'] = txt

    # 3. JSON-LD (backup for name)
    for script in soup.find_all('script', type='application/ld+json'):
        try:
            ld = json.loads(script.string or '{}')
            if isinstance(ld, dict) and 'name' in ld:
                data.setdefault('nombre', ld['name'])
        except Exception:
            pass

    # 4. Vessel name from HTML selectors (last resort)
    if not data.get('nombre'):
        for sel in ['h1', '.vessel-title', '.ppe-title', 'h2']:
            el = soup.select_one(sel)
            if el:
                txt = el.get_text(' ', strip=True)
                txt = re.sub(r'\s*[-|]?\s*VesselFinder.*', '', txt, flags=re.I)
                txt = re.sub(r'\s*IMO\s*\d+', '', txt, flags=re.I).strip()
                if txt:
                    data['nombre'] = txt
                    break
        if not data.get('nombre'):
            title_el = soup.find('title')
            if title_el:
                txt = title_el.get_text(strip=True)
                txt = re.sub(r'\s*[-|]?\s*VesselFinder.*', '', txt, flags=re.I)
                txt = re.sub(r'\s*IMO\s*\d+', '', txt, flags=re.I).strip()
                data['nombre'] = txt or f'Buque IMO {imo}'

    # 5. Lat/lon — try data-attributes first, then all script tag text
    for el in soup.find_all(attrs={'data-lat': True}):
        data.setdefault('lat', str(el['data-lat']))
        data.setdefault('lon', str(el.get('data-lon') or el.get('data-lng', '')))
        break

    if not (data.get('lat') and data.get('lon')):
        full_text = '\n'.join(s.string or '' for s in soup.find_all('script') if s.string)
        # Pattern: "lat": 37.123  or  lat:37.123  or  LAT=37.123
        for pat_lat, pat_lon in [
            (r'"lat(?:itude)?"\s*:\s*(-?\d{1,3}\.\d+)', r'"l(?:ng|on)(?:itude)?"\s*:\s*(-?\d{1,3}\.\d+)'),
            (r"'lat(?:itude)?'\s*:\s*(-?\d{1,3}\.\d+)",  r"'l(?:ng|on)(?:itude)?'\s*:\s*(-?\d{1,3}\.\d+)"),
            (r'\blat\s*[=:]\s*(-?\d{1,3}\.\d+)',           r'\bl(?:ng|on)\s*[=:]\s*(-?\d{1,3}\.\d+)'),
            (r'\bLAT\s*[=:]\s*(-?\d{1,3}\.\d+)',           r'\bLON\s*[=:]\s*(-?\d{1,3}\.\d+)'),
        ]:
            m_lat = re.search(pat_lat, full_text)
            m_lon = re.search(pat_lon, full_text)
            if m_lat and m_lon:
                data.setdefault('lat', m_lat.group(1))
                data.setdefault('lon', m_lon.group(1))
                break

    # 6. Spec tables / dl / divs
    raw_specs = _extract_specs(soup)
    data.update(_map_specs(raw_specs))
    data['raw_specs'] = json.dumps(raw_specs, ensure_ascii=False)

    # 8. Flag ISO — VesselFinder uses /images/flags/4x3/tr.svg
    if not data.get('bandera_iso'):
        flag_img = soup.find('img', src=re.compile(r'/flags(?:/4x3)?/[a-z]{2}\.', re.I))
        if flag_img:
            m = re.search(r'/([a-z]{2})\.[a-z]+$', flag_img['src'], re.I)
            if m:
                data['bandera_iso'] = m.group(1).upper()

    # Clean MMSI: VesselFinder stores "IMO / MMSI" → value "9146962 / 271045741"
    if data.get('mmsi') and '/' in data['mmsi']:
        data['mmsi'] = re.sub(r'\D', '', data['mmsi'].split('/')[-1])

    now = datetime.now().strftime('%d/%m/%Y %H:%M')
    data['updated_at'] = now
    data.setdefault('added_at', now)
    data.setdefault('nombre', f'Buque IMO {imo}')

    print(f'[scrape] IMO={imo} nombre={data.get("nombre")} mmsi={data.get("mmsi","—")}')
    return data


# ── Map screenshot ────────────────────────────────────────────────────────────

def screenshot_vessel_map(imo):
    """
    Opens VesselFinder in a headless browser and screenshots the full page.
    Returns local URL path or None on failure.
    Requires: pip install playwright && playwright install chromium
    """
    try:
        from playwright.sync_api import sync_playwright
    except ImportError:
        print('[mapa] playwright no instalado. Ejecuta: pip install playwright && playwright install chromium')
        return None

    os.makedirs(IMG_DIR, exist_ok=True)
    map_path = os.path.join(IMG_DIR, f'{imo}_map.png')

    print(f'[mapa] Abriendo Chrome para IMO {imo} — aparecerá una ventana ~15s...')
    try:
        with sync_playwright() as pw:
            browser = pw.chromium.launch(headless=False)
            ctx = browser.new_context(
                viewport={'width': 1280, 'height': 900},
                user_agent='Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36',
            )
            page = ctx.new_page()
            try:
                print(f'[mapa] Navegando a VesselFinder...')
                page.goto(
                    f'https://www.vesselfinder.com/vessels/details/{imo}',
                    wait_until='domcontentloaded',
                    timeout=45000,
                )
                print('[mapa] Esperando que cargue el mapa...')
                page.wait_for_timeout(8000)
                page.evaluate("window.scrollBy(0, 650)")
                page.wait_for_timeout(4000)
                page.screenshot(path=map_path)
                print(f'[mapa] ✓ Captura guardada en {map_path}')
                return f'/static/img/{imo}_map.png'
            except Exception as e:
                import traceback
                print(f'[mapa] ✗ Error al capturar: {e}')
                traceback.print_exc()
                return None
            finally:
                browser.close()
    except Exception as e:
        print(f'[mapa] ✗ Error al lanzar Playwright: {e}')
        return None
