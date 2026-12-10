# Parte 3 — sensores C y retirada del backend Java

Fecha: 2026-12-01. Rama: LHM_implementado.
Commit de partida: 080e99bc34387ba05f7edceb4017ec646e563ec4.
Estado inicial: PARTE2-VALIDACION-USUARIO.md estaba sin versionar; se conserva.
No se hicieron commits, push, merge ni cambios del sistema.

## Autorización y alcance

El usuario autorizó retirar la demo que leía hardware desde Java y declaró
haberla guardado en su rama y localmente. No se comprobaron sus copias ni se
inventan nombres de rama o ubicaciones. Esta decisión sustituye la conservación
de dos backends activos planteada en partes 1 y 2.

Java conserva JavaFX, casos de uso, gráficas/HUD y procesos/RSS de solo consulta.
Las métricas reales de CPU/RAM/GPU se adquieren en C y cruzan FFM. Preview
continúa explícito, simulado y separado. No hay fallback al backend Java retirado.

## Cambios por archivo

| Archivo bajo linux/ | Cambio |
|---|---|
| native/src/sensors.h, sensors.c | Adquisición hwmon, fault flags, RAPL por package, conversión de unidades, deduplicación y estados |
| native/src/linux_io.c | Lectura/listado/realpath y CLOCK_BOOTTIME, solo lectura y raíces fijas |
| native/src/nvml_provider.h | Declaraciones mínimas de ABI para consultas de solo lectura, sin copiar ni redistribuir SDK/binarios |
| native/src/nvml_collect.c | Asociación PCI y consultas independientes de temperatura, potencia, uso, ventilador porcentual y VRAM |
| native/src/nvml_loader.c | dlopen/dlsym en rutas del sistema, init/shutdown en el trabajador; sin nombre de librería relativo al cwd |
| native/src/linux_runtime.c | Integra proveedores en el trabajador y almacena GPU completas; PollGpu solo copia/valida edad |
| native/include/mace_linux.h | Minor Linux 1.1 para la capacidad de sensores, sin cambiar tamaños/offsets |
| native/CMakeLists.txt | Fuentes nuevas, dependencia dl y 20 casos nuevos de sensores; fixture separado del producto |
| native/tests/test_sensors.c | 20 casos simulados con I/O en memoria y API NVML falsa |
| native/tests/test_core.c, test_runtime.c | Nueva minor y runtime que admite sensores presentes/ausentes sin exigir soporte físico universal |
| native/tests/abi_fixture.c | GPU parcial, VRAM incoherente, PCI incorrecta y rechazo de ABI antigua |
| src/main/java/.../LinuxNativeCodec.java | Decodificación GPU, identidad, estados independientes, VRAM, ámbito y mínimo Linux 1.1 |
| src/main/java/.../LinuxNativeSensorsAdapter.java | Usa las métricas GPU C; deja de forzarlas a UNSUPPORTED |
| src/main/java/.../LinuxDemoLauncher.java | Real único C; aliases --native-real y --check-native; carga antes de JavaFX |
| src/main/java/.../LinuxPreviewApplication.java | Composición C/Preview, banner/título y proveedor actualizados |
| src/main/java/.../NativeRealSession.java | Aclara el comentario de composición: sensores C y procesos Java |
| src/main/java/.../LinuxReadOnlyProcesses.java | Mapeo de errores propio, para retirar el auxiliar de sensores sin migrar procesos |
| src/main/java/.../NativeCpuRamChecks.java | Amplía codec/FFM a GPU y valida sensores C reales; elimina la comparación activa con el backend retirado |
| pom.xml | Salida target/native-classes; mismas dependencias, versiones y classifiers |
| run-demo.sh, test-native.sh | Real usa C, flags estrictas opcionales y classpath nuevo; receta offline |
| README.md, GUIA-DEMO.md, DEUDA-DEMO.md, native/README.md | Guías actuales del backend C, sin comandos del backend Java retirado |

Se retiraron **7 archivos Java** de src/main/java/com/mace/linux/demo:
LinuxCpuMemory.java, LinuxSensorsAdapter.java, NvmlLibrary.java,
NvidiaTelemetry.java, SensorFiles.java, SensorChecks.java y RealSession.java.
Los 18 checks antiguos de SensorChecks comprobaban esa implementación retirada;
no se siguen contabilizando. Hay 20 casos nuevos que ejercitan los proveedores C.

Se avisó antes de editar los puntos de integración y el POM. No se tocaron
archivos de app/, native/ Windows, helper/, packaging/ ni la imagen congelada.
Los informes históricos no se reescribieron. No se eliminaron cachés o builds
ajenos: el bytecode antiguo de target/classes queda fuera del nuevo classpath.

## Semántica

- CPU: coretemp/k10temp; Package/Tdie antes de Tctl y después máximo de cores.
  Valores en milésimas de °C y fault flags comprobados; sin hwmon numérico fijo.
- RAPL: solo dominios package, µJ/ns → W; aliases de sysfs deduplicados por
  realpath, suma de packages sin subdominios. Primera muestra o gap >5 s:
  WARMING_UP. Un error borra la línea base; permiso denegado produce N/D.
- NVIDIA: la NVML instalada se carga por ruta absoluta del sistema y se asocia
  por PCI. Cada consulta conserva su propio estado; uso/potencia/fan no
  soportados no invalidan temperatura/VRAM. No hay GetSamples o NV-CONTROL nuevo.
- Un cero retornado correctamente puede ser válido; errores son no válidos y
  con valor cero. Fan % nunca se convierte en RPM. No se usa el fan ASUS como GPU.
