# Linux demo — Paso 2: sensores reales por niveles

**01/12/2026 · linux/demo · base 6818afe.** El usuario confirmó únicamente que
el Preview del Paso 1 abrió y cerró correctamente. No se le atribuyen resultados
de preflight, un JDK concreto, uso de software rendering, HUD o sensores físicos.
Se implementó el Paso 2; la validación física corresponde al usuario en Mint.

## Alcance y cambios

Todos los cambios son de `linux/`. No se modifican fuentes Windows, ABI 1.5,
DLL 1.5.0, helper 1.1.1, wire 2, política 4A, manifiestos, launchers o workflows
Windows. No hay commits, push, PR, merge, instalaciones o cambios de permisos.

| Archivo | Cambio |
|---|---|
| `src/main/java/com/mace/linux/demo/SensorFiles.java` | Lecturas de archivos y distinción de permisos, ausencia y fallo |
| `LinuxCpuMemory.java` en ese paquete | Nivel 1: /proc/stat, /proc/meminfo, coretemp/k10temp; nivel 3: RAPL package opcional |
| `NvidiaTelemetry.java`, `NvmlLibrary.java` | Nivel 2: NVML mediante FFM y dlopen/dlsym del driver instalado; métricas independientes |
| `LinuxSensorsAdapter.java` | Puerto de sensores real; enumera PCI VGA/3D, separa GPU, integra CPU/RAM/NVML y hwmon por dispositivo |
| `LinuxReadOnlyProcesses.java` | Consulta de procesos reales y RSS; sin terminación, Private Bytes ni prueba de ventanas Win32 |
| `DemoSession.java`, `RealSession.java`, `PreviewSession.java` | Composición Linux real y simulada separadas; caja negra sin persistencia |
| `LinuxDemoLauncher.java` | --real, --check-real, --require-nvidia y --check-fixtures; no cambia a mocks si falla un sensor |
| `LinuxPreviewApplication.java` | La entrada gráfica Linux existente admite ambos modos; banner/título distinguen real de Preview; oculta acciones no implementadas en real |
| `SensorChecks.java` | Comprobaciones acotadas con archivos y NVML simulados; no llama al driver |
| `run-demo.sh` | Real predeterminado, Preview explícito, CLI de comprobación y renderizado software |
| `sensors-info.sh` | Solo lectura de nombres y permisos; imprime propuestas RAPL y restauración sin ejecutarlas |
| `README.md`, `DEUDA-DEMO.md` | Comandos y alcance actuales; los informes históricos 0 y 1 no se reescriben |

No se añaden dependencias Maven ni se cambia el POM. La clase gráfica conserva
su nombre histórico LinuxPreviewApplication para evitar un renombrado innecesario;
el modo elegido determina la composición y el aviso visible.

## Métricas y política de disponibilidad

| Métrica | Fuente y cálculo | Si falta o falla |
|---|---|---|
| CPU uso | Diferencia de contadores agregados /proc/stat; user..steal, sin sumar guest dos veces | Primera muestra/intervalo largo: WARMING_UP; muestra incoherente: READ_FAILED |
| RAM total/disponible/usada/% | MemTotal y MemAvailable, kB × 1024; usadas derivadas del mismo snapshot | Permiso/ausencia/error con su estado; nunca una RAM inventada de cero |
| CPU temperatura | Enumera hwmon por name coretemp/k10temp; prioriza Package/Tdie, luego Tctl y cores; milésimas a °C | No lee chip asus/acpitz como CPU por su posición; respeta temp*_fault y descarta errores |
| CPU potencia opcional | Diferencia energy_uj de zonas package Intel RAPL / intervalo; contempla una vuelta del contador | ACCESS_DENIED/NO_PROVIDER sin pedir root; primera muestra o >5 s: WARMING_UP |
| GPU NVIDIA temperatura | nvmlDeviceGetTemperature | Estado propio del retorno, independiente de utilización |
| GPU NVIDIA VRAM | nvmlDeviceGetMemoryInfo v1; bytes total/free/used | Valida capacidad/coherencia; no deriva VRAM de RAM del sistema |
| GPU NVIDIA uso/potencia/fan | Consultas NVML separadas; potencia mW → W, fan en porcentaje | NOT_SUPPORTED = UNSUPPORTED/N/D solo en ese campo; fan % no se convierte a RPM |
| GPU Intel y otros PCI | Enumeración real; temp/fan solo desde hwmon adjunto a su función PCI si existe | Resto N/D; no hereda temperatura CPU ni se inventa porcentaje/potencia/VRAM |

