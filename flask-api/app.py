from flask import Flask, jsonify, request, send_from_directory
from flask_cors import CORS
from scraping import init_db, scrape_vessel, save_vessel, get_all_vessels, get_vessel, delete_vessel, screenshot_vessel_map
import os

app = Flask(__name__)
CORS(app)

BASE_DIR   = os.path.dirname(os.path.abspath(__file__))
CLIENT_DIR = os.path.join(os.path.dirname(BASE_DIR), 'client')

# Inicializar la base de datos al arrancar
init_db()

# ── Servir el frontend desde ../client/ ──────────────────────────────────────

@app.route('/')
def index():
    return send_from_directory(CLIENT_DIR, 'index.html')

@app.route('/<path:filename>')
def static_files(filename):
    return send_from_directory(CLIENT_DIR, filename)

# ── API de Buques ─────────────────────────────────────────────────────────────

@app.route('/api/buques', methods=['GET'])
def api_get_buques():
    """Devuelve todos los buques almacenados en la base de datos."""
    return jsonify(get_all_vessels())


@app.route('/api/buques', methods=['POST'])
def api_add_buque():
    """
    Añade un buque por IMO.
    Body JSON: { "imo": "9146962" }
    Hace scraping de VesselFinder y guarda en la DB.
    """
    body = request.get_json(silent=True) or {}
    imo = str(body.get('imo', '')).strip()

    if not imo.isdigit() or len(imo) < 5:
        return jsonify({'error': 'IMO inválido — debe ser un número de 7 dígitos'}), 400

    # Si ya existe, no hacer scraping de nuevo (usar /refresh para actualizar)
    existing = get_vessel(imo)
    if existing:
        return jsonify(existing)

    data = scrape_vessel(imo)
    if 'error' in data:
        return jsonify(data), 502

    data['map_img'] = screenshot_vessel_map(imo)
    save_vessel(data)
    return jsonify(data), 201


@app.route('/api/buques/<imo>', methods=['GET'])
def api_get_buque(imo):
    """Devuelve los detalles de un buque concreto por IMO."""
    d = get_vessel(imo)
    if d:
        return jsonify(d)
    return jsonify({'error': 'Buque no encontrado'}), 404


@app.route('/api/buques/<imo>', methods=['DELETE'])
def api_delete_buque(imo):
    """Elimina un buque de la base de datos."""
    delete_vessel(imo)
    return jsonify({'ok': True})



@app.route('/api/buques/<imo>/refresh', methods=['POST'])
def api_refresh_buque(imo):
    """Vuelve a scrapear VesselFinder y actualiza los datos del buque."""
    data = scrape_vessel(imo)
    if 'error' in data:
        return jsonify(data), 502
    data['map_img'] = screenshot_vessel_map(imo)
    save_vessel(data)
    return jsonify(data)



if __name__ == '__main__':
    print('╔══════════════════════════════════════╗')
    print('║  SmartPort Backend — Flask + SQLite  ║')
    print('║  http://localhost:5000               ║')
    print('╚══════════════════════════════════════╝')
    app.run(debug=True, port=5000)
