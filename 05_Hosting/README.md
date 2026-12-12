# Despliegue de la mesa de servicio

El proyecto contiene un Dockerfile y un Blueprint de Render en `render.yaml`. La web y la API se ejecutan en el mismo contenedor Spring Boot. PostgreSQL se aloja fuera del contenedor, con acceso privado desde el servicio. Las credenciales se inyectan como variables de entorno y no están en el repositorio.

## Publicación

1. Crea un repositorio GitHub para el código ficticio del examen y comparte el acceso con el docente. El Blueprint debe quedar en la raíz del repositorio.
2. Conecta ese repositorio a Render mediante un Blueprint. Revisa los nombres de los recursos, el plan y la región antes de aplicar. El Blueprint incluye una opción de evaluación gratuita. Consulta sus límites en [Deploy for Free](https://render.com/docs/free), incluida la caducidad de PostgreSQL gratuito tras 30 días.
3. Render provee `PORT`, genera el hostname público HTTPS y suministra `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER` y `DB_PASSWORD` a partir de la base de datos. La demo inicial se carga si las tablas están vacías.
4. Comprueba la raíz, `/solicitudes` y `/api/dashboard` en el dominio HTTPS asignado. Ejecuta la colección `04_Pruebas/Ejercicio4.postman_collection.json` contra esa URL.
5. Conserva el entorno de la corrida. Reinicia el servicio desde el panel de Render sin recrear la base de datos. Ejecuta `04_Pruebas/Reinicio.postman_collection.json` con el mismo entorno y guarda ambas salidas.

## Registro de la entrega

- Repositorio y URL pública: pendientes de publicación mediante cuentas autorizadas.
- URL base de la API: raíz del servicio publicado seguida de `/api`.
- Evidencias públicas: pendientes. Las pruebas locales se documentan en `04_Pruebas`.

Para un PostgreSQL externo también se admite `DB_URL` JDBC. El proyecto incluye el esquema actualizado en `02_BaseDatos/esquema_postgresql.sql`. El uso de `DB_DDL=update` en el Blueprint inicializa esta demostración. Si ya aplicaste el esquema explícitamente, puedes usar `DB_DDL=validate`.