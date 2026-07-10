-- ============================================================
-- SmartPort — datos de prueba (Terminal ntech · Port Sur Castellón)
-- Idempotente vía ON CONFLICT; las FKs se resuelven por campos únicos.
-- Usuarios demo: <rol>@psc.es / contraseña <rol>123 (hash BCrypt).
-- ============================================================

-- ── Usuarios ──────────────────────────────────────────────
INSERT INTO usuario (email, nombre, password_hash, rol) VALUES
  ('operario@psc.es',   'Operario Demo',   '$2a$10$QbAZ7ZhesSErNDfijy0yvOe45LulvBqJThw4BMYnN0hNIKT.P0rQ6', 'OPERARIO'),
  ('supervisor@psc.es', 'Supervisor Demo', '$2a$10$c6R7gO5YxTV6YPfg7pBENexie.1vriGWhVKEmEWnmj/5modVGvHQS', 'SUPERVISOR'),
  ('admin@psc.es',      'Admin Demo',      '$2a$10$ymAApJhmHR8QU0w7EjVJZuriat40/VVqQY5eFCWC3OBiGscut8B92', 'ADMIN')
ON CONFLICT (email) DO NOTHING;

-- ── Materiales (catálogo) ─────────────────────────────────
INSERT INTO material (nombre, unidad, stock_minimo) VALUES
  ('Cereal',        't', 500),
  ('Maíz',          't', 400),
  ('Trigo',         't', 400),
  ('Soja',          't', 300),
  ('Clínker',       't', 800),
  ('Cemento',       't', 600),
  ('Fertilizante',  't', 200),
  ('Chatarra',      't', 250),
  ('Sal',           't', 150),
  ('Ferralla',      't', 100)
ON CONFLICT (nombre) DO NOTHING;

-- ── Almacenes ─────────────────────────────────────────────
INSERT INTO almacen (nombre, tipo, ubicacion) VALUES
  ('Almacén A',        'Cubierto', 'Muelle Levante'),
  ('Almacén B',        'Cubierto', 'Muelle Levante'),
  ('Nave Graneles 1',  'Silo',     'Muelle Sur'),
  ('Nave Graneles 2',  'Silo',     'Muelle Sur')
ON CONFLICT DO NOTHING;

-- ── Campas ────────────────────────────────────────────────
INSERT INTO campa (nombre, zona, capacidad) VALUES
  ('Campa Norte', 'Zona Norte', 5000),
  ('Campa Sur',   'Zona Sur',   4000),
  ('Campa Este',  'Zona Este',  3000)
ON CONFLICT DO NOTHING;

-- ── Stock en almacenes ────────────────────────────────────
INSERT INTO almacen_stock (almacen_id, material_id, cantidad, minimo)
SELECT a.id, m.id, v.cantidad, v.minimo
FROM (VALUES
  ('Almacén A',       'Cereal',       1200.0, 500.0),
  ('Almacén A',       'Trigo',         320.0, 400.0),   -- por debajo del mínimo → alarma STOCK_MINIMO
  ('Almacén B',       'Fertilizante',  180.0, 200.0),   -- por debajo del mínimo
  ('Nave Graneles 1', 'Clínker',      2400.0, 800.0),
  ('Nave Graneles 1', 'Cemento',       900.0, 600.0),
  ('Nave Graneles 2', 'Maíz',          650.0, 400.0)
) AS v(almacen, material, cantidad, minimo)
JOIN almacen a  ON a.nombre = v.almacen
JOIN material m ON m.nombre = v.material
ON CONFLICT (almacen_id, material_id) DO NOTHING;

-- ── Stock en campas ───────────────────────────────────────
INSERT INTO campa_stock (campa_id, material_id, cantidad)
SELECT c.id, m.id, v.cantidad
FROM (VALUES
  ('Campa Norte', 'Chatarra',  1800.0),
  ('Campa Norte', 'Ferralla',    90.0),   -- por debajo del mínimo (100) → alarma
  ('Campa Sur',   'Sal',        420.0),
  ('Campa Este',  'Soja',       260.0)
) AS v(campa, material, cantidad)
JOIN campa c    ON c.nombre = v.campa
JOIN material m ON m.nombre = v.material
ON CONFLICT (campa_id, material_id) DO NOTHING;

