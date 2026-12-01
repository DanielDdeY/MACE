# Linux demo — Paso 0: inventario de acoplamientos

Fecha: **01/12/2026**, America/Lima. Base: **479b855**, rama **linux/demo**.
El usuario confirmó usar el HEAD actual, conservando los cambios de su
compañera, en lugar de partir literalmente del punto histórico `29bf2b0`.

**Alcance:** inspección estática del código y metadatos locales. Solo se creó
la rama y documentación nueva bajo `linux/`; no se modificaron fuentes,
configuraciones, contratos, informes existentes ni el punto de guardado.
No hubo compilación, pruebas, descargas, servicios, instalaciones o acceso a Mint.
**Parada:** no avanzar al Paso 1 hasta la decisión del usuario sobre el enfoque.

## 1. Resultado y recomendación

**Recomendación: B para CPU/RAM/sensores de archivos, con un adaptador NVML
pequeño mediante Java FFM para NVIDIA.** No requiere portar la DLL ni compilar C.

La interfaz `HardwareSensorsPort` es reutilizable: la implementan tanto
`FfmSensorsAdapter` como `MockSensorsAdapter`. El panel y el Micro-HUD consumen
el mismo `MonitoringSnapshot`, no llaman directamente al sensor.

**Bloqueo encontrado por lectura:** `MaceApplication.init()` llama siempre a
`WindowsSingleInstance.acquire()` antes de seleccionar modo real o Preview.
Esta clase intenta cargar `kernel32.dll` y `advapi32.dll`. Si falla, devuelve
UNAVAILABLE y `start()` muestra un aviso y sale antes de crear el dashboard.
Por tanto, el Preview actual no constituye todavía un arranque Linux.

Para reducir conflictos de merge propongo una entrada y composición Linux
independientes, reutilizando dominio, servicios, FXML, estilos y controladores.
Un POM de demo separado bajo `linux/` puede seleccionar las fuentes compartidas,
los recursos y el perfil Linux sin modificar `app/pom.xml`. No debe usar ese
POM de tipo JAR como parent Maven: sería una receta incorrecta.

La composición Linux no debe pasar por `InfrastructureAdapters.nativeOrThrow()`
ni presentar datos reales como mocks: hoy `isNative()` significa «hay DLL
Windows», y varios caminos suponen que, de lo contrario, existe `mockScenario`.
Para la demo, usar puertos explícitos y `NoOpBlackboxSink` en la composición nueva.

## 2. Inventario Java y presentación

Rutas de esta tabla relativas a `app/src/main/java/com/mace/`.
**VERIFICADO** significa inspección de la implementación, no ejecución en Mint.

