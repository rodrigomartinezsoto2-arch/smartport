require('dotenv').config();
const { PrismaClient } = require('@prisma/client');
const bcrypt = require('bcryptjs');

const prisma = new PrismaClient();

const BUQUES = [
  { nombre: 'MANNA',           imo: '9876543', bandera: 'Panama',       eslora: 189, manga: 28, calado: 9.5,  tipoCarga: 'Graneles sólidos', jornadasDiarias: 4, estado: 'OPERATIVO',     muelle: 'M-1', palas: 2, gruas: 1 },
  { nombre: 'SEA BRAVERY',     imo: '9345678', bandera: 'Marshall Is.', eslora: 175, manga: 26, calado: 8.8,  tipoCarga: 'Graneles sólidos', jornadasDiarias: 4, estado: 'OPERATIVO',     muelle: 'M-2', palas: 1, gruas: 1 },
  { nombre: 'TURGUT SAHIN',    imo: '9234567', bandera: 'Turkey',       eslora: 142, manga: 22, calado: 7.2,  tipoCarga: 'Graneles sólidos', jornadasDiarias: 3, estado: 'OPERATIVO',     muelle: 'M-3', palas: 0, gruas: 2 },
  { nombre: 'ATLANTIC BULK',   imo: '9123456', bandera: 'Liberia',      eslora: 196, manga: 30, calado: 10.1, tipoCarga: 'Graneles sólidos', jornadasDiarias: 4, estado: 'OPERATIVO',     muelle: 'M-4', palas: 2, gruas: 0 },
  { nombre: 'NORDIC STAR',     imo: '9567890', bandera: 'Norway',       eslora: 160, manga: 24, calado: 8.0,  tipoCarga: 'Graneles sólidos', jornadasDiarias: 4, estado: 'MANTENIMIENTO', muelle: null,  palas: 0, gruas: 0 },
  { nombre: 'PORTO ALEGRE',    imo: '9678901', bandera: 'Brazil',       eslora: 183, manga: 27, calado: 9.2,  tipoCarga: 'Graneles sólidos', jornadasDiarias: 4, estado: 'OPERATIVO',     muelle: 'M-5', palas: 2, gruas: 1 },
  { nombre: 'KESTREL',         imo: '9789012', bandera: 'Cyprus',       eslora: 138, manga: 21, calado: 7.0,  tipoCarga: 'Cemento',          jornadasDiarias: 2, estado: 'OPERATIVO',     muelle: 'M-6', palas: 0, gruas: 1 },
  { nombre: 'GOLDEN HARVEST',  imo: '9890123', bandera: 'Greece',       eslora: 201, manga: 31, calado: 10.8, tipoCarga: 'Graneles sólidos', jornadasDiarias: 4, estado: 'OPERATIVO',     muelle: 'M-2', palas: 3, gruas: 0 },
  { nombre: 'BOSPHORUS ACE',   imo: '9901234', bandera: 'Turkey',       eslora: 157, manga: 23, calado: 7.8,  tipoCarga: 'Clinker',          jornadasDiarias: 3, estado: 'OPERATIVO',     muelle: 'M-7', palas: 1, gruas: 1 },
  { nombre: 'SANTOS TRADER',   imo: '9012345', bandera: 'Brazil',       eslora: 172, manga: 25, calado: 8.5,  tipoCarga: 'Soja',             jornadasDiarias: 4, estado: 'OPERATIVO',     muelle: 'M-3', palas: 2, gruas: 1 },
  { nombre: 'TRITON GLORY',    imo: '9111222', bandera: 'Malta',        eslora: 168, manga: 24, calado: 8.2,  tipoCarga: 'Graneles sólidos', jornadasDiarias: 4, estado: 'INACTIVO',      muelle: null,  palas: 0, gruas: 0 },
  { nombre: 'IBERIAN SPIRIT',  imo: '9222333', bandera: 'Spain',        eslora: 145, manga: 22, calado: 7.5,  tipoCarga: 'Fertilizantes',    jornadasDiarias: 3, estado: 'OPERATIVO',     muelle: 'M-8', palas: 1, gruas: 0 },
  { nombre: 'MARE NOSTRUM',    imo: '9333444', bandera: 'Italy',        eslora: 178, manga: 26, calado: 8.9,  tipoCarga: 'Graneles sólidos', jornadasDiarias: 4, estado: 'OPERATIVO',     muelle: 'M-1', palas: 2, gruas: 2 },
];

