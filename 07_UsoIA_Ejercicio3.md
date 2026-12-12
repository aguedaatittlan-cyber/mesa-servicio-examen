# Bitácora de uso de IA · Ejercicio 3

Codex leyó el enunciado y reutilizó el cálculo y las reglas de transición de los ejercicios anteriores. Generó el proyecto Spring Boot, repositorios JPA, formularios y vistas Thymeleaf, el esquema PostgreSQL, los datos ficticios y las pruebas de integración. Para ejecutar en Windows se preparó una tarea de VS Code que lanza Maven y PostgreSQL 17 local.

La primera versión de los binarios nativos de PostgreSQL falló al iniciar en Windows. Se actualizó el paquete de binarios y se verificó nuevamente sobre PostgreSQL real. Las pruebas incluyen rollback ante una restricción SQL, dos cambios concurrentes con la misma versión, una versión ya obsoleta, filtros combinados y validaciones del servidor. La revisión se hizo desde la terminal.