| Archivo o grupo | Dependencia o acoplamiento actual | Acción propuesta en Linux |
|---|---|---|
| `presentation/MaceLauncher.java`, `MaceApplication.java` | Entrada Windows; reserva instancia antes de Preview; modo NATIVE predeterminado; mensajes DLL y composición LHM/PawnIO | Entrada Linux nueva, sin alterar las existentes; reutilizar la UI mediante composición propia |
| `presentation/WindowsSingleInstance.java` | FFM directo a KnownDLLs Win32, SID, token, sesión, SDDL y mutex `Local\\...` | No invocar; omitir instancia única en demo y documentarlo, o bloqueo por archivo en fase posterior |
| `infrastructure/InfrastructureAdapters.java` | Factory solo NATIVE/MOCK/AUTO; producción exige DLL; `isNative()` condiciona descripción, mocks y caja negra | Composición Linux nueva; no confundir «sin DLL» con «simulado» |
| `infrastructure/nativebridge/NativeFunctions.java` | Enlace de los exports CP_* y ABI de la DLL Windows | No cargar en demo Linux; FFM de NVML separado del puente CP_* |
| `NativeLibraryLocator.java`, `NativeLibraryIntegrity.java`, `NativeLoadProfile.java` en ese paquete | Búsqueda de biblioteca, propiedades y entorno, pins y perfil filtrado al compilar | Conservar intactos; desarrollo Linux con metadatos propios, sin relajar producción Windows |
| `NativeLayouts.java`, `WideStrings.java`, `V2Records.java`, `NativeApi.java` | Registros V2, UTF-16 de wchar_t Windows, tamaños y símbolos CP_* | No usar para llamar NVML Linux; sus layouts y contratos se conservan |
| `FfmSensorsAdapter.java`, `TelemetryInitialization.java` | Inicialización y polling CP_*, enumeración GPU por LUID | Sustituir por proveedor Linux de `HardwareSensorsPort` |
| `FfmProcessAdapter.java`, `NativeBlackboxRing.java` | Identidades/handles Windows, procesos y anillo de la DLL | No usar; procesos Linux separados y caja negra sin persistencia para demo |
| `NativeCodes.java`, `NativeStatus.java`, `AbiInfo.java`, `AbiRequirements.java`, `NativeAbiVerifier.java`, `NativeLibraryException.java` | Identificadores/diagnóstico del contrato nativo; verifier orientado a DLL | Conservar; no reutilizar códigos reservados ni afirmar compatibilidad CP_* Linux |
| `infrastructure/mock/MockSensorsAdapter.java`, `MockScenario.java` | Sensores simulados detrás de la interfaz correcta | Reutilizar solo en Preview; dejar siempre visible que es simulación |
| `infrastructure/mock/MockProcessAdapter.java` | Procesos simulados y rutas ficticias con formato Windows | Pueden mantenerse en Preview como ficción; no usarlos como procesos reales Linux |
| `domain/port/out/HardwareSensorsPort.java` | Interfaz reutilizable; documentación de adaptadores todavía habla de LUID/DXGI | Implementar sin modificar el puerto; mapear GPU Linux de forma consistente durante la sesión |
| `domain/port/out/ProcessLifecyclePort.java`, `domain/model/ProcessIdentity.java` | Enumeración, memoria, cierre e inspección de ventanas; identidad PID + FILETIME | Adaptador Linux separado; conservar identidad completa; acciones sin implementación deben fallar explícitamente, nunca simular éxito |
| `domain/service/SystemProcessGuard.java` | PID protegidos 0 y 4 propios de Windows, además del propio proceso | No reutilizar como protección suficiente para terminar procesos Linux; dejar esa acción fuera de la primera demo |
| `domain/model/ProcessQueryStatus.java`, `ProcessSampleResult.java`, `ResponsivenessResult.java`, `TerminationAttempt.java`, `TerminationOutcome.java`, `ResponsivenessOutcome.java`, `application/usecase/TerminationResult.java` | Campos y textos de errores/ventanas Windows | Mantener los tipos; inspección de ventanas y cierre no soportados no deben aparentar equivalencia en Linux |
| `domain/model/GpuAdapterId.java`, `GpuAdapter.java` | ID con semántica LUID/flags DXGI en Windows | Mapa Linux interno de adaptadores PCI/DRM a IDs de sesión; no llamar LUID real al identificador generado |
| `domain/model/SensorProvider.java`, `CpuReading.java`, `SystemMemoryReading.java`, `PowerScope.java` | IDs de proveedores Windows/V2 y comentarios Windows; ámbitos físicos específicos | Preservar IDs/ordinales; identificar la fuente Linux sin inventar proveedor Windows ni usar valores reservados |
| `domain/model/MetricState.java`, `MetricReading.java`, `LongMetricReading.java`, `GpuReading.java` | Validez individual ya reutilizable; GPU puede tener unas métricas válidas y otras no | Reutilizar VALID/UNSUPPORTED/ACCESS_DENIED/WARMING_UP/READ_FAILED por métrica |
| `application/usecase/PollSystemMetricsService.java`, `MonitoringService.java` | Bucle 1 Hz, puertos hardware/procesos y sink de caja negra obligatorios | Reutilizar con hardware Linux, adaptador de procesos honesto y sink no persistente; un solo sondeo compartido |
| `infrastructure/pawnio/PawnIoInstaller.java`, `presentation/view/PawnIoInstallAction.java` | `jpackage.app-path`, EXE coordinador, setup y ProgramData | No instanciar en Linux; inyectar acción vacía al controlador |
| `presentation/view/MainDashboardController.java` | UI reutilizable; errores de procesos mencionan Windows/Win32; caja negra y HUD se crean siempre | Reutilizar constructor sin PawnIO; no habilitar acciones Windows; considerar retoque por SO solo si hace falta y avisar antes |
| `presentation/viewmodel/MainDashboardViewModel.java`, `GpuCardViewModel.java` | Etiquetas de proveedor; tolerancia WARMING_UP; snapshot compartido | Reutilizar; resolver procedencia Linux sin falsear el proveedor ni cambiar semántica Windows |
| `presentation/viewmodel/MetricMessages.java` | Mensajes de estados 9–16 propios del helper/PawnIO | No emitirlos desde sensores Linux; usar estados generales de indisponibilidad |
| `domain/model/SharedDieGpus.java` | Fallback de presentación limitado a AMD Renoir PCI 0x1636 | Conservar; no extenderlo a la Intel HD 5500 ni atribuirle temperatura CPU como sensor GPU |
| `presentation/view/hud/HudPane.java` | Java Preferences, ventana transparente y always-on-top | JavaFX/Preferences son multiplataforma; probar compositor X11 y persistencia, sin prometer overlay de videojuegos |
| `infrastructure/telemetry/BlackboxSettings.java` | LOCALAPPDATA en Windows; ya tiene fallback `~/.mace/blackbox`; propiedad `mace.blackbox.dir` | No necesita conversión de separadores; usar sink sin persistencia para la demo |
| `PersistentBlackboxSink.java`, `FileBlackboxHistoryAdapter.java`, `BlackboxRing.java`, `InMemoryBlackboxRing.java`, `presentation/viewmodel/BlackboxHistoryViewModel.java` | Persistencia, identidad y explorador histórico; no todos requieren Win32 | No activar persistencia como requisito de demo; mantener la UI informativa y el cierre de recursos |
| `application/usecase/BlackboxHistoryService.java` | Acepta separadores Windows y Unix | Conservar; no es un bloqueo Linux |
| `infrastructure/diagnostics/HardwareReport.java` | DLL/ABI y consultas CIM mediante `powershell.exe`; datos de equipo | No ejecutarlo ni portarlo para la demo |
| `presentation/ShutdownCoordinator.java` | Hilo de cierre y watchdog 10 s escritos en Java, no API Win32 | Conservar Windows; cierre Linux propio o reutilización sin alterar ese comportamiento |

