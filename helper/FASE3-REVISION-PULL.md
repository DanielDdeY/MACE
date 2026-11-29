# Fase 3 — revisión local del pull

Fecha: **29/11/2026, America/Lima**. Rango fijo **28a477e → 73918ec**.
Lectura local sin red; no se atribuye intención ni aprobación al autor de un cambio.

## 1. Resumen ejecutivo

- **Hecho:** pull local del 29/11 a las 01:43:11, fast-forward de 28a477e a 73918ec; reflogs de HEAD/rama/seguimiento y ORIG_HEAD coinciden.
- Son **42 commits nuevos alcanzables**, no 42 cambios escritos ahora: 5 en primera cadena y 37 incorporados desde historia lateral. Hay 15 merges entre los 42.
- **8 identidades Git**: Autor A 20; B 5; C 2; D 1; E 1; F 1; G 9; H 3. No se afirma que sean ocho personas distintas.
- Cambio neto: **38 archivos, 1721 inserciones y 498 eliminaciones**, más una captura PNG de 35 186 bytes.
- **Java:** historial de caja negra, diagnóstico de hardware, persistencia de procesos 60 s/5 s y retención 20→40 archivos, con seis archivos de tests cambiados.
- **Nativo:** un ejemplo FFM actualizado a 1.5 y un test con aserciones constantes de compilación; no cambia código nativo de producción.
- **Helper/auditoría/parches:** cero archivos modificados por el pull; ocho manifiestos/declaraciones de dependencias permanecen idénticos.
- **Empaquetado:** versión de app desde MACE_APP_VERSION y opciones de menú Preview; no cambia el manifiesto UAC de fuente.
- **CI:** ahora prepara helper, dev/prod, Java y auditorías; añade herramientas y entrega de instalador, condicionado por variable para Releases. Ejecución real NO VERIFICADA.
- **Documentación:** README describe esos workflows; se borran CONTEXTO.md y METODO_ENTREGA.md; política de firma y página index no cambian.
- **Congelados:** fuente DLL 1.5.0, ABI 1.5, wire 2, helper 1.1.1, 4A y estados 9–16 intactos; 24 declaraciones y 24 símbolos esperados, layouts fuente sin cambios. PE nuevo NO VERIFICADO.
- **Candidata:** los ocho archivos parcheados son iguales a 8de433b; sus parches siguen aplicables con las opciones documentadas. Pero su Java no incluye lo importado: no representa automáticamente el árbol actual.
- **Bloqueo Maven:** permanece; cero coordenadas nuevas de proyecto y ninguna descarga. No se reintentó Java/JUnit.
- **Privacidad:** cero candidatos sensibles añadidos al texto del diff según patrones. HardwareReport sí puede generar equipo, hash completo y rutas; compartirlo sin sanear es un riesgo, no una filtración demostrada.
- **Entrega:** workflow usa jpackage EXE/WiX 3 y publica condicionalmente; debe conciliarse con el diseño Inno y la revisión legal antes de tratarlo como aprobado.
- **Pruebas de Parte 3: NO VERIFICADAS.** Se intentó el clon aislado; Git falló por sandbox y la repetición fuera de él fue rechazada. No se ejecutó nada en el checkout actual para sustituirlas.
- Tracker: CI **cubierto parcialmente** por configuración; B01–B21 intactas, se añaden **B22 privacidad, B23 entrega y B24 base candidata**. Ningún punto previo se cierra por inferencia.
- **Sin push, contactos, instalaciones, PawnIO, servicios, elevación, HVCI, pruebas físicas ni avance de etapa.** No es asesoría legal.

### Estado y fiabilidad del rango

Inicio: rama `LHM_implementado`, seguimiento `origin/LHM_implementado`, HEAD
73918ec y árbol limpio; sin modificados ni archivos no ignorados sin seguimiento.
Los cuatro TXT locales conocidos existen, están ignorados y **no versionados**.
No se leen ni modifican sus contenidos. El CSV/informe de esta revisión se
añaden después de esa fotografía inicial.

ORIG_HEAD apunta a 28a477e y el reflog anterior coincide con ese commit. También
permanecen como antecesores los checkpoints 8de433b, b138489 y 3767f3d. Fiabilidad
**alta para este último pull**; ORIG_HEAD no se usa por sí solo.
La primera cadena es 28a477e → d3081d2f → 3c16f7fb → f75aa781 → 757417ac → 73918ec.
El merge f75aa781 tiene como segundo padre d2698a0, historia local de main.
El pull no hizo un merge nuevo ni muestra conflicto/divergencia local.
El diff combinado del merge previo contiene plantilla PR y .gitignore; eso
no prueba que hubiera conflictos manuales. No hay marca de conflicto en su mensaje.
La actualización local de seguimiento dice fast-forward, sin señal de forced
update en ese evento; reescrituras remotas fuera de lo registrado son **NO VERIFICADAS**.

### Cambios por área (diff neto, no suma de commits)