-- ── Buques ────────────────────────────────────────────────
INSERT INTO buque (nombre, imo, bandera, eslora, manga, calado, tipo_carga, estado, jornadas_diarias, muelle, eta_inicio, eta_fin) VALUES
  ('Cabo Peñas',    '9345678', 'España',  180.0, 28.0, 10.5, 'Cereal',  'OPERATIVO',     4, 'Muelle Sur',     now() - interval '1 day',  now() + interval '2 days'),
  ('Blue Horizon',  '9512345', 'Panamá',  210.0, 32.0, 12.0, 'Clínker', 'OPERATIVO',     4, 'Muelle Levante', now() - interval '6 hours', now() + interval '3 days'),
  ('Stella Maris',  '9487654', 'Malta',   150.0, 24.0,  9.0, 'Chatarra','MANTENIMIENTO', 3, 'Muelle Norte',   now() + interval '1 day',   now() + interval '4 days')
ON CONFLICT (imo) DO NOTHING;

-- ── Descargas por jornada (buque Cabo Peñas) — gráfico del dashboard ──
INSERT INTO descarga_jornada (buque_id, jornada, fecha, objetivo_ton, real_ton)
SELECT b.id, v.jornada, CURRENT_DATE, v.objetivo, v.real
FROM (VALUES
  (1, 1500.0, 1420.0),
  (2, 1500.0, 1580.0),
  (3, 1500.0, 1350.0),
  (4, 1500.0, 1490.0)
) AS v(jornada, objetivo, real)
JOIN buque b ON b.imo = '9345678'
ON CONFLICT (buque_id, fecha, jornada) DO NOTHING;

-- ── Manos por jornada (Cabo Peñas) ────────────────────────
INSERT INTO mano_jornada (buque_id, jornada, tipo, cantidad)
SELECT b.id, v.jornada, v.tipo::tipo_mano, v.cantidad
FROM (VALUES
  (1, 'PALA', 2), (1, 'GRUA', 1),
  (2, 'PALA', 3), (2, 'GRUA', 1),
  (3, 'PALA', 2), (3, 'GRUA', 2),
  (4, 'PALA', 3), (4, 'GRUA', 1)
) AS v(jornada, tipo, cantidad)
JOIN buque b ON b.imo = '9345678'
ON CONFLICT (buque_id, jornada, tipo) DO NOTHING;

-- ── Maquinaria ────────────────────────────────────────────
INSERT INTO maquinaria (buque_id, codigo, nombre, tipo, ubicacion, fabricante, modelo, anio_fab, horometro, ultima_revision)
SELECT b.id, v.codigo, v.nombre, v.tipo, v.ubicacion, v.fabricante, v.modelo, v.anio, v.horometro, now() - interval '30 days'
FROM (VALUES
  ('9345678', 'PALA-01', 'Pala Cargadora 1',  'Pala', 'Muelle Sur',     'Caterpillar', '966M',   2019, 5400.0),
  ('9512345', 'GRUA-01', 'Grúa Portuaria 1',  'Grúa', 'Muelle Levante', 'Liebherr',    'LHM 550', 2021, 3200.0),
  (NULL,      'PALA-02', 'Pala Cargadora 2',  'Pala', 'Almacén A',      'Volvo',       'L120H',  2020, 4100.0)
) AS v(imo, codigo, nombre, tipo, ubicacion, fabricante, modelo, anio, horometro)
LEFT JOIN buque b ON b.imo = v.imo
ON CONFLICT (codigo) DO NOTHING;