`app/src/main/resources/fxml/MainDashboard.fxml` y los CSS no hacen llamadas
Win32: son reutilizables. Su declaración de controlador exige que el launcher
Linux suministre las dependencias mediante `FXMLLoader.setControllerFactory`.

## 3. Inventario nativo y herramientas Windows

Rutas relativas a la raíz del repositorio. Estos componentes se omiten en B;
no se transforman ni se usan las candidatas/cachés bajo `native/build/`.

| Archivo o grupo | Dependencia Windows | Acción Linux demo |
|---|---|---|
| `native/CMakeLists.txt`, `native/resources/`, `native/cmake/` | Exige WIN32 + MSVC x64, lenguaje RC, /W4, CRT y bibliotecas Win32; perfil/manifiesto helper | No ejecutar ni modificar; A requeriría un proyecto Linux separado |
| `native/include/mace_api.h`, `mace_extensions.h`, `mace_types.h`, `mace_types_v2.h`, `mace_status.h` | Exports, tipos y contratos congelados CP_* | Conservar todos los valores/tamaños; no son la ABI de NVML |
| `native/src/mace_api.c`, `mace_contract.c`, `internal/mace_runtime.c/h` | RAM/CPU Win32, wchar_t de dos bytes, sincronización y shutdown | Sustituir fuera de esta DLL por `/proc` y lógica Java |
| `native/src/process/process_enumerator.c`, `process_paths.c`, `process_security.c`, `process_identity.c`, `process_api_v2.c`, `process_samples.c`, `process_controller.c`, `process_internal.h` | Toolhelp/PSAPI, tokens, handles, FILETIME, protección y terminación Windows | No usar; adaptador Linux de consulta separado; sin cierre real en demo inicial |
| `native/src/hardware/gpu_inventory.c/h` | DXGI, LUID, adaptadores y WMI/Win32 asociados | Enumerar DRM/PCI y relacionar NVML por PCI, no por índice global supuesto |
| `native/src/telemetry/nvml_loader.c` | `nvml.dll`, LoadLibraryExW/GetProcAddress y rutas NVIDIA Windows | Conservar; nuevo enlace FFM Linux a `libnvidia-ml.so.1` del driver instalado |
| `native/src/telemetry/igcl_provider.c`, `gpu_providers.c/h` | IGCL/DXGI y selección de proveedores Windows | Omitir; Intel limitada a DRM/hwmon que realmente exista |
| `native/src/telemetry/cpu_sensors.c/h`, `legacy_telemetry.c/h` | CPU Windows, LHM y compatibilidad de lecturas | Sustituir por `/proc/stat`, `coretemp` y RAPL opcional |
| `native/src/telemetry/lhm_receiver.c/h`, `lhm_transport.c/h`, `lhm_trust.c/h`, `lhm_diagnostics.h` | Tubería, PID, Job Object, ACL, firma/hash, PawnIO y estados del helper | No usar LHM/helper/PawnIO en Linux |
| `native/src/telemetry/lhm_wire.c/h`, `lhm_retry.c/h` | Contrato y política usados por el receptor Windows, aunque tengan lógica sin Win32 directa | No portar ni cambiar wire 2/política 4A |
| `native/src/extensions/blackbox_buffer.c/h`, `shared_buffer.c/h`, `hang_detector.c/h` | Anillo/sincronización/recursos compartidos y ventanas Win32 | Omitir; caja negra y detección de cuelgues de ventanas fuera de demo |
| `helper/`, `installer/` | .NET LHM, publicación helper, coordinador y setup PawnIO/Inno | No construir, instalar, ejecutar ni modificar |
| `packaging/app.manifest`, `package-windows.bat`, scripts de `packaging/` | UAC requireAdministrator, EXE/DLL, pins, imagen y verificación Windows | Conservar; no ejecutar la interfaz Linux como root |
| `.github/workflows/build-and-test.yml`, `release-installer.yml` | Runners Windows, MSVC, PowerShell y entrega Windows | No tocar ni ejecutar; no publicar demo desde estos flujos |
| `app/scripts/run-source.ps1` | JDK Windows, perfil desarrollo, PowerShell, DLL/helper y classpath `;` | Sustituir por nuevo `linux/run-demo.sh`, classpath `:`, sin helper/pins Windows |

