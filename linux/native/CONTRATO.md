# Contrato propuesto de telemetría C para Linux — parte 1

Fecha: 2026-12-01. Estado: DISEÑO DOCUMENTADO; biblioteca y puente Java todavía
NO IMPLEMENTADOS. La aprobación de la propuesta general no es una prueba del
contrato en Linux. Este documento no cambia la demo ni su comando de ejecución.

## Objetivo y reparto

```text
JavaFX / casos de uso / modelos existentes
                  |
        LinuxNativeSensorsAdapter (Java, futuro)
                  | FFM
        libmace_linux.so (C, futura)
                  |
        /proc + hwmon + RAPL + NVML instalada
```

Java conserva interfaz, gráficas, HUD, reglas de aplicación, publicación de
resultados y Preview. C adquiere, valida y almacena las muestras de hardware.
El adaptador FFM convierte el contrato Linux a HardwareSnapshot y los modelos
existentes; también valida tamaños, códigos y rangos antes de entregarlos.

La biblioteca se llamará **libmace_linux.so**, con símbolos **ML_**. El nombre
explicita la separación de la DLL de Windows. No se modifica ni reutiliza como
si fuera portable el ABI Windows 1.5, sus LUID, layouts, estados 9–16, helper,
LHM, PawnIO, IGCL, manifiestos o política de recuperación.

Plataforma inicial: Linux x86_64 little endian, C17, ABI de llamadas C del
sistema. No se promete ARM ni una versión mínima de glibc sin construir y
probar. Dependencias previstas: libc, pthread y dl; NVML se carga dinámicamente
del controlador instalado y no se redistribuye.

## Versionado y representación

Contrato objetivo Linux **1.0**, independiente del número de versión de la
aplicación y del ABI Windows. Sigue siendo experimental hasta las partes 2 y 3.

- Enteros de ancho fijo; estados y enums se transportan como uint32_t, nunca
  como el tipo enum C. Sin bool, long, wchar_t o size_t en registros públicos.
- Sin punteros de C dentro de los registros. El único puntero público es un
  contexto opaco con propiedad y cierre explícitos.
- Alineación natural de 8 bytes en la plataforma inicial; no utilizar packed.
  El futuro encabezado tendrá comprobaciones estáticas de sizeof y offsetof.
- Todos los registros de salida se inicializan, incluido el padding. Las
  cadenas son UTF-8 terminadas en NUL; PCI usa caracteres ASCII canónicos.
- Una versión mayor distinta se rechaza. Una versión menor solo puede añadir
  funciones o capacidades opcionales sin alterar los registros existentes.
  Cambiar tamaños, offsets o significado exige una nueva versión mayor.
- No seleccionar el backend por variables heredadas. Su activación será una
  opción explícita de desarrollo Linux. Ruta absoluta de biblioteca elegida por
  el script y ABI comprobado antes de iniciar el contexto; no buscar en cwd.
  Esto no constituye aún un esquema de integridad para una release firmada.

Los nombres siguientes son propuestas para el encabezado de la parte 2:

| Registro | Campos, en orden | Tamaño objetivo |
|---|---|---:|
| ML_AbiInfo | Diez uint32: tamaño de este registro, major, minor, bits del puntero, tamaños de Metric, LongMetric, Cpu, Memory, GpuDescriptor y Gpu | 40 |
| ML_Metric | double value; uint64 sample_boottime_ns; uint32 state; uint32 source | 24 |
| ML_LongMetric | uint64 value; uint64 sample_boottime_ns; uint32 state; uint32 source | 24 |
| ML_Cpu | ML_Metric usage, temperature, power; uint32 vendor; uint32 power_scope | 80 |
| ML_Memory | ML_LongMetric total, available | 48 |
| ML_GpuDescriptor | char pci[32]; char name[128]; uint32 vendor_id, device_id | 168 |
| ML_Gpu | ML_GpuDescriptor adapter; uint32 power_scope, reserved; ML_Metric temperature, power, usage; ML_LongMetric fan_percent, fan_rpm, memory_used, memory_total | 344 |

Los tamaños son **calculados, NO VERIFICADOS por compilación**. La tabla de
offsets y su verificación C/FFM se producirán antes de conectar la biblioteca.
El campo reserved se entrega a cero, no selecciona funciones ni proveedores.
No se cambiarán los registros de Windows para adaptar estos tamaños.

## API y propiedad