const MAQUINARIA = [
  { codigo: 'GRA-01', nombre: 'Grúa pórtico 1',           tipo: 'Grúa',          ubicacion: 'Muelle 1',    fabricante: 'Liebherr', modelo: 'LHM 600',  anioFab: 2015, horometro: 12450 },
  { codigo: 'GRA-02', nombre: 'Grúa pórtico 2',           tipo: 'Grúa',          ubicacion: 'Muelle 2',    fabricante: 'Liebherr', modelo: 'LHM 600',  anioFab: 2016, horometro: 11230 },
  { codigo: 'GRA-03', nombre: 'Grúa móvil 1',             tipo: 'Grúa',          ubicacion: 'Patio',       fabricante: 'Gottwald', modelo: 'HMK 6407', anioFab: 2012, horometro: 18750 },
  { codigo: 'GRA-04', nombre: 'Grúa móvil 2',             tipo: 'Grúa',          ubicacion: 'Patio',       fabricante: 'Gottwald', modelo: 'HMK 6407', anioFab: 2013, horometro: 17320 },
  { codigo: 'CIN-01', nombre: 'Cinta transportadora 1',   tipo: 'Cinta',         ubicacion: 'Muelle 1-2',  fabricante: 'Metso',    modelo: 'CT-1200',  anioFab: 2018, horometro:  8900 },
  { codigo: 'CIN-02', nombre: 'Cinta transportadora 2',   tipo: 'Cinta',         ubicacion: 'Muelle 3-4',  fabricante: 'Metso',    modelo: 'CT-1200',  anioFab: 2018, horometro:  8760 },
  { codigo: 'CIN-03', nombre: 'Cinta elevadora A',        tipo: 'Cinta',         ubicacion: 'Silo A',      fabricante: 'Metso',    modelo: 'CE-800',   anioFab: 2019, horometro:  7200 },
  { codigo: 'CIN-04', nombre: 'Cinta elevadora B',        tipo: 'Cinta',         ubicacion: 'Silo B',      fabricante: 'Metso',    modelo: 'CE-800',   anioFab: 2019, horometro:  7100 },
  { codigo: 'PAL-01', nombre: 'Pala cargadora 1',         tipo: 'Pala',          ubicacion: 'Patio',       fabricante: 'Caterpillar', modelo: '988K', anioFab: 2017, horometro: 9870 },
  { codigo: 'PAL-02', nombre: 'Pala cargadora 2',         tipo: 'Pala',          ubicacion: 'Patio',       fabricante: 'Caterpillar', modelo: '988K', anioFab: 2017, horometro: 9650 },
  { codigo: 'PAL-03', nombre: 'Pala cargadora 3',         tipo: 'Pala',          ubicacion: 'Patio',       fabricante: 'Volvo',    modelo: 'L180H',    anioFab: 2020, horometro:  5400 },
  { codigo: 'TOL-01', nombre: 'Tolva recepción 1',        tipo: 'Tolva',         ubicacion: 'Muelle 1',    fabricante: 'Inhouse',  modelo: 'T-500',    anioFab: 2010, horometro:  null },
  { codigo: 'TOL-02', nombre: 'Tolva recepción 2',        tipo: 'Tolva',         ubicacion: 'Muelle 2',    fabricante: 'Inhouse',  modelo: 'T-500',    anioFab: 2010, horometro:  null },
  { codigo: 'BAS-01', nombre: 'Báscula camiones 1',       tipo: 'Báscula',       ubicacion: 'Entrada',     fabricante: 'Mettler',  modelo: 'VM40',     anioFab: 2014, horometro:  null },
  { codigo: 'BAS-02', nombre: 'Báscula camiones 2',       tipo: 'Báscula',       ubicacion: 'Salida',      fabricante: 'Mettler',  modelo: 'VM40',     anioFab: 2014, horometro:  null },
  { codigo: 'BAS-03', nombre: 'Báscula ferroviaria',      tipo: 'Báscula',       ubicacion: 'Vía F',       fabricante: 'Schenck',  modelo: 'RN-100',   anioFab: 2016, horometro:  null },
  { codigo: 'ASP-01', nombre: 'Aspirador neumático 1',    tipo: 'Aspirador',     ubicacion: 'Silo A',      fabricante: 'Vigan',    modelo: 'NIV-500',  anioFab: 2018, horometro:  6700 },
  { codigo: 'ASP-02', nombre: 'Aspirador neumático 2',    tipo: 'Aspirador',     ubicacion: 'Silo B',      fabricante: 'Vigan',    modelo: 'NIV-500',  anioFab: 2019, horometro:  5900 },
  { codigo: 'COM-01', nombre: 'Compresor 1',              tipo: 'Compresor',     ubicacion: 'Sala máq.',   fabricante: 'Atlas C.', modelo: 'GA75',     anioFab: 2016, horometro: 14200 },
  { codigo: 'COM-02', nombre: 'Compresor 2',              tipo: 'Compresor',     ubicacion: 'Sala máq.',   fabricante: 'Atlas C.', modelo: 'GA75',     anioFab: 2016, horometro: 13800 },
  { codigo: 'TRA-01', nombre: 'Tractor portuario 1',      tipo: 'Tractor',       ubicacion: 'Patio',       fabricante: 'Terberg', modelo: 'YT220',    anioFab: 2019, horometro:  7800 },
  { codigo: 'TRA-02', nombre: 'Tractor portuario 2',      tipo: 'Tractor',       ubicacion: 'Patio',       fabricante: 'Terberg', modelo: 'YT220',    anioFab: 2020, horometro:  6500 },
  { codigo: 'ELE-01', nombre: 'Elevador de cangilones 1', tipo: 'Elevador',      ubicacion: 'Silo A',      fabricante: 'Skandia',  modelo: 'EBC-600',  anioFab: 2017, horometro:  9200 },
  { codigo: 'ELE-02', nombre: 'Elevador de cangilones 2', tipo: 'Elevador',      ubicacion: 'Silo B',      fabricante: 'Skandia',  modelo: 'EBC-600',  anioFab: 2017, horometro:  9100 },
  { codigo: 'FIL-01', nombre: 'Filtro desempolvado 1',    tipo: 'Filtro',        ubicacion: 'Silo A',      fabricante: 'Intensiv', modelo: 'DF-400',   anioFab: 2018, horometro:  null },
  { codigo: 'FIL-02', nombre: 'Filtro desempolvado 2',    tipo: 'Filtro',        ubicacion: 'Silo B',      fabricante: 'Intensiv', modelo: 'DF-400',   anioFab: 2018, horometro:  null },
  { codigo: 'CAL-01', nombre: 'Caladora 1',               tipo: 'Caladora',      ubicacion: 'Muelle 5',    fabricante: 'Inhouse',  modelo: 'CAL-250',  anioFab: 2015, horometro:  4300 },
  { codigo: 'RED-01', nombre: 'Red anticontaminación 1',  tipo: 'Barrera',       ubicacion: 'Dársena',     fabricante: 'Vikoma',   modelo: 'FB-600',   anioFab: 2014, horometro:  null },
  { codigo: 'MUE-01', nombre: 'Muelle flotante A',        tipo: 'Infraestructura', ubicacion: 'Zona A',    fabricante: 'Inhouse',  modelo: 'MF-A',     anioFab: 2008, horometro:  null },
  { codigo: 'GEN-01', nombre: 'Generador emergencia 1',   tipo: 'Generador',     ubicacion: 'Sala elect.', fabricante: 'Caterpillar', modelo: 'C18', anioFab: 2015, horometro:  1200 },
  { codigo: 'GEN-02', nombre: 'Generador emergencia 2',   tipo: 'Generador',     ubicacion: 'Sala elect.', fabricante: 'Caterpillar', modelo: 'C18', anioFab: 2015, horometro:  1150 },
];

