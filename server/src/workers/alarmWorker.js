const { PrismaClient } = require('@prisma/client');

const prisma = new PrismaClient();

// Umbrales en minutos reales
const ALERT_MIN = 10;   // genera alarma MEDIA
const CRIT_MIN  = 20;   // escala a ALTA

function minutosDesde(fecha) {
  return Math.floor((Date.now() - new Date(fecha).getTime()) / 60000);
}

function buildDescripcion(est, minutos) {
  const base = `${est.matricula} · ${est.articulo} · ${minutos} min en terminal sin pesada de salida.`;
  if (est.tipo === 'CISTERNA') {
    return `${base} Camión cisterna — posiblemente esperando asignación de pala.`;
  }
  if (minutos >= CRIT_MIN) {
    return `${base} Tiempo crítico — revisar asignación urgente.`;
  }
  return `${base} Verificar estado en báscula.`;
}

async function checkTruckAlarms() {
  const activas = await prisma.estancia.findMany({
    where: { salidaEn: null },
  });

  for (const est of activas) {
    const minutos = minutosDesde(est.entradaEn);

    if (minutos < ALERT_MIN) {
      // Limpiar alarma si el tiempo bajó (ej. corrección manual de hora)
      await prisma.alarma.updateMany({
        where: { clave: `TRK-${est.id}`, resuelta: false },
        data:  { resuelta: true },
      });
      continue;
    }

    const severidad   = minutos >= CRIT_MIN ? 'ALTA' : 'MEDIA';
    const titulo      = `Camión ${est.matricula} — ${minutos} min sin salida`;
    const descripcion = buildDescripcion(est, minutos);
    const clave       = `TRK-${est.id}`;

    await prisma.alarma.upsert({
      where:  { clave },
      update: { severidad, titulo, descripcion },
      create: {
        clave,
        tipo:        'CAMION_TIEMPO',
        severidad,
        titulo,
        descripcion,
        origen:      `TRK-${est.matricula}`,
        estanciaId:  est.id,
      },
    });
  }
}

function startAlarmWorker(intervalMs = 60_000) {
  console.log(`[AlarmWorker] Iniciado · intervalo ${intervalMs / 1000}s`);
  // Primera ejecución inmediata al arrancar
  checkTruckAlarms().catch(err => console.error('[AlarmWorker] Error:', err.message));
  setInterval(
    () => checkTruckAlarms().catch(err => console.error('[AlarmWorker] Error:', err.message)),
    intervalMs,
  );
}

module.exports = { startAlarmWorker, checkTruckAlarms };