| Función propuesta | Contrato |
|---|---|
| ML_GetAbiInfo(out, capacity_bytes, out_required_bytes) | Disponible sin contexto. Consulta de tamaño con NULL/0; sin escritura parcial si no cabe. |
| ML_Create(out_context) | Crea caché y trabajador; devuelve sin esperar a sensores o NVML. out_context queda NULL ante error. |
| ML_PollCpu(context, out, capacity_bytes) | Copia la caché CPU; nunca abre archivos ni llama a NVML. |
| ML_PollMemory(context, out, capacity_bytes) | Copia la caché RAM con la misma regla. |
| ML_EnumerateGpus(context, out_array, capacity_entries, out_count) | Copia inventario cacheado. NULL/0 consulta el tamaño; la llamada de copia puede pedir repetir si creció. |
| ML_PollGpu(context, pci, out, capacity_bytes) | Busca por PCI en caché; sin asociación por orden, nombre comercial o índice NVML. |
| ML_RequestStop(context) | Señala parada idempotente; no espera. |
| ML_Close(context, timeout_ms) | Solicita parada y espera como máximo el presupuesto admitido; libera únicamente si todos los trabajadores terminaron. |

Todas devuelven int32 de resultado, separado de los estados por métrica:
OK=0, INVALID_ARGUMENT=1, BUFFER_TOO_SMALL=2, BUSY=3, NOT_INITIALIZED=4,
INTERNAL_ERROR=5. Son códigos nuevos exclusivos de Linux, no MaceStatus Windows.

OK significa registro copiado, no que todas sus métricas sean válidas. Un PCI
ausente puede producir un registro con NO_DEVICE; no se sustituye por otra GPU.
Parámetros inválidos o buffer insuficiente no producen una copia parcial.
Salvo out_required/out_count y el NULL inicial de out_context, las salidas no
se modifican al devolver error de operación. La capacidad se valida antes de
escribir; los punteros deben ser buffers válidos propiedad del llamador.

El llamador serializa cierre y lecturas del mismo contexto. El trabajador
recoge datos sin mantener el bloqueo de caché; solo publica al terminar.
Poll usa adquisición de bloqueo sin espera y puede devolver BUSY, que el
adaptador convierte en una lectura no disponible, nunca en datos simulados.
Las llamadas no se harán desde JavaFX. No se promete tiempo real estricto del SO.

ML_Close admitirá un presupuesto de 0 a 1000 ms. Si el trabajador queda dentro
de una llamada del driver, devuelve BUSY y conserva contexto y biblioteca; el
llamador podrá repetir el cierre fuera de JavaFX. No liberar ni descargar una
biblioteca con un trabajador vivo, ni usar cancelación forzada de pthread.
No añadir watchdog, kill ni acceso privilegiado para resolverlo. El cierre
completo bajo un bloqueo del driver sigue siendo un riesgo a verificar.

## Estados, fuentes y validez

| Código Linux | Estado | Presentación Java |
|---:|---|---|
| 0 | VALID | Valor numérico, incluido cero legítimo |
| 1 | NO_DEVICE | N/D: sin dispositivo |
| 2 | NO_PROVIDER | N/D: sin proveedor |
| 3 | UNSUPPORTED | N/D: no soportado |
| 4 | ACCESS_DENIED | N/D: acceso denegado; no elevar automáticamente |
| 5 | WARMING_UP | Calentando, según tolerancia existente de la UI |
| 6 | READ_FAILED | N/D: error de lectura |
| 7 | DEVICE_INACTIVE | N/D: inactivo |
| 8 | NOT_INITIALIZED | N/D: no inicializado |

El puente traduce mediante switch explícito, nunca ordinal de enum Java.
Un código desconocido se traduce a READ_FAILED y N/D. Cualquier estado no
VALID lleva value=0; la UI no interpreta ese cero como medición.

Fuentes Linux por métrica: NONE=0, PROC=1, HWMON=2, RAPL=3, NVML=4. No se
inyectan estos números en SensorProvider de Windows. El adaptador mantendrá
la presentación Linux actual; NVML se mapea explícitamente a NVIDIA_NVML.
Vendor CPU: UNKNOWN=0, INTEL=1, AMD=2. Ámbito de potencia: UNKNOWN=0,
CPU_PACKAGE=1, GPU_BOARD=2, GPU_CHIP=3. No se suman CPU y GPU como consumo total.
La migración debe conservar los ámbitos acreditados; no adivinarlos por vendor.

