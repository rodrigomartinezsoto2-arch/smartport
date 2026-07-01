require('dotenv').config();
const express = require('express');
const cors = require('cors');
const { PORT } = require('./config');

const authRoutes          = require('./routes/auth.routes');
const buquesRoutes        = require('./routes/buques.routes');
const maquinariaRoutes    = require('./routes/maquinaria.routes');
const intervencionesRoutes= require('./routes/intervenciones.routes');
const inspeccionesRoutes  = require('./routes/inspecciones.routes');
const almacenesRoutes     = require('./routes/almacenes.routes');
const campasRoutes        = require('./routes/campas.routes');
const estanciasRoutes     = require('./routes/estancias.routes');
const alarmasRoutes       = require('./routes/alarmas.routes');
const errorHandler        = require('./middleware/errorHandler');
const { startAlarmWorker } = require('./workers/alarmWorker');

const app = express();

app.use(cors());
app.use(express.json());

app.get('/api/health', (_req, res) => res.json({ ok: true, ts: new Date() }));

app.use('/api/auth',           authRoutes);
app.use('/api/buques',         buquesRoutes);
app.use('/api/maquinaria',     maquinariaRoutes);
app.use('/api/intervenciones', intervencionesRoutes);
app.use('/api/inspecciones',   inspeccionesRoutes);
app.use('/api/almacenes',      almacenesRoutes);
app.use('/api/campas',         campasRoutes);
app.use('/api/estancias',      estanciasRoutes);
app.use('/api/alarmas',        alarmasRoutes);

app.use(errorHandler);

app.listen(PORT, () => {
  console.log(`SmartPort API running on http://localhost:${PORT}`);
  startAlarmWorker(60_000);
});