| Área | Archivos | Inserciones | Eliminaciones | Alcance |
|---|---:|---:|---:|---|
| app/ Java | 21 | 1210 | 8 | 14 main, 6 tests y README de app/lib |
| native/ código/pruebas | 2 | 8 | 7 | Ejemplo FFM y test de motivos; no C de producción |
| native/ documentación | 1 | 5 | 3 | Evidencia declarada Intel/NVIDIA |
| helper/, auditoría y pendientes | 0 | 0 | 0 | No cambian en el pull |
| packaging/ | 2 | 5 | 0 | Versión de app y menú Preview |
| .github/ workflows | 2 | 338 | 16 | CI y entrega |
| .github/ plantillas | 4 | 103 | 2 | Formularios y plantilla PR |
| Documentación/política restantes | 5 | 26 | 462 | README, dos guías borradas, .nojekyll y PNG (binario) |
| .gitignore | 1 | 26 | 0 | Outputs, archivos locales y variables de entorno |

Lista completa: [FASE3-REVISION-PULL-ARCHIVOS.csv](FASE3-REVISION-PULL-ARCHIVOS.csv).
Cada fila identifica estado, área, tamaño, cambios y resumen. Los commits
relacionados indican quién tocó históricamente la ruta, no autoría de cada línea.

## 2. Commits nuevos, agrupados por tema

Fecha de autor convertida a America/Lima. La historia importada incluye octubre
y noviembre; no se atribuye todo al trabajo reciente del colaborador.
Comparación por commit contra **su primer padre**: los merges pueden repetir
cambios ya descritos. T = número de archivos de prueba tocados, **no tests
ejecutados**. «Sí H» significa contrato tocado en esa historia previa, **no**
un cambio del contrato congelado entre BASE y TIP. Los mensajes conservan texto
pero omiten cuentas/rutas de ramas de personas por privacidad.

### Guías, licencia y evidencia documental

| Hash | Fecha | Autor | Mensaje | Resumen del diff | Congelado / pruebas |
|---|---|---|---|---|---|
| d3081d2f | 2026-11-26 | Autor A | Delete CONTEXTO.md | Elimina guia de contexto; sin producto. | No; T=0 |
| 3c16f7fb | 2026-11-26 | Autor A | Delete METODO_ENTREGA.md | Elimina guia de entregas; sin producto. | No; T=0 |
| dc69c05c | 2026-11-19 | Autor G | docs: registrar evidencia Intel i5-8250U y equipo Intel+NVIDIA | Documento de evidencia Intel; no ejecucion acreditada aqui. | No; T=0 |
| 29bfad71 | 2026-11-19 | Autor G | docs: evidencia LHM en Core Ultra 5 225F + RTX 5060; NVIDIA en panel de MACE sigue pendiente | Documento de lecturas Intel/NVIDIA; distingue LHM de panel MACE; sin validacion nueva. | No; T=0 |
| 0bed48de | 2026-11-19 | Autor A | Merge pull request #36 from &lt;rama omitida&gt; | Merge de documentacion de hardware; no prueba fisica por si mismo. | No; T=0 |
| 73c1b9b5 | 2026-11-23 | Autor A | Create LICENSE | LICENSE MIT en historia lateral; bytes iguales al original incorporado en la rama. | No; T=0 |
| 9013d24e | 2026-11-23 | Autor A | Merge pull request #42 from &lt;rama omitida&gt; | Merge de LICENSE; no cambio neto de licencia. | No; T=0 |
| d2698a04 | 2026-11-23 | Autor A | Update README.md | README historico; el merge conserva la politica nueva y despues se ajusta CI. | No; T=0 |

### Historia nativa y FFM

| Hash | Fecha | Autor | Mensaje | Resumen del diff | Congelado / pruebas |
|---|---|---|---|---|---|
| 26aa9b42 | 2026-10-15 | Autor A | feat/correcion de la lectura de datos y orden estructural | Historico: DLL/ABI 1.2, API/layouts/proveedores y cabecera externa; no entra como cambio neto actual. | Sí H; T=5 |
| afb03060 | 2026-10-19 | Autor A | feat/lectura de temp de CPU y GPU en AMD (falta probar Intel) | Historico: DLL 1.4.2/ABI 1.4 y procesos/extensiones/sensores; anterior al contrato vigente. | Sí H; T=11 |
| f7053461 | 2026-10-21 | Autor C | Merge pull request #14 from &lt;rama omitida&gt; | Merge historico de nativo/Java; configura DLL 1.4.2/ABI 1.4 y layout de entonces. | Sí H; T=34 |
| c79fbdbc | 2026-11-19 | Autor G | fix(scripts): deteccion intermitente de CMake en native-common.ps1 | Deteccion de CMake; archivo ya identico en ambos extremos del pull. | No; T=0 |
| 35f5b294 | 2026-11-19 | Autor A | Merge pull request #33 from &lt;rama omitida&gt; | Merge de la correccion historica de CMake. | No; T=0 |
| 8e5c722e | 2026-11-19 | Autor G | fix(native-tests): usar _Static_assert en test_metric_reasons para compilar con MSVC 17.14 | Sustituye checks constantes por _Static_assert; conserva estados/tamanos. | No; T=1 |
| 9de86ea5 | 2026-11-19 | Autor A | Merge pull request #32 from &lt;rama omitida&gt; | Merge de esa correccion del test nativo. | No; T=1 |
| 4511afa9 | 2026-11-19 | Autor G | Merge LHM_implementado en main: telemetria real via LibreHardwareMonitor | Merge historico LHM: DLL 1.5.0/ABI 1.5, wire 2/helper 1.1.1, seguridad y estados; ya presentes en BASE. | Sí H; T=60 |
| 96769235 | 2026-11-19 | Autor A | Merge pull request #34 from &lt;rama omitida&gt; | Merge del mismo trabajo LHM a la historia importada de main; no regresion neta de congelados. | Sí H; T=60 |
| 5da12ddd | 2026-11-19 | Autor G | fix(native): actualizar NativeContractProbe al contrato ABI 1.5 / DLL 1.5.0 | Ejemplo FFM espera ABI 1.5/DLL 1.5.0; no modifica esos contratos. | No; T=0 |
| d1376b11 | 2026-11-19 | Autor A | Merge pull request #40 from &lt;rama omitida&gt; | Merge de la correccion del ejemplo FFM. | No; T=0 |