| Métrica | Condiciones mínimas adicionales para VALID |
|---|---|
| Uso CPU | Dos contadores /proc/stat coherentes; suma user..steal sin duplicar guest; delta total >0; delta idle en [0,total]; porcentaje [0,100] |
| RAM | MemTotal >0; MemAvailable en [0,total]; unidad kB convertida a bytes sin overflow; disponibles no se sustituyen por MemFree |
| Temperatura CPU | hwmon coretemp/k10temp; sin fault; valor coherente en °C; selección de package/Tdie, después Tctl y después máximo de cores, conservando la demo |
| Potencia CPU | Dominio RAPL package legible; dos muestras; máximo y contadores coherentes; conversión µJ/ns a W, wrap controlado; ámbito CPU_PACKAGE |
| NVIDIA | API correcta para la PCI; retorno SUCCESS; datos de la métrica coherentes; error de una consulta no invalida las otras |
| Uso GPU | Consulta disponible y porcentaje [0,100]; NOT_SUPPORTED permanece UNSUPPORTED, no cero ni aproximación por VRAM |
| Ventilador GPU | Lectura asociada a esa GPU y unidad acreditada; cero legítimo permitido; no convertir PWM a RPM ni usar el ventilador ASUS como si fuera NVIDIA |
| VRAM | Capacidad >0; usados y libres no negativos y no superiores al total; unidades bytes |

Los double válidos deben ser finitos. Los uint64 convertidos a modelos Java
deben caber en long positivo. La lectura nativa no crea sensores ausentes.
No se instala ni utiliza PawnIO, LHM o su helper .NET en este backend Linux.

## Muestreo y caducidad

- Trabajador con objetivo de 1 Hz, sin sondeos concurrentes del mismo proveedor.
- CLOCK_BOOTTIME para antigüedad: incluye suspensión. No comparar directamente
  este timestamp con System.nanoTime; el puente usa su propio tiempo Java para
  los modelos y C decide la caducidad de las muestras nativas.
- Caducidad al alcanzar **3 segundos**. Tolera hasta dos intervalos de sondeo
  perdidos; si edad >=3 s, Poll entrega READ_FAILED y cero en métricas antes válidas.
  No se renueva el timestamp al devolver una copia de caché.
- Primer diferencial CPU/RAPL: WARMING_UP. Si entre muestras transcurren más
  de 5 s, contador retrocede o cambia su rango, reiniciar la línea base; no
  conservar una cifra anterior como válida después de suspender y reanudar.
- Por métrica se almacena el momento de su adquisición, no el de publicación
  del lote. Una llamada lenta posterior no rejuvenece lecturas anteriores.
- Los fallos se publican como estados no válidos; no retener indefinidamente
  el último valor válido ni hacer fallback silencioso Java/Preview.

## Plan de implementación y aceptación

**Parte 2, CPU y RAM:** encabezado, CMake Linux independiente, trabajador,
parser de /proc, caché, reloj, cierre y puente FFM. Las otras métricas quedan
explícitamente no disponibles en esta primera integración. Ensayos de fixtures
para deltas, overflow, permisos, primera muestra y caducidad; prueba ABI C/FFM;
comparación física Java/C sobre la misma máquina, aceptando diferencias de
ventana de muestreo en CPU. No ejecutar ambas implementaciones como dos UI.

**Parte 3, sensores:** añadir hwmon, RAPL y NVML, conservar asociación PCI y
independencia de errores. Pruebas sin hardware y comandos físicos al usuario.
No intentar habilitar uso/fan en la 920M contra NOT_SUPPORTED. Inventario de
procesos, RSS y funciones de control quedan en Java y fuera de esta migración.

La vía C tendrá activación explícita; el comando real actual y Preview se
conservan. No sustituir la demo por defecto antes de comprobar ABI, CPU/RAM y
sensores en Linux. No afirmar equivalencia física solo por aprobar fixtures.

## Archivos previstos y posibles conflictos de integración

Nuevos: linux/native/include/, src/, tests/, CMakeLists.txt, receta de build y
clases Java Linux para FFM. Compilados y resultados irán bajo linux/target/.

Antes de editar archivos existentes en las partes 2–3, avisar por posible
conflicto con trabajo de compañeros: linux/run-demo.sh, LinuxDemoLauncher.java,
RealSession.java y, si cambia la etiqueta del proveedor, LinuxPreviewApplication.java.
No hay necesidad prevista de modificar native/, app/, helper/, packaging/ o
sus contratos para esta implementación. Una necesidad nueva se explicará antes.

No hay builds, descargas, cambios del sistema, commits, push ni ejecución del
producto asociados a esta parte documental.
