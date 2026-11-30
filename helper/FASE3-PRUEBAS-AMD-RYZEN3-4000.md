# Fase 3: pruebas de usuario en AMD Ryzen 3 4000 + Radeon Graphics

Fecha: 2026-11-29, America/Lima.
Partida: rama `feat/instalador-pawnio`, commit 75ae009, árbol limpio.
Actualiza la fila «AMD Ryzen + Radeon» de [PRUEBAS-USUARIO.md](../installer/PRUEBAS-USUARIO.md)
y el estado de [FASE3-INSTALADOR-ESTADO-20261127.md](FASE3-INSTALADOR-ESTADO-20261127.md).
Alcance: diagnóstico del código y, con aprobación del usuario, el texto del estado `UNSUPPORTED`.

## Resultado

Un compañero probó el instalador en una laptop AMD Ryzen 3 serie 4000 con gráfica integrada
AMD Radeon Graphics. El instalador instaló PawnIO sin errores y la temperatura y el uso de la CPU
funcionan. La vista GPU muestra uso y VRAM, y deja en N/D la temperatura y el ventilador. Los dos
N/D son correctos: LibreHardwareMonitor no expone ni temperatura ni ventilador para esa gráfica
integrada. La potencia no se muestra en la ventana principal aunque LHM la entrega para la CPU.

## Observado (VERIFICADO POR EL USUARIO, por captura)

| Lectura | MACE muestra |
|---|---|
| Cabecera | `DLL 1.5.0 (ABI 1.5)`, datos reales, proveedor `AMD · LibreHardwareMonitor` |
| Estado de la tarjeta | `N/D: No soportado` (es el estado de la temperatura, `GpuCard.refreshStatus`) |
| Temperatura | N/D, «La lectura no está disponible.» |
| Uso | 5,0 % |
| Ventilador / velocidad del ventilador | N/D, «La lectura no está disponible.» |
| VRAM usada / total | 0,4 GiB / 0,5 GiB |

Segunda captura, vista CPU y Micro-HUD:

| Lectura | MACE muestra |
|---|---|
| Fabricante / proveedor | AMD / LibreHardwareMonitor |
| Temperatura CPU | 45,6 °C; estado térmico «Normal»; máximo 50,1 °C y promedio 47,2 °C en 30 sondeos |
| Uso CPU | 41,2 % |
| Micro-HUD | CPU 41,2 % y 45,6 °C, GPU 4,0 % y temperatura N/D, RAM usada 12,3 GiB |

**Temperatura de CPU en AMD Ryzen 3 4000: VERIFICADO POR EL USUARIO.**
Deducción a partir del código, no comprobada en el equipo: PawnIO estaba en ejecución, porque
`SensorSampler` devuelve `NoProvider` en todas las lecturas de CPU si el controlador no está en
`Running`.

Tercera captura, PowerShell como administrador (caso 1 de [PRUEBAS-USUARIO.md](../installer/PRUEBAS-USUARIO.md),
instalación normal):

| Comprobación | Resultado |
|---|---|
| Windows | `Microsoft Windows NT 10.0.26300.0` |
| HVCI (`SecurityServicesRunning`) | `0`: integridad de memoria **no** activa |
| `pawnio.log` | `mace-pawnio-setup v1.0.0 mode=install detect=COMPATIBLE version=2.2.0.0 hash=ok signature=ok child=0 child_pid=… elapsed_ms=1453 result=INSTALLED code=0` |
| `Get-Service PawnIO` | `Running` |

**Caso 1 en AMD Ryzen 3 4000, sin HVCI: VERIFICADO POR EL USUARIO.** El coordinador comprobó el hash
y la firma del setup de PawnIO 2.2.0.0, lo instaló en 1,5 s sin pedir reinicio (código 0, no
3010), el servicio quedó en ejecución y MACE muestra la temperatura de la CPU. Esto confirma la
deducción anterior sobre PawnIO. El mensaje final del instalador no se anotó; el log cubre su
resultado.

**Potencia de CPU y GPU: NO VERIFICABLE desde la ventana principal.** `MainDashboardViewModel` y
`GpuCardViewModel` calculan la potencia (`cpuPowerDisplay`, `power`), pero ninguna vista la
enlaza: la vista CPU solo tiene temperatura y uso, y `GpuCard` no tiene tarjeta de potencia. Solo
puede verse en el Micro-HUD si se activa el campo de potencia. [PRUEBAS-USUARIO.md](../installer/PRUEBAS-USUARIO.md)
pide anotarla, así que la guía y la interfaz no coinciden.

Cuarta captura, LibreHardwareMonitor como administrador en el mismo equipo (versión no indicada):

| Dispositivo | Sensores que expone LHM |
|---|---|
| AMD Ryzen 3 4300U with Radeon Graphics | Voltajes; potencias `Package` (2,8 W, máx. 11,5 W) y por núcleo (SMU); relojes; **una sola temperatura: `Core (Tctl/Tdie)`** (50,6 °C, máx. 54,4 °C) |
| AMD Radeon(TM) Graphics | Relojes; carga `GPU Core` y D3D; `Fullscreen FPS`; memoria (`GPU Memory Used` 358 MB, `GPU Memory Total` 512 MB). **Sin temperaturas, sin ventiladores y sin potencia** |

**Causa del N/D de temperatura de GPU: VERIFICADO POR EL USUARIO.** LHM no expone ninguna temperatura
para la gráfica integrada de este equipo (caso 1 de abajo), así que el N/D de MACE es correcto y no
es un fallo de `SensorSampler`. Límite: no se indicó la versión de LHM; si no es 0.9.6, la
conclusión vale para esa versión.

