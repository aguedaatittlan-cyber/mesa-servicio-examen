# Examen de Arquitectura de Software · Mesa de servicio

Aplicación integrada en Java 17 con Spring Boot, Thymeleaf, JPA y PostgreSQL. Contiene los cuatro ejercicios en los paquetes `ejercicio1` a `ejercicio4`. La publicación HTTPS y la ejecución pública de Postman se registrarán en `05_Hosting` tras conectar las cuentas.

## Ejecución local

1. Abre `Ejercicios1a4.code-workspace` en VS Code.
2. Elige **Terminal → Run Task → Ejercicio 3 - Iniciar web**. La tarea inicia la aplicación web y la API. También puedes ejecutar `.\01_Proyecto\web.cmd` desde la raíz.
3. Abre `http://127.0.0.1:8080`. La API está en `http://127.0.0.1:8080/api`.

Requiere Java 17 o superior y Maven. En esta PC funciona con Maven de NetBeans 24. El primer arranque descarga dependencias, inicia un PostgreSQL local persistente y carga datos ficticios en una base vacía. `02_BaseDatos/README.md` describe la configuración de PostgreSQL externo.

## API del ejercicio 4

| Método | Ruta | Operación |
|---|---|---|
| GET | /api/clientes | Listar clientes |
| POST | /api/clientes | Crear cliente validado |
| GET | /api/solicitudes | Filtrar por estado, prioridad, técnico, cliente y fechas. Paginación con `page` desde 0 y `size` de 1 a 100 |
| GET | /api/solicitudes/{id} | Ver detalle con estado y versión |
| POST | /api/solicitudes | Crear con cálculo automático y encabezado `Idempotency-Key` |
| PATCH | /api/solicitudes/{id}/estado | Cambiar estado con `estadoDestino`, `version` y los datos requeridos |
| GET | /api/solicitudes/{id}/historial | Consultar historial cronológico |
| GET | /api/dashboard | Consultar los indicadores compartidos con la web |

Ejemplo de alta: `{"clienteId":1,"tipo":"SOFTWARE","equipos":6,"prioridad":"CRITICA"}`. Envía `Content-Type: application/json` e `Idempotency-Key: alta-demo-001`. La primera respuesta devuelve 201. Una repetición con los mismos datos devuelve 200 y el ID original. Si algún campo cambia con la misma clave, devuelve 409.

La clave se reserva en PostgreSQL con un índice único. La reserva, el alta de la solicitud y la respuesta original se guardan en una transacción. Una petición simultánea espera el resultado de la reserva antes de comparar la huella del contenido. Si el alta se revierte, la clave queda disponible. Una repetición devuelve la respuesta original incluso si después se editó la solicitud en la web. Las transiciones comparten el servicio MVC y mantienen el historial y el control optimista del ejercicio 3.

## Verificar

- Suite Java: `.\01_Proyecto\web.cmd pruebas`. Incluye 45 pruebas.
- Postman: importa la colección `04_Pruebas/Ejercicio4.postman_collection.json` y el entorno `04_Pruebas/Ejercicio4.postman_environment.json`. Selecciona el entorno y usa **Run collection**. Deja que la colección guarde los IDs en el entorno.
- Reinicio: detén y vuelve a iniciar la web con la misma carpeta de PostgreSQL. Ejecuta la colección `Reinicio.postman_collection.json` manteniendo los valores del entorno de la primera corrida.
- Publicación: consulta `05_Hosting/README.md`. Después del despliegue, sustituye `base_url` por la URL HTTPS sin una barra final y vuelve a ejecutar ambas colecciones.

Los resultados locales se incluyen en `04_Pruebas`. `README_Ejercicios1y2.md` y `README_Ejercicio3.md` documentan los ejercicios anteriores.
