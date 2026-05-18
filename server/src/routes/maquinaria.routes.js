const router = require('express').Router();
const { PrismaClient } = require('@prisma/client');
const { requireAuth, requireRole } = require('../middleware/auth');

const prisma = new PrismaClient();

// GET /api/maquinaria
router.get('/', requireAuth, async (req, res, next) => {
  try {
    const items = await prisma.maquinaria.findMany({
      include: { buque: { select: { id: true, nombre: true } } },
      orderBy: { codigo: 'asc' }
    });
    res.json(items);
  } catch (e) { next(e); }
});

// GET /api/maquinaria/:id
router.get('/:id', requireAuth, async (req, res, next) => {
  try {
    const item = await prisma.maquinaria.findUnique({
      where: { id: Number(req.params.id) },
      include: {
        buque: { select: { id: true, nombre: true } },
        intervenciones: {
          include: { usuario: { select: { nombre: true } } },
          orderBy: { fecha: 'desc' },
          take: 50
        }
      }
    });
    if (!item) return res.status(404).json({ error: 'Maquinaria no encontrada' });
    res.json(item);
  } catch (e) { next(e); }
});

// POST /api/maquinaria
router.post('/', requireAuth, requireRole('SUPERVISOR', 'ADMIN'), async (req, res, next) => {
  try {
    const item = await prisma.maquinaria.create({ data: req.body });
    res.status(201).json(item);
  } catch (e) { next(e); }
});

// PUT /api/maquinaria/:id
router.put('/:id', requireAuth, requireRole('SUPERVISOR', 'ADMIN'), async (req, res, next) => {
  try {
    const item = await prisma.maquinaria.update({
      where: { id: Number(req.params.id) },
      data: req.body
    });
    res.json(item);
  } catch (e) { next(e); }
});

// DELETE /api/maquinaria/:id
router.delete('/:id', requireAuth, requireRole('ADMIN'), async (req, res, next) => {
  try {
    await prisma.maquinaria.delete({ where: { id: Number(req.params.id) } });
    res.json({ ok: true });
  } catch (e) { next(e); }
});

module.exports = router;
