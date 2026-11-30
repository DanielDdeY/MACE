# Revisión del pull — Parte 3: impacto en la candidata

Fecha: **2026-11-29**, America/Lima. Verificación local, sin red y sin administrador.
Complementa las Partes 1 y 2; no reescribe sus resultados históricos.

## 1. Alcance y separación de fuentes

- HEAD de partida: **6c2e51c**, rama LHM_implementado. Su producto coincide con
  **73918ec**, extremo del pull; el commit posterior solo contiene documentación.
- Se creó un clon local independiente, sin hardlinks ni submódulos, en
  `native/build/revision-pull-parte3-20261129-01/source`.
- **Este clon prueba el producto actual sin parches de migración.** No es una
  nueva candidata Java 25 ni reemplaza la candidata histórica **0352f58**.
- No se ejecutan Java/JUnit, Maven, MACE, Preview ni el helper físico. La
  publicación del helper es preparación de archivos para los pins de CTest.
- No se ejecutan workflows, instaladores o acciones sobre servicios, registro,
  HVCI, máquinas externas o remoto. No se descargan dependencias.

## 2. Vigencia de la candidata y parches

**VERIFICADO por comparación Git:** los ocho archivos modificados por la
candidata siguen idénticos entre **8de433b** y HEAD: POM, Directory.Build.props,
tres csproj, dos locks y stage-runtime.ps1. También siguen iguales todos los
destinos adicionales de los parches, incluido probar-mono-manual.ps1.

| Parche | --check normal | --check --unidiff-zero | Interpretación |
|---|---:|---:|---|
| CANDIDATA-CONSERVAR-MONO | 1 | 0 | Requiere la opción explícita para hunks sin contexto. |
| CANDIDATA-EXCLUIR-MONO | 1 | 0 | Mismo formato; alternativa combinada, no sumar a la anterior. |
| DISABLE-TRANSITIVE-FRAMEWORK-DOWNLOADS | 0 | 0 | Comprobación textual satisfactoria. |
| JDK-JAVAFX | 0 | 0 | Propuesta histórica; el éxito no la vuelve receta vigente. |
| METADATOS-LICENCIA | 0 | 0 | Comprobación textual satisfactoria. |
| MONO-EXCLUSION | 0 | 0 | Propuesta parcial histórica. |
| MONO-EXPERIMENTO-COMPLETO | 1 | 0 | Requiere la opción de contexto cero. |
| MONO-MOTIVOS | 1 | 1 | Corrección ya incorporada; no reaplicar. |

Los ocho parches siguen iguales respecto de la base; **ninguno fue aplicado**.
Los resultados no demuestran compatibilidad funcional, legal ni de runtime.
La composición histórica de la candidata fue MONO-EXPERIMENTO-COMPLETO +
CANDIDATA-CONSERVAR-MONO + DISABLE-TRANSITIVE; el segundo aporta cambios comunes
Java/MIT y no revierte la exclusión del primero.

**La candidata no queda actualizada por esta revisión.** Su fuente conserva
HEAD 0352f58 y no incorpora los cambios Java ni de empaquetado del pull. B24
sigue abierto. Mantener esa base o trasladar la migración a otra requiere una
decisión y una nueva validación; no se ha reconstruido ni integrado nada.

## 3. Dependencias y resolución offline

**VERIFICADO:** no cambian POM, tres csproj, tres locks ni global.json frente a
8de433b. El pull no introduce coordenadas, versiones ni plugins nuevos en esos
archivos. Tampoco modifica los índices del lote de **192 JAR y 28 NuGet**.

El código actual conserva Java 22, JavaFX 22.0.2 y Mockito 5.12.0. Los JAR del
lote para Java 25/JavaFX 27/Mockito 5.20 corresponden a la migración pendiente;
no se presenta el producto actual como si usara esas versiones.

El bloqueo de Surefire por commons-io 2.15.1 y las 17 coordenadas de metadatos
ya documentadas no reciben solución en este pull. El informe del bloqueo se
añadió después de 8de433b, antes del pull; no es una nueva dependencia de este.
**Java/JUnit permanece NO VERIFICADO**: no se intenta resolver ni descargar el
suplemento. No se afirma que el primer faltante sea el único.

Para CTest/helper se cotejaron los **28 nupkg locales** con el índice privado
del lote autorizado y se usó un feed aislado con sus únicas fuentes locales.
Restore locked-mode, SDK instalado 10.0.401 y runtime 10.0.12. Se pasaron solo
por CLI `NuGetAudit=false` y `DisableTransitiveFrameworkReferenceDownloads=true`.
La segunda evita los packs especulativos; no se incorpora a ningún archivo.
Esto valida esta receta de pruebas, no la receta predeterminada de CI/Build-Helper.
La auditoría offline desactivada **no acredita ausencia de vulnerabilidades**.

