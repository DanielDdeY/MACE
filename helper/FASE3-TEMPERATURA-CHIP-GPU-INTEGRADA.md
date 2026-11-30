# Fase 3: temperatura del chip en gráficas integradas sin sensor

Fecha: 2026-11-29, America/Lima.
Partida: rama `feat/instalador-pawnio`, commit d95a045, árbol limpio.
Actualiza [FASE3-PRUEBAS-AMD-RYZEN3-4000.md](FASE3-PRUEBAS-AMD-RYZEN3-4000.md), fila «LHM no da
temperatura de la gráfica integrada» de sus decisiones.
Alcance aprobado por el usuario («opción 1»): solo Java. Sin cambios en la DLL, el helper, los
manifiestos ni el instalador.

## Resultado

En una gráfica integrada confirmada que no tiene sensor de temperatura, MACE muestra la temperatura
del chip que comparte con la CPU, con una nota que lo dice. Las alertas, la caja negra y el historial
siguen recibiendo la lectura original de la GPU (`UNSUPPORTED`). La única gráfica confirmada es la
AMD Renoir (`0x1636`), comprobada en el equipo del compañero. Con el instalador
`mace-instalador-prueba-13`, el compañero ve la temperatura del chip en la vista GPU y en el Panel
Principal (verificado por el usuario).

## Estado del informe anterior

| Afirmación | Estado |
|---|---|
| El compañero ve «Este equipo no tiene este sensor.» con el instalador `mace-instalador-prueba-12` | VERIFICADO POR EL USUARIO (capturas del Panel Principal y de la vista GPU) |
| CI de los commits 6ada29f y d95a045 (run 46325730329, JDK 22) | VERIFICADO — AUTOMATIZADO: 373 pruebas, 0 fallos, 1 omitida; `NativeProductionPolicyTest` 13/13 |
| Instalador del run 46325730427 | VERIFICADO — AUTOMATIZADO: artefacto `mace-instalador-prueba-12`, 68 MiB, caduca el 2026-12-03 |

## Cambios por archivo

| Archivo | Cambio |
|---|---|
| `domain/model/SharedDieGpus.java` (nuevo) | Lista de gráficas integradas confirmadas por ID PCI y `chipTemperature(gpu, cpu)`: solo si la GPU es `UNSUPPORTED`, comparte chip con una CPU del mismo fabricante y la temperatura de la CPU es válida |
| `presentation/viewmodel/MetricDisplay.java` | Componente `note`, solo en valores válidos; `message()` la muestra en lugar del texto del estado |
| `presentation/viewmodel/MetricMessages.java` | Texto `SHARED_CHIP_TEMPERATURE` |
| `presentation/viewmodel/GpuCardViewModel.java` | `update(gpu, cpu, secuencia)`, propiedad `sharedTemperature`; el historial sigue con la lectura original |
| `presentation/viewmodel/MainDashboardViewModel.java` | El resumen prefiere un sensor propio de GPU; si no hay, usa el chip compartido |
| `presentation/view/component/GpuCard.java` | Etiqueta «Temperatura compartida con la CPU» en lugar de «Normal» |
| `presentation/view/hud/HudPane.java` | Línea «GPU temp (chip)» |
| `test/.../SharedDieGpusTest.java` (nuevo), `MainDashboardPresentationTest.java` | 6 pruebas nuevas |

Efecto en hashes/pins: solo cambia el JAR de la aplicación. La DLL, el helper y PawnIO no cambian.

## Decisiones y diseño

- **Solo en la vista.** `ThermalAlertEvaluator` sigue evaluando la GPU con su lectura original, así
  que el mismo calor no genera dos alertas. La caja negra no guarda como «temperatura de GPU» un
  valor que no salió de un sensor de la GPU.
- **Lista explícita por ID PCI.** Que la CPU y la GPU sean AMD no basta: un Ryzen con una RX 5500 XT
  (`0x7340`) tiene dos chips. Un modelo que no esté en la lista sigue mostrando N/D.
- **Fuera de alcance:** gráficas Intel integradas (tienen su propio camino por IGCL, issue #19) y
  otros modelos AMD hasta confirmar su ID.

## Verificación

Entorno local: Temurin 25.0.3, Maven sin conexión, `JAVA_TOOL_OPTIONS=-Dnet.bytebuddy.experimental=true`
(solo para el proceso, por Mockito con JDK 25).

| Estado | Comando | Observado |
|---|---|---|
| VERIFICADO | Pruebas de dominio y presentación relacionadas (8 clases) | 39/39 |
| VERIFICADO | `mvn -o -f app/pom.xml test` | 368 pruebas: 347 correctas, 8 omitidas, 13 fallos de `NativeProductionPolicyTest` (necesita la DLL de producción, que solo se compila en Actions), 0 errores |
| VERIFICADO — AUTOMATIZADO | CI de 64b32ea y 980a35e (run 46345353063, JDK 22) | 379 pruebas, 0 fallos, 1 omitida; `SharedDieGpusTest` 4/4, `MainDashboardPresentationTest` 8/8 |
| VERIFICADO — AUTOMATIZADO | Entrega continua (run 46345353083) | Artefacto `mace-instalador-prueba-13`, 68 MiB, caduca el 2026-12-03 |
| VERIFICADO POR EL USUARIO | `prueba-13` en el Ryzen 3 4300U, Panel Principal | Temperatura CPU 50,9 °C y Temperatura GPU 50,9 °C con la nota del chip compartido |
| VERIFICADO POR EL USUARIO | `prueba-13`, vista GPU | Temperatura 51,8 °C con la nota; etiqueta «Temperatura compartida con la CPU»; uso 8,0 %; ventilador y velocidad N/D con «Este equipo no tiene este sensor.»; VRAM 0,3 / 0,5 GiB |
| NO VERIFICADO | Línea `GPU temp (chip)` del Micro-HUD en ese equipo | No se envió captura del Micro-HUD |

## Riesgos y NO VERIFICADO

| Punto | Qué falta | Quién |
|---|---|---|
| Otros modelos AMD integrados | Añadir cada ID cuando haya evidencia de un equipo real (Administrador de dispositivos → Id. de hardware) | Equipo |

ID PCI de la gráfica del compañero: **VERIFICADO POR EL USUARIO**. Id. de hardware
`PCI\VEN_1002&DEV_1636&…&REV_C4`, que coincide con el ID de `SharedDieGpus`.

Commits en `feat/instalador-pawnio`: primero el cambio de código con sus pruebas y después este
informe.