Un cero **válido** sigue siendo válido (por ejemplo CPU al 0 % o fan detenido).
Los errores usan MetricReading/LongMetricReading con estado no válido y la UI
los muestra como N/D. No se convierten fallos en lecturas físicas de cero.
No se suman potencias de ámbitos distintos. RAPL representa CPU package,
que puede incluir componentes integrados; no es consumo total del portátil.

El CPU usa SensorProvider.NONE en el modelo al no existir un ID Linux en el
enum congelado; la composición Linux rotula el proveedor como /proc/hwmon/
powercap. No reutiliza IDs reservados ni modifica sus ordinales. La GPU NVIDIA
usa su proveedor NVML; el etiquetado genérico de hwmon GPU queda como deuda de pulido.

## NVIDIA 920M: compatibilidad y límites

- Carga mediante **dlopen/dlsym** y Java FFM, sin C propio ni descarga de NVIDIA.
  Prioriza `/lib/x86_64-linux-gnu/libnvidia-ml.so.1`, la ruta declarada por el
  usuario, y otras rutas del sistema; puede usar el SONAME del cargador instalado.
- No usa el `nvml_loader.c` de Windows ni copia DLL/.so propietarias.
- Obtiene handle por **PCI bus ID**, no por correlación de índices Intel/NVIDIA.
  Los IDs Java son de sesión, no LUID Windows auténticos.
- Usa APIs antiguas compatibles en principio con el driver 470, incluido el
  layout v1 de memoria. Disponibilidad efectiva/ABI en esa laptop: **NO VERIFICADO**.
- Se espera temperatura y VRAM en la 920M según lo aportado por el usuario;
  uso/fan/potencia pueden responder NOT_SUPPORTED sin invalidar las otras lecturas.
- No usa nvidia-settings como respaldo ni cambia PRIME/controladores. Consultar
  NVML puede activar la GPU; no se midió su impacto energético.

## Resultados de comprobación desde Windows

| Comprobación | Resultado | Alcance |
|---|---|---|
| Maven offline compile + dependency:build-classpath | **PASS, 140 fuentes** | JDK Oracle 22.0.2 local, caché Linux existente; no ejecución Mint |
| Sensores con archivos simulados | **PASS, 18 comprobaciones** | CPU diferencial/guest/cero, RAM/unidades/error, coretemp/fault/sin caché vieja, RAPL/wrap/intervalo, PCI y composición NVIDIA parcial |
| Preview sin ventana | **PASS, 4 ciclos** | Regresión del flujo compartido, sin renderizado |
| Bash | **PASS**, sintaxis 4 scripts, ayudas y argumento incompleto | Git Bash fuera del aislamiento que antes rechazó MSYS; sin sudo ni sensores |

La prueba de NVIDIA emplea un proveedor Java simulado. **No ejecuta dlopen de
NVML, las llamadas nativas ni un driver**: comprueba composición/estados, no
la ABI física. No se ejecutó JUnit/CTest/helper ni una regresión amplia Windows.
El aviso unchecked de BlackboxHistoryPane sigue siendo de fuente preexistente.

## Comandos del usuario en Mint

Actualizar las fuentes `linux/` y conservar `app/src/main` y la estructura del
repositorio. No copiar cachés o salidas Windows. Desde la raíz, con DEMO_JDK
apuntando al JDK 22+ que utilizó el usuario:

```bash
bash linux/run-demo.sh --java-home "$DEMO_JDK" --check-fixtures --offline
bash linux/sensors-info.sh
bash linux/run-demo.sh --java-home "$DEMO_JDK" --check-real --require-nvidia --offline
```

Esperados: PASS de 18 checks simulados; informe de permisos sin cambios;
después tres muestras **físicas** y `PASS real_cpu_ram=1 nvidia_temp_vram=1`,
código 0. Los primeros diferenciales pueden estar calentando. Potencia CPU,
GPU-Util, fan y potencia GPU no son requisitos para aprobar la 920M.
Si falta la caché en Mint, quitar --offline para resolver solo desde Central.

