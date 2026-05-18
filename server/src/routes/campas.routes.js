const router = require('express').Router();
const { PrismaClient } = require('@prisma/client');
const { requireAuth, requireRole } = require('../middleware/auth');

const prisma = new PrismaClient();

// GET /api/campas
router.get('/', requireAuth, async (req, res, next) => {
  try {
    const items = await prisma.campa.findMany({
      include: { stock: true },
      orderBy: { nombre: 'asc' }
    });
    res.json(items);
  } catch (e) { next(e); }
});

// GET /api/campas/:id
router.get('/:id', requireAuth, async (req, res, next) => {
  try {
    const item = await prisma.campa.findUnique({
      where: { id: Number(req.params.id) },
      include: { stock: true }
    });
    if (!item) return res.status(404).json({ error: 'Campa no encontrada' });
    res.json(item);
  } catch (e) { next(e); }
});

// POST /api/campas
router.post('/', requireAuth, requireRole('SUPERVISOR', 'ADMIN'), async (req, res, next) => {
  try {
    const { nombre, zona, capacidad } = req.body;
    const item = await prisma.campa.create({ data: { nombre, zona, capacidad: capacidad ? Number(capacidad) : null } });
    res.status(201).json(item);
  } catch (e) { next(e); }
});

// PUT /api/campas/:id
router.put('/:id', requireAuth, requireRole('SUPERVISOR', 'ADMIN'), async (req, res, next) => {
  try {
    const item = await prisma.campa.update({
      where: { id: Number(req.params.id) },
      data: req.body
    });
    res.json(item);
  } catch (e) { next(e); }
});

// POST /api/campas/:id/stock
router.post('/:id/stock', requireAuth, requireRole('SUPERVISOR', 'ADMIN'), async (req, res, next) => {
  try {
    const { material, cantidad, unidad } = req.body;
    const stock = await prisma.campaStock.create({
      data: { campaId: Number(req.params.id), material, cantidad: Number(cantidad), unidad: unidad || 't' }
    });
    res.status(201).json(stock);
  } catch (e) { next(e); }
});

// PUT /api/campas/stock/:stockId
router.put('/stock/:stockId', requireAuth, async (req, res, next) => {
  try {
    const stock = await prisma.campaStock.update({
      where: { id: Number(req.params.stockId) },
      data: req.body
    });
    res.json(stock);
  } catch (e) { next(e); }
});

// DELETE /api/campas/:id
router.delete('/:id', requireAuth, requireRole('ADMIN'), async (req, res, next) => {
  try {
    await prisma.campa.delete({ where: { id: Number(req.params.id) } });
    res.json({ ok: true });
  } catch (e) { next(e); }
});

module.exports = router;
