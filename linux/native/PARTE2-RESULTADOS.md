# Parte 2 — CPU/RAM C y puente Java FFM

Fecha: 2026-12-01. Rama: LHM_implementado.
Commit de partida: 4f4202fd767474d8b016107ff4b6d5050715627b.
Estado inicial: dos documentos de parte 1 bajo linux/native estaban sin
versionar (CONTRATO.md y PARTE1-RESULTADOS.md; el directorio
aparecía como una entrada en git status). No se modificaron documentos de parte 1.
No se hizo commit, push, merge ni descarga.

## Implementación

La vía C es optativa: --native-real y --check-native. --real y --preview
conservan sus implementaciones. CPU y RAM proceden de C; no hay fallback
automático al backend Java ante error. Sensores de temperatura/potencia/GPU
siguen pendientes de parte 3 y se muestran como no disponibles en modo C.

Se adelantó únicamente el **inventario PCI** para no presentar una lista vacía
como si no hubiera GPU: identifica adaptadores, sin leer NVML ni sus sensores.
El descriptor de GPU conserva PCI, fabricante y dispositivo. Si el inventario
no está listo, se usa BUSY; no se atribuye esa condición a ausencia de hardware.

### Archivos nuevos

| Archivo bajo linux/ | Función |
|---|---|
| native/include/mace_linux.h | ABI Linux 1.0, resultados/estados propios, tipos y comprobaciones estáticas de tamaño/offset |
| native/src/core.h, core.c | Parsers CPU/RAM, diferencial CPU, estados de I/O, valores no válidos a cero y caducidad |
| native/src/linux_runtime.c | Trabajador 1 Hz, /proc, inventario PCI, caché, polls sin lecturas de proveedores y cierre acotado |
| native/CMakeLists.txt | Build Linux independiente; modo de tests portátiles sin producto |
| native/tests/test_core.c | 21 casos de núcleo portátiles |
| native/tests/test_runtime.c | Prueba real Linux de API, buffers, CPU/RAM, stop y cierre durante arranque |
| native/tests/abi_fixture.c | Biblioteca simulada separada; nunca se enlaza en el producto |
| src/main/java/com/mace/linux/demo/LinuxNativeCodec.java | Layouts y validación de registros; mapeo explícito de estados |
| src/main/java/com/mace/linux/demo/LinuxNativeLibrary.java | Carga por ruta absoluta, ABI, contexto FFM y retención ante cierre BUSY |
| src/main/java/com/mace/linux/demo/LinuxNativeSensorsAdapter.java | Conversión de caché C a los modelos existentes; identidad por PCI |
| src/main/java/com/mace/linux/demo/NativeRealSession.java | Composición separada con procesos Java de solo consulta |
| src/main/java/com/mace/linux/demo/NativeCpuRamChecks.java | Codec, fixture FFM y comparación física C/Java, con ámbitos distintos |
| build-native.sh | Build C y CTest sin instalaciones/red |
| test-native.sh | Receta conjunta C/CTest, Java offline, codec, fixture y comparación real |
| native/README.md, PARTE2-RESULTADOS.md | Procedimiento manual y evidencia de esta entrega |

### Archivos existentes modificados

- linux/run-demo.sh: opciones nativas explícitas y rutas absolutas a biblioteca/fixture.
- LinuxDemoLauncher.java: selección de modo y creación del contexto C antes de JavaFX.
- LinuxPreviewApplication.java: composición, título y banner diferenciados; etiqueta de proveedor C.

Se avisó antes de editar estos tres archivos por posibles conflictos de merge.
RealSession.java y el backend Java de sensores no se modificaron. No se tocaron
app/, native/ Windows, helper/, packaging/, manifiestos ni la imagen de referencia.

## Contrato efectivo

