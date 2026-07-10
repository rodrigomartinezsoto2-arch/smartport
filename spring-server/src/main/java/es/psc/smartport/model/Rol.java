package es.psc.smartport.model;

/**
 * Roles del sistema. Coincide con el tipo enum nativo de PostgreSQL `rol`
 * y con el enum Rol del backend Node/Prisma (OPERARIO, SUPERVISOR, ADMIN).
 */
public enum Rol {
  OPERARIO,
  SUPERVISOR,
  ADMIN
}
