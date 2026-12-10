# Backend nativo Linux — parte 3

Las métricas reales vienen exclusivamente de C. El usuario autorizó retirar la
vía Java anterior; --real y --native-real usan libmace_linux.so. Preview sigue
separado. La implementación nueva aún requiere validación física en Mint.

## Requisitos

Linux x86_64, consola normal sin sudo, C17 (GCC/Clang), CMake >=3.16, CTest y
herramienta de build. Java requiere el JDK 22+ completo y Maven ya usados.
Los JAR/plugins deben estar en linux/.m2/repository para ejecutar offline.
No se instala, actualiza o descarga nada desde las recetas nativas.

## Una receta de pruebas, después la ventana

Desde la raíz del repositorio, para el equipo Intel/NVIDIA ya usado:

```bash
bash linux/test-native.sh --require-cpu-temperature --require-nvidia
echo "EXIT=$?"
```

Si necesitas fijar el JDK, añade --java-home con su carpeta. Las flags estrictas
exigen temperatura CPU y temperatura/VRAM NVIDIA; no exigen potencia, uso ni
ventilador GPU. Sin esas flags se comprueba CPU/RAM, sin acreditar esos sensores.

Orden del script:

1. Build C bajo linux/target/native; **42 CTest esperados en Linux**: 21 de núcleo,
   20 de sensores simulados y 1 de runtime real. Este conteo Linux es esperado,
   no un resultado ejecutado aquí por el agente.
2. Una compilación Java con la receta existente offline, sin añadir dependencias.
3. Codec: 17 casos simulados. FFM: 12 casos contra una biblioteca simulada, sin driver.
4. Seis muestras del backend C real. Requiere al menos las dos últimas válidas
   para CPU/RAM y para cada sensor exigido por flag.

Final esperado:

```text
PASS native_sensors_real=1 cpu_ram_valid_samples=... cpu_temp_valid_samples=... nvidia_temp_vram_valid_samples=... cpu_power_required=0 gpu_usage_fan_required=0 gui_tested=0
PASS native_part3_checks=1 simulated_and_real_separate=1 gui_tested=0
EXIT=0
```

Durante el fixture es esperado el aviso «cierre nativo pendiente; recursos
conservados»: se simula BUSY y después se comprueba el cierre correcto. No es
una observación del cierre físico. Si un paso falla, el script se detiene.

Si pasa, abrir una sola ventana:

```bash
bash linux/run-demo.sh --real --offline
```

Esperado: título **MACE Linux - DATOS REALES C NATIVO**; CPU/RAM y temperatura
CPU; temperatura/VRAM NVIDIA si las flags anteriores pasaron. Potencia RAPL y
los demás campos dependen de soporte/permisos. Intel, uso/fan NVIDIA pueden
quedar en N/D; no son porcentajes cero. Cerrar con la X y anotar inmediatamente:

```bash
echo "EXIT=$?"
```

Anotar si actualiza, si la UI responde, si cierra y si aparece un aviso de
cierre pendiente real. Un código 0 de fixtures no acredita la ventana ni el
hardware. No abrir otra instancia para ocultar un bloqueo ni forzar procesos.

## Comandos por separado

```bash
bash linux/build-native.sh
bash linux/run-demo.sh --check-native-codec --offline
bash linux/run-demo.sh --check-native-ffi --offline
bash linux/run-demo.sh --check-real --require-cpu-temperature --require-nvidia --offline
bash linux/run-demo.sh --check-preview --offline
```

--check-fixtures fue retirado junto al backend Java; usar test-native.sh.
No hay comparación Java/C activa: la parte 2 histórica ya la cubría y su
validación comunicada está en PARTE2-VALIDACION-USUARIO.md.

## ABI y archivos

ABI **Linux 1.1**, independiente de ABI **Windows 1.5**. Tamaños/offsets no
cambian: AbiInfo 40, métricas 24, CPU 80, RAM 48, descriptor GPU 168, GPU 344.
La minor 1 identifica las capacidades hwmon/RAPL/NVML. El nuevo puente exige
>=1.1 y rechaza la antigua .so 1.0 de CPU/RAM: reconstruir con build-native.sh.
Los consumidores 1.0 mantienen compatibilidad binaria de los registros; no se
promete que su UI anterior aproveche correctamente las métricas nuevas.

El classpath Java usa target/native-classes para excluir bytecode antiguo.
La biblioteca simulada queda en target/native/tests; no se enlaza al producto
ni debe distribuirse. ML_PORTABLE_TESTS_ONLY=ON construye solo tests/fixture,
nunca la .so Linux: sus 41 CTest portables no acreditan pthread/dlopen reales.

## Fallos y límites

| Resultado | Acción |
|---|---|
| Falta compilador, CMake/CTest o make | Preparar el toolchain con el responsable; no hay instalación automática. |
| Error de CTest o compilación | Detenerse, comunicar etapa y mensaje saneado; no usar el binario antiguo como recién construido. |
| Maven falla offline | Completar aparte la caché según el flujo autorizado; no introducir descargas durante la presentación. |
| Falta .so o componente no verificable | Reconstruir desde este árbol; no copiar la DLL Windows. El mensaje genérico puede indicar ruta, símbolos, arquitectura o ABI incompatible. |
| RAPL ACCESS_DENIED | Potencia N/D; no ejecutar la app como root ni cambiar permisos para aprobar la prueba. |
| NOT_SUPPORTED NVML | Solo esa métrica queda N/D; no fabricar cero ni cambiar el driver para forzarla. |
| Cierre real pendiente | Se conservan biblioteca/contexto por seguridad; registrar, no afirmar cierre completo ni forzar procesos. |

Límites de descubrimiento: 64 GPU, 32 paquetes RAPL y 512 entradas por listado;
los excesos producen indisponibilidad, no truncado silencioso válido. RAPL
supone como máximo un wrap por intervalo corto; no reconstruye wraps múltiples.
Un driver bloqueado puede detener al trabajador: Poll sigue sin esperarlo,
pero las muestras antes válidas caducan a los 3 s. No hay aislamiento de NVML
en otro proceso ni validación nueva de suspensión/cierre en hardware.
