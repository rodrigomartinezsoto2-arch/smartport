const router = require('express').Router();
const { PrismaClient } = require('@prisma/client');
const { requireAuth } = require('../middleware/auth');

const prisma = new PrismaClient();

// GET /api/estancias  — activas por defecto, ?todas=true para historial
router.get('/', requireAuth, async (req, res, next) => {
  try {
    const where = req.query.todas === 'true' ? {} : { salidaEn: null };
    const estancias = await prisma.estancia.findMany({
      where,
      include: { alarmas: { where: { resuelta: false } } },
      orderBy: { entradaEn: 'desc' },
    });
    res.json(estancias);
  } catch (e) { next(e); }
});

// GET /api/estancias/:id
router.get('/:id', requireAuth, async (req, res, next) => {
  try {
    const est = await prisma.estancia.findUnique({
      where: { id: Number(req.params.id) },
      include: { alarmas: true },
    });
    if (!est) return res.status(404).json({ error: 'Estancia no encontrada' });
    res.json(est);
  } catch (e) { next(e); }
});

// POST /api/estancias  — registrar entrada de camión
router.post('/', requireAuth, async (req, res, next) => {
  try {
    const { matricula, articulo, cliente, tipo, acceso, bascula, almacen, pesoEntrada } = req.body;
    if (!matricula || !articulo) {
      return res.status(400).json({ error: 'matricula y articulo son obligatorios' });
    }

    const tipoPrisma = (tipo || 'graneles').toUpperCase().replace(' ', '_');
    const tiposValidos = ['GRANELES', 'CISTERNA', 'PORTACONTENEDOR'];
    const tipoFinal = tiposValidos.includes(tipoPrisma) ? tipoPrisma : 'GRANELES';

    const estancia = await prisma.estancia.create({
      data: {
        matricula:   matricula.toUpperCase().trim(),
        articulo:    articulo.trim(),
        cliente:     cliente  || null,
        tipo:        tipoFinal,
        acceso:      acceso   || null,
        bascula:     bascula  || null,
        almacen:     almacen  || null,
        pesoEntrada: pesoEntrada ? Number(pesoEntrada) : null,
        estado:      'ENTRANDO',
      },
    });

    res.status(201).json(estancia);
  } catch (e) { next(e); }
});

// PATCH /api/estancias/:id  — actualizar estado, peso, báscula, salida...
router.patch('/:id', requireAuth, async (req, res, next) => {
  try {
    const body = { ...req.body };

    if (body.tipo)   body.tipo   = body.tipo.toUpperCase().replace(' ', '_');
    if (body.estado) body.estado = body.estado.toUpperCase().replace(/\s+/g, '_');
    if (body.salidaEn === 'now') body.salidaEn = new Date();

    const estancia = await prisma.estancia.update({
      where: { id: Number(req.params.id) },
      data:  body,
    });

    // Si el camión salió, resolver sus alarmas activas
    if (estancia.salidaEn) {
      await prisma.alarma.updateMany({
        where: { estanciaId: estancia.id, resuelta: false },
        data:  { resuelta: true },
      });
    }

    res.json(estancia);
  } catch (e) { next(e); }
});

// DELETE /api/estancias/:id
router.delete('/:id', requireAuth, async (req, res, next) => {
  try {
    await prisma.estancia.delete({ where: { id: Number(req.params.id) } });
    res.json({ ok: true });
  } catch (e) { next(e); }
});

module.exports = router;