### Java, persistencia y presentación

| Hash | Fecha | Autor | Mensaje | Resumen del diff | Congelado / pruebas |
|---|---|---|---|---|---|
| b34967bf | 2026-10-20 | Autor B | feat(java): contrato V2, puente FFM ABI 1.4, caja negra y empaquetado verificado (Dev 3) | Historico: FFM/caja negra/empaquetado; referencias MACE_NATIVE_LIB/SHA256 y Preview; sin cambio neto de esas anulaciones. | No; T=29 |
| 784ffa29 | 2026-10-21 | Autor A | feat/ arreglo de ejecucion, actualizacion de java para la presentacion UI, se muestran los datos reales y se preparo el cimiento para la ultima implementacion, se agrego un ejecutable MACE.exe asi como uno con datos simulados Preview.exe para pruebas | Historico: integra presentacion, datos y recursos; componentes ya estaban mayormente en la rama. | No; T=21 |
| 70fce444 | 2026-10-22 | Autor D | style: update MACE dark theme and typography | Tema y tipografia; sin cambio neto de CSS en el pull. | No; T=0 |
| 26745fe3 | 2026-10-21 | Autor B | fix(caja-negra): muestrear procesos cada 60 s y conservar ~18 h de historial | Muestreo de persistencia 60 s/5 s y retencion 40 archivos; no cambia sondeo de sensores. | No; T=1 |
| 9344bc32 | 2026-10-21 | Autor B | feat(dev3): historial de caja negra como caso de uso e informe de hardware | Historial, puertos/modelos/lector y HardwareReport; no nuevas coordenadas Maven. | No; T=4 |
| 829c1802 | 2026-11-05 | Autor A | feat:agregacion del Mirco-HUD simple (aun falta la integracion para pantalla completa y interacciones de usuario) | Micro-HUD inicial; sin cambios netos de su implementacion en este pull. | No; T=1 |
| d885da9a | 2026-11-19 | Autor G | test: esperar el cierre asincrono del HUD en SubmissionTelemetryPublisherTest | Espera asincrona de cancelacion del HUD en una prueba. | No; T=1 |
| b44d0d24 | 2026-11-19 | Autor A | Merge pull request #38 from &lt;rama omitida&gt; | Merge de ese ajuste de prueba. | No; T=1 |

### Empaquetado, CI y merge final

