# Parte 2 — validación comunicada por el usuario

Fecha: 2026-12-01. Registro documental posterior a PARTE2-RESULTADOS.md.
No se han ejecutado nuevas pruebas ni modificado código en esta revisión.

## Evidencia comunicada

El usuario informa que todos los tests pasaron y devolvieron código 0.
No adjunta salida detallada: no se atribuyen conteos por prueba, consola,
versiones de herramientas o valores medidos adicionales.

Sobre la ventana del modo C NATIVO CPU/RAM, confirma expresamente:

> Solo temperatura/potencia CPU y GPU; uso CPU y RAM sí aparecen.

| Requisito | Estado y alcance |
|---|---|
| Ejecución de los tests | VERIFICADO POR EL USUARIO: éxito y código 0 comunicados; sin salida detallada para cotejar cada caso |
| Uso CPU y RAM en la UI nativa | VERIFICADO POR EL USUARIO: aparecen |
| Temperatura/potencia CPU y métricas GPU en N/A | Comportamiento esperado de parte 2: estas lecturas no están implementadas en C todavía |
| Cierre de la ventana y HUD, duración o continuidad de actualización | NO VERIFICADO por esta comunicación; no se extrapola del código 0 de los tests |
| Sensores C de parte 3, suspensión y otras GPU | NO VERIFICADO; no implementados ni probados por esta comunicación |

## Explicación de la pantalla

Por lectura de MainDashboardController.configureHome(), las tarjetas principales
de CPU y GPU representan **temperatura**. No representan uso. En parte 2 es
esperado que ambas estén en N/D. configureCpu() tiene una tarjeta separada
**Uso CPU**; la memoria tiene su sección RAM.

La aclaración del usuario no demuestra una regresión de CPU/RAM. No se deben
rellenar estas tarjetas con porcentajes o datos de otra fuente para ocultar N/D.

## Continuación

Temperatura CPU, RAPL y sensores NVIDIA corresponden a la parte 3 del plan.
No se inicia esa parte por esta aclaración. La demo Java habitual conserva
sus lecturas y su comando --real. La falta de soporte de uso y ventilador en
la NVIDIA previamente probada no se resolverá únicamente cambiando Java por C.
