# Backend C Linux — parte 2: CPU y RAM

Estado: implementación experimental con activación explícita. No sustituye la
demo Java validada para la presentación. La compilación y la ejecución físicas
en Mint están **NO VERIFICADAS** por el agente; ver PARTE2-RESULTADOS.md.

## Reparto actual

| Modo | CPU/RAM | Temperatura/potencia CPU y sensores GPU | Procesos/UI |
|---|---|---|---|
| --real, comando habitual | Java /proc | Implementación Java existente | Java |
| --native-real, nuevo y explícito | Java FFM → libmace_linux.so → /proc | N/D; pendientes de parte 3 | Java |
| --preview | Simulados | Simulados | Preview explícito |

El modo C enumera las GPU por PCI para distinguir una GPU presente sin sensores
de una GPU ausente. No carga NVML, LHM, .NET ni PawnIO en esta parte. El uso y
los ventiladores de la 920M no se intentan inventar o habilitar.

## Requisitos

- Linux x86_64, terminal normal, sin sudo/root.
- Compilador C17 (GCC o Clang), CMake >=3.16, herramienta de build y CTest.
- El mismo JDK 22+ completo y Maven que ya funcionan para la demo.
- Dependencias Java existentes en linux/.m2/repository para el modo offline.
- Sesión gráfica para abrir la UI; las comprobaciones no necesitan ventana.

No hay instalación automática ni modificación de PATH/JAVA_HOME del equipo.
La compilación usa el toolchain que CMake encuentre; no instala controladores.
La biblioteca es un build de desarrollo, no un artefacto aprobado para distribuir.

## Procedimiento mínimo, desde la raíz del repositorio

Cerrar normalmente cualquier ventana MACE anterior. No hacer pruebas en paralelo
con la presentación ni abrir ambas UI para comparar.

### 1. Compilar y comprobar sin ventana

```bash
bash linux/test-native.sh
echo "EXIT=$?"
```

Si necesitabas seleccionar el JDK, usa en su lugar:

```bash
bash linux/test-native.sh --java-home "$JAVA_HOME"
echo "EXIT=$?"
```

JAVA_HOME debe ser la carpeta del JDK Linux que ya funcionó; también se puede
pasar esa ruta directamente. No cambiar globalmente las variables del equipo.

El script, en orden:

1. Construye la biblioteca, los tests C y la biblioteca de fixtures bajo linux/target/native.
2. Ejecuta CTest: **21 casos de núcleo y 1 runtime Linux**, 22 esperados.
3. Compila Java una vez con la receta existente en modo offline.
4. Ejecuta **9 casos del codec**, **8 casos FFM simulados** y una comparación real.
5. Lee seis pares de muestras CPU/RAM C/Java, con al menos dos pares válidos y
   capacidad total RAM coincidente. Las ventanas de CPU y los instantes de
   MemAvailable difieren; no se exige igualdad de porcentajes o RAM disponible.

Final esperado:

```text
PASS native_cpu_ram_real=1 valid_pairs=... comparison=contract_and_total_capacity timing_equivalence_asserted=0 gpu_sensors_tested=0 gui_tested=0
PASS native_part2_checks=1 simulated_and_real_separate=1 gui_tested=0
EXIT=0
```

El aviso «cierre nativo pendiente; recursos conservados» **durante el fixture**
es esperado: simula ML_Close=BUSY y comprueba después el cierre correcto.
No se debe confundir con un cierre pendiente en el backend real.

Si falla CTest, el codec, FFM o la comparación, el script se detiene con código
no cero. No avanzar a la parte 3 dando esas pruebas por aprobadas. Compartir
la etapa y el mensaje saneado; no versionar logs con rutas o datos locales.

### 2. Comprobar la ventana nativa

```bash
bash linux/run-demo.sh --native-real --offline
```

Añade el mismo --java-home usado antes si fue necesario. Esperado:

- Título **MACE Linux - C NATIVO CPU/RAM** y banner que indica el alcance.
- Uso CPU puede empezar en Calentando y después actualizarse; RAM total y disponible válidas.
- CPU temperatura/potencia y métricas de las GPU en N/D en este modo.
- CPU/RAM no se sustituyen por Java si la biblioteca falla.
- Navegación y cierre con X responden. Después del cierre ejecutar inmediatamente:

```bash
echo "EXIT=$?"
```

Anotar código, si se actualiza CPU/RAM, si aparece el título correcto y si se
cerró sin aviso de cierre pendiente. GUI y hardware no se acreditan solo con
el código de salida de un fixture.

### 3. Volver a la demo preparada

Cerrar la ejecución anterior con la X y usar el comando habitual:

```bash
bash linux/run-demo.sh --real --offline
```

No requiere borrar, renombrar o sustituir bibliotecas. Preview conserva su
comando --preview. No actualizar JDK, paquetes o driver antes de presentar.

## Comandos por separado para diagnóstico

```bash
bash linux/build-native.sh
bash linux/run-demo.sh --check-native-codec --offline
bash linux/run-demo.sh --check-native-ffi --offline
bash linux/run-demo.sh --check-native --offline
```

Solo --check-native lee CPU/RAM reales para comparar. --check-native-ffi carga
libml_abi_fixture.so, no la biblioteca de producto; nunca acredita hardware.
La biblioteca de fixtures queda en target/native/tests y no se debe distribuir.

## Fallos posibles

| Resultado | Interpretación y acción |
|---|---|
| Falta cc, CMake, make o CTest | Preparar el toolchain con el responsable del equipo; la receta no instala nada. La demo Java sigue disponible. |
| Error de compilación o CTest | Guardar el nombre del test y error saneado. No ocultarlo ni usar un binario viejo como si fuera recién construido. |
| Faltan dependencias Maven offline | La caché local no está completa. No retirar --offline durante la presentación; resolver aparte con la receta Java previamente autorizada. |
| Falta libmace_linux.so | Ejecutar build-native.sh y resolver su primer fallo. No copiar la DLL de Windows. |
| Componente nativo no pudo verificarse | Ruta, símbolos, arquitectura o ABI incompatibles. Reconstruir desde este árbol y recoger el punto del fallo; el mensaje de aplicación es genérico. |
| WARMING_UP inicial | Falta el primer intervalo diferencial; no es una temperatura ni un uso cero. Si persiste, registrar el fallo. |
| N/D en temperatura, potencia o GPU | Esperado en parte 2; esas lecturas se migran en parte 3. |
| Diferencia de uso CPU C/Java | Pueden muestrear ventanas distintas; comparar validez/rango, no prometer porcentajes idénticos. |
| Aviso de cierre pendiente en modo real | El contexto sigue conservado para evitar descargar código con un trabajador vivo. Registrar; no forzar procesos ni afirmar cierre completo verificado. |

## Comprobación portátil reproducible (desarrollador)

Existe ML_PORTABLE_TESTS_ONLY=ON: produce únicamente test_linux_core y
ml_abi_fixture, **nunca** libmace_linux.so. Permite comprobar tipos y parsers
en un host distinto; no acredita pthread, CLOCK_BOOTTIME ni lectura de /proc.

```bash
cmake -S linux/native -B linux/target/native-portable -DML_PORTABLE_TESTS_ONLY=ON -DBUILD_TESTING=ON
cmake --build linux/target/native-portable
ctest --test-dir linux/target/native-portable --output-on-failure
```

En Windows hay que seleccionar el generador/toolchain GCC disponible. Todos
los resultados quedan bajo target, ya excluido por .gitignore. No empaquetar
la carpeta target completa ni la biblioteca de fixtures.