| Hash | Fecha | Autor | Mensaje | Resumen del diff | Congelado / pruebas |
|---|---|---|---|---|---|
| 95162abe | 2026-10-21 | Autor B | feat(instalador): pagina de descarga y flujo que genera MACE-Setup.exe | Pagina/captura y entrega jpackage; version MACE_APP_VERSION y opciones de menu Preview. | No; T=0 |
| d8f93f38 | 2026-10-22 | Autor A | Merge pull request #16 from &lt;rama omitida&gt; | Merge historico que integra empaquetado y ajustes Java. | No; T=5 |
| 0702c6bb | 2026-10-29 | Autor B | ci(instalador): publicar MACE-Setup.exe con solo subir un tag de version | Workflow de entrega con tag y version de app; no firma. | No; T=0 |
| 5adb334e | 2026-10-29 | Autor C | Merge pull request #22 from &lt;rama omitida&gt; | Merge del workflow historico de instalador. | No; T=0 |
| f232bca3 | 2026-11-05 | Autor E | ci(actions): unify native build and java test suites into single pipeline | Workflow unificado inicial; reemplazado por revisiones posteriores. | No; T=0 |
| 6d41f394 | 2026-11-05 | Autor F | Update build-and-test.yml | Ajuste del mismo workflow historico; no contrato de producto. | No; T=0 |
| f2bc9b30 | 2026-11-19 | Autor A | Merge pull request #31 from &lt;rama omitida&gt; | Merge del CI unificado historico. | No; T=0 |
| 95ae0fe7 | 2026-11-19 | Autor A | update: reglas del pipeline | Reglas de outputs/IDE en .gitignore. | No; T=0 |
| b31e6ad6 | 2026-11-19 | Autor G | ci: adaptar build-and-test al flujo LHM (helper .NET, nativo dev/prod, regresion Java, auditorias) | CI helper, dev/prod, Java y auditorias sobre fuente Java 22. | No; T=0 |
| 3b860140 | 2026-11-19 | Autor A | Merge pull request #35 from &lt;rama omitida&gt; | Merge de ese CI historico. | No; T=0 |
| f003a9bc | 2026-11-19 | Autor G | ci/cd: entrega continua con helper LHM, plantillas de issues/PR y documentacion del flujo | Workflow de entrega, plantillas y documentacion; descarga PawnIO y usa WiX/jpackage. | No; T=0 |
| 7e0ecc46 | 2026-11-19 | Autor A | Merge pull request #37 from &lt;rama omitida&gt; | Merge del flujo de entrega y plantillas. | No; T=0 |
| f75aa781 | 2026-11-26 | Autor H | Merge main en LHM_implementado: CI/CD LHM, caja negra e informe de hardware | Integra main: Java nuevo, dos tests nativos, CI/entrega, plantillas y packaging; congelados iguales a BASE. | No; T=7 |
| 757417ac | 2026-11-26 | Autor H | ci: adaptar workflows a los cambios de Fase 3 en LHM_implementado | Adapta CI a Fase 3, pruebas de herramientas y condicion MACE_PUBLICAR_RELEASES para Releases. | No; T=0 |
| 73918ec2 | 2026-11-26 | Autor H | ci: historial completo en el job herramientas-auditoria | fetch-depth:0 en herramientas para disponer del respaldo que compara el test Mono. | No; T=0 |


### Contratos, versiones y variables por commit de producto/CI

Las filas anteriores cubren cada commit que modifica producto, pruebas, packaging
o CI. Detalles para interpretar los puntos que no caben en el título:

- 26aa9b42 introduce DLL/ABI 1.2; afb03060 pasa a DLL 1.4.2/ABI 1.4;
  f7053461 los incorpora en su historia. Modifican API/layouts/proveedores
  históricos; no describen la fuente actual. Las declaraciones de exports de
  esas revisiones no certifican una DLL compilada hoy.
- 4511afa9 y 96769235 incorporan en main el trabajo LHM previo: DLL 1.5.0,
  ABI 1.5, helper 1.1.1, wire 2 y estados/seguridad actuales. Esos archivos ya
  estaban en 28a477e; no son una reintroducción neta de alternativas retiradas.
- b34967bf y f7053461 tocan referencias históricas MACE_NATIVE_LIB y
  MACE_NATIVE_SHA256 y configuración Preview. Las mismas guardas de producción
  actuales de Java/C se mantienen byte a byte entre los extremos del pull.
- 9344bc32 añade el diagnóstico que usa carga nativa ya existente; no una
  nueva anulación de entorno en producción. Su PowerShell hijo por CIM y
  timeout con destroyForcibly son nuevos en ese CLI, **no ejecutados** aquí.
- 95162abe, d8f93f38, 0702c6bb, 5adb334e y f003a9bc/7e0ecc46 incluyen
  entrega/versionado. El cambio efectivo en batch es MACE_APP_VERSION;
  Preview añade win-menu/win-shortcut. No alteran la versión DLL/helper ni
  el manifiesto UAC actual. Debe revalidarse el PE generado cuando se construya.
- b31e6ad6/3b860140 configuran helper y dev/prod/Java, sin cambiar los scripts
  invocados. f003a9bc/7e0ecc46 y f75aa781 usan MACE_HELPER_PUBLISH,
  MACE_NATIVE_LIB y MACE_PAWNIO_INSTALLER en la construcción. Son entorno de
  build/pruebas, no nuevas excepciones del cargador de producción.
- 757417ac introduce la condición MACE_PUBLICAR_RELEASES y job de herramientas;
  73918ec solo amplía fetch-depth en ese job. No firma ni nuevos estados/exports.
- Los demás commits de producto/CI de la tabla no cambian números de versión,
  estados V2, exports, UAC ni anulaciones de desarrollo. Cambios visuales e
  importaciones históricas no implican pruebas físicas. Nuevos estados de
  BlackboxSessionState pertenecen al historial Java, **no** al ABI de sensores.

## 3. Hallazgos y comprobaciones estáticas

### H1 — Alto para la aprobación de candidata: desfase de cobertura

**HECHO:** f75aa781 importa nueva lógica Java y packaging. Los ocho archivos
parcheados siguen iguales a 8de433b, pero la candidata 0352f58 no contiene los
nuevos fuentes del historial/diagnóstico ni esos ajustes de empaquetado.
**INFERENCIA limitada:** los resultados anteriores no certifican esos cambios;
seguir comprobando solo aplicabilidad textual produciría una cobertura incompleta.
Debe acordarse la base/conjunto que se quiere validar (**B24**), sin modificarlo
en esta revisión. No es una prueba de regresión funcional de la aplicación.