- iGPU/AMD sin NVML: únicamente hwmon unido a su función PCI. No se inventa
  VRAM a partir de RAM, ni una lectura nativa GPU a partir de temperatura CPU.
  La presentación compartida de chips AMD conocidos permanece sin modificar.
- Timestamp por métrica al adquirirla; las lecturas antes válidas caducan a
  READ_FAILED a los 3 s, sin actualizar su fecha al copiar la caché.
- Create no espera al driver; Poll no hace I/O de proveedores. Close mantiene
  presupuesto de 1000 ms y retiene contexto/biblioteca si el trabajador no sale.

ABI Linux **1.1**, tamaños conservados: info 40, métricas 24, CPU 80, RAM 48,
descriptor 168 y GPU 344. El puente nuevo exige >=1.1 para impedir que una .so
1.0 vieja se presente como la implementación nueva. Un consumidor antiguo 1.0
mantiene compatibilidad binaria de los registros, sin promesa de su UI antigua.
ABI **Windows 1.5**, DLL 1.5.0, helper 1.1.1 y protocolo 2 no se modificaron.

## VERIFICADO por el agente — Windows, sin elevar

| Comprobación | Resultado / alcance |
|---|---|
| GCC 13.2.0 C17, warnings como errores, CMake portátil | Compilan núcleo, sensores portables, colector NVML y fixture; no los archivos específicos de Linux |
| CTest portátil | **41/41 PASS**: 21 núcleo + 20 sensores, simulados; sin driver NVML |
| javac JDK 22, --release 22 | **138 fuentes** compartidas/Linux compiladas, antes 145; diferencia: 7 archivos retirados |
| Codec | **17 casos PASS**, simulados, antes 9; incluye GPU, PCI, VRAM, cero, ámbito, reserved y minor antigua |
| Java FFM → C fixture x64 | **12 casos PASS**, simulados, antes 8; incluye GPU parcial, VRAM inválida, PCI y minor antigua |
| Preview | **4 ciclos PASS**, 3 recursos; sin ventana ni sensores físicos |
| Bash | Sintaxis y --help correctos de run-demo/build-native/test-native en Git Bash; sin ejecutar las recetas Linux |

No hay Maven ejecutado por el agente en esta entrega: compilación Java directa
con los JAR locales existentes JavaFX win 22.0.2 y AtlantaFX 2.0.1, exclusivamente
para comprobar código portable. Recursos de prueba preparados en target con
perfil development. El POM mantiene sus classifiers Linux y el Maven real se
comprueba con el script del usuario. No se descargaron dependencias o binarios.
El aviso de cierre BUSY durante FFM es parte del fixture y después se verifica
el cierre correcto; no es evidencia de un cierre físico ni de un fallo real.

## NO VERIFICADO y riesgos

- Build y CTest Linux actuales: **42 esperados**, no resultado del agente.
- linux_io.c, nvml_loader.c y el trabajador modificado sobre glibc/Linux.
- Temperaturas, RAPL, VRAM y la ventana con esta nueva .so en Mint.
- Suspensión/reanudación física, hotplug, múltiples packages y permisos reales.
- Driver bloqueado: puede frenar al trabajador y hacer caducar otras métricas;
  no bloquea Poll, pero no hay aislamiento de NVML en otro proceso ni timeout
  de SDK. El cierre puede quedar pendiente sin liberar recursos vivos.
- Límites de descubrimiento: 64 GPU, 32 packages, 512 entradas/listado; fallan
  como indisponibles si se exceden. RAPL no reconstruye múltiples wraps entre muestras.
- Otros Intel/NVIDIA/AMD, HVCI, equipo limpio y paridad Windows no quedan
  acreditados por estos tests. Firma y revisión legal de redistribución no avanzan.

La validación previa del usuario (tests código 0 y uso CPU/RAM en UI) pertenece
a parte 2. No se atribuye al usuario una aprobación física de los sensores C
nuevos. El resultado NOT_SUPPORTED de su prueba NVIDIA anterior explica por
qué no se promete recuperar uso o ventilador simplemente migrando a C.

## Procedimiento manual

Una receta, consola normal, desde la raíz:

```bash
bash linux/test-native.sh --require-cpu-temperature --require-nvidia
echo "EXIT=$?"
```

Esperado: PASS native_part3_checks y EXIT=0. Sin NVIDIA, omitir esa flag. Con
otra necesidad de JDK añadir el mismo --java-home previamente utilizado.
Después abrir y comprobar actualización/navegación/cierre:

```bash
bash linux/run-demo.sh --real --offline
```

No se exige potencia RAPL ni uso/fan de GPU. Compartir las líneas NATIVE_SAMPLE,
NATIVE_GPU, PASS/FAIL y EXIT, sin rutas, nombres personales o logs sin sanear.
Guía y errores posibles: [README.md](README.md).

## Fuentes oficiales leídas — 2026-12-01

- [hwmon sysfs](https://docs.kernel.org/hwmon/sysfs-interface.html): unidades, atributos opcionales y fault; limita la asociación a sensores conocidos o unidos a PCI.
- [Powercap/RAPL](https://docs.kernel.org/power/powercap/powercap.html): jerarquía, energy_uj y max_energy_range_uj. No se escribe ningún límite.
- [NVML Device Queries](https://docs.nvidia.com/deploy/nvml-api/latest/api/group__nvmlDeviceQueries.html): firmas, retornos y potencia GPU/circuitería en mW. La API actual no garantiza soporte del modelo/driver del usuario.

No se consultaron dominios adicionales ni se contactó a terceros. No se
instaló/ejecutó PawnIO, modificó HVCI, elevó o terminó ningún proceso.
