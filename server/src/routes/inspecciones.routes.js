const router = require('express').Router();
const { PrismaClient } = require('@prisma/client');
const { requireAuth, requireRole } = require('../middleware/auth');

const prisma = new PrismaClient();

// GET /api/inspecciones?buqueId=
router.get('/', requireAuth, async (req, res, next) => {
  try {
    const where = {};
    if (req.query.buqueId) where.buqueId = Number(req.query.buqueId);
    const items = await prisma.inspeccion.findMany({
      where,
      include: {
        zonas: { include: { resolucion: true } },
        usuario: { select: { id: true, nombre: true } },
        buque: { select: { id: true, nombre: true } }
      },
      orderBy: { fecha: 'desc' },
      take: Number(req.query.limit) || 50
    });
    res.json(items);
  } catch (e) { next(e); }
});

// GET /api/inspecciones/:id
router.get('/:id', requireAuth, async (req, res, next) => {
  try {
    const item = await prisma.inspeccion.findUnique({
      where: { id: Number(req.params.id) },
      include: {
        zonas: { include: { resolucion: true, maquinaria: { select: { id: true, codigo: true, nombre: true } } } },
        usuario: { select: { id: true, nombre: true } },
        buque: { select: { id: true, nombre: true } }
      }
    });
    if (!item) return res.status(404).json({ error: 'Inspección no encontrada' });
    res.json(item);
  } catch (e) { next(e); }
});

// POST /api/inspecciones
router.post('/', requireAuth, async (req, res, next) => {
  try {
    const { buqueId, titulo, zonas } = req.body;
    const item = await prisma.inspeccion.create({
      data: {
        buqueId: Number(buqueId),
        usuarioId: req.user.id,
        titulo,
        zonas: zonas ? {
          create: zonas.map(z => ({
            zona: z.zona,
            partes: z.partes || [],
            severidad: z.severidad,
            hora: z.hora,
            notas: z.notas,
            maquinariaId: z.maquinariaId ? Number(z.maquinariaId) : null
          }))
        } : undefined
      },
      include: {
        zonas: { include: { resolucion: true } },
        usuario: { select: { id: true, nombre: true } }
      }
    });
    res.status(201).json(item);
  } catch (e) { next(e); }
});

// POST /api/inspecciones/:id/zonas  — añadir zona a inspección existente
router.post('/:id/zonas', requireAuth, async (req, res, next) => {
  try {
    const { zona, partes, severidad, hora, notas, maquinariaId } = req.body;
    const item = await prisma.inspeccionZona.create({
      data: {
        inspeccionId: Number(req.params.id),
        zona,
        partes: partes || [],
        severidad,
        hora,
        notas,
        maquinariaId: maquinariaId ? Number(maquinariaId) : null
      },
      include: { resolucion: true }
    });
    res.status(201).json(item);
  } catch (e) { next(e); }
});

// POST /api/inspecciones/zonas/:zonaId/resolver
router.post('/zonas/:zonaId/resolver', requireAuth, async (req, res, next) => {
  try {
    const zonaId = Number(req.params.zonaId);
    const { tecnico, fecha, notas } = req.body;

    const [zona, resolucion] = await prisma.$transaction([
      prisma.inspeccionZona.update({
        where: { id: zonaId },
        data: { estado: 'RESUELTO' }
      }),
      prisma.resolucion.upsert({
        where: { zonaId },
        update: { tecnico, fecha: new Date(fecha), notas, usuarioId: req.user.id },
        create: { zonaId, tecnico, fecha: new Date(fecha), notas, usuarioId: req.user.id }
      })
    ]);

    res.json({ zona, resolucion });
  } catch (e) { next(e); }
});

// DELETE /api/inspecciones/:id
router.delete('/:id', requireAuth, requireRole('ADMIN'), async (req, res, next) => {
  try {
    await prisma.inspeccion.delete({ where: { id: Number(req.params.id) } });
    res.json({ ok: true });
  } catch (e) { next(e); }
});

module.exports = router;