### H2 — Medio: privacidad y escritura nueva de HardwareReport

**HECHO:** 9344bc32, traído por f75aa781, añade
`app/src/main/java/com/mace/infrastructure/diagnostics/HardwareReport.java`:
lee COMPUTERNAME (línea 87), lo incluye en informe/nombre de archivo (94–98,
111), escribe SHA completo (118) y ruta absoluta en consola (98). Usa
Files.writeString directamente (97), sin temporal/renombrado; los parámetros
pueden dirigir la salida a un archivo ya existente. También hay rutas completas
en el nuevo lector de historial, pensadas para presentación local.
**INFERENCIA:** compartir la salida sin saneado puede incumplir la privacidad
pedida; un cierre durante esa escritura puede truncarla. **No se observó una
filtración ni un archivo corrupto real**. No se ejecutó ese CLI ni se corrigió
producto. Actualizar su guía/inventario de escrituras requiere decisión (**B22**).
La afirmación de CLI de «solo lectura» no significa ausencia de archivo de
salida o procesos hijos: su consulta CIM puede terminar su propio PowerShell
por timeout (193), sin la guarda de creación del arnés autorizado. No ejecutarlo
automáticamente con la autorización de simulaciones CTest/Java.

### H3 — Medio: flujo de entrega distinto del diseño vigente

**HECHO:** f75aa781 incorpora `.github/workflows/release-installer.yml` y
757417ac lo condiciona: tags v*/dispatch, contents:write (32), GH_TOKEN desde
github.token (50), descarga PawnIO según política (114), instala WiX si falta
(124), llama jpackage EXE y guarda binarios como artefactos (151–160).
Si MACE_PUBLICAR_RELEASES=true puede crear/subir Releases (163–192).
**No contiene credenciales literales ni un servicio SignPath implementado**;
el token referenciado es de ejecución de GitHub, no un secreto descubierto.
**INFERENCIA/decisión:** debe conciliarse ese camino WiX 3 con Inno sujeto a
consulta y con la revisión legal antes de considerarlo instalador aprobado.
Un artefacto CI no es una Release; no se presume por ello aprobada cualquier
redistribución de terceros. Valor real de la variable, runs, uploads, protecciones,
entorno y publicaciones: **NO VERIFICADOS sin red** (**B23**).

### H4 — Bajo/documental: guías borradas y evidencia de hardware no recertificada

**HECHO:** d3081d2f y 3c16f7fb eliminan las dos guías raíz; se respeta el cambio,
sin restaurarlas ni atribuir intención. dc69c05c/29bfad71 y f75aa781 añaden
afirmaciones de lecturas en `native/docs/HARDWARE_COMPATIBILITY.md`.
Se describen como **afirmaciones del documento**, no como nuevas pruebas
comunicadas por este usuario ni cobertura de la candidata. La captura PNG
añadida muestra DLL 1.4.2/ABI 1.4, CPU/GPU N/D; no acredita la base actual.
Inspección visual: no se observan datos personales de perfil/equipo/correo en ella.

### Resultado estático por requisito

| Requisito | Evidencia y alcance |
|---|---|
| Versiones/4A/protocolo | 20 archivos críticos comparados, 20 idénticos; CMake 1.5.0, ABI 1.5, csproj 1.1.1 y WireProtocol 2. Transporte/reintentos/receptor sin cambio neto. |
| Estados 9–16 | NOT_ELEVATED, PAWNIO_MISSING/STOPPED, REBOOT_REQUIRED, HELPER_UNAVAILABLE/RETRYING/UNTRUSTED/CONTAINMENT_FAILED conservan 9–16. |
| Layouts/exports | Cabeceras y tests sin cambios: CPU 56, GPU 104, inventario 296, legado 28; 24 CP_ declaradas y 24 esperadas en test. El test comprueba presencia; no es una medición PE ni exclusión de símbolos extra. DLL nueva NO VERIFICADA. |
| Binarios/tamaño | Ningún EXE/DLL/JAR/ZIP/MSI/PDB/SYS/LIB/nupkg añadido, ni blobs nuevos >1 MiB entre 161 versiones de blob examinadas. Único binario neto: PNG de 35 186 bytes. No setup/SDK nuevo en Git. |
| Datos/secretos | 0 candidatos sensibles en líneas añadidas del diff según patrones; sin perfiles concretos, SID, correos, PAT, claves privadas o credenciales detectadas. Dos coincidencias en historia importada eran rutas de ejemplo con marcador genérico, no identidades. No es una auditoría exhaustiva de secretos. |
| LICENSE/terceros | LICENSE de 1067 bytes igual a 7be9ab0 y BASE; THIRD-PARTY-NOTICES intacto/borrador. Sin nuevas rutas vendor/third-party ni cambios de POM, tres csproj, tres locks o global.json (8 archivos). No se acredita jurídicamente la procedencia de código/captura por inspeccionar Git. |
| Dependencias CI | setup-dotnet@v4, setup-python@v5, upload-artifact@v4 y Chocolatey/WiX aparecen en el flujo; son herramientas/servicios CI, no nuevas coordenadas del lote Maven/NuGet. No se descargan aquí. |
| HTTP/sockets de producto | 164 fuentes en Paso C/BASE → 175 actuales, 0 coincidencias en los tres escaneos con patrón explícito equivalente. Alcance reconstruido: Java main + C/H de native/src + C# helper sin Tests. Regex original no quedó guardado; no se asegura identidad literal de expresión. No cubre red indirecta ni scripts/Actions. |
| Red declarada en CI | Setup de herramientas, restore/Maven, Invoke-WebRequest PawnIO, Chocolatey, artefactos y gh release: configuración con red, no ejecutada en esta revisión. No confundirla con los 0 clientes de fuente Java/C/C#. |
| Entorno/UAC | Guardas Java/C de producción y app.manifest idénticos. Nueva variable de build MACE_APP_VERSION; nuevo control de publicación MACE_PUBLICAR_RELEASES. Sin anulación de DLL/helper nueva ni elevación Windows nueva en el diff efectivo. |
| Política/página | CODE_SIGNING_POLICY.md y docs/index.html idénticos al Paso C; CONTRIBUTING/LICENSE sin cambio neto. README cambia solo CI/entrega: describe configuración y sus límites; ejecución/cuenta/variables no verificadas. No nueva afirmación de SignPath activo. |

