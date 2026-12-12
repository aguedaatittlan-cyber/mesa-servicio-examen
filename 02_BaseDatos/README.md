# PostgreSQL y datos ficticios

La tarea local usa PostgreSQL 17 embebido y escribe las tablas en `01_Proyecto/datos-postgresql`. Hibernate crea o actualiza el esquema local. El generador `DatosDemostracion` se ejecuta con `APP_SEED=true` si el catálogo está vacío. Crea 12 clientes (4 corporativos), 6 técnicos (1 inactivo), 60 solicitudes (10 de cada estado) e historiales generados con el mismo servicio de transiciones de la web.

Para usar PostgreSQL externo, crea una base vacía y aplica `esquema_postgresql.sql` con una cuenta que pueda crear tablas. Configura `DB_URL`, `DB_USER`, `DB_PASSWORD`, `DB_DDL=validate` y, para la carga ficticia, `APP_SEED=true`. Ejecuta el JAR obtenido con `mvn package -DskipTests`. La aplicación se conecta con JDBC y persiste en la base indicada.

Se acepta `TEST_DB_URL` con `TEST_DB_USER` y `TEST_DB_PASSWORD` para probar contra otra instancia de PostgreSQL. Este perfil recrea sus tablas. Usa una base desechable, distinta de la base de la aplicación.