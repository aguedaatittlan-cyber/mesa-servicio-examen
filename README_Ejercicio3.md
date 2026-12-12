# Examen de Arquitectura de Software · Ejercicios 1, 2 y 3

El proyecto integra Java 17, Spring Boot, JPA, PostgreSQL y vistas HTML con Thymeleaf. El ejercicio 4 corresponde a la API y al despliegue público.

## Arrancar el ejercicio 3 en Windows

1. Extrae el ZIP completo y abre `Ejercicios1a3.code-workspace` en VS Code.
2. Usa **Terminal → Run Task → Ejercicio 3 - Iniciar web**. Si abriste la carpeta que contiene el archivo de espacio de trabajo, ejecuta `.\01_Proyecto\web.cmd` en su terminal. Desde `01_Proyecto` el comando es `.\web.cmd`.
3. Cuando la terminal indique que arrancó, abre `http://127.0.0.1:8080` en tu navegador. Mantén la terminal abierta. Para detenerlo, pulsa Ctrl+C.
4. Para repetir las pruebas, usa **Ejercicio 3 - Pruebas integradas** o `.\web.cmd pruebas` desde `01_Proyecto`.

El script detecta Maven en PATH o en NetBeans 24 y el JDK instalado. El primer arranque descarga dependencias y los binarios de PostgreSQL 17. Los datos de la aplicación se guardan en `01_Proyecto/datos-postgresql` y se reutilizan en reinicios. Los tests crean una instancia temporal separada. Si el puerto 8080 está ocupado, define `PORT` antes de iniciar la web.

También puedes usar un PostgreSQL independiente. Consulta `02_BaseDatos/README.md` para el esquema, la configuración y la carga de prueba. `README_Ejercicios1y2.md` documenta los ejercicios anteriores y sus tareas.

## Qué revisar

| Pantalla | Verificación |
|---|---|
| Dashboard | Total, distribución por estado, urgentes y críticas abiertas, ingresos por resueltas y carga por técnico consultados en PostgreSQL. |
| Clientes y técnicos | Alta, consulta, edición y eliminación. El documento es único y no se elimina un registro vinculado. |
| Solicitudes | Página de 10 elementos, orden descendente por fecha y filtros combinados por estado, prioridad, cliente, técnico y fechas. Los filtros aplican los días de Lima. |
| Detalle | Costo calculado en servidor, versión optimista, técnico asignado e historial transaccional. Las solicitudes resueltas y canceladas quedan bloqueadas para edición o eliminación. |

## Diseño

- `ejercicio3.web` expone los controladores MVC y convierte las solicitudes del navegador en formularios específicos. `ejercicio3.servicio` valida entradas y orquesta las reglas. `ejercicio3.repo` usa repositorios de Spring Data. `ejercicio3.entidad` mapea las cuatro tablas.
- El costo se calcula con `ejercicio1.Calculadora` y usa la clasificación del cliente en el momento del alta. El flujo reconstruye el contexto de State del ejercicio 2. El evento de transición alimenta el historial persistente. La notificación simulada usa el Adapter y se envía después del commit mediante un suscriptor transaccional.
- El cambio verifica la versión aportada y JPA comprueba `@Version` al actualizar. La actualización y el historial comparten la transacción. Si falla la inserción del historial, se revierte el estado.
- Los repositorios contienen más de cuatro métodos derivados, entre ellos `existsByDocumento`, `existsByDocumentoAndIdNot`, `findByActivoTrueOrderByNombreAscIdAsc`, `existsByClienteId`, `existsByTecnicoId` y `findBySolicitudIdOrderByFechaCambioAscIdAsc`. Los filtros dinámicos se construyen con una especificación JPA.
- El ZIP incluye evidencia de las pruebas y el SQL para una instalación independiente. El arranque local carga 12 clientes (4 corporativos), 6 técnicos (1 inactivo), 60 solicitudes (10 por estado) y sus transiciones. La demostración está destinada a localhost. El acceso público y la configuración del hosting quedan para el ejercicio 4.