También queda confirmado:
- La temperatura de CPU de MACE sale de `Core (Tctl/Tdie)`, el respaldo de `SensorSampler`, porque
  este Ryzen no tiene «CPU Package» de temperatura.
- LHM ofrece la potencia de la CPU (`Package`, uno de los nombres que busca `SensorSampler`), pero
  MACE no la muestra en la ventana principal (ver arriba).
- VRAM de MACE (0,4 / 0,5 GiB) coincide con LHM (358 / 512 MB).

## Diagnóstico

`helper/Mace.Lhm.Helper/SensorSampler.cs` busca cada lectura de GPU por nombre exacto de
sensor en LHM 0.9.6:

| Lectura | Sensor LHM buscado | Si no existe |
|---|---|---|
| Temperatura | `Temperature` «GPU Core» | `Unsupported` → «No soportado» |
| Ventilador (RPM) | `Fan` «GPU Fan» | `Unsupported` |
| Ventilador (%) | `Control` «GPU Fan» | `Unsupported` |

Las tres lecturas en N/D llegaron como `UNSUPPORTED`: LHM no expuso en ese equipo un sensor con
esos nombres. No hubo fallo de lectura (`READ_FAILED`) ni falta de proveedor.

- **Ventilador: correcto.** La Radeon Graphics de un Ryzen serie 4000 está dentro del mismo chip
  que la CPU y no tiene ventilador propio. `MetricState.UNSUPPORTED` ya documenta este caso
  («iGPU sin ventilador»). El texto mostrado («La lectura no está disponible.») no lo explica.
- **Temperatura: correcto.** Había dos causas posibles: (1) LHM no ofrece temperatura para esta
  gráfica integrada, o (2) la ofrece con otro nombre y MACE no la encuentra. La captura de LHM
  confirma la causa 1.
- **VRAM total 0,5 GiB: coherente.** Es la memoria reservada para la gráfica integrada; además
  usa RAM compartida del sistema.

## Riesgos y NO VERIFICADO

| Punto | Qué falta | Quién |
|---|---|---|
| Potencia de CPU y GPU | Una tarjeta de potencia en las vistas CPU y GPU, o activar el campo en el Micro-HUD | Presentación (Dev 4), con aprobación |
| PawnIO con HVCI activo | Este equipo tiene HVCI desactivado; hace falta otro equipo con integridad de memoria activa | Equipo |
| Casos 2 a 4 (casilla desmarcada y botón, reinstalar, desinstalar) y resto de la matriz | No se ejecutaron en este equipo | Equipo |

## Procedimiento del usuario

Completado en este equipo: capturas de MACE, comandos del caso 1 y captura de LibreHardwareMonitor
(descargado y ejecutado por el compañero, no por el agente). Pendiente en otros equipos: las filas
de la tabla anterior.

## Cambios por archivo (aprobado por el usuario: solo el mensaje)

| Archivo | Cambio | Efecto en hashes/pins |
|---|---|---|
| `app/src/main/java/com/mace/presentation/viewmodel/MetricMessages.java` | `UNSUPPORTED` muestra «Este equipo no tiene este sensor.»; los demás estados sin cambios | Ninguno: solo Java, sin tocar la DLL, el helper ni los manifiestos |
| `app/src/test/java/com/mace/presentation/viewmodel/SensorReasonTest.java` | Prueba `unsupportedSaysTheDeviceHasNoSensor` | Ninguno |

Límite: el helper también devuelve `Unsupported` cuando no puede asociar la GPU a un PCI único o
cuando hay dos sensores con el mismo nombre. En esos casos raros, el mensaje simplifica la causa.

## Verificación

Entorno local: Temurin 25.0.3, Maven sin conexión (`-o`), sin MACE ni helper abiertos.

| Estado | Comando | Observado |
|---|---|---|
| VERIFICADO | `mvn -o -f app/pom.xml test` | 362 pruebas: 338 correctas, 8 omitidas, 13 fallos y 3 errores |
| Causa de los 13 fallos | `NativeProductionPolicyTest` | «Build the production native regression first»: necesita la DLL de producción, que solo se compila en Actions (no hay MSVC local). No relacionado con el cambio |
| Causa de los 3 errores | `MaceApplicationStopTest`, `HudPaneTest` | Mockito no puede modificar clases con el JDK 25 local. Con `-Dnet.bytebuddy.experimental=true` pasan: 17/17 junto con `SensorReasonTest` y `SensorCardLayoutTest` |
| NO VERIFICADO | CI con JDK 22 y regresión de producción | Requiere push a la rama |

## Decisiones necesarias

| Caso | Opción recomendada | Cambio |
|---|---|---|
| LHM no da temperatura de la gráfica integrada | Mostrar N/D con un motivo claro. Opcional: en gráficas integradas AMD, mostrar la temperatura del chip de la CPU (en este equipo funciona: 45,6 °C) con la etiqueta «Temperatura del chip (compartida con la CPU)» | Presentación; necesita aprobación |
| Potencia sin mostrar | Añadir la tarjeta «Potencia» a las vistas CPU y GPU con los datos que el modelo ya calcula | Presentación; necesita aprobación |
| Mensaje de `UNSUPPORTED` | **Aplicado** (ver «Cambios por archivo») | Solo Java, sin pins |

El usuario eligió solo el cambio del mensaje; la tarjeta de potencia y la temperatura del chip en
la GPU quedan sin aplicar. Commits en `feat/instalador-pawnio`: primero el cambio del mensaje con
su prueba y después este informe.
