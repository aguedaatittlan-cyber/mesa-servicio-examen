# Examen de Arquitectura de Software · Ejercicios 1 y 2

Entrega parcial en Java 17 y JUnit 4.13.2. El código del ejercicio 1 se conserva en `ejercicio1` y se reutiliza desde el paquete `ejercicio2`. La aplicación web y la persistencia corresponden a los ejercicios posteriores.

## Ejecución en VS Code

Extrae el ZIP completo y abre `Ejercicios1y2.code-workspace` con **File → Open Workspace from File**. También puedes abrir directamente `01_Proyecto` con **File → Open Folder**.

- **Terminal → Run Task → Ejercicio 2 - Flujo de atencion** ejecuta el recorrido de demostración. Termina en RESUELTA, con cinco eventos y un costo de S/ 360.70.
- **Terminal → Run Task → Ejercicio 2 - Pruebas JUnit** ejecuta 15 pruebas del nuevo flujo.
- **Ctrl + Shift + B** conserva la calculadora interactiva del ejercicio 1.

Desde la terminal integrada de Windows situada en `01_Proyecto` puedes ejecutar:

    .\ejercicio.cmd flujo
    .\ejercicio.cmd pruebas2
    .\ejercicio.cmd pruebas

El último comando ejecuta las 29 pruebas integradas. El script usa JDK 22 y los JAR de JUnit y Hamcrest instalados con NetBeans 24 cuando están disponibles. En otra PC usa JDK 17 o superior y configura `JUNIT_LIB` o habilita Maven en PATH. Con Maven también se puede ejecutar `mvn test` desde `01_Proyecto`.

## Ejercicio 2 · Decisiones de diseño

**Adapter.** `Notificador` es el contrato propio de la aplicación. `AdaptadorNotificador` delega en `NotificadorLegacy.enviar`, que conserva el código del examen. `NotificacionCliente` recibe el contrato por constructor y las pruebas demuestran su sustitución por una implementación en memoria.

**State.** `SolicitudAtencion` es el contexto. Delega las acciones a `EstadoSolicitud`. Las seis clases concretas declaran únicamente las acciones que aceptan y aplican sus condiciones. Las acciones restantes se rechazan con `IllegalStateException`. La falta de un dato obligatorio en una acción permitida da `IllegalArgumentException`.

| Estado actual | Destino y condición |
|---|---|
| REGISTRADA | ASIGNADA con técnico o CANCELADA con motivo |
| ASIGNADA | EN_ATENCION con técnico asignado o CANCELADA con motivo |
| EN_ATENCION | RESUELTA con diagnóstico o EN_ESPERA con motivo |
| EN_ESPERA | EN_ATENCION con observación, conservando el técnico |
| RESUELTA | Terminal |
| CANCELADA | Terminal |

**Observer.** Una transición validada genera un único evento inmutable con el ID de solicitud, estado anterior, estado nuevo, fecha y detalle. El contexto entrega ese evento a los dos suscriptores del ejemplo. `NotificacionCliente` lo traduce en un aviso mediante el Adapter y `Auditoria` lo guarda en memoria. Los rechazos conservan el estado y no publican. El contexto elimina registros repetidos del mismo suscriptor. Si un suscriptor falla, se intenta entregar a los demás y el comando devuelve los fallos de entrega. La auditoría se pierde al cerrar el programa y la notificación es simulada. La persistencia y la frontera transaccional se desarrollan en el ejercicio 3.

**Integración.** `ServicioAtencion.registrar` obtiene el desglose de la `Calculadora` del ejercicio 1. La solicitud mantiene ese desglose durante su ciclo de vida.

## Pruebas y evidencias

Las 15 pruebas incluyen flujo completo, espera y reanudación, cancelación desde ambos estados permitidos, diagnóstico ausente, técnico ausente, salto inválido, repetición, ambos estados terminales, campos obligatorios, delegación del Adapter, suscriptor duplicado y fallo de entrega. También comprueban el costo, la fecha, los datos del evento y la ausencia de avisos o registros de auditoría en los rechazos.

- `03_Diagramas/UML_Ejercicio2.pdf` contiene los diagramas de clases y de secuencia.
- `04_Pruebas` contiene las salidas de JUnit y las demostraciones.
- `06_Informe.pdf` y `07_UsoIA.pdf` corresponden al ejercicio 1. Esta sección y la bitácora complementaria documentan el ejercicio 2.
