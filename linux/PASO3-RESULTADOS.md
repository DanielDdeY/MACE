# Linux demo — Paso 3: preparación de la presentación

**01/12/2026 · LHM_implementado · base c1b53bc.** Árbol limpio al empezar.
Se continúa en esta rama tras la incorporación de Linux solicitada por el
usuario. No se cambia de rama, crea commit, hace push, PR o merge.

## Confirmación recibida del Paso 2

El usuario indicó que el Paso 2 devolvió satisfactoriamente lo esperado,
que se ve la UI con los datos pedidos de CPU y NVIDIA, y que la Intel
integrada devuelve N/D. Acepta esa primera prueba como satisfactoria.

| Evidencia | Estado y alcance |
|---|---|
| Apertura/cierre de Preview del Paso 1 | VERIFICADO POR EL USUARIO, confirmación anterior |
| Resultado esperado del Paso 2 | VERIFICADO POR EL USUARIO como primera prueba satisfactoria; no se adjuntaron salidas literales |
| UI real con datos CPU/NVIDIA e Intel integrada N/D | VERIFICADO POR EL USUARIO, con ese alcance; no medido por el agente |
| Valores y estados de cada campo, RAPL, JDK y renderizador usados | NO VERIFICADO en ese detalle; no se deducen de la confirmación general |
| Observación de 120 segundos y cierre del modo real en el Paso 3 | PENDIENTE DE MANUAL; no lo acredita la prueba general anterior |

No se reescribe el informe histórico del Paso 2 para aparentar que se disponía
entonces de esta confirmación. Este documento y los documentos operativos
recogen el estado más reciente.

## Cambios por archivo

| Archivo | Cambio |
|---|---|
| `preflight.sh` | Añade inventario de sensores/archivos al chequeo de entorno; mantiene el funcionamiento de solo lectura |
| `sensors-info.sh` | Comprueba accesibilidad de /proc/stat y /proc/meminfo, candidatos coretemp/k10temp, GPU PCI y zonas package RAPL; presenta faltantes y propuestas manuales |
| `GUIA-DEMO.md` | Checklist de los diez minutos previos, guion de cinco minutos, respaldo Preview/software y procedimiento/anotación de humo de dos minutos |
| `README.md` | Enlaza la guía, describe el preflight ampliado y registra la confirmación inicial del usuario |
| `DEUDA-DEMO.md` | Distingue esa confirmación de los pendientes físicos restantes y del pulido posterior |
| `PASO3-RESULTADOS.md` | Este informe y alcance de verificación |

Solo se cambia contenido bajo `linux/`. No cambian Java, los colectores de
sensores/FFM, POM, dependencias, UI de producto, fuentes Windows, helper, ABI,
protocolo, manifiestos, workflows, imagen Windows ni el punto de guardado.

## Preflight: qué prueba y qué no

- Consulta JDK/javac, Maven presente, sesión, GTK/X11 y bibliotecas detectables
  por la caché del sistema; no ejecuta Maven ni resuelve dependencias.
- Enumera hwmon por nombre y archivos de temperatura legibles, sin fijar un
  índice hwmonN. Detecta por PCI las GPU de clase gráfica/VGA/3D.
- Si no hay un chip CPU identificado y reconoce Intel/AMD, imprime una
  propuesta de `sudo modprobe coretemp` o `sudo modprobe k10temp`. **No la ejecuta.**
- RAPL inaccesible puede producir propuestas por archivo de `sudo chmod a+r`
  y restauración al modo original. **No cambia permisos.** Siguen siendo
  opcionales, con sus implicaciones explicadas; potencia CPU N/D no bloquea la demo.
- No existe un comando universal seguro para instalar un driver NVIDIA o
  exponer una zona RAPL ausente. Se informa de esa limitación y de consultas
  manuales, sin inventar un instalador o ejecutar cambios del sistema.
- No carga NVML ni comprueba sus funciones, no abre ventanas, no mide valores,
  no activa módulos y no escribe archivos de configuración o sensores.

**Código 0:** entorno y archivos obligatorios detectados/legibles, con
`measured_values_verified=0` y `nvml_functions_probed=0`. No equivale a un
PASS de mediciones. **Código 2:** falta un requisito obligatorio o no se pudo
comprobar. Una GPU Intel N/D, RAPL ausente o una función NVIDIA no soportada
no invalidan por sí solas CPU/RAM y las otras métricas disponibles.

## Comprobaciones ejecutadas desde Windows

| Comprobación | Resultado |
|---|---|
| Bash -n: common, preflight, run-demo y sensors-info | PASS, 4 scripts |
| Ayudas de preflight/sensors-info y argumento desconocido | PASS; ayudas código 0 y rechazo código 2 |
| Clasificación PCI con tres constantes ficticias | PASS; VGA/3D reconocidas, otra clase excluida; SIMULADO, sin dispositivo real |
| Revisión de efectos de los scripts | Propuestas sudo/chmod/modprobe son texto; lecturas e inventario, sin ejecución de esas propuestas |

Git Bash se ejecutó fuera del aislamiento que anteriormente impedía su inicio,
tras la solicitud correspondiente; no usa RunAs ni activa privilegios de
administrador. Las ayudas no ejecutan el inventario físico en Windows.

No se recompiló Java ni se repitieron los 18 checks de sensores o las suites
Windows: no se modificaron sus entradas de producto. Los resultados anteriores
conservan su alcance y fecha; no se anuncian como una ejecución nueva.

## Entrega manual para Mint

Actualizar los archivos de Linux y seguir [GUIA-DEMO.md](GUIA-DEMO.md).
Desde la raíz de MACE, con DEMO_JDK apuntando al JDK que ya funcionó:

```bash
bash linux/preflight.sh --java-home "$DEMO_JDK"
bash linux/run-demo.sh --java-home "$DEMO_JDK" --real --offline
```

Cuando aparezca la ventana, observar **dos minutos completos**, cerrar con la
X y anotar si desaparecen ventana/HUD y regresa la terminal. Guardar `$?`
inmediatamente al regresar; esperado 0 junto con ausencia de errores visibles.
El procedimiento no fuerza cierres ni afirma ejecutada esa prueba.

El respaldo es explícito, tras cerrar la ejecución anterior:

```bash
bash linux/run-demo.sh --java-home "$DEMO_JDK" --preview --offline
```

Añadir --software si fue necesario para renderizar. Anunciar simulación y
conservar su banner; no presentar esos valores como mediciones de la laptop.
Un JDK/GTK/sesión gráfica ausentes también afectan a Preview.

## NO VERIFICADO y parada

- Ejecución del preflight ampliado sobre Mint y su inventario concreto.
- Humo de 120 s, cierre real, HUD y retorno exacto de esta nueva preparación.
- Si el usuario necesitó o necesita software rendering; no fue indicado.
- RAPL por campo, cambios/restauración de permisos, suspensión, reinicio de
  contadores y casos excepcionales del driver. No se ensayan en el Paso 3.
- Revisión legal, empaquetado, firma, seguridad, paridad completa y futuros
  instaladores Linux: fuera de alcance, sin atribuir aprobación por una demo.
- Continúan 834 archivos Maven cache versionados en esta rama; no se borran,
  retiran del índice ni alteran en este paso de preparación.

**Preparación del Paso 3 entregada; validación manual pendiente.** No se
inicia trabajo posterior a la demo ni se publica el producto por esta entrega.
