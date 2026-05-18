const router = require('express').Router();
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const { PrismaClient } = require('@prisma/client');
const { JWT_SECRET, JWT_EXPIRES } = require('../config');
const { requireAuth } = require('../middleware/auth');

const prisma = new PrismaClient();

// POST /api/auth/login
router.post('/login', async (req, res, next) => {
  try {
    const { email, password } = req.body;
    if (!email || !password) return res.status(400).json({ error: 'Email y contraseña requeridos' });

    const user = await prisma.usuario.findUnique({ where: { email: email.toLowerCase() } });
    if (!user || !user.activo) return res.status(401).json({ error: 'Credenciales incorrectas' });

    const ok = await bcrypt.compare(password, user.passwordHash);
    if (!ok) return res.status(401).json({ error: 'Credenciales incorrectas' });

    const token = jwt.sign(
      { id: user.id, email: user.email, nombre: user.nombre, rol: user.rol },
      JWT_SECRET,
      { expiresIn: JWT_EXPIRES }
    );

    res.json({ token, user: { id: user.id, email: user.email, nombre: user.nombre, rol: user.rol } });
  } catch (e) { next(e); }
});

// GET /api/auth/me
router.get('/me', requireAuth, async (req, res, next) => {
  try {
    const user = await prisma.usuario.findUnique({
      where: { id: req.user.id },
      select: { id: true, email: true, nombre: true, rol: true, activo: true }
    });
    if (!user) return res.status(404).json({ error: 'Usuario no encontrado' });
    res.json(user);
  } catch (e) { next(e); }
});

// GET /api/auth/usuarios  (solo ADMIN)
router.get('/usuarios', requireAuth, async (req, res, next) => {
  try {
    if (req.user.rol !== 'ADMIN') return res.status(403).json({ error: 'Sin permisos' });
    const users = await prisma.usuario.findMany({
      select: { id: true, email: true, nombre: true, rol: true, activo: true, creadoEn: true }
    });
    res.json(users);
  } catch (e) { next(e); }
});

// POST /api/auth/usuarios  (solo ADMIN)
router.post('/usuarios', requireAuth, async (req, res, next) => {
  try {
    if (req.user.rol !== 'ADMIN') return res.status(403).json({ error: 'Sin permisos' });
    const { email, nombre, password, rol } = req.body;
    const passwordHash = await bcrypt.hash(password, 10);
    const user = await prisma.usuario.create({
      data: { email: email.toLowerCase(), nombre, passwordHash, rol: rol || 'OPERARIO' }
    });
    res.status(201).json({ id: user.id, email: user.email, nombre: user.nombre, rol: user.rol });
  } catch (e) { next(e); }
});

module.exports = router;