-- ── Intervenciones ────────────────────────────────────────
INSERT INTO intervencion (maquinaria_id, usuario_id, tipo, descripcion, hora_inicio, hora_fin, duracion_min, horas_maq, fecha)
SELECT mq.id, us.id, v.tipo, v.descripcion, v.hi, v.hf, v.dur, v.horas, now() - (v.dias || ' days')::interval
FROM (VALUES
  ('PALA-01', 'operario@psc.es',   'PREVENTIVO', 'Cambio de aceite y filtros',        '08:00', '09:30', 90,  5400.0, 5),
  ('GRUA-01', 'supervisor@psc.es', 'CORRECTIVO', 'Sustitución de cable de elevación',  '10:00', '13:00', 180, 3200.0, 2)
) AS v(codigo, email, tipo, descripcion, hi, hf, dur, horas, dias)
JOIN maquinaria mq ON mq.codigo = v.codigo
JOIN usuario us    ON us.email = v.email;

-- ── Inspección de cascos + zonas ──────────────────────────
INSERT INTO inspeccion (buque_id, usuario_id, titulo, fecha)
SELECT b.id, u.id, 'Inspección de casco — llegada', now() - interval '3 hours'
FROM buque b, usuario u
WHERE b.imo = '9345678' AND u.email = 'supervisor@psc.es'
  AND NOT EXISTS (
    SELECT 1 FROM inspeccion i JOIN buque b2 ON b2.id = i.buque_id
    WHERE b2.imo = '9345678' AND i.titulo = 'Inspección de casco — llegada'
  );

INSERT INTO inspeccion_zona (inspeccion_id, zona, partes, severidad, estado, hora, notas)
SELECT i.id, v.zona, v.partes::text[], v.severidad::severidad_dano, v.estado::estado_dano, v.hora, v.notas
FROM (VALUES
  ('Casco de proa', '{Amura,Roda}',      'MODERADO', 'ABIERTO',  '09:15', 'Óxido superficial y ligera abolladura.'),
  ('Bodega 2',      '{Mamparo,Fondo}',   'LEVE',     'RESUELTO', '09:40', 'Restos de carga anterior, limpiado.')
) AS v(zona, partes, severidad, estado, hora, notas)
JOIN inspeccion i ON i.titulo = 'Inspección de casco — llegada'
WHERE NOT EXISTS (
  SELECT 1 FROM inspeccion_zona z WHERE z.inspeccion_id = i.id AND z.zona = v.zona
);

-- Resolución de la zona ya resuelta
INSERT INTO resolucion (zona_id, usuario_id, tecnico, fecha, notas)
SELECT z.id, u.id, 'Equipo de limpieza', now() - interval '2 hours', 'Bodega limpiada y verificada.'
FROM inspeccion_zona z
JOIN usuario u ON u.email = 'operario@psc.es'
WHERE z.zona = 'Bodega 2'
ON CONFLICT (zona_id) DO NOTHING;

-- ── Estancias de camiones ─────────────────────────────────
-- Una activa con entrada antigua (dispara alarma CAMION_TIEMPO en el worker) y una finalizada.
INSERT INTO estancia (matricula, material_id, cliente, tipo, acceso, bascula, almacen, peso_entrada, peso_salida, estado, entrada_en, salida_en)
SELECT v.matricula, m.id, v.cliente, v.tipo::tipo_camion, v.acceso, v.bascula, v.almacen,
       v.peso_ent, v.peso_sal, v.estado::estado_camion, v.entrada, v.salida
FROM (VALUES
  ('1234ABC', 'Cereal',   'Agrocastellón SL', 'GRANELES', 'Puerta 1', 'Báscula 1', 'Almacén A',       28000.0, NULL,    'EN_CURSO',   now() - interval '25 minutes', NULL::timestamptz),
  ('5678DEF', 'Clínker',  'Cementos Levante', 'GRANELES', 'Puerta 2', 'Báscula 2', 'Nave Graneles 1', 30000.0, 6000.0,  'FINALIZADO', now() - interval '3 hours',    now() - interval '2 hours')
) AS v(matricula, material, cliente, tipo, acceso, bascula, almacen, peso_ent, peso_sal, estado, entrada, salida)
JOIN material m ON m.nombre = v.material
WHERE NOT EXISTS (SELECT 1 FROM estancia e WHERE e.matricula = v.matricula AND e.salida_en IS NULL AND v.salida IS NULL);
