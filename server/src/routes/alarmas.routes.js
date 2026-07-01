const router = require('express').Router();
const { PrismaClient } = require('@prisma/client');
const { requireAuth } = require('../middleware/auth');

const prisma = new PrismaClient();

// GET /api/alarmas  — activas por defecto, ?resuelta=true para historial
router.get('/', requireAuth, async (req, res, next) => {
  try {
    const where = req.query.resuelta === 'true' ? {} : { resuelta: false };
    const alarmas = await prisma.alarma.findMany({
      where,
      include: {
        estancia:  { select: { matricula: true, articulo: true, cliente: true } },
        maquinaria: { select: { codigo: true, nombre: true } },
      },
      orderBy: [{ severidad: 'desc' }, { creadoEn: 'desc' }],
    });
    res.json(alarmas);
  } catch (e) { next(e); }
});

// GET /api/alarmas/resumen  — conteo por severidad para badges
router.get('/resumen', requireAuth, async (req, res, next) => {
  try {
    const grupos = await prisma.alarma.groupBy({
      by: ['severidad'],
      where: { resuelta: false },
      _count: { id: true },
    });
    const resumen = { BAJA: 0, MEDIA: 0, ALTA: 0, CRITICA: 0, total: 0 };
    grupos.forEach(g => {
      resumen[g.severidad] = g._count.id;
      resumen.total += g._count.id;
    });
    res.json(resumen);
  } catch (e) { next(e); }
});

// PATCH /api/alarmas/:id/reconocer
router.patch('/:id/reconocer', requireAuth, async (req, res, next) => {
  try {
    const alarma = await prisma.alarma.update({
      where: { id: Number(req.params.id) },
      data:  { reconocida: true },
    });
    res.json(alarma);
  } catch (e) { next(e); }
});

// PATCH /api/alarmas/:id/resolver
router.patch('/:id/resolver', requireAuth, async (req, res, next) => {
  try {
    const alarma = await prisma.alarma.update({
      where: { id: Number(req.params.id) },
      data:  { resuelta: true, reconocida: true },
    });
    res.json(alarma);
  } catch (e) { next(e); }
});

module.exports = router;