Se enumeraron **41 scripts `.ps1`/`.bat` versionados**: app 1, helper 12,
installer 1, native 12 y packaging 15. Son herramientas existentes de Windows,
no prerrequisitos del arranque Linux. El nuevo flujo no las invocará.

## 4. Perfiles, variables y dependencias JavaFX

- `app/pom.xml`: Java release **22**, JavaFX **22.0.2**, AtlantaFX **2.0.1**,
  Mockito **5.12.0**. La propuesta Windows Java 25/JavaFX 27 no está integrada
  en este POM y no se aplicará por iniciar Linux.
- El perfil Maven **development** fija `mace.build.nativeProfile=development`
  y filtra `app/src/main/profile/com/mace/infrastructure/nativebridge/native-profile.properties`.
  `NativeLoadProfile` lo lee como recurso de compilación; una variable MACE_*
  o propiedad JVM no activa desarrollo en una build production.
- Producción es el valor por defecto y exige `mace.native.lib` absoluto más
  `mace.native.sha256` válido, fijados por launcher; falla cerrado si faltan.
  Se conserva esa política Windows. La demo nueva no necesita cargar CP_*.
- El perfil **preview** pasa `mace.infra.mode=mock`, escenario y semilla al
  plugin JavaFX; no elimina la llamada anterior a WindowsSingleInstance.
- Entorno nativo/de desarrollo: `MACE_NATIVE_LIB`, `MACE_NATIVE_SHA256`,
  `MACE_LHM_HELPER`, `MACE_LHM_HELPER_SHA256`; fixtures: `MACE_SIM_SCENARIO`.
  No hacen falta en Linux y no deben reutilizarse como selección de proveedor.
  `MACE_LHM_DEVELOPMENT`, `MACE_LHM_REQUIRE_AUTHENTICODE` y
  `MACE_LHM_RUNTIME_MANIFEST` son opciones CMake distintas, no permisos Linux.
- Rutas especiales: LOCALAPPDATA/ProgramData/COMPUTERNAME se usan en caja negra,
  instalador o diagnóstico; Preferences tiene backend propio por plataforma.
  Las rutas ficticias de MockProcessAdapter no deben ejecutarse ni anunciarse
  como rutas de procesos reales de Mint.
- **No hay `<classifier>win</classifier>` explícito en el POM de aplicación.**
  Los POM locales de OpenJFX **22.0.2** acreditan `${javafx.platform}`: el parent
  selecciona `win` para Windows y `linux` para Linux x86_64. Esto afecta a
  `javafx-base`, `javafx-graphics`, `javafx-controls` y `javafx-fxml`.