async function main() {
  console.log('Seeding database...');

  // Usuarios
  const hash = (pw) => bcrypt.hashSync(pw, 10);
  await prisma.usuario.upsert({ where: { email: 'operario@psc.es' },   update: {}, create: { email: 'operario@psc.es',   nombre: 'Carlos Martínez', passwordHash: hash('operario123'),   rol: 'OPERARIO'   } });
  await prisma.usuario.upsert({ where: { email: 'supervisor@psc.es' }, update: {}, create: { email: 'supervisor@psc.es', nombre: 'Ana García',      passwordHash: hash('supervisor123'), rol: 'SUPERVISOR' } });
  await prisma.usuario.upsert({ where: { email: 'admin@psc.es' },      update: {}, create: { email: 'admin@psc.es',      nombre: 'Jefe Puerto',     passwordHash: hash('admin123'),      rol: 'ADMIN'      } });
  console.log('  ✓ Usuarios creados');

  // Buques
  const buqueIds = {};
  for (const b of BUQUES) {
    const buque = await prisma.buque.upsert({
      where: { imo: b.imo },
      update: {},
      create: {
        nombre: b.nombre, imo: b.imo, bandera: b.bandera,
        eslora: b.eslora, manga: b.manga, calado: b.calado,
        tipoCarga: b.tipoCarga, estado: b.estado,
        jornadasDiarias: b.jornadasDiarias, muelle: b.muelle
      }
    });
    buqueIds[b.nombre] = buque.id;

    // Manos por jornada (J1-J4)
    const jornadas = Array.from({ length: b.jornadasDiarias }, (_, i) => i + 1);
    for (const j of jornadas) {
      if (b.palas > 0) await prisma.manoJornada.upsert({
        where: { buqueId_jornada_tipo: { buqueId: buque.id, jornada: j, tipo: 'PALA' } },
        update: {}, create: { buqueId: buque.id, jornada: j, tipo: 'PALA', cantidad: b.palas }
      });
      if (b.gruas > 0) await prisma.manoJornada.upsert({
        where: { buqueId_jornada_tipo: { buqueId: buque.id, jornada: j, tipo: 'GRUA' } },
        update: {}, create: { buqueId: buque.id, jornada: j, tipo: 'GRUA', cantidad: b.gruas }
      });
    }
  }
  console.log(`  ✓ ${BUQUES.length} buques creados`);

  // Maquinaria
  const maqIds = {};
  for (const m of MAQUINARIA) {
    const maq = await prisma.maquinaria.upsert({
      where: { codigo: m.codigo },
      update: {},
      create: {
        codigo: m.codigo, nombre: m.nombre, tipo: m.tipo,
        ubicacion: m.ubicacion, fabricante: m.fabricante,
        modelo: m.modelo, anioFab: m.anioFab,
        horometro: m.horometro || 0
      }
    });
    maqIds[m.codigo] = maq.id;
  }
  console.log(`  ✓ ${MAQUINARIA.length} maquinaria creada`);

  // Obtener usuario supervisor para intervenciones demo
  const supervisor = await prisma.usuario.findUnique({ where: { email: 'supervisor@psc.es' } });
  const operario   = await prisma.usuario.findUnique({ where: { email: 'operario@psc.es' } });

  // Intervenciones demo
  const intervencionesDemo = [
    { maqCodigo: 'GRA-01', tipo: 'preventivo', descripcion: 'Revisión cables y poleas', horaInicio: '08:00', horaFin: '10:30', duracionMin: 150, fecha: new Date('2026-05-05'), usuarioId: supervisor.id },
    { maqCodigo: 'GRA-02', tipo: 'correctivo', descripcion: 'Sustitución motor giro', horaInicio: '14:00', horaFin: '18:00', duracionMin: 240, fecha: new Date('2026-05-06'), usuarioId: supervisor.id },
    { maqCodigo: 'CIN-01', tipo: 'preventivo', descripcion: 'Tensado y lubricación cinta', horaInicio: '06:00', horaFin: '07:30', duracionMin: 90,  fecha: new Date('2026-05-07'), usuarioId: operario.id },
    { maqCodigo: 'PAL-01', tipo: 'correctivo', descripcion: 'Reparación sistema hidráulico', horaInicio: '09:00', horaFin: '13:00', duracionMin: 240, fecha: new Date('2026-05-04'), usuarioId: supervisor.id },
    { maqCodigo: 'PAL-02', tipo: 'preventivo', descripcion: 'Cambio filtros y aceite', horaInicio: '07:00', horaFin: '08:00', duracionMin: 60,  fecha: new Date('2026-05-03'), usuarioId: operario.id },
    { maqCodigo: 'COM-01', tipo: 'preventivo', descripcion: 'Revisión válvulas y presión', horaInicio: '10:00', horaFin: '11:30', duracionMin: 90,  fecha: new Date('2026-05-01'), usuarioId: operario.id },
    { maqCodigo: 'GRA-03', tipo: 'predictivo', descripcion: 'Análisis vibraciones', horaInicio: '08:30', horaFin: '09:30', duracionMin: 60,  fecha: new Date('2026-04-28'), usuarioId: supervisor.id },
    { maqCodigo: 'ELE-01', tipo: 'correctivo', descripcion: 'Sustitución cangilones dañados', horaInicio: '11:00', horaFin: '15:00', duracionMin: 240, fecha: new Date('2026-04-25'), usuarioId: supervisor.id },
  ];

  for (const iv of intervencionesDemo) {
    await prisma.intervencion.create({
      data: {
        maquinariaId: maqIds[iv.maqCodigo],
        usuarioId: iv.usuarioId,
        tipo: iv.tipo, descripcion: iv.descripcion,
        horaInicio: iv.horaInicio, horaFin: iv.horaFin,
        duracionMin: iv.duracionMin, fecha: iv.fecha
      }
    });
  }
  console.log(`  ✓ ${intervencionesDemo.length} intervenciones demo creadas`);

  // Inspección demo con daños
  const mannaBuqueId = buqueIds['MANNA'];
  const inspeccionDemo = await prisma.inspeccion.create({
    data: {
      buqueId: mannaBuqueId,
      usuarioId: operario.id,
      titulo: 'Inspección llegada J1',
      fecha: new Date('2026-05-07T08:00:00'),
      zonas: {
        create: [
          { zona: 'Cubierta principal', partes: ['Escotillas'], severidad: 'MODERADO', hora: '08:15', notas: 'Deformación escotilla 3', estado: 'ABIERTO' },
          { zona: 'Sala de máquinas',   partes: ['Motor principal'], severidad: 'GRAVE', hora: '09:00', notas: 'Fuga aceite motor bbor', estado: 'ABIERTO' },
          { zona: 'Casco proa',         partes: ['Pintura', 'Estructura'], severidad: 'LEVE', hora: '10:30', notas: 'Corrosión superficial', estado: 'RESUELTO' },
        ]
      }
    },
    include: { zonas: true }
  });

  // Resolver la zona 3 de la inspección demo
  const zonaResuelta = inspeccionDemo.zonas.find(z => z.estado === 'RESUELTO');
  if (zonaResuelta) {
    await prisma.resolucion.create({
      data: {
        zonaId: zonaResuelta.id,
        tecnico: 'Ana García',
        fecha: new Date('2026-05-07T11:00:00'),
        notas: 'Aplicado tratamiento anticorrosivo zona afectada',
        usuarioId: supervisor.id
      }
    });
  }
  console.log('  ✓ Inspección demo creada');

  // Almacenes
  const alm1 = await prisma.almacen.create({ data: { nombre: 'Almacén General A', tipo: 'Recambios', ubicacion: 'Nave 1' } });
  const alm2 = await prisma.almacen.create({ data: { nombre: 'Almacén Lubricantes', tipo: 'Lubricantes', ubicacion: 'Nave 2' } });
  await prisma.almacenStock.createMany({ data: [
    { almacenId: alm1.id, item: 'Rodamiento SKF 6205',  cantidad: 12, unidad: 'ud', minimo: 4  },
    { almacenId: alm1.id, item: 'Correa dentada T10',   cantidad:  8, unidad: 'ud', minimo: 2  },
    { almacenId: alm1.id, item: 'Filtro hidráulico Cat',cantidad:  5, unidad: 'ud', minimo: 2  },
    { almacenId: alm1.id, item: 'Cable acerado Ø16',    cantidad: 60, unidad: 'm',  minimo: 20 },
    { almacenId: alm2.id, item: 'Aceite hidráulico 46', cantidad: 200, unidad: 'L', minimo: 50 },
    { almacenId: alm2.id, item: 'Grasa litio EP2',      cantidad:  40, unidad: 'kg', minimo: 10 },
    { almacenId: alm2.id, item: 'Aceite motor 15W40',   cantidad:  80, unidad: 'L', minimo: 20 },
  ] });
  console.log('  ✓ Almacenes creados');

  // Campas
  const c1 = await prisma.campa.create({ data: { nombre: 'Campa Norte',   zona: 'Zona N', capacidad: 15000 } });
  const c2 = await prisma.campa.create({ data: { nombre: 'Campa Sur',     zona: 'Zona S', capacidad: 20000 } });
  const c3 = await prisma.campa.create({ data: { nombre: 'Campa Central', zona: 'Zona C', capacidad: 10000 } });
  await prisma.campaStock.createMany({ data: [
    { campaId: c1.id, material: 'Soja',         cantidad: 8500,  unidad: 't' },
    { campaId: c1.id, material: 'Trigo',        cantidad: 3200,  unidad: 't' },
    { campaId: c2.id, material: 'Clinker',      cantidad: 12000, unidad: 't' },
    { campaId: c2.id, material: 'Carbón',       cantidad: 5500,  unidad: 't' },
    { campaId: c3.id, material: 'Fertilizante', cantidad: 4100,  unidad: 't' },
    { campaId: c3.id, material: 'Sal industrial', cantidad: 1800, unidad: 't' },
  ] });
  console.log('  ✓ Campas creadas');

  console.log('\nSeed completado correctamente.');
}

main()
  .catch(e => { console.error(e); process.exit(1); })
  .finally(() => prisma.$disconnect());