## 4. Empaquetado, manifiestos y pins

| Elemento | Hecho e impacto |
|---|---|
| package-windows.bat | MACE_APP_VERSION puede sustituir 1.0.0. Un futuro empaquetado con esa variable puede cambiar metadata y hashes. No se empaquetó aquí. |
| preview-launcher.properties | Añade win-menu=true y win-shortcut=false. Su efecto en el instalador nuevo no se probó. |
| stage-runtime, manifiesto UAC y helper | Sin cambios por el pull; lista blanca y lógica de pins no se modifican. |
| Workflow de release | Los riesgos de publicación/instalador siguen en B23; no se ejecutó ni se reutilizó como receta offline. |
| Publicación de prueba actual | 207 archivos; 205 entradas artifact-manifest y 202 runtime. Conserva los tres activos Mono porque las fuentes están sin parchear. |
| Publicación histórica de la candidata | 204 archivos / 202 entradas artifact / 199 runtime, según su campaña anterior. No se reutiliza esa aprobación para el producto actual. |
| Imagen de referencia | 370 archivos, 147.787.297 bytes; mismos nombres y SHA-256 que el snapshot anterior: 0 añadidos, eliminados o modificados. |
| Imagen candidata | No se ha generado. Exclusión final de Mono, nueve JAR runtime, ausencia de JAR de pruebas/plugins y pins de una imagen nueva: NO VERIFICADO. |

La DLL de producción de pruebas usa el manifiesto de **su propia** publicación,
no el de la referencia ni el de la candidata anterior. No se firma nada ni se
certifica elegibilidad SignPath. Las obligaciones legales pendientes continúan.

## 5. Regresión ejecutada y límites

| Suite | Histórico | Resultado de esta revisión | Alcance |
|---|---:|---|---|
| Helper | 105 | **105/105**, salida 0 | Checks simulados por defecto, sin argumentos físicos. |
| CTest desarrollo | 76 | **76/76**, salida 0 | DLL y fixtures compilados del clon actual. |
| CTest producción | 77 | **77/77**, salida 0 | Incluye lhm_actual_production_ignores_environment. |
| check-protected-telemetry | Aprobado | **PASS**, salida 0 | Comparación del clon contra el respaldo protegido. |
| audit-retired-providers | 181 aceptadas / 0 inesperadas | **181 / 0**, salida 0 | TSV medido de 181 filas, sin relajar reglas. |
| Java/JUnit | Objetivo anterior 347 + 1 omitida | **0 ejecutadas; NO VERIFICADO** | Exclusión expresa de esta revisión, no una suite aprobada ni una nueva ejecución fallida de Maven. |
| Payload / imagen / administrador | Evidencia histórica separada | **NO VERIFICADO aquí** | No forman parte de las ejecuciones autorizadas de Parte 3. |

**Diferencias numéricas: cero** en las cinco comprobaciones solicitadas y
ejecutadas. No se cuenta Java como aprobada. Los cambios Java del pull no
quedan validados por los resultados nativos ni por el helper.

MSVC **19.51.36257.0**, Visual Studio 18 x64. Versiones PE medidas: ambas DLL
**1.5.0.0**, helper publicado **1.1.1.0**. abi_exports y abi_layouts pasan en
ambos perfiles: símbolos requeridos, ABI 1.5 y tamaños CPU 56, GPU 104,
inventario 296 y legado 28. La lectura independiente de las tablas PE cuenta
**24 funciones exportadas y 24 nombres** en cada DLL, sin ejecutarlas para
ese conteo. El pin generado de producción coincide con el
manifiesto publicado propio. Su proyecto mace_native no contiene la inyección
de auditoría ni MACE_LHM_TEST_HOOKS=1. Authenticode permanece desactivado como
en la configuración de pruebas sin firma; esto no acredita una release firmada.

### Procesos y aislamiento del arnés

Se reutilizó la infraestructura de auditoría de procesos, adaptada mediante
copias privadas a la nueva raíz. Cada caso comprueba token normal y ausencia
de MACE/Preview/helper antes de empezar. Registra PID y fecha de creación;
el supervisor no termina procesos ni limpia supervivientes automáticamente.

Los fixtures C reciben una instrumentación externa de prueba, no un parche a
las fuentes: registro de creación y comprobación de identidad antes de
TerminateProcess; el fixture de seguridad limita su enumeración a sus hijos.
La DLL real mace_native queda excluida de la inyección. Los jobs y sus cierres
forman parte de las propias pruebas simuladas. No hay terminación por nombre.
Las evidencias por caso quedan privadas e ignoradas bajo esta raíz de build.

**Medición final:** 154 casos instrumentados (153 CTest + un ejecutable de
checks helper), **583 identidades PID/creación**, **0 supervivientes** y
**0 identidades sin resolver**. Cero terminaciones realizadas por el supervisor.
El journal registra estas peticiones explícitas de TerminateProcess:

