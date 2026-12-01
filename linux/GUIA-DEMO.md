# Demo Linux: preparación y presentación

01/12/2026. Fuentes actuales en `LHM_implementado`; no es un instalador ni una
release distribuible. Usa la laptop y el JDK con los que hiciste la prueba
satisfactoria del Paso 2, sin actualizar drivers o herramientas antes de exponer.

**Confirmado por el usuario:** el Paso 2 devolvió lo esperado; la UI presenta
los datos pedidos de CPU y NVIDIA; la Intel integrada muestra N/D. No se
atribuyen valores, campos concretos de potencia/ventilador, versión de JDK,
renderizador o duración de la prueba que el usuario no haya especificado.

## Comandos preparados

Desde una terminal normal de Mint situada en la raíz de las fuentes MACE:

```bash
# Usa la carpeta del JDK que ya funciono; sustituye este marcador.
DEMO_JDK="/ruta/al/JDK-que-utilizaste"
bash linux/preflight.sh --java-home "$DEMO_JDK"
```

El preflight solo lee entorno y archivos: enumera hwmon, GPU PCI y permisos
RAPL. **No compila, no carga NVML ni ejecuta propuestas de sudo/chmod/modprobe.**
Un PASS acredita detección/lectura permitida de archivos y prerrequisitos,
no lecturas físicas válidas ni disponibilidad de cada función NVML.

```bash
# Prueba fisica breve, sin ventana; usa la cache ya preparada en Mint.
bash linux/run-demo.sh --java-home "$DEMO_JDK" --check-real --require-nvidia --offline

# Ventana con datos reales.
bash linux/run-demo.sh --java-home "$DEMO_JDK" --real --offline
```

No cambiar permisos RAPL para poder presentar: potencia CPU N/D es aceptable.
Si faltan dependencias offline, resolverlas antes del ensayo, fuera de la
presentación, con el flujo ya descrito en [README](README.md). No descargar
controladores ni ejecutar la app como root para intentar arreglar un sensor.

## Lista de verificación: diez minutos antes

| Momento | Acción | Listo cuando… |
|---|---|---|
| T−10 | Abrir la terminal de la sesión gráfica y situarse en la raíz; definir DEMO_JDK | Es la misma preparación que ya funcionó; usuario normal y una sola instancia |
| T−9 | Ejecutar preflight | Sin requisitos obligatorios pendientes; reconocer que PCI/NVML presentes no prueban cada métrica |
| T−8 | Ejecutar --check-real --require-nvidia --offline | Resultado esperado de CPU/RAM y temperatura/VRAM NVIDIA; primeros diferenciales pueden estar calentando |
| T−7 a T−5 | Prueba de humo de dos minutos descrita abajo | UI real actualiza datos y cierra con normalidad; se anota el resultado |
| T−5 a T−4 | Abrir y cerrar Preview de respaldo; si requiere software, comprobarlo ahora | Banner de simulación visible y cierre normal en esa sesión |
| T−4 a T−3 | Reabrir el modo real elegido, con --software solo si fue necesario | Panel listo; no hay una segunda ventana MACE olvidada |
| T−3 a T−2 | Revisar selector NVIDIA/Intel, CPU y RAM | Sin confundir N/D con cero; no se promete uso/fan/potencia NVIDIA si no están soportados |
| T−2 a T−1 | Confirmar qué se explicará y qué se omite | Caja negra, cierre de procesos, instalador y paridad Windows fuera de la demostración |
| T−1 a T0 | Dejar el panel principal listo y los comandos de respaldo accesibles | No se realizan cambios de driver, permisos, JDK o paquetes durante la presentación |

Si el modo real no cumple sus requisitos, elegir Preview y anunciarlo. Si
faltan JDK/GTK/sesión gráfica, Preview también puede fallar: no prometer que
resuelve esos prerrequisitos. No abrir dos instancias para ocultar un bloqueo.

## Prueba de humo manual: abrir, observar dos minutos, cerrar

Esta prueba queda **PENDIENTE DE EJECUCIÓN POR EL USUARIO**. La confirmación
general del Paso 2 no acredita su duración exacta ni el cierre del modo real.

1. Ejecutar el comando --real anterior sin otra instancia MACE abierta.
2. Cuando la ventana sea visible, empezar a contar **120 segundos** con un
   reloj. El tiempo de compilación anterior a la ventana no cuenta.