La comparación de fuentes no ejecuta check-protected-telemetry ni
audit-retired-providers; sus aprobados anteriores no se reaplican.
No se hicieron consultas remotas, revisiones de vulnerabilidades, contratos,
firmas o licencias externas. Metadatos de autor permanecen en Git; el mapeo
de pseudónimos se guarda solo privado/ignorado, sin correos en esta entrega.

## 4. Impacto sobre la Etapa 4, sin cambiar su plan

### Parches comprobados sin aplicar

| Parche | git apply --check normal | Con --unidiff-zero | Lectura del resultado |
|---|---:|---:|---|
| CANDIDATA-CONSERVAR-MONO.patch | 1 | 0 | Sin cambios del pull; contexto cero documentado. |
| CANDIDATA-EXCLUIR-MONO.patch | 1 | 0 | Sin cambios del pull; contexto cero documentado. |
| DISABLE-TRANSITIVE-FRAMEWORK-DOWNLOADS.patch | 0 | 0 | Sin cambios del pull; aplicable textualmente. |
| JDK-JAVAFX.patch | 0 | 0 | Sin cambios del pull; aplicable textualmente. |
| METADATOS-LICENCIA.patch | 0 | 0 | Sin cambios del pull; aplicable textualmente. |
| MONO-EXCLUSION.patch | 0 | 0 | Sin cambios del pull; aplicable textualmente. |
| MONO-EXPERIMENTO-COMPLETO.patch | 1 | 0 | Sin cambios del pull; contexto cero documentado. |
| MONO-MOTIVOS.patch | 1 | 1 | Ya aplicado históricamente en 808d3bc; el archivo tampoco cambió en este pull. No reaplicar. |

0=check correcto, 1=no aplicable con esas opciones. No se aplica ningún parche,
ni se hace reverse, checkout o cambio de índice. El flag de contexto cero es
el formato ya usado por la receta, no una aprobación de compilación o seguridad.
No aplicar todos los parches juntos: las variantes combinadas se solapan;
el orden aprobado fue Mono completo + común CONSERVAR + DISABLE-TRANSITIVE.

**Seguro por comparación:** POM, Directory.Build.props, tres csproj, dos locks
y stage-runtime.ps1 son idénticos entre 8de433b y 73918ec; los ocho patch files
tampoco cambiaron. Cero nuevas coordenadas/plugins de proyecto frente al lote
192 JAR/28 NuGet. Ninguna resolución ejecutada o nueva coordenada descargada.
El faltante commons-io 2.15.1 y las 17 advertencias siguen documentados, sin
afirmar que agoten los faltantes posibles.

**Seguro por lectura de estado:** candidata existente 0352f582, fuente limpia,
sin app-image. Referencia conserva 370 archivos y todos los hashes de la
instantánea previa. No se altera ni se regenera ninguna de las dos.

**Límite:** las nuevas clases Java alterarán el JAR si se incluyen; batch y
menú Preview pueden alterar configuración/PE/instalador. No se pueden reutilizar
hashes/conteos de una imagen no construida ni inferir identidad de bytes de una
recompilación. Stage, manifiestos, reglas de admisión de imagen y pins de fuente
no cambian en el pull; las nuevas salidas necesitarían medir/verificar sus pins.
No viajarán por inferencia los 183 JAR de herramientas/pruebas o assets Mono.

Opciones para el usuario: mantener candidata para su base histórica y tratar
esta integración aparte, o aprobar actualizar su base/conjunto de cambios y
la revalidación correspondiente. Ninguna se elige ni ejecuta aquí. Antes de
continuar, concretar qué código debe representar el artefacto final (**B24**).

### Pruebas solicitadas, no ejecutadas