- Se verificó leyendo esos cinco POM de la caché Maven normal ya existente;
  no se usaron cachés de candidatas ni se hizo resolución/descarga. El nuevo
  POM Linux deberá fijar plataforma y directorio de salida para no mezclar
  binarios JavaFX Windows con los Linux. AtlantaFX no declara classifier win
  en el POM de la app. La resolución completa Linux sigue **NO VERIFICADA**.

## 5. Avisos antes de cambios que podrían complicar un merge

La opción propuesta utiliza solo archivos nuevos bajo `linux/`: POM/perfil,
fuentes y entrada Linux, scripts e informes; reutiliza fuentes compartidas por
lectura. No se ha aplicado ningún cambio de código ni se creó el POM todavía.

Modificar `app/pom.xml`, `MaceApplication.java`, `InfrastructureAdapters.java`,
`MainDashboardController.java`, los viewmodels, `SensorProvider.java`, el FXML
o los workflows podría cruzarse con el trabajo Windows de la compañera.
**Avisar al usuario antes de tocarlos**, presentar el motivo y usar guardas por
SO si se aprueba. El enfoque separado busca evitar esa necesidad para la demo.
No se cambiarán nativo, helper, ABI, protocolo, enums reservados ni política 4A.

## 6. Aclaraciones del plan que requieren la decisión del enfoque

1. **B puro no puede llamar NVML solo con NIO.** Propuesta: B para `/proc` y
   `/sys`, más FFM a `dlopen`/símbolos de NVML del driver instalado. No descargar
   ni empaquetar NVIDIA, no modificar el `nvml_loader.c` Windows. Esa mención
   del plan se materializaría en un adaptador Linux nuevo. Si se exige un
   `nvml_loader.c` Linux, sería una pieza C adicional de A y habría que compilarla.
2. **Paridad de campos no garantiza sensores ausentes.** Según el usuario, la
   920M expone temperatura/VRAM, y GPU-Util/Fan/Power no son soportados. Mantener
   cada métrica independiente y mostrar N/D en estas últimas. `nvidia-settings`
   es opcional, no necesario para el primer intento. No confundir Intel y NVIDIA.
3. **Cero real frente a ausencia.** El contrato existente acepta ceros legítimos
   si son lecturas válidas, por ejemplo CPU al 0 %. La frase del plan sobre no
   usar ceros se interpreta como no convertir errores o ausencia en VALID=0.
4. **Procesos y caja negra.** La UI tiene dependencias de ambos puertos aunque
   la demo priorice hardware. Propuesta inicial: sink sin persistencia y
   procesos de consulta o indisponibilidad explícita; sin terminar procesos ni
   simular inventario real. Mantener Preview separado y claramente rotulado.
5. **Permisos RAPL.** Comprobar permisos efectivos en Mint en vez de asumirlos
   por versión de kernel. Si hace falta cambiar acceso, mostrar primero el
   comando exacto y sus implicaciones; solo lo ejecuta el usuario. La interfaz
   no debe requerir root. Esto no se ha intentado ni automatizado.

## 7. Alcance de verificación y parada

**VERIFICADO por lectura local:** interfaz de sensores, implementaciones mock
y FFM, flujo de inicio, acoplamientos descritos, perfiles y POM OpenJFX locales.
El commit `479b855` solo añadió `docs/PENDIENTES_L.md`; su título no acredita
que los pendientes legales se hayan resuelto. No se modifica ese documento.

**Datos proporcionados por el usuario:** equipo físico Intel i3-5010U, Intel
HD 5500 + NVIDIA 920M, driver 470.256.02, kernel 6.8.0-151-generic, sesión X11,
nombres hwmon y biblioteca NVML en `/lib/x86_64-linux-gnu/libnvidia-ml.so.1`.
No se presentan como observaciones efectuadas por el agente.

**NO VERIFICADO en Mint:** preflight, JDK/Maven/GTK3, lectura sin root de hwmon,
RAPL, carga de NVML, renderizado, sensores en vivo, HUD, preferencias, cierre,
compatibilidad del JDK elegido y Preview Linux. No se ejecutó software allí.

**Decisión pendiente:** aprobar B con NVML por FFM y entrada Linux separada,
o elegir A. La base `479b855` ya quedó confirmada; no hace falta reconfirmarla.
Detenerse aquí, antes del entorno/arranque del Paso 1.
