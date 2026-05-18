const router = require('express').Router();
const { PrismaClient } = require('@prisma/client');
const { requireAuth, requireRole } = require('../middleware/auth');

const prisma = new PrismaClient();

// GET /api/almacenes
router.get('/', requireAuth, async (req, res, next) => {
  try {
    const items = await prisma.almacen.findMany({
      include: { stock: true },
      orderBy: { nombre: 'asc' }
    });
    res.json(items);
  } catch (e) { next(e); }
});

// GET /api/almacenes/:id
router.get('/:id', requireAuth, async (req, res, next) => {
  try {
    const item = await prisma.almacen.findUnique({
      where: { id: Number(req.params.id) },
      include: { stock: true }
    });
    if (!item) return res.status(404).json({ error: 'Almacén no encontrado' });
    res.json(item);
  } catch (e) { next(e); }
});

// POST /api/almacenes
router.post('/', requireAuth, requireRole('SUPERVISOR', 'ADMIN'), async (req, res, next) => {
  try {
    const { nombre, tipo, ubicacion } = req.body;
    const item = await prisma.almacen.create({ data: { nombre, tipo, ubicacion } });
    res.status(201).json(item);
  } catch (e) { next(e); }
});

// PUT /api/almacenes/:id
router.put('/:id', requireAuth, requireRole('SUPERVISOR', 'ADMIN'), async (req, res, next) => {
  try {
    const item = await prisma.almacen.update({
      where: { id: Number(req.params.id) },
      data: req.body
    });
    res.json(item);
  } catch (e) { next(e); }
});

// POST /api/almacenes/:id/stock
router.post('/:id/stock', requireAuth, requireRole('SUPERVISOR', 'ADMIN'), async (req, res, next) => {
  try {
    const { item, cantidad, unidad, minimo } = req.body;
    const stock = await prisma.almacenStock.create({
      data: { almacenId: Number(req.params.id), item, cantidad: Number(cantidad), unidad: unidad || 'ud', minimo: minimo ? Number(minimo) : null }
    });
    res.status(201).json(stock);
  } catch (e) { next(e); }
});

// PUT /api/almacenes/stock/:stockId
router.put('/stock/:stockId', requireAuth, async (req, res, next) => {
  try {
    const stock = await prisma.almacenStock.update({
      where: { id: Number(req.params.stockId) },
      data: req.body
    });
    res.json(stock);
  } catch (e) { next(e); }
});

// DELETE /api/almacenes/:id
router.delete('/:id', requireAuth, requireRole('ADMIN'), async (req, res, next) => {
  try {
    await prisma.almacen.delete({ where: { id: Number(req.params.id) } });
    res.json({ ok: true });
  } catch (e) { next(e); }
});

module.exports = router;
