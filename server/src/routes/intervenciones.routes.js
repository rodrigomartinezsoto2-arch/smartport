const router = require('express').Router();
const { PrismaClient } = require('@prisma/client');
const { requireAuth, requireRole } = require('../middleware/auth');

const prisma = new PrismaClient();

// GET /api/intervenciones?maquinariaId=&limit=
router.get('/', requireAuth, async (req, res, next) => {
  try {
    const where = {};
    if (req.query.maquinariaId) where.maquinariaId = Number(req.query.maquinariaId);
    const items = await prisma.intervencion.findMany({
      where,
      include: {
        maquinaria: { select: { id: true, codigo: true, nombre: true } },
        usuario: { select: { id: true, nombre: true } }
      },
      orderBy: { fecha: 'desc' },
      take: Number(req.query.limit) || 100
    });
    res.json(items);
  } catch (e) { next(e); }
});

// GET /api/intervenciones/:id
router.get('/:id', requireAuth, async (req, res, next) => {
  try {
    const item = await prisma.intervencion.findUnique({
      where: { id: Number(req.params.id) },
      include: {
        maquinaria: { select: { id: true, codigo: true, nombre: true } },
        usuario: { select: { id: true, nombre: true } }
      }
    });
    if (!item) return res.status(404).json({ error: 'Intervención no encontrada' });
    res.json(item);
  } catch (e) { next(e); }
});

// POST /api/intervenciones
router.post('/', requireAuth, async (req, res, next) => {
  try {
    const { maquinariaId, tipo, descripcion, horaInicio, horaFin, duracionMin, horasMaq, fecha } = req.body;
    const item = await prisma.intervencion.create({
      data: {
        maquinariaId: Number(maquinariaId),
        usuarioId: req.user.id,
        tipo,
        descripcion,
        horaInicio,
        horaFin,
        duracionMin: duracionMin ? Number(duracionMin) : null,
        horasMaq: horasMaq ? Number(horasMaq) : null,
        fecha: fecha ? new Date(fecha) : new Date()
      },
      include: {
        maquinaria: { select: { id: true, codigo: true, nombre: true } },
        usuario: { select: { id: true, nombre: true } }
      }
    });
    res.status(201).json(item);
  } catch (e) { next(e); }
});

// PUT /api/intervenciones/:id
router.put('/:id', requireAuth, requireRole('SUPERVISOR', 'ADMIN'), async (req, res, next) => {
  try {
    const item = await prisma.intervencion.update({
      where: { id: Number(req.params.id) },
      data: req.body
    });
    res.json(item);
  } catch (e) { next(e); }
});

// DELETE /api/intervenciones/:id
router.delete('/:id', requireAuth, requireRole('ADMIN'), async (req, res, next) => {
  try {
    await prisma.intervencion.delete({ where: { id: Number(req.params.id) } });
    res.json({ ok: true });
  } catch (e) { next(e); }
});

module.exports = router;