Los tamaños del encabezado son: AbiInfo 40, Metric/LongMetric 24, Cpu 80,
Memory 48, GpuDescriptor 168 y Gpu 344 bytes. Están acreditados **en compilación
GCC x64 de Windows y contra FFM en ese host**; la comprobación de ABI sobre la
.so Linux sigue NO VERIFICADA hasta la prueba en Mint.

El trabajador toma el timestamp de cada lectura con CLOCK_BOOTTIME. Al alcanzar
3 s, una métrica antes válida caduca a READ_FAILED y cero sin rejuvenecer su
timestamp. Primer diferencial, regresión de contadores o intervalo >5 s reinician
la línea base. Poll copia caché con trylock; no hace I/O de sensores ni NVML.
Close solicita stop y espera hasta 1000 ms; si no termina, conserva recursos.
El puente retiene biblioteca/contexto ante cierre pendiente. No se mata ni
cancela forzosamente el trabajador. No se implementó la política del helper Windows.

## Resultados ejecutados — host Windows, token normal

| Verificación | Resultado y alcance |
|---|---|
| C17 GCC 13.2.0 con -Wall -Wextra -Wpedantic -Werror | Núcleo y fixture compilados sin errores; no incluye linux_runtime.c |
| CMake modo portátil + CTest | **21/21 PASS**; fixtures de parsers, unidades, overflow, cero legítimo, calentamiento, caducidad, clasificación de errno y ABI |
| Java 22, javac --release 22 | **145 fuentes** compartidas/Linux compiladas; JAR locales existentes, sin Maven ni descargas |
| Codec Java | **9/9 casos PASS**, simulados |
| FFM Java → biblioteca de fixture C x64 | **8/8 casos PASS**, simulados: lectura, estado desconocido, NaN, RAM incoherente, BUSY, cierre pendiente, cierre posterior y ABI incompatible |
| Comprobaciones de sensores existentes | **18 PASS**, simuladas; no llamadas NVML reales |
| Pipeline Preview existente | **4 ciclos PASS**, recursos 3; sin abrir ventana |
| Bash scripts modificados/nuevos | Sintaxis y --help correctos en Git Bash; no se ejecutaron las recetas Linux |

La compilación Java utilizó las clases de los cuatro JAR JavaFX 22.0.2 **win**
y AtlantaFX 2.0.1 de la caché existente exclusivamente como dependencias de
compilación. No se cambiaron POM, classifiers Linux ni los JAR de ejecución.
La receta Maven Linux real permanece offline y aún debe ejecutarse en Mint.
El compilador avisó de operaciones no comprobadas en BlackboxHistoryPane
(fuente compartida sin modificar); no se atribuye a una validación de esa función.

El aviso de cierre pendiente durante el fixture es esperado y después se
verifica cierre correcto. No es una observación del comportamiento físico.
No se ejecutó el producto ni se forzaron cierres de procesos. Los tests crean
solo sus propios procesos ordinarios y bibliotecas de fixture; no consultan
ni terminan aplicaciones ajenas. Salidas generadas bajo linux/target, ignorado.

## NO VERIFICADO

- Compilación/link de libmace_linux.so, pthread y CLOCK_BOOTTIME en Linux.
- CTest Linux completo: **22 esperados**, no resultado ejecutado por el agente.
- Lectura física CPU/RAM y comparación C/Java en Mint; diferencias temporales de muestreo no equivalen a error.
- Ventana --native-real, navegación, cierre y HUD en Linux.
- Cierre real bajo I/O bloqueada, recuperación tras suspensión y bloqueo del driver (NVML aún no se carga).
- Permisos físicos denegados: los casos de errno son simulados, no una prueba física de EACCES.
- Versión mínima glibc y compatibilidad fuera de Linux x86_64.

## Continuación

Ejecutar linux/test-native.sh en consola normal y comprobar la ventana con
--native-real siguiendo README.md. Registrar resultado exacto, sin extrapolar
hardware desde el fixture. La parte 3 queda pendiente; no se inició la
migración de hwmon, RAPL o NVML. La presentación mantiene el modo --real.