Luego abrir:

```bash
bash linux/run-demo.sh --java-home "$DEMO_JDK" --real --offline
```

Comprobar CPU/RAM reales, dos GPU separadas, temperatura/VRAM NVIDIA, N/D en
lo no soportado y cierre con la X. Si falla renderizado, cerrar manualmente
y repetir con --software. Respaldo explícito: --preview en vez de --real.
Si falla un requisito físico de --check-real, entregar estados saneados antes
de cambiar permisos o controladores; no interpretar el fallo como ausencia
demostrada de todo el hardware ni sustituirlo automáticamente por Preview.

## Potencia CPU: permiso opcional y manual

No es necesario modificar permisos para abrir o aprobar la demo. Si el usuario
quiere RAPL y falta lectura, sensors-info.sh muestra los comandos **exactos** de
la zona package encontrada: propuesta `sudo chmod a+r -- <archivo>` y
restauración `sudo chmod <modo-original> -- <archivo>`. El script no los ejecuta.

**a+r expone ese contador a todos los usuarios locales y puede permitir inferir
actividad mediante consumo energético.** Decidir antes de ejecutar; no ampliar
permisos de directorios ni de todo sysfs. Guardar el modo original y restaurarlo
al terminar la demo. Se espera que sysfs recree permisos tras reinicio/recarga,
pero ese restablecimiento en el equipo sigue NO VERIFICADO. No se crea udev,
servicio, acceso persistente ni ejecución de la interfaz como root.

## NO VERIFICADO y deuda

- Lecturas reales coretemp/RAPL, permisos y cualquier cambio/restauración manual.
- Carga de NVML, funciones/ABI con 470.256.02, temperaturas y VRAM de la 920M.
- Campos Intel HD 5500 realmente disponibles; GPU AMD fuera del equipo declarado.
- Apertura/cierre, HUD y acciones de consulta con el modo real nuevo.
- Suspensión, reinicios del contador RAPL y cambios de driver en ejecución. La
  comprobación de intervalos >5 s usa reloj monotónico; no acredita suspensión.
- Las llamadas al driver NVML son síncronas en el hilo de monitor; no hay
  aislamiento ni timeout forzado del driver en esta demo. Cierre si se cuelga
  una llamada nativa: NO VERIFICADO. No se cambió el watchdog Windows.
- Private Bytes, respuesta X11, terminación de procesos y persistencia no se
  implementan en real; RSS no es un equivalente universal de Private Bytes.
- Empaquetado, licencias de distribución Linux, firma y endurecimiento siguen
  fuera de alcance. No se ejecutó ni preparó el guion del Paso 3 en esta entrega.

## Fuentes oficiales leídas

Lectura autorizada el 01/12/2026; sin descarga de binarios, headers propietarios,
paquetes, controladores ni acceso a la laptop:

- [Kernel /proc](https://docs.kernel.org/filesystems/proc.html).
- [Kernel hwmon](https://docs.kernel.org/hwmon/sysfs-interface.html) y
  [coretemp](https://docs.kernel.org/hwmon/coretemp.html).
- [Kernel powercap/RAPL](https://docs.kernel.org/power/powercap/powercap.html).
- [NVML, consultas](https://docs.nvidia.com/deploy/nvml-api/latest/api/group__nvmlDeviceQueries.html),
  [memoria v1](https://docs.nvidia.com/deploy/nvml-api/latest/api/structnvmlMemory__t.html),
  [PCI](https://docs.nvidia.com/deploy/nvml-api/latest/api/structnvmlPciInfo__t.html),
  [estructuras](https://docs.nvidia.com/deploy/nvml-api/latest/api/group__nvmlDeviceStructs.html)
  e [inicialización](https://docs.nvidia.com/deploy/nvml-api/latest/api/group__nvmlInitializationAndCleanup.html).
- [Java 22 SymbolLookup](https://docs.oracle.com/en/java/javase/22/docs/api/java.base/java/lang/foreign/SymbolLookup.html).

Los enlaces NVML antiguos sin `/latest/api/` devolvieron 404; se siguió el
índice oficial hasta las páginas actuales anteriores. No se infiere soporte
físico del driver 470 a partir de la documentación de la release actual.