Procedían por los cambios Java/pruebas nativas. Preflight: token normal,
0 MACE/Preview/helper activos. Clon local independiente bajo native/build,
desde objetos locales, falló: sh de Git no pudo crear su signal pipe (Win32 5).
La solicitud de repetir la creación fuera del sandbox fue **rechazada**;
no se indicó otro motivo. No se eludió con copias alternativas ni se ejecutaron
pruebas en el checkout actual. No se creó un clon utilizable.

| Suite | Referencia histórica | Esta revisión |
|---|---|---|
| Helper | 105 | **NO VERIFICADO**, 0 checks ejecutados |
| CTest dev/prod | 76/77 | **NO VERIFICADO**, 0 casos ejecutados |
| Protección | Aprobado histórico | **NO VERIFICADO**, script no ejecutado |
| Proveedores retirados | 181 aceptadas/0 inesperadas | **NO VERIFICADO**, sin nuevo conteo |
| Java/JUnit | 347 + 1 omitida histórica | **NO EJECUTADO**, prohibido en este encargo y bloqueado offline |

La diferencia no es una caída de esas suites: falta ejecución permitida en
un clon operativo. No se atribuye al código de producto. Pruebas/admin/UI/
hardware actuales y nuevos conteos de imagen siguen NO VERIFICADOS.

## 5. Cambios del tracker

El pull **no modificó** PENDIENTE-FASE-3B.md; no hubo fusión de ese archivo.
Se preservan literalmente **las 21 filas B01–B21**. Solo se actualiza la entrada
de CI y se añaden B22–B24 con evidencia; se ajustan conteos/nota de actualización.
CI queda **cubierto parcialmente por configuración**, no cubierto y verificado.
No se cierra ninguna fila histórica ni se transforma un commit ajeno en aprobación.

| Punto | Contraste con lo nuevo |
|---|---|
| B01 | Metadatos no cambian; aplicación limitada a candidata sigue igual. |
| B02 | Avisos intactos/borrador; no cubierto. |
| B03 | Sin evidencia legal nueva suficiente; no cubierto. |
| B04 | Procedencia histórica Mono no cambia; no cubierto. |
| B05 | Ceros físicos anteriores no se repiten ni amplían. |
| B06 | Detector no cambia; se mantiene su evidencia anterior. |
| B07 | Motivos ya aplicados; no se reaplica parche. |
| B08 | Exclusión solo candidata, sin integración nueva en producto. |
| B09 | No nueva verificación de herramientas; conserva estado anterior. |
| B10 | Código/tests Java añadidos, sin ejecución; no cubierto. |
| B11 | Coordenadas iguales; faltante offline no resuelto. |
| B12 | Base candidata ya no representa todo el árbol actual; B24 registra decisión pendiente. |
| B13 | Sin nuevas suites; objetivos históricos no son resultados. |
| B14 | Nuevos comandos del diagnóstico no probados; no cubierto. |
| B15 | Ninguna conformidad jurídica nueva; no cubierto. |
| B16 | Workflow instalador no acredita admisión Inno/terceros ni SignPath. |
| B17 | Sin designación/revisión cualificada nueva. |
| B18 | El pull no acredita acciones de releases; conserva confirmación anterior. |
| B19 | Sin cuenta/MFA/configuración SignPath acreditados. |
| B20 | Escaneo estático equivalente 175/0; sin captura dinámica; riesgo nuevo B22. |
| B21 | Nuevas afirmaciones de documento hardware no son pruebas de esta candidata; no cerrar. |
| CI | **Actualizado, cubierto parcialmente** por f75aa781/757417ac/73918ec; Actions NO VERIFICADO. |
| B22 | **Nuevo:** privacidad/escritura del diagnóstico, 9344bc32 incorporado por f75aa781. |
| B23 | **Nuevo:** revisar diseño y permisos/entrega del instalador, f75aa781/757417ac. |
| B24 | **Nuevo:** decidir base/cobertura de candidata ante el código importado, f75aa781. |

Un único commit de documentación agrupa este informe, el CSV y el tracker;
su hash se comunica al cerrar. No incluye logs, mapeos, scripts privados o TXT.

## 6. NO VERIFICADO y decisiones necesarias

- Ejecución de las cinco comprobaciones de Parte 3, bloqueada por clon/sandbox;
  la repetición fuera del sandbox fue rechazada, sin intentar otro camino.
- Runs/resultados/configuración remotos de CI, variable de Releases, permisos
  efectivos, protecciones, publicaciones, despliegue de página y firmas reales.
- Conflictos manuales del merge previo, historia remota fuera del reflog y
  procedencia jurídica de aportaciones/captura. No deducir intención de títulos.
- Funcionamiento/render/física de Java nuevo, diagnósticos, atomicidad bajo
  fallos, privacidad dinámica y afirmaciones de hardware importadas.
- PE/imagen nuevos, payload, pins/conteos nuevos, compatibilidad de la nueva
  combinación de herramientas, licencias/admisión externas y cierre del lote.

