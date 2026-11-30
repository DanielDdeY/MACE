# Fase 3: instalador, estado al 2026-11-29

Fecha: 2026-11-29, America/Lima. Autor de los commits: ALI-SKAN.
Partida: rama `feat/instalador-pawnio`, commit bfdb881.
Actualiza [FASE3-INSTALADOR-ESTADO-20261127.md](FASE3-INSTALADOR-ESTADO-20261127.md) (pendiente 1,
«pruebas del usuario») y resume [FASE3-PRUEBAS-AMD-RYZEN3-4000.md](FASE3-PRUEBAS-AMD-RYZEN3-4000.md)
y [FASE3-TEMPERATURA-CHIP-GPU-INTEGRADA.md](FASE3-TEMPERATURA-CHIP-GPU-INTEGRADA.md).

## Resultado

Las pruebas de usuario del caso 1 (instalación normal) están hechas y el CI está en verde. Con eso
se abre el PR `feat/instalador-pawnio` → `LHM_implementado`. Los casos 2 a 4 de
[PRUEBAS-USUARIO.md](../installer/PRUEBAS-USUARIO.md), HVCI activo y «sin Internet» quedan **NO
VERIFICADOS** y no bloquean el PR.

## Cambios desde el 2026-11-27

| Commit | Cambio |
|---|---|
| 6ada29f | `UNSUPPORTED` muestra «Este equipo no tiene este sensor.» |
| 64b32ea | Temperatura del chip compartida con la CPU en gráficas integradas sin sensor (`SharedDieGpus`, solo en la vista) |
| d95a045, 980a35e, bfdb881 | Informes de las pruebas en AMD y de la temperatura del chip |

Solo Java y documentación: la DLL 1.5.0, el helper 1.1.1, el protocolo 2 y los pins no cambian.

## Pruebas del usuario

| Equipo o caso | Estado | Alcance |
|---|---|---|
| AMD Ryzen 3 4300U + Radeon integrada, sin HVCI | VERIFICADO POR EL USUARIO | Caso 1: `result=INSTALLED code=0`, PawnIO 2.2.0.0 en ejecución, temperatura de CPU visible y temperatura del chip en la GPU con `prueba-13` (capturas y log) |
| Equipos Intel, NVIDIA y otros | VERIFICADO POR EL USUARIO, declaración general | El usuario indica que funciona correctamente en equipos Intel, AMD Ryzen con gráfica integrada, NVIDIA y otros. No se enviaron modelos, capturas ni logs |
| HVCI activo | NO VERIFICADO | Sin datos del usuario |
| Caso 2: casilla desmarcada y botón «Instalar PawnIO» | NO VERIFICADO | Sin datos del usuario |
| Caso 3: reinstalar con MACE abierto | NO VERIFICADO | Sin datos del usuario |
| Caso 4: desinstalar | NO VERIFICADO | Sin datos del usuario |
| Sin Internet (código 22 esperado) | NO VERIFICADO | Sin datos del usuario |
| Recuperación de la temperatura tras instalar PawnIO sin reiniciar MACE | NO VERIFICADO | Sin cambios respecto al 2026-11-27 |

## CI

| Estado | Run | Observado |
|---|---|---|
| FALLO OBSERVADO | 46348285019, intento 1 (bfdb881) | 1 de 379: `SingleInstanceProcessTest.nativeWinnerUnaffectedBySecondNativeOrPreview` encontró `dotnet.exe` y `VBCSCompiler.exe` como descendientes del segundo proceso de prueba |
| VERIFICADO — AUTOMATIZADO | 46348285019, intento 2 (bfdb881) | 379 pruebas, 0 fallos, 1 omitida; `SingleInstanceProcessTest` 8/8 |
| VERIFICADO — AUTOMATIZADO | 46348284979, Entrega continua (bfdb881) | Artefacto `mace-instalador-prueba-14`, caduca el 2026-12-03 |

El fallo del intento 1 no viene del cambio: bfdb881 solo modificó un Markdown, y el mismo código pasó
en 980a35e y en el intento 2. La causa exacta queda **NO VERIFICADA**. `VBCSCompiler.exe` es el
servidor de compilación de .NET que sigue vivo tras compilar el helper en el mismo job. Propuesta,
sin aplicar: ejecutar `dotnet build-server shutdown` antes de las pruebas Java en
`build-and-test.yml`.

## Pendientes, en orden

| # | Tarea | Responsable | Bloquea |
|---|---|---|---|
| 1 | Revisar e integrar el PR `feat/instalador-pawnio` → `LHM_implementado` | DanielDdeY | El PR siguiente |
| 2 | PR `LHM_implementado` → `main` (35 commits de Fase 3 más este PR; simulación sin conflictos) | Usuario, revisión de DanielDdeY | Página de descargas en GitHub Pages |
| 3 | Casos 2 a 4, HVCI activo y sin Internet | Equipo | Cerrar la matriz de pruebas |
| 4 | Aviso «Reinicia Windows» tras 3010 | Agente/equipo, con aprobación | Experiencia tras reinicio |
| 5 | Avisos de terceros, revisión legal y SignPath | Mantenedor | Release pública |
| 6 | Releases `v1.0.0`, `v1.1.0-rc3` y `v1.1.0`: siguen publicadas, aunque CONTEXTO.md las da por pasadas a borrador | Mantenedor | Coherencia con la regla de releases |
