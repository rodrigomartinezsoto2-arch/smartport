const router = require('express').Router();
const { PrismaClient } = require('@prisma/client');
const { requireAuth, requireRole } = require('../middleware/auth');

const prisma = new PrismaClient();

// GET /api/buques
router.get('/', requireAuth, async (req, res, next) => {
  try {
    const buques = await prisma.buque.findMany({
      include: { manos: true },
      orderBy: { nombre: 'asc' }
    });
    res.json(buques);
  } catch (e) { next(e); }
});

// GET /api/buques/:id
router.get('/:id', requireAuth, async (req, res, next) => {
  try {
    const buque = await prisma.buque.findUnique({
      where: { id: Number(req.params.id) },
      include: {
        manos: true,
        maquinaria: true,
        inspecciones: {
          include: { zonas: { include: { resolucion: true } }, usuario: { select: { nombre: true } } },
          orderBy: { fecha: 'desc' }
        }
      }
    });
    if (!buque) return res.status(404).json({ error: 'Buque no encontrado' });
    res.json(buque);
  } catch (e) { next(e); }
});

// POST /api/buques
router.post('/', requireAuth, requireRole('SUPERVISOR', 'ADMIN'), async (req, res, next) => {
  try {
    const buque = await prisma.buque.create({ data: req.body });
    res.status(201).json(buque);
  } catch (e) { next(e); }
});

// PUT /api/buques/:id
router.put('/:id', requireAuth, requireRole('SUPERVISOR', 'ADMIN'), async (req, res, next) => {
  try {
    const buque = await prisma.buque.update({
      where: { id: Number(req.params.id) },
      data: req.body
    });
    res.json(buque);
  } catch (e) { next(e); }
});

// DELETE /api/buques/:id
router.delete('/:id', requireAuth, requireRole('ADMIN'), async (req, res, next) => {
  try {
    await prisma.buque.delete({ where: { id: Number(req.params.id) } });
    res.json({ ok: true });
  } catch (e) { next(e); }
});

// PUT /api/buques/:id/manos/:jornada  — actualiza manos de una jornada concreta
router.put('/:id/manos/:jornada', requireAuth, async (req, res, next) => {
  try {
    const buqueId = Number(req.params.id);
    const jornada = Number(req.params.jornada);
    const { palas, gruas } = req.body;

    const upsertMano = (tipo, cantidad) =>
      prisma.manoJornada.upsert({
        where: { buqueId_jornada_tipo: { buqueId, jornada, tipo } },
        update: { cantidad },
        create: { buqueId, jornada, tipo, cantidad }
      });

    const results = await Promise.all([
      palas !== undefined ? upsertMano('PALA', palas) : null,
      gruas !== undefined ? upsertMano('GRUA', gruas) : null,
    ].filter(Boolean));

    res.json(results);
  } catch (e) { next(e); }
});

module.exports = router;