| Caso, en desarrollo y producción | Peticiones por perfil | Destino del fixture |
|---|---:|---|
| lhm_job_abrupt-parent | 1 | Proceso de prueba que simula la muerte del padre; descendientes contenidos en su job. |
| lhm_security_relaunch | 1 | Hijo propio del fixture de relanzamiento. |

Son **4 peticiones registradas en total**, no el recuento de todas las muertes:
el cierre de jobs, EOF y salidas normales también finalizan procesos. Los
result.json y journals privados detallan identidades y eventos por caso; no
se deduce una causa de muerte individual únicamente porque ya no esté vivo.

Incidencia del procedimiento: el primer intento compiló/restauró correctamente,
pero el wrapper no encontró su carpeta privada test-audit antes de lanzar el
test. Se corrigió únicamente la creación de esa carpeta y se repitió. No fue
una aserción fallida del producto ni se modificaron criterios para aprobarlo.
El stop.json del intento anterior se conserva; regression-completed.json y
closing-summary.json documentan la campaña final satisfactoria. La consolidación
tuvo además un error de alias de codificación al leer el TSV; corregirlo solo
en el lector privado no requirió repetir ni cambiar ninguna prueba.

## 6. Reproducción local y límites de los comandos

Desde la raíz del repositorio, consola normal, sin aplicaciones MACE activas.
Los checks siguientes no aplican parches ni necesitan red:

```powershell
$env:GIT_OPTIONAL_LOCKS='0'
$env:GIT_NO_LAZY_FETCH='1'
Get-ChildItem helper/pendientes -Filter *.patch | ForEach-Object {
  git apply --check -- $_.FullName 2>$null
  $normal=$LASTEXITCODE
  git apply --check --unidiff-zero -- $_.FullName 2>$null
  [pscustomobject]@{parche=$_.Name;normal=$normal;contexto_cero=$LASTEXITCODE}
}
git diff --name-only 8de433b HEAD -- app/pom.xml helper/Directory.Build.props `
  helper/Mace.Lhm.Helper/Mace.Lhm.Helper.csproj `
  helper/Mace.Lhm.Protocol/Mace.Lhm.Protocol.csproj `
  helper/Mace.Lhm.Tests/Mace.Lhm.Tests.csproj `
  helper/Mace.Lhm.Helper/packages.lock.json `
  helper/Mace.Lhm.Tests/packages.lock.json packaging/stage-runtime.ps1
```

Las suites se configuraron con un launcher de registro de procesos; **no usar
ctest directo** sobre esa configuración sin su wrapper. Para repetir las
suites ya construidas de esta revisión, en este mismo entorno local:

```powershell
$Revision='native/build/revision-pull-parte3-20261129-01'
python -B "$Revision/runtime/ejecutar-regresion-candidata.py" helper
python -B "$Revision/runtime/ejecutar-regresion-candidata.py" native
powershell.exe -NoProfile -ExecutionPolicy Bypass -File `
  "$Revision/source/native/scripts/check-protected-telemetry.ps1"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File `
  "$Revision/source/native/scripts/audit-retired-providers.ps1" `
  -ReportPath "$Revision/evidence/referencias-repeticion.tsv"
```

El wrapper native conserva casos aprobados anteriores y no equivale a una
repetición completa desde cero. Las copias privadas y binarios no viajan en
Git; estos comandos no son un bootstrap para otro equipo. Para una campaña
nueva habría que preparar otra raíz y el mismo feed local autorizado, sin
activar descargas implícitas ni ejecutar las recetas online de CI.

## 7. Estado final y decisiones

CI real, administrador, UI, elevación mixta, hardware Intel/NVIDIA, suspensión,
recuperación física de PawnIO, firmas y nueva imagen siguen **NO VERIFICADOS**
por esta Parte 3. No se convierten evidencias anteriores en pruebas nuevas.

No se cambia PENDIENTE-FASE-3B.md: los resultados del producto actual no cierran
las verificaciones pendientes de la candidata migrada ni los riesgos B22–B24.
No se añaden commits ni se hace push. El commit documental anterior sigue
siendo 6c2e51c; los informes separados de Partes 2 y 3 quedan sin seguimiento.
Se cotejaron los **517 archivos seguidos** y los archivos sin seguimiento
preexistentes con el snapshot inicial: **0 cambios**; HEAD conservado. La
fuente del clon también queda limpia en sus archivos seguidos. Los outputs y
logs nuevos están ignorados bajo native/build; no se incluyen en commits.

DETENIDO al finalizar esta revisión. Falta decidir cómo incorporar el pull al
plan de la candidata; no se retoman Etapa 4, suplemento Maven, 3.2 ni 3.3.
