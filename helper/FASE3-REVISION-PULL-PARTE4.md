# Revisión del pull — Parte 4: contraste del tracker

Fecha: **2026-11-29**, America/Lima. Partida **6c2e51c**, LHM_implementado;
árbol seguido e índice limpios. Los informes de Partes 2 y 3 ya existían sin
seguimiento y se preservan sin editar ni incluirlos en este commit.

## Resultado

Se revisaron **B01–B24 y CI** contra los informes de Partes 1–3 y la evidencia
privada de cierre de Parte 3. **Una fila actualizada: B14, cubierto parcialmente**.
**Cero puntos cerrados y cero pendientes nuevos.** Se mantienen 7 puntos B
resueltos y 17 abiertos, además de CI parcialmente cubierto por configuración.

El avance nuevo es limitado: un clon local independiente, cuya ruta completa
contiene espacios, permitió compilar y probar helper y nativo del producto
actual. **No se ejecutaron los comandos README ni Java**. No acredita un
bootstrap desde Git en otro equipo, caché frío, UI o la candidata migrada.

Fuente probada **6c2e51c**, con producto de **73918ec**: helper **105/105**,
CTest **76/76 y 77/77**, protección **PASS**, auditoría **181/0**; consola
normal, sin red. Esto es evidencia de Parte 3, no pruebas repetidas en Parte 4.
El clon está bajo `native/build/revision-pull-parte3-20261129-01/source`.
Su `evidence/closing-summary.json` y registros por caso permanecen privados e
ignorados. La explicación pública está en FASE3-REVISION-PULL-PARTE3.md.

## Contraste por punto

| Punto | Decisión documental y alcance |
|---|---|
| B01 | Sin cambio: MIT aplicado solo en la candidata histórica. El pull no integra sus metadatos. |
| B02 | Sin cambio: avisos aún borrador; no hay payload final auditado. |
| B03 | Sin cambio: base jurídica provisional; no se reauditan filas históricas sustituidas. |
| B04 | Sin cambio: excluir Mono no acredita su licencia histórica. |
| B05 | Sin cambio: se conserva la confirmación anterior de cuatro ensayos físicos con 0, sin ampliarla. |
| B06 | Sin cambio: detector corregido previamente, no por este pull. |
| B07 | Sin cambio: motivos ya incorporados; no reaplicar el parche. |
| B08 | Sin cambio: exclusión en candidata histórica; el clon sin parches conserva Mono. |
| B09 | Sin cambio: herramientas Java aisladas verificadas anteriormente; no se ejecutan ahora. |
| B10 | Sin cambio: Java/JUnit y compatibilidad visual de la migración no se verificaron. |
| B11 | Sin cambio: coordenadas intactas; el faltante offline de Surefire sigue abierto. |
| B12 | Sin cambio: la candidata histórica tiene construcción parcial, sin imagen; la base requiere decisión B24. |
| B13 | Sin cambio: la regresión nueva usa el producto sin migrar. No completa la regresión de la candidata. |
| B14 | **cubierto parcialmente**: clon con espacios y compilación/pruebas helper-nativo; README y Java siguen NO VERIFICADOS. Única fila modificada. |
| B15 | Sin cambio: no se aporta revisión jurídica de terceros ni un nuevo payload candidato. |
| B16 | Sin cambio: no se consultó SignPath; Inno y terceros no quedan admitidos por un workflow. |
| B17 | Sin cambio: no hay nueva designación ni dictamen de revisor. |
| B18 | Sin cambio: se conserva la confirmación anterior del usuario, sin consultar releases. |
| B19 | Sin cambio: no se acredita cuenta/configuración/admisión SignPath. |
| B20 | Sin cambio: escaneo estático no es captura dinámica ni declaración integral de privacidad. |
| B21 | Sin cambio: no se ensayan hardware, HVCI, VM limpia, 3010 ni recuperación física de PawnIO. |
| B22 | Sin cambio: se mantiene el riesgo de privacidad y escritura de HardwareReport; no se ejecuta ni se corrige. |
| B23 | Sin cambio: flujo de instalador/publicación pendiente de revisión; Actions remoto NO VERIFICADO. |
| B24 | Sin cambio: ocho archivos parcheados compatibles textualmente, pero la candidata no incorpora el Java/empaquetado del pull. No se elige una base. |
| CI | Sin cambio: configuración **cubierta parcialmente** por f75aa781/757417ac/73918ec. Suites locales no acreditan ejecuciones de GitHub Actions ni sus permisos/variables reales. |

## Historia y commit documental

El pull 28a477e → 73918ec **no modificó el tracker**. El commit documental
anterior **6c2e51c** ya registró CI parcial y B22–B24. Se conserva; no se
reescribe ni se presenta como producto del colaborador. Las notas anteriores
sobre filas históricas conservadas describen aquella actualización; esta
Parte 4 introduce la excepción explícita B14 y conserva las otras 23 filas.

Este subpaso tiene **un commit adicional exclusivamente documental**, limitado
a la fila B14 y este informe. No incluye los informes sin seguimiento de
Partes 2/3, logs, índices, TXT ni producto. El hash resultante se comunica al
cerrar; no se introduce un hash autorreferente en el documento.

Comprobación previa al commit: diff exacto de una fila del tracker, 23 filas
idénticas, CI idéntico, privacidad del texto sin coincidencias de rutas de
perfil, correos, SID o hashes completos; archivos preexistentes preservados.
No se ejecutan nuevas suites: es una actualización documental de evidencia.

## Límites y siguiente decisión

**NO VERIFICADO:** README/Java, imagen nueva, administrador, UI, hardware,
recuperación física, CI remoto, firmas y conformidad jurídica. El aprobado de
las suites nativas no cierra ninguno de esos puntos ni aprueba un merge.

No se modifican el producto, la candidata, la imagen, contratos congelados,
servicios, registro o remoto. Sin red, descargas, procesos de prueba ni push.
Se detiene aquí. Siguen pendientes la decisión sobre base/cobertura de la
candidata y las autorizaciones del suplemento Maven; no se retoman Etapa 4,
3.2 ni 3.3.