3. Observar CPU/RAM y NVIDIA. No es necesario provocar carga: una temperatura
   estable o uso real de 0 % pueden ser correctos. Intel N/D y campos NVIDIA
   no soportados no son por sí mismos un fallo de esta prueba.
4. Navegar entre CPU, RAM y GPU; comprobar que la UI responde. Mostrar el HUD
   únicamente si se desea verificarlo también, sin afirmar soporte de videojuegos.
5. Tras dos minutos, cerrar con la X. Deben desaparecer la ventana y el HUD
   si estaba abierto y debe regresar la terminal, sin errores visibles.
6. Inmediatamente al volver a la terminal:

```bash
demo_exit=$?
printf 'SMOKE_EXIT=%s\n' "$demo_exit"
```

No ejecutar otro comando entre la salida de MACE y guardar `$?`. Esperado:
**0**, junto con las observaciones anteriores; el código por sí solo no prueba
renderizado correcto o ausencia de un error visual.

Anotación mínima, sin rutas personales ni nombres de usuario/equipo:

```text
Modo: real / real software / Preview
120 s contados desde la ventana visible: SI / NO
CPU y RAM visibles/actualizados: SI / NO / detalle
NVIDIA temperatura/VRAM: SI / NO / detalle
Intel integrada: N/D / otro resultado
UI responde: SI / NO
HUD probado: SI / NO; resultado si se probo
X cerro ventana y HUD si estaba abierto: SI / NO
Volvio a terminal y SMOKE_EXIT: ...
Errores visibles o texto saneado: ...
```

Si algo falla, registrar **FALLO OBSERVADO** y el alcance; no convertirlo en
aprobado porque la misma versión funcionó antes. No usar comandos de kill
por nombre ni cambiar el sistema como parte de esta prueba.

## Guion de cinco minutos

| Tiempo | Mostrar y explicar |
|---|---|
| 0:00–0:40 | Panel principal y título **DATOS REALES**. MACE muestra métricas disponibles del equipo Linux, con estado individual. Indicar que es una demo desde fuentes |
| 0:40–1:40 | CPU: uso y temperatura. RAM: total, disponible y usada. Explicar que las gráficas se actualizan con el sondeo; si potencia CPU está N/D, es una limitación de acceso/proveedor, no un cero físico |
| 1:40–2:40 | Seleccionar NVIDIA: temperatura y VRAM. Mostrar N/D en las métricas que la 920M no exponga; un campo no soportado no invalida los demás |
| 2:40–3:20 | Seleccionar Intel integrada: está detectada aunque sus métricas puedan ser N/D. No se toma la temperatura CPU como si fuera un sensor de esa GPU |
| 3:20–4:20 | Gráficas en memoria y navegación. Si el HUD se ensayó, mostrarlo como overlay de escritorio; si no se ensayó, mantener el dashboard. No presentar caja negra persistente o respuesta de ventanas como implementadas |
| 4:20–5:00 | Cerrar el alcance: lectura CPU/RAM/NVIDIA, N/D explícito y respaldo simulado. La demo no incluye instalador/firma, terminación real de procesos ni paridad completa con Windows. Cerrar con la X si corresponde |

Si la potencia CPU es válida, describirla como **CPU package**, no como consumo
total del portátil. Nunca sumar CPU y GPU como si sus ámbitos fueran disjuntos.

## Plan B: Preview explícito y renderizado por software

Primero cerrar manualmente la ejecución anterior. Para un fallo únicamente de
renderizado del modo real, usar la variante previamente comprobada:

```bash
bash linux/run-demo.sh --java-home "$DEMO_JDK" --real --offline --software
```

Si el problema está en sensores o el modo real no es utilizable:

```bash
bash linux/run-demo.sh --java-home "$DEMO_JDK" --preview --offline
```

Si Preview también necesita renderizado software:

```bash
bash linux/run-demo.sh --java-home "$DEMO_JDK" --preview --offline --software
```

Antes de mostrarlo, decir: **«Ahora usaré datos simulados para mostrar la
interfaz; no son mediciones de esta laptop»**. Mantener visible su banner;
también el HUD y los procesos de Preview son simulados. No existe fallback
automático y los resultados de Preview no validan sensores físicos.

Si la ejecución previa no cierra, no abrir otra simultáneamente ni afirmar
que el cierre pasó. Ese bloqueo y cualquier prerrequisito ausente requieren
diagnóstico aparte; no se ejecutan acciones automáticas para forzar procesos.