Decidir **qué base/conjunto de cambios debe validar la candidata**; revisar
el flujo WiX/jpackage antes de adoptarlo como instalador o habilitar entregas;
decidir tratamiento/saneado del diagnóstico. Las guías borradas se mantienen
tal como llegaron; si se quieren recuperar, pedirlo aparte. No es necesario
preguntar al colaborador por intención para describir los hechos disponibles.
No se avanza a Etapa 4, suplemento Maven, candidata, 3.2/3.3.

## 7. Reproducción local sin red ni administrador

Desde la raíz del repositorio. Estos comandos son de **lectura estática**;
no invocan scripts de build, producto o suites. No ejecutar los workflows ni
Build-Helper como supuesto procedimiento offline: contienen restauraciones.
El rango se fija en TIP del pull, no HEAD posterior al commit documental.

```powershell
$env:GIT_OPTIONAL_LOCKS='0'
$env:GIT_NO_LAZY_FETCH='1'
$BasePull='28a477e'
$TipPull='73918ec'
git status -sb
git rev-parse --short ORIG_HEAD
git reflog show -6 --date=iso-strict --format='%h %gD' HEAD
git rev-list --count "$BasePull..$TipPull"
git rev-list --count --first-parent "$BasePull..$TipPull"
git rev-list --count --merges "$BasePull..$TipPull"
git log --format='%h %aI' "$BasePull..$TipPull"
git diff --shortstat $BasePull $TipPull
git diff --name-status $BasePull $TipPull
```

Esperado para el rango: 42/5/15, 38 archivos, 1721/498. Se omiten identidades
y mensajes sin sanear en comandos de log/reflog. Después de entregar el commit
el status tendrá otro HEAD; eso no altera el rango del pull.

```powershell
# Los cuatro TXT deben seguir sin seguimiento; no imprime su contenido.
git ls-files -- diagnostico-*.txt prueba-cpu.txt mono-read-normal.txt
git check-ignore -- diagnostico-admin.txt diagnostico-normal.txt prueba-cpu.txt mono-read-normal.txt

# No cambia esos ocho archivos frente a la base de la candidata.
$ArchivosCandidata=@('app/pom.xml','helper/Directory.Build.props',
 'helper/Mace.Lhm.Helper/Mace.Lhm.Helper.csproj',
 'helper/Mace.Lhm.Protocol/Mace.Lhm.Protocol.csproj',
 'helper/Mace.Lhm.Tests/Mace.Lhm.Tests.csproj',
 'helper/Mace.Lhm.Helper/packages.lock.json',
 'helper/Mace.Lhm.Tests/packages.lock.json','packaging/stage-runtime.ps1')
git diff --name-only 8de433b $TipPull -- $ArchivosCandidata

# Ambos checks, sin aplicar parches; solo nombres y códigos en pantalla.
$ErrorActionPreference='Continue'
Get-ChildItem helper/pendientes -Filter *.patch | ForEach-Object {
 git apply --check -- $_.FullName 2>$null
 $normal=$LASTEXITCODE
 git apply --check --unidiff-zero -- $_.FullName 2>$null
 [pscustomobject]@{parche=$_.Name;normal=$normal;contexto_cero=$LASTEXITCODE}
}

# Igualdad de LICENSE por objeto, sin publicar hashes completos.
$LicActual=git rev-parse "${TipPull}:LICENSE"
$LicOriginal=git rev-parse '7be9ab0:LICENSE'
[pscustomobject]@{igual=($LicActual -eq $LicOriginal);bytes=(git cat-file -s $LicActual)}

# Politica/pagina conservan el contenido del Paso C; codigo esperado 0.
git diff --quiet 4cf5161 $TipPull -- CODE_SIGNING_POLICY.md docs/index.html
$LASTEXITCODE
```

Patrón de clientes de red utilizado en esta revisión (reconstruido, no el
literal histórico no guardado):

```powershell
$PatronRed='\b(HttpClient|HttpURLConnection|URLConnection|URLSession|WebClient|WebRequest|HttpWebRequest|Socket|SocketChannel|ServerSocket|TcpClient|UdpClient|HttpListener)\b|java\.net\.(http|Socket|URL)|System\.Net\.(Http|Sockets)'
$Fuentes=@(git ls-tree -r --name-only $TipPull | Where-Object {
 ($_ -like 'app/src/main/*' -and $_ -like '*.java') -or
 ($_ -like 'native/src/*' -and ($_ -like '*.c' -or $_ -like '*.h')) -or
 ($_ -like 'helper/*' -and $_ -like '*.cs' -and $_ -notlike 'helper/Mace.Lhm.Tests/*')
})
$ConCliente=@(foreach($f in $Fuentes){
 $texto=(git show "${TipPull}:$f") -join "`n"
 if($texto -match $PatronRed){$f}
})
[pscustomobject]@{fuentes=$Fuentes.Count;archivos_con_coincidencias=$ConCliente.Count}
```

Esperado: **175/0**; con 4cf5161 o 28a477e, **164/0**. No cubre terceros,
scripts o tráfico indirecto. No se vuelcan en consola líneas sospechosas.
Los índices de evidencias/digests y el mapeo de autores están solo en la raíz
ignorada de revisión bajo native/build. No se requiere elevar ni consultar red.
